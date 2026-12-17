package com.example.data.repository

import com.example.data.local.LiquidityDao
import com.example.data.local.SyncStatusEntity
import com.example.data.local.TimeSeriesPointEntity
import com.example.data.remote.MarketDataFetcher
import com.example.domain.LiquidityDashboardSnapshot
import com.example.domain.LiquidityEngine
import com.example.domain.Timeframe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class LiquidityRepository(
    private val dao: LiquidityDao,
    private val fetcher: MarketDataFetcher = MarketDataFetcher(),
    private val engine: LiquidityEngine = LiquidityEngine()
) {
    fun observeDashboard(timeframeFlow: Flow<Timeframe>): Flow<LiquidityDashboardSnapshot?> {
        return combine(
            dao.observeAllPoints(),
            dao.observeSyncStatuses(),
            timeframeFlow
        ) { points, statuses, timeframe ->
            engine.buildDashboardSnapshot(points, statuses, timeframe)
        }
    }

    suspend fun hasCachedData(): Boolean = dao.getPointCount() > 0

    suspend fun syncFromOfficialApis(): Result<List<SyncStatusEntity>> {
        return try {
            val result = fetcher.fetchAllOfficialData()
            if (result.points.isNotEmpty()) {
                dao.upsertPoints(result.points)
            }
            if (result.statuses.isNotEmpty()) {
                dao.upsertSyncStatuses(result.statuses)
            }
            val anySuccess = result.statuses.any { it.isSuccess }
            if (anySuccess) {
                Result.success(result.statuses)
            } else {
                val firstErr = result.statuses.firstOrNull { !it.isSuccess }?.message
                    ?: "无法连接美联储或财政部数据接口，请检查网络"
                Result.failure(IllegalStateException(firstErr))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
