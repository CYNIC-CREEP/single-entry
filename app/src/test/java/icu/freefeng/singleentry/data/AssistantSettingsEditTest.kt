package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantSettingsEditTest {
    private val previous = AssistantConfig("https://models.example.test/v1/chat/completions", "model", "mock-key")

    @Test
    fun clearingKeyDisablesConnectionWhileKeepingEndpointAndModel() {
        val draft = assistantSettingsDraft(AssistantConfig(previous.endpoint, previous.model, ""), previous)
        val stored = assistantPersistableSettings(draft)
        assertEquals(previous.endpoint, stored.endpoint)
        assertEquals(previous.model, stored.model)
        assertEquals("", stored.apiKey)
        assertFalse(stored.isConfigured)
    }

    @Test
    fun serviceChangeNeverCarriesUnchangedKey() {
        val moved = assistantSettingsDraft(
            AssistantConfig("https://other.example.test/v1", previous.model, previous.apiKey), previous
        )
        assertFalse(assistantPersistableSettings(moved).isConfigured)
        val intentional = assistantSettingsDraft(
            AssistantConfig("https://other.example.test/v1", previous.model, "new-key"), previous
        )
        assertTrue(assistantPersistableSettings(intentional).isConfigured)
    }

    @Test
    fun incompleteAndSensitiveEndpointTextIsNotPersisted() {
        val form = AssistantConfig("https://models.example.test/v1?token=insecure", previous.model, previous.apiKey)
        val stored = assistantPersistableSettings(form)
        assertEquals("", stored.endpoint)
        assertEquals("", stored.apiKey)
        assertFalse(stored.isConfigured)
    }

    @Test
    fun validatedEndpointKeepsKeyForDiscoveryBeforeModelSelection() {
        val form = AssistantConfig("https://models.example.test/v1/", "", " mock-key ")
        val stored = assistantPersistableSettings(assistantSettingsDraft(form, previous))
        assertEquals(previous.endpoint, stored.endpoint)
        assertEquals(previous.apiKey, stored.apiKey)
        assertFalse(stored.isConfigured)
    }
}
