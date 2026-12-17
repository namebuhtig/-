package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.domain.LiquidityDashboardSnapshot
import com.example.domain.SeriesId
import com.example.ui.components.InteractiveChartCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralStress
import com.example.ui.theme.GlacierCyan
import com.example.ui.theme.LiquidityEmerald
import com.example.ui.theme.MacroViolet
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun StressScreen(
    snapshot: LiquidityDashboardSnapshot,
    modifier: Modifier = Modifier
) {
    val sofr = snapshot.metrics[SeriesId.SOFR]
    val effr = snapshot.metrics[SeriesId.EFFR]
    val spread = snapshot.metrics[SeriesId.SOFR_EFFR_SPREAD]
    val t10y2y = snapshot.metrics[SeriesId.T10Y2Y]
    val t10y3m = snapshot.metrics[SeriesId.T10Y3M]
    val us10y = snapshot.metrics[SeriesId.US10Y]
    val us2y = snapshot.metrics[SeriesId.US2Y]
    val move = snapshot.metrics[SeriesId.MOVE]
    val hyOas = snapshot.metrics[SeriesId.HY_OAS]
    val nfci = snapshot.metrics[SeriesId.NFCI]

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Section 1: Money Market Stress
        item {
            Text(
                text = "货币市场资金压力 (SOFR / EFFR)",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RateSnapshotTile(
                    label = "SOFR 隔夜担保",
                    value = sofr?.latestValue?.let { String.format("%.2f%%", it) } ?: "--",
                    date = sofr?.latestDate ?: "--",
                    accentColor = GlacierCyan,
                    modifier = Modifier.weight(1f)
                )
                RateSnapshotTile(
                    label = "EFFR 联邦基金",
                    value = effr?.latestValue?.let { String.format("%.2f%%", it) } ?: "--",
                    date = effr?.latestDate ?: "--",
                    accentColor = LiquidityEmerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            InteractiveChartCard(
                title = "SOFR - EFFR 融资利差",
                subtitle = "利差飙升代表国债抵押回购市场出现现金紧缺",
                points = spread?.history.orEmpty(),
                accentColor = AmberWarning,
                valueFormatter = { String.format("%+.1f bps", it) },
                deltaFormatter = { String.format("%+.1f bps", it) },
                thresholdValue = 10.0,
                thresholdLabel = "压力警报 +10 bps",
                thresholdColor = CoralStress
            )
        }

        // Section 2: Treasury Curve & Volatility
        item {
            Text(
                text = "美债收益率曲线与波动率",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RateSnapshotTile(
                    label = "10Y 美债收益率",
                    value = us10y?.latestValue?.let { String.format("%.2f%%", it) } ?: "--",
                    date = "2Y: ${us2y?.latestValue?.let { String.format("%.2f%%", it) } ?: "--"}",
                    accentColor = GlacierCyan,
                    modifier = Modifier.weight(1f)
                )
                RateSnapshotTile(
                    label = "10Y - 3M 利差",
                    value = t10y3m?.latestValue?.let { String.format("%+.2f%%", it) } ?: "--",
                    date = t10y3m?.latestDate ?: "--",
                    accentColor = if ((t10y3m?.latestValue ?: 0.0) < 0.0) CoralStress else LiquidityEmerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            InteractiveChartCard(
                title = "10Y - 2Y 美债期限利差",
                subtitle = "负值代表曲线倒挂，正值陡峭化反映再定价",
                points = t10y2y?.history.orEmpty(),
                accentColor = GlacierCyan,
                valueFormatter = { String.format("%+.2f%%", it) },
                deltaFormatter = { String.format("%+.2f%%", it) },
                thresholdValue = 0.0,
                thresholdLabel = "倒挂零轴 0.00%",
                thresholdColor = CoralStress
            )
        }

        item {
            val moveSource = move?.source ?: "ICE/Market ^MOVE"
            InteractiveChartCard(
                title = "美债市场波动率 (MOVE)",
                subtitle = "数据源: $moveSource · 债市波动率高于 110 压制抵押品杠杆",
                points = move?.history.orEmpty(),
                accentColor = MacroViolet,
                valueFormatter = { String.format("%.1f", it) },
                deltaFormatter = { String.format("%+.1f", it) },
                thresholdValue = 110.0,
                thresholdLabel = "高波动警戒 110",
                thresholdColor = AmberWarning
            )
        }

        // Section 3: Credit Spreads & Financial Conditions
        item {
            Text(
                text = "信用利差与金融条件指数",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
        }

        item {
            InteractiveChartCard(
                title = "美国高收益债信用利差 (HY OAS)",
                subtitle = "ICE BofA HY OAS · 利差走阔预示企业信用风险升温",
                points = hyOas?.history.orEmpty(),
                accentColor = CoralStress,
                valueFormatter = { String.format("%.0f bps", it) },
                deltaFormatter = { String.format("%+.0f bps", it) },
                thresholdValue = 450.0,
                thresholdLabel = "压力线 450 bps",
                thresholdColor = CoralStress
            )
        }

        item {
            InteractiveChartCard(
                title = "芝加哥联储金融条件指数 (NFCI)",
                subtitle = "负值代表金融条件比历史均值更宽松，正值代表收紧",
                points = nfci?.history.orEmpty(),
                accentColor = LiquidityEmerald,
                valueFormatter = { String.format("%+.2f", it) },
                deltaFormatter = { String.format("%+.2f", it) },
                thresholdValue = 0.0,
                thresholdLabel = "紧缩零轴 0.00",
                thresholdColor = AmberWarning
            )
        }
    }
}

@Composable
private fun RateSnapshotTile(
    label: String,
    value: String,
    date: String,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = TerminalSurface,
        border = BorderStroke(1.dp, TerminalBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MonoMetricMedium,
                color = accentColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = date,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}
