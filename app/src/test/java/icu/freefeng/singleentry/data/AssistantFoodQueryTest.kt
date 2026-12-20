package icu.freefeng.singleentry.data

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class AssistantFoodQueryTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val today = LocalDate.of(2026, 12, 20)
    private fun start(days: Long) = today.minusDays(days).atStartOfDay(zone).toInstant().toEpochMilli()
    private val now = start(0) + 3600000
    private val places = listOf(Place(9, "肯德基", PlaceKind.RESTAURANT, aliases = listOf("学校东门")))
    private fun meal(id: Long, title: String, cents: Long, days: Long = 0) =
        LedgerEntry(id, title, cents, timestamp = start(days))
    private val rows = listOf(
        meal(1, "晚餐：KFC", 1980, 29).copy(placeId = 9)
            .withExpenseTags(listOf("multi:meals:汉堡", "multi:meals:薯条")),
        meal(2, "午饭", 3200, 1).copy(placeName = "麦当劳万达店"),
        meal(3, "华莱士", 1590, 2), meal(4, "塔斯汀", 1660, 3),
        meal(5, "必胜客", 10200, 2), meal(6, "牛约堡", 1880, 3),
        meal(7, "商场套餐", 2200).withExpenseTags(listOf("multi:meals:汉堡")),
        meal(8, "某某快餐店", 1700), meal(9, "学校东门", 1600, 10),
        meal(10, "肯德基", 99999, 30), meal(11, "外卖", 99999),
        meal(12, "方便面", 99999), meal(13, "午餐", 99999),
        meal(14, "汉堡王", 99999).copy(type = EntryType.INCOME),
        meal(15, "华莱士", 99999).copy(timestamp = now + 1),
        meal(16, "KFC", 0).copy(type = EntryType.NOTE)
    )

    private val question = "我最近快餐花了多少钱"
    private fun ask(text: String, previous: AssistantChatTurn? = null, configured: Boolean = true) =
        localAssistantBills(text, rows, places, now, zone, configured, previous)

    @Test fun originalQuestionReturnsTheFullDeduplicatedLedgerWithOrWithoutAModel() {
        assertTrue(wantsBillRows(question))
        for (configured in listOf(true, false)) {
            val result = requireNotNull(ask(question, configured = configured))
            assertEquals("2026-11-21 至 2026-12-20", result.label)
            assertTrue(result.showRows)
            assertEquals(listOf(8L, 7L, 2L, 5L, 3L, 6L, 4L, 9L, 1L), result.entries.map { it.id })
            assertEquals("相关支出有 9 笔，共计 260.10 元", assistantBillSummary(result.entries))
            assertTrue(result.reply().contains("260.10 元"))
            assertTrue(result.reply().contains("近 30 天"))
        }
    }

    @Test fun dateBoundariesBrandAndCategoryUseDifferentScopes() {
        for (request in listOf("我最近在 KFC 花了多少钱？", "查看最近一个月肯德基的账单", "请问最近吃肯德基一共花了多少")) {
            assertEquals(request, listOf(9L,1L), ask(request)!!.entries.map { it.id })
        }
        assertEquals(listOf(8L,7L), ask("今天吃快餐花了多少钱")!!.entries.map { it.id })
        assertEquals(listOf(7L), ask("今天的汉堡账单")!!.entries.map { it.id })
        assertEquals(listOf(1L,10L), ask("上个月在肯德基花了多少")!!.entries.map { it.id })
        val empty = requireNotNull(ask("昨天吃必胜客花了多少"))
        assertTrue(empty.entries.isEmpty())
        assertTrue("没有查到" in empty.reply())
        assertFalse(ask("最近快餐花了多少钱，只要总额")!!.showRows)
        assertFalse(ask("我最近吃快餐花了多少钱，不用列明细")!!.showRows)
    }

    @Test fun noAccidentalListingForCommandsUnrelatedQuestionsOrMoreSpecificCriteria() {
        for (text in listOf("记一笔肯德基20元", "今天快餐20元", "今天快餐有什么推荐", "把快餐改成早餐",
                "删掉本月快餐账单", "今天快餐收入", "查询上月快餐和奶茶账单", "不含肯德基的快餐花了多少",
                "最近两个月快餐支出对比", "只统计快餐标签", "最近的餐饮预算", "明天快餐花了多少",
                "12月40日肯德基消费", "上周末快餐花了多少", "那上个月呢", "导出最近快餐账单")) {
            assertNull(text, ask(text))
        }
    }

    @Test fun filtersSurviveHistoryAndExportUsesAllRowsNotOnlyFive() {
        val result = requireNotNull(ask(question))
        val evidence = AssistantChatEvidence(result.label, "", assistantBillSummary(result.entries),
            result.entries.map(AssistantChatEntryRef::from), result.entries.size, AssistantQueryOrder.RECENT)
        val turn = AssistantChatTurn("id", question, answer = result.reply(), local = true, evidence = listOf(evidence),
            followUp = AssistantQueryTurn(question, reusableScope = result.scope), conversationKey = "key")
        val session = AssistantChatDay(today.toString(), listOf(turn))
        val restored = decodeAssistantChatDay(session.day, encodeAssistantChatDay(session)).turns.single()
        assertEquals(listOf(1L, 10L), ask("那上个月呢？", restored)!!.entries.map { it.id })
        assertEquals(listOf(9L, 1L), ask("那肯德基呢？", restored)!!.entries.map { it.id })
        val previous = restored.operationRows(rows.associateBy { it.id }, false)
        val export = assistantExportRequest("把这些导出为 CSV", rows, previous, places, now, zone, result.label)!!
        assertEquals(result.entries, export.selection)
        assertEquals(start(29), export.range!!.start.atStartOfDay(zone).toInstant().toEpochMilli())
        assertNotNull(assistantExportRequest("把这些导出为 CSV", rows.drop(1), previous, places, now, zone)?.error)
        val direct = assistantExportRequest("导出最近一个月快餐账单为 PDF", rows, emptyList(), places, now, zone)
        assertEquals(result.entries, direct?.selection)
    }

    @Test fun nativeToolUsesSameFilterAndRejectsUnknownValues() {
        val tools = AssistantLedgerTools(rows, places, now, zone)
        fun run(value: String) = tools.execute("search_ledger", """{"scopes":[{"start":"2026-11-21","end":null,
            "flow":"expense","include":[{"kind":"fast_food","value":"$value"}]}]}""")
        val result = run("快餐")
        assertTrue(result.successful)
        assertEquals(ask(question)!!.entries, result.evidence.single().rowsForChat(question))
        assertFalse(run("所有消费").successful)
        assertFalse(result.content.contains("学校东门"))
    }

    @Test fun oldDsmlIsNotRenderedOrReusedAsQueryContext() {
        val raw = "<｜｜DSML｜｜calls><｜｜DSML｜｜invoke name=\"find_tags\">"
        val bad = AssistantChatTurn("id", question, answer = raw, followUp = AssistantQueryTurn(question), contextKey = "key")
        assertFalse(bad.visibleAssistantAnswer()!!.contains("DSML"))
        val session = AssistantChatDay(today.toString(), listOf(bad))
        assertNull(session.previousQuestion("key"))
        assertEquals(raw, bad.answer)
        assertEquals("快餐共 1 笔。", bad.copy(answer = "快餐共 1 笔。").visibleAssistantAnswer())
    }
}
