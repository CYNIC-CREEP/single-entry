package icu.freefeng.singleentry.ui.screens

import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.PlaceKind
import org.junit.Assert.assertEquals
import org.junit.Test

class EntryContextModeTest {
    @Test
    fun `food drink supermarket and bakery expenses expose frequent-place controls`() {
        listOf("老乡鸡", "蜜雪冰城柠檬水", "永辉超市", "泸溪河面包").forEach { title ->
            assertEquals(
                title,
                EntryContextMode.FREQUENT_PLACE,
                entryContextMode(EntryType.EXPENSE, title)
            )
        }
    }

    @Test
    fun `non-place purchases hide frequent-place controls`() {
        listOf("冰箱", "顺丰快递运费", "数学讲义", "房租", "洗衣液").forEach { title ->
            assertEquals(
                title,
                EntryContextMode.NONE,
                entryContextMode(EntryType.EXPENSE, title)
            )
        }
    }

    @Test
    fun `recognized saved place kind exposes controls even for an uncommon name`() {
        assertEquals(
            EntryContextMode.FREQUENT_PLACE,
            entryContextMode(
                EntryType.EXPENSE,
                "熊麻婆",
                recognizedPlaceKind = PlaceKind.RESTAURANT
            )
        )
    }

    @Test
    fun `rail purchases use optional route controls instead of place controls`() {
        listOf("上海到南京高铁", "火车票", "动车改签").forEach { title ->
            assertEquals(
                title,
                EntryContextMode.RAIL_ROUTE,
                entryContextMode(EntryType.EXPENSE, title, recognizedPlaceKind = PlaceKind.RESTAURANT)
            )
        }
    }

    @Test
    fun `electric scooter batteries and ordinary appliances never expose rail routes`() {
        assertEquals(
            EntryContextMode.NONE,
            entryContextMode(
                EntryType.EXPENSE,
                "电动车换电瓶",
                storedCategory = "multi:appliances:其他家电"
            )
        )
        assertEquals(
            EntryContextMode.NONE,
            entryContextMode(
                EntryType.EXPENSE,
                "电动车换电瓶",
                storedCategory = "multi:appliances:电瓶"
            )
        )
        assertEquals(
            EntryContextMode.NONE,
            entryContextMode(EntryType.EXPENSE, "购买其他家电", storedCategory = "multi:appliances:其他家电")
        )
        assertEquals(EntryContextMode.RAIL_ROUTE, entryContextMode(EntryType.EXPENSE, "动车改签"))
    }

    @Test
    fun `income and notes never expose expense context controls`() {
        assertEquals(EntryContextMode.NONE, entryContextMode(EntryType.INCOME, "老乡鸡"))
        assertEquals(EntryContextMode.NONE, entryContextMode(EntryType.NOTE, "高铁"))
    }
}
