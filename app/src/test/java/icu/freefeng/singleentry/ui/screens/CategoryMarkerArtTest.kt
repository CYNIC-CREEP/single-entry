package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import icu.freefeng.singleentry.data.MultiExpenseItem
import icu.freefeng.singleentry.data.allMultiExpenseItems
import icu.freefeng.singleentry.data.multiExpenseGroupOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryMarkerArtTest {
    @Test
    fun frequentlySeenRedrawsAndFallbacksResolveToObjectSilhouettes() {
        val samples = listOf(
            Triple("meals", "家常餐", "home_meal"),
            Triple("meals", "麻辣烫", "malatang"),
            Triple("groceries", "方便面", "noodle_cup"),
            Triple("groceries", "米线", "dry_noodle"),
            Triple("groceries", "其他用品", "other_use"),
            Triple("home_daily", "其他用品", "other_use")
        )
        val refined = allMultiExpenseItems.associate { item ->
            item.id to refinedCategoryMarkerKind(multiLeafIconKindFor(item))
        }
        for ((group, label, painter) in samples) {
            assertEquals(label, painter, refined[MultiExpenseItem(group, label).id])
        }
        val miscellaneousGroup = requireNotNull(multiExpenseGroupOf("misc"))
        assertEquals("misc_flower", refinedCategoryMarkerKind(miscellaneousGroup.iconKind))
    }

    @Test
    fun preferredSilhouettesKeepTheirOwnOriginalPainter() {
        val preferred = listOf(
            Triple("meals", "薯条", "fries"),
            Triple("meals", "切饼", "cut_cake"),
            Triple("drinks", "奶茶", "cup"),
            Triple("housing", "电费", "electric_fee")
        )
        for ((group, label, expectedKind) in preferred) {
            val kind = multiLeafIconKindFor(MultiExpenseItem(group, label))
            assertEquals(expectedKind, kind)
            assertNull(refinedCategoryMarkerKind(kind))
        }
    }

    @Test
    fun commonInkRemainsDistinctOnLightAndDarkTiles() {
        for (tile in listOf(Color(0xFFF6F6F6), Color(0xFF272727))) {
            val ink = categoryMarkerInkFor(tile)
            val a = ink.luminance()
            val b = tile.luminance()
            assertTrue((maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f) >= 4.5f)
        }
    }
}
