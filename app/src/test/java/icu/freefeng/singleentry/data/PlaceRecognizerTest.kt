package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaceRecognizerTest {
    @Test
    fun recognizesCommonAliasesAndKeepsCurrencyDigitsOutOfTheWay() {
        assertEquals("老乡鸡", PlaceRecognizer.recognize("老乡鸡20", emptyList())?.name)
        assertEquals("肯德基", PlaceRecognizer.recognize("KFC 29.9", emptyList())?.name)
        assertEquals("必胜客", PlaceRecognizer.recognize("pizzahut双人餐88", emptyList())?.name)
        assertEquals("麦当劳", PlaceRecognizer.recognize("麦当劳 12", emptyList())?.name)
        assertEquals("流浪泡泡烤肉", PlaceRecognizer.recognize("流浪泡泡烤肉 128", emptyList())?.name)
    }

    @Test
    fun prefersPreciseSavedBranchName() {
        val saved = listOf(Place(8, "老乡鸡（阜阳万达店）", PlaceKind.RESTAURANT))
        val match = PlaceRecognizer.recognize("老乡鸡午饭20", saved)
        assertEquals(8L, match?.id)
        assertEquals("老乡鸡（阜阳万达店）", match?.name)
    }

    @Test
    fun userAliasesRecognizeSavedPlaceAndPreserveItsKind() {
        val saved = listOf(
            Place(
                id = 12,
                name = "肯德基颍州店",
                kind = PlaceKind.RESTAURANT,
                aliases = listOf("KFC", "开封菜")
            )
        )
        val match = PlaceRecognizer.recognize("开封菜午餐 35", saved)
        assertEquals(12L, match?.id)
        assertEquals("肯德基颍州店", match?.name)
        assertEquals(PlaceKind.RESTAURANT, match?.kind)
    }

    @Test
    fun leavesUnrelatedTitlesUnmarked() {
        assertNull(PlaceRecognizer.recognize("打印资料 4.5", emptyList()))
    }
}
