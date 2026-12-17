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

        assertEquals(2, keywordFrequency(entries).toMap()["老乡鸡"])
        assertTrue("老乡鸡" in keywordCandidates(entries[1]))
    }

    @Test
    fun `same title and place count once per ledger entry`() {
        val entry = LedgerEntry(title = "老乡鸡", amountCents = 1800, placeName = "老乡鸡")
        assertEquals(1, keywordFrequency(listOf(entry)).single().second)
    }

    @Test
    fun relatedExpenseTitlesKeepTheirOwnKeywords() {
        val titles = listOf("小米 API", "ChatGPT API", "蛋炒饭", "扬州炒饭")
        val entries = titles.map { LedgerEntry(title = it, amountCents = 1000) }
        assertEquals(titles.associateWith { 1 }, keywordFrequency(entries).toMap())
    }
}
