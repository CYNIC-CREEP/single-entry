package icu.freefeng.singleentry.data

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class AssistantResumeQueryTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val date = LocalDate.of(2026, 12, 20)
    private val now = date.atTime(14, 0).atZone(zone).toInstant().toEpochMilli()
    private val merchants = AssistantMerchantIndex(emptyList())
    private val food = "我最近快餐花了多少钱"
    private val hello = AssistantChatTurn("hello", "你好", "你好呀", followUp = AssistantQueryTurn("你好"))
    private val failed = AssistantChatTurn("bad", food, "<｜｜DSML｜｜calls>find_merchants",
        followUp = AssistantQueryTurn(food, verifiedFacts = "invalid"))
    private val home = LedgerEntry(1, "老乡鸡", 2600, timestamp = now - 1000)
        .withExpenseTags(listOf("multi:meals:家常餐"))
    private val other = LedgerEntry(2, "乡村基（东门店）", 1800, timestamp = now)
        .withExpenseTags(listOf("multi:meals:汉堡"))
    private val burger = LedgerEntry(3, "牛约堡", 2150, timestamp = now - 2000)
    private val rows = listOf(home, other, burger)

    private fun ask(q: String, previous: AssistantChatTurn? = null) =
        localAssistantBills(q, rows, emptyList(), now, zone, configured = true, previous = previous)!!

    private fun card(items: List<LedgerEntry>): AssistantChatTurn {
        val scope = ask(food).scope!!
        val label = "${scope.start} 至 ${scope.end}"
        val evidence = AssistantChatEvidence(label, "", assistantBillSummary(items), items.map(AssistantChatEntryRef::from),
            items.size, AssistantQueryOrder.RECENT)
        return AssistantChatTurn("card", food, "旧口径", local = true, evidence = listOf(evidence),
            followUp = AssistantQueryTurn(food, reusableScope = scope))
    }

    @Test fun interruptedQueryAfterHelloIsResumedEvenAfterReopenAndABadRetry() {
        for (phrase in listOf("继续回答", "继续", "请接着查", "重新回答。", "再试一次", "继续回答一下")) {
            assertTrue(phrase, isAssistantResume(phrase))
            val wrongReply = hello.copy(id = "wrong", question = phrase)
            val day = AssistantChatDay(date.toString(), listOf(hello, failed, wrongReply))
            val turns = decodeAssistantChatDay(day.day, encodeAssistantChatDay(day)).turns
            val retry = requireNotNull(resumeAssistantQuery(turns))
            assertEquals(food, retry.question)
            assertNull(retry.previous)
            val result = ask(retry.question, retry.previous)
            assertEquals(listOf(burger.id), result.entries.map { it.id })
            assertTrue(result.reply().contains("21.50"))
            assertTrue(result.showRows)
        }
        val incomplete = failed.copy(answer = null, error = ASSISTANT_INTERRUPTED_CHAT, followUp = null)
        assertEquals(food, resumeAssistantQuery(listOf(hello, incomplete))?.question)
    }

    @Test fun retriesDoNotSkipNewerTopicsOrRepeatActions() {
        assertNull(resumeAssistantQuery(emptyList()))
        assertNull(resumeAssistantQuery(listOf(failed, hello)))
        for (text in listOf("继续回答并删除它", "继续记账", "继续修改标签", "重新导出为PDF")) {
            assertFalse(isAssistantResume(text))
        }
        for (text in listOf("删掉今天的账单", "记一笔快餐15元", "把快餐改成家常餐", "设置本月预算为800",
            "导出这几笔账单", "撤销", "帮我提交反馈", "打开账单分析", "删除这些账单后还剩多少钱？")) {
            assertNull(text, resumeAssistantQuery(listOf(failed, AssistantChatTurn("x", text, error = "超时"))))
        }
        assertNull(resumeAssistantQuery(listOf(failed.copy(affected = listOf(AssistantChatEntryRef.from(other))))))
    }

    @Test fun retryPreservesTheLastRealSubjectAndUsesNewData() {
        val previous = card(listOf(burger))
        val retry = resumeAssistantQuery(listOf(previous, AssistantChatTurn("date", "那上个月呢？", error = "超时")))!!
        val result = ask(retry.question, retry.previous)
        assertEquals(LocalDate.of(2026, 11, 1), result.scope!!.start)
        assertTrue(result.entries.isEmpty())
        assertEquals(listOf(home.id), ask("那老乡鸡呢？", previous).entries.map { it.id })
        assertEquals(listOf(other.id), ask("那乡村基呢？", previous).entries.map { it.id })
        assertEquals(listOf(burger.id), ask("最近的汉堡账单").entries.map { it.id })
        val revised = ask("那不算老乡鸡和乡村基，还剩多少钱？", previous)
        assertEquals(listOf(burger.id), revised.entries.map { it.id })
        assertEquals(previous.followUp!!.reusableScope!!.start, revised.scope!!.start)
    }

    @Test fun existingCardsTotalsAndExportsAgreeWithoutRewritingHistory() {
        val old = card(rows)
        val current = rows.associateBy { it.id }
        val fixed = old.withCurrentFoodSelection(current, merchants)
        assertEquals("旧口径", old.answer)
        assertEquals(3, old.evidence.single().entries.size)
        assertTrue(fixed.answer!!.contains("21.50"))
        assertEquals(1, fixed.evidence.single().matchedCount)
        assertEquals("相关支出有 1 笔，共计 21.50 元", fixed.evidence.single().summary)
        assertEquals(listOf(burger), fixed.operationRows(current, true))
        val export = assistantExportRequest("把这些导出为CSV", rows, fixed.operationRows(current, false),
            emptyList(), now, zone, fixed.evidence.single().label)
        assertEquals(listOf(burger), export!!.selection)
        val emptied = card(listOf(home, other)).withCurrentFoodSelection(current, merchants)
        assertTrue(emptied.evidence.isEmpty())
        assertTrue("没有查到" in emptied.answer!!)
        val stale = old.withCurrentFoodSelection(current - burger.id, merchants)
        assertTrue(stale.evidence.isEmpty())
        assertTrue(stale.operationRows(current, false).isEmpty())
    }

    @Test fun nativeFiltersCannotAddTheRestaurantsBackThroughAnOrCondition() {
        val tools = AssistantLedgerTools(rows, emptyList(), now, zone)
        fun search(filters: String) = tools.execute("search_ledger",
            """{"scopes":[{"start":"2026-12-01","end":null,"flow":"expense","include":[$filters]}]}""")
            .evidence.single().allMatches.map { it.id }
        val direct = """{"kind":"merchant","value":"老乡鸡"}"""
        val mixed = """{"kind":"fast_food","value":"快餐"},$direct,{"kind":"tag","value":"multi:meals:汉堡"}"""
        assertEquals(listOf(burger.id), search(mixed))
        assertEquals(listOf(home.id), search(direct))
        assertEquals(listOf(other.id), search("""{"kind":"merchant","value":"乡村基"}"""))
    }
}
