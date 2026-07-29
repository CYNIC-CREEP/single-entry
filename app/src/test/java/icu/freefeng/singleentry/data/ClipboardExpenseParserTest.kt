package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test

class ClipboardExpenseParserTest {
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
    fun rejectsMoreThanFourLines() {
        assertNull(ClipboardExpenseParser.parse("一\n二\n三\n四\n奶茶6.9"))
    }

    @Test
    fun rejectsTotalsDatesAndMultipleAmounts() {
        assertNull(ClipboardExpenseParser.parse("7月15日 奶茶6.9"))
        assertNull(ClipboardExpenseParser.parse("当日合计6.9"))
        assertNull(ClipboardExpenseParser.parse("奶茶6.9 雪糕5"))
        assertNull(ClipboardExpenseParser.parse("收入+19.5"))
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
