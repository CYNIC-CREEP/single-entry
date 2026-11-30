package icu.freefeng.singleentry.ui.screens

import icu.freefeng.singleentry.data.MultiExpenseItem
import icu.freefeng.singleentry.data.allMultiExpenseItems
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiLevelMealIconsTest {
    @Test
    fun mealsResolveToDistinctSubjectsAtTheSharedLabelEntryPoint() {
        val mealKinds = allMultiExpenseItems.filter { it.groupId == "meals" }.map(::multiLeafIconKindFor)
        assertEquals(mealKinds.size, mealKinds.toSet().size)
        assertTrue(mealKinds.containsAll(illustratedMealKinds))
    }

    @Test
    fun highlightedMealAndEstablishedArtworkKeepTheirExpectedPainters() {
        fun kind(label: String) = multiLeafIconKindFor(MultiExpenseItem("meals", label))
        assertEquals("fried_rice", kind("炒饭"))
        assertEquals("fried_noodles", kind("炒面"))
        assertEquals("lean_meatballs", kind("瘦肉丸"))
        assertEquals("baozi", kind("包子"))
        assertTrue(kind("包子") in illustratedMealKinds)
        assertEquals("fries", kind("薯条"))
        assertEquals("cut_cake", kind("切饼"))
        assertTrue(listOf(kind("薯条"), kind("切饼")).none(illustratedMealKinds::contains))
    }
}
