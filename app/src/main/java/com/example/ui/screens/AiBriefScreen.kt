package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.LiquidityDashboardSnapshot
import com.example.domain.LiquidityEngine
import com.example.domain.SeriesId
import com.example.ui.AiUiState
import com.example.ui.theme.CoralStress
import com.example.ui.theme.CoralStressDim
import com.example.ui.theme.GlacierCyan
import com.example.ui.theme.LiquidityEmerald
import com.example.ui.theme.MacroViolet
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalObsidian
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiBriefScreen(
    snapshot: LiquidityDashboardSnapshot?,
    aiState: AiUiState,
    onGenerateBrief: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var customQuestion by remember { mutableStateOf("") }

    val quickPrompts = listOf(
        "今日流动性简报" to null,
        "TGA 变动影响" to "当前财政部 TGA 余额变动对银行准备金和美股资金面会产生什么影响？",
        "SOFR 资金摩擦" to "结合当前的 SOFR-EFFR 利差与 ON RRP 余额，隔夜回购市场是否存在潜在压力？",
        "准备金安全垫" to "银行准备金距离 3 万亿美元充裕警戒线还有多少缓冲？若 QT 继续会有何信号？",
        "信用与美债联动" to "结合当前 10Y-2Y、MOVE 与高收益债 OAS，判断市场风险偏好处于什么阶段。"
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(MaterialTheme.shapes.large)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_terminal_header_1797472850001),
                    contentDescription = "AI 宏观策略终端横幅",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    TerminalObsidian.copy(alpha = 0.92f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = LiquidityEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "GEMINI 宏观流动性策略官",
                            style = MaterialTheme.typography.labelMedium,
                            color = LiquidityEmerald
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "实时数据驱动 · 美元水位深度解读",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                }
            }
        }

        if (snapshot != null) {
            item {
                val spreadVal = snapshot.metrics[SeriesId.SOFR_EFFR_SPREAD]?.latestValue
                val oasVal = snapshot.metrics[SeriesId.HY_OAS]?.latestValue
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = TerminalSurface,
                    border = BorderStroke(1.dp, TerminalBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ContextStat("评分", "${snapshot.compositeScore}/100")
                        ContextStat("净流动性", LiquidityEngine.formatTrillions(snapshot.netLiquidityBillions))
                        ContextStat("SOFR利差", spreadVal?.let { String.format("%+.1fbps", it) } ?: "--")
                        ContextStat("HY OAS", oasVal?.let { String.format("%.0fbps", it) } ?: "--")
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "快速情景解读",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    quickPrompts.forEach { (chipLabel, promptText) ->
                        FilterChip(
                            selected = false,
                            onClick = { onGenerateBrief(promptText) },
                            label = {
                                Text(
                                    text = chipLabel,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = TerminalSurfaceElevated,
                                labelColor = TextPrimary
                            ),
                            border = BorderStroke(1.dp, TerminalBorder)
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customQuestion,
                    onValueChange = { customQuestion = it },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_question_input"),
                    placeholder = {
                        Text(
                            text = "输入宏观问题，例如：TGA 补充对市场的影响？",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LiquidityEmerald,
                        unfocusedBorderColor = TerminalBorder,
                        focusedContainerColor = TerminalSurface,
                        unfocusedContainerColor = TerminalSurface,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = LiquidityEmerald
                ) {
                    IconButton(
                        onClick = {
                            if (customQuestion.isNotBlank()) {
                                val q = customQuestion.trim()
                                customQuestion = ""
                                onGenerateBrief(q)
                            } else {
                                onGenerateBrief(null)
                            }
                        },
                        modifier = Modifier.testTag("ai_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "发送宏观提问",
                            tint = TerminalObsidian
                        )
                    }
                }
            }
        }

        item {
            when (aiState) {
                is AiUiState.Idle -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = TerminalSurface,
                        border = BorderStroke(1.dp, TerminalBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = MacroViolet,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "点击上方任意标签或下方按钮，实时基于美联储与财政部官方数据生成解读。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Button(
                                onClick = { onGenerateBrief(null) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("generate_brief_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LiquidityEmerald,
                                    contentColor = TerminalObsidian
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "生成今日流动性简报",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }

                is AiUiState.Loading -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = TerminalSurface,
                        border = BorderStroke(1.dp, TerminalBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = LiquidityEmerald,
                                strokeWidth = 2.5.dp
                            )
                            Text(
                                text = "正在分析联储资产、TGA、逆回购与利率结构…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }

                is AiUiState.Streaming -> {
                    AiOutputCard(
                        title = aiState.promptLabel,
                        body = aiState.text,
                        isStreaming = true,
                        onRegenerate = { onGenerateBrief(null) }
                    )
                }

                is AiUiState.Success -> {
                    AiOutputCard(
                        title = aiState.promptLabel,
                        body = aiState.text,
                        isStreaming = false,
                        onRegenerate = { onGenerateBrief(null) }
                    )
                }

                is AiUiState.Error -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = CoralStressDim,
                        border = BorderStroke(1.dp, CoralStress)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = CoralStress
                                )
                                Text(
                                    text = "AI 分析调用失败",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CoralStress
                                )
                            }
                            Text(
                                text = aiState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            Button(
                                onClick = { onGenerateBrief(null) },
                                modifier = Modifier.height(48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CoralStress,
                                    contentColor = TerminalObsidian
                                )
                            ) {
                                Text("重试生成")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContextStat(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
        Text(
            text = value,
            style = MonoMetricSmall.copy(fontWeight = FontWeight.Bold),
            color = GlacierCyan
        )
    }
}

@Composable
private fun AiOutputCard(
    title: String,
    body: String,
    isStreaming: Boolean,
    onRegenerate: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = TerminalSurface,
        border = BorderStroke(1.dp, LiquidityEmerald.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = LiquidityEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = LiquidityEmerald
                    )
                }
                if (!isStreaming) {
                    IconButton(onClick = onRegenerate) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "重新生成简报",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary
            )
            if (isStreaming) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "▍正在流式输出…",
                    style = MaterialTheme.typography.labelSmall,
                    color = LiquidityEmerald
                )
            }
        }
    }
}
