package icu.freefeng.singleentry.ui.screens

import icu.freefeng.singleentry.data.LedgerEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalysisKeywordFrequencyTest {
    @Test
    fun `marked place participates in keyword ranking and opens both records`() {
        val entries = listOf(
            LedgerEntry(title = "老乡鸡", amountCents = 1800, placeName = "老乡鸡"),
            LedgerEntry(title = "辣椒炒肉", amountCents = 2200, placeName = "老乡鸡")
        )

        assertEquals(2, keywordFrequency(entries, mergeSimilarExpenses = false).toMap()["老乡鸡"])
        assertTrue("老乡鸡" in keywordCandidates(entries[1], mergeSimilarExpenses = false))
    }

    @Test
    fun `same title and place count once per ledger entry`() {
        val entry = LedgerEntry(title = "老乡鸡", amountCents = 1800, placeName = "老乡鸡")
        assertEquals(1, keywordFrequency(listOf(entry), mergeSimilarExpenses = false).single().second)
    }
}
