package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpenseTagSearchTest {
    private val catalog = ExpenseTagSearch(AppPreferences())

    @Test fun blankSearchCoversBothLevelsAndShowsGroupsFirst() {
        val all = catalog.find("   ")
        val groups = defaultMultiExpenseGroups.map { multiExpenseGroupCategory(it.id) }
        assertEquals(groups, all.take(groups.size).map { it.id })
        assertEquals(groups + allMultiExpenseItems.map { it.id }, all.map { it.id })
        assertEquals(all.size, all.distinctBy { it.id }.size)
    }

    @Test fun groupAndLeafNamesOutrankOtherMatchesAndKeywordsFindTheRightLeaf() {
        assertEquals("multi-group:meals", catalog.find("正餐主食").first().id)
        assertEquals("multi:digital:手机", catalog.find("手机").first().id)
        assertTrue(catalog.find("滴眼液").any { it.id == "multi:health:眼药水" })
        assertTrue(catalog.find("瓦味鸡翅尖").any { it.id == "multi:groceries:鸡翅" })
        assertEquals("multi:subscriptions:API调用", catalog.find("　ａＰｉ 调用 ").first().id)
        assertTrue(catalog.find("从未收录的商品或标签").isEmpty())
    }

    @Test fun homonymsKeepTheirParentAndHonorTheSavedGroupOrder() {
        val reversed = ExpenseTagSearch(AppPreferences(multiExpenseGroupOrder = listOf("groceries", "meals")))
        val choices = reversed.find("米粉").filter { it.label == "米粉" }
        assertEquals(listOf("multi:groceries:米粉", "multi:meals:米粉"), choices.map { it.id })
        assertEquals(listOf("日用百货", "正餐主食"), choices.map { it.group.label })
    }

    @Test fun hiddenChoicesOnlyAppearOnExplicitSearchAndRemainMarked() {
        val preferences = AppPreferences(
            hiddenMultiExpenseGroups = setOf("meals"),
            hiddenMultiExpenseItems = setOf("multi:health:眼药水")
        )
        val search = ExpenseTagSearch(preferences)
        assertFalse(search.find("").any { it.hidden || it.group.id == "meals" || it.label == "眼药水" })
        assertTrue(search.find("炒饭").first().hidden)
        assertTrue(search.find("正餐主食").first().hidden)
        assertTrue(search.find("眼药水").first().hidden)
        assertFalse(search.find("手机").first().hidden)
    }
}
