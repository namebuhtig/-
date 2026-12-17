package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.LiquidityRegime
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningDim
import com.example.ui.theme.CoralStress
import com.example.ui.theme.CoralStressDim
import com.example.ui.theme.GlacierCyan
import com.example.ui.theme.GlacierCyanDim
import com.example.ui.theme.LiquidityEmerald
import com.example.ui.theme.LiquidityEmeraldDim
import com.example.ui.theme.MonoMetricLarge
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceBright
import com.example.ui.theme.TerminalSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.cos
import kotlin.math.sin

fun regimeAccentColor(regime: LiquidityRegime): Color = when (regime) {
    LiquidityRegime.ABUNDANT -> LiquidityEmerald
    LiquidityRegime.NEUTRAL -> GlacierCyan
    LiquidityRegime.TIGHTENING -> AmberWarning
    LiquidityRegime.STRESS -> CoralStress
}

fun regimeContainerColor(regime: LiquidityRegime): Color = when (regime) {
    LiquidityRegime.ABUNDANT -> LiquidityEmeraldDim
    LiquidityRegime.NEUTRAL -> GlacierCyanDim
    LiquidityRegime.TIGHTENING -> AmberWarningDim
    LiquidityRegime.STRESS -> CoralStressDim
}

fun scoreColor(score: Int): Color = when {
    score >= 72 -> LiquidityEmerald
    score >= 52 -> GlacierCyan
    score >= 34 -> AmberWarning
    else -> CoralStress
}

@Composable
fun HealthScoreGaugeCard(
    score: Int,
    regime: LiquidityRegime,
    latestDate: String,
    onShowBreakdown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedScore by animateFloatAsState(
        targetValue = score.toFloat(),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "scoreGauge"
    )
    val accent = regimeAccentColor(regime)
    val containerTint = regimeContainerColor(regime)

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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "综合流动性指数",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "COMPOSITE REGIME · $latestDate",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                Surface(
                    onClick = onShowBreakdown,
                    modifier = Modifier.testTag("score_breakdown_button"),
                    shape = RoundedCornerShape(12.dp),
                    color = TerminalSurfaceElevated,
                    border = BorderStroke(1.dp, TerminalBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Analytics,
                            contentDescription = "查看评分拆解",
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "评分拆解",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(144.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(144.dp)) {
                        val strokePx = 12.dp.toPx()
                        val pad = strokePx / 2f + 6.dp.toPx()
                        val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                        val topLeft = Offset(pad, pad)
                        val startAngle = 145f
                        val totalSweep = 250f

                        // Background track
                        drawArc(
                            color = TerminalSurfaceBright,
                            startAngle = startAngle,
                            sweepAngle = totalSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )

                        // Zone tick segments subtle hint
                        val activeSweep = (animatedScore / 100f).coerceIn(0f, 1f) * totalSweep
                        drawArc(
                            brush = Brush.sweepGradient(
                                0.0f to CoralStress,
                                0.35f to AmberWarning,
                                0.65f to GlacierCyan,
                                1.0f to LiquidityEmerald
                            ),
                            startAngle = startAngle,
                            sweepAngle = activeSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )

                        // Indicator dot at tip
                        val tipAngleRad = Math.toRadians((startAngle + activeSweep).toDouble())
                        val radius = arcSize.width / 2f
                        val cx = size.width / 2f + (radius * cos(tipAngleRad)).toFloat()
                        val cy = size.height / 2f + (radius * sin(tipAngleRad)).toFloat()
                        drawCircle(
                            color = Color.White,
                            radius = 5.dp.toPx(),
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = accent,
                            radius = 8.dp.toPx(),
                            center = Offset(cx, cy),
                            alpha = 0.35f
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${score}",
                            style = MonoMetricLarge.copy(fontSize = 36.sp),
                            color = TextPrimary
                        )
                        Text(
                            text = "/ 100",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = containerTint,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "${regime.titleZh} · ${regime.badgeCode}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Text(
                        text = regime.subtitleZh,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    // 4-bar traffic-light legend
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusZonePill("0-33", CoralStress, score < 34)
                        StatusZonePill("34-51", AmberWarning, score in 34..51)
                        StatusZonePill("52-71", GlacierCyan, score in 52..71)
                        StatusZonePill("72+", LiquidityEmerald, score >= 72)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusZonePill(label: String, color: Color, active: Boolean) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (active) color.copy(alpha = 0.22f) else TerminalSurfaceElevated,
        border = BorderStroke(1.dp, if (active) color else TerminalBorder)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) color else TextMuted,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
        )
    }
}
