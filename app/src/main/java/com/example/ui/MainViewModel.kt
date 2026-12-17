package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.MacroAiService
import com.example.data.local.AppDatabase
import com.example.data.repository.LiquidityRepository
import com.example.domain.LiquidityDashboardSnapshot
import com.example.domain.Timeframe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "MainViewModel"

enum class TerminalTab(val label: String) {
    OVERVIEW("总览"),
    POOL("水池"),
    STRESS("压力"),
    AI_BRIEF("AI解读")
}

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String, val promptLabel: String) : AiUiState
    data class Success(val text: String, val promptLabel: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

data class TerminalUiState(
    val selectedTab: TerminalTab = TerminalTab.OVERVIEW,
    val selectedTimeframe: Timeframe = Timeframe.M3,
    val snapshot: LiquidityDashboardSnapshot? = null,
    val isSyncing: Boolean = false,
    val syncError: String? = null,
    val showScoreBreakdown: Boolean = false,
    val showSourceDrawer: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LiquidityRepository(
        dao = AppDatabase.getInstance(application).liquidityDao()
    )
    private val aiService = MacroAiService()

    private val _selectedTab = MutableStateFlow(TerminalTab.OVERVIEW)
    private val _selectedTimeframe = MutableStateFlow(Timeframe.M3)
    private val _isSyncing = MutableStateFlow(false)
    private val _syncError = MutableStateFlow<String?>(null)
    private val _showScoreBreakdown = MutableStateFlow(false)
    private val _showSourceDrawer = MutableStateFlow(false)

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private var aiJob: Job? = null

    val uiState: StateFlow<TerminalUiState> = combine(
        _selectedTab,
        _selectedTimeframe,
        repository.observeDashboard(_selectedTimeframe),
        _isSyncing,
        _syncError,
        _showScoreBreakdown,
        _showSourceDrawer
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        TerminalUiState(
            selectedTab = values[0] as TerminalTab,
            selectedTimeframe = values[1] as Timeframe,
            snapshot = values[2] as LiquidityDashboardSnapshot?,
            isSyncing = values[3] as Boolean,
            syncError = values[4] as String?,
            showScoreBreakdown = values[5] as Boolean,
            showSourceDrawer = values[6] as Boolean
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TerminalUiState(isSyncing = true)
    )

    init {
        syncOfficialData()
    }

    fun selectTab(tab: TerminalTab) {
        _selectedTab.value = tab
    }

    fun selectTimeframe(timeframe: Timeframe) {
        _selectedTimeframe.value = timeframe
    }

    fun setShowScoreBreakdown(show: Boolean) {
        _showScoreBreakdown.value = show
    }

    fun setShowSourceDrawer(show: Boolean) {
        _showSourceDrawer.value = show
    }

    fun syncOfficialData() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            _syncError.value = null
            val result = repository.syncFromOfficialApis()
            result.onFailure { err ->
                Log.w(TAG, "Official sync failed", err)
                _syncError.value = err.localizedMessage ?: "同步美联储与财政部数据时出现异常"
            }
            _isSyncing.value = false
        }
    }

    fun generateAiBrief(question: String? = null) {
        val currentSnapshot = uiState.value.snapshot
        if (currentSnapshot == null) {
            _aiState.value = AiUiState.Error("请等待官方流动性数据同步完成后再生成解读。")
            return
        }
        val label = question?.takeIf { it.isNotBlank() } ?: "今日美元流动性监测简报"
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            try {
                var finalText = ""
                aiService.streamMacroBrief(
                    snapshot = currentSnapshot,
                    timeframe = _selectedTimeframe.value,
                    userQuestion = question
                ).collect { accumulated ->
                    finalText = accumulated
                    _aiState.value = AiUiState.Streaming(accumulated, label)
                }
                if (finalText.isNotBlank()) {
                    _aiState.value = AiUiState.Success(finalText, label)
                } else {
                    _aiState.value = AiUiState.Error("模型未返回有效文本，请重试。")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI brief generation failed", e)
                _aiState.value = AiUiState.Error(
                    e.localizedMessage ?: "AI 解读生成失败，请检查网络连接或稍后重试。"
                )
            }
        }
    }
}
