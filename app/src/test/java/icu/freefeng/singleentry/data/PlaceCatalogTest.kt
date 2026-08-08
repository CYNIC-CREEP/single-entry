package icu.freefeng.singleentry.data

import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaceCatalogTest {
    @Test
    fun containsHundredsOfSearchableRestaurantsAndSupermarkets() {
        assertTrue(PlaceCatalog.entries.size >= 1_050)
        assertTrue(PlaceCatalog.search("", PlaceKind.RESTAURANT).size >= 500)
        assertTrue(PlaceCatalog.search("", PlaceKind.TEA_DRINK).size >= 200)
        assertTrue(PlaceCatalog.search("", PlaceKind.SUPERMARKET).size >= 350)
        assertTrue(PlaceCatalog.search("海底捞").any { it.name == "海底捞" && it.kind == PlaceKind.RESTAURANT })
        assertTrue(PlaceCatalog.search("流浪泡泡", PlaceKind.RESTAURANT).any { it.name == "流浪泡泡烤肉" })
        assertTrue(PlaceCatalog.search("蚂蚁洞", PlaceKind.RESTAURANT).any { it.name == "蚂蚁洞烤肉" })
        assertTrue(PlaceCatalog.search("寻江禾", PlaceKind.RESTAURANT).any { it.name == "寻江禾烤肉" })
        assertTrue(PlaceCatalog.search("火锅", PlaceKind.RESTAURANT).size >= 25)
        assertTrue(PlaceCatalog.search("大润发", PlaceKind.SUPERMARKET).any { it.kind == PlaceKind.SUPERMARKET })
        assertTrue(PlaceCatalog.search("阜阳", PlaceKind.RESTAURANT).size >= 130)
        assertTrue(PlaceCatalog.search("卡旺卡", PlaceKind.TEA_DRINK).any { it.name == "卡旺卡" })
        assertTrue(PlaceCatalog.search("泸溪河", PlaceKind.BAKERY).any { it.name == "泸溪河" })
        assertTrue(PlaceCatalog.search("巴黎贝甜", PlaceKind.BAKERY).any { it.name == "巴黎贝甜" })
        assertTrue(PlaceCatalog.search("瑞幸咖啡", PlaceKind.RESTAURANT).isEmpty())
    }

    @Test
    fun brandAliasesShareOneCanonicalIdentityAndRemainSearchable() {
        assertEquals(
            canonicalPlaceKey("肯德基", PlaceKind.RESTAURANT),
            canonicalPlaceKey("KFC", PlaceKind.RESTAURANT)
        )
        assertEquals(
            canonicalPlaceKey("必胜客", PlaceKind.RESTAURANT),
            canonicalPlaceKey("Pizza Hut", PlaceKind.RESTAURANT)
        )
        assertEquals(
            canonicalPlaceKey("瑞幸咖啡", PlaceKind.TEA_DRINK),
            canonicalPlaceKey("Luckin Coffee", PlaceKind.TEA_DRINK)
        )
        assertTrue(PlaceCatalog.search("KFC", PlaceKind.RESTAURANT).any { it.name == "肯德基" })
        assertTrue(PlaceCatalog.search("Walmart", PlaceKind.SUPERMARKET).any { it.name == "沃尔玛" })
    }
}
