package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ClipboardExpenseParserTest {
    @Test
    fun anIdenticalNewCopyIsDistinctFromRefocusingTheSameClip() {
        val text = "蛋炒饭12+鸡蛋饼10"
        val first = ClipboardExpenseParser.parseAll(text, copiedAtMillis = 123)
        assertEquals(first, ClipboardExpenseParser.parseAll(text, copiedAtMillis = 123))
        val repeated = ClipboardExpenseParser.parseAll(text, copiedAtMillis = 124)
        assertEquals(2, repeated.size)
        assertTrue(repeated.first().fingerprint != first.first().fingerprint)
        assertEquals(repeated.first().fingerprint, repeated.last().fingerprint)
    }

    @Test
    fun parsesCompactExpense() {
        val result = ClipboardExpenseParser.parse("奶茶6.9")
        assertNotNull(result)
        assertEquals("奶茶", result?.title)
        assertEquals(690L, result?.amountCents)
    }

    @Test
    fun parsesCompactWholeYuanExpenseWithoutSeparator() {
        val result = ClipboardExpenseParser.parse("卤肉饭17")
        assertNotNull(result)
        assertEquals("卤肉饭", result?.title)
        assertEquals(1700L, result?.amountCents)
    }

    @Test
    fun parsesTwoLineExpense() {
        val result = ClipboardExpenseParser.parse("老乡鸡\n21.04元")
        assertEquals("老乡鸡", result?.title)
        assertEquals(2104L, result?.amountCents)
    }

    @Test
    fun parsesMultipleExpensesAsSeparateSuggestions() {
        val results = ClipboardExpenseParser.parseAll("哈啰单车4\n奶茶6.9\n蛋糕 18元")

        assertEquals(3, results.size)
        assertEquals(listOf("哈啰单车", "奶茶", "蛋糕"), results.map { it.title })
        assertEquals(listOf(400L, 690L, 1800L), results.map { it.amountCents })
    }

    @Test
    fun theLimitCountsBillsAndNeverReturnsAPartialBatch() {
        val five = "蛋炒饭12\n鸡蛋饼10\n牛奶6\n面包4\n苹果5"
        val six = "2026-12-11\n$five\n梨8"
        val today = LocalDate.of(2026, 12, 13)
        assertEquals(5, ClipboardExpenseParser.parseAll("2026-12-11\n$five", today = today).size)
        assertTrue(ClipboardExpenseParser.parseAll(six, today = today).isEmpty())
        assertEquals(6, ClipboardExpenseParser.parseAll(six, entryLimit = null, today = today).size)
        assertTrue(ClipboardExpenseParser.parseAll(five, entryLimit = 3).isEmpty())
    }

    @Test
    fun acceptsConfiguredSeparatorsAlongsideNewlines() {
        val default = ClipboardExpenseParser.parseAll("蛋炒饭12+鸡蛋饼10\n牛奶6＋面包4")
        assertEquals(listOf("蛋炒饭", "鸡蛋饼", "牛奶", "面包"), default.map { it.title })
        assertEquals(listOf(1200L, 1000L, 600L, 400L), default.map { it.amountCents })
        assertEquals(1, default.map { it.fingerprint }.distinct().size)
        assertTrue(ClipboardExpenseParser.parseAll("蛋炒饭12+鸡蛋饼10", separators = "").isEmpty())
        assertEquals(3, ClipboardExpenseParser.parseAll("饭12；饼10|奶茶6", separators = ";|").size)
        assertEquals(2, ClipboardExpenseParser.parseAll("蛋炒饭12\n鸡蛋饼10", separators = "").size)
    }

    @Test
    fun markedDatesApplyToHeadersInlineBillsAndBracketedSuffixes() {
        val today = LocalDate.of(2026, 12, 13)
        val input = "【2026-12-09】\n蛋炒饭12+鸡蛋饼10\n12月11日：牛奶6\n面包4（2025/12/12）"
        val bills = ClipboardExpenseParser.parseAll(input, today = today)
        assertEquals(listOf("蛋炒饭", "鸡蛋饼", "牛奶", "面包"), bills.map { it.title })
        assertEquals(listOf("2026-12-09", "2026-12-09", "2026-12-11", "2025-12-12"),
            bills.map { it.date.toString() })
        assertEquals(listOf(null, null, null, null),
            ClipboardExpenseParser.parseAll(input, useEntryDates = false, today = today).map { it.date })
        assertEquals(today.minusDays(1), ClipboardExpenseParser.parseAll("昨天 奶茶6.9", today = today).single().date)
        assertEquals("2026-12-11",
            ClipboardExpenseParser.parseAll("12/11 奶茶\n6.9元", today = today).single().date.toString())
    }

    @Test
    fun rejectsTotalsInvalidDatesAndMultipleAmounts() {
        val today = LocalDate.of(2026, 12, 13)
        assertTrue(ClipboardExpenseParser.parseAll("12月14日 奶茶6.9", today = today).isEmpty())
        assertTrue(ClipboardExpenseParser.parseAll("2026-02-30 奶茶6.9", today = today).isEmpty())
        assertTrue(ClipboardExpenseParser.parseAll("早餐4\n12月11日", today = today).isEmpty())
        assertNull(ClipboardExpenseParser.parse("当日合计6.9"))
        assertNull(ClipboardExpenseParser.parse("奶茶6.9 雪糕5"))
        assertNull(ClipboardExpenseParser.parse("收入+19.5"))
        assertTrue(ClipboardExpenseParser.parseAll("奶茶6+3").isEmpty())
    }

    @Test
    fun saveTimeUsesTheMarkedDateOrTheExistingLedgerDayWithoutCrossingMidnight() {
        val zone = ZoneId.of("Asia/Shanghai")
        val selectedDay = LocalDate.of(2026, 12, 10)
        val selectedStart = selectedDay.atStartOfDay(zone).toInstant().toEpochMilli()
        assertEquals(selectedStart, clipboardExpenseTimestamp(null, selectedStart, 5, zone))
        val markedDay = selectedDay.minusDays(2)
        assertEquals(markedDay.atStartOfDay(zone).toInstant().toEpochMilli(),
            clipboardExpenseTimestamp(markedDay, selectedStart, 5, zone))
    }

    @Test
    fun classifierSeparatesNewCategories() {
        assertEquals("drink", EntryClassifier.classifyExpense("霸王茶姬奶茶"))
        assertEquals("meal", EntryClassifier.classifyExpense("扬州炒饭"))
        assertEquals("skincare", EntryClassifier.classifyExpense("补货防晒霜"))
        assertEquals("travel", EntryClassifier.classifyExpense("周末旅游民宿"))
        assertEquals("shoes", EntryClassifier.classifyExpense("买一双运动鞋"))
        assertEquals("digital_accessory", EntryClassifier.classifyExpense("电脑保护膜"))
        assertEquals("stationery", EntryClassifier.classifyExpense("文具店买中性笔"))
        assertEquals("kitchenware", EntryClassifier.classifyExpense("厨房用的平底锅"))
        assertEquals("consumables", EntryClassifier.classifyExpense("打印机硒鼓"))
    }
}
