package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.DateUtils
import com.example.domain.LiquidityDashboardSnapshot
import com.example.domain.Timeframe
import com.example.ui.components.scoreColor
import com.example.ui.screens.AiBriefScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.PoolScreen
import com.example.ui.screens.StressScreen
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralStress
import com.example.ui.theme.CoralStressDim
import com.example.ui.theme.GlacierCyan
import com.example.ui.theme.LiquidityEmerald
import com.example.ui.theme.LiquidityEmeraldDim
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalObsidian
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceBright
import com.example.ui.theme.TerminalSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LiquidityTerminalApp(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()

    if (uiState.selectedTab != TerminalTab.OVERVIEW) {
        BackHandler {
            viewModel.selectTab(TerminalTab.OVERVIEW)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(TerminalObsidian)
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = TerminalObsidian,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useNavigationRail) {
                    TerminalBottomBar(
                        selectedTab = uiState.selectedTab,
                        onSelectTab = viewModel::selectTab
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    TerminalSideRail(
                        selectedTab = uiState.selectedTab,
                        onSelectTab = viewModel::selectTab
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .statusBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TerminalTopHeader(
                        uiState = uiState,
                        onSelectTimeframe = viewModel::selectTimeframe,
                        onRefresh = viewModel::syncOfficialData,
                        onOpenSourceDialog = { viewModel.setShowSourceDrawer(true) },
                        modifier = Modifier.widthIn(max = 840.dp)
                    )

                    if (uiState.isSyncing && uiState.snapshot != null) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp),
                            color = LiquidityEmerald,
                            trackColor = TerminalSurface
                        )
                    }

                    if (uiState.syncError != null && uiState.snapshot != null) {
                        Surface(
                            modifier = Modifier
                                .widthIn(max = 840.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = CoralStressDim,
                            border = BorderStroke(1.dp, CoralStress.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "部分官方接口更新受限，当前显示最新缓存：${uiState.syncError}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CoralStress,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 840.dp)
                            .fillMaxWidth()
                    ) {
                        val snapshot = uiState.snapshot
                        when {
                            snapshot == null && uiState.isSyncing -> {
                                InitialSyncLoadingView()
                            }
                            snapshot == null && uiState.syncError != null -> {
                                InitialSyncErrorView(
                                    message = uiState.syncError ?: "数据加载失败",
                                    onRetry = viewModel::syncOfficialData
                                )
                            }
                            snapshot != null -> {
                                when (uiState.selectedTab) {
                                    TerminalTab.OVERVIEW -> OverviewScreen(
                                        snapshot = snapshot,
                                        timeframe = uiState.selectedTimeframe,
                                        onShowScoreBreakdown = { viewModel.setShowScoreBreakdown(true) },
                                        onNavigateTab = viewModel::selectTab,
                                        onQuickAiBrief = {
                                            viewModel.selectTab(TerminalTab.AI_BRIEF)
                                            if (aiState is AiUiState.Idle) {
                                                viewModel.generateAiBrief(null)
                                            }
                                        }
                                    )
                                    TerminalTab.POOL -> PoolScreen(snapshot = snapshot)
                                    TerminalTab.STRESS -> StressScreen(snapshot = snapshot)
                                    TerminalTab.AI_BRIEF -> AiBriefScreen(
                                        snapshot = snapshot,
                                        aiState = aiState,
                                        onGenerateBrief = viewModel::generateAiBrief
                                    )
                                }
                            }
                            else -> {
                                InitialSyncLoadingView()
                            }
                        }
                    }
                }
            }
        }
    }

    if (uiState.showScoreBreakdown && uiState.snapshot != null) {
        ScoreBreakdownDialog(
            snapshot = uiState.snapshot!!,
            onDismiss = { viewModel.setShowScoreBreakdown(false) }
        )
    }

    if (uiState.showSourceDrawer && uiState.snapshot != null) {
        SourceHealthDialog(
            snapshot = uiState.snapshot!!,
            onSyncNow = {
                viewModel.setShowSourceDrawer(false)
                viewModel.syncOfficialData()
            },
            onDismiss = { viewModel.setShowSourceDrawer(false) }
        )
    }
}

@Composable
private fun TerminalTopHeader(
    uiState: TerminalUiState,
    onSelectTimeframe: (Timeframe) -> Unit,
    onRefresh: () -> Unit,
    onOpenSourceDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snapshot = uiState.snapshot
    val okSources = snapshot?.sourceStatuses?.count { it.isSuccess } ?: 0
    val totalSources = snapshot?.sourceStatuses?.size ?: 0
    val dotColor = when {
        uiState.isSyncing -> AmberWarning
        okSources > 0 -> LiquidityEmerald
        else -> CoralStress
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "美元流动性终端",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onOpenSourceDialog,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("source_status_button"),
                        shape = RoundedCornerShape(8.dp),
                        color = TerminalSurface,
                        border = BorderStroke(1.dp, TerminalBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Text(
                                text = when {
                                    uiState.isSyncing -> "正在同步官方接口…"
                                    totalSources > 0 -> "数据源 $okSources/$totalSources · ${DateUtils.formatTimestampLocal(snapshot?.lastSyncMillis ?: 0L)}"
                                    else -> "官方接口待同步"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = onRefresh,
                enabled = !uiState.isSyncing,
                modifier = Modifier.testTag("refresh_data_button")
            ) {
                if (uiState.isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = LiquidityEmerald,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "刷新官方数据",
                        tint = LiquidityEmerald,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Timeframe selector strip (1M, 3M, 6M, 1Y) with 48dp accessible touch target
        if (uiState.selectedTab != TerminalTab.AI_BRIEF) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Timeframe.entries.forEach { tf ->
                    val selected = uiState.selectedTimeframe == tf
                    Surface(
                        onClick = { onSelectTimeframe(tf) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("timeframe_${tf.label}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) LiquidityEmeraldDim else TerminalSurface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) LiquidityEmerald else TerminalBorder
                        )
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tf.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) LiquidityEmerald else TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun tabIcons(tab: TerminalTab): Pair<ImageVector, ImageVector> = when (tab) {
    TerminalTab.OVERVIEW -> Icons.Filled.Dashboard to Icons.Outlined.Dashboard
    TerminalTab.POOL -> Icons.Filled.WaterDrop to Icons.Outlined.WaterDrop
    TerminalTab.STRESS -> Icons.Filled.ShowChart to Icons.Outlined.ShowChart
    TerminalTab.AI_BRIEF -> Icons.Filled.AutoAwesome to Icons.Outlined.AutoAwesome
}

@Composable
private fun TerminalBottomBar(
    selectedTab: TerminalTab,
    onSelectTab: (TerminalTab) -> Unit
) {
    NavigationBar(
        containerColor = TerminalSurface,
        contentColor = TextPrimary,
        tonalElevation = 0.dp,
        windowInsets = WindowInsets(0, 0, 0, 0).let {
            androidx.compose.material3.NavigationBarDefaults.windowInsets
        }
    ) {
        TerminalTab.entries.forEach { tab ->
            val selected = selectedTab == tab
            val (filled, outlined) = tabIcons(tab)
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                icon = {
                    Icon(
                        imageVector = if (selected) filled else outlined,
                        contentDescription = tab.label
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = LiquidityEmerald,
                    selectedTextColor = LiquidityEmerald,
                    indicatorColor = LiquidityEmeraldDim,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary
                )
            )
        }
    }
}

@Composable
private fun TerminalSideRail(
    selectedTab: TerminalTab,
    onSelectTab: (TerminalTab) -> Unit
) {
    NavigationRail(
        containerColor = TerminalSurface,
        contentColor = TextPrimary,
        modifier = Modifier.statusBarsPadding()
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        TerminalTab.entries.forEach { tab ->
            val selected = selectedTab == tab
            val (filled, outlined) = tabIcons(tab)
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
                icon = {
                    Icon(
                        imageVector = if (selected) filled else outlined,
                        contentDescription = tab.label
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = LiquidityEmerald,
                    selectedTextColor = LiquidityEmerald,
                    indicatorColor = LiquidityEmeraldDim,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary
                )
            )
        }
    }
}

@Composable
private fun InitialSyncLoadingView() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            CircularProgressIndicator(
                color = LiquidityEmerald,
                strokeWidth = 3.dp
            )
            Text(
                text = "正在直连美联储与财政部公开接口…",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                text = "同步 NY Fed SOFR / ON RRP、US Treasury TGA、WALCL 与信用利差",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun InitialSyncErrorView(
    message: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            shape = MaterialTheme.shapes.large,
            color = TerminalSurface,
            border = BorderStroke(1.dp, CoralStress.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudOff,
                    contentDescription = null,
                    tint = CoralStress,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = "暂无法连接官方数据源",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("retry_sync_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LiquidityEmerald,
                        contentColor = TerminalObsidian
                    )
                ) {
                    Text("重试同步官方数据")
                }
            }
        }
    }
}

@Composable
private fun ScoreBreakdownDialog(
    snapshot: LiquidityDashboardSnapshot,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TerminalSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text(
                text = "综合流动性评分拆解 (${snapshot.compositeScore}/100)",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                snapshot.dimensions.forEach { dim ->
                    val color = scoreColor(dim.score)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${dim.title} (${dim.weightPercent}%)",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "${dim.score}分 · ${dim.statusLabel}",
                                style = MonoMetricSmall,
                                color = color
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (dim.score / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp),
                            color = color,
                            trackColor = TerminalSurfaceBright
                        )
                        Text(
                            text = dim.commentary,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭", color = LiquidityEmerald)
            }
        }
    )
}

@Composable
private fun SourceHealthDialog(
    snapshot: LiquidityDashboardSnapshot,
    onSyncNow: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TerminalSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text(
                text = "官方公开接口连通状态",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                snapshot.sourceStatuses.forEachIndexed { index, status ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (status.isSuccess) {
                                Icons.Outlined.CheckCircle
                            } else {
                                Icons.Outlined.ErrorOutline
                            },
                            contentDescription = null,
                            tint = if (status.isSuccess) LiquidityEmerald else CoralStress,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = status.sourceLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "${status.message} · 最新 ${status.latestDate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (status.isSuccess) TextSecondary else CoralStress
                            )
                        }
                    }
                    if (index < snapshot.sourceStatuses.lastIndex) {
                        HorizontalDivider(color = TerminalBorder)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭", color = TextSecondary)
            }
        },
        confirmButton = {
            TextButton(onClick = onSyncNow) {
                Text("立即刷新", color = GlacierCyan)
            }
        }
    )
}
