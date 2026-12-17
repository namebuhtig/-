package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LiquidityDao {
    @Query("SELECT * FROM time_series_points ORDER BY dateIso ASC")
    fun observeAllPoints(): Flow<List<TimeSeriesPointEntity>>

    @Query("SELECT * FROM sync_status ORDER BY sourceKey ASC")
    fun observeSyncStatuses(): Flow<List<SyncStatusEntity>>

    @Query("SELECT COUNT(*) FROM time_series_points")
    suspend fun getPointCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPoints(points: List<TimeSeriesPointEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncStatuses(statuses: List<SyncStatusEntity>)
}
