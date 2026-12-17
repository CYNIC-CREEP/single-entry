package icu.freefeng.singleentry.data

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LedgerAssistantFactsTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private fun time(day: String) = LocalDate.parse(day).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun summaryReportsTheFullBudgetIncludingTheFinalCent() {
        val facts = buildLedgerAssistantFacts(
            emptyList(), AppPreferences(monthlyBudget = 0.29), time("2026-10-15"), zone
        )
        assertEquals(29L, facts.budgetCents)
        assertTrue(facts.summary.contains("本月支出预算=0.29"))
    }

    @Test
    fun onlyAggregatesAreIncludedAndFutureEntriesAreExcluded() {
        val entries = listOf(
            LedgerEntry(1, "PRIVATE_TRANSACTION", 1_200, category = "meal", placeName = "PRIVATE_STORE", note = "PRIVATE_NOTE", timestamp = time("2026-10-10")),
            LedgerEntry(2, "PRIVATE_INCOME", 5_000, EntryType.INCOME, timestamp = time("2026-10-11")),
            LedgerEntry(3, "PRIVATE_DAILY_NOTE", 0, EntryType.NOTE, timestamp = time("2026-10-11")),
            LedgerEntry(4, "未来账目", 99_000, timestamp = time("2026-10-20"))
        )
        val facts = buildLedgerAssistantFacts(entries, AppPreferences(), time("2026-10-15"), zone)
        assertEquals(1_200L, facts.monthExpenseCents)
        assertEquals(5_000L, facts.monthIncomeCents)
        assertFalse(facts.summary.contains("PRIVATE_"))
        assertFalse(facts.summary.contains("990.00"))
        assertNull(facts.projectedMonthExpenseCents)
    }

    @Test
    fun forecastsOnlyAfterAtLeastSevenActiveDaysAndFourteenDaysOfCoverage() {
        val entries = listOf(1, 3, 5, 7, 9, 11, 13).map { day ->
            LedgerEntry(day.toLong(), "支出", 100, timestamp = time("2026-10-${day.toString().padStart(2, '0')}"))
        } + LedgerEntry(15, "今天", 200, timestamp = time("2026-10-15"))
        val facts = buildLedgerAssistantFacts(entries, AppPreferences(), time("2026-10-15"), zone)
        assertEquals(14, facts.observedDays)
        assertEquals(900L, facts.monthExpenseCents)
        assertEquals(1_700L, facts.projectedMonthExpenseCents)
        assertTrue(facts.summary.contains("不是保证值"))
    }

    @Test
    fun emptyOrSparseHistoryDoesNotCreateFalsePrecision() {
        val empty = buildLedgerAssistantFacts(emptyList(), AppPreferences(), time("2026-10-15"), zone)
        assertNull(empty.projectedMonthExpenseCents)
        assertEquals(0L, empty.monthExpenseCents)
        val sparse = buildLedgerAssistantFacts(
            listOf(LedgerEntry(1, "一次大额", 1_000_000, timestamp = time("2026-10-01"))),
            AppPreferences(), time("2026-10-15"), zone
        )
        assertNull(sparse.projectedMonthExpenseCents)
    }

    @Test
    fun normalizesVersionedBaseAndFullCompletionAddresses() {
        assertEquals("https://models.example.test/v1/chat/completions", assistantCompletionEndpoint("https://models.example.test/v1/"))
        assertEquals("https://models.example.test/v1/chat/completions", assistantCompletionEndpoint("https://models.example.test/v1/chat/completions"))
    }

    @Test
    fun rejectsCleartextAndCredentialBearingUrls() {
        listOf("http://models.example.test/v1", "https://user:password@models.example.test/v1", "https://models.example.test/v1?key=placeholder", "https://models.example.test/v1#secret", "").forEach { address ->
            assertTrue(address, runCatching { assistantCompletionEndpoint(address) }.isFailure)
        }
    }
}
