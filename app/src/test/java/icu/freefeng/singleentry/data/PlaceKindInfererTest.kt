package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaceKindInfererTest {
    @Test
    fun `infers common place kinds from an expense title`() {
        assertEquals(PlaceKind.TEA_DRINK, inferPlaceKind("\u65b0\u5f00\u5976\u8336\u94fa"))
        assertEquals(PlaceKind.SUPERMARKET, inferPlaceKind("\u90bb\u5bb6\u8d85\u5e02"))
        assertEquals(PlaceKind.RESTAURANT, inferPlaceKind("\u8001\u5f20\u9762\u9986"))
        assertEquals(PlaceKind.BAKERY, inferPlaceKind("巷口蛋糕店"))
        assertEquals(PlaceKind.BAKERY, inferPlaceKind("泸溪河桃酥"))
        assertEquals(PlaceKind.OTHER, inferPlaceKind("\u56fe\u4e66\u9986"))
    }
}
