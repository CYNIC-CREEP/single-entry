package icu.freefeng.singleentry.data

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal data class AssistantNativeToolCall(val id: String, val name: String, val arguments: String)

internal data class AssistantNativeTurn(
    val message: JSONObject,
    val calls: List<AssistantNativeToolCall>,
    val text: String,
)

internal class AssistantToolProtocolException(val unsupported: Boolean = false) : Exception(
    if (unsupported) "当前模型或接口不支持工具调用" else "模型没有返回完整的工具调用或回复"
)

private const val MAX_CALLS = 8
private const val MAX_CALL_ID_CHARS = 256
private const val MAX_TOOL_NAME_CHARS = 64
private const val MAX_ARGUMENT_CHARS = 16_384
private const val MAX_TOOL_ANSWER_CHARS = 24_000
private const val MAX_REASONING_CHARS = 256_000
private val toolNamePattern = Regex("[A-Za-z0-9_-]{1,64}")

internal fun parseAssistantNativeTurn(body: String): AssistantNativeTurn {
    val json = try {
        JSONObject(body)
    } catch (_: JSONException) {
        throw AssistantToolProtocolException()
    }
    if (!json.isNull("error")) {
        val failure = assistantToolCapabilityFailure(body, streaming = false)
        throw failure ?: AssistantToolProtocolException()
    }
    val choice = json.optJSONArray("choices")?.optJSONObject(0) ?: throw AssistantToolProtocolException()
    val message = choice.optJSONObject("message") ?: throw AssistantToolProtocolException()
    val role = message.protocolString("role")
    if (role != null && role != "assistant") throw AssistantToolProtocolException()
    if (!message.isNull("function_call")) throw AssistantToolProtocolException(unsupported = true)
    val rawCalls = message.protocolArray("tool_calls")
    val calls = if (rawCalls == null) emptyList() else {
        if (rawCalls.length() > MAX_CALLS) throw AssistantToolProtocolException()
        List(rawCalls.length()) { index ->
            val call = rawCalls.optJSONObject(index) ?: throw AssistantToolProtocolException()
            val type = call.protocolString("type")
            if (type != null && type != "function") throw AssistantToolProtocolException()
            val function = call.optJSONObject("function") ?: throw AssistantToolProtocolException()
            AssistantNativeToolCall(
                call.protocolString("id") ?: throw AssistantToolProtocolException(),
                function.protocolString("name") ?: throw AssistantToolProtocolException(),
                function.protocolString("arguments") ?: throw AssistantToolProtocolException(),
            )
        }
    }
    return nativeTurn(
        message.protocolString("content"),
        message.protocolString("reasoning_content"),
        calls,
        choice.protocolString("finish_reason"),
    )
}

/** Reserved provider fields are kept only in the in-flight assistant message for tool pass-back. */
private fun nativeTurn(
    content: String?,
    reasoning: String?,
    calls: List<AssistantNativeToolCall>,
    finishReason: String?,
): AssistantNativeTurn {
    if ((content?.length ?: 0) > MAX_TOOL_ANSWER_CHARS || (reasoning?.length ?: 0) > MAX_REASONING_CHARS) {
        throw AssistantToolProtocolException()
    }
    if (finishReason != null && finishReason !in setOf("stop", "length", "tool_calls")) {
        throw AssistantToolProtocolException()
    }
    val ids = hashSetOf<String>()
    for (call in calls) {
        if (call.id.isBlank() || call.id.length > MAX_CALL_ID_CHARS ||
            call.id.any { it.isWhitespace() || it.isISOControl() } || !ids.add(call.id) ||
            !toolNamePattern.matches(call.name) || call.arguments.length > MAX_ARGUMENT_CHARS
        ) throw AssistantToolProtocolException()
    }
    if (finishReason == "tool_calls" && calls.isEmpty() || finishReason == "length" && calls.isNotEmpty()) {
        throw AssistantToolProtocolException()
    }
    val text = content.orEmpty().trim()
    if (calls.isEmpty() && text.isEmpty()) throw AssistantToolProtocolException()

    val message = JSONObject().put("role", "assistant").put("content", content.orEmpty())
    if (reasoning != null) message.put("reasoning_content", reasoning)
    if (calls.isNotEmpty()) {
        message.put("tool_calls", JSONArray(calls.map { call ->
            JSONObject().put("id", call.id).put("type", "function").put("function", JSONObject()
                .put("name", call.name).put("arguments", call.arguments))
        }))
    }
    val answer = when {
        calls.isNotEmpty() -> ""
        finishReason == "length" -> "$text\n\n（回复达到输出上限，可缩小问题后重试。）"
        else -> text
    }
    return AssistantNativeTurn(message, calls, answer)
}

/** Each function call's fields can be spread across multiple SSE frames. */
internal class AssistantNativeChunks {
    private class CallChunks {
        val id = StringBuilder()
        val name = StringBuilder()
        val arguments = StringBuilder()
    }

    private val content = StringBuilder()
    private val reasoning = StringBuilder()
    private val calls = sortedMapOf<Int, CallChunks>()
    private var hasReasoning = false
    private var finishReason: String? = null

    fun add(json: JSONObject, allowCalls: Boolean): String? {
        val choice = json.optJSONArray("choices")?.optJSONObject(0) ?: return null // Usage-only frame.
        choice.protocolString("finish_reason")?.let { finishReason = it }
        if (!allowCalls && finishReason == "tool_calls") throw AssistantToolProtocolException()
        val delta = choice.optJSONObject("delta") ?: return null
        if (!delta.isNull("function_call")) throw AssistantToolProtocolException(unsupported = true)
        val text = delta.protocolString("content")
        content.appendLimited(text, MAX_TOOL_ANSWER_CHARS)
        delta.protocolString("reasoning_content")?.let {
            hasReasoning = true
            reasoning.appendLimited(it, MAX_REASONING_CHARS)
        }
        val parts = delta.protocolArray("tool_calls") ?: return text
        if (parts.length() > MAX_CALLS || !allowCalls && parts.length() > 0) throw AssistantToolProtocolException()
        for (partIndex in 0 until parts.length()) {
            val part = parts.optJSONObject(partIndex) ?: throw AssistantToolProtocolException()
            val index = part.opt("index") as? Int ?: throw AssistantToolProtocolException()
            if (index !in 0 until MAX_CALLS) throw AssistantToolProtocolException()
            val type = part.protocolString("type")
            if (type != null && type != "function") throw AssistantToolProtocolException()
            val call = calls.getOrPut(index, ::CallChunks)
            call.id.appendLimited(part.protocolString("id"), MAX_CALL_ID_CHARS)
            part.optJSONObject("function")?.let { function ->
                call.name.appendLimited(function.protocolString("name"), MAX_TOOL_NAME_CHARS)
                call.arguments.appendLimited(function.protocolString("arguments"), MAX_ARGUMENT_CHARS)
            }
        }
        return text
    }

    fun complete(done: Boolean): AssistantNativeTurn {
        if (!done && finishReason == null) throw AssistantToolProtocolException()
        return nativeTurn(
            content.toString(),
            reasoning.toString().takeIf { hasReasoning },
            calls.values.map { AssistantNativeToolCall(it.id.toString(), it.name.toString(), it.arguments.toString()) },
            finishReason,
        )
    }
}

/** Some otherwise compatible gateways accept functions but reject the optional selection field. */
internal class AssistantToolChoiceUnsupported : Exception()

private fun JSONObject.protocolString(name: String): String? =
    if (isNull(name)) null else opt(name) as? String ?: throw AssistantToolProtocolException()

private fun JSONObject.protocolArray(name: String): JSONArray? =
    if (isNull(name)) null else optJSONArray(name) ?: throw AssistantToolProtocolException()

private fun StringBuilder.appendLimited(part: String?, limit: Int) {
    if (part == null) return
    if (length + part.length > limit) throw AssistantToolProtocolException()
    append(part)
}

private val toolCapabilityTerms = Regex("""tool.call|function.call|tools?|工具调用|函数调用""")
private val capabilityFailureTerms = Regex("""unsupported|not.support|unavailable|not.implemented|不支持""")

internal fun assistantToolCapabilityFailure(body: String, streaming: Boolean): Exception? {
    val diagnostic = body.take(8_192).lowercase()
    if ("tool_choice" in diagnostic || "tool choice" in diagnostic) {
        if (capabilityFailureTerms.containsMatchIn(diagnostic) ||
            "unknown" in diagnostic || "unrecognized" in diagnostic || "not allowed" in diagnostic
        ) return AssistantToolChoiceUnsupported()
    }
    if (!capabilityFailureTerms.containsMatchIn(diagnostic)) return null
    if (streaming && ("stream" in diagnostic || "流式" in diagnostic)) {
        return AssistantStreamException(unsupported = true)
    }
    return if (toolCapabilityTerms.containsMatchIn(diagnostic)) AssistantToolProtocolException(unsupported = true) else null
}
