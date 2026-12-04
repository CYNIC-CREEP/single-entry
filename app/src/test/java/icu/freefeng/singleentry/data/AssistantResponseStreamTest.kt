package icu.freefeng.singleentry.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.Reader

class AssistantResponseStreamTest {
    private fun frame(text: String? = null, reason: String? = null): String {
        val delta = JSONObject().put("content", text ?: JSONObject.NULL)
        val choice = JSONObject().put("delta", delta).put("finish_reason", reason ?: JSONObject.NULL)
        return "data: ${JSONObject().put("choices", JSONArray().put(choice))}\r\n\r\n"
    }

    @Test
    fun streamsOrderedContentBeforeReadingTheTerminalEvent() = runBlocking {
        val received = mutableListOf<String>()
        val data = listOf(
            "\uFEFF: keep-alive\r\n\r\n" + frame("青山"),
            "data: {\"choices\":[{\"delta\":{\"reasoning_content\":\"private reasoning\"}}]}\n\n",
            frame("书店 🍊"),
            "data: {\"choices\":[],\"usage\":{\"total_tokens\":12}}\n\n" + frame(reason = "stop") + "data: [DONE]\n\n"
        )
        val source = object : Reader() {
            var next = 0
            override fun read(buffer: CharArray, off: Int, len: Int): Int {
                if (next == data.size) return -1
                val chunk = data[next++]
                // The reader has not been asked for the terminal data yet.
                if (next == 2) assertEquals(listOf("青山"), received)
                if (next == 4) assertEquals(listOf("青山", "书店 🍊"), received)
                check(len >= chunk.length)
                chunk.toCharArray(buffer, off)
                return chunk.length
            }
            override fun close() = Unit
        }
        val result = readAssistantResponseStream(source) { received += it }
        assertEquals("青山书店 🍊", result)
        assertEquals(listOf("青山", "书店 🍊"), received)
    }

    @Test
    fun acceptsMultilineDataAndACompleteLengthEventAtEof() = runBlocking {
        val input = "event: message\ndata: {\"choices\": [\ndata: {\"delta\":{\"content\":\"前半段\"}," +
            "\"finish_reason\":\"length\"}]}\n\n"
        val result = readAssistantResponseStream(input.reader()) {}
        assertEquals("前半段\n\n（回复达到输出上限，可缩小问题后重试。）", result)
    }

    @Test
    fun partialAndErrorStreamsNeverProduceACompletedAnswer() = runBlocking {
        val received = mutableListOf<String>()
        val frames = listOf(
            frame("不完整"),
            frame("不完整") + "event: error\ndata: {\"message\":\"private upstream error\"}\n\n"
        )
        frames.forEach { input ->
            received.clear()
            val failure = runCatching { readAssistantResponseStream(input.reader()) { received += it } }.exceptionOrNull()
            assertTrue(failure is AssistantStreamException)
            assertEquals(listOf("不完整"), received)
            assertFalse(failure.toString().contains("private upstream"))
        }
    }

    @Test
    fun ignoresOldReasoningAndDoesNotPublishAfterCancellation() = runBlocking {
        val received = mutableListOf<String>()
        val input = frame("前半段") + frame("后半段") + "data: [DONE]\n\n"
        val cancelled = runCatching {
            readAssistantResponseStream(input.reader()) {
                received += it
                throw CancellationException("cancel after first delta")
            }
        }.exceptionOrNull()
        assertTrue(cancelled is CancellationException)
        assertEquals(listOf("前半段"), received)
    }

    @Test
    fun rejectsOversizedFramesBeforePublishingThem() = runBlocking {
        val input = "data: " + "x".repeat(65_536) + "\n\n"
        val failure = runCatching { readAssistantResponseStream(input.reader()) { fail("oversized frame published") } }
        assertTrue(failure.exceptionOrNull() is AssistantStreamException)
    }
}
