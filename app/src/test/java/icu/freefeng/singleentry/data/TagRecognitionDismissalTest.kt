package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class TagRecognitionDismissalTest {
    private val entry = LedgerEntry(
        id = 42L,
        title = "绿茶餐厅",
        note = "朋友聚餐",
        amountCents = 6800L,
        category = "meal"
    )

    @Test
    fun `proposal key is stable across legacy category migration`() {
        assertEquals(
            tagRecognitionProposalKey(entry, listOf("multi:groceries:纯牛奶")),
            tagRecognitionProposalKey(entry, listOf("multi:groceries:牛奶"))
        )
    }

    @Test
    fun `rejecting one candidate does not reject a different candidate for the same entry`() {
        assertNotEquals(
            tagRecognitionProposalKey(entry, listOf("multi-group:drinks")),
            tagRecognitionProposalKey(entry, listOf("multi-group:meals"))
        )
    }

    @Test
    fun `rejection is scoped to one ledger entry`() {
        assertNotEquals(
            tagRecognitionProposalKey(entry, listOf("multi-group:drinks")),
            tagRecognitionProposalKey(entry.copy(id = 43L), listOf("multi-group:drinks"))
        )
    }

    @Test
    fun `candidate collection is order independent but includes every candidate`() {
        assertEquals(
            tagRecognitionProposalKey(entry, listOf("multi:meals:炒饭", "multi:meals:拌面")),
            tagRecognitionProposalKey(entry, listOf("multi:meals:拌面", "multi:meals:炒饭"))
        )
        assertNotEquals(
            tagRecognitionProposalKey(entry, listOf("multi:meals:炒饭", "multi:meals:拌面")),
            tagRecognitionProposalKey(entry, listOf("multi:meals:炒饭"))
        )
    }

    @Test
    fun `editing bill contents or current tag makes a fresh proposal`() {
        val original = tagRecognitionProposalKey(entry, listOf("multi-group:drinks"))
        assertNotEquals(
            original,
            tagRecognitionProposalKey(entry.copy(note = "改成商务聚餐"), listOf("multi-group:drinks"))
        )
        assertNotEquals(
            original,
            tagRecognitionProposalKey(entry.copy(category = "other"), listOf("multi-group:drinks"))
        )
    }
}
