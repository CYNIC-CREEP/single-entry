package icu.freefeng.singleentry.data

import org.junit.Assert.*
import org.junit.Test

class TagRecognitionChangeTest {
    @Test fun storageMetadataOnlyChangesNeverAppearAsSameToSameProposals() {
        val current = LedgerEntry(id = 1, title = "唇膏", amountCents = 100,
            category = "multi:misc:其他杂项", multiLevelCategory = null, multiLevelCategories = emptyList())
        assertNull(tagRecognitionChangeDetail(current, listOf("multi:misc:其他杂项")))
        assertNull(tagRecognitionChangeDetail(current, listOf("multi-group:misc")))
        assertNull(tagRecognitionChangeDetail(current.copy(category = "other"), listOf("multi:misc:其他杂项")))
        assertNull(tagRecognitionChangeDetail(current.copy(category = "meal"), listOf("multi-group:meals")))
    }

    @Test fun aliasesDuplicatesAndOrderingAloneDoNotCreateAProposal() {
        val current = LedgerEntry(title = "牛奶", amountCents = 100,
            category = "multi:groceries:纯牛奶", multiLevelCategories = listOf("multi:groceries:纯牛奶", "multi:meals:炒饭"))
        assertNull(tagRecognitionChangeDetail(current, listOf("multi:meals:炒饭", "multi:groceries:牛奶", "multi:groceries:牛奶")))
        assertNull(tagRecognitionChangeDetail(current.copy(category = "food", multiLevelCategories = emptyList()), listOf("multi-group:meals")))
    }

    @Test fun secondaryTagChangesShowTheWholeDifferenceEvenWhenPrimaryStaysTheSame() {
        val current = LedgerEntry(title = "饭和面", amountCents = 100,
            category = "multi:meals:炒饭", multiLevelCategories = listOf("multi:meals:炒饭"))
        val detail = tagRecognitionChangeDetail(current, listOf("multi:meals:炒饭", "multi:meals:炒面"))!!
        assertTrue(detail.contains("正餐主食/炒饭"))
        assertTrue(detail.substringAfter("→").contains("正餐主食/炒面"))
        assertNotEquals(detail.substringBefore("→").removePrefix("标签：").trim(), detail.substringAfter("→").trim())
    }

    @Test fun genuinePrimaryChangesAreKeptButEmptyCandidatesAreNot() {
        val current = LedgerEntry(title = "奶茶", amountCents = 100, category = "meal")
        assertEquals("标签：正餐主食 → 饮品甜品", tagRecognitionChangeDetail(current, listOf("multi-group:drinks")))
        assertNull(tagRecognitionChangeDetail(current, emptyList()))
    }
}
