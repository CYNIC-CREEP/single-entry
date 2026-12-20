package icu.freefeng.singleentry.data

import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class AssistantIntentQuestionTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val now = Instant.parse("2026-12-17T03:00:00Z").toEpochMilli()
    private val row = LedgerEntry(id = 1L, title = "早餐", amountCents = 800L, timestamp = now)
        .withExpenseTags(listOf("multi-group:meals"))
    private val prompt = "帮我把早餐换成咖啡"

    @Test fun questionHasTwoNonWritingChoicesAndRetainsTheSameRecord() {
        val command = assistantCommand(prompt, listOf(row), emptyList(), emptyList(), AppPreferences(), now, zone)
        val options = requireNotNull(ambiguousEdit(command, AppPreferences()))
        assertEquals(row.copy(title = "咖啡"), options.rename.changes.single().after)
        assertEquals(row.withExpenseTags(listOf("multi:drinks:咖啡")), options.relabel.changes.single().after)
        assertFalse(options.rename.canApplyDirectly(AssistantPermission.DIRECT))
        assertFalse(options.relabel.canApplyDirectly(AssistantPermission.DIRECT))
        listOf("把早餐的名字改为咖啡", "把早餐标签改为咖啡", "把早餐换成16元", "把早餐地点改成咖啡").forEach {
            val plan = assistantCommand(it, listOf(row), emptyList(), emptyList(), AppPreferences(), now, zone)
            assertNull(it, ambiguousEdit(plan, AppPreferences()))
        }
    }

    @Test fun modelClarificationStopsProcessingBeforeAnUnrelatedSearch() = runBlocking {
        val query = "想把早餐换成咖啡"
        val transport = AssistantTransport { _, _, _, body ->
            val request = JSONObject(requireNotNull(body).toString(Charsets.UTF_8))
            assertTrue(request.getJSONArray("tools").toString().contains("ask_clarification"))
            fun call(name: String, args: JSONObject) = JSONObject().put("id", name).put("type", "function")
                .put("function", JSONObject().put("name", name).put("arguments", args.toString()))
            val message = JSONObject().put("role","assistant").put("content",JSONObject.NULL)
                .put("tool_calls", JSONArray().put(call("analyze_month", JSONObject()))
                    .put(call("ask_clarification", JSONObject().put("command", "把早餐改为咖啡"))))
            200 to JSONObject().put("choices", JSONArray().put(JSONObject().put("message", message)
                .put("finish_reason", "tool_calls"))).toString()
        }
        val reply = runAssistantAgent(AssistantConfig("https://example.test/v1", "model", "test-key"),
            query, null, listOf(row), now, { true }, { fail("Unexpected query") }, zone, transport)
        assertEquals("咖啡", reply.clarification?.newValue)
        assertNull(reply.proposal)
        assertTrue(reply.actions.isEmpty())
    }

    @Test fun explicitOrUnrelatedRequestsCannotBeTurnedIntoAnAmbiguity() {
        val args = JSONObject().put("command", "把早餐改为咖啡").toString()
        for (request in listOf(null, "今天花了多少", "把早餐换成牛奶", "把早餐名称改为咖啡")) {
            val tools = AssistantLedgerTools(listOf(row), emptyList(), now, zone, changeRequest = request)
            assertFalse(tools.execute("ask_clarification", args).successful)
        }
        val ambiguous = AssistantLedgerTools(listOf(row), emptyList(), now, zone, changeRequest = "帮我换一下早餐")
        assertFalse(ambiguous.execute("prepare_ledger_change", args).successful)
    }

    @Test fun summariesAndNegativeRequestsStayFreeOfCardsAndRankingKeepsItsLimit() {
        assertFalse(wantsBillRows("不要展示我的账单，只说本月一共花了多少"))
        assertTrue(wantsBillRows("查一下本月支出总额"))
        assertFalse(wantsBillRows("查一下本月支出，只要总额"))
        assertFalse(wantsBillRows("你好，你可以干嘛"))
        val rows = (1..65).map { row.copy(id = it.toLong(), amountCents = it.toLong() * 100) }
        val evidence = AssistantLedgerEvidence("本月", "支出", "", rows.take(3), rows.size,
            AssistantQueryOrder.LARGEST, rows)
        assertEquals(listOf(65L, 64L, 63L), evidence.rowsForChat("列出本月最大的 3 笔支出").map { it.id })
        assertEquals(65, evidence.rowsForChat("列出本月支出").size)
        assertTrue(showOperationRows("把今天的早餐标签改成咖啡"))
        assertFalse(showOperationRows("今天早餐8元，午餐15元"))
    }
}
