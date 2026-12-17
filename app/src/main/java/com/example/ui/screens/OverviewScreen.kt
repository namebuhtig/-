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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.DimensionHealth
import com.example.domain.LiquidityDashboardSnapshot
import com.example.domain.Timeframe
import com.example.ui.TerminalTab
import com.example.ui.components.HealthScoreGaugeCard
import com.example.ui.components.LiquidityReservoirCard
import com.example.ui.components.scoreColor
import com.example.ui.theme.LiquidityEmerald
import com.example.ui.theme.MacroViolet
import com.example.ui.theme.MacroVioletDim
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalObsidian
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceBright
import com.example.ui.theme.TerminalSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun OverviewScreen(
    snapshot: LiquidityDashboardSnapshot,
    timeframe: Timeframe,
    onShowScoreBreakdown: () -> Unit,
    onNavigateTab: (TerminalTab) -> Unit,
    onQuickAiBrief: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HealthScoreGaugeCard(
                score = snapshot.compositeScore,
                regime = snapshot.regime,
                latestDate = snapshot.latestNetDate,
                onShowBreakdown = onShowScoreBreakdown
            )
        }

        item {
            LiquidityReservoirCard(
                netLiquidityBillions = snapshot.netLiquidityBillions,
                netDeltaBillions = snapshot.netLiquidityDeltaBillions,
                percentile1Y = snapshot.netLiquidityPercentile1Y,
                timeframe = timeframe,
                fedValve = snapshot.fedAssetsValve,
                tgaValve = snapshot.tgaValve,
                rrpValve = snapshot.rrpValve
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "四大流动性维度监控",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = "点击卡片查看分项曲线",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }

        item {
            val dims = snapshot.dimensions
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                dims.chunked(2).forEach { rowDims ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowDims.forEach { dim ->
                            val targetTab = if (dim.key == "net_liq") TerminalTab.POOL else TerminalTab.STRESS
                            DimensionSignalCard(
                                dimension = dim,
                                onClick = { onNavigateTab(targetTab) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = TerminalSurface,
                border = BorderStroke(1.dp, MacroViolet.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MacroVioletDim
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = "AI 宏观解读",
                                tint = MacroViolet,
                                modifier = Modifier
                                    .padding(6.dp)
                                    .size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AI 宏观流动性简报",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "基于当前官方实时数据进行流式归因",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onQuickAiBrief,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("overview_ai_brief_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LiquidityEmerald,
                            contentColor = TerminalObsidian
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "一键生成今日流动性简报",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = TerminalSurfaceElevated,
                border = BorderStroke(1.dp, TerminalBorder)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "数据来源：NY Fed Markets API、美国财政部 DTS 及 FRED 官方公开序列，仅供宏观研究参考。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun DimensionSignalCard(
    dimension: DimensionHealth,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = scoreColor(dimension.score)
    Surface(
        onClick = onClick,
        modifier = modifier.testTag("dimension_card_${dimension.key}"),
        shape = MaterialTheme.shapes.medium,
        color = TerminalSurface,
        border = BorderStroke(1.dp, TerminalBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dimension.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary,
                    maxLines = 1
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accent.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = "${dimension.statusLabel} ${dimension.score}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = dimension.primaryMetric,
                style = MonoMetricMedium,
                color = TextPrimary
            )
            Text(
                text = dimension.deltaMetric,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { (dimension.score / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
                color = accent,
                trackColor = TerminalSurfaceBright
            )
        }
    }
}
