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

    private fun streamWith(transport: AssistantTransport) = AssistantStreamTransport { connection, address, body, onDelta ->
        assertTrue(JSONObject(body.toString(Charsets.UTF_8)).getBoolean("stream"))
        val (status, raw) = transport.execute(connection, "POST", address, body)
        if (status !in 200..299) throw AssistantServiceException(status)
        val reply = JSONObject(raw).getJSONArray("choices").getJSONObject(0)
            .getJSONObject("message").getString("content")
        onDelta(reply)
        reply
    }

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
        val transport = AssistantTransport { _, _, _, payload ->
                calls++
                val messages = JSONObject(requireNotNull(payload).toString(Charsets.UTF_8)).getJSONArray("messages")
                val input = messages.getJSONObject(1).getString("content")
                assertFalse(input.contains("PRIVATE_"))
                assertTrue(input.contains("那上个月花了多少钱"))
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
        }
        val answer = runAssistantAgent(config, "那上个月花了多少钱？", previous, rows, AppPreferences(), now,
            stillCurrent = { true }, onEvidence = { shown = it }, zone = zone,
            transport = transport, streamTransport = streamWith(transport))
        assertEquals(2, calls)
        assertFalse(answer.local)
        assertEquals("上个月高铁支出 ¥120.00，共一笔。", answer.text)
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
        val transport = AssistantTransport { _, _, _, body ->
                requests++
                val messages = JSONObject(requireNotNull(body).toString(Charsets.UTF_8)).getJSONArray("messages")
                assertEquals(LEDGER_ASSISTANT_QUESTION_IDENTITY, messages.getJSONObject(0).getString("content"))
                val input = messages.getJSONObject(1).getString("content")
                assertTrue(input.contains("5407.70"))
                assertTrue(input.contains("近期同日对话"))
                assertTrue(input.contains("是不是花的有点多了"))
                response("没有预算就还不好判断，可以先设一个上限 🍊")
        }
        val answer = runAssistantAgent(config, "是不是花的有点多了？", previous, ledger, AppPreferences(), now,
            stillCurrent = { true }, onEvidence = { fail("Follow-up must not repeat the evidence") }, zone = zone,
            transport = transport, streamTransport = streamWith(transport))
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
    fun recentRestaurantQuestionAndCorrectionShareVerifiedDatesAndMerchantEvidence() = runBlocking {
        val savedRestaurant = Place(9, "青石小馆", PlaceKind.RESTAURANT, aliases = listOf("PRIVATE_ALIAS"))
        val rows = listOf(
            row(1, "2026-11-22", 1850, "other", "老乡鸡香菇鸡汤")
                .copy(note = "PRIVATE_NOTE", routeOrigin = "PRIVATE_ROUTE"),
            row(2, "2026-11-21", 2300, "other", "到店用餐").copy(placeId = savedRestaurant.id),
            row(3, "2026-11-20", 3600, "meal", "午饭").copy(placeName = "绿茶餐厅"),
            row(4, "2026-10-01", 4500, "meal", "老乡鸡"),
            row(5, "2026-11-19", 1000, "other", "纸巾").copy(note = "老乡鸡"),
            row(6, "2026-11-18", 450, "meal", "米饭")
        )
        val listQuestion = "看看我最近吃过哪些餐厅的饭"
        val correction = "你是不是看错了，我最近吃的不是老乡鸡吗"
        val range = "2026-10-25 至 2026-11-23"

        for (connection in listOf(AssistantConfig(), config)) {
            var shown = emptyList<AssistantLedgerEvidence>()
            var streams = 0
            val stream = AssistantStreamTransport { _, _, body, onDelta ->
                streams++
                val messages = JSONObject(body.toString(Charsets.UTF_8)).getJSONArray("messages")
                val context = messages.getJSONObject(1).getString("content")
                assertTrue(context.contains(range))
                assertTrue(context.contains("老乡鸡"))
                assertFalse(context.contains("PRIVATE_"))
                val reply = if (streams == 1) "最近记到老乡鸡、青石小馆和绿茶餐厅。" else "有的，11 月 22 日有一笔老乡鸡。"
                onDelta(reply)
                reply
            }
            suspend fun ask(text: String, previous: AssistantQueryTurn?) = runAssistantAgent(
                connection, text, previous, rows, AppPreferences(), now,
                stillCurrent = { true }, onEvidence = { shown = it }, zone = zone,
                transport = AssistantTransport { _, _, _, _ -> error("A clear merchant query should run on device") },
                streamTransport = stream, places = listOf(savedRestaurant)
            )

            val list = ask(listQuestion, null)
            assertTrue(list.text.contains("老乡鸡"))
            assertTrue(list.text.contains("青石小馆"))
            assertEquals(listOf(1L, 2L, 3L, 6L), shown.single().entries.map { it.id })
            assertEquals(range, shown.single().label)
            assertEquals(4, shown.single().matchedCount)

            val confirmed = ask(correction, list.turn)
            assertTrue(confirmed.text.contains("老乡鸡"))
            assertEquals(listOf(1L), shown.first().entries.map { it.id })
            assertEquals(1, shown.first().matchedCount)
            assertEquals(range, shown.first().label)
            assertEquals(if (connection.isConfigured) 2 else 0, streams)
        }
    }

    @Test
    fun disconnectedModelRetainsSafeLocalResultsAndDoesNotGuessUnknownTargets() = runBlocking {
        val rows = listOf(row(1, "2026-11-07", 12000, "multi:travel:高铁", "高铁票"))
        val transport = AssistantTransport { _, _, _, _ -> 401 to "secret upstream response" }
        val settings = AppPreferences()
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
    fun localRepliesUseTheNamedSubjectAndKeepTheRollingDateAndAmount() = runBlocking {
        val rows = listOf(
            row(1, "2026-10-02", 1250, "multi:drinks:奶茶", "奶茶"),
            row(2, "2026-11-01", 1350, "multi:drinks:奶茶", "奶茶"),
            row(3, "2026-11-07", 18600, "multi:travel:高铁", "高铁票"),
            row(4, "2026-10-20", 8500, "multi:travel:高铁", "高铁票")
        )
        val settings = AppPreferences()
        val tea = runAssistantAgent(AssistantConfig(), "最近三个月奶茶花了多少钱", null, rows, settings, now,
            stillCurrent = { true }, onEvidence = { assertEquals(2, it.single().matchedCount) }, zone = zone,
            transport = AssistantTransport { _, _, _, _ -> error("Offline query should not contact a model") })
        assertTrue(tea.local)
        assertTrue(tea.text.contains("近90天（含今天），奶茶一共花了 ¥26.00，共 2 笔"))
        assertTrue(tea.text.contains("2026-08-26 到 2026-11-23"))
        val train = runAssistantAgent(config, "最近一个月高铁花了多少钱", null, rows, settings, now,
            stillCurrent = { true }, onEvidence = { assertEquals(1, it.single().matchedCount) }, zone = zone,
            transport = AssistantTransport { _, _, _, _ -> 503 to "Unavailable" })
        assertTrue(train.local)
        assertTrue(train.text.contains("近30天（含今天），高铁一共花了 ¥186.00，共 1 笔"))
        assertTrue(train.text.contains("2026-10-25 到 2026-11-23"))
        assertFalse(tea.text.contains("问题指定的分类/标签"))
        assertFalse(train.text.contains("问题指定的分类/标签"))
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
            stillCurrent = { true }, onEvidence = { shown = it.single().summary.contains("3.00") }, zone = zone,
            transport = showPlan, streamTransport = streamWith(showPlan))
        assertTrue(reply.local)
        assertTrue(shown)
        val stale = runCatching {
            runAssistantAgent(config, "本月花了多少？", null, rows, AppPreferences(), now,
                stillCurrent = { false }, onEvidence = { fail("Stale evidence exposed") }, zone = zone,
                transport = AssistantTransport { _, _, _, _ -> response(plan(scope())) })
        }.exceptionOrNull()
        assertTrue(stale is AssistantLedgerChangedException)
    }
    @Test
    fun staleStreamRejectsLaterDeltasAndKeepsSnapshotsOutOfSuccessfulHistory() = runBlocking {
        val rows = listOf(row(1, "2026-11-07", 300, "meal", "午餐"))
        var current = true
        val visible = mutableListOf<String>()
        val failure = runCatching {
            runAssistantAgent(config, "本月花了多少？", null, rows, AppPreferences(), now,
                stillCurrent = { current }, onEvidence = {}, zone = zone,
                transport = AssistantTransport { _, _, _, _ -> response(plan(scope())) },
                streamTransport = AssistantStreamTransport { _, _, _, emit ->
                    emit("花了")
                    current = false
                    emit("¥3.00")
                    "花了¥3.00"
                }, onDelta = { visible += it })
        }.exceptionOrNull()
        assertEquals(listOf("花了"), visible)
        assertTrue(failure is AssistantLedgerChangedException)
    }

    @Test
    fun unsupportedStreamingHasAnExplicitLocalExplanation() = runBlocking {
        val rows = listOf(row(1, "2026-11-07", 300, "meal", "午餐"))
        val reply = runAssistantAgent(config, "本月花了多少？", null, rows, AppPreferences(), now,
            stillCurrent = { true }, onEvidence = {}, zone = zone,
            transport = AssistantTransport { _, _, _, _ -> response(plan(scope())) },
            streamTransport = AssistantStreamTransport { _, _, _, _ ->
                throw AssistantStreamException(unsupported = true)
            })
        assertTrue(reply.local)
        assertTrue(reply.text.contains("没有提供流式回复"))
    }

    @Test
    fun requestedShopNamesAreStreamedForThisTurnOnly() = runBlocking {
        val row = row(1, "2026-11-07", 300, "meal", "DO_NOT_SEND_TITLE")
            .copy(placeName = "青山书店", note = "DO_NOT_SEND_NOTE")
        val reply = runAssistantAgent(config, "本月去过哪些店？", null, listOf(row), AppPreferences(), now,
            stillCurrent = { true }, onEvidence = {}, zone = zone,
            transport = AssistantTransport { _, _, _, body ->
                val request = JSONObject(requireNotNull(body).toString(Charsets.UTF_8))
                assertFalse(request.getBoolean("stream"))
                assertFalse(request.toString().contains("青山书店"))
                response(plan(scope()))
            },
            streamTransport = AssistantStreamTransport { _, _, body, emit ->
                val request = JSONObject(body.toString(Charsets.UTF_8))
                assertTrue(request.getBoolean("stream"))
                val userMessage = request.getJSONArray("messages").getJSONObject(1).getString("content")
                assertTrue(userMessage.contains("青山书店"))
                assertFalse(userMessage.contains("DO_NOT_SEND_"))
                emit("青山书店。")
                "青山书店。"
            })
        assertFalse(reply.local)
        assertEquals("青山书店。", reply.text)
        assertFalse(reply.turn.verifiedFacts.contains("青山书店"))
    }

}
