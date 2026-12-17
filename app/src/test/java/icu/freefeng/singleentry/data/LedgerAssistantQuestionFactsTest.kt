package icu.freefeng.singleentry.data

import java.time.LocalDate
import java.time.ZoneId
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class LedgerAssistantQuestionFactsTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private fun time(day: String) = LocalDate.parse(day).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
    private fun facts(entries: List<LedgerEntry>, preferences: AppPreferences = AppPreferences()) =
        buildLedgerAssistantFacts(entries, preferences, time("2026-10-17"), zone)
    private fun json(facts: LedgerAssistantFacts): JSONObject =
        facts.questionSummary.let { JSONObject(it.substring(it.indexOf('{'))) }
    private fun rows(array: JSONArray): List<JSONObject> = (0 until array.length()).map { array.getJSONObject(it) }

    @Test fun allTimeTotalsIncludeYearsOfIncomeAndExpenseNotJustTheRecentThreeMonths() {
        val result = facts(listOf(
            LedgerEntry(1, "旧支出", 10_001, category = "meal", timestamp = time("2023-01-01")),
            LedgerEntry(2, "旧收入", 80_005, EntryType.INCOME, incomeSource = "salary", timestamp = time("2024-02-01")),
            LedgerEntry(3, "本月支出", 999, category = "drink", timestamp = time("2026-10-17"))
        ))
        val data = json(result)
        val total = data.getJSONObject("全部历史合计")
        assertEquals("110.00", total.getString("支出"))
        assertEquals("800.05", total.getString("收入"))
        assertEquals("690.05", total.getString("结余"))
        assertEquals(2, total.getInt("支出笔数"))
        assertEquals("2023-01-01", data.getString("首笔日期"))
        assertEquals(999L, result.monthExpenseCents)
        assertEquals(listOf("2023-01", "2024-02", "2026-10"), rows(data.getJSONArray("全部月份")).map { it.getString("月份") })
    }

    @Test fun ordinaryReportContextRemainsMonthlyAndNeverGetsTheFullHistoryPayload() {
        val original = listOf(
            LedgerEntry(1, "旧账", 10_000, timestamp = time("2022-01-01")),
            LedgerEntry(2, "本月账", 100, timestamp = time("2026-10-17"))
        )
        val before = facts(original)
        val after = facts(original.map { if (it.id == 1L) it.copy(amountCents = 20_000) else it })
        assertEquals(before.summary, after.summary)
        assertNotEquals(before.questionSummary, after.questionSummary)
        assertFalse(before.summary.contains("全部历史合计"))
        assertFalse(before.summary.contains("2022-01"))
        val config = AssistantConfig("https://example.test/v1", "model", "test-placeholder")
        assertNotEquals(assistantContextKey(config, before.questionSummary), assistantContextKey(config, after.questionSummary))
        assertEquals(assistantContextKey(config, before.summary), assistantContextKey(config, after.summary))
    }

    @Test fun expenseTagsAndIncomeSourcesUseSeparateNamespacesAndKeepHiddenHistoricalTags() {
        val result = facts(listOf(
            LedgerEntry(1, "支出", 500, category = "lottery", timestamp = time("2026-10-01")),
            LedgerEntry(2, "收入", 1_200, EntryType.INCOME, incomeSource = "lottery", timestamp = time("2026-10-02")),
            LedgerEntry(3, "旧兼职", 800, EntryType.INCOME, incomeSource = "part_time", timestamp = time("2026-10-03"))
        ), AppPreferences(hiddenMultiExpenseGroups = setOf("entertainment")))
        val total = json(result).getJSONObject("全部历史合计")
        assertEquals("5.00", rows(total.getJSONArray("支出主分类")).single().getString("金额"))
        val sources = rows(total.getJSONArray("收入来源")).associate { it.getString("标签") to it.getString("金额") }
        assertEquals(mapOf("彩票" to "12.00", "工资" to "8.00"), sources)
    }

    @Test fun multiTagsAreDeduplicatedPerEntryWithoutDoubleCountingTransactionTotals() {
        val rice = "multi:meals:炒饭"
        val noodle = "multi:meals:炒面"
        val result = facts(listOf(
            LedgerEntry(1, "私人标题", 999, category = rice, singleLevelCategory = "meal",
                multiLevelCategory = rice, multiLevelCategories = listOf(rice, rice, noodle),
                timestamp = time("2026-10-17"))
        ), AppPreferences())
        val total = json(result).getJSONObject("全部历史合计")
        assertEquals("9.99", total.getString("支出"))
        assertEquals(1, total.getInt("支出笔数"))
        assertEquals(2, total.getJSONArray("已保存多级标签").length())
        rows(total.getJSONArray("已保存多级标签")).forEach { assertEquals(1, it.getInt("笔数")) }
        assertFalse(total.has("已保存单级标签"))
        assertTrue(result.questionSummary.contains("不能相加"))
    }

    @Test fun legacyMultiTagFallbackDoesNotAddStalePrimaryTagsToANewExplicitList() {
        val rice = "multi:meals:炒饭"
        val noodle = "multi:meals:炒面"
        val explicit = facts(listOf(LedgerEntry(1, "支出", 100, category = rice,
            multiLevelCategory = rice, multiLevelCategories = listOf(noodle), timestamp = time("2026-10-17"))))
        assertEquals("正餐主食/炒面", rows(json(explicit).getJSONObject("全部历史合计").getJSONArray("已保存多级标签")).single().getString("标签"))
        val legacy = facts(listOf(LedgerEntry(1, "支出", 100, category = rice, timestamp = time("2026-10-17"))))
        assertEquals("正餐主食/炒饭", rows(json(legacy).getJSONObject("全部历史合计").getJSONArray("已保存多级标签")).single().getString("标签"))
    }

    @Test fun noTopTenOrRecentMonthTruncationAndCatalogIncludesUnusedTags() {
        val categories = allMultiExpenseItems.distinctBy { it.label }.take(16)
        val result = facts(categories.mapIndexed { i, category ->
            LedgerEntry(i.toLong(), "支出", 101, category = category.id,
                timestamp = time(LocalDate.of(2023, 1, 1).plusMonths(i.toLong()).toString()))
        })
        val data = json(result)
        assertEquals(16, data.getJSONObject("全部历史合计").getJSONArray("支出主分类").length())
        assertEquals(17, data.getJSONArray("全部月份").length())
        assertTrue(rows(data.getJSONObject("标签目录").getJSONArray("多级支出"))
            .any { group -> (0 until group.getJSONArray("二级").length()).any { group.getJSONArray("二级").getString(it) == "贴纸" } })
    }

    @Test fun futureNotesAndAllRawPrivateFieldsStayOutOfTheQuestionPayload() {
        val result = facts(listOf(
            LedgerEntry(1, "PRIVATE_TITLE", 100, category = "meal", placeName = "PRIVATE_STORE",
                note = "PRIVATE_NOTE", routeOrigin = "PRIVATE_ROUTE", timestamp = time("2026-10-17")),
            LedgerEntry(2, "PRIVATE_INCOME", 200, EntryType.INCOME, timestamp = time("2023-01-01")),
            LedgerEntry(3, "PRIVATE_DAILY_NOTE", 500, EntryType.NOTE, timestamp = time("2026-10-17")),
            LedgerEntry(4, "PRIVATE_FUTURE", 990_000, timestamp = time("2026-10-18"))
        ), AppPreferences(profileName = "PRIVATE_PROFILE", profileImageUri = "PRIVATE_URI"))
        assertFalse(result.questionSummary.contains("PRIVATE_"))
        assertEquals("1.00", json(result).getJSONObject("全部历史合计").getString("支出"))
        assertEquals(1, json(result).getJSONObject("全部历史合计").getInt("收入笔数"))
    }

    @Test fun emptyLedgerHasExplicitZeroTotalsAndNoFalseFirstDate() {
        val data = json(facts(emptyList()))
        assertEquals("0.00", data.getJSONObject("全部历史合计").getString("支出"))
        assertEquals("0.00", data.getJSONObject("全部历史合计").getString("收入"))
        assertTrue(data.isNull("首笔日期"))
        assertEquals(1, data.getJSONArray("全部月份").length())
    }

    @Test fun placeAliasChangesInvalidateSearchContextWhileKeepingAggregatesPrivate() {
        val place = Place(4, "PRIVATE_PLACE", PlaceKind.RESTAURANT, aliases = listOf("PRIVATE_ALIAS"))
        fun capture(merchant: Place) = buildLedgerAssistantFacts(
            emptyList(), AppPreferences(), time("2026-10-17"), zone, places = listOf(merchant)
        )
        val before = capture(place)
        val after = capture(place.copy(aliases = listOf("PRIVATE_NEW_ALIAS")))

        assertEquals(before.questionSummary, after.questionSummary)
        assertFalse(after.questionSummary.contains("PRIVATE_"))
        assertFalse(after.summary.contains("PRIVATE_"))
        assertFalse(before.questionContextFingerprint == after.questionContextFingerprint)
    }

    @Test fun freshCaptureIncludesNewlySavedEntriesButStillExcludesGenuinelyFutureOnes() {
        val openedAt = time("2026-10-17")
        val entries = listOf(
            LedgerEntry(1, "已存在", 100, timestamp = openedAt - 60_000),
            LedgerEntry(2, "刚记下", 200, timestamp = openedAt + 60_000),
            LedgerEntry(3, "明天计划", 900, timestamp = time("2026-10-18"))
        )
        val before = buildLedgerAssistantFacts(entries, AppPreferences(), openedAt, zone)
        val after = buildLedgerAssistantFacts(entries, AppPreferences(), openedAt + 120_000, zone)
        assertEquals(100L, before.monthExpenseCents)
        assertEquals(300L, after.monthExpenseCents)
        assertEquals("3.00", json(after).getJSONObject("全部历史合计").getString("支出"))
        assertEquals(2, json(after).getJSONObject("全部历史合计").getInt("支出笔数"))
    }

    @Test fun datesUseLocalTimeAndMonthBudgetsRemainIndependent() {
        val entries = listOf(LedgerEntry(1, "跨月", 1, timestamp =
            InstantForTest("2026-09-30T17:00:00Z")))
        val data = json(facts(entries, AppPreferences(
            monthlyBudgetByMonth = mapOf("2026-10" to 123.45),
            monthlyIncomeTargetByMonth = mapOf("2026-10" to 0.29)
        )))
        val month = rows(data.getJSONArray("全部月份")).single()
        assertEquals("2026-10", month.getString("月份"))
        assertEquals("123.45", month.getString("支出预算"))
        assertEquals("0.29", month.getString("收入目标"))
        assertEquals("2026-10-01", data.getString("首笔日期"))
    }

    private fun InstantForTest(value: String) = java.time.Instant.parse(value).toEpochMilli()
}
