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
            Triple("meals", "麻辣烫", "malatang")
        )
        val refined = allMultiExpenseItems.associate { item ->
            item.id to refinedCategoryMarkerKind(multiLeafIconKindFor(item))
        }
        for ((group, label, painter) in samples) {
            assertEquals(label, painter, refined[MultiExpenseItem(group, label).id])
        }
    }

    @Test
    fun miscellaneousGroupAndEveryLeafResolveToIndependentColoredIllustrations() {
        val group = requireNotNull(multiExpenseGroupOf("misc"))
        val leafKinds = group.items.map(::multiLeafIconKindFor)
        assertEquals(14, leafKinds.size)
        assertEquals(14, leafKinds.toSet().size)
        assertEquals(miscIllustrationKinds.keys + "办证费", group.items.map { it.label }.toSet())
        (leafKinds + "misc_group").forEach { kind ->
            assertTrue(kind, kind in illustratedCategoryMarkerKinds)
            assertTrue(kind, (miscIllustrations + serviceIllustrations).getValue(kind).any { it.fill.alpha == 1f })
        }
        assertEquals("misc_item_parcel_locker", multiLeafIconKindFor(MultiExpenseItem("misc", "快递保管")))
        assertEquals("misc_item_parcel_locker", multiLeafIconKindFor(MultiExpenseItem("misc", "快递保管费")))
    }

    @Test
    fun preferredSilhouettesRetainDedicatedPainters() {
        val preferred = listOf(
            Triple("meals", "薯条", "fries"),
            Triple("meals", "切饼", "cut_cake"),
            Triple("drinks", "奶茶", "drink_milk_tea"),
            Triple("housing", "电费", "housing_item_electric_meter")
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
