package icu.freefeng.singleentry.data

import org.junit.Assert.*
import org.junit.Test

class AssistantFastFoodTest {
    private val meal = LedgerEntry(id = 7, title = "午餐", amountCents = 1890)
    private val merchants = AssistantMerchantIndex(listOf(
        Place(11, "肯德基（城南店）", PlaceKind.RESTAURANT, aliases = listOf("学校对面")),
        Place(12, "西站店", PlaceKind.RESTAURANT, aliases = listOf("KFC", "赶车套餐")),
        Place(13, "小超市", PlaceKind.SUPERMARKET, aliases = listOf("汉堡王"))
    ))

    @Test fun matchingOneOrMultipleSourcesCountsEachExpenseOnlyOnce() {
        val rows = listOf(
            meal.copy(id = 1, title = "晚餐：ＫＦＣ", placeName = "肯德基", category = "multi:meals:汉堡"),
            meal.copy(id = 2, placeName = "麦当劳广场店"),
            meal.copy(id = 3, title = "华莱士（城西店）"),
            meal.copy(id = 4, placeName = "塔斯汀中国汉堡"),
            meal.copy(id = 5, title = "必胜客宅急送"),
            meal.copy(id = 6, placeName = "牛约堡手作汉堡"),
            meal.copy(id = 7, title = "拼单", multiLevelCategories = listOf("multi:meals:家常餐", "multi:meals:汉堡")),
            meal.copy(id = 8, title = "食堂", category = "multi:meals:家常餐")
        )
        val matched = rows.filter { isAssistantFastFood(it, merchants = merchants) }
        assertEquals((1L..7L).toList(), matched.map { it.id })
        assertEquals(13230L, matched.sumOf { it.amountCents })
        assertEquals(listOf(1L, 2L, 3L, 4L, 6L, 7L), rows.filter { isAssistantFastFood(it, true) }.map { it.id })
    }

    @Test fun explicitChainsResolveCanonicalAliasesAndExcludeOtherFastFood() {
        for ((name, canonical) in listOf(
            "ＫｆＣ" to "肯德基", "McDonald’s" to "麦当劳", "金拱门" to "麦当劳",
            "Wallace" to "华莱士", "Tastien" to "塔斯汀中国汉堡", "塔斯汀" to "塔斯汀中国汉堡",
            "Pizza Hut" to "必胜客", "Burger King" to "汉堡王", "Dicos" to "德克士",
            "牛约堡" to "牛约堡", "shake shack" to "Shake Shack"
        )) {
            assertEquals(name, canonical, assistantFastFoodBrand(name))
            val entry = meal.copy(placeName = "$name（万达店）")
            assertTrue(name, matchesAssistantFastFoodBrand(entry, canonical, merchants))
            assertTrue(name, isAssistantFastFood(entry))
        }
        assertNull(assistantFastFoodBrand("我在 KFC 花了多少钱"))
        assertNull(assistantFastFoodBrand("快餐"))
        assertTrue(matchesAssistantFastFoodBrand(meal.copy(title = "KFC lunch"), "肯德基", merchants))
        assertFalse(matchesAssistantFastFoodBrand(meal.copy(title = "AKFCode"), "肯德基", merchants))
        assertFalse(matchesAssistantFastFoodBrand(meal.copy(title = "麦当劳汉堡"), "KFC", merchants))
        assertFalse(matchesAssistantFastFoodBrand(meal.copy(title = "披萨"), "必胜客", merchants))
        assertFalse(matchesAssistantFastFoodBrand(meal.copy(title = "KFC", type = EntryType.INCOME), "肯德基", merchants))
    }

    @Test fun usesSavedPlaceIdsAndUserDefinedRestaurantAliasesWithoutScanningTheDirectoryAsEvidence() {
        for (entry in listOf(meal.copy(placeId = 11), meal.copy(placeId = 12), meal.copy(title = "学校对面"),
            meal.copy(placeName = "赶车套餐"))) {
            assertTrue(isAssistantFastFood(entry, merchants = merchants))
            assertTrue(matchesAssistantFastFoodBrand(entry, "KFC", merchants))
        }
        assertFalse(isAssistantFastFood(meal.copy(placeId = 13), merchants = merchants))
        assertFalse(isAssistantFastFood(meal.copy(placeId = 11, placeName = "其他餐厅"), merchants = merchants))
        assertFalse(isAssistantFastFood(meal.copy(title = "学校对面", placeName = "其他餐厅"), merchants = merchants))
        assertFalse(isAssistantFastFood(meal, merchants = merchants))
    }

    @Test fun concreteTagsWorkWithoutLiteralBrandNamesAndBurgersHaveNarrowerScope() {
        for (label in listOf("快餐", "披萨", "炸鸡", "薯条", "鸡肉卷")) {
            val tagged = meal.copy(category = "multi:meals:$label")
            assertTrue(label, isAssistantFastFood(tagged))
            assertFalse(label, isAssistantFastFood(tagged, burgersOnly = true))
        }
        for (title in listOf("香辣鸡腿堡", "牛肉堡", "巨无霸", "麦香鸡", "汉堡套餐", "Cheeseburger 汉堡")) {
            assertTrue(title, isAssistantFastFood(meal.copy(title = title), burgersOnly = true))
        }
        assertTrue(isAssistantFastFood(meal.copy(multiLevelCategory = "multi:meals:汉堡")))
        assertTrue(isAssistantFastFood(meal.copy(title = "中式快餐")))
        assertTrue(isAssistantFastFood(meal.copy(placeName = "真功夫")))
        assertFalse(isAssistantFastFood(meal.copy(placeName = "真功夫"), true))
    }

    @Test fun restaurantExclusionsOverrideTitleAndMultiTagEvidenceWithoutChangingSingleStoreResults() {
        val index = AssistantMerchantIndex(listOf(
            Place(21, "老乡鸡（西站店）", PlaceKind.RESTAURANT, aliases = listOf("单位楼下")),
            Place(22, "南门简餐", PlaceKind.RESTAURANT, aliases = listOf("乡村基", "南门老店"))
        ))
        val tagged = meal.copy(title = "炸鸡汉堡快餐", multiLevelCategories = listOf("multi:meals:披萨", "multi:meals:汉堡"))
        for ((brand, row) in listOf(
            "老乡鸡" to tagged.copy(placeName = "老乡鸡（万达店）"),
            "老乡鸡" to tagged.copy(title = "晚餐 老 乡 鸡 汉堡"),
            "老乡鸡" to tagged.copy(placeId = 21),
            "老乡鸡" to tagged.copy(title = "单位楼下"),
            "乡村基" to tagged.copy(placeName = "乡村基·中式快餐"),
            "乡村基" to tagged.copy(title = "乡村基汉堡套餐"),
            "乡村基" to tagged.copy(placeId = 22),
            "乡村基" to tagged.copy(placeName = "南门老店")
        )) {
            assertTrue(isAssistantFastFoodExcluded(row, index))
            assertFalse(isAssistantFastFood(row, merchants = index))
            assertFalse(isAssistantFastFood(row, burgersOnly = true, merchants = index))
            assertTrue(matchesAssistantFastFoodBrand(row, brand, index))
            assertEquals(tagged.multiLevelCategories, row.multiLevelCategories)
        }
        assertFalse(isAssistantFastFoodExcluded(meal.copy(note = "乡村基"), index))
        assertTrue(isAssistantFastFood(tagged.copy(placeName = "肯德基"), merchants = index))
    }

    @Test fun restaurantAliasesAreExcludedFromGroupsAndResolveToTheRightIndividualBrand() {
        for ((name, brand) in listOf("老鄉雞" to "老乡鸡", "Lao Xiang Ji" to "老乡鸡", "ＬＸＪ" to "老乡鸡",
            "乡村鸡" to "乡村基", "XiangCunJi" to "乡村基", "Country Style Cooking" to "乡村基")) {
            assertEquals(brand, assistantFastFoodBrand(name))
            assertTrue(isAssistantFastFoodExcludedBrand("$name（分店）"))
            val row = meal.copy(title = "汉堡", placeName = name)
            assertFalse(isAssistantFastFood(row))
            assertTrue(matchesAssistantFastFoodBrand(row, brand, merchants))
        }
        assertFalse(isAssistantFastFoodExcludedBrand("KFC"))
        assertFalse(isAssistantFastFoodExcludedBrand("LXJCode"))
    }

    @Test fun genericMealsNonDiningAndFreeFormNotesDoNotMatch() {
        for (row in listOf(
            meal.copy(type = EntryType.INCOME, title = "肯德基退款"),
            meal.copy(type = EntryType.NOTE, title = "汉堡和披萨"),
            meal.copy(note = "明天去吃肯德基"),
            meal.copy(category = "multi:subscriptions:其他会员", title = "老乡鸡会员"),
            meal.copy(category = "transport", title = "到汉堡王的车费"),
            meal.copy(category = "multi:travel:地铁", title = "Subway"),
            meal.copy(title = "外卖", placeName = "面馆"),
            meal.copy(title = "速食方便面", placeName = "便利店"),
            meal.copy(title = "快餐盒"), meal.copy(title = "AKFCode")
        )) assertFalse(row.title, isAssistantFastFood(row, merchants = merchants))
    }
}
