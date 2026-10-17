package icu.freefeng.singleentry

import org.junit.Assert.assertEquals
import org.junit.Test

class AssistantAppSessionTest {
    @Test fun onlyAnActualBackgroundReturnStartsAnotherSession() {
        AssistantAppSession.onStop(changingConfigurations = false)
        AssistantAppSession.onStart(1000L)
        assertEquals(1000L, AssistantAppSession.startedAt)
        AssistantAppSession.onStart(2000L)
        assertEquals(1000L, AssistantAppSession.startedAt)
        AssistantAppSession.onStop(changingConfigurations = true)
        AssistantAppSession.onStart(3000L)
        assertEquals(1000L, AssistantAppSession.startedAt)
        AssistantAppSession.onStop(changingConfigurations = false)
        AssistantAppSession.onStart(4000L)
        assertEquals(4000L, AssistantAppSession.startedAt)
        AssistantAppSession.onStop(changingConfigurations = false)
    }
}
