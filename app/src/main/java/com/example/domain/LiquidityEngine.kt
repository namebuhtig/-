package com.example.domain

import com.example.data.local.SyncStatusEntity
import com.example.data.local.TimeSeriesPointEntity
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

class LiquidityEngine {

    fun buildDashboardSnapshot(
        rawPoints: List<TimeSeriesPointEntity>,
        syncStatuses: List<SyncStatusEntity>,
        timeframe: Timeframe
    ): LiquidityDashboardSnapshot? {
        if (rawPoints.isEmpty()) return null

        val grouped: MutableMap<String, List<SeriesPoint>> = rawPoints
            .groupBy { it.seriesId }
            .mapValues { (_, list) ->
                list.groupBy { it.dateIso }
                    .map { (date, sameDate) ->
                        // Prefer NY Fed / US Treasury DTS over FRED backfill when both exist on same date
                        val preferred = sameDate.firstOrNull { !it.source.startsWith("FRED") }
                            ?: sameDate.last()
                        SeriesPoint(date, preferred.value, preferred.source)
                    }
                    .sortedBy { it.dateIso }
            }
            .toMutableMap()

        // Derive Net Liquidity = WALCL - TGA - ON_RRP
        val fedPoints = grouped[SeriesId.FED_ASSETS.key].orEmpty()
        val tgaPoints = grouped[SeriesId.TGA.key].orEmpty()
        val rrpPoints = grouped[SeriesId.ON_RRP.key].orEmpty()
        val netLiquidityHistory = computeNetLiquiditySeries(fedPoints, tgaPoints, rrpPoints)
        if (netLiquidityHistory.isNotEmpty()) {
            grouped[SeriesId.NET_LIQUIDITY.key] = netLiquidityHistory
        }

        // Derive SOFR - EFFR spread (in bps)
        val sofrPoints = grouped[SeriesId.SOFR.key].orEmpty()
        val effrPoints = grouped[SeriesId.EFFR.key].orEmpty()
        val spreadHistory = computeSofrEffrSpreadSeries(sofrPoints, effrPoints)
        if (spreadHistory.isNotEmpty()) {
            grouped[SeriesId.SOFR_EFFR_SPREAD.key] = spreadHistory
        }

        // If ^MOVE is unavailable, derive realized 20D 10Y Treasury yield volatility (annualized bps)
        if (grouped[SeriesId.MOVE.key].isNullOrEmpty()) {
            val dgs10 = grouped[SeriesId.US10Y.key].orEmpty()
            val realizedVol = computeRealizedTreasuryVol(dgs10)
            if (realizedVol.isNotEmpty()) {
                grouped[SeriesId.MOVE.key] = realizedVol
            }
        }

        val cutoffDate = DateUtils.daysAgoIso(timeframe.days)
        val metricsMap = SeriesId.entries.associateWith { id ->
            val fullHistory = grouped[id.key].orEmpty()
            val windowHistory = fullHistory.filter { it.dateIso >= cutoffDate }
                .ifEmpty { fullHistory.takeLast(30) }
            val latest = fullHistory.lastOrNull()
            val baseline = windowHistory.firstOrNull() ?: fullHistory.firstOrNull()
            val delta = if (latest != null && baseline != null) latest.value - baseline.value else null
            MetricSnapshot(
                seriesId = id,
                latestValue = latest?.value,
                previousValue = baseline?.value,
                periodDelta = delta,
                latestDate = latest?.dateIso,
                source = latest?.source,
                history = windowHistory
            )
        }

        val netMetric = metricsMap[SeriesId.NET_LIQUIDITY]
        val netVal = netMetric?.latestValue ?: 0.0
        val netDelta = netMetric?.periodDelta ?: 0.0
        val net1Y = grouped[SeriesId.NET_LIQUIDITY.key].orEmpty()
        val netMin1Y = net1Y.minOfOrNull { it.value } ?: netVal
        val netMax1Y = net1Y.maxOfOrNull { it.value } ?: netVal
        val netPct1Y = if (netMax1Y > netMin1Y) {
            (((netVal - netMin1Y) / (netMax1Y - netMin1Y)) * 100.0).roundToInt().coerceIn(0, 100)
        } else 50

        val fedMetric = metricsMap[SeriesId.FED_ASSETS]
        val tgaMetric = metricsMap[SeriesId.TGA]
        val rrpMetric = metricsMap[SeriesId.ON_RRP]

        val fedDelta = fedMetric?.periodDelta ?: 0.0
        val tgaDelta = tgaMetric?.periodDelta ?: 0.0
        val rrpDelta = rrpMetric?.periodDelta ?: 0.0

        val fedValve = ValveFlow(
            id = "fed",
            title = "美联储总资产 (WALCL)",
            currentBillions = fedMetric?.latestValue ?: 0.0,
            deltaBillions = fedDelta,
            isInjectingToMarket = fedDelta >= 0.0,
            latestDate = fedMetric?.latestDate ?: "--",
            description = if (fedDelta >= 0.0) "资产端扩张，向水池注入基础美元" else "QT 缩表中，资产端持续回笼流动性"
        )
        val tgaValve = ValveFlow(
            id = "tga",
            title = "财政部账户 (TGA)",
            currentBillions = tgaMetric?.latestValue ?: 0.0,
            deltaBillions = tgaDelta,
            isInjectingToMarket = tgaDelta <= 0.0,
            latestDate = tgaMetric?.latestDate ?: "--",
            description = if (tgaDelta <= 0.0) "财政部支出大于发债，TGA 下降释放现金" else "财政部发债抽水，TGA 升高吸走市场流动性"
        )
        val rrpValve = ValveFlow(
            id = "rrp",
            title = "隔夜逆回购 (ON RRP)",
            currentBillions = rrpMetric?.latestValue ?: 0.0,
            deltaBillions = rrpDelta,
            isInjectingToMarket = rrpDelta <= 0.0,
            latestDate = rrpMetric?.latestDate ?: "--",
            description = if (rrpDelta <= 0.0) "逆回购蓄水池泄洪，货基资金回流市场" else "资金回流联储工具，锁住部分超额流动性"
        )

        // Dimension 1: Net Liquidity Momentum & Level (35%)
        val netScore = computeNetLiquidityScore(netDelta, netPct1Y)

        // Dimension 2: Money Market & Bank Reserves (25%)
        val reservesB = metricsMap[SeriesId.RESERVES]?.latestValue
        val spreadBps = metricsMap[SeriesId.SOFR_EFFR_SPREAD]?.latestValue
        val moneyMarketScore = computeMoneyMarketScore(reservesB, spreadBps)

        // Dimension 3: Treasury Curve & Bond Volatility (20%)
        val t10y2y = metricsMap[SeriesId.T10Y2Y]?.latestValue
        val moveVal = metricsMap[SeriesId.MOVE]?.latestValue
        val curveVolScore = computeCurveVolScore(t10y2y, moveVal)

        // Dimension 4: Credit Spreads & Financial Conditions (20%)
        val hyOasBps = metricsMap[SeriesId.HY_OAS]?.latestValue
        val nfci = metricsMap[SeriesId.NFCI]?.latestValue
        val creditScore = computeCreditScore(hyOasBps, nfci)

        val compositeScore = (
            netScore * 0.35 +
                moneyMarketScore * 0.25 +
                curveVolScore * 0.20 +
                creditScore * 0.20
            ).roundToInt().coerceIn(0, 100)

        val regime = when {
            compositeScore >= 72 -> LiquidityRegime.ABUNDANT
            compositeScore >= 52 -> LiquidityRegime.NEUTRAL
            compositeScore >= 34 -> LiquidityRegime.TIGHTENING
            else -> LiquidityRegime.STRESS
        }

        val dimensions = listOf(
            DimensionHealth(
                key = "net_liq",
                title = "美元净流动性",
                score = netScore,
                weightPercent = 35,
                statusLabel = scoreToLabel(netScore),
                primaryMetric = formatTrillions(netVal),
                deltaMetric = "${formatSignedBillions(netDelta)} (${timeframe.label})",
                commentary = "1Y 分位 ${netPct1Y}% · WALCL - TGA - RRP"
            ),
            DimensionHealth(
                key = "money_mkt",
                title = "货币市场与准备金",
                score = moneyMarketScore,
                weightPercent = 25,
                statusLabel = scoreToLabel(moneyMarketScore),
                primaryMetric = spreadBps?.let { String.format("%+.1f bps", it) } ?: "--",
                deltaMetric = reservesB?.let { "准备金 ${formatTrillions(it)}" } ?: "准备金 --",
                commentary = if ((spreadBps ?: 0.0) > 8.0) "SOFR 利差偏高，注意回购融资摩擦" else "隔夜资金面平稳，准备金充裕"
            ),
            DimensionHealth(
                key = "curve_vol",
                title = "美债曲线与波动",
                score = curveVolScore,
                weightPercent = 20,
                statusLabel = scoreToLabel(curveVolScore),
                primaryMetric = moveVal?.let { String.format("MOVE %.1f", it) } ?: "--",
                deltaMetric = t10y2y?.let { String.format("10Y-2Y %+.2f%%", it) } ?: "10Y-2Y --",
                commentary = if ((t10y2y ?: 0.0) < 0.0) "收益率曲线倒挂，期限溢价承压" else "曲线正斜率，债市波动处于可控区间"
            ),
            DimensionHealth(
                key = "credit_fci",
                title = "信用利差与金融条件",
                score = creditScore,
                weightPercent = 20,
                statusLabel = scoreToLabel(creditScore),
                primaryMetric = hyOasBps?.let { String.format("OAS %.0f bps", it) } ?: "--",
                deltaMetric = nfci?.let { String.format("NFCI %+.2f", it) } ?: "NFCI --",
                commentary = if ((nfci ?: 0.0) <= 0.0) "NFCI 低于零轴，整体金融环境偏宽松" else "NFCI 高于零轴，金融条件收紧"
            )
        )

        val somaTsy = metricsMap[SeriesId.SOMA_TREASURY]?.latestValue
        val somaMbs = metricsMap[SeriesId.SOMA_MBS]?.latestValue
        val lastSync = syncStatuses.maxOfOrNull { it.lastSyncMillis } ?: 0L

        return LiquidityDashboardSnapshot(
            compositeScore = compositeScore,
            regime = regime,
            netLiquidityBillions = netVal,
            netLiquidityDeltaBillions = netDelta,
            netLiquidityPercentile1Y = netPct1Y,
            latestNetDate = netMetric?.latestDate ?: "--",
            fedAssetsValve = fedValve,
            tgaValve = tgaValve,
            rrpValve = rrpValve,
            dimensions = dimensions,
            metrics = metricsMap,
            somaTreasuryBillions = somaTsy,
            somaMbsBillions = somaMbs,
            sourceStatuses = syncStatuses.map {
                SourceHealth(
                    sourceKey = it.sourceKey,
                    sourceLabel = it.sourceLabel,
                    latestDate = it.latestObservationDate,
                    isSuccess = it.isSuccess,
                    message = it.message
                )
            },
            lastSyncMillis = lastSync
        )
    }

    private fun computeNetLiquiditySeries(
        fed: List<SeriesPoint>,
        tga: List<SeriesPoint>,
        rrp: List<SeriesPoint>
    ): List<SeriesPoint> {
        if (fed.isEmpty() || tga.isEmpty() || rrp.isEmpty()) return emptyList()
        val fedMap = fed.associateBy({ it.dateIso }, { it.value })
        val tgaMap = tga.associateBy({ it.dateIso }, { it.value })
        val rrpMap = rrp.associateBy({ it.dateIso }, { it.value })

        val allDates = (fedMap.keys + tgaMap.keys + rrpMap.keys).sorted()
        var lastFed: Double? = null
        var lastTga: Double? = null
        var lastRrp: Double? = null

        val result = mutableListOf<SeriesPoint>()
        for (date in allDates) {
            fedMap[date]?.let { lastFed = it }
            tgaMap[date]?.let { lastTga = it }
            rrpMap[date]?.let { lastRrp = it }
            val f = lastFed
            val t = lastTga
            val r = lastRrp
            if (f != null && t != null && r != null) {
                result.add(
                    SeriesPoint(
                        dateIso = date,
                        value = f - t - r,
                        source = "WALCL - TGA - RRP"
                    )
                )
            }
        }
        return result
    }

    private fun computeSofrEffrSpreadSeries(
        sofr: List<SeriesPoint>,
        effr: List<SeriesPoint>
    ): List<SeriesPoint> {
        val effrMap = effr.associateBy({ it.dateIso }, { it.value })
        return sofr.mapNotNull { s ->
            val e = effrMap[s.dateIso] ?: return@mapNotNull null
            SeriesPoint(
                dateIso = s.dateIso,
                value = (s.value - e) * 100.0, // bps
                source = "NY Fed SOFR - EFFR"
            )
        }
    }

    private fun computeRealizedTreasuryVol(dgs10: List<SeriesPoint>): List<SeriesPoint> {
        if (dgs10.size < 22) return emptyList()
        val result = mutableListOf<SeriesPoint>()
        val dailyDiffsBps = (1 until dgs10.size).map { idx ->
            (dgs10[idx].value - dgs10[idx - 1].value) * 100.0
        }
        for (i in 20 until dgs10.size) {
            val window = dailyDiffsBps.subList(i - 20, i)
            val mean = window.average()
            val variance = window.map { (it - mean) * (it - mean) }.average()
            val annualizedBps = sqrt(variance) * sqrt(252.0)
            result.add(
                SeriesPoint(
                    dateIso = dgs10[i].dateIso,
                    value = annualizedBps,
                    source = "DGS10 已实现波动率 (bps)"
                )
            )
        }
        return result
    }

    private fun computeNetLiquidityScore(deltaBillions: Double, percentile1Y: Int): Int {
        // Momentum +/-250B maps cleanly around 50..90; 1Y level anchors baseline
        val momentumScore = (55.0 + (deltaBillions / 12.0)).coerceIn(15.0, 95.0)
        val levelScore = (30.0 + percentile1Y * 0.65).coerceIn(20.0, 95.0)
        return (momentumScore * 0.6 + levelScore * 0.4).roundToInt().coerceIn(0, 100)
    }

    private fun computeMoneyMarketScore(reservesB: Double?, spreadBps: Double?): Int {
        val reserveSub = when {
            reservesB == null -> 60.0
            reservesB >= 3400.0 -> 90.0
            reservesB >= 3000.0 -> 72.0 + ((reservesB - 3000.0) / 400.0) * 18.0
            reservesB >= 2600.0 -> 40.0 + ((reservesB - 2600.0) / 400.0) * 32.0
            else -> 20.0
        }
        val spreadAbs = abs(spreadBps ?: 0.0)
        val spreadSub = when {
            spreadAbs <= 3.0 -> 92.0
            spreadAbs <= 8.0 -> 75.0 - ((spreadAbs - 3.0) / 5.0) * 15.0
            spreadAbs <= 15.0 -> 45.0 - ((spreadAbs - 8.0) / 7.0) * 20.0
            else -> 15.0
        }
        return (reserveSub * 0.55 + spreadSub * 0.45).roundToInt().coerceIn(0, 100)
    }

    private fun computeCurveVolScore(t10y2y: Double?, moveVal: Double?): Int {
        val curveSub = when {
            t10y2y == null -> 55.0
            t10y2y >= 0.40 -> 88.0
            t10y2y >= 0.0 -> 68.0 + (t10y2y / 0.40) * 20.0
            t10y2y >= -0.50 -> 42.0 + ((t10y2y + 0.50) / 0.50) * 26.0
            else -> 22.0
        }
        val moveSub = when {
            moveVal == null -> 60.0
            moveVal <= 85.0 -> 90.0
            moveVal <= 110.0 -> 68.0 + ((110.0 - moveVal) / 25.0) * 22.0
            moveVal <= 135.0 -> 38.0 + ((135.0 - moveVal) / 25.0) * 30.0
            else -> 18.0
        }
        return (curveSub * 0.45 + moveSub * 0.55).roundToInt().coerceIn(0, 100)
    }

    private fun computeCreditScore(hyOasBps: Double?, nfci: Double?): Int {
        val oasSub = when {
            hyOasBps == null -> 60.0
            hyOasBps <= 320.0 -> 90.0
            hyOasBps <= 420.0 -> 68.0 + ((420.0 - hyOasBps) / 100.0) * 22.0
            hyOasBps <= 550.0 -> 38.0 + ((550.0 - hyOasBps) / 130.0) * 30.0
            else -> 15.0
        }
        val nfciSub = when {
            nfci == null -> 60.0
            nfci <= -0.35 -> 92.0
            nfci <= 0.0 -> 68.0 + ((-nfci) / 0.35) * 24.0
            nfci <= 0.35 -> 38.0 + ((0.35 - nfci) / 0.35) * 30.0
            else -> 15.0
        }
        return (oasSub * 0.5 + nfciSub * 0.5).roundToInt().coerceIn(0, 100)
    }

    private fun scoreToLabel(score: Int): String = when {
        score >= 72 -> "充裕"
        score >= 52 -> "均衡"
        score >= 34 -> "趋紧"
        else -> "预警"
    }

    companion object {
        fun formatTrillions(billions: Double): String {
            return String.format("$%.2fT", billions / 1000.0)
        }

        fun formatBillions(billions: Double): String {
            return String.format("$%.0fB", billions)
        }

        fun formatSignedBillions(deltaBillions: Double): String {
            return if (deltaBillions >= 0.0) {
                String.format("+$%.0fB", deltaBillions)
            } else {
                String.format("-$%.0fB", abs(deltaBillions))
            }
        }
    }
}
