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

internal class AssistantToolProtocolException(
    val unsupported: Boolean = false,
    val textToolCall: Boolean = false,
) : Exception(
    if (unsupported) "当前模型或接口不支持工具调用" else "模型没有返回完整的工具调用或回复"
)

private const val MAX_CALLS = 8
private const val MAX_CALL_ID_CHARS = 256
private const val MAX_TOOL_NAME_CHARS = 64
private const val MAX_ARGUMENT_CHARS = 16_384
private const val MAX_TOOL_ANSWER_CHARS = 24_000
private const val MAX_REASONING_CHARS = 256_000
private val toolNamePattern = Regex("[A-Za-z0-9_-]{1,64}")

internal const val ASSISTANT_REPLY_PREFIX = "【答复】"
private val hiddenBlocks = listOf("think", "thinking", "reasoning", "analysis", "tool_call", "tool_calls", "function_call")
    .associate { "<$it>" to "</$it>" }

/** Some gateways forward the model's tool markup as content. Never interpret it as a call. */
internal fun containsAssistantDsml(text: String): Boolean =
    text.indices.any { text.dsmlAt(it, complete = true) == true }

// null means the next SSE fragment is needed to distinguish a tag from ordinary punctuation.
private fun String.dsmlAt(offset: Int, complete: Boolean): Boolean? {
    if (this[offset] != '<' && this[offset] != '＜') return false
    var bar = false
    var matched = 0
    for (i in offset + 1 until length) {
        val ch = this[i]
        when {
            ch.isWhitespace() || ch == '\u200B' -> continue
            matched == 0 && !bar && ch in "/／" -> continue
            matched == 0 && ch in "|｜∣│" -> bar = true
            ch.equals("DSML"[matched], ignoreCase = true) -> if (++matched == 4) return true
            else -> return false
        }
    }
    return if (complete) bar else null
}

/**
 * A tool-capable turn may start with a preamble and issue calls much later. Only opt in to
 * early delivery when the model explicitly begins its answer. Unmarked text is still accepted
 * once the full turn is checked. Some gateways put reasoning in content instead of a side field.
 */
internal class AssistantReplyText(private val requirePrefix: Boolean = false) {
    private var pending = ""
    private var closing: String? = null
    private var started = false
    private var marked = false
    private var buffered = false

    fun consume(part: String, complete: Boolean = false): String {
        if (buffered) return ""
        val text = pending + part
        pending = ""
        val visible = StringBuilder()
        var offset = 0
        while (offset < text.length) {
            val end = closing
            if (end != null) {
                val at = text.indexOf(end, offset, ignoreCase = true)
                if (at < 0) {
                    // Retain at most a partial closing tag, never the entire reasoning block.
                    pending = text.substring(maxOf(offset, text.length - end.length + 1))
                    break
                }
                closing = null
                offset = at + end.length
                continue
            }
            if (!started && text[offset].isWhitespace()) {
                offset++
                continue
            }
            if (text[offset] == '<' || text[offset] == '＜') {
                when (text.dsmlAt(offset, complete)) {
                    true -> throw AssistantToolProtocolException(textToolCall = true)
                    null -> {
                        pending = text.substring(offset)
                        break
                    }
                    false -> Unit
                }
                val opening = hiddenBlocks.keys.firstOrNull { text.startsWith(it, offset, ignoreCase = true) }
                if (opening != null) {
                    closing = hiddenBlocks.getValue(opening)
                    offset += opening.length
                    continue
                }
                if (!complete && hiddenBlocks.keys.any { it.length > text.length - offset &&
                        it.startsWith(text.substring(offset), ignoreCase = true) }) {
                    pending = text.substring(offset)
                    break
                }
            }
            if (!started && !marked) {
                if (text.startsWith(ASSISTANT_REPLY_PREFIX, offset)) {
                    marked = true
                    offset += ASSISTANT_REPLY_PREFIX.length
                    continue
                }
                if (!complete && text.length - offset < ASSISTANT_REPLY_PREFIX.length &&
                    ASSISTANT_REPLY_PREFIX.startsWith(text.substring(offset))) {
                    pending = text.substring(offset)
                    break
                }
                if (requirePrefix) {
                    buffered = true
                    break
                }
            }
            started = true
            visible.append(text[offset++])
        }
        return visible.toString()
    }
}

internal fun parseAssistantNativeTurn(body: String, streaming: Boolean = false): AssistantNativeTurn {
    val json = try {
        JSONObject(body)
    } catch (_: JSONException) {
        throw AssistantToolProtocolException()
    }
    if (!json.isNull("error")) {
        val failure = assistantToolCapabilityFailure(body, streaming)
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
    // Reject a mixed envelope before a real call can be executed or a bogus message replayed.
    if (calls.isNotEmpty() && content != null && containsAssistantDsml(content)) {
        throw AssistantToolProtocolException(textToolCall = true)
    }
    val text = if (calls.isEmpty()) AssistantReplyText().consume(content.orEmpty(), complete = true).trim() else ""
    if (finishReason == "tool_calls" && calls.isEmpty() || finishReason == "length" && calls.isNotEmpty()) {
        throw AssistantToolProtocolException()
    }
    if (calls.isEmpty() && text.isEmpty()) throw AssistantToolProtocolException()

    val message = JSONObject().put("role", "assistant").put("content", if (calls.isEmpty()) text else content.orEmpty())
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
        if (delta.protocolString("role")?.let { it.isNotEmpty() && it != "assistant" } == true) throw AssistantToolProtocolException()
        if (!delta.isNull("function_call")) throw AssistantToolProtocolException(unsupported = true)
        val text = delta.protocolString("content")
        content.appendLimited(text, MAX_TOOL_ANSWER_CHARS)
        delta.protocolString("reasoning_content")?.let {
            hasReasoning = true
            reasoning.appendLimited(it, MAX_REASONING_CHARS)
        }
        val parts = delta.protocolArray("tool_calls") ?: return text.takeIf { calls.isEmpty() && finishReason != "tool_calls" }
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
        return text.takeIf { calls.isEmpty() && finishReason != "tool_calls" }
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
    val unsupported = capabilityFailureTerms.containsMatchIn(diagnostic)
    if (streaming && ("stream" in diagnostic || "流式" in diagnostic) &&
        (unsupported || "must be false" in diagnostic || "disabled" in diagnostic || "不允许流式" in diagnostic)) {
        return AssistantStreamException(unsupported = true)
    }
    if (!unsupported) return null
    return if (toolCapabilityTerms.containsMatchIn(diagnostic)) AssistantToolProtocolException(unsupported = true) else null
}
