package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.domain.SeriesPoint
import com.example.ui.theme.CoralStress
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun InteractiveChartCard(
    title: String,
    subtitle: String,
    points: List<SeriesPoint>,
    accentColor: Color,
    valueFormatter: (Double) -> String,
    deltaFormatter: ((Double) -> String)? = null,
    thresholdValue: Double? = null,
    thresholdLabel: String? = null,
    thresholdColor: Color = CoralStress,
    modifier: Modifier = Modifier
) {
    var selectedIndex by remember(points) { mutableStateOf<Int?>(null) }

    val activePoint = selectedIndex?.let { idx -> points.getOrNull(idx) } ?: points.lastOrNull()
    val firstPoint = points.firstOrNull()
    val periodDelta = if (activePoint != null && firstPoint != null) {
        activePoint.value - firstPoint.value
    } else null

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = TerminalSurface,
        border = BorderStroke(1.dp, TerminalBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = activePoint?.let { valueFormatter(it.value) } ?: "--",
                        style = MonoMetricMedium,
                        color = TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = activePoint?.dateIso ?: "--",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        if (periodDelta != null && deltaFormatter != null) {
                            Text(
                                text = deltaFormatter(periodDelta),
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (points.size < 2) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = TerminalSurfaceElevated
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "等待数据同步…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                }
            } else {
                val rawMin = points.minOf { it.value }
                val rawMax = points.maxOf { it.value }
                val minVal = if (thresholdValue != null) min(rawMin, thresholdValue) else rawMin
                val maxVal = if (thresholdValue != null) max(rawMax, thresholdValue) else rawMax
                val range = (maxVal - minVal).takeIf { it > 1e-6 } ?: 1.0
                val paddedMin = minVal - range * 0.08
                val paddedMax = maxVal + range * 0.08
                val paddedRange = paddedMax - paddedMin

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(points) {
                                detectTapGestures(
                                    onPress = { offset ->
                                        val idx = ((offset.x / size.width) * (points.size - 1))
                                            .roundToInt()
                                            .coerceIn(0, points.size - 1)
                                        selectedIndex = idx
                                        tryAwaitRelease()
                                        selectedIndex = null
                                    }
                                )
                            }
                            .pointerInput(points) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        val idx = ((offset.x / size.width) * (points.size - 1))
                                            .roundToInt()
                                            .coerceIn(0, points.size - 1)
                                        selectedIndex = idx
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val idx = ((change.position.x / size.width) * (points.size - 1))
                                            .roundToInt()
                                            .coerceIn(0, points.size - 1)
                                        selectedIndex = idx
                                    },
                                    onDragEnd = { selectedIndex = null },
                                    onDragCancel = { selectedIndex = null }
                                )
                            }
                    ) {
                        val w = size.width
                        val h = size.height
                        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

                        // Subtle horizontal grid
                        listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                            drawLine(
                                color = TerminalBorder.copy(alpha = 0.45f),
                                start = Offset(0f, h * frac),
                                end = Offset(w, h * frac),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        // Optional threshold reference line
                        if (thresholdValue != null) {
                            val ty = h - (((thresholdValue - paddedMin) / paddedRange) * h).toFloat()
                            drawLine(
                                color = thresholdColor.copy(alpha = 0.8f),
                                start = Offset(0f, ty),
                                end = Offset(w, ty),
                                strokeWidth = 1.2.dp.toPx(),
                                pathEffect = dash
                            )
                        }

                        val linePath = Path()
                        val fillPath = Path()
                        val coords = points.mapIndexed { idx, pt ->
                            val x = (idx.toFloat() / (points.size - 1)) * w
                            val y = h - (((pt.value - paddedMin) / paddedRange) * h).toFloat()
                            Offset(x, y)
                        }

                        coords.forEachIndexed { idx, pt ->
                            if (idx == 0) {
                                linePath.moveTo(pt.x, pt.y)
                                fillPath.moveTo(pt.x, h)
                                fillPath.lineTo(pt.x, pt.y)
                            } else {
                                linePath.lineTo(pt.x, pt.y)
                                fillPath.lineTo(pt.x, pt.y)
                            }
                        }
                        fillPath.lineTo(coords.last().x, h)
                        fillPath.close()

                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = 0.28f),
                                    accentColor.copy(alpha = 0.01f)
                                )
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = accentColor,
                            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Crosshair or latest dot
                        val focusIdx = selectedIndex ?: (coords.lastIndex)
                        val focusPt = coords[focusIdx]
                        if (selectedIndex != null) {
                            drawLine(
                                color = Color.White.copy(alpha = 0.5f),
                                start = Offset(focusPt.x, 0f),
                                end = Offset(focusPt.x, h),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = dash
                            )
                        }
                        drawCircle(
                            color = accentColor.copy(alpha = 0.35f),
                            radius = 7.dp.toPx(),
                            center = focusPt
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 3.5.dp.toPx(),
                            center = focusPt
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "低 ${valueFormatter(rawMin)} · 高 ${valueFormatter(rawMax)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    if (thresholdLabel != null) {
                        Text(
                            text = thresholdLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = thresholdColor
                        )
                    } else {
                        Text(
                            text = "按住图表可拖动查看历史点位",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }
}
