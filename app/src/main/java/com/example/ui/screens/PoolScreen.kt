package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.domain.LiquidityDashboardSnapshot
import com.example.domain.LiquidityEngine
import com.example.domain.SeriesId
import com.example.ui.components.InteractiveChartCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralStress
import com.example.ui.theme.GlacierCyan
import com.example.ui.theme.LiquidityEmerald
import com.example.ui.theme.MacroViolet
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun PoolScreen(
    snapshot: LiquidityDashboardSnapshot,
    modifier: Modifier = Modifier
) {
    val netHistory = snapshot.metrics[SeriesId.NET_LIQUIDITY]?.history.orEmpty()
    val fedHistory = snapshot.metrics[SeriesId.FED_ASSETS]?.history.orEmpty()
    val tgaHistory = snapshot.metrics[SeriesId.TGA]?.history.orEmpty()
    val rrpHistory = snapshot.metrics[SeriesId.ON_RRP]?.history.orEmpty()
    val reservesHistory = snapshot.metrics[SeriesId.RESERVES]?.history.orEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            InteractiveChartCard(
                title = "美元净流动性总水位 (Net Liquidity)",
                subtitle = "WALCL - TGA - ON RRP · 基础美元供给净存量",
                points = netHistory,
                accentColor = LiquidityEmerald,
                valueFormatter = { LiquidityEngine.formatTrillions(it) },
                deltaFormatter = { LiquidityEngine.formatSignedBillions(it) }
            )
        }

        item {
            InteractiveChartCard(
                title = "银行体系准备金余额 (WRESBAL)",
                subtitle = "3.0T 为美联储充裕准备金框架警戒下限",
                points = reservesHistory,
                accentColor = GlacierCyan,
                valueFormatter = { LiquidityEngine.formatTrillions(it) },
                deltaFormatter = { LiquidityEngine.formatSignedBillions(it) },
                thresholdValue = 3000.0,
                thresholdLabel = "警戒线 $3.00T",
                thresholdColor = AmberWarning
            )
        }

        item {
            InteractiveChartCard(
                title = "美联储总资产 (WALCL)",
                subtitle = "央行资产负债表规模 · 进水总阀门",
                points = fedHistory,
                accentColor = MacroViolet,
                valueFormatter = { LiquidityEngine.formatTrillions(it) },
                deltaFormatter = { LiquidityEngine.formatSignedBillions(it) }
            )
        }

        // SOMA Holdings Breakdown Card
        if (snapshot.somaTreasuryBillions != null && snapshot.somaMbsBillions != null) {
            item {
                SomaBreakdownCard(
                    tsyBillions = snapshot.somaTreasuryBillions,
                    mbsBillions = snapshot.somaMbsBillions
                )
            }
        }

        item {
            InteractiveChartCard(
                title = "财政部一般账户 (TGA 余额)",
                subtitle = "US Treasury DTS · TGA 上升代表发债抽水",
                points = tgaHistory,
                accentColor = CoralStress,
                valueFormatter = { LiquidityEngine.formatBillions(it) },
                deltaFormatter = { LiquidityEngine.formatSignedBillions(it) },
                thresholdValue = 800.0,
                thresholdLabel = "高水位线 $800B",
                thresholdColor = AmberWarning
            )
        }

        item {
            InteractiveChartCard(
                title = "隔夜逆回购 (ON RRP)",
                subtitle = "NY Fed RRP · 余额回落代表资金释放回市场",
                points = rrpHistory,
                accentColor = GlacierCyan,
                valueFormatter = { LiquidityEngine.formatBillions(it) },
                deltaFormatter = { LiquidityEngine.formatSignedBillions(it) }
            )
        }
    }
}

@Composable
private fun SomaBreakdownCard(
    tsyBillions: Double,
    mbsBillions: Double
) {
    val total = (tsyBillions + mbsBillions).coerceAtLeast(1.0)
    val tsyFrac = (tsyBillions / total).toFloat().coerceIn(0.05f, 0.95f)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = TerminalSurface,
        border = BorderStroke(1.dp, TerminalBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "NY Fed SOMA 持仓结构",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                text = "美国国债 vs 机构抵押支持证券 (MBS)",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(TerminalSurfaceBright)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(tsyFrac)
                        .background(GlacierCyan)
                )
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth()
                        .background(MacroViolet)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "美债 ${LiquidityEngine.formatTrillions(tsyBillions)} (${String.format("%.1f%%", tsyFrac * 100)})",
                    style = MonoMetricSmall,
                    color = GlacierCyan
                )
                Text(
                    text = "MBS ${LiquidityEngine.formatTrillions(mbsBillions)}",
                    style = MonoMetricSmall,
                    color = TextSecondary
                )
            }
        }
    }
}
