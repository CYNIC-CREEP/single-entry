package icu.freefeng.singleentry.ui.screens

import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.LedgerEntry
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Test

class AnalysisPeriodSummaryTest {
    @Test
    fun annualSummaryAggregatesOnlyCurrentNaturalYear() {
        val currentMonthStart = timestamp(2026, Calendar.JULY, 1)
        val entries = listOf(
            expense(1_000, timestamp(2026, Calendar.JANUARY, 3)),
            expense(700, timestamp(2026, Calendar.JULY, 8)),
            income(2_500, timestamp(2026, Calendar.MARCH, 6)),
            expense(9_900, timestamp(2025, Calendar.DECEMBER, 31))
        )

        val summary = buildPeriodSummary(entries, currentMonthStart, ANNUAL_SUMMARY_OFFSET)

        assertEquals("本年度结余", summary.label)
        assertEquals(1_700L, summary.expense)
        assertEquals(2_500L, summary.income)
        assertEquals(800L, summary.balance)
    }

    @Test
    fun monthlySummaryStillUsesSelectedMonth() {
        val currentMonthStart = timestamp(2026, Calendar.JULY, 1)
        val entries = listOf(
            expense(1_000, timestamp(2026, Calendar.JUNE, 3)),
            income(1_500, timestamp(2026, Calendar.JUNE, 4)),
            expense(9_900, timestamp(2026, Calendar.JULY, 1))
        )

        val summary = buildPeriodSummary(entries, currentMonthStart, 1)

        assertEquals("6月结余", summary.label)
        assertEquals(1_000L, summary.expense)
        assertEquals(1_500L, summary.income)
        assertEquals(500L, summary.balance)
    }

    @Test
    fun summarySwipesMoveBetweenPastCurrentAndAnnualWithoutFutureState() {
        assertEquals(1, summaryOffsetAfterSwipe(currentOffset = 0, swipeRight = true))
        assertEquals(0, summaryOffsetAfterSwipe(currentOffset = 1, swipeRight = false))
        assertEquals(ANNUAL_SUMMARY_OFFSET, summaryOffsetAfterSwipe(currentOffset = 0, swipeRight = false))
        assertEquals(0, summaryOffsetAfterSwipe(currentOffset = ANNUAL_SUMMARY_OFFSET, swipeRight = true))
        assertEquals(
            ANNUAL_SUMMARY_OFFSET,
            summaryOffsetAfterSwipe(currentOffset = ANNUAL_SUMMARY_OFFSET, swipeRight = false)
        )
    }

    @Test
    fun recentThirtyDaySummaryUsesRollingInclusiveWindow() {
        val referenceTime = timestamp(2026, Calendar.AUGUST, 2)
        val currentMonthStart = timestamp(2026, Calendar.AUGUST, 1)
        val entries = listOf(
            expense(300, timestamp(2026, Calendar.JULY, 4)),
            income(900, timestamp(2026, Calendar.AUGUST, 2)),
            expense(7_700, timestamp(2026, Calendar.JULY, 3))
        )

        val summary = buildPeriodSummary(entries, currentMonthStart, RECENT_30_DAYS_OFFSET, referenceTime)

        assertEquals("最近结余", summary.label)
        assertEquals(300L, summary.expense)
        assertEquals(900L, summary.income)
        assertEquals(600L, summary.balance)
    }

    @Test
    fun recentThirtyDayCardSitsBetweenCurrentMonthAndAnnual() {
        assertEquals(
            RECENT_30_DAYS_OFFSET,
            summaryOffsetAfterSwipe(0, swipeRight = false, recent30DaysEnabled = true)
        )
        assertEquals(
            ANNUAL_SUMMARY_OFFSET,
            summaryOffsetAfterSwipe(RECENT_30_DAYS_OFFSET, swipeRight = false, recent30DaysEnabled = true)
        )
        assertEquals(
            RECENT_30_DAYS_OFFSET,
            summaryOffsetAfterSwipe(ANNUAL_SUMMARY_OFFSET, swipeRight = true, recent30DaysEnabled = true)
        )
        assertEquals(
            1,
            summaryOffsetAfterSwipe(RECENT_30_DAYS_OFFSET, swipeRight = true, recent30DaysEnabled = true)
        )
        assertEquals(
            RECENT_30_DAYS_OFFSET,
            summaryOffsetAfterSwipe(1, swipeRight = false, recent30DaysEnabled = true)
        )
    }

    private fun expense(amount: Long, timestamp: Long) = LedgerEntry(
        title = "支出",
        amountCents = amount,
        type = EntryType.EXPENSE,
        timestamp = timestamp
    )

    private fun income(amount: Long, timestamp: Long) = LedgerEntry(
        title = "收入",
        amountCents = amount,
        type = EntryType.INCOME,
        timestamp = timestamp
    )

    private fun timestamp(year: Int, month: Int, day: Int): Long = Calendar.getInstance().run {
        clear()
        set(year, month, day, 12, 0, 0)
        timeInMillis
    }
}
