package com.example.data.remote

import android.util.Log
import com.example.data.local.SyncStatusEntity
import com.example.data.local.TimeSeriesPointEntity
import com.example.domain.DateUtils
import com.example.domain.SeriesId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "MarketDataFetcher"

data class FetchResult(
    val points: List<TimeSeriesPointEntity>,
    val statuses: List<SyncStatusEntity>
)

class MarketDataFetcher {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun fetchAllOfficialData(): FetchResult = withContext(Dispatchers.IO) {
        val nowMillis = System.currentTimeMillis()
        val startDate1Y = DateUtils.daysAgoIso(400)

        coroutineScope {
            val nyFedRatesDeferred = async { fetchNyFedRates(nowMillis) }
            val nyFedRrpDeferred = async { fetchNyFedReverseRepo(nowMillis) }
            val nyFedSomaDeferred = async { fetchNyFedSoma(nowMillis) }
            val treasuryTgaDeferred = async { fetchTreasuryTga(startDate1Y, nowMillis) }
            val fredDeferred = async { fetchFredCoreSeries(startDate1Y, nowMillis) }
            val moveDeferred = async { fetchMoveIndex(nowMillis) }

            val allResults = listOf(
                nyFedRatesDeferred.await(),
                nyFedRrpDeferred.await(),
                nyFedSomaDeferred.await(),
                treasuryTgaDeferred.await(),
                fredDeferred.await(),
                moveDeferred.await()
            )

            FetchResult(
                points = allResults.flatMap { it.points },
                statuses = allResults.flatMap { it.statuses }
            )
        }
    }

    private fun executeGet(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "LiquidityPulse/1.0 (Android Macro Terminal)")
            .header("Accept", "application/json, text/csv, */*")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code} from $url")
            }
            return response.body?.string()
                ?: throw IllegalStateException("Empty body from $url")
        }
    }

    private fun fetchNyFedRates(nowMillis: Long): FetchResult {
        val points = mutableListOf<TimeSeriesPointEntity>()
        return try {
            val sofrBody = executeGet("https://markets.newyorkfed.org/api/rates/secured/sofr/last/260.json")
            val effrBody = executeGet("https://markets.newyorkfed.org/api/rates/unsecured/effr/last/260.json")

            val sofrArray = JSONObject(sofrBody).optJSONArray("refRates")
            if (sofrArray != null) {
                for (i in 0 until sofrArray.length()) {
                    val item = sofrArray.getJSONObject(i)
                    val date = item.optString("effectiveDate")
                    val rate = item.optDouble("percentRate", Double.NaN)
                    if (date.isNotBlank() && !rate.isNaN()) {
                        points.add(TimeSeriesPointEntity(SeriesId.SOFR.key, date, rate, "NY Fed"))
                    }
                }
            }

            val effrArray = JSONObject(effrBody).optJSONArray("refRates")
            if (effrArray != null) {
                for (i in 0 until effrArray.length()) {
                    val item = effrArray.getJSONObject(i)
                    val date = item.optString("effectiveDate")
                    val rate = item.optDouble("percentRate", Double.NaN)
                    if (date.isNotBlank() && !rate.isNaN()) {
                        points.add(TimeSeriesPointEntity(SeriesId.EFFR.key, date, rate, "NY Fed"))
                    }
                }
            }

            val latestDate = points.maxOfOrNull { it.dateIso } ?: "--"
            FetchResult(
                points = points,
                statuses = listOf(
                    SyncStatusEntity(
                        sourceKey = "nyfed_rates",
                        sourceLabel = "NY Fed SOFR/EFFR",
                        lastSyncMillis = nowMillis,
                        latestObservationDate = latestDate,
                        isSuccess = points.isNotEmpty(),
                        message = if (points.isNotEmpty()) "已同步 ${points.size} 条利率记录" else "无数据返回"
                    )
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "NY Fed rates fetch failed", e)
            FetchResult(
                points = emptyList(),
                statuses = listOf(
                    SyncStatusEntity(
                        sourceKey = "nyfed_rates",
                        sourceLabel = "NY Fed SOFR/EFFR",
                        lastSyncMillis = nowMillis,
                        latestObservationDate = "--",
                        isSuccess = false,
                        message = e.localizedMessage ?: "连接 NY Fed 利率接口失败"
                    )
                )
            )
        }
    }

    private fun fetchNyFedReverseRepo(nowMillis: Long): FetchResult {
        val points = mutableListOf<TimeSeriesPointEntity>()
        return try {
            val body = executeGet("https://markets.newyorkfed.org/api/rp/reverserepo/all/results/last/260.json")
            val operations = JSONObject(body)
                .optJSONObject("repo")
                ?.optJSONArray("operations")
            val dailyAgg = linkedMapOf<String, Double>()
            if (operations != null) {
                for (i in 0 until operations.length()) {
                    val op = operations.getJSONObject(i)
                    val opType = op.optString("operationType")
                    if (opType.isNotBlank() && !opType.contains("Reverse Repo", ignoreCase = true)) {
                        continue
                    }
                    val date = op.optString("operationDate")
                    val rawAmt = op.optDouble("totalAmtAccepted", Double.NaN)
                    if (date.isNotBlank() && !rawAmt.isNaN()) {
                        // NY Fed returns par dollar amount (e.g. 2.5e11 for $250B). Normalize to Billions USD.
                        val billions = if (rawAmt > 1_000_000.0) rawAmt / 1_000_000_000.0 else rawAmt
                        dailyAgg[date] = (dailyAgg[date] ?: 0.0) + billions
                    }
                }
            }
            dailyAgg.forEach { (date, billions) ->
                points.add(TimeSeriesPointEntity(SeriesId.ON_RRP.key, date, billions, "NY Fed RRP"))
            }
            val latestDate = points.maxOfOrNull { it.dateIso } ?: "--"
            FetchResult(
                points = points,
                statuses = listOf(
                    SyncStatusEntity(
                        sourceKey = "nyfed_rrp",
                        sourceLabel = "NY Fed ON RRP",
                        lastSyncMillis = nowMillis,
                        latestObservationDate = latestDate,
                        isSuccess = points.isNotEmpty(),
                        message = if (points.isNotEmpty()) "已同步 ${points.size} 日逆回购余额" else "暂无逆回购记录"
                    )
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "NY Fed RRP fetch failed", e)
            FetchResult(
                points = emptyList(),
                statuses = listOf(
                    SyncStatusEntity(
                        sourceKey = "nyfed_rrp",
                        sourceLabel = "NY Fed ON RRP",
                        lastSyncMillis = nowMillis,
                        latestObservationDate = "--",
                        isSuccess = false,
                        message = e.localizedMessage ?: "连接 NY Fed ON RRP 接口失败"
                    )
                )
            )
        }
    }

    private fun fetchNyFedSoma(nowMillis: Long): FetchResult {
        val points = mutableListOf<TimeSeriesPointEntity>()
        return try {
            val body = executeGet("https://markets.newyorkfed.org/api/soma/summary.json")
            val summaryArray = JSONObject(body)
                .optJSONObject("soma")
                ?.optJSONArray("summary")
            if (summaryArray != null) {
                for (i in 0 until summaryArray.length()) {
                    val row = summaryArray.getJSONObject(i)
                    val date = row.optString("asOfDate").ifBlank { row.optString("asAsDate") }
                    if (date.isBlank()) continue
                    val notes = row.optString("notesbonds").toDoubleOrNull() ?: 0.0
                    val bills = row.optString("bills").toDoubleOrNull() ?: 0.0
                    val tips = row.optString("tips").toDoubleOrNull() ?: 0.0
                    val frn = row.optString("frn").toDoubleOrNull() ?: 0.0
                    val mbs = row.optString("mbs").toDoubleOrNull() ?: 0.0
                    val tsySum = notes + bills + tips + frn
                    if (tsySum > 0.0) {
                        val tsyBillions = if (tsySum > 1_000_000.0) tsySum / 1_000_000_000.0 else tsySum
                        points.add(TimeSeriesPointEntity(SeriesId.SOMA_TREASURY.key, date, tsyBillions, "NY Fed SOMA"))
                    }
                    if (mbs > 0.0) {
                        val mbsBillions = if (mbs > 1_000_000.0) mbs / 1_000_000_000.0 else mbs
                        points.add(TimeSeriesPointEntity(SeriesId.SOMA_MBS.key, date, mbsBillions, "NY Fed SOMA"))
                    }
                }
            }
            val latestDate = points.maxOfOrNull { it.dateIso } ?: "--"
            FetchResult(
                points = points.takeLast(120),
                statuses = listOf(
                    SyncStatusEntity(
                        sourceKey = "nyfed_soma",
                        sourceLabel = "NY Fed SOMA 持仓",
                        lastSyncMillis = nowMillis,
                        latestObservationDate = latestDate,
                        isSuccess = points.isNotEmpty(),
                        message = if (points.isNotEmpty()) "SOMA 持仓结构已更新" else "SOMA 数据为空"
                    )
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "NY Fed SOMA fetch failed", e)
            FetchResult(
                points = emptyList(),
                statuses = listOf(
                    SyncStatusEntity(
                        sourceKey = "nyfed_soma",
                        sourceLabel = "NY Fed SOMA 持仓",
                        lastSyncMillis = nowMillis,
                        latestObservationDate = "--",
                        isSuccess = false,
                        message = e.localizedMessage ?: "连接 SOMA 接口失败"
                    )
                )
            )
        }
    }

    private fun fetchTreasuryTga(startDateIso: String, nowMillis: Long): FetchResult {
        val points = mutableListOf<TimeSeriesPointEntity>()
        return try {
            val url =
                "https://api.fiscaldata.treasury.gov/services/api/fiscal_service/v1/accounting/dts/operating_cash_balance" +
                    "?filter=record_date:gte:$startDateIso&sort=-record_date&page[size]=500"
            val body = executeGet(url)
            val dataArray = JSONObject(body).optJSONArray("data")
            val byDate = linkedMapOf<String, Double>()
            if (dataArray != null) {
                for (i in 0 until dataArray.length()) {
                    val row = dataArray.getJSONObject(i)
                    val accountType = row.optString("account_type")
                    val date = row.optString("record_date")
                    if (date.isBlank()) continue
                    if (accountType.contains("Closing Balance", ignoreCase = true) ||
                        accountType.contains("Treasury General Account", ignoreCase = true)
                    ) {
                        val closeStr = row.optString("close_today_bal")
                            .ifBlank { row.optString("open_today_bal") }
                        val closeMillions = closeStr.toDoubleOrNull()
                        if (closeMillions != null && closeMillions > 1000.0) {
                            // Prefer explicit Closing Balance row if both appear on same date
                            if (!byDate.containsKey(date) || accountType.contains("Closing", ignoreCase = true)) {
                                byDate[date] = closeMillions / 1000.0
                            }
                        }
                    }
                }
            }
            byDate.forEach { (date, billions) ->
                points.add(TimeSeriesPointEntity(SeriesId.TGA.key, date, billions, "US Treasury DTS"))
            }
            val latestDate = points.maxOfOrNull { it.dateIso } ?: "--"
            FetchResult(
                points = points,
                statuses = listOf(
                    SyncStatusEntity(
                        sourceKey = "us_treasury_tga",
                        sourceLabel = "美国财政部 TGA",
                        lastSyncMillis = nowMillis,
                        latestObservationDate = latestDate,
                        isSuccess = points.isNotEmpty(),
                        message = if (points.isNotEmpty()) "已同步 ${points.size} 日 TGA 余额" else "TGA 数据为空"
                    )
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "Treasury TGA fetch failed", e)
            FetchResult(
                points = emptyList(),
                statuses = listOf(
                    SyncStatusEntity(
                        sourceKey = "us_treasury_tga",
                        sourceLabel = "美国财政部 TGA",
                        lastSyncMillis = nowMillis,
                        latestObservationDate = "--",
                        isSuccess = false,
                        message = e.localizedMessage ?: "连接财政部 DTS 接口失败"
                    )
                )
            )
        }
    }

    private fun fetchFredCoreSeries(startDateIso: String, nowMillis: Long): FetchResult {
        val fredMap = listOf(
            "WALCL" to Pair(SeriesId.FED_ASSETS, 0.001),       // Millions -> Billions
            "WRESBAL" to Pair(SeriesId.RESERVES, 0.001),       // Millions -> Billions
            "WTREGEN" to Pair(SeriesId.TGA, 0.001),            // Millions -> Billions (backfills older dates)
            "T10Y2Y" to Pair(SeriesId.T10Y2Y, 1.0),
            "T10Y3M" to Pair(SeriesId.T10Y3M, 1.0),
            "DGS10" to Pair(SeriesId.US10Y, 1.0),
            "DGS2" to Pair(SeriesId.US2Y, 1.0),
            "BAMLH0A0HYM2" to Pair(SeriesId.HY_OAS, 100.0),    // Percent -> bps
            "NFCI" to Pair(SeriesId.NFCI, 1.0)
        )

        val collected = mutableListOf<TimeSeriesPointEntity>()
        var succeededSeries = 0
        var lastError: String? = null

        for ((fredId, target) in fredMap) {
            try {
                val url = "https://fred.stlouisfed.org/graph/fredgraph.csv?id=$fredId&cosd=$startDateIso"
                val csv = executeGet(url)
                val lines = csv.lineSequence().drop(1)
                var countForSeries = 0
                for (line in lines) {
                    val parts = line.split(',')
                    if (parts.size < 2) continue
                    val date = parts[0].trim()
                    val rawVal = parts[1].trim()
                    if (date.length == 10 && rawVal != "." && rawVal.isNotEmpty()) {
                        val parsed = rawVal.toDoubleOrNull() ?: continue
                        collected.add(
                            TimeSeriesPointEntity(
                                seriesId = target.first.key,
                                dateIso = date,
                                value = parsed * target.second,
                                source = "FRED ($fredId)"
                            )
                        )
                        countForSeries++
                    }
                }
                if (countForSeries > 0) succeededSeries++
            } catch (e: Exception) {
                Log.w(TAG, "FRED $fredId fetch failed", e)
                lastError = e.localizedMessage
            }
        }

        val latestDate = collected.maxOfOrNull { it.dateIso } ?: "--"
        return FetchResult(
            points = collected,
            statuses = listOf(
                SyncStatusEntity(
                    sourceKey = "fred_macro",
                    sourceLabel = "美联储 FRED 核心序列",
                    lastSyncMillis = nowMillis,
                    latestObservationDate = latestDate,
                    isSuccess = succeededSeries > 0,
                    message = if (succeededSeries > 0) {
                        "已更新 $succeededSeries/${fredMap.size} 项宏观序列"
                    } else {
                        lastError ?: "FRED 接口连接失败"
                    }
                )
            )
        )
    }

    private fun fetchMoveIndex(nowMillis: Long): FetchResult {
        val points = mutableListOf<TimeSeriesPointEntity>()
        return try {
            val url = "https://query1.finance.yahoo.com/v8/finance/chart/%5EMOVE?range=1y&interval=1d"
            val body = executeGet(url)
            val result = JSONObject(body)
                .getJSONObject("chart")
                .getJSONArray("result")
                .getJSONObject(0)
            val timestamps = result.getJSONArray("timestamp")
            val closes = result.getJSONObject("indicators")
                .getJSONArray("quote")
                .getJSONObject(0)
                .getJSONArray("close")
            for (i in 0 until timestamps.length()) {
                if (closes.isNull(i)) continue
                val closeVal = closes.optDouble(i, Double.NaN)
                if (closeVal.isNaN()) continue
                val epochSec = timestamps.getLong(i)
                val dateIso = DateUtils.epochSecondsToIso(epochSec)
                points.add(TimeSeriesPointEntity(SeriesId.MOVE.key, dateIso, closeVal, "ICE/Market ^MOVE"))
            }
            val latestDate = points.maxOfOrNull { it.dateIso } ?: "--"
            FetchResult(
                points = points,
                statuses = listOf(
                    SyncStatusEntity(
                        sourceKey = "market_move",
                        sourceLabel = "美债波动率 MOVE",
                        lastSyncMillis = nowMillis,
                        latestObservationDate = latestDate,
                        isSuccess = points.isNotEmpty(),
                        message = if (points.isNotEmpty()) "MOVE 指数已同步" else "MOVE 指数无数据"
                    )
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "MOVE index fetch failed", e)
            FetchResult(
                points = emptyList(),
                statuses = listOf(
                    SyncStatusEntity(
                        sourceKey = "market_move",
                        sourceLabel = "美债波动率 MOVE",
                        lastSyncMillis = nowMillis,
                        latestObservationDate = "--",
                        isSuccess = false,
                        message = e.localizedMessage ?: "MOVE 行情接口受限"
                    )
                )
            )
        }
    }
}
