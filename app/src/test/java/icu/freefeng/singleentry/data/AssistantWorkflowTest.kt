package icu.freefeng.singleentry.data

import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class AssistantWorkflowTest {
    private fun config(model: String = "chat-model", key: String = "test-placeholder") =
        AssistantConfig("https://models.example.test/v1", model, key)
    private val report = AssistantReport("消费结构", "预算状态", "预测依据", "行动建议")

    @Test
    fun questionsUseTheBriefIdentityAndFullHistoryWhileReportsKeepTheirOriginalIdentity() = runBlocking {
        listOf(AssistantResponseMode.QUESTION, AssistantResponseMode.REPORT).forEach { mode ->
            val response = LedgerAssistantClient.complete(config(), "所有账单累计支出多少？", "完整历史100.00元",
                transport = AssistantTransport { _, _, _, body ->
                    val messages = JSONObject(requireNotNull(body).toString(Charsets.UTF_8)).getJSONArray("messages")
                    val identity = messages.getJSONObject(0).getString("content")
                    assertEquals(if (mode == AssistantResponseMode.QUESTION) LEDGER_ASSISTANT_QUESTION_IDENTITY else LEDGER_ASSISTANT_IDENTITY, identity)
                    assertTrue(messages.getJSONObject(1).getString("content").contains("完整历史100.00元"))
                    if (mode == AssistantResponseMode.QUESTION) {
                        assertTrue(identity.contains("一两句短句"))
                        assertTrue(identity.contains("只有用户要求详细分析"))
                        assertTrue(identity.contains("不写小报告"))
                        assertTrue(identity.contains("按语境偶尔用表情或颜文字"))
                        assertTrue(identity.contains("缺少可比数据时不随口报"))
                        assertTrue(identity.contains("不得拿本月或近三个月冒充"))
                        assertTrue(identity.contains("小橘，是个会帮朋友理账的生活记录员"))
                        assertTrue(identity.contains("先读近期对话"))
                        assertTrue(identity.contains("不用官方客服腔"))
                        assertTrue(identity.contains("本地已核算的答案"))
                    }
                    200 to """{"choices":[{"message":{"content":"主账本累计支出为100.00元。"},"finish_reason":"stop"}]}"""
                }, mode = mode)
            assertEquals("主账本累计支出为100.00元。", response)
        }
    }

    @Test fun numericQuestionReallyCallsTheConfiguredModelWithTheVerifiedFacts() = runBlocking {
        var calls = 0
        val query = AssistantLedgerQuery("起始2026-09-25；截止2026-10-24；高铁293.00元，4笔。", "近30天高铁支出293.00元（4笔）。")
        val answer = LedgerAssistantClient.answerQuestion(config(), "最近一个月高铁花多少？", query,
            AssistantTransport { _, _, _, body ->
                calls++
                val messages = JSONObject(requireNotNull(body).toString(Charsets.UTF_8)).getJSONArray("messages")
                val facts = messages.getJSONObject(1).getString("content")
                assertTrue(facts.contains("本地已核算的答案"))
                assertTrue(facts.contains("293.00"))
                assertTrue(facts.contains("2026-09-25"))
                assertTrue(facts.contains("4笔"))
                200 to """{"choices":[{"message":{"content":"我帮你看了看，近30天高铁一共花了293.00元，共4笔。"}}]}"""
            })
        assertEquals(1, calls)
        assertTrue(answer.startsWith("我帮你看了看"))
    }

    @Test fun ambiguousScopeDoesNotSendLedgerDataOrInventAnAiAnswer() = runBlocking {
        val query = AssistantLedgerQuery("日期无法识别", "这个日期不太对，请再确认一下。", clarificationOnly = true)
        val result = LedgerAssistantClient.answerQuestion(config(), "无效日期", query,
            AssistantTransport { _, _, _, _ -> fail("Clarification must stay local"); 500 to "" })
        assertEquals(query.directAnswer, result)
    }

    @Test fun modelFailureDoesNotSilentlyReplaceTheReplyWithALocalTemplate() = runBlocking {
        val failure = runCatching {
            LedgerAssistantClient.answerQuestion(config(), "高铁花多少", AssistantLedgerQuery("已核算", "293.00元"),
                AssistantTransport { _, _, _, _ -> 401 to "private error" })
        }.exceptionOrNull()
        assertTrue(failure is AssistantServiceException)
        assertFalse(failure.toString().contains("private error"))
    }

    @Test
    fun providerPresetsRequireOnlyAKeyAndKeepCustomGatewaysPossible() {
        AssistantProvider.entries.filter { it != AssistantProvider.CUSTOM }.forEach { provider ->
            assertTrue(AssistantConfig(provider.baseUrl, provider.modelIds.first(), "test-placeholder").isConfigured)
            assertEquals(provider, AssistantProvider.forEndpoint(assistantCompletionEndpoint(provider.baseUrl)))
        }
        assertEquals(AssistantProvider.CUSTOM, AssistantProvider.forEndpoint("https://models.example.test/v1"))
        assertEquals("https://models.example.test/v1/models", assistantModelsEndpoint("https://models.example.test/v1/chat/completions"))
        assertEquals("https://api.deepseek.com/models", assistantModelsEndpoint(AssistantProvider.DEEPSEEK.baseUrl))
    }

    @Test
    fun modelDiscoveryUsesGetAndDoesNotNeedAModelName() = runBlocking {
        val result = LedgerAssistantClient.listModels(config(model = ""), AssistantTransport { _, method, address, body ->
            assertEquals("GET", method)
            assertEquals("https://models.example.test/v1/models", address)
            assertNull(body)
            200 to """{"data":[{"id":"model-b"},{"id":"model-a"},{"id":"model-a"},{"id":""},{"name":"missing-id"}]}"""
        })
        assertEquals(listOf("model-a", "model-b"), result.map { it.id })
    }

    @Test fun discoveryPreservesServerNamesAndKeepsTheApiIdForRequests() = runBlocking {
        val endpoint = AssistantProvider.DEEPSEEK.baseUrl
        val detected = LedgerAssistantClient.listModels(AssistantConfig(endpoint, "", "test-placeholder"),
            AssistantTransport { _, _, _, _ ->
                200 to """{"data":[{"id":"deepseek-flash","name":"DeepSeek-V4.1-Flash"},
                    {"id":"other","display_name":"Other Model v7"},{"id":null},{"id":"bad\nid"}]}"""
            })
        assertEquals(listOf("deepseek-flash", "other"), detected.map { it.id })
        val flash = detected.first()
        assertEquals("DeepSeek-V4.1-Flash-1214", flash.displayName(AssistantProvider.DEEPSEEK))
        assertEquals("Other Model v7", detected.last().displayName(AssistantProvider.CUSTOM))
        val library = AssistantModelLibrary().saveTested(AssistantConfig(endpoint, flash.id, "test-placeholder"), flash.name)
        val profile = library.thinking(AssistantThinking.HIGH).models.single().profile()
        assertEquals("deepseek-flash", profile.model)
        assertEquals("DeepSeek-V4.1-Flash-1214", profile.displayName)
    }

    @Test
    fun unsupportedModelEndpointAndEmptyListsAreNotReportedAsDetectedModels() = runBlocking {
        val unavailable = runCatching {
            LedgerAssistantClient.listModels(config(), AssistantTransport { _, _, _, _ -> 404 to "private upstream error" })
        }.exceptionOrNull()
        assertTrue(unavailable is AssistantServiceException)
        assertFalse(unavailable.toString().contains("private upstream error"))
        assertTrue(runCatching {
            LedgerAssistantClient.listModels(config(), AssistantTransport { _, _, _, _ -> 200 to """{"data":[]}""" })
        }.isFailure)
    }

    @Test
    fun completionPayloadContainsFactsAndNotCredentialAndHandlesTokenParameterFallback() = runBlocking {
        var calls = 0
        val result = LedgerAssistantClient.complete(config(), "说明预算", "仅有分类汇总", AssistantTransport { connection, method, _, body ->
            calls++
            assertEquals("POST", method)
            val text = requireNotNull(body).toString(Charsets.UTF_8)
            assertFalse(text.contains(connection.apiKey))
            assertTrue(text.contains("仅有分类汇总"))
            val json = JSONObject(text)
            assertEquals("chat-model", json.getString("model"))
            assertFalse(json.getBoolean("stream"))
            if (calls == 1) {
                assertTrue(json.has("max_tokens"))
                400 to "Use max_completion_tokens instead of max_tokens"
            } else {
                assertTrue(json.has("max_completion_tokens"))
                assertFalse(json.has("max_tokens"))
                200 to """{"choices":[{"message":{"content":"预算解读"},"finish_reason":"stop"}]}"""
            }
        })
        assertEquals(2, calls)
        assertEquals("预算解读", result)
    }

    @Test
    fun knownPresetsDisableThinkingWithoutInjectingVendorFieldsIntoCustomGateways() = runBlocking {
        for (provider in listOf(AssistantProvider.DEEPSEEK, AssistantProvider.MIMO, AssistantProvider.CUSTOM)) {
            val connection = if (provider == AssistantProvider.CUSTOM) config() else AssistantConfig(provider.baseUrl, provider.modelIds.first(), "test-placeholder")
            LedgerAssistantClient.complete(connection.withThinking(AssistantThinking.OFF), "测试", transport = AssistantTransport { _, _, _, body ->
                val json = JSONObject(requireNotNull(body).toString(Charsets.UTF_8))
                if (provider == AssistantProvider.CUSTOM) assertFalse(json.has("thinking"))
                else assertEquals("disabled", json.getJSONObject("thinking").getString("type"))
                200 to """{"choices":[{"message":{"content":"完成"}}]}"""
            })
        }
    }

    @Test
    fun invalidKeyCharactersAreRejectedBeforeTransport() = runBlocking {
        var called = false
        assertTrue(runCatching {
            LedgerAssistantClient.listModels(config(key = "test\nplaceholder"), AssistantTransport { _, _, _, _ ->
                called = true
                200 to "{}"
            })
        }.isFailure)
        assertFalse(called)
    }

    @Test
    fun structuredReportsAndProviderPlainTextRemainReadable() {
        assertEquals(report, parseAssistantReport("```json\n${report.toJson()}\n```"))
        val fallback = parseAssistantReport("模型只返回普通文字")
        assertEquals("模型只返回普通文字", fallback.overview)
        assertEquals("", fallback.forecast)
        assertEquals("", parseAssistantReport("""{"overview":"观察","budget":null}""").budget)
        assertTrue(runCatching { parseAssistantReport("{\"overview\":\"被截断") }.exceptionOrNull() is AssistantReportFormatException)
    }

    @Test
    fun fingerprintsChangeForFactsEndpointModelAndCredentialWithoutStoringRawSecrets() {
        val original = assistantContextKey(config(), "本月100元")
        assertEquals(original, assistantContextKey(config(), "本月100元"))
        assertNotEquals(original, assistantContextKey(config(), "本月200元"))
        assertNotEquals(original, assistantContextKey(config(model = "other-model"), "本月100元"))
        assertNotEquals(original, assistantContextKey(config(key = "other-placeholder"), "本月100元"))
        assertNotEquals(original, assistantContextKey(AssistantConfig("https://other.example.test/v1", "chat-model", "test-placeholder"), "本月100元"))
        assertEquals(64, original.length)
        assertFalse(original.contains("test-placeholder"))
    }

    @Test
    fun appReentryMustBeStrictlyMoreThanTwelveHoursAfterReport() {
        assertEquals(43_200_000L, ASSISTANT_REFRESH_INTERVAL)
        val cache = AssistantReportCache("context", 1_000_000L, report)
        assertFalse(assistantShouldAutoAnalyze(cache.createdAt + 30L * 60L * 1000L, cache, AssistantAttempt(), true, true, false))
        assertFalse(assistantShouldAutoAnalyze(cache.createdAt + 11L * 60L * 60L * 1000L, cache, AssistantAttempt(), true, true, false))
        assertFalse(assistantShouldAutoAnalyze(1_001_000L, cache, AssistantAttempt(), true, true, false))
        assertFalse(assistantShouldAutoAnalyze(cache.createdAt + ASSISTANT_REFRESH_INTERVAL, cache, AssistantAttempt(), true, true, false))
        assertTrue(assistantShouldAutoAnalyze(cache.createdAt + ASSISTANT_REFRESH_INTERVAL + 1, cache, AssistantAttempt(), true, true, false))
    }

    @Test
    fun automaticAnalysisIsDisabledForEmptyDataOptOutAndRepeatedPageEntry() {
        assertFalse(assistantShouldAutoAnalyze(1_000_000L, null, AssistantAttempt(), false, true, false))
        assertFalse(assistantShouldAutoAnalyze(1_000_000L, null, AssistantAttempt(), true, false, false))
        assertFalse(assistantShouldAutoAnalyze(1_000_000L, null, AssistantAttempt(), true, true, true))
        assertTrue(assistantShouldAutoAnalyze(1_000_000L, null, AssistantAttempt(), true, true, false))
    }

    @Test
    fun failureDoesNotLoopAndFreshLaunchStillObservesCooldown() {
        val failed = AssistantAttempt("context", 900_000L, false)
        assertFalse(assistantShouldAutoAnalyze(900_000L, null, failed, true, true, true))
        assertFalse(assistantShouldAutoAnalyze(1_000_000L, null, failed, true, true, false))
        assertTrue(assistantShouldAutoAnalyze(failed.at + ASSISTANT_REFRESH_INTERVAL + 1, null, failed, true, true, false))
    }

    @Test
    fun changingFactsOrStayingOnThePageDoesNotInvalidateTheReport() {
        val cache = AssistantReportCache("old-facts", 1_000_000L, report)
        val sessionAt = 1_100_000L
        // There is deliberately no current-time or facts parameter: time passing and edits cannot refresh it.
        repeat(5) { assertFalse(assistantShouldAutoAnalyze(sessionAt, cache, AssistantAttempt(), true, true, false)) }
        assertEquals(report, cache.report)
        assertFalse(assistantShouldAutoAnalyze(900_000L, cache, AssistantAttempt(), true, true, false))
    }

    @Test
    fun aManualRefreshAfterEntryPreventsAnotherAutomaticReport() {
        val sessionAt = 4_000_000L
        val refreshed = AssistantReportCache("new-facts", sessionAt + 10_000, report)
        assertFalse(assistantShouldAutoAnalyze(sessionAt, refreshed, AssistantAttempt(), true, true, false))
        assertFalse(assistantShouldAutoAnalyze(sessionAt + ASSISTANT_REFRESH_INTERVAL * 2, refreshed, AssistantAttempt(), true, true, true))
    }
}
