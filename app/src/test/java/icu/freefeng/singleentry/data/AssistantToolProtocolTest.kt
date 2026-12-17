package icu.freefeng.singleentry.data

import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.Reader

class AssistantToolProtocolTest {
    private fun frame(delta: JSONObject = JSONObject(), finish: String? = null): String =
        "data: " + JSONObject().put("choices", JSONArray().put(
            JSONObject().put("delta", delta).put("finish_reason", finish ?: JSONObject.NULL)
        )) + "\n\n"

    private fun partialCall(
        index: Int,
        id: String? = null,
        name: String? = null,
        arguments: String,
    ) = JSONObject().put("tool_calls", JSONArray().put(
        JSONObject().put("index", index).put("id", id).put("type", "function")
            .put("function", JSONObject().put("name", name).put("arguments", arguments))
    ))

    private fun answerEnvelope(message: JSONObject, finish: String): String = JSONObject().put(
        "choices", JSONArray().put(JSONObject().put("message", message).put("finish_reason", finish))
    ).toString()

    @Test
    fun probeOnlySavesAfterAnIsolatedToolAndResultRoundTrip() = runBlocking {
        val config = AssistantConfig("https://example.test/v1", "test-model", "unit-test-secret")
        var calls = 0
        LedgerAssistantClient.testToolConnection(config, AssistantTransport { _, _, _, bytes ->
            val request = JSONObject(requireNotNull(bytes).toString(Charsets.UTF_8))
            val definitions = request.getJSONArray("tools")
            val messages = request.getJSONArray("messages")
            assertEquals(1, definitions.length())
            assertEquals("check_connection", definitions.getJSONObject(0).getJSONObject("function").getString("name"))
            assertFalse(request.toString().contains("search_ledger"))
            assertFalse(request.toString().contains(config.apiKey))
            if (++calls == 1) {
                assertEquals(1, messages.length())
                assertFalse(request.has("tool_choice"))
                200 to answerEnvelope(partialCall(0, "probe", "check_connection", "{}"), "tool_calls")
            } else {
                assertEquals("none", request.getString("tool_choice"))
                assertEquals("assistant", messages.getJSONObject(1).getString("role"))
                val result = messages.getJSONObject(2)
                assertEquals("probe", result.getString("tool_call_id"))
                assertEquals("tool", result.getString("role"))
                val code = JSONObject(result.getString("content")).getString("code")
                assertFalse(messages.getJSONObject(0).getString("content").contains(code))
                200 to answerEnvelope(JSONObject().put("content", code), "stop")
            }
        })
        assertEquals(2, calls)
    }

    @Test
    fun aPlainReplyOrWrongToolResultCannotPassTheConnectionTest() = runBlocking {
        val config = AssistantConfig("https://example.test/v1", "test-model", "unit-test")
        for (probe in listOf(null, "search_ledger", "check_connection")) {
            var calls = 0
            val failure = runCatching {
                LedgerAssistantClient.testToolConnection(config, AssistantTransport { _, _, _, _ ->
                    if (++calls == 1 && probe != null) {
                        200 to answerEnvelope(partialCall(0, "probe", probe, "{}"), "tool_calls")
                    } else 200 to answerEnvelope(JSONObject().put("content", "连接成功"), "stop")
                })
            }.exceptionOrNull()
            assertTrue(failure is AssistantToolRunException)
            assertEquals(if (probe == "check_connection") 2 else 1, calls)
        }
    }

    @Test
    fun finalOnlyNativeStreamDeliversRealContentBeforeTheTerminalEvent() = runBlocking {
        val visible = mutableListOf<String>()
        val frames = listOf(
            frame(JSONObject().put("reasoning_content", "private")),
            frame(JSONObject().put("content", "有两笔，")),
            frame(JSONObject().put("content", "共 ¥21。")),
            frame(finish = "stop")
        )
        val source = object : Reader() {
            var next = 0
            override fun read(buffer: CharArray, offset: Int, count: Int): Int {
                if (next == frames.size) return -1
                if (next == 1) assertTrue(visible.isEmpty())
                if (next == 2) assertEquals(listOf("有两笔，"), visible)
                if (next == 3) assertEquals(listOf("有两笔，", "共 ¥21。"), visible)
                val data = frames[next++]
                data.toCharArray(buffer, offset)
                return data.length
            }

            override fun close() = Unit
        }
        val result = readAssistantNativeStream(source) { visible += it }
        assertEquals("有两笔，共 ¥21。", result.text)
        val illegalCall = frame(partialCall(0, "blocked", "search_ledger", "{}").put("content", "工具前言"))
        val error = runCatching {
            readAssistantNativeStream(illegalCall.reader()) { fail("A tool call leaked to the answer") }
        }.exceptionOrNull()
        assertTrue(error is AssistantToolProtocolException)
    }

    @Test
    fun liveFinalDeltasAreNeverDuplicatedOrReplayedAfterFailure() = runBlocking {
        val config = AssistantConfig("https://example.test/v1", "test-model", "unit-test")
        for (interrupt in listOf(true, false)) {
            val deltas = mutableListOf<String>()
            var requests = 0
            val result = runCatching {
                LedgerAssistantClient.toolTurn(config, emptyList(), JSONArray(), finalAnswer = true,
                    streamTransport = AssistantStreamTransport { _, _, bytes, emit ->
                        requests++
                        assertEquals("none", JSONObject(bytes.toString(Charsets.UTF_8)).getString("tool_choice"))
                        emit("第一句")
                        if (interrupt) throw AssistantStreamException(unsupported = true)
                        emit("第二句")
                        answerEnvelope(JSONObject().put("content", "第一句第二句"), "stop")
                    }, onDelta = { deltas += it })
            }
            assertEquals(1, requests)
            if (interrupt) {
                assertTrue(result.exceptionOrNull() is AssistantStreamException)
                assertEquals(listOf("第一句"), deltas)
            } else {
                assertEquals(listOf("第一句", "第二句"), deltas)
                assertEquals(deltas.joinToString(""), result.getOrThrow().text)
            }
        }
    }

    @Test
    fun aGatewayCanDeclineOnlyStreamingAndKeepNativeCalls() = runBlocking {
        val config = AssistantConfig("https://example.test/v1", "test-model", "unit-test")
        val attempts = mutableListOf<Boolean>()
        val reply = LedgerAssistantClient.toolTurn(config, emptyList(), JSONArray(), finalAnswer = true,
            streamTransport = AssistantStreamTransport { _, _, bytes, _ ->
                val request = JSONObject(bytes.toString(Charsets.UTF_8))
                assertEquals("none", request.getString("tool_choice"))
                attempts += request.getBoolean("stream")
                if (attempts.size == 1) {
                    throw requireNotNull(assistantToolCapabilityFailure("streaming is not supported", streaming = true))
                }
                answerEnvelope(JSONObject().put("content", "确认完成"), "stop")
            })
        assertEquals(listOf(true, false), attempts)
        assertEquals("确认完成", reply.text)
    }

    @Test
    fun gatewaysWithoutToolChoiceRetainToolsAndBufferAnyIntermediateTurn() = runBlocking {
        val config = AssistantConfig("https://example.test/v1", "test-model", "unit-test")
        val definitions = JSONArray().put(JSONObject().put("type", "function"))
        var attempts = 0
        val reply = LedgerAssistantClient.toolTurn(config, emptyList(), definitions, finalAnswer = true,
            transport = AssistantTransport { _, _, _, bytes ->
                val request = JSONObject(requireNotNull(bytes).toString(Charsets.UTF_8))
                assertEquals(1, request.getJSONArray("tools").length())
                if (++attempts == 1) {
                    assertEquals("none", request.getString("tool_choice"))
                    400 to """{"error":{"message":"tool_choice is not supported"}}"""
                } else {
                    assertFalse(request.has("tool_choice"))
                    200 to answerEnvelope(partialCall(0, "revise", "find_tags", "{}").put("content", "先查一下"), "tool_calls")
                }
            }, onDelta = { fail("A discovery preamble leaked") })
        assertEquals(2, attempts)
        assertEquals("find_tags", reply.calls.single().name)
    }

    @Test
    fun streamReassemblesInterleavedCallsAndPreservesOnlyProtocolFields() = runBlocking {
        val input = frame(JSONObject().put("role", "assistant").put("reasoning_content", "先查类别"))
            .plus(frame(JSONObject().put("content", "我来查查。")))
            .plus(frame(partialCall(1, "call-dates", "dates", "{\"days\":")))
            .plus(frame(partialCall(0, "call-tags", "tags", "{\"text\":\"垃")))
            .plus(frame(JSONObject().put("reasoning_content", "，再核对日期。")))
            .plus(frame(partialCall(0, arguments = "圾食品\"}")))
            .plus(frame(partialCall(1, arguments = "30}")))
            .plus(frame(finish = "tool_calls"))
            .plus("data: {\"choices\":[],\"usage\":{\"total_tokens\":25}}\n\ndata: [DONE]\n\n")

        val turn = readAssistantNativeStream(input.reader())
        assertEquals("", turn.text)
        assertEquals("我来查查。", turn.message.getString("content"))
        assertEquals("先查类别，再核对日期。", turn.message.getString("reasoning_content"))
        assertEquals(listOf(
            AssistantNativeToolCall("call-tags", "tags", "{\"text\":\"垃圾食品\"}"),
            AssistantNativeToolCall("call-dates", "dates", "{\"days\":30}"),
        ), turn.calls)
        val replay = turn.message.getJSONArray("tool_calls").getJSONObject(0)
        assertEquals("call-tags", replay.getString("id"))
        assertFalse(replay.has("index"))
    }

    @Test
    fun streamRepresentsOnlyFinalTextAndRejectsTruncatedCalls() = runBlocking {
        val input = frame(JSONObject().put("reasoning_content", "内部推理")) +
            frame(JSONObject().put("content", "查到了。")) + frame(finish = "stop")
        val turn = readAssistantNativeStream(input.reader())
        assertEquals("查到了。", turn.text)
        assertTrue(turn.calls.isEmpty())
        val incomplete = frame(partialCall(0, "call-partial", "tags", "{\"text\":")) + frame(finish = "length")
        val failure = runCatching { readAssistantNativeStream(incomplete.reader()) }.exceptionOrNull()
        assertTrue(failure is AssistantToolProtocolException)
    }

    @Test
    fun clientUsesSelectedModelAndKeepsToolPreambleOutOfTheAnswer() = runBlocking {
        val provider = AssistantProvider.DEEPSEEK
        val config = AssistantConfig(provider.baseUrl, provider.modelIds.first(), "unit-test")
            .withThinking(AssistantThinking.HIGH)
        val definitions = JSONArray().put(
            JSONObject().put("type", "function").put("function", JSONObject().put("name", "tags"))
        )
        val requestMessages = listOf(JSONObject().put("role", "user").put("content", "查零食"))
        val emitted = mutableListOf<String>()
        val reply = LedgerAssistantClient.toolTurn(config, requestMessages, definitions, transport =
            AssistantTransport { selected, method, _, body ->
                assertEquals(config.model, selected.model)
                assertEquals("POST", method)
                val request = JSONObject(requireNotNull(body).toString(Charsets.UTF_8))
                assertEquals(definitions.toString(), request.getJSONArray("tools").toString())
                assertEquals("enabled", request.getJSONObject("thinking").getString("type"))
                assertFalse(request.getBoolean("stream"))

                val call = JSONObject().put("id", "call-1").put("type", "function")
                    .put("function", JSONObject().put("name", "tags").put("arguments", "{}"))
                val assistant = JSONObject().put("role", "assistant").put("content", "先找标签。")
                    .put("tool_calls", JSONArray().put(call)).put("reasoning_content", "核对标签")
                200 to answerEnvelope(assistant, "tool_calls")
            }, onDelta = { emitted += it })
        assertEquals("call-1", reply.calls.single().id)
        assertEquals("核对标签", reply.message.getString("reasoning_content"))
        assertTrue(emitted.isEmpty())
    }

    @Test
    fun unsupportedToolErrorDoesNotExposeUpstreamDetails() = runBlocking {
        val config = AssistantConfig("https://example.test/v1", "test-model", "unit-test")
        val failure = runCatching {
            LedgerAssistantClient.toolTurn(config, emptyList(), JSONArray(), transport =
                AssistantTransport { _, _, _, _ ->
                    400 to "{\"error\":{\"message\":\"This model does not support tool calling. private detail.\"}}"
                })
        }.exceptionOrNull()
        assertTrue(failure is AssistantToolProtocolException && failure.unsupported)
        assertFalse(failure.toString().contains("private detail"))
    }
}
