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
}
