package icu.freefeng.singleentry.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class AssistantChatEdgeTest {
    @Test fun eachEdgeFadesGraduallyAndStaysClearAtRest() {
        assertEquals(0f, chatEdgeOpacity(0, 32f), 0f)
        assertEquals(0.5f, chatEdgeOpacity(16, 32f), 0f)
        assertEquals(1f, chatEdgeOpacity(80, 32f), 0f)
        assertEquals(0f, chatEdgeOpacity(-1, 10f), 0f)
        assertEquals(0f, chatEdgeOpacity(42, 0f), 0f)
    }
}
