package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import icu.freefeng.singleentry.data.*
import org.junit.Assert.*
import org.junit.Test

class PassiveMealIconTest {
    @Test fun mealGlyphKeepsTheThemeFamilyAndWeightRatherThanForcingSystemBold() {
        listOf(FontFamily.Serif, FontFamily.Cursive, FontFamily.SansSerif).forEach { family ->
            val style = passiveMealGlyphStyle(TextStyle(fontFamily = family, fontWeight = FontWeight.Medium))
            assertEquals(family, style.fontFamily)
            assertEquals(FontWeight.Medium, style.fontWeight)
            assertEquals(FontSynthesis.None, style.fontSynthesis)
        }
    }
    @Test fun legacyMealRowsUseTheTitleGlyphRegardlessOfSavedMealCategory() {
        val titles = mapOf("早餐" to "早", "午餐" to "午", "晚餐" to "晚", "夜宵" to "夜")
        val categories = listOf("meal", "multi:meals:其他餐食", "multi-group:meals")
        titles.forEach { (title, glyph) ->
            categories.forEach { category ->
                val row = LedgerEntry(title = title, amountCents = 850, category = category,
                    multiLevelCategories = if (isMultiExpenseCategory(category)) listOf(category) else emptyList())
                assertEquals("passive-meal:$glyph", cuteMarkerKey(row))
                assertEquals("正餐主食", markerLabelOf(row))
            }
        }
        val alias = LedgerEntry(title = "\uFEFF午饭\u200B", amountCents = 850, category = "multi:meals:其他餐食")
        assertEquals("passive-meal:午", cuteMarkerKey(alias))
    }
    @Test fun glyphMetricsStayCenteredInsideSmallAndLargeIconCanvases() {
        listOf(18f, 24f, 36f).forEach { height ->
            val baseline = passiveMealGlyphBaseline(height, -20f, 5f)
            assertEquals(height / 2f, ((baseline - 20f) + (baseline + 5f)) / 2f, .001f)
        }
    }
    @Test fun entryMarkersKeepPassiveMealGlyphsAndUseMultiLevelExpenseGroups() {
        assertEquals("passive-meal:早", cuteMarkerKey(LedgerEntry(title = "早餐", amountCents = 100)))
        assertEquals("passive-meal:canteen", cuteMarkerKey(LedgerEntry(title = "食堂", amountCents = 100)))
        assertEquals("expense:multi-group:meals", expenseCuteMarkerKey("meal"))
        assertEquals("expense:multi-group:meals", cuteMarkerKey(LedgerEntry(title = "早餐包子", amountCents = 100, category = "meal")))
        assertEquals("income:salary", cuteMarkerKey(LedgerEntry(title = "早餐", amountCents = 100, type = EntryType.INCOME, incomeSource = "salary")))
    }

    @Test fun coldDishHasADistinctDrawableInsteadOfTheRiceFallback() {
        val item = allMultiExpenseItems.first { it.id == "multi:meals:凉菜" }
        assertEquals("cold_dish", multiLeafIconKindFor(item))
        assertNotEquals(multiLeafIconKindFor(MultiExpenseItem("meals", "盖浇饭")), multiLeafIconKindFor(item))
    }
}
