package com.example.domain

enum class SeriesId(val key: String, val unitLabel: String, val displayName: String) {
    FED_ASSETS("WALCL", "十亿美元", "美联储总资产 (WALCL)"),
    TGA("TGA", "十亿美元", "财政部一般账户 (TGA)"),
    ON_RRP("ON_RRP", "十亿美元", "隔夜逆回购 (ON RRP)"),
    NET_LIQUIDITY("NET_LIQ", "十亿美元", "美元净流动性"),
    RESERVES("WRESBAL", "十亿美元", "银行准备金余额"),
    SOFR("SOFR", "%", "担保隔夜融资利率 (SOFR)"),
    EFFR("EFFR", "%", "有效联邦基金利率 (EFFR)"),
    SOFR_EFFR_SPREAD("SOFR_EFFR", "bps", "SOFR - EFFR 利差"),
    T10Y2Y("T10Y2Y", "%", "10Y - 2Y 美债利差"),
    T10Y3M("T10Y3M", "%", "10Y - 3M 美债利差"),
    US10Y("DGS10", "%", "10年期美债收益率"),
    US2Y("DGS2", "%", "2年期美债收益率"),
    MOVE("MOVE", "pt", "美债波动率指数 (MOVE)"),
    HY_OAS("HY_OAS", "bps", "高收益债信用利差 (HY OAS)"),
    NFCI("NFCI", "idx", "芝加哥联储金融条件 (NFCI)"),
    SOMA_TREASURY("SOMA_TSY", "十亿美元", "SOMA 美债持仓"),
    SOMA_MBS("SOMA_MBS", "十亿美元", "SOMA MBS 持仓")
}

enum class Timeframe(val label: String, val days: Int) {
    M1("1M", 30),
    M3("3M", 90),
    M6("6M", 180),
    Y1("1Y", 365)
}

enum class LiquidityRegime(
    val titleZh: String,
    val subtitleZh: String,
    val badgeCode: String
) {
    ABUNDANT("流动性充裕", "美元净水池扩张，资金面宽松顺畅", "ABUNDANT"),
    NEUTRAL("中性均衡", "水池水位稳健，各阀门基本对冲", "BALANCED"),
    TIGHTENING("边际趋紧", "抽水或利率摩擦升温，需跟踪缓冲消耗", "TIGHTENING"),
    STRESS("流动性警报", "准备金或货币市场出现明显压力信号", "STRESS")
}

data class SeriesPoint(
    val dateIso: String,
    val value: Double,
    val source: String
)

data class ValveFlow(
    val id: String,
    val title: String,
    val currentBillions: Double,
    val deltaBillions: Double,
    val isInjectingToMarket: Boolean,
    val latestDate: String,
    val description: String
)

data class DimensionHealth(
    val key: String,
    val title: String,
    val score: Int,
    val weightPercent: Int,
    val statusLabel: String,
    val primaryMetric: String,
    val deltaMetric: String,
    val commentary: String
)

data class MetricSnapshot(
    val seriesId: SeriesId,
    val latestValue: Double?,
    val previousValue: Double?,
    val periodDelta: Double?,
    val latestDate: String?,
    val source: String?,
    val history: List<SeriesPoint>
)

data class SourceHealth(
    val sourceKey: String,
    val sourceLabel: String,
    val latestDate: String,
    val isSuccess: Boolean,
    val message: String
)

data class LiquidityDashboardSnapshot(
    val compositeScore: Int,
    val regime: LiquidityRegime,
    val netLiquidityBillions: Double,
    val netLiquidityDeltaBillions: Double,
    val netLiquidityPercentile1Y: Int,
    val latestNetDate: String,
    val fedAssetsValve: ValveFlow,
    val tgaValve: ValveFlow,
    val rrpValve: ValveFlow,
    val dimensions: List<DimensionHealth>,
    val metrics: Map<SeriesId, MetricSnapshot>,
    val somaTreasuryBillions: Double?,
    val somaMbsBillions: Double?,
    val sourceStatuses: List<SourceHealth>,
    val lastSyncMillis: Long
)
