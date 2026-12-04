package icu.freefeng.singleentry.data

/** Public product phrases and shop names reviewed from the community catalog for offline recognition. */
internal val reviewedCommunityExpenseAliases = mapOf(
    "drinks:果茶" to listOf("蜜雪冰城棒打鲜橙"),
    "travel:共享电车" to listOf("哈啰共享电动车", "美团共享电动车"),
)

internal val reviewedCommunityPlaces = listOf(
    CatalogPlace("来优品", PlaceKind.SUPERMARKET, "量贩零食"),
    CatalogPlace("郭淑芬火锅", PlaceKind.RESTAURANT, "鲜切牛肉 自助火锅"),
)
