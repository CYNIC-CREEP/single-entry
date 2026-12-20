package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.*
import org.junit.Test

class AssistantReplyTextTest {
    @Test fun boldTermsAreRenderedWithoutExposingTheDelimiters() {
        val reply = assistantAnswerMarkdown("看看**最近买了啥**，再看 **预算**。")
        assertEquals("看看最近买了啥，再看 预算。", reply.text)
        assertEquals(listOf("最近买了啥", "预算"), reply.spanStyles.map { reply.text.substring(it.start, it.end) })
        assertTrue(reply.spanStyles.all { it.item.fontWeight == FontWeight.Bold })
        assertEquals("2 * 3 = 6", assistantAnswerMarkdown("2 * 3 = 6").text)
    }

    @Test fun partialMarkdownNeverShowsHalfOfABoldMarker() {
        val reply = "今天**支出** 8 元"
        for (length in 1..reply.length) {
            val text = assistantAnswerMarkdown(reply.take(length), pending = true)
            assertFalse(text.text.contains('*'))
            assertTrue("今天支出 8 元".startsWith(text.text))
        }
        assertEquals("今天支出", assistantAnswerMarkdown("今天**支出", pending = true).text)
    }
}
