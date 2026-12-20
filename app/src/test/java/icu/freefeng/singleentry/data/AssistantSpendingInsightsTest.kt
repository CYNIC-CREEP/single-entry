package icu.freefeng.singleentry.data

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class AssistantSpendingInsightsTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val today = LocalDate.of(2026, 3, 15)
    private val now = time(today)
    private val coffee = "multi:drinks:咖啡"
    private fun time(day: LocalDate) = day.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
    private fun row(day: String, cents: Long, category: String = "meal") =
        LedgerEntry(title = "PRIVATE_TITLE", amountCents = cents, category = category,
            timestamp = time(LocalDate.parse(day)), note = "PRIVATE_NOTE", placeName = "PRIVATE_PLACE")

    private fun run(rows: List<LedgerEntry>, scopes: String? = null, at: Long = now): JSONObject {
        val tools = AssistantLedgerTools(rows, emptyList(), at, zone)
        val answer = if (scopes == null) tools.execute("analyze_month", "{}")
            else tools.execute("search_ledger", """{"scopes":[$scopes]}""")
        assertTrue(answer.content, answer.successful)
        assertFalse("PRIVATE" in answer.content || "PRIVATE" in answer.verifiedFacts)
        return JSONObject(answer.content).getJSONObject("data")
    }

    @Test fun monthComparisonUsesFullPrimaryGroupsAndShowsCountMeanAndLargestPaymentImpact() {
        val main = "multi:meals:炒饭"
        val data = run(listOf(
            row("2026-03-01", 1200, main).copy(multiLevelCategories = listOf(main, coffee)),
            row("2026-03-02", 1301), // Legacy meal and today's lunch tag belong to one primary group.
            row("2026-03-02", 300, coffee), row("2026-03-03", 300, coffee), row("2026-03-04", 1000, coffee),
            row("2026-03-15", 10000, "multi-group:housing"),
            row("2026-03-15", 50000).copy(type = EntryType.INCOME),
            row("2026-03-15", 99999).copy(type = EntryType.NOTE),
            row("2026-03-15", 99999).copy(timestamp = now + 1),
            row("2026-02-01", 5000), row("2026-02-03", 1000, coffee), row("2026-02-15", 2000, "snack"),
            row("2026-02-16", 99999)
        ))
        val current = data.getJSONArray("结果").getJSONObject(0)
        assertEquals("141.01", current.getString("支出"))
        val insights = current.getJSONObject("消费洞察")
        assertEquals(5, insights.getInt("支出天数"))
        assertEquals("23.50", insights.getString("笔均支出"))
        assertEquals("居住物业", insights.getJSONObject("最大单笔").getString("主类"))
        assertEquals("41.01", insights.getJSONObject("最大单笔").getString("去掉一笔后支出"))
        val small = insights.getJSONObject("10元以内")
        assertEquals("16.00", small.getString("金额"))
        assertEquals(3, small.getInt("笔数"))
        assertEquals("饮品甜品", small.getJSONArray("高频主类").getJSONObject(0).getString("主类"))
        val difference = data.getJSONArray("差额").getJSONObject(0)
        assertEquals("61.01", difference.getString("支出差额"))
        val reasons = difference.getJSONObject("支出变动")
        assertEquals(3, reasons.getInt("支出笔数差"))
        assertEquals("11.01", reasons.getString("各去掉最大一笔后支出差额"))
        val categories = reasons.getJSONArray("主类变化")
        assertEquals(4, categories.length())
        assertEquals("居住物业", categories.getJSONObject(0).getString("主类"))
        assertTrue(categories.getJSONObject(0).isNull("第二组笔均"))
        val meals = categories.getJSONObject(1)
        assertEquals("正餐主食", meals.getString("主类"))
        assertEquals("-24.99", meals.getString("支出差额"))
        assertEquals(2, meals.getInt("第一组笔数"))
        assertEquals("12.51", meals.getString("第一组笔均"))
        assertEquals("50.00", meals.getString("第二组笔均"))
    }

    @Test fun missingPeriodNeverBecomesGrowthAndShortFebruaryUsesItsRealLastDay() {
        val data = run(listOf(row("2026-03-25", 100)), at = time(LocalDate.of(2026, 3, 30)))
        val previous = data.getJSONArray("结果").getJSONObject(1)
        assertTrue(previous.getString("日期范围").endsWith("2026-02-28"))
        assertTrue(previous.getJSONObject("消费洞察").has("提示"))
        assertFalse(previous.getJSONObject("消费洞察").has("笔均支出"))
        val change = data.getJSONArray("差额").getJSONObject(0).getJSONObject("支出变动")
        assertTrue(change.has("提示"))
        assertFalse(change.has("主类变化"))
    }

    @Test fun arbitraryFilteredRangeUsesEveryPaymentEvenWhenOnlyOneRowIsDisplayed() {
        val scope = """{"start":"2026-02-27","end":"2026-03-05","flow":"expense","limit":1,
            "include":[{"kind":"tag","value":"$coffee"}]}"""
        val rows = List(60) { row("2026-02-28", 100, coffee) } + listOf(
            row("2026-03-03", 2000, coffee), row("2026-03-05", 2000, coffee),
            row("2026-03-04", 99999), row("2026-02-26", 99999, coffee)
        )
        val info = run(rows, scope).getJSONArray("结果").getJSONObject(0).getJSONObject("消费洞察")
        val peak = info.getJSONObject("最大单笔")
        assertEquals(2, peak.getInt("并列笔数"))
        assertEquals("20.00", peak.getString("占支出百分比"))
        assertEquals("80.00", peak.getString("去掉一笔后支出"))
        assertEquals(60, info.getJSONObject("10元以内").getInt("笔数"))
        assertFalse(info.getJSONObject("10元以内").has("高频主类"))
    }

    @Test fun comparableScopesOnlyAndNoSpendingAdviceForIncomeOnlySearches() {
        val rows = listOf(row("2026-02-05", 100), row("2026-03-12", 200))
        val march = """{"start":"2026-03-01","end":null,"flow":"expense"}"""
        val feb = """{"start":"2026-02-01","end":"2026-02-28","flow":"expense"}"""
        fun comparable(second: String) = run(rows, "$march,$second").getJSONArray("差额").getJSONObject(0).has("支出变动")
        assertTrue(comparable(feb))
        assertFalse(comparable(feb.replace("2026-02-28", "2026-03-01")))
        assertFalse(comparable(feb.removeSuffix("}") + ""","weekdays":["monday"]}"""))
        val income = run(rows, march.replace("expense", "income")).getJSONArray("结果").getJSONObject(0)
        assertFalse(income.has("消费洞察"))
    }

    @Test fun topFourAndRemainderReconcileEvenWithManyCategories() {
        val rows = defaultMultiExpenseGroups.take(6).mapIndexed { index, group ->
            row("2026-03-01", (index + 1) * 100L, multiExpenseGroupCategory(group.id))
        } + row("2026-02-01", 50, "multi-group:meals")
        val change = run(rows).getJSONArray("差额").getJSONObject(0).getJSONObject("支出变动")
        assertEquals(4, change.getJSONArray("主类变化").length())
        assertEquals("2.50", change.getString("其余主类净差额"))
        assertFalse(change.has("各去掉最大一笔后支出差额"))
        assertTrue(change.has("提示"))
    }

    @Test fun longSumsStayExactAndFrequentSmallPaymentGroupsRemainBounded() {
        val stats = AssistantSpendingInsights()
        stats.add(today, Long.MAX_VALUE, coffee)
        stats.add(today, Long.MAX_VALUE, "multi-group:meals")
        assertEquals("92233720368547758.07", stats.summary().getString("笔均支出"))
        assertFalse(stats.summary().getJSONObject("最大单笔").has("主类"))
        val payments = AssistantSpendingInsights()
        defaultMultiExpenseGroups.forEach { group ->
            repeat(30) { i -> payments.add(today.minusDays(i.toLong()), 999, multiExpenseGroupCategory(group.id)) }
        }
        val summary = payments.summary()
        assertEquals(2, summary.getJSONObject("10元以内").getJSONArray("高频主类").length())
        assertTrue(summary.toString().length < 600)
    }
}
