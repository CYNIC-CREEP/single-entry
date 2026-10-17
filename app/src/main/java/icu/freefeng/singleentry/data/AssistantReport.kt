package icu.freefeng.singleentry.data

import org.json.JSONObject
import java.security.MessageDigest

internal data class AssistantReport(
    val overview: String,
    val budget: String,
    val forecast: String,
    val suggestions: String
) {
    fun toJson(): String = JSONObject().put("overview", overview).put("budget", budget)
        .put("forecast", forecast).put("suggestions", suggestions).toString()
}

internal class AssistantReportFormatException : Exception("模型未返回完整分析结构")

internal fun parseAssistantReport(text: String): AssistantReport {
    val start = text.indexOf('{')
    val end = text.lastIndexOf('}')
    val json = if (start >= 0 && end > start) runCatching { JSONObject(text.substring(start, end + 1)) }.getOrNull() else null
    fun field(name: String) = (json?.opt(name) as? String)?.trim()?.take(6_000).orEmpty()
    if (field("overview").isNotBlank()) {
        return AssistantReport(field("overview"), field("budget"), field("forecast"), field("suggestions"))
    }
    if (text.trimStart().startsWith("{") || text.trimStart().startsWith("```json")) throw AssistantReportFormatException()
    // Compatibility: retain a provider's plain-text reply, without inventing missing sections.
    return AssistantReport(text.trim().take(12_000), "", "", "")
}

internal data class AssistantReportCache(val contextKey: String, val createdAt: Long, val report: AssistantReport)
internal data class AssistantAttempt(val contextKey: String = "", val at: Long = 0L, val succeeded: Boolean = true)
internal const val ASSISTANT_REFRESH_INTERVAL = 12L * 60L * 60L * 1000L

/** No credentials or raw transaction data are stored in the fingerprint. */
internal fun assistantContextKey(config: AssistantConfig, summary: String): String {
    fun digest(value: String) = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
    return digest("${assistantCompletionEndpoint(config.endpoint)}\n${config.model}\n${digest(config.apiKey)}\n$summary")
}

/** Evaluate age at app re-entry, not at page entry or on a timer. Facts changes are irrelevant. */
internal fun assistantShouldAutoAnalyze(
    sessionStartedAt: Long,
    cache: AssistantReportCache?,
    attempt: AssistantAttempt,
    enabled: Boolean,
    hasEntries: Boolean,
    attemptedThisSession: Boolean
): Boolean {
    if (!enabled || !hasEntries || attemptedThisSession || sessionStartedAt <= 0L) return false
    // First configuration may generate once. Failed attempts never loop within a session,
    // and a relaunch after failure also observes the 12-hour cooldown.
    val lastRequestAt = maxOf(cache?.createdAt ?: 0L, attempt.at)
    return lastRequestAt == 0L || sessionStartedAt > lastRequestAt &&
        sessionStartedAt - lastRequestAt > ASSISTANT_REFRESH_INTERVAL
}

internal const val ASSISTANT_REPORT_REQUEST = """请主动分析本次账本摘要。严格返回一个JSON对象，不加代码块：
{"overview":"消费结构和变化观察","budget":"预算状态与提醒","forecast":"解释本地预测或样本不足","suggestions":"最多三条可执行建议"}。
每个字段使用简短中文段落，只根据提供的统计。不能重新编造预测金额或未提供的单笔消费。"""
