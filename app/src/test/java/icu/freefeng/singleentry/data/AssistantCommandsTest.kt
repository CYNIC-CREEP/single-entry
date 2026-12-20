package icu.freefeng.singleentry.data

import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class AssistantCommandsTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val now = Instant.parse("2026-12-17T05:00:00Z").toEpochMilli()
    private val lunch = LedgerEntry(1, "午饭", 1200, timestamp = now - 86_400_000L)
        .withExpenseTags(listOf("multi:meals:包子"))
    private val latte = lunch.copy(id = 2, title = "拿铁")
    private val prefs = AppPreferences()

    private fun plan(question: String, entries: List<LedgerEntry> = listOf(lunch, latte),
        recent: List<LedgerEntry> = emptyList()) =
        assistantCommand(question, entries, recent, emptyList(), prefs, now, zone)

    @Test fun sampleCommandsSupportMixedFlowsAndDuplicateReview() {
        val added = plan("今天早餐8元，午餐15元，收入工资5000元")!!.changes.map { it.after!! }
        assertEquals(listOf(800L, 1500L, 500000L), added.map { it.amountCents })
        assertEquals(listOf(EntryType.EXPENSE, EntryType.EXPENSE, EntryType.INCOME), added.map { it.type })
        val duplicate = lunch.copy(id = 3, timestamp = lunch.timestamp + 120000)
        val remove = plan("删除昨天重复记的消费", listOf(lunch, duplicate, latte))!!
        assertEquals(listOf(AssistantChange(duplicate, null)), remove.changes)
        assertFalse(remove.canApplyDirectly(AssistantPermission.DIRECT))
        assertEquals(1800L, plan("把昨天午饭的金额改成18元")!!.changes.single().after!!.amountCents)
        assertEquals(AssistantOperation.EDIT, plan("这笔应该记在昨天", recent = listOf(latte.copy(timestamp = now)),
            entries = listOf(latte.copy(timestamp = now)))!!.operation)
    }

    @Test fun localCommandsRouteToTheRightOperationBeforeLegacyRelabeling() {
        val add = requireNotNull(plan("今天早餐8元，午餐15元"))
        assertEquals(listOf(800L, 1500L), add.changes.map { it.after?.amountCents })
        val renamed = plan("把昨天的午饭改成黄焖鸡")!!
        assertEquals(AssistantOperation.EDIT, renamed.operation)
        assertEquals(lunch.copy(title = "黄焖鸡"), renamed.changes.single().after)
        assertEquals(1800L, plan("刚才那笔实际是18元", recent = listOf(lunch))!!.changes.single().after!!.amountCents)
        assertEquals(AssistantOperation.PLACE, plan("把昨天的午饭地点改成食堂")!!.operation)
        assertEquals(200000L, plan("把下个月预算调整为2000元")!!.budget!!.afterCents)
        assertEquals(AssistantOperation.NOTE, plan("今天和朋友聚餐，记录一下")!!.operation)
        val tag = plan("把昨天的拿铁标签改成咖啡")!!
        assertTrue(tag.canApplyDirectly(AssistantPermission.DIRECT))
        assertFalse(plan("把拿铁改成咖啡")!!.canApplyDirectly(AssistantPermission.DIRECT))
    }

    @Test fun relativeYearMustNotTargetTheSameDayThisYear() {
        val old = latte.copy(id = 3, timestamp = Instant.parse("2025-12-16T05:00:00Z").toEpochMilli())
        val preview = requireNotNull(plan("把去年12月16日的拿铁标签改成咖啡", listOf(old, latte)))
        assertEquals(old, preview.changes.single().before)
        assertFalse(preview.canApplyDirectly(AssistantPermission.DIRECT))
    }

    @Test fun aDirectionQualifierCannotAccidentallyChangeTheOtherFlow() {
        val income = lunch.copy(title = "红包", type = EntryType.INCOME, category = "income", incomeSource = "gift",
            multiLevelCategories = emptyList(), multiLevelCategory = null)
        val expense = lunch.copy(title = "红包")
        assertFalse(plan("把红包支出的标签改成彩票", listOf(income))?.actionable == true)
        assertFalse(plan("把红包的收入来源改成彩票", listOf(expense))?.actionable == true)
        assertFalse(plan("把红包的标签改成彩票", listOf(income))!!.canApplyDirectly(AssistantPermission.DIRECT))
        listOf("别把拿铁标签改成咖啡", "不准把拿铁改成咖啡", "把拿铁标签改成咖啡吗？",
            "怎么把午饭改成18元", "下个月预算应该怎么改", "应该删除昨天的午饭吗").forEach {
            assertNull(it, plan(it))
            assertTrue(requestedOperations(it).isEmpty())
        }
    }

    @Test fun fullMatchAndDisplayedSubsetAreDifferentEvenWhenHistoryIsCapped() {
        val rows = (1L..75L).map { latte.copy(id = it) }
        val scope = AssistantQueryScope(null, Instant.ofEpochMilli(now).atZone(zone).toLocalDate(),
            AssistantQueryFlow.EXPENSE, emptyList(), emptyList(), false, emptySet(), AssistantQueryOrder.RECENT, 10)
        val evidence = runAssistantLedgerTool(listOf(scope), rows, now, zone).evidence.single()
        assertEquals(10, AssistantChatEvidence.from(evidence).entries.size)
        assertEquals(75, plan("全部帮我改成饮品，以后也这样记", rows, evidence.allMatches)!!.changes.size)
        assertEquals(10, plan("把显示的这些全部改成咖啡", rows, evidence.entries)!!.changes.size)
        assertFalse(plan("把这些全部改成咖啡", rows)?.actionable == true)
    }

    @Test fun modelMayOnlyProposeAndCannotInventAmountsOrEscalateOperations() {
        fun propose(original: String, command: String) =
            modelCommandPreview(original, command, listOf(lunch, latte), emptyList(), emptyList(), prefs, now, zone)
        assertNull(propose("午饭花了多少", "删除昨天的午饭"))
        assertNull(propose("帮我调整午饭的标签", "删除昨天的午饭"))
        assertNull(propose("把午饭调整到18元", "把昨天的午饭金额改成188元"))
        assertNull(propose("别把拿铁改成咖啡", "把昨天的拿铁标签改成咖啡"))
        val tag = propose("拿铁应该是咖啡，帮我修正分类", "把昨天的拿铁标签改成咖啡")!!
        assertFalse(tag.canApplyDirectly(AssistantPermission.DIRECT))
    }

    @Test fun actualToolCallReturnsOneLocalPreviewAndStopsBeforeAnyWrite() = runBlocking {
        val original = "拿铁的分类不对，请纠正为咖啡"
        val payload = JSONObject().put("command", "把昨天的拿铁标签改成咖啡")
        val transport = AssistantTransport { _, _, _, body ->
            val request = JSONObject(requireNotNull(body).toString(Charsets.UTF_8))
            assertTrue(request.getJSONArray("tools").toString().contains("prepare_ledger_change"))
            val function = JSONObject().put("name", "prepare_ledger_change").put("arguments", payload.toString())
            val call = JSONObject().put("id", "write1").put("type", "function").put("function", function)
            val message = JSONObject().put("role", "assistant").put("content", JSONObject.NULL)
                .put("tool_calls", JSONArray().put(call))
            val choice = JSONObject().put("message", message).put("finish_reason", "tool_calls")
            200 to JSONObject().put("choices", JSONArray().put(choice)).toString()
        }
        val reply = runAssistantAgent(AssistantConfig("https://example.test/v1", "model", "test-key"),
            original, null, listOf(latte), now, { true }, {}, zone, transport, permission = AssistantPermission.DIRECT)
        val preview = requireNotNull(reply.proposal)
        assertEquals(original, preview.question)
        assertFalse(preview.direct)
        assertEquals(latte, preview.changes.single().before)
        assertEquals("multi:drinks:咖啡", preview.changes.single().after?.category)
        val readOnly = AssistantLedgerTools(listOf(latte), emptyList(), now, zone)
        assertFalse(readOnly.definitions.toString().contains("prepare_ledger_change"))
        assertFalse(readOnly.execute("prepare_ledger_change", payload.toString()).successful)
    }
}
