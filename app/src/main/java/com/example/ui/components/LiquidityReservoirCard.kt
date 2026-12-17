package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.LiquidityEngine
import com.example.domain.Timeframe
import com.example.domain.ValveFlow
import com.example.ui.theme.CoralStress
import com.example.ui.theme.CoralStressDim
import com.example.ui.theme.GlacierCyan
import com.example.ui.theme.LiquidityEmerald
import com.example.ui.theme.LiquidityEmeraldDim
import com.example.ui.theme.MonoMetricLarge
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalObsidian
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun LiquidityReservoirCard(
    netLiquidityBillions: Double,
    netDeltaBillions: Double,
    percentile1Y: Int,
    timeframe: Timeframe,
    fedValve: ValveFlow,
    tgaValve: ValveFlow,
    rrpValve: ValveFlow,
    modifier: Modifier = Modifier
) {
    val isExpanding = netDeltaBillions >= 0.0
    val deltaColor = if (isExpanding) LiquidityEmerald else CoralStress

    // Map net liquidity ($4.8T..$6.8T or 1Y percentile) to 22%..86% tank fill level
    val targetFill = (0.24f + (percentile1Y / 100f) * 0.62f).coerceIn(0.20f, 0.88f)
    val animatedFill by animateFloatAsState(
        targetValue = targetFill,
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "tankLevel"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "waveMotion")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = TerminalSurface,
        border = BorderStroke(1.dp, TerminalBorder)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = "美元净流动性蓄水池",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "NET LIQUIDITY = WALCL - TGA - ON RRP",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isExpanding) LiquidityEmeraldDim else CoralStressDim,
                    border = BorderStroke(1.dp, deltaColor.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isExpanding) {
                                Icons.AutoMirrored.Filled.TrendingUp
                            } else {
                                Icons.AutoMirrored.Filled.TrendingDown
                            },
                            contentDescription = if (isExpanding) "净注水" else "净抽水",
                            tint = deltaColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${timeframe.label} ${LiquidityEngine.formatSignedBillions(netDeltaBillions)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = deltaColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Animated Water Tank Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Tank obsidian glass background
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(TerminalObsidian, Color(0xFF0C1422))
                        )
                    )

                    // Horizontal ruler lines (25%, 50%, 75%)
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                        val y = size.height * frac
                        drawLine(
                            color = TerminalBorder.copy(alpha = 0.65f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dashEffect
                        )
                    }

                    val baseWaterY = size.height * (1f - animatedFill)
                    val amplitude = 6.dp.toPx()

                    // Back wave
                    val backPath = Path().apply {
                        moveTo(0f, size.height)
                        lineTo(0f, baseWaterY)
                        val steps = 48
                        for (i in 0..steps) {
                            val x = size.width * (i.toFloat() / steps)
                            val angle = (x / size.width) * 2.4f * PI.toFloat() - wavePhase * 0.85f
                            val y = baseWaterY + sin(angle) * (amplitude * 0.8f) - 3.dp.toPx()
                            lineTo(x, y)
                        }
                        lineTo(size.width, size.height)
                        close()
                    }
                    drawPath(
                        path = backPath,
                        color = GlacierCyan.copy(alpha = 0.24f)
                    )

                    // Front primary wave
                    val frontPath = Path().apply {
                        moveTo(0f, size.height)
                        lineTo(0f, baseWaterY)
                        val steps = 48
                        for (i in 0..steps) {
                            val x = size.width * (i.toFloat() / steps)
                            val angle = (x / size.width) * 2.0f * PI.toFloat() + wavePhase
                            val y = baseWaterY + sin(angle) * amplitude
                            lineTo(x, y)
                        }
                        lineTo(size.width, size.height)
                        close()
                    }
                    drawPath(
                        path = frontPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                if (isExpanding) LiquidityEmerald.copy(alpha = 0.72f) else GlacierCyan.copy(alpha = 0.68f),
                                Color(0xFF0A3248).copy(alpha = 0.90f)
                            ),
                            startY = baseWaterY,
                            endY = size.height
                        )
                    )

                    // Bright water surface line
                    val surfacePath = Path().apply {
                        val steps = 48
                        for (i in 0..steps) {
                            val x = size.width * (i.toFloat() / steps)
                            val angle = (x / size.width) * 2.0f * PI.toFloat() + wavePhase
                            val y = baseWaterY + sin(angle) * amplitude
                            if (i == 0) moveTo(x, y) else lineTo(x, y)
                        }
                    }
                    drawPath(
                        path = surfacePath,
                        color = if (isExpanding) LiquidityEmerald else GlacierCyan,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                    )
                }

                // Tank foreground overlay metrics
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "1Y 水位分位 $percentile1Y%",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = if (isExpanding) "● 注水扩张中" else "● 抽水收缩中",
                            style = MaterialTheme.typography.labelMedium,
                            color = deltaColor
                        )
                    }

                    Column {
                        Text(
                            text = LiquidityEngine.formatTrillions(netLiquidityBillions),
                            style = MonoMetricLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "${LiquidityEngine.formatBillions(netLiquidityBillions)} · 基础美元净存量",
                            style = MonoMetricSmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Three Liquidity Valve Indicators (Fed Assets, TGA, ON RRP)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ValveBadge(
                    label = "联储资产",
                    valueText = LiquidityEngine.formatTrillions(fedValve.currentBillions),
                    deltaText = LiquidityEngine.formatSignedBillions(fedValve.deltaBillions),
                    injecting = fedValve.isInjectingToMarket,
                    modifier = Modifier.weight(1f)
                )
                ValveBadge(
                    label = "财政部 TGA",
                    valueText = LiquidityEngine.formatBillions(tgaValve.currentBillions),
                    deltaText = LiquidityEngine.formatSignedBillions(tgaValve.deltaBillions),
                    injecting = tgaValve.isInjectingToMarket,
                    modifier = Modifier.weight(1f)
                )
                ValveBadge(
                    label = "逆回购 RRP",
                    valueText = LiquidityEngine.formatBillions(rrpValve.currentBillions),
                    deltaText = LiquidityEngine.formatSignedBillions(rrpValve.deltaBillions),
                    injecting = rrpValve.isInjectingToMarket,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ValveBadge(
    label: String,
    valueText: String,
    deltaText: String,
    injecting: Boolean,
    modifier: Modifier = Modifier
) {
    val flowColor = if (injecting) LiquidityEmerald else CoralStress
    val flowTag = if (injecting) "注水" else "抽水"
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = TerminalSurfaceElevated,
        border = BorderStroke(1.dp, TerminalBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Text(
                    text = flowTag,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = flowColor
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = valueText,
                style = MonoMetricSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )
            Text(
                text = deltaText,
                style = MaterialTheme.typography.labelSmall,
                color = flowColor
            )
        }
    }
}
