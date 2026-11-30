package icu.freefeng.singleentry.data

import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class AssistantAgentTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val today = LocalDate.parse("2026-11-23")
    private val now = millis("2026-11-23")
    private val config = AssistantConfig("https://example.test/v1", "model", "test-key")

    private fun millis(date: String) = LocalDate.parse(date).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

    private fun scope(
        start: String? = "2026-11-01",
        end: String? = null,
        flow: String = "expense",
        include: List<Pair<String, String>> = emptyList(),
        exclude: List<Pair<String, String>> = emptyList(),
        order: String = "recent",
        limit: Int = 10,
        matchAll: Boolean = false
    ): JSONObject {
        fun filters(values: List<Pair<String, String>>) =
            JSONArray(values.map { JSONObject().put("kind", it.first).put("value", it.second) })
        return JSONObject().put("start", start ?: JSONObject.NULL).put("end", end ?: JSONObject.NULL)
            .put("flow", flow).put("include", filters(include)).put("exclude", filters(exclude))
            .put("order", order).put("limit", limit).put("matchAll", matchAll)
    }

    private fun plan(vararg scopes: JSONObject): String =
        JSONObject().put("action", "query").put("scopes", JSONArray(scopes.toList())).toString()

    private fun parsed(raw: String, question: String = "比较两个月") =
        (parseAssistantQueryPlan(raw, today, question) as AssistantQueryPlan.Search).scopes

    private fun row(id: Long, day: String, cents: Long, category: String, title: String) =
        LedgerEntry(id = id, title = title, amountCents = cents, category = category, timestamp = millis(day))

    private fun response(content: String) = 200 to JSONObject().put("choices",
        JSONArray().put(JSONObject().put("message", JSONObject().put("content", content)))).toString()

    @Test
    fun onlyValidReadPlansWithUserProvidedNamesAreAccepted() {
        assertNull(parseAssistantQueryPlan("""{"action":"write","query":"anything"}""", today, "修改账单"))
        assertNull(parseAssistantQueryPlan(plan(scope(start = "2026-11-31")), today, "查账"))
        assertNull(parseAssistantQueryPlan(plan(scope(start = "2026-11-24")), today, "查账"))
        assertNull(parseAssistantQueryPlan(plan(scope(limit = 51)), today, "查账"))
        assertNull(parseAssistantQueryPlan(plan(scope(include = listOf("keyword" to "秘密店铺"))), today, "查账"))
        assertNull(parseAssistantQueryPlan(plan(scope(include = listOf("tag" to "虚构标签"))), today, "查账"))
        assertNotNull(parseAssistantQueryPlan(plan(scope(include = listOf("keyword" to "青山"))), today, "那上个月呢",
            AssistantQueryTurn("青山书店花了多少")))
        assertNotNull(parseAssistantQueryPlan(plan(scope(include = listOf("tag" to "高铁"))), today, "查高铁"))
    }

    @Test
    fun scopedComparisonUsesFullLocalMatchesAndSkipsNotesAndFutureRows() {
        val scopes = parsed(plan(
            scope(include = listOf("dining" to "餐饮"), exclude = listOf("tag" to "奶茶"), order = "largest", limit = 1),
            scope(start = "2026-10-01", end = "2026-10-31", include = listOf("dining" to "餐饮"),
                exclude = listOf("tag" to "奶茶"))
        ))
        val rows = listOf(
            row(1, "2026-11-03", 1450, "multi:meals:汤面", "PRIVATE_NOODLES"),
            row(2, "2026-11-05", 2300, "meal", "PRIVATE_CHICKEN"),
            row(3, "2026-11-07", 1900, "multi:drinks:奶茶", "奶茶"),
            row(4, "2026-10-04", 1025, "meal", "PRIVATE_RICE"),
            row(5, "2026-11-24", 20300, "meal", "未来支出"),
            row(6, "2026-11-06", 29360, "meal", "仅备注").copy(type = EntryType.NOTE),
            row(7, "2026-11-06", 4000, "multi:groceries:纸巾", "纸巾"),
            row(8, "2026-11-07", 8000, "meal", "退款").copy(type = EntryType.INCOME, incomeSource = "refund")
        )
        val result = runAssistantLedgerTool(scopes, rows, now, zone)
        assertEquals(listOf(2L), result.evidence[0].entries.map { it.id })
        assertEquals(2, result.evidence[0].matchedCount)
        assertTrue(result.evidence[0].summary.contains("37.50"))
        assertEquals(listOf(4L), result.evidence[1].entries.map { it.id })
        assertFalse(result.facts.contains("PRIVATE"))
        val data = JSONObject(result.facts.substringAfter('\n'))
        assertEquals("23.00", data.getJSONArray("结果").getJSONObject(0).getString("最大金额"))
        assertEquals("27.25", data.getJSONArray("差额").getJSONObject(0).getString("支出差额"))
    }

    @Test
    fun separateRouteEndpointsAndLegacyTagsMatchLocally() {
        val scopes = parsed(plan(scope(start = null, include = listOf(
            "tag" to "高铁", "origin" to "阜阳", "destination" to "杭州"
        ), matchAll = true)), "从阜阳到杭州的高铁")
        val outbound = row(1, "2026-10-07", 20000, "transport", "动车票").copy(routeOrigin = "阜阳西", routeDestination = "杭州东")
        val inbound = outbound.copy(id = 2, routeOrigin = "杭州东", routeDestination = "阜阳西")
        val result = runAssistantLedgerTool(scopes, listOf(outbound, inbound), now, zone)
        assertEquals(listOf(1L), result.evidence.single().entries.map { it.id })
        assertFalse(result.facts.contains("阜阳"))
        assertFalse(result.facts.contains("杭州"))
        assertFalse(result.facts.contains("动车票"))
    }

    @Test
    fun workflowPlansWithFollowUpContextAndOnlySendsAggregatedResults() = runBlocking {
        val previous = AssistantQueryTurn("这月高铁花了多少？", "2026-11-01 至 2026-11-23 支出 · 标签「高铁」",
            verifiedFacts = "之前的统计：220.00")
        val rows = listOf(row(1, "2026-10-07", 12000, "multi:travel:高铁", "PRIVATE_TICKET")
            .copy(note = "PRIVATE_NOTE", placeName = "PRIVATE_PLACE"))
        var calls = 0
        var shown = emptyList<AssistantLedgerEvidence>()
        val answer = runAssistantAgent(config, "那上个月呢？", previous, rows, AppPreferences(), now,
            stillCurrent = { true }, onEvidence = { shown = it }, zone = zone, transport = AssistantTransport { _, _, _, payload ->
                calls++
                val messages = JSONObject(requireNotNull(payload).toString(Charsets.UTF_8)).getJSONArray("messages")
                val input = messages.getJSONObject(1).getString("content")
                assertFalse(input.contains("PRIVATE_"))
                assertTrue(input.contains("那上个月呢"))
                if (calls == 1) {
                    assertTrue(input.contains(previous.scopeSummary))
                    assertFalse(input.contains("120.00"))
                    assertFalse(input.contains(previous.verifiedFacts))
                    response(plan(scope(start = "2026-10-01", end = "2026-10-31", include = listOf("tag" to "高铁"))))
                } else {
                    assertEquals(listOf(1L), shown.single().entries.map { it.id })
                    assertTrue(input.contains("120.00"))
                    assertTrue(input.contains("2026-10-01 至 2026-10-31"))
                    response("上个月高铁支出 ¥120.00，共一笔。")
                }
            })
        assertEquals(2, calls)
        assertFalse(answer.local)
        assertTrue(answer.text.contains("120.00"))
        assertTrue(answer.turn.scopeSummary.contains("高铁"))
    }

    @Test
    fun groundedFollowUpBypassesPlannerAndDoesNotLookUpLedgerRowsAgain() = runBlocking {
        val previous = AssistantQueryTurn(
            "本月餐饮花了多少？", "2026-11-01 至 2026-11-23 · 餐饮",
            verifiedFacts = """{"结果":[{"支出":"5407.70","支出笔数":350}]}""",
            conversation = listOf(AssistantConversationPair("本月餐饮花了多少？", "一共 5407.70 元。"))
        )
        val ledger = object : AbstractList<LedgerEntry>() {
            override val size: Int get() = error("Follow-up must not read the ledger")
            override fun get(index: Int): LedgerEntry = error("Follow-up must not read a row")
        }
        var requests = 0
        val answer = runAssistantAgent(config, "是不是花的有点多了？", previous, ledger, AppPreferences(), now,
            stillCurrent = { true }, onEvidence = { fail("Follow-up must not repeat the evidence") }, zone = zone,
            transport = AssistantTransport { _, _, _, body ->
                requests++
                val messages = JSONObject(requireNotNull(body).toString(Charsets.UTF_8)).getJSONArray("messages")
                assertEquals(LEDGER_ASSISTANT_QUESTION_IDENTITY, messages.getJSONObject(0).getString("content"))
                val input = messages.getJSONObject(1).getString("content")
                assertTrue(input.contains("5407.70"))
                assertTrue(input.contains("近期同日对话"))
                assertTrue(input.contains("是不是花的有点多了"))
                response("没有预算就还不好判断，可以先设一个上限 🍊")
            })
        assertEquals(1, requests)
        assertTrue(answer.turn.continuesQuery)
        assertTrue(answer.turn.verifiedFacts.isEmpty())
        assertFalse(answer.local)
    }

    @Test
    fun explicitScopeChangesAndStaleFactsCannotUseTheFollowUpShortcut() {
        val cached = AssistantQueryTurn("本月餐饮花了多少？", verifiedFacts = "120.00")
        listOf("那上个月呢？", "那交通是不是也太高了", "如果不算咖啡呢", "只看工作日怎么样").forEach {
            assertFalse(it, canReuseAssistantQuery(it, cached))
        }
        assertFalse(canReuseAssistantQuery("是不是有点多了？", cached.copy(verifiedFacts = "")))
    }

    @Test
    fun disconnectedModelRetainsSafeLocalResultsAndDoesNotGuessUnknownTargets() = runBlocking {
        val rows = listOf(row(1, "2026-11-07", 12000, "multi:travel:高铁", "高铁票"))
        val transport = AssistantTransport { _, _, _, _ -> 401 to "secret upstream response" }
        val settings = AppPreferences(multiLevelExpenseEnabled = true)
        val match = runAssistantAgent(config, "本月高铁花了多少？", null, rows, settings, now,
            stillCurrent = { true }, onEvidence = { assertEquals(1, it.single().matchedCount) }, zone = zone, transport = transport)
        val unknown = runAssistantAgent(config, "本月红伞花了多少？", null, rows, settings, now,
            stillCurrent = { true }, onEvidence = { fail("Unknown item broadened to all entries") }, zone = zone, transport = transport)
        assertTrue(match.local)
        assertTrue(match.text.contains("120.00"))
        assertFalse(match.text.contains("secret upstream"))
        assertFalse(unknown.text.contains("120.00"))
    }

    @Test
    fun answerFailureKeepsEvidenceAndStaleSnapshotDoesNotPublishIt() = runBlocking {
        val rows = listOf(row(1, "2026-11-07", 300, "meal", "午餐"))
        var shown = false
        var calls = 0
        val showPlan = AssistantTransport { _, _, _, _ ->
            if (++calls == 1) response(plan(scope())) else 503 to "unavailable"
        }
        val reply = runAssistantAgent(config, "本月花了多少？", null, rows, AppPreferences(), now,
            stillCurrent = { true }, onEvidence = { shown = it.single().summary.contains("3.00") }, zone = zone, transport = showPlan)
        assertTrue(reply.local)
        assertTrue(shown)
        val stale = runCatching {
            runAssistantAgent(config, "本月花了多少？", null, rows, AppPreferences(), now,
                stillCurrent = { false }, onEvidence = { fail("Stale evidence exposed") }, zone = zone,
                transport = AssistantTransport { _, _, _, _ -> response(plan(scope())) })
        }.exceptionOrNull()
        assertTrue(stale is AssistantLedgerChangedException)
    }
}
