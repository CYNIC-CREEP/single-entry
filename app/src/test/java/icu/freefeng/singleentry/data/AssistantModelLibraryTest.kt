package icu.freefeng.singleentry.data

import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantModelLibraryTest {
    private val deepseek = AssistantConfig("https://api.deepseek.com", "deepseek-flash", "fake-deepseek-key")
    private val mimo = AssistantConfig("https://api.xiaomimimo.com/v1", "mimo-v2.5", "fake-mimo-key")
    private val gateway = AssistantConfig("https://my-gateway.example.test/v1", "deepseek-flash", "fake-custom-key")

    @Test fun fullVersionLabelsApplyOnlyToOfficialProfilesAndRespectNewerServiceMetadata() {
        val official = AssistantModelLibrary().saveTested(deepseek).models.single().profile()
        assertEquals("DeepSeek-V4.1-Flash-1214", official.displayName)
        assertEquals("deepseek-flash", official.model)
        val custom = AssistantModelLibrary().saveTested(gateway).models.single().profile()
        assertEquals(gateway.model, custom.displayName)
        val specific = AssistantCatalogModel("deepseek-flash", "Different version from service")
        assertEquals(specific.name, specific.displayName(AssistantProvider.DEEPSEEK))
        assertEquals("DeepSeek-V4-Pro-0813", AssistantCatalogModel("deepseek-v4-pro").displayName(AssistantProvider.DEEPSEEK))
    }

    @Test fun changingAndDisablingSelectionKeepsEveryCredentialSeparate() {
        val library = AssistantModelLibrary().saveTested(deepseek) { "deepseek" }.saveTested(mimo) { "mimo" }
        assertEquals(mimo.apiKey, library.active?.apiKey)
        assertEquals(deepseek.apiKey, library.select("deepseek").active?.apiKey)
        val disabled = library.select(null)
        assertNull(disabled.active)
        assertEquals(2, disabled.models.size)
        assertNull(disabled.select("missing").active)
        val removed = library.remove("mimo")
        assertNull(removed.active)
        assertEquals(listOf("deepseek"), removed.models.map { it.id })
        assertFalse(removed.models.single().profile().toString().contains(deepseek.apiKey))
    }

    @Test fun reTestingCanonicalConnectionUpdatesOnlyThatProfileAndKeepsThinking() {
        val initially = AssistantModelLibrary().saveTested(deepseek) { "old" }.thinking(AssistantThinking.HIGH)
        val retested = initially.saveTested(
            AssistantConfig("HTTPS://API.DEEPSEEK.COM:443/chat/completions/", " deepseek-flash ", "new-test-key")
        ) { "new" }
        assertEquals("old", retested.selectedId)
        assertEquals(1, retested.models.size)
        assertEquals("new-test-key", retested.active?.apiKey)
        assertEquals(AssistantThinking.HIGH, retested.active?.thinking)
        val fromOtherService = retested.saveTested(gateway) { "custom" }
        assertEquals(listOf("custom", "old"), fromOtherService.models.map { it.id })
        assertEquals(AssistantThinking.DEFAULT, fromOtherService.thinking(AssistantThinking.MAX).active?.thinking)
    }

    @Test fun onlyDocumentedModelParametersAreSentAndPlanKeepsItsShortBudget() = runBlocking {
        suspend fun payload(config: AssistantConfig, mode: AssistantResponseMode = AssistantResponseMode.QUESTION): JSONObject {
            lateinit var json: JSONObject
            LedgerAssistantClient.complete(config, "测试", mode = mode, transport = AssistantTransport { _, _, _, body ->
                json = JSONObject(requireNotNull(body).toString(Charsets.UTF_8))
                200 to """{"choices":[{"message":{"content":"ok"}}]}"""
            })
            return json
        }
        val default = payload(deepseek)
        assertFalse(default.has("thinking"))
        assertFalse(default.has("reasoning_effort"))
        val maximum = payload(deepseek.withThinking(AssistantThinking.MAX))
        assertEquals("enabled", maximum.getJSONObject("thinking").getString("type"))
        assertEquals("max", maximum.getString("reasoning_effort"))
        assertTrue(maximum.getInt("max_tokens") > 1_600)
        val mimoOn = payload(mimo.withThinking(AssistantThinking.ON))
        assertEquals("enabled", mimoOn.getJSONObject("thinking").getString("type"))
        assertFalse(mimoOn.has("reasoning_effort"))
        val custom = payload(gateway.withThinking(AssistantThinking.MAX))
        assertFalse(custom.has("thinking"))
        assertFalse(custom.has("reasoning_effort"))
        val plan = payload(deepseek.withThinking(AssistantThinking.MAX), AssistantResponseMode.PLAN)
        assertEquals("disabled", plan.getJSONObject("thinking").getString("type"))
        assertEquals(2_200, plan.getInt("max_tokens"))
    }
}
