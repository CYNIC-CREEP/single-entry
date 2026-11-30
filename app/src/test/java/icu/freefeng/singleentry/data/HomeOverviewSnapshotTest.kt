package icu.freefeng.singleentry.data

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeOverviewSnapshotTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private fun time(day: String, hour: Int = 12, zone: ZoneId = this.zone) =
        LocalDate.parse(day).atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
    private fun expense(day: String, amount: Long, id: Long = 1) =
        LedgerEntry(id, "支出", amount, timestamp = time(day))

    @Test
    fun incomeAndBalanceUseEachPeriodsOwnBoundaries() {
        val entries = listOf(
            expense("2026-01-01", 200), expense("2025-12-31", 100),
            LedgerEntry(3, "收入", 500, EntryType.INCOME, timestamp = time("2026-01-01")),
            LedgerEntry(4, "上年收入", 700, EntryType.INCOME, timestamp = time("2025-12-31")),
            LedgerEntry(5, "下月收入", 900, EntryType.INCOME, timestamp = time("2026-02-01")),
            LedgerEntry(6, "备注", 9999, EntryType.NOTE, timestamp = time("2026-01-01"))
        )
        val result = buildHomeOverviewSnapshot(entries, time("2026-01-01"), zone)
        assertEquals(500L, result.todayIncomeCents)
        assertEquals(1200L, result.weekIncomeCents)
        assertEquals(500L, result.monthIncomeCents)
        assertEquals(1400L, result.yearIncomeCents)
        assertEquals(300L, result.todayIncomeCents - result.todayExpenseCents)
        assertEquals(900L, result.weekIncomeCents - result.weekExpenseCents)
        assertEquals(300L, result.monthIncomeCents - result.monthExpenseCents)
        assertEquals(1200L, result.yearIncomeCents - result.yearExpenseCents)
        val empty = buildHomeOverviewSnapshot(emptyList(), time("2026-01-01"), zone)
        assertEquals(0L, empty.weekIncomeCents + empty.monthIncomeCents + empty.yearIncomeCents)
    }

    @Test
    fun aggregatesFourPeriodsWithMondayStartAndExcludesOtherEntryTypes() {
        val entries = listOf(
            expense("2026-10-16", 100),
            expense("2026-10-12", 200),
            expense("2026-10-11", 300),
            expense("2026-09-30", 400),
            expense("2025-12-31", 500),
            expense("2027-01-01", 600),
            LedgerEntry(7, "收入", 700, EntryType.INCOME, timestamp = time("2026-10-16")),
            LedgerEntry(8, "备注", 900, EntryType.NOTE, timestamp = time("2026-10-16"))
        )
        val result = buildHomeOverviewSnapshot(entries, time("2026-10-16"), zone)
        assertEquals(100L, result.todayExpenseCents)
        assertEquals(700L, result.todayIncomeCents)
        assertEquals(300L, result.weekExpenseCents)
        assertEquals(600L, result.monthExpenseCents)
        assertEquals(1_000L, result.yearExpenseCents)
        assertEquals(2, result.transactionCount)
        assertEquals(600L, result.lastSevenDays.sumOf { it.expenseCents })
    }

    @Test
    fun naturalYearAndWeekCanHaveDifferentStartYears() {
        val entries = listOf(expense("2025-12-31", 300), expense("2026-01-01", 400))
        val result = buildHomeOverviewSnapshot(entries, time("2026-01-01"), zone)
        assertEquals(700L, result.weekExpenseCents)
        assertEquals(400L, result.monthExpenseCents)
        assertEquals(400L, result.yearExpenseCents)
    }

    @Test
    fun midnightAndMondayRecalculateWithoutChangingEntries() {
        val entries = listOf(expense("2026-10-18", 500), expense("2026-10-19", 200))
        val sunday = buildHomeOverviewSnapshot(entries, time("2026-10-18", 23), zone)
        val monday = buildHomeOverviewSnapshot(entries, time("2026-10-19", 0), zone)
        assertEquals(500L, sunday.todayExpenseCents)
        assertEquals(500L, sunday.weekExpenseCents)
        assertEquals(200L, monday.todayExpenseCents)
        assertEquals(200L, monday.weekExpenseCents)
    }

    @Test
    fun monthBoundaryIncludesLeapDayAndExcludesNextMonth() {
        val entries = listOf(expense("2024-02-29", 100), expense("2024-03-01", 300))
        val february = buildHomeOverviewSnapshot(entries, time("2024-02-29"), zone)
        val march = buildHomeOverviewSnapshot(entries, time("2024-03-01"), zone)
        assertEquals(100L, february.monthExpenseCents)
        assertEquals(300L, march.monthExpenseCents)
        assertEquals(400L, march.yearExpenseCents)
    }

    @Test
    fun sevenDaysUsesLocalDateBoundariesAcrossDaylightSaving() {
        val newYork = ZoneId.of("America/New_York")
        val days = (2..8).map { LocalDate.of(2026, 3, it) }
        val entries = days.mapIndexed { index, day ->
            LedgerEntry(index.toLong(), "支出", 100, timestamp = day.atTime(23, 30).atZone(newYork).toInstant().toEpochMilli())
        }
        val result = buildHomeOverviewSnapshot(entries, time("2026-03-08", 23, newYork), newYork)
        assertEquals(days, result.lastSevenDays.map { it.day })
        assertTrue(result.lastSevenDays.all { it.expenseCents == 100L })
        assertEquals(700L, result.weekExpenseCents)
    }

    @Test
    fun exactMidnightBelongsOnlyToNewDay() {
        val midnight = time("2026-10-16", 0)
        val result = buildHomeOverviewSnapshot(
            listOf(
                LedgerEntry(1, "昨日", 100, timestamp = midnight - 1),
                LedgerEntry(2, "今日", 200, timestamp = midnight),
                LedgerEntry(3, "明日", 300, timestamp = time("2026-10-17", 0))
            ), midnight, zone
        )
        assertEquals(listOf(2L), result.todayEntries.map { it.id })
        assertEquals(200L, result.todayExpenseCents)
    }

    @Test
    fun previewPinsNotesAndIncludesSixNewestIndividualTransactions() {
        val entries = (1L..8L).map { id ->
            LedgerEntry(id, "交易$id", id * 100, if (id % 2L == 0L) EntryType.INCOME else EntryType.EXPENSE,
                timestamp = time("2026-10-16") + id)
        } + LedgerEntry(10, "今日备注", 0, EntryType.NOTE, timestamp = time("2026-10-16", 0))
        val result = buildHomeOverviewSnapshot(entries, time("2026-10-16"), zone)
        assertEquals(listOf(10L, 8L, 7L, 6L, 5L, 4L, 3L), result.previewEntries.map { it.id })
        assertEquals(8, result.transactionCount)
    }

    @Test
    fun editsDeletesAndRestoresImmediatelyChangeSummaryAndTrend() {
        val entry = expense("2026-10-16", 500)
        fun snapshot(entries: List<LedgerEntry>) = buildHomeOverviewSnapshot(entries, time("2026-10-16"), zone)
        assertEquals(500L, snapshot(listOf(entry)).todayExpenseCents)
        assertEquals(800L, snapshot(listOf(entry.copy(amountCents = 800))).lastSevenDays.last().expenseCents)
        val deleted = snapshot(emptyList())
        assertEquals(0L, deleted.todayExpenseCents)
        assertEquals(7, deleted.lastSevenDays.size)
        assertTrue(deleted.previewEntries.isEmpty())
        assertEquals(500L, snapshot(listOf(entry)).yearExpenseCents)
    }

    @Test
    fun changingTimeZoneReassignsTransactionsToCorrectLocalDay() {
        val entry = LedgerEntry(1, "跨时区", 500, timestamp = time("2026-10-16", 0))
        val now = time("2026-10-16", 12)
        assertEquals(500L, buildHomeOverviewSnapshot(listOf(entry), now, zone).todayExpenseCents)
        assertEquals(0L, buildHomeOverviewSnapshot(listOf(entry), now, ZoneId.of("UTC")).todayExpenseCents)
    }

    @Test
    fun budgetHandlesUnsetRemainingAndOverspendWithoutInvalidProgress() {
        val unset = HomeBudgetSummary(0, 900)
        assertFalse(unset.isSet)
        assertFalse(unset.isOverBudget)
        assertEquals(0f, unset.progress)
        val remaining = HomeBudgetSummary(1_000, 250)
        assertEquals(750L, remaining.remainingCents)
        assertEquals(0.25f, remaining.progress)
        val overspend = HomeBudgetSummary(1_000, 1_200)
        assertTrue(overspend.isOverBudget)
        assertEquals(-200L, overspend.remainingCents)
        assertEquals(1f, overspend.progress)
    }
}
