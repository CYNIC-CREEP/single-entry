package icu.freefeng.singleentry.ui

import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.LedgerEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class FormattersTest {
    @Test
    fun recognizedBillsReportOnlyExpenseAndIncome() {
        assertEquals("支出 ¥101.42 · 收入 ¥0.00", formatRecognizedBillTotals(10142L, 0L))
        assertEquals("支出 ¥0.00 · 收入 ¥16.50", formatRecognizedBillTotals(0L, 1650L))
    }

    @Test
    fun parsesCommonMoneyInputToCents() {
        assertEquals(1234L, parseCents("12.34"))
        assertEquals(1200L, parseCents("12"))
        assertEquals(1L, parseCents("0.01"))
    }

    @Test
    fun rejectsEmptyZeroAndNegativeAmounts() {
        assertNull(parseCents(""))
        assertNull(parseCents("0"))
        assertNull(parseCents("-5"))
    }

    @Test
    fun roundsExtraPrecisionPredictably() {
        assertEquals(1001L, parseCents("10.005"))
    }

    @Test
    fun signedRmbAlwaysPlacesCurrencySymbolBeforeSign() {
        assertEquals("￥+10.00", formatSignedMoney(1_000))
        assertEquals("￥-10.00", formatSignedMoney(-1_000))
        assertEquals("￥0.00", formatSignedMoney(0))
        assertEquals("￥-92,233,720,368,547,758.08", formatSignedMoney(Long.MIN_VALUE))
    }

    @Test
    fun dayNavigationPreservesDailyGrouping() {
        val base = Calendar.getInstance().apply {
            set(2026, Calendar.JULY, 15, 10, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val next = moveDay(base, 1)
        assertTrue(isSameDay(base, base + 60_000))
        assertFalse(isSameDay(base, next))
        assertTrue(isSameDay(base, moveDay(next, -1)))
    }

    @Test
    fun dailyLedgerPinsNoteFirstThenShowsIncomeBeforeExpenses() {
        val entries = listOf(
            LedgerEntry(id = 1, title = "较新支出", amountCents = 300, type = EntryType.EXPENSE, timestamp = 40),
            LedgerEntry(id = 2, title = "较早收入", amountCents = 500, type = EntryType.INCOME, timestamp = 10),
            LedgerEntry(id = 3, title = "备注", amountCents = 0, type = EntryType.NOTE, timestamp = 50),
            LedgerEntry(id = 4, title = "较新收入", amountCents = 800, type = EntryType.INCOME, timestamp = 30),
            LedgerEntry(id = 5, title = "较早支出", amountCents = 200, type = EntryType.EXPENSE, timestamp = 20)
        )

        assertEquals(listOf(3L, 4L, 2L, 1L, 5L), orderDailyLedgerEntries(entries).map { it.id })
    }
}
