package icu.freefeng.singleentry.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

internal const val HOME_TRANSACTION_PREVIEW_LIMIT = 6

internal data class HomeDailyExpense(val day: LocalDate, val expenseCents: Long)

internal data class HomeOverviewSnapshot(
    val day: LocalDate,
    val todayEntries: List<LedgerEntry>,
    val todayExpenseCents: Long,
    val todayIncomeCents: Long,
    val weekExpenseCents: Long,
    val monthExpenseCents: Long,
    val yearExpenseCents: Long,
    val lastSevenDays: List<HomeDailyExpense>,
    val weekIncomeCents: Long,
    val monthIncomeCents: Long,
    val yearIncomeCents: Long
) {
    // Preview individual transactions; merged groups remain available in the full ledger.
    val previewEntries: List<LedgerEntry>
        get() = todayEntries.filter { it.type == EntryType.NOTE }.sortedByDescending { it.timestamp } +
            todayEntries.filter { it.type != EntryType.NOTE }
                .sortedWith(compareByDescending<LedgerEntry> { it.timestamp }.thenByDescending { it.id })
                .take(HOME_TRANSACTION_PREVIEW_LIMIT)

    val transactionCount: Int get() = todayEntries.count { it.type != EntryType.NOTE }
}

/** Aggregates all dashboard periods in one pass without per-entry Calendar allocations. */
internal fun buildHomeOverviewSnapshot(
    entries: List<LedgerEntry>,
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault()
): HomeOverviewSnapshot {
    val day = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
    fun LocalDate.millis() = atStartOfDay(zoneId).toInstant().toEpochMilli()
    val dayStart = day.millis()
    val tomorrow = day.plusDays(1).millis()
    val weekStart = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val monthStart = day.withDayOfMonth(1)
    val yearStart = day.withDayOfYear(1)
    val starts = longArrayOf(dayStart, weekStart.millis(), monthStart.millis(), yearStart.millis())
    val ends = longArrayOf(tomorrow, weekStart.plusWeeks(1).millis(), monthStart.plusMonths(1).millis(), yearStart.plusYears(1).millis())
    val expenseTotals = LongArray(4)
    val incomeTotals = LongArray(4)
    val dailyStarts = LongArray(8) { day.minusDays(6).plusDays(it.toLong()).millis() }
    val dailyTotals = LongArray(7)
    val today = ArrayList<LedgerEntry>()
    entries.forEach { entry ->
        if (entry.timestamp in dayStart until tomorrow) {
            today += entry
        }
        if (entry.type == EntryType.INCOME) {
            for (period in starts.indices) {
                if (entry.timestamp in starts[period] until ends[period]) incomeTotals[period] += entry.amountCents
            }
        }
        if (entry.type == EntryType.EXPENSE) {
            for (period in starts.indices) {
                if (entry.timestamp in starts[period] until ends[period]) expenseTotals[period] += entry.amountCents
            }
            for (index in dailyTotals.indices) {
                if (entry.timestamp in dailyStarts[index] until dailyStarts[index + 1]) {
                    dailyTotals[index] += entry.amountCents
                    break
                }
            }
        }
    }
    return HomeOverviewSnapshot(
        day, today, expenseTotals[0], incomeTotals[0], expenseTotals[1], expenseTotals[2], expenseTotals[3],
        List(7) { index -> HomeDailyExpense(day.minusDays(6L - index), dailyTotals[index]) },
        incomeTotals[1], incomeTotals[2], incomeTotals[3]
    )
}

internal data class HomeBudgetSummary(val budgetCents: Long, val spentCents: Long) {
    val isSet: Boolean get() = budgetCents > 0
    val remainingCents: Long get() = budgetCents - spentCents
    val isOverBudget: Boolean get() = isSet && remainingCents < 0
    val progress: Float get() = if (isSet) (spentCents.toDouble() / budgetCents).coerceIn(0.0, 1.0).toFloat() else 0f
}
