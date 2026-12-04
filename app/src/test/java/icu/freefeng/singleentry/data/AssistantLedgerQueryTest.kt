package icu.freefeng.singleentry.data

import java.time.LocalDate
import java.time.ZoneId
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class AssistantLedgerQueryTest {
    @Test fun eggNoodleNameQueryDoesNotIncludeRawEggsOrOtherNoodles() {
        val rows = listOf(
            entry(1, "2026-10-19", "multi:fresh:鸡蛋", 1190, "鸡蛋面"),
            entry(2, "2026-10-19", "multi:fresh:鸡蛋", 500, "买鸡蛋"),
            entry(3, "2026-10-19", "multi:meals:汤面", 1600, "牛肉汤面")
        )
        val result = query(rows, "本月鸡蛋面花了多少钱")
        assertEquals("11.90", data(result).getString("支出"))
        assertEquals(1, data(result).getInt("支出笔数"))
        assertFalse(result.context.contains("牛肉汤面"))
        assertEquals("0.00", data(query(rows.drop(1), "本月鸡蛋面花了多少钱")).getString("支出"))
    }

    @Test fun explicitSoupTagStillIncludesAllItsDishesAndLongerNamesRemainSpecific() {
        val rows = listOf(
            entry(1, "2026-10-19", "multi:meals:汤面", 1190, "鸡蛋面"),
            entry(2, "2026-10-19", "multi:meals:汤面", 1600, "牛肉汤面"),
            entry(3, "2026-10-19", "multi:meals:汤面", 1300, "番茄鸡蛋面"),
            entry(4, "2026-10-19", "multi:fresh:鸡蛋", 500, "买鸡蛋")
        )
        assertEquals("40.90", data(query(rows, "本月汤面花了多少")).getString("支出"))
        assertEquals("13.00", data(query(rows, "本月番茄鸡蛋面花了多少")).getString("支出"))
    }
    private val zone = ZoneId.of("Asia/Shanghai")
    private fun time(day: String) = LocalDate.parse(day).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
    private fun entry(id: Long, day: String, category: String, cents: Long, title: String = "PRIVATE_TITLE") =
        LedgerEntry(id, title, cents, category = category, timestamp = time(day), note = "PRIVATE_NOTE", placeName = "PRIVATE_STORE")
    private fun query(rows: List<LedgerEntry>, question: String) =
        buildAssistantLedgerQuery(rows, question, "OLD_BACKGROUND_SHOULD_NOT_REPLACE_QUERY", time("2026-10-21"), zone)
    private fun data(result: AssistantLedgerQuery) = result.context.let {
        JSONObject(it.substring(it.indexOf('{'), it.lastIndexOf('}') + 1))
    }
    private fun diningRows() = listOf(
        entry(1, "2026-09-21", "multi:meals:炒饭", 10_000),
        entry(2, "2026-09-22", "multi:meals:炒饭", 1_000),
        entry(3, "2026-10-01", "multi:drinks:奶茶", 600),
        entry(4, "2026-10-21", "multi:groceries:大米", 500),
        entry(5, "2026-10-21", "multi:groceries:纸巾", 300),
        entry(6, "2026-10-20", "multi:fresh:苹果", 200),
        entry(7, "2026-10-21", "multi:meals:炒饭", 700).copy(multiLevelCategories = listOf("multi:meals:炒饭", "multi:drinks:奶茶")),
        entry(8, "2026-10-21", "multi:meals:炒饭", 900).copy(timestamp = time("2026-10-21") + 1),
        entry(9, "2026-10-20", "income", 5_000).copy(type = EntryType.INCOME, incomeSource = "salary"),
        entry(10, "2026-10-20", "note", 10_000).copy(type = EntryType.NOTE)
    )

    @Test fun screenshotQuestionHasAnExactRollingFoodTotalWithoutModelGuessing() {
        val result = query(diningRows(), "帮我分析最近一个月餐饮花了多少钱？")
        val stats = data(result)
        assertEquals("2026-09-22", stats.getString("起始日期"))
        assertEquals("2026-10-21", stats.getString("截止日期"))
        assertEquals("30.00", stats.getString("支出"))
        assertEquals(5, stats.getInt("支出笔数"))
        assertTrue(result.directAnswer!!.contains("30.00"))
        assertFalse(result.clarificationOnly)
        assertFalse(result.context.contains("OLD_BACKGROUND"))
        assertFalse(result.context.contains("PRIVATE_"))
        assertEquals(4, stats.getJSONArray("逐日汇总").length())
    }

    @Test fun lastCalendarMonthDoesNotUseTheAllHistoryOrCurrentMonthTotal() {
        assertEquals("110.00", data(query(diningRows(), "上个月餐饮花多少")) .getString("支出"))
        assertEquals("20.00", data(query(diningRows(), "本月餐饮花多少")).getString("支出"))
    }

    @Test fun legacyFoodUsesTheCurrentHierarchyWithoutMixingInHouseholdGoods() {
        val rows = listOf(
            entry(1, "2026-10-20", "meal", 100),
            entry(2, "2026-10-20", "drink", 200),
            entry(3, "2026-10-20", "snack", 300),
            entry(4, "2026-10-20", "tissue", 900).copy(singleLevelCategory = "meal")
        )
        assertEquals("6.00", data(query(rows, "最近一个月餐饮花了多少")).getString("支出"))
    }

    @Test fun legacyPhoneChargesRetainTheirExactTagWithoutAKeywordInTheTitle() {
        val rows = listOf(
            entry(1, "2026-10-20", "mobile", 3000, "自动扣款"),
            entry(2, "2026-10-20", "multi:digital:手机", 120_000, "设备")
        )
        val result = query(rows, "本月话费花了多少")
        assertEquals(listOf(1L), result.matchingEntries.map { it.id })
        assertEquals("30.00", data(result).getString("支出"))
    }

    @Test fun explicitMealAndDrinkGroupsDoNotSilentlyExpandToAllFood() {
        val stats = data(query(diningRows(), "本月正餐主食和饮品甜品花了多少？"))
        assertEquals("13.00", stats.getString("支出"))
        assertEquals(2, stats.getInt("支出笔数"))
    }

    @Test fun incomeSourcesDoNotAccidentallyTurnIntoExpenseTags() {
        val rows = listOf(
            entry(1, "2026-10-01", "income", 5_000).copy(type = EntryType.INCOME, incomeSource = "salary"),
            entry(2, "2026-10-01", "income", 3_000).copy(type = EntryType.INCOME, incomeSource = "part_time"),
            entry(3, "2026-10-01", "multi:meals:炒饭", 1_000)
        )
        val result = query(rows, "本月工资收入是多少")
        assertEquals("80.00", data(result).getString("收入"))
        assertTrue(result.directAnswer!!.contains("一共进账 ¥80.00，共 2 笔"))
    }

    @Test fun titleSearchStaysOnDeviceAndDoesNotLeakPrivateFields() {
        val rows = listOf(entry(1, "2026-10-01", "other", 500, "神秘店铺"), entry(2, "2026-10-01", "other", 900, "另一个店铺"))
        val result = query(rows, "本月神秘店铺花了多少")
        assertEquals("5.00", data(result).getString("支出"))
        assertFalse(result.context.contains("神秘店铺"))
        assertFalse(result.context.contains("PRIVATE_"))
    }

    @Test fun shopNameNarrowsLocalSearchEvenWhenTheTitleIsDifferent() {
        val rows = listOf(
            entry(1, "2026-10-01", "other", 500, "青柠茶").copy(placeName = "青林茶铺"),
            entry(2, "2026-10-01", "other", 900, "青柠茶").copy(placeName = "另一家")
        )
        val result = query(rows, "本月青林茶铺花了多少")
        assertEquals(listOf(1L), result.matchingEntries.map { it.id })
        assertEquals("5.00", data(result).getString("支出"))
        assertTrue(result.hasSpecificSelector)
        assertTrue(result.hasExplicitPeriod)
        assertFalse(result.context.contains("青林茶铺"))
    }

    @Test fun recentTrainQuestionReturnsNewestMatchingRowsForLocalExpansion() {
        val rows = listOf(
            entry(1, "2026-10-18", "multi:travel:高铁", 29300, "高铁订单A"),
            entry(2, "2026-10-20", "multi:travel:高铁", 12800, "高铁订单B"),
            entry(3, "2026-10-20", "multi:travel:飞机", 89000, "飞机票")
        )
        val result = query(rows, "帮我寻找最近的高铁订单")
        assertEquals(listOf(2L, 1L), result.matchingEntries.map { it.id })
        assertEquals("最近记录", result.matchingPeriodLabel)
        assertEquals("421.00", data(result).getString("支出"))
        assertFalse(result.clarificationOnly)
    }

    @Test fun lunchMeatIsNotMistakenForTheLunchMealScope() {
        val rows = listOf(
            entry(1, "2026-10-01", "multi:groceries:午餐肉", 400, "午餐肉"),
            entry(2, "2026-10-01", "multi-group:meals", 800, "午餐")
        )
        assertEquals("4.00", data(query(rows, "本月午餐肉花多少")).getString("支出"))
    }

    @Test fun detailedQuestionsProvideDatedFactsRatherThanAForcedShortAnswer() {
        val result = query(diningRows(), "详细分析最近一个月餐饮趋势和每天花费，给我建议")
        assertNull(result.directAnswer)
        assertTrue(result.context.contains("2026-09-22"))
        assertTrue(result.context.contains("逐日汇总"))
        assertTrue(result.context.contains("30.00"))
        val brief = query(diningRows(), "不要详细分析，最近一个月餐饮花多少")
        assertNotNull(brief.directAnswer)
    }

    @Test fun emptyAndInvalidOrFutureRangesGiveHonestResults() {
        assertEquals("0.00", data(query(emptyList(), "最近一个月餐饮花了多少")).getString("支出"))
        assertTrue(query(emptyList(), "2026-02-30餐饮花多少").directAnswer!!.contains("日期无法识别"))
        assertTrue(query(emptyList(), "2027年1月餐饮花多少").directAnswer!!.contains("尚未来到"))
        assertFalse(query(emptyList(), "最近一个月餐饮花了多少").clarificationOnly)
        assertTrue(query(emptyList(), "2026-02-30餐饮花多少").clarificationOnly)
        assertTrue(query(emptyList(), "2027年1月餐饮花多少").clarificationOnly)
    }

    @Test fun mealNamesAreMatchedWithoutChangingLedgerRows() {
        val rows = listOf(entry(1, "2026-10-01", "meal", 500, "早饭"), entry(2, "2026-10-01", "meal", 700, "早餐包子"), entry(3, "2026-10-01", "meal", 900, "晚餐"))
        assertEquals("12.00", data(query(rows, "本月早餐花了多少")).getString("支出"))
        assertEquals("早饭", rows.first().title)
        assertEquals("meal", rows.first().category)
    }

    @Test fun exclusionQuestionsAreClarifiedInsteadOfReturningAnIncorrectInclusiveTotal() {
        val result = query(diningRows(), "最近一个月餐饮不算水果花多少")
        assertTrue(result.directAnswer!!.contains("排除条件"))
        assertTrue(result.clarificationOnly)
        assertFalse(result.context.contains("30.00"))
    }
}
