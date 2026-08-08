package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Test

class EntryDuplicateDetectorTest {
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
