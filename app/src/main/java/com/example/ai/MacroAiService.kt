package com.example.ai

import android.util.Log
import com.example.domain.LiquidityDashboardSnapshot
import com.example.domain.LiquidityEngine
import com.example.domain.SeriesId
import com.example.domain.Timeframe
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "MacroAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class MacroAiService {

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "你是一位资深华尔街美元宏观流动性与货币市场策略师。" +
                        "你的任务是严格基于用户提供的美联储（NY Fed/FRED）与美国财政部实时数据快照，" +
                        "用清晰、直观、结构化的中文给出客观分析。不要编造未给出的数字。" +
                        "结论分点明确，包含：【总体定调】、【水池阀门归因】、【市场压力研判】、【重点盯防阈值】。"
                )
            }
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    fun streamMacroBrief(
        snapshot: LiquidityDashboardSnapshot,
        timeframe: Timeframe,
        userQuestion: String?
    ): Flow<String> = flow {
        val prompt = buildMacroPrompt(snapshot, timeframe, userQuestion)
        val fullText = try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                streamWithModel(primaryModel, prompt) { accumulated ->
                    emit(accumulated)
                }
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to gemini-3.5-flash-lite", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                streamWithModel(fallbackModel, prompt) { accumulated ->
                    emit(accumulated)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model transient error; falling back to gemini-3.5-flash-lite", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                streamWithModel(fallbackModel, prompt) { accumulated ->
                    emit(accumulated)
                }
            }
        }

        if (fullText.isBlank()) {
            throw IllegalStateException("AI 模型返回为空，请稍后重试。")
        }
    }

    private suspend fun streamWithModel(
        model: GenerativeModel,
        prompt: String,
        onAccumulated: suspend (String) -> Unit
    ): String {
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onAccumulated(buffer.toString())
            }
        }
        return buffer.toString()
    }

    private fun buildMacroPrompt(
        s: LiquidityDashboardSnapshot,
        timeframe: Timeframe,
        userQuestion: String?
    ): String {
        val reserves = s.metrics[SeriesId.RESERVES]
        val sofr = s.metrics[SeriesId.SOFR]
        val effr = s.metrics[SeriesId.EFFR]
        val spread = s.metrics[SeriesId.SOFR_EFFR_SPREAD]
        val t10y2y = s.metrics[SeriesId.T10Y2Y]
        val t10y3m = s.metrics[SeriesId.T10Y3M]
        val move = s.metrics[SeriesId.MOVE]
        val hyOas = s.metrics[SeriesId.HY_OAS]
        val nfci = s.metrics[SeriesId.NFCI]

        fun fmt(v: Double?, unit: String = "", decimals: Int = 2): String =
            v?.let { String.format("%.${decimals}f%s", it, unit) } ?: "暂无"

        return buildString {
            appendLine("以下是美国金融市场最新流动性实时快照（观察周期 ${timeframe.label}，净流动性截至 ${s.latestNetDate}）：")
            appendLine("- 综合流动性评分：${s.compositeScore}/100（状态：${s.regime.titleZh}）")
            appendLine("- 美元净流动性 (WALCL - TGA - RRP)：${LiquidityEngine.formatTrillions(s.netLiquidityBillions)}，周期变化 ${LiquidityEngine.formatSignedBillions(s.netLiquidityDeltaBillions)}，1年分位 ${s.netLiquidityPercentile1Y}%")
            appendLine("  1) 美联储总资产 (WALCL)：${LiquidityEngine.formatTrillions(s.fedAssetsValve.currentBillions)}，周期变化 ${LiquidityEngine.formatSignedBillions(s.fedAssetsValve.deltaBillions)}")
            appendLine("  2) 财政部 TGA 余额：${LiquidityEngine.formatBillions(s.tgaValve.currentBillions)}，周期变化 ${LiquidityEngine.formatSignedBillions(s.tgaValve.deltaBillions)}")
            appendLine("  3) 隔夜逆回购 ON RRP：${LiquidityEngine.formatBillions(s.rrpValve.currentBillions)}，周期变化 ${LiquidityEngine.formatSignedBillions(s.rrpValve.deltaBillions)}")
            appendLine("- 银行准备金余额 (WRESBAL)：${reserves?.latestValue?.let { LiquidityEngine.formatTrillions(it) } ?: "暂无"}（3.0T 为充裕准备金警戒线）")
            appendLine("- 货币市场利率：SOFR=${fmt(sofr?.latestValue, "%")}，EFFR=${fmt(effr?.latestValue, "%")}，SOFR-EFFR 利差=${fmt(spread?.latestValue, " bps", 1)}")
            appendLine("- 美债曲线与波动：10Y-2Y=${fmt(t10y2y?.latestValue, "%")}，10Y-3M=${fmt(t10y3m?.latestValue, "%")}，MOVE/波动指标=${fmt(move?.latestValue, "", 1)}（来源：${move?.source ?: "--"}）")
            appendLine("- 信用与金融条件：高收益债 HY OAS=${fmt(hyOas?.latestValue, " bps", 0)}，芝加哥联储 NFCI=${fmt(nfci?.latestValue, "", 2)}")
            appendLine()
            if (userQuestion.isNullOrBlank()) {
                appendLine("请基于以上数据撰写一份紧凑、直观的【今日美元流动性监测简报】（约350-450字），点明当前是注水还是抽水主导、哪个分项提供了缓冲或制造了摩擦，以及接下来最该盯紧的指标阈值。")
            } else {
                appendLine("请结合以上最新实时数据，重点回答用户的宏观问题：「$userQuestion」（约300-400字，直接给出清晰结论与传导机制）。")
            }
        }
    }
}
