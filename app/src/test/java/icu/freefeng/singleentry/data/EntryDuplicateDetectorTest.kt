package icu.freefeng.singleentry.data

import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class EntryDuplicateDetectorTest {
    @Test
    fun sharedImportPreservesDailyNotesAndCountsConflictsSeparatelyFromDuplicates() {
        val zone = ZoneId.of("Asia/Shanghai")
        val existing = LedgerEntry(
            id = 8L, title = "原备注", type = EntryType.NOTE, amountCents = 0,
            timestamp = Instant.parse("2026-12-17T15:58:00Z").toEpochMilli()
        )
        val conflict = existing.copy(id = 0L, title = "另一条备注", timestamp = existing.timestamp + 60_000L)
        val tomorrow = conflict.copy(timestamp = existing.timestamp + 120_000L)
        val expense = LedgerEntry(id = 8L, title = "早餐", amountCents = 500L, timestamp = existing.timestamp)
        val incoming = listOf(existing.copy(id = 0L), conflict, tomorrow, tomorrow.copy(title = "同日另一条"), expense, expense)
        val plan = EntryDuplicateDetector.planSharedImport(listOf(existing), incoming, zone)
        assertEquals(listOf(tomorrow, expense.copy(id = 0L)), plan.entries)
        assertEquals(2, plan.duplicates)
        assertEquals(2, plan.noteConflicts)
        assertEquals(incoming.size, plan.duplicates + plan.noteConflicts + plan.entries.size)
    }

    @Test
    fun sharedImportSkipsExistingAndRepeatedIncomingEntries() {
        val existing = LedgerEntry(title = "午饭", amountCents = 1800, timestamp = 1_720_000_000_000)
        val fresh = LedgerEntry(title = "奶茶", amountCents = 1200, timestamp = 1_720_000_100_000)
        val (result, skipped) = EntryDuplicateDetector.onlyNew(
            existing = listOf(existing),
            incoming = listOf(existing.copy(id = 0), fresh, fresh.copy(id = 99))
        )

        assertEquals(listOf(fresh), result)
        assertEquals(2, skipped)
    }

    @Test
    fun `different rail endpoints are not treated as duplicate entries`() {
        val base = LedgerEntry(
            title = "高铁",
            amountCents = 12000,
            timestamp = 1_720_000_000_000,
            routeOrigin = "上海",
            routeDestination = "南京"
        )

        val (result, skipped) = EntryDuplicateDetector.onlyNew(
            existing = listOf(base),
            incoming = listOf(base.copy(id = 0, routeDestination = "杭州"))
        )

        assertEquals(1, result.size)
        assertEquals("杭州", result.single().routeDestination)
        assertEquals(0, skipped)
    }
}
