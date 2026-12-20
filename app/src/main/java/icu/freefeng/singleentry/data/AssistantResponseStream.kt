package icu.freefeng.singleentry.data

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONException
import org.json.JSONObject
import java.io.Reader

internal class AssistantStreamException(val unsupported: Boolean = false) :
    Exception(if (unsupported) "模型没有提供流式回复" else "模型的流式回复没有完成")

private const val MAX_STREAM_CHARS = 1_000_000
private const val MAX_EVENT_CHARS = 65_536
private const val MAX_ANSWER_CHARS = 24_000

/** Dispatch complete SSE events as they arrive and accept only an explicitly finished answer. */
internal suspend fun readAssistantResponseStream(
    source: Reader,
    onDelta: suspend (String) -> Unit
): String {
    val answer = StringBuilder()
    val visible = AssistantReplyText()
    var finishReason: String? = null
    var contentSize = 0
    val done = readAssistantSse(source) { json ->
        val choice = json.optJSONArray("choices")?.optJSONObject(0)
        val reason = choice?.opt("finish_reason") as? String
        if (!reason.isNullOrEmpty()) {
            if (reason != "stop" && reason != "length") throw AssistantStreamException()
            finishReason = reason
        }
        val delta = choice?.optJSONObject("delta")?.opt("content") as? String
        if (!delta.isNullOrEmpty()) {
            contentSize += delta.length
            if (contentSize > MAX_ANSWER_CHARS) throw AssistantStreamException()
            val chunk = visible.consume(delta)
            if (chunk.isNotEmpty()) {
                answer.append(chunk)
                onDelta(chunk)
            }
        }
    }
    val tail = visible.consume("", complete = true)
    val text = answer.append(tail).toString().trim()
    if ((!done && finishReason == null) || text.isBlank()) throw AssistantStreamException()
    if (tail.isNotEmpty()) onDelta(tail)
    return if (finishReason == "length") {
        "$text\n\n（回复达到输出上限，可缩小问题后重试。）"
    } else text
}

internal suspend fun readAssistantNativeStream(
    source: Reader,
    onAnswerDelta: (suspend (String) -> Unit)? = null,
): AssistantNativeTurn = readAssistantNativeStream(source, onAnswerDelta == null, onAnswerDelta)

internal suspend fun readAssistantNativeStream(
    source: Reader,
    allowCalls: Boolean,
    onAnswerDelta: (suspend (String) -> Unit)?,
): AssistantNativeTurn {
    val chunks = AssistantNativeChunks()
    val visible = AssistantReplyText(requirePrefix = allowCalls)
    var started = false
    val done = readAssistantSse(source, nativeToolStream = true) { frame ->
        val text = chunks.add(frame, allowCalls = allowCalls && !started)
        if (!text.isNullOrEmpty() && onAnswerDelta != null) {
            val chunk = visible.consume(text)
            if (chunk.isNotEmpty()) {
                started = true
                onAnswerDelta(chunk)
            }
        }
    }
    val result = chunks.complete(done)
    if (result.calls.isEmpty() && onAnswerDelta != null) {
        val tail = visible.consume("", complete = true)
        if (tail.isNotEmpty()) onAnswerDelta(tail)
    }
    return result
}

private suspend fun readAssistantSse(
    source: Reader,
    nativeToolStream: Boolean = false,
    onEvent: suspend (JSONObject) -> Unit,
): Boolean {
    val lines = AssistantEventLines(source.buffered())
    val eventData = StringBuilder()
    var eventType = ""
    var done = false
    var firstLine = true
    while (true) {
        currentCoroutineContext().ensureActive()
        val line = lines.next()?.let {
            if (firstLine) it.removePrefix("\uFEFF") else it
        } ?: break
        firstLine = false
        if (line.isEmpty()) {
            if (eventType == "error") {
                if (nativeToolStream) {
                    assistantToolCapabilityFailure(eventData.toString(), streaming = true)?.let { throw it }
                }
                throw AssistantStreamException()
            }
            if (eventData.isNotEmpty()) {
                val data = eventData.toString()
                if (data.trim() == "[DONE]") {
                    done = true
                    break
                }
                val json = try {
                    JSONObject(data)
                } catch (_: JSONException) {
                    throw AssistantStreamException()
                }
                if (!json.isNull("error")) {
                    if (nativeToolStream) {
                        assistantToolCapabilityFailure(data, streaming = true)?.let { throw it }
                    }
                    throw AssistantStreamException()
                }
                onEvent(json)
                eventData.setLength(0)
            }
            eventType = ""
        } else if (!line.startsWith(':')) {
            val value = line.substringAfter(':', "").removePrefix(" ")
            when (line.substringBefore(':')) {
                "event" -> eventType = value
                "data" -> {
                    if (eventData.length + value.length + 1 > MAX_EVENT_CHARS) throw AssistantStreamException()
                    if (eventData.isNotEmpty()) eventData.append('\n')
                    eventData.append(value)
                }
            }
        }
    }
    currentCoroutineContext().ensureActive()
    return done
}

/** Caps both a single line and the whole stream, including comments and usage frames. */
private class AssistantEventLines(private val source: Reader) {
    private var readChars = 0
    private var skipLineFeed = false

    fun next(): String? {
        val line = StringBuilder()
        while (true) {
            val char = source.read()
            if (char == -1) return line.toString().takeIf(String::isNotEmpty)
            if (++readChars > MAX_STREAM_CHARS) throw AssistantStreamException()
            if (skipLineFeed) {
                skipLineFeed = false
                if (char == '\n'.code) continue
            }
            if (char == '\n'.code || char == '\r'.code) {
                skipLineFeed = char == '\r'.code
                return line.toString()
            }
            if (line.length >= MAX_EVENT_CHARS) throw AssistantStreamException()
            line.append(char.toChar())
        }
    }
}
