package icu.freefeng.singleentry.data

import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownBillManagerTest {
    @Test
    fun omitsEmptySectionsAndNoteOnlyDaysAndPlacesNoteAfterTotal() {
        fun day(value: Int) = Calendar.getInstance().apply {
            set(2026, Calendar.JULY, value, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val content = MarkdownBillManager.buildMonthContent(
            listOf(
                LedgerEntry(title = "午饭", amountCents = 1850, timestamp = day(1)),
                LedgerEntry(title = "这是今天的账单备注", amountCents = 0, type = EntryType.NOTE, timestamp = day(1)),
                LedgerEntry(title = "工资", amountCents = 50000, type = EntryType.INCOME, timestamp = day(2)),
                LedgerEntry(title = "只有备注", amountCents = 0, type = EntryType.NOTE, timestamp = day(3))
            ),
            "2026-07"
        )

        val firstDay = content.substringBefore("**7月2日")
        val secondDay = content.substringAfter("**7月2日")
        assertFalse(firstDay.contains("**收入："))
        assertFalse(secondDay.contains("**支出：**"))
        assertFalse(content.contains("7月3日"))
        assertTrue(content.indexOf("当日合计") < content.indexOf("> 这是今天的账单备注"))
        assertTrue(firstDay.contains("**当日合计：￥-18.50**"))
        assertTrue(secondDay.contains("**收入：￥+500.00"))
        assertTrue(secondDay.contains("**当日合计：￥+500.00**"))
        assertFalse(content.contains("+￥"))
        assertFalse(content.contains("-￥"))
        assertEquals("2026年7月账单.md", MarkdownBillManager.fileName("2026-07"))
    }
}
