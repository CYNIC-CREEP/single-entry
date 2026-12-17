package icu.freefeng.singleentry.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class AssistantLedgerToolsTest {
    private val today = LocalDate.of(2026, 12, 4)
    private val zone = ZoneId.of("Asia/Shanghai")
    private val now = timeOn(today)

    private fun timeOn(date: LocalDate) = date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

    @Test fun monthlyBudgetToolUsesTheSelectedMonthAndAComparablePreviousPeriod() {
        val rows = listOf(
            LedgerEntry(id = 1, title = "PRIVATE", amountCents = 6000, timestamp = now),
            LedgerEntry(id = 2, title = "PRIVATE", amountCents = 2000, timestamp = timeOn(today.minusMonths(1))),
            LedgerEntry(id = 3, title = "PRIVATE", amountCents = 4500, timestamp = timeOn(today.minusMonths(1).plusDays(1)))
        )
        val preferences = AppPreferences(monthlyBudgetByMonth = mapOf("2026-12" to 200.0))
        val tools = AssistantLedgerTools(rows, emptyList(), now, zone, preferences = preferences)
        val result = tools.execute("analyze_month", "{}")
        assertTrue(result.successful)
        assertFalse("PRIVATE" in result.content)
        val budget = JSONObject(result.content).getJSONObject("budget")
        assertEquals("140.00", budget.getString("预算余量"))
        assertEquals("5.00", budget.getString("剩余日均可用"))
        assertEquals(listOf(1L, 2L), result.evidence.flatMap { range -> range.entries.map { it.id } })
        assertFalse(tools.execute("analyze_month", """{"month":"2027-01"}""").successful)
    }

    @Test fun titleRecognitionAndAppActionsAreLimitedToTheSupportedOperations() {
        val tools = AssistantLedgerTools(emptyList(), emptyList(), now, zone)
        val tags = tools.execute("identify_tags", """{"title":"鸡蛋，土豆，番茄28元"}""")
        assertEquals(3, JSONObject(tags.content).getJSONArray("matches").length())
        assertTrue("鸡蛋" in tags.content && "土豆" in tags.content && "番茄" in tags.content)
        assertFalse(tools.execute("open_page", """{"page":"delete"}""").successful)
        assertFalse(tools.execute("open_page", """{"page":"daily","date":"2026-12-05"}""").successful)
        val day = tools.execute("open_page", """{"page":"daily","date":"2026-12-04"}""")
        assertEquals(AssistantAppAction(AssistantPage.DAILY, today), day.action)
    }

    @Test fun resolvesIndependentLocalDateRangesAndRejectsAnUnresolvedDatePhrase() {
        val tools = AssistantLedgerTools(emptyList(), emptyList(), now, zone)
        val result = tools.execute("resolve_dates", """{"periods":["最近20天","最近一年","本月"]}""")
        val periods = JSONObject(result.content).getJSONArray("periods")
        assertTrue(result.successful)
        assertEquals("2026-11-15", periods.getJSONObject(0).getString("start"))
        assertEquals("2025-12-05", periods.getJSONObject(1).getString("start"))
        assertEquals("2026-12-01", periods.getJSONObject(2).getString("start"))
        assertEquals(today.toString(), periods.getJSONObject(2).getString("end"))
        assertFalse(tools.execute("resolve_dates", """{"periods":["最近一周和最近一年"]}""").successful)
        assertTrue(tools.execute("resolve_dates", """{"periods":["最近"]}""").content.contains("2026-11-05"))
        assertTrue(result.evidence.isEmpty())
    }

    @Test fun discoverySelectsSpecificTagsAndTheirUnionDoesNotCountMixedGroupGoods() {
        val chips = "multi:groceries:薯片"
        val soda = "multi:drinks:碳酸饮料"
        val tools = AssistantLedgerTools(listOf(
            LedgerEntry(id = 1, title = "私人账单标题", amountCents = 1200, category = chips, timestamp = now,
                multiLevelCategories = listOf(chips, soda), note = "私人备注"),
            LedgerEntry(id = 2, title = "可乐", amountCents = 500, category = soda, timestamp = now),
            LedgerEntry(id = 3, title = "杂项", amountCents = 3500, category = "multi:groceries:其他用品", timestamp = now),
            LedgerEntry(id = 4, title = "薯片", amountCents = 99900, category = chips, timestamp = timeOn(today.minusDays(40))),
        ), emptyList(), now, zone)
        val discovery = tools.execute("find_tags", """{"queries":["薯片","可乐"]}""")
        assertTrue(discovery.successful)
        val candidates = JSONObject(discovery.content).getJSONArray("candidates")
        val values = (0 until candidates.length()).map { candidates.getJSONObject(it).getString("value") }
        assertTrue(chips in values && soda in values)
        val query = tools.execute("search_ledger", """
            {"scopes":[{"start":"2026-11-05","end":null,"flow":"expense","include":[
                {"kind":"tag","value":"$chips"},{"kind":"tag","value":"$soda"}
            ]}]}
        """.trimIndent())
        assertTrue(query.successful)
        assertEquals(2, query.evidence.single().matchedCount)
        val totals = JSONObject(query.content).getJSONObject("data").getJSONArray("结果").getJSONObject(0)
        assertEquals("17.00", totals.getString("支出"))
        assertFalse(query.content.contains("私人"))
        assertFalse(query.content.contains("账目名称"))
        val unknown = tools.execute("search_ledger", """
            {"scopes":[{"start":"2026-11-05","end":null,"flow":"expense","include":[{"kind":"tag","value":"垃圾食品"}]}]}
        """.trimIndent())
        assertFalse(unknown.successful)
        assertTrue(unknown.evidence.isEmpty())
    }

    @Test fun namesAreExplicitAndCappedButTotalsAndEvidenceRemainComplete() {
        val rows = (1L..10L).map { id ->
            LedgerEntry(id = id, title = "名称 $id", amountCents = 100, timestamp = now, note = "私人备注",
                routeOrigin = "私人出发地", routeDestination = "私人目的地")
        }
        val tools = AssistantLedgerTools(rows, emptyList(), now, zone)
        val result = tools.execute("search_ledger", """
            {"scopes":[{"start":"2026-11-05","end":null,"flow":"expense","limit":20}],"names":"titles"}
        """.trimIndent())
        assertTrue(result.successful)
        val samples = JSONObject(result.content).getJSONArray("name_samples").getJSONObject(0)
        assertEquals(6, samples.getJSONArray("账目名称").length())
        assertEquals(10, result.evidence.single().entries.size)
        assertTrue(result.content.contains("10.00"))
        assertFalse(result.content.contains("私人"))
        assertFalse(result.verifiedFacts.contains("名称 10"))
        assertFalse(tools.execute("search_ledger", """
            {"scopes":[{"start":null,"end":null,"flow":"expense"}],"names":"titles"}
        """.trimIndent()).successful)
    }

    @Test fun priorFiltersOnlyInheritWhenRequestedAndNeverMixWithFreshFilters() {
        val previous = AssistantQueryScope(
            today.minusDays(29), today, AssistantQueryFlow.EXPENSE,
            listOf(AssistantQueryFilter(AssistantFilterKind.MERCHANT, "老乡鸡", "老乡鸡")),
            emptyList(), false, emptySet(), AssistantQueryOrder.RECENT, 20, merchantDiningOnly = true
        )
        val request = """
            {"scopes":[{"start":"2026-11-28","end":null,"inherit_filters":true,"periodLabel":"近一周"}]}
        """.trimIndent()
        val tools = AssistantLedgerTools(emptyList(), emptyList(), now, zone, previous)
        val result = tools.execute("search_ledger", request)
        assertTrue(result.successful)
        assertEquals(previous.copy(start = today.minusDays(6), periodLabel = "近一周"), result.scopes.single())
        assertFalse(result.content.contains("老乡鸡"))
        assertFalse(AssistantLedgerTools(emptyList(), emptyList(), now, zone).execute("search_ledger", request).successful)
        val conflict = request.replace("\"inherit_filters\":true", "\"inherit_filters\":true,\"include\":[]")
        assertFalse(tools.execute("search_ledger", conflict).successful)
        assertFalse(tools.execute("search_ledger", "{oops}").successful)
    }
}
