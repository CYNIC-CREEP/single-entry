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


    private fun call(id: String, name: String, args: JSONObject) = JSONObject().put("id", id).put("type", "function")
        .put("function", JSONObject().put("name", name).put("arguments", args.toString()))

    private fun calls(vararg calls: JSONObject) = JSONObject()
        .put("content", JSONObject.NULL).put("tool_calls", JSONArray(calls.toList()))
        .put("reasoning_content", "tool-turn continuation")

    private fun answer(text: String) = JSONObject().put("content", text)

    private fun model(vararg responses: JSONObject, check: (Int, JSONArray) -> Unit = { _, _ -> }): AssistantTransport {
        var index = 0
        return AssistantTransport { selected, _, _, body ->
            assertEquals(config, selected)
            val request = JSONObject(requireNotNull(body).toString(Charsets.UTF_8))
            assertEquals("model", request.getString("model"))
            val names = request.getJSONArray("tools").let { definitions ->
                List(definitions.length()) { definitions.getJSONObject(it).getJSONObject("function").getString("name") }
            }
            assertEquals(setOf("resolve_dates", "find_tags", "find_merchants", "search_ledger",
                "analyze_month", "identify_tags", "prepare_tag_review", "open_page"), names.toSet())
            check(index, request.getJSONArray("messages"))
            val reply = responses[index++].put("role", "assistant")
            val choice = JSONObject().put("message", reply)
                .put("finish_reason", if (reply.has("tool_calls")) "tool_calls" else "stop")
            200 to JSONObject().put("choices", JSONArray().put(choice)).toString()
        }
    }

    private fun search(vararg scopes: JSONObject) = JSONObject().put("scopes", JSONArray(scopes.toList()))

    private fun envelope(message: JSONObject): String = JSONObject().put("choices", JSONArray().put(
        JSONObject().put("message", message).put("finish_reason", if (message.has("tool_calls")) "tool_calls" else "stop")
    )).toString()

    @Test
    fun markupIsNeverExecutedOrEchoedAndOneCorrectionCanRecoverARealReceipt() = runBlocking {
        val rows = listOf(row(1, "2026-11-05", 1200, "meal", "PRIVATE_ROW"))
        val leaked = "<｜｜DSML｜｜calls><｜｜DSML｜｜invoke name=\"prepare_ledger_change\">PRIVATE_CALL"
        val provider = model(
            answer(leaked),
            calls(call("sum", "search_ledger", search(scope(end = "2026-11-23")))),
            answer("【答复】本月支出 12 元。")
        ) { index, messages ->
            assertFalse(messages.toString().contains("PRIVATE_"))
            if (index == 1) {
                assertEquals(2, messages.length())
                assertTrue(messages.getJSONObject(0).getString("content").contains("tool_calls"))
            }
        }
        var queried = 0
        val output = mutableListOf<String>()
        val result = runAssistantAgent(config, "本月花了多少？", null, rows, now, { true }, {
            queried++
            assertEquals(1, it.single().matchedCount)
        }, zone, transport = provider, onDelta = { output += it })
        assertNull(result.proposal)
        assertEquals(1, queried)
        assertEquals("本月支出 12 元。", result.text)
        assertEquals(listOf(result.text), output)
    }

    @Test
    fun repeatedTextCallsStopAndWriteRequestsAreNotReplayed() = runBlocking {
        for ((question, limit) in listOf("本月支出多少" to 2, "把早餐改成咖啡" to 1)) {
            var requests = 0
            val provider = AssistantStreamTransport { _, _, _, emit ->
                requests++
                emit("【答复】<|")
                emit("|DS")
                emit("ML||invoke name=\"prepare_ledger_change\">PRIVATE")
                error("Markup should interrupt the response")
            }
            val failure = runCatching {
                runAssistantAgent(config, question, null, emptyList(), now, { true }, { fail("unexpected query") },
                    zone, streamTransport = provider, onDelta = { fail("markup reached the UI") })
            }.exceptionOrNull()
            assertTrue(failure is AssistantToolRunException)
            assertFalse(failure.toString().contains("PRIVATE"))
            assertEquals(limit, requests)
        }
    }

    @Test
    fun neverReplayAfterVisibleTextWhenMarkupArrivesLate() = runBlocking {
        val visible = mutableListOf<String>()
        var requests = 0
        val failure = runCatching {
            runAssistantAgent(config, "分析本月开销", null, emptyList(), now, { true }, {}, zone,
                streamTransport = AssistantStreamTransport { _, _, _, emit ->
                    requests++
                    emit("【答复】先看这部分。<")
                    emit("｜DSML｜calls>")
                    error("Markup should interrupt the response")
                }, onDelta = { visible += it })
        }.exceptionOrNull()
        assertTrue(failure is AssistantToolRunException)
        assertEquals(1, requests)
        assertEquals(listOf("先看这部分。"), visible)
    }

    @Test
    fun followUpIncludesBothSidesOfEarlierDialogueButNoToolsFromThatHistory() = runBlocking {
        val prior = AssistantChatTurn(
            "query", "刚才两种建议怎么选", "可以先按周比较，再按店铺比较。",
            contextKey = "same", followUp = AssistantQueryTurn("刚才两种建议怎么选")
        )
        val interrupted = prior.copy(id = "interrupted", question = "private-failed",
            answer = "<｜｜DSML｜｜calls>do-not-replay")
        val stored = AssistantChatDay(today.toString(), listOf(prior, interrupted))
        val previous = decodeAssistantChatDay(stored.day, encodeAssistantChatDay(stored)).previousQuestion("same")
        val transport = model(answer("可以按周比较。")) { _, messages ->
            val prompt = messages.getJSONObject(1).getString("content")
            assertTrue(prior.question in prompt)
            assertTrue(prior.answer!! in prompt)
            assertTrue(prompt.endsWith("那第一个呢"))
            assertFalse("private-failed" in prompt)
            assertFalse("do-not-replay" in prompt)
        }
        val result = runAssistantAgent(config, "那第一个呢", previous, emptyList(), now,
            stillCurrent = { true }, onEvidence = { fail() }, zone = zone, transport = transport)
        assertEquals("可以按周比较。", result.text)
    }

    @Test
    fun greetingStreamsWithoutToolsOrPriorLedgerContext() = runBlocking {
        val visible = mutableListOf<String>()
        val stream = AssistantStreamTransport { _, _, body, emit ->
            val request = JSONObject(body.toString(Charsets.UTF_8))
            assertTrue(request.getBoolean("stream"))
            assertFalse(request.has("tools"))
            assertFalse(request.has("tool_choice"))
            assertFalse(request.toString().contains("PRIVATE_"))
            emit("你好，")
            assertEquals(listOf("你好，"), visible)
            emit("我在呢。")
            envelope(answer("你好，我在呢。"))
        }
        val previous = AssistantQueryTurn("PRIVATE_PREVIOUS")
        val reply = runAssistantAgent(config, "你好", previous,
            listOf(row(1, "2026-11-05", 1200, "meal", "PRIVATE_ROW")), now,
            stillCurrent = { true }, onEvidence = { fail("Greeting returned bills") }, zone = zone,
            streamTransport = stream, onDelta = { visible += it })
        assertEquals(listOf("你好，", "我在呢。"), visible)
        assertEquals(visible.joinToString(""), reply.text)
        assertNull(reply.turn.reusableScope)
    }

    @Test
    fun verifiedTotalsCanStreamWithoutAnExplicitFinalToolFlag() = runBlocking {
        var turn = 0
        val visible = mutableListOf<String>()
        val stream = AssistantStreamTransport { _, _, body, emit ->
            val request = JSONObject(body.toString(Charsets.UTF_8))
            assertTrue(request.getBoolean("stream"))
            assertTrue(request.has("tools"))
            assertFalse(request.has("tool_choice"))
            assertFalse(request.toString().contains("PRIVATE_ROW"))
            if (++turn == 1) {
                emit("先查一下")
                assertTrue(visible.isEmpty())
                envelope(calls(call("sum", "search_ledger", search(scope(end = "2026-11-23"))))
                    .put("content", "先查一下"))
            } else {
                assertTrue(resultFor(request.getJSONArray("messages"), "sum").getBoolean("ok"))
                emit("【答")
                assertTrue(visible.isEmpty())
                emit("复】本月")
                assertEquals(listOf("本月"), visible)
                emit("花了 ¥12。")
                envelope(answer("【答复】本月花了 ¥12。"))
            }
        }
        val reply = runAssistantAgent(config, "本月花了多少？", null,
            listOf(row(1, "2026-11-05", 1200, "meal", "PRIVATE_ROW")), now,
            stillCurrent = { true }, onEvidence = { assertEquals(1, it.single().matchedCount) }, zone = zone,
            streamTransport = stream, onDelta = { visible += it })
        assertEquals(2, turn)
        assertEquals(listOf("本月", "花了 ¥12。"), visible)
        assertEquals(visible.joinToString(""), reply.text)
    }

    @Test
    fun anEarlyAnswerMarkerCannotBypassTheAmountCheckOrPublishAfterSnapshotChanges() = runBlocking {
        var requests = 0
        val failure = runCatching {
            runAssistantAgent(config, "本月花了多少？", null, emptyList(), now,
                stillCurrent = { true }, onEvidence = { fail("No ledger query") }, zone = zone,
                streamTransport = AssistantStreamTransport { _, _, _, emit ->
                    requests++
                    emit("【答复】¥900")
                    envelope(answer("【答复】¥900"))
                }, onDelta = { fail("Unverified amount leaked") })
        }.exceptionOrNull()
        assertTrue(failure is AssistantToolRunException)
        assertEquals(2, requests)
        var current = true
        val received = mutableListOf<String>()
        val stale = runCatching {
            runAssistantAgent(config, "你好", null, emptyList(), now, { current }, {}, zone,
                streamTransport = AssistantStreamTransport { _, _, _, emit ->
                    emit("你好")
                    current = false
                    emit("旧消息")
                    envelope(answer("你好旧消息"))
                }, onDelta = { received += it })
        }.exceptionOrNull()
        assertTrue(stale is AssistantLedgerChangedException)
        assertEquals(listOf("你好"), received)
    }

    @Test
    fun modelRequestsAStreamingAnswerOnlyAfterASuccessfulToolBatch() = runBlocking {
        val rows = listOf(row(1, "2026-11-05", 1200, "meal", "午饭"))
        val request = search(scope(end = "2026-11-23")).put("finish_after_tools", true)
        val first = calls(
            call("sum", "search_ledger", request),
            call("invalid", "find_tags", JSONObject().put("queries", "invalid"))
        )
        val second = calls(call("sum-again", "search_ledger", request))
        val responses = listOf(first, second, answer("本月花了 ¥12。"))
        var count = 0
        val transport = AssistantTransport { _, _, _, bytes ->
            val payload = JSONObject(requireNotNull(bytes).toString(Charsets.UTF_8))
            assertEquals(count == 2, payload.has("tool_choice"))
            if (count == 2) assertEquals("none", payload.getString("tool_choice"))
            val choice = JSONObject().put("message", responses[count++].put("role", "assistant"))
            200 to JSONObject().put("choices", JSONArray().put(choice)).toString()
        }
        val reply = runAssistantAgent(config, "本月花了多少？", null, rows, now,
            stillCurrent = { true }, onEvidence = {}, zone = zone, transport = transport)
        assertEquals("本月花了 ¥12。", reply.text)
        assertEquals(3, count)
    }

    private fun resultFor(messages: JSONArray, id: String): JSONObject {
        val result = (0 until messages.length()).map(messages::getJSONObject).single {
            it.optString("role") == "tool" && it.optString("tool_call_id") == id
        }
        return JSONObject(result.getString("content"))
    }

    @Test
    fun modelPreparesScopedReviewAndNavigationWithoutWritingAnyLedgerData() = runBlocking {
        val rows = listOf(
            row(1, "2026-11-07", 200, "other", "PRIVATE_鸡蛋"),
            row(2, "2026-10-07", 400, "other", "PRIVATE_土豆")
        )
        val transport = model(
            calls(call("review", "prepare_tag_review", JSONObject().put("start", "2026-11-01").put("end", JSONObject.NULL)),
                call("page", "open_page", JSONObject().put("page", "tags"))),
            answer("有1笔标签建议，你可以核对后保存。")
        ) { step, messages ->
            if (step == 1) {
                assertEquals(1, resultFor(messages, "review").getInt("suggestions"))
                assertTrue(resultFor(messages, "page").getBoolean("ok"))
                assertFalse("PRIVATE_" in messages.toString())
            }
        }
        val reply = runAssistantAgent(
            config, "检查本月的标签，再打开标签管理", null, rows, now,
            stillCurrent = { true }, onEvidence = { fail("Previewing tag candidates is not an amount query") },
            zone = zone, transport = transport,
            recognize = { candidates ->
                assertEquals(listOf(1L), candidates.map { it.id })
                candidates.map { it.copy(category = "multi:fresh:鸡蛋") }
            }
        )
        assertEquals(listOf(AssistantPage.REVIEW_TAGS, AssistantPage.TAGS), reply.actions.map { it.page })
        assertEquals("other", rows.first().category)
        val chat = AssistantChatDay(today.toString(), listOf(
            AssistantChatTurn("preview", "检查本月的标签", answer = reply.text, actions = reply.actions)
        ))
        assertEquals(chat, decodeAssistantChatDay(chat.day, encodeAssistantChatDay(chat)))
    }

    @Test
    fun modelDiscoversFoodTagsAndSumsOnlyItsSelectedTags() = runBlocking {
        val rows = listOf(
            row(1, "2026-11-16", 1500, "multi:groceries:薯片", "PRIVATE_CHIPS"),
            row(2, "2026-11-17", 600, "multi:drinks:碳酸饮料", "PRIVATE_SODA"),
            row(3, "2026-11-17", 2500, "multi:groceries:纸巾", "PRIVATE_TISSUE"),
            row(4, "2026-10-10", 9999, "multi:groceries:薯片", "PRIVATE_OLD")
        )
        val request = search(scope(start = "2026-10-25", end = "2026-11-23",
            include = listOf("tag" to "multi:groceries:薯片", "tag" to "multi:drinks:碳酸饮料")))
        var evidence = emptyList<AssistantLedgerEvidence>()
        val deltas = mutableListOf<String>()
        val finalText = "这30天按薯片和含糖汽水统计，记了2笔，共 ¥21.00。"
        val transport = model(
            calls(call("dates", "resolve_dates", JSONObject().put("periods", JSONArray(listOf("最近")))),
                call("tags", "find_tags", JSONObject().put("queries", JSONArray(listOf("垃圾食品", "薯片", "碳酸饮料"))))),
            calls(call("sum", "search_ledger", request)),
            answer(finalText)
        ) { step, messages ->
            assertFalse(messages.toString().contains("PRIVATE_"))
            when (step) {
                0 -> assertFalse(messages.toString().contains("\"role\":\"tool\""))
                1 -> {
                    assertTrue(resultFor(messages, "dates").getBoolean("ok"))
                    assertTrue(resultFor(messages, "tags").toString().contains("multi:groceries:薯片"))
                    assertTrue(messages.toString().contains("tool-turn continuation"))
                }
                2 -> {
                    val summary = resultFor(messages, "sum").getJSONObject("data").getJSONArray("结果").getJSONObject(0)
                    assertEquals("21.00", summary.getString("支出"))
                    assertEquals(2, summary.getInt("支出笔数"))
                }
            }
        }
        val reply = runAssistantAgent(config, "最近买垃圾食品花了多少钱，范围可以广泛一点", null, rows, now,
            stillCurrent = { true }, onEvidence = { evidence = it }, zone = zone, transport = transport,
            onDelta = { deltas += it })
        assertEquals(finalText, reply.text)
        assertEquals(finalText, deltas.joinToString(""))
        assertEquals(setOf(1L, 2L), evidence.single().entries.map { it.id }.toSet())
    }

    @Test
    fun invalidCallReturnsAnErrorToModelBeforeTheCorrectedToolRuns() = runBlocking {
        val rows = listOf(row(1, "2026-11-05", 1200, "meal", "午饭"))
        val transport = model(
            calls(call("bad", "search_ledger", search(scope(start = "2026-20-05")))),
            calls(call("good", "search_ledger", search(scope(end = "2026-11-23")))),
            answer("本月一共记了1笔，花了 ¥12.00。")
        ) { index, messages ->
            if (index == 1) assertFalse(resultFor(messages, "bad").getBoolean("ok"))
            if (index == 2) assertTrue(resultFor(messages, "good").getBoolean("ok"))
        }
        var executions = 0
        val reply = runAssistantAgent(config, "本月花了多少？", null, rows, now,
            stillCurrent = { true }, onEvidence = { executions++; assertEquals(1, it.single().matchedCount) },
            zone = zone, transport = transport)
        assertEquals(1, executions)
        assertTrue("12.00" in reply.text)
    }

    @Test
    fun modelChangesTheRollingDatesAndExplicitlyInheritsDiningFilters() = runBlocking {
        val reference = parsed(plan(scope(include = listOf("merchant" to "老乡鸡"))), "本月老乡鸡")
            .single().copy(merchantDiningOnly = true)
        val previous = AssistantQueryTurn("最近吃了几次老乡鸡", reusableScope = reference)
        val rows = listOf(
            row(1, "2026-11-18", 600, "meal", "老乡鸡"),
            row(2, "2026-10-07", 1200, "meal", "老乡鸡"),
            row(3, "2026-11-20", 2100, "multi:subscriptions:其他会员", "老乡鸡会员"),
            row(4, "2026-11-20", 6500, "meal", "其他店")
        )
        fun inherited(start: String) = JSONObject().put("start", start).put("end", "2026-11-23")
            .put("inherit_filters", true)
        val transport = model(
            calls(call("windows", "resolve_dates", JSONObject().put("periods", JSONArray(listOf("最近一周", "最近一年"))))),
            calls(call("inherited", "search_ledger", search(inherited("2026-11-17"), inherited("2025-11-24")))),
            answer("最近一周1笔 ¥6.00，最近一年2笔 ¥18.00。")
        ) { index, messages ->
            if (index == 0) assertTrue("有一组已核验的旧筛选条件" in messages.toString())
            if (index == 2) {
                val result = resultFor(messages, "inherited").getJSONObject("data").getJSONArray("结果")
                assertEquals("6.00", result.getJSONObject(0).getString("支出"))
                assertEquals("18.00", result.getJSONObject(1).getString("支出"))
            }
        }
        val reply = runAssistantAgent(config, "那最近一周呢，最近一年呢", previous, rows, now,
            stillCurrent = { true }, onEvidence = { evidence -> assertEquals(listOf(1, 2), evidence.map { it.matchedCount }) },
            zone = zone, transport = transport)
        val inheritedScope = requireNotNull(reply.turn.reusableScope)
        assertTrue(inheritedScope.merchantDiningOnly)
        assertEquals("老乡鸡", inheritedScope.include.single().value)
    }

    @Test
    fun ungroundedModelAmountsAreNotShownOrReplacedByLocalSearch() = runBlocking {
        val rows = object : AbstractList<LedgerEntry>() {
            override val size: Int get() = error("Ledger must not be inspected without a search call")
            override fun get(index: Int): LedgerEntry = error("Ledger must not be inspected without a search call")
        }
        val calls = mutableListOf<Int>()
        val transport = model(answer("你最近花了 ¥200。"), answer("你最近花了200元。")) { index, _ -> calls += index }
        val failure = runCatching {
            runAssistantAgent(config, "最近花了多少钱？", null, rows, now,
                stillCurrent = { true }, onEvidence = { fail("No tool was called") },
                zone = zone, transport = transport, onDelta = { fail("An unverified number reached the chat") })
        }.exceptionOrNull()
        assertTrue(failure is AssistantToolRunException)
        assertEquals(listOf(0, 1), calls)
    }

    @Test
    fun noSelectedModelDoesNotExecuteAnySearch() = runBlocking {
        val failure = runCatching {
            runAssistantAgent(AssistantConfig(), "最近花了多少钱？", null, emptyList(), now,
                stillCurrent = { true }, onEvidence = { fail("No model triggered search") }, zone = zone,
                transport = AssistantTransport { _, _, _, _ -> error("No selected model") })
        }.exceptionOrNull()
        assertTrue(failure is AssistantToolRunException)
    }

    @Test
    fun staleSnapshotStopsExecutionBeforeAnyEvidenceOrDeltas() = runBlocking {
        var current = true
        val transport = model(calls(call("sum", "search_ledger", search(scope(end = "2026-11-23"))))) { _, _ ->
            current = false
        }
        val failure = runCatching {
            runAssistantAgent(config, "这个月多少钱", null, listOf(row(1, "2026-11-05", 1200, "meal", "午饭")), now,
                stillCurrent = { current }, onEvidence = { fail("Stale evidence reached the chat") },
                zone = zone, transport = transport, onDelta = { fail("Stale text reached the chat") })
        }.exceptionOrNull()
        assertTrue(failure is AssistantLedgerChangedException)
    }
}
