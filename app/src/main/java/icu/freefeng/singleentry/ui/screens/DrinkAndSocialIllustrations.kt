package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.graphics.Color

private val Cream = Color(0xFFFFF2D6)
private val Honey = Color(0xFFF1BD69)
private val Gold = Color(0xFFFFD36D)
private val Amber = Color(0xFFD9954D)
private val Tan = Color(0xFFD69B72)
private val Cocoa = Color(0xFF996249)
private val Espresso = Color(0xFF714538)
private val Rose = Color(0xFFECA0A3)
private val Coral = Color(0xFFE96F73)
private val Scarlet = Color(0xFFD74F56)
private val Peach = Color(0xFFF7AD76)
private val Yellow = Color(0xFFFBE385)
private val Leaf = Color(0xFF78A770)
private val Green = Color(0xFF79AD98)
private val Mint = Color(0xFFBCE0CA)
private val Teal = Color(0xFF5CAAA4)
private val Aqua = Color(0xFF9FDDEA)
private val Blue = Color(0xFF78A9D7)
private val Sky = Color(0xFFC0DDF3)
private val Violet = Color(0xFF977FBC)
private val Lilac = Color(0xFFD6B8E4)
private val Navy = Color(0xFF6676A4)

internal val drinkIllustrationKinds = mapOf(
    "奶茶" to "drink_milk_tea",
    "果茶" to "drink_fruit_tea",
    "咖啡" to "drink_coffee",
    "果汁" to "drink_juice",
    "酸奶" to "drink_yogurt",
    "柠檬茶" to "drink_lemon_tea",
    "碳酸饮料" to "drink_soda_bottle",
    "功能饮料" to "drink_energy_can",
    "矿泉水" to "drink_mineral_water",
    "气泡水" to "drink_sparkling_water",
    "椰子水" to "drink_coconut_water",
    "蛋糕" to "drink_cake",
    "面包" to "drink_bread",
    "饼干" to "drink_cookie",
    "马卡龙" to "drink_macaron",
    "泡芙" to "drink_cream_puff",
    "冰淇淋" to "drink_ice_cream",
    "其他饮品" to "drink_other",
) + listOf("牛奶", "豆奶", "乳饮料", "啤酒").associateWith(groceryIllustrationKinds::getValue) +
    ("瓶装饮料" to groceryIllustrationKinds.getValue("饮料"))

internal val socialIllustrationKinds = mapOf(
    "压岁钱" to "social_red_packet",
    "随礼" to "social_gift_money",
    "份子钱" to "social_envelope",
    "慰问金" to "social_condolence",
    "请客吃饭" to "social_host_meal",
    "家庭聚餐" to "social_family_meal",
    "朋友聚餐" to "social_friend_meal",
    "团建" to "social_team",
    "婚宴" to "social_wedding",
    "寿宴" to "social_longevity",
    "满月酒" to "social_baby",
    "升学宴" to "social_graduation",
    "生日礼物" to "social_birthday_gift",
    "结婚礼物" to "social_wedding_gift",
    "伴手礼" to "social_souvenir",
    "鲜花" to "social_flowers",
    "其他社交" to "social_chat",
    "祝福红包" to "social_blessing_packet",
)

/** Filled drink and dessert silhouettes on the shared 24-unit grid. */
internal val drinkIllustrations: Map<String, List<IllustratedMarkerLayer>> = mapOf(
    "drink_group" to listOf(
        objectShape(Teal, "M4.1 8.7 H13.5 L12.2 20.3 H5.4 Z"),
        objectShape(Cream, "M3.6 6.2 H14 V9 H3.6 Z"),
        edge("M9.1 6.2 L11.3 2.8 H14.7", 1.5f),
        colorShape(Mint, "M5.4 11.3 H7 L7.6 18.9 H6.3 Z"),
        objectShape(Coral, "M12.2 14.5 L17.4 11.8 L21.8 14.6 V19.5 Q17 22.1 12.2 19.5 Z"),
        objectShape(Cream, "M12.2 14.5 L17.4 11.8 L21.8 14.6 Q17 17.4 12.2 14.5 Z"),
        colorShape(Scarlet, "M16.5 13.5 Q16.4 12.1 17.8 12.2 Q19.3 12.2 19.2 13.5 Q18.1 14.8 16.5 13.5 Z"),
        detail("M13.3 17.6 Q17.5 19.1 20.6 17.5"),
    ),
    "drink_milk_tea" to listOf(
        objectShape(Tan, "M5.6 8.8 H18.4 L16.9 20.8 H7.1 Z"),
        objectShape(Cream, "M5.2 7.3 Q6.2 4.5 12 4.5 Q17.8 4.5 18.8 7.3 L18.7 9.2 H5.3 Z"),
        edge("M12.3 7.2 L14.2 2.5", 1.7f),
        colorShape(Honey, "M6.7 10.5 H17.3 L16.9 13.1 H7 Z"),
        colorShape(Espresso, "M9.2 15 A1 1 0 1 1 9.2 17 A1 1 0 1 1 9.2 15 Z M13.4 16 A1.15 1.15 0 1 1 13.4 18.3 A1.15 1.15 0 1 1 13.4 16 Z M10.5 18.2 A.78 .78 0 1 1 10.5 19.76 A.78 .78 0 1 1 10.5 18.2 Z"),
    ),
    "drink_fruit_tea" to listOf(
        objectShape(Rose, "M4.7 7.4 H17.8 L16.1 20.4 H6.4 Z"),
        objectShape(Scarlet, "M4.4 7.3 Q4.4 5.1 11.2 5.1 Q18 5.1 18 7.3 Q18 9.1 11.2 9.1 Q4.4 9.1 4.4 7.3 Z"),
        edge("M10.7 7.2 L9.6 3.1 L6.7 3.1", 1.5f),
        colorShape(Peach, "M6.6 12.6 Q11 14.1 16.2 12.2 L15.5 18.8 H7.3 Z"),
        objectShape(Yellow, "M15.5 10.1 Q16.1 7.5 18.5 7.1 Q21.2 7.2 21.7 9.3 Q21.1 11.4 18.9 12.4 Q16.9 12.8 15.5 10.1 Z"),
        detail("M18.5 8.3 V11 M17.1 9.3 L19.9 10.2 M8.5 15.8 H9.2 M12.5 17.3 H13.2"),
    ),
    "drink_coffee" to listOf(
        objectShape(Blue, "M3.1 17.8 Q3.1 15.4 12 15.4 Q20.9 15.4 20.9 17.8 Q20.9 20.6 12 20.6 Q3.1 20.6 3.1 17.8 Z"),
        objectShape(Sky, "M16.7 8.7 H19.2 Q22 8.7 21.4 11.7 Q20.8 14.3 17.5 14.4 L16 12.9 Q19 13 19.5 11.4 Q19.8 10.1 17.3 10.1 Z"),
        objectShape(Cream, "M5.6 8.6 H17.7 L16.5 14.5 Q15.4 17.6 11.5 17.6 Q7.7 17.6 6.7 14.5 Z"),
        objectShape(Espresso, "M5.5 8.7 Q5.5 6.3 11.6 6.3 Q17.7 6.3 17.7 8.7 Q17.7 11.1 11.6 11.1 Q5.5 11.1 5.5 8.7 Z"),
        colorShape(Cream, "M9.4 8.4 Q10.8 7.7 11.7 8.4 Q12.8 7.7 13.8 8.4 Q13.9 9.3 11.7 9.9 Q9.4 9.4 9.4 8.4 Z"),
        edge("M10.2 4.6 Q9.5 3.5 10.2 2.4 M13.4 4.6 Q12.7 3.5 13.4 2.4", 1.05f),
    ),
    "drink_juice" to listOf(
        objectShape(Peach, "M6.2 7.3 H15.6 L18.9 9.8 V20.9 H6.2 Z"),
        objectShape(Amber, "M15.6 7.3 L18.9 9.8 V20.9 H15.6 Z"),
        objectShape(Yellow, "M7 4.1 H14.8 L17.1 7.3 H5.8 Z"),
        edge("M12.3 7 L12.8 3.6 L16.7 2.5", 1.55f),
        colorShape(Cream, "M7.6 11 H14.2 V17.8 H7.6 Z"),
        colorShape(Peach, "M10.9 12.3 A2 2 0 1 1 10.9 16.3 A2 2 0 1 1 10.9 12.3 Z"),
        colorShape(Leaf, "M10.8 12.3 Q11.3 10.9 12.8 11.2 Q12.4 12.4 10.8 12.3 Z"),
    ),
    "drink_yogurt" to listOf(
        objectShape(Lilac, "M5.1 8.7 H18.9 L16.5 19.8 Q12 21.7 7.5 19.8 Z"),
        objectShape(Cream, "M4.8 8.8 Q4.8 6.4 12 6.4 Q19.2 6.4 19.2 8.8 Q19.2 11.1 12 11.1 Q4.8 11.1 4.8 8.8 Z"),
        objectShape(Sky, "M10 7.2 L18 3.4 Q20.3 3.1 20.1 5.1 L17.1 8.6 Q13.4 8.8 10 7.2 Z"),
        colorShape(Rose, "M7.6 14 Q11.7 15.3 16.5 13.9 L15.6 18.5 Q12.2 20.1 8.5 18.5 Z"),
        colorShape(Scarlet, "M12.1 15.1 A1.6 1.6 0 1 1 12.1 18.3 A1.6 1.6 0 1 1 12.1 15.1 Z"),
        detail("M12.1 15.3 L12.9 14.5"),
    ),
    "drink_lemon_tea" to listOf(
        objectShape(Amber, "M6.2 5.3 H16.8 L15.1 20.6 H7.9 Z"),
        objectShape(Honey, "M6.2 5.3 Q6.2 3.8 11.5 3.8 Q16.8 3.8 16.8 5.3 Q16.8 6.8 11.5 6.8 Q6.2 6.8 6.2 5.3 Z"),
        colorShape(Cream, "M7.5 8.9 L10 8.4 L10.5 10.9 L8 11.4 Z M10.7 12.2 H13 V14.6 H10.7 Z"),
        objectShape(Yellow, "M14.5 10.8 A3.65 3.65 0 1 1 14.5 18.1 A3.65 3.65 0 1 1 14.5 10.8 Z"),
        detail("M14.5 12.1 V16.8 M12.4 13.3 L16.6 15.5 M12.4 15.5 L16.6 13.3"),
    ),
    "drink_mineral_water" to listOf(
        objectShape(Sky, "M9.4 6.2 H14.6 L14.9 8.6 Q17.4 10 17 12.6 L16.5 17.3 Q17.3 21.3 14.9 21.4 H9.1 Q6.7 21.3 7.5 17.3 L7 12.6 Q6.6 10 9.1 8.6 Z"),
        objectShape(Blue, "M9.1 3 H14.9 V6.5 H9.1 Z"),
        colorShape(Blue, "M7.8 12.2 Q12 13.2 16.2 12.2 L15.8 16.4 Q12 17.5 8.2 16.4 Z"),
        colorShape(Cream, "M12 13.1 Q9.4 15.1 10.6 15.9 Q12 17 13.4 15.9 Q14.6 15.1 12 13.1 Z"),
        detail("M10.4 4.1 V5.4 M13.6 4.1 V5.4 M8.2 18.5 Q12 19.5 15.8 18.5"),
    ),
    "drink_sparkling_water" to listOf(
        objectShape(Aqua, "M4.9 8.9 H17.2 L15.8 20.7 H6.3 Z"),
        objectShape(Cream, "M4.9 8.9 Q4.9 7.3 11 7.3 Q17.2 7.3 17.2 8.9 Q17.2 10.5 11 10.5 Q4.9 10.5 4.9 8.9 Z"),
        colorShape(Teal, "M6.6 13.4 Q10.9 14.9 15.6 13.3 L15 19.5 H7.3 Z"),
        colorShape(Cream, "M9.1 14.7 A.9 .9 0 1 1 9.1 16.5 A.9 .9 0 1 1 9.1 14.7 Z M12.6 13.5 A.85 .85 0 1 1 12.6 15.2 A.85 .85 0 1 1 12.6 13.5 Z M11.6 17.2 A.65 .65 0 1 1 11.6 18.5 A.65 .65 0 1 1 11.6 17.2 Z"),
        objectShape(Sky, "M15.5 3.6 A1.35 1.35 0 1 1 15.5 6.3 A1.35 1.35 0 1 1 15.5 3.6 Z M19.2 6.3 A1.1 1.1 0 1 1 19.2 8.5 A1.1 1.1 0 1 1 19.2 6.3 Z"),
    ),
    "drink_coconut_water" to listOf(
        objectShape(Cocoa, "M4.5 10.4 H19.5 L18.9 14.9 Q17.3 20.7 12 21.1 Q6.7 20.7 5.1 14.9 Z"),
        objectShape(Cream, "M4.5 10.4 Q4.7 7.4 12 7.4 Q19.3 7.4 19.5 10.4 Q19.4 13.5 12 13.5 Q4.6 13.5 4.5 10.4 Z"),
        colorShape(Mint, "M6.6 10.3 Q7.3 8.8 12 8.8 Q16.7 8.8 17.4 10.3 Q16.5 12 12 12 Q7.5 12 6.6 10.3 Z"),
        edge("M12.3 10.3 L15.4 4.1 L18.7 3.4", 1.7f),
        colorShape(Tan, "M6.9 14.3 Q8.7 17.7 12 19.9 Q8.7 19.3 7.1 16.4 Z"),
        detail("M15.4 15 L14.2 18.5"),
    ),
    "drink_cake" to listOf(
        objectShape(Rose, "M3.1 12.1 L13.1 7.4 L21 11.5 V18.9 L12 21.2 L3.1 17.5 Z"),
        colorShape(Coral, "M3.9 15.4 L12 18.8 L20.3 16.4 V18.3 L12 20.4 L3.9 17 Z"),
        objectShape(Cream, "M3.1 12.1 L13.1 7.4 L21 11.5 L12 15.5 Z"),
        objectShape(Scarlet, "M10.2 7.6 Q9.8 4.1 12.7 4.1 Q15.5 4.1 15.2 7.3 Q14.8 9.2 12.7 10 Q10.8 9.1 10.2 7.6 Z"),
        colorShape(Leaf, "M12.3 4.8 Q12.6 2.8 15.2 3.8 Q14.3 5.1 12.3 4.8 Z"),
        detail("M12 15.7 V20.4"),
    ),
    "drink_bread" to listOf(
        objectShape(Amber, "M2.9 15.7 Q2.9 11 7.1 10.1 Q9.4 6 14.4 6 Q19.7 6 21.2 11.8 L21 15.4 Q21 18.9 17.5 19.4 H6.5 Q3 19 2.9 15.7 Z"),
        colorShape(Honey, "M4.1 15.3 Q4.4 12.2 7.7 11.3 Q9.7 7.3 14.5 7.3 Q18.3 7.3 19.9 10.7 Q17.6 15.1 11.2 16.5 Z"),
        detail("M7.6 11.1 Q9.4 12.3 9.5 14.1 M11.4 8.9 Q13.3 10.3 13.5 12.5 M15.2 7.8 Q17 9 17.3 11.2"),
    ),
    "drink_cookie" to listOf(
        objectShape(Honey, "M19.5 8.1 Q17 7.4 17.3 5.4 L14.3 4.1 Q12.4 4.5 10.5 4.1 L7.3 5.4 L5 8.1 L4.1 11.6 L4.7 15.3 L7 18.7 L10.5 20 L14.4 20.2 L17.7 18.5 L20.1 15.3 L20.5 11.6 Q18.9 10.8 19.5 8.1 Z"),
        colorShape(Cocoa, "M8 8.1 L10.4 7.5 L11 9.4 L8.6 10.2 Z M13 11.1 L15.1 10.5 L16.1 12.8 L13.9 13.2 Z M8.1 14.6 L10.2 14.1 L11 16.7 L8.7 17.2 Z M14.1 16.6 L16 14.9 L17.2 16.1 L15.5 17.7 Z"),
        colorShape(Cream, "M7.2 11.8 L8.6 11.7 L8.8 12.7 L7.4 13 Z M11.6 18 L13 17.7 L13.2 18.6 L11.9 18.9 Z"),
    ),
    "drink_macaron" to listOf(
        objectShape(Violet, "M10 9.1 Q10 5.5 15.6 5.5 Q21.1 5.5 21.1 9.1 V11.2 Q21 14.3 15.6 14.3 Q10.1 14.3 10 11.2 Z"),
        colorShape(Cream, "M10.8 9.1 Q15.6 10.4 20.35 9.1 V10.75 Q15.6 12 10.8 10.75 Z"),
        objectShape(Rose, "M3.2 14.5 Q3.2 10.6 9.2 10.6 Q15.2 10.6 15.2 14.5 V16.6 Q15 20 9.2 20 Q3.4 20 3.2 16.6 Z"),
        colorShape(Cream, "M4 14.6 Q9.2 15.9 14.4 14.6 V16.2 Q9.2 17.5 4 16.2 Z"),
        detail("M5 14.7 Q9.2 15.7 13.4 14.7 M12.8 8.3 Q15.4 7 18 8"),
    ),
    "drink_cream_puff" to listOf(
        objectShape(Honey, "M3.3 15.7 Q3.8 13.1 6.7 12.8 H17.3 Q20.2 13.1 20.7 15.7 Q21.3 19.8 16.8 20.1 H7.2 Q2.7 19.8 3.3 15.7 Z"),
        objectShape(Cream, "M4.4 12 Q6.3 10.9 8.4 12.1 Q10.2 11 12 12.2 Q13.8 11 15.6 12.1 Q17.7 10.9 19.6 12 Q21.3 14.1 18.8 15 Q16.4 16 14.6 15 Q12.2 16.3 9.6 15 Q7.2 16 4.9 15 Q2.7 14 4.4 12 Z"),
        objectShape(Amber, "M4.1 11.5 Q3.7 9.5 6.1 8.6 Q6 6.5 8.7 6.7 Q10.1 4.3 12.5 5.8 Q14.7 4.6 16 6.9 Q18.4 6.6 18.6 8.7 Q20.7 9.4 20 11.7 Q12 15.2 4.1 11.5 Z"),
        colorShape(Honey, "M6.5 9.4 Q7.4 8 10.5 8.2 Q12.7 6.4 15.4 8.4 Q13.4 8.5 11.6 10 Q8.9 11 6.5 9.4 Z"),
        detail("M8.3 17.9 Q12 19.2 15.7 17.9"),
    ),
    "drink_ice_cream" to listOf(
        objectShape(Honey, "M7.8 12.2 H16.2 L12 21.9 Z"),
        detail("M9.4 14.7 L13.8 17.7 M10.8 18.5 L14.7 14.7"),
        objectShape(Mint, "M11 8.6 Q10.8 5.2 14.8 5 Q18.4 5.3 18.1 8.2 Q19.6 10.4 17.4 11.6 Q14.3 12.5 11.9 11.1 Q10.1 10.6 11 8.6 Z"),
        objectShape(Rose, "M6.2 9.3 Q5.8 5.3 10.5 5.1 Q14.8 5.4 14.8 9.4 Q17 11.4 15.1 13 Q11.3 14.5 7.3 13.1 Q4.8 12.2 6.2 9.3 Z"),
        colorShape(Cream, "M7.7 8.7 Q8.5 6.6 11.3 6.4 Q10 8.2 7.7 8.7 Z"),
    ),
    "drink_other" to listOf(
        objectShape(Violet, "M16.5 8.3 H18.8 Q22 8.4 21.7 11.9 Q21.4 16.1 17 16.4 L16.7 14.6 Q19.6 14.5 19.7 11.9 Q19.7 10.2 17 10.3 Z"),
        objectShape(Lilac, "M5 7.7 H17.4 V18.4 Q17.4 20.7 14.8 20.7 H7.6 Q5 20.7 5 18.4 Z"),
        objectShape(Violet, "M4.7 5.6 Q4.7 4.4 6 4.4 H16.5 Q17.8 4.4 17.8 5.6 V8 H4.7 Z"),
        colorShape(Cream, "M6.6 11.9 H15.8 V16.8 H6.6 Z"),
        detail("M7.9 14.4 Q9.1 13.3 10.4 14.4 Q11.7 15.4 13 14.4 Q13.7 13.8 14.4 14.3"),
    ),
    // The two accepted soda and energy drink drawings retain their original geometry.
    "drink_energy_can" to listOf(
        objectShape(Green, "M8.7 4.2 H15.3 L17.1 6.5 V18.6 L15.8 21 H8.2 L6.9 18.6 V6.5 Z"),
        objectShape(Cream, "M8.3 4.6 Q7.6 3 12 3 Q16.4 3 15.7 4.6 Q14.8 6 12 6 Q9.2 6 8.3 4.6 Z"),
        colorShape(Honey, "M12.7 7.5 L9.2 13.3 H11.8 L10.8 17.8 L15.1 11.6 H12.7 Z"),
        detail("M9.4 18.6 H14.6 M11.4 4.4 H12.6"),
    ),
    "drink_soda_bottle" to listOf(
        objectShape(Rose, "M10.3 5 H13.7 V8.2 Q13.7 9.6 15.7 11.2 Q17.4 12.8 17.4 15.8 V19.2 Q17.4 21 15.5 21 H8.5 Q6.6 21 6.6 19.2 V15.8 Q6.6 12.8 8.3 11.2 Q10.3 9.6 10.3 8.2 Z"),
        objectShape(Honey, "M9.7 3.3 H14.3 V5.6 H9.7 Z"),
        colorShape(Cream, "M7.4 14.2 Q12 15.7 16.6 14.2 V18.1 Q12 19.6 7.4 18.1 Z"),
        colorShape(Cream, "M11.8 9.1 A1 1 0 1 1 11.8 11.1 A1 1 0 1 1 11.8 9.1 Z M14.1 11.1 A1 1 0 1 1 14.1 13.1 A1 1 0 1 1 14.1 11.1 Z"),
        detail("M9.8 16.4 Q12 17.1 14.2 16.4"),
    ),
)

/** Colored objects for the occasions and gifts in 人情往来. */
internal val socialIllustrations: Map<String, List<IllustratedMarkerLayer>> = mapOf(
    "social_group" to listOf(
        objectShape(Teal, "M3.5 9.9 H15.5 V20.3 H3.5 Z"),
        objectShape(Aqua, "M2.8 7.8 H16.2 V11.4 H2.8 Z"),
        objectShape(Gold, "M7.7 7.8 Q2.9 5.9 5.6 3.7 Q8 2.6 9.4 7.8 Q10.6 2.6 13 3.7 Q15.8 5.9 11 7.8 Z"),
        colorShape(Gold, "M8.1 8.5 H10.7 V19.5 H8.1 Z"),
        objectShape(Scarlet, "M12.1 13.8 L19.2 11.9 L21.8 20 L14.3 21.6 Z"),
        colorShape(Gold, "M15.9 15.4 A1.35 1.35 0 1 1 15.9 18.1 A1.35 1.35 0 1 1 15.9 15.4 Z"),
    ),
    "social_red_packet" to listOf(
        objectShape(Scarlet, "M6.1 4.1 Q12 5.2 17.9 4.1 V20.5 Q12 22 6.1 20.5 Z"),
        colorShape(Coral, "M6.9 6 Q12 8.4 17.1 6 V9.3 Q12 12.1 6.9 9.3 Z"),
        objectShape(Gold, "M12 10.6 A3.3 3.3 0 1 1 12 17.2 A3.3 3.3 0 1 1 12 10.6 Z"),
        detail("M11 12.9 H13 V14.9 H11 Z M8.1 18.7 H15.9"),
    ),
    "social_gift_money" to listOf(
        objectShape(Gold, "M4 5.4 L19.6 4.2 L20.7 12.6 L5.1 14 Z"),
        colorShape(Amber, "M6.4 8.1 L9.3 7.8 L9.6 10.8 L6.7 11.1 Z M15.1 7.2 L17.6 7 L17.8 9.4 L15.3 9.7 Z"),
        objectShape(Coral, "M3.4 11.6 L20.5 10.4 L21 18.9 L4 20.3 Z"),
        detail("M4.3 12.4 L12.6 16.4 L19.7 11.3"),
        colorShape(Cream, "M11.2 15.4 L13.9 15.1 L14.1 17.7 L11.4 18 Z"),
    ),
    "social_envelope" to listOf(
        objectShape(Scarlet, "M5.4 4.1 H16.2 Q17.4 4.1 17.4 5.6 V19.9 H5.4 Q3.8 19.9 3.8 18.5 V5.6 Q3.8 4.1 5.4 4.1 Z"),
        colorShape(Cream, "M6.1 5.1 V18.9 H4.8 V5.5 Z"),
        colorShape(Gold, "M8.4 7.3 H14.2 V10.6 H8.4 Z"),
        objectShape(Sky, "M13.4 14.2 L20.3 12.2 L22 18.1 L15.1 20.1 Z"),
        detail("M16.2 15.1 L19.1 14.3 M16.8 17 L19.8 16.2"),
    ),
    "social_condolence" to listOf(
        objectShape(Mint, "M5.4 6.1 L20.1 7.9 L19.1 15 L4.6 13.3 Z"),
        colorShape(Leaf, "M11.1 8.1 Q15 7.2 15.3 10.1 Q15.1 12.9 11.6 12.7 Q8.6 11.9 11.1 8.1 Z"),
        objectShape(Peach, "M3.7 13.3 Q6.2 12.8 8.6 14.9 L11.1 15.4 Q12.2 15.7 12.1 16.8 L17.9 14.5 Q20.6 13.3 21 15.8 L13.5 20.2 Q11.1 21.1 8.4 20 L3.1 17.2 Z"),
        detail("M11.9 16.8 L9 16.4"),
    ),
    "social_host_meal" to listOf(
        objectShape(Gold, "M3.7 16.4 Q4.2 9 12 8.4 Q19.8 9 20.3 16.4 Z"),
        objectShape(Cream, "M3 16.2 H21 L20.2 19.4 H3.8 Z"),
        objectShape(Amber, "M10.2 8.4 V7.1 Q12 5.3 13.8 7.1 V8.4 Z"),
        colorShape(Cream, "M6 14.6 Q7.2 11.2 10.3 10.7 Q8.8 12.1 8.2 14.6 Z"),
        detail("M7.2 18 H16.8"),
    ),
    "social_family_meal" to listOf(
        objectShape(Scarlet, "M4.3 12.4 H19.7 L18.4 18.4 Q16.7 20.9 12 21 Q7.3 20.9 5.6 18.4 Z"),
        edge("M4.5 13.7 H2.5 M19.5 13.7 H21.5", 1.6f),
        objectShape(Cream, "M4.3 12.4 Q4.3 9.5 12 9.5 Q19.7 9.5 19.7 12.4 Q19.7 15.3 12 15.3 Q4.3 15.3 4.3 12.4 Z"),
        colorShape(Leaf, "M7.1 12.5 Q9 10.5 11.2 12.2 Q10.2 13.7 7.1 12.5 Z M13.2 12.4 Q14.7 10.7 17 12.1 Q15.7 13.9 13.2 12.4 Z"),
        edge("M9.1 7.8 Q7.8 6.6 9.4 4.6 M14.2 7.6 Q13.1 5.8 14.6 4.1", 1.1f),
        colorShape(Coral, "M7.7 16.5 Q12 17.7 16.5 16.5 L16 18.4 Q12 20.1 8.1 18.4 Z"),
    ),
    "social_friend_meal" to listOf(
        objectShape(Blue, "M7.5 9.1 A4.7 4.7 0 1 1 7.5 18.5 A4.7 4.7 0 1 1 7.5 9.1 Z"),
        objectShape(Teal, "M16.8 7.1 A4.7 4.7 0 1 1 16.8 16.5 A4.7 4.7 0 1 1 16.8 7.1 Z"),
        colorShape(Cream, "M7.5 11 A2.8 2.8 0 1 1 7.5 16.6 A2.8 2.8 0 1 1 7.5 11 Z M16.8 9 A2.8 2.8 0 1 1 16.8 14.6 A2.8 2.8 0 1 1 16.8 9 Z"),
        colorShape(Amber, "M6.2 12.5 L8.6 12.1 L8.9 14.6 L6.5 15.3 Z M15.2 10.4 L17.8 9.9 L18.5 12.4 L16.1 13.3 Z"),
        edge("M4.5 19.7 L12.5 19.2 M12.6 18 L20.1 17.5", 1.15f),
    ),
    "social_team" to listOf(
        edge("M5.2 5.7 V20.3 M11.3 8 V20.3 M17.6 4.3 V20.3"),
        objectShape(Coral, "M5.2 5.7 H12.3 L10.9 8.2 L12.3 10.4 H5.2 Z"),
        objectShape(Teal, "M11.3 8 H17.9 L16.5 10.3 L17.9 12.5 H11.3 Z"),
        objectShape(Gold, "M17.6 4.3 H22 L20.7 6.6 L22 8.8 H17.6 Z"),
        detail("M5.4 20.1 H18"),
    ),
    "social_wedding" to listOf(
        objectShape(Cream, "M3 6.8 L9.1 5.1 L10.5 10.6 Q10.9 13.6 8.6 14.3 Q6.2 15 5 12.1 Z M14.9 5.1 L21 6.8 L19 12.1 Q17.8 15 15.4 14.3 Q13.1 13.6 13.5 10.6 Z"),
        colorShape(Coral, "M4.8 9.9 L9.4 8.7 L9.9 11.2 Q9.9 13.1 8.3 13.6 Q6.7 14.1 5.8 12.1 Z M14.6 8.7 L19.2 9.9 L18.2 12.1 Q17.3 14.1 15.7 13.6 Q14.1 13.1 14.1 11.2 Z"),
        edge("M8.6 14.2 L10.2 19.2 M7.9 20 L12.4 18.6 M15.4 14.2 L13.8 19.2 M11.6 18.6 L16.1 20", 1.28f),
        colorShape(Gold, "M12 2.5 L13.8 4.3 L12 6.1 L10.2 4.3 Z"),
    ),
    "social_longevity" to listOf(
        objectShape(Rose, "M12 4.3 Q10.6 6.5 7.1 7.6 Q2.7 9.3 3.6 14.5 Q4.3 20.4 12 20.3 Q19.7 20.4 20.4 14.5 Q21.3 9.3 16.9 7.6 Q13.4 6.5 12 4.3 Z"),
        colorShape(Coral, "M12.4 5.8 Q14.2 7.7 16.6 8.8 Q20.4 10.8 19.3 15.3 Q17.8 18.8 13.5 19.5 Q16 16.8 14.9 12.8 Q14.1 9.3 12.4 5.8 Z"),
        objectShape(Leaf, "M11.8 19.9 Q6.1 16.2 3.1 17.9 Q4.8 21.4 11.8 21.3 Q18.7 21.4 20.9 17.9 Q17.8 16.2 11.8 19.9 Z"),
        detail("M12 6.9 Q9.7 9.8 11.1 13.5"),
    ),
    "social_baby" to listOf(
        objectShape(Sky, "M7.2 9.6 H16.8 Q18.1 9.6 18.1 11.1 V19.2 Q18.1 21 16.2 21 H7.8 Q5.9 21 5.9 19.2 V11.1 Q5.9 9.6 7.2 9.6 Z"),
        objectShape(Cream, "M9.7 6.4 Q9.7 4.7 10.7 4.1 Q10.7 2.9 12 2.9 Q13.3 2.9 13.3 4.1 Q14.3 4.7 14.3 6.4 Z"),
        objectShape(Coral, "M7.4 6.3 H16.6 V10.3 H7.4 Z"),
        colorShape(Cream, "M7.1 13 Q11.3 12.5 16.9 13 V19.1 H7.1 Z"),
        detail("M13 13.3 H15.2 M13.6 15.6 H15.2 M13 17.9 H15.2"),
    ),
    "social_graduation" to listOf(
        objectShape(Cream, "M4 5.1 H16.7 V19.3 Q16.7 20.6 15.2 20.6 H5.5 Q4 20.6 4 19.3 Z"),
        objectShape(Scarlet, "M11.6 13.9 L13.9 13.1 L15.8 14.7 L15.3 18.9 L13.7 18 L12.1 18.9 Z"),
        colorShape(Gold, "M13.6 13.3 A1.5 1.5 0 1 1 13.6 16.3 A1.5 1.5 0 1 1 13.6 13.3 Z"),
        detail("M6.6 8.3 H14.5 M6.6 11.1 H12.8 M6.6 14 H9.5"),
        objectShape(Navy, "M16.8 8.9 L20 4.6 L21.5 5.8 L18.4 10.3 L16.3 11.8 Z"),
    ),
    "social_birthday_gift" to listOf(
        objectShape(Violet, "M4.5 11.4 H19.5 V20.8 H4.5 Z"),
        objectShape(Lilac, "M3.8 9.5 H20.2 V13.2 H3.8 Z"),
        colorShape(Coral, "M10.6 10.2 H13.4 V20.1 H10.6 Z"),
        objectShape(Coral, "M11.9 9.5 Q4.6 8 7 5.1 Q9.5 3.2 11.9 8.7 Q14.3 3.2 16.8 5.1 Q19.2 8 11.9 9.5 Z"),
        colorShape(Gold, "M3.6 5 L4.6 2.9 L5.6 5 L4.6 7.1 Z M18.4 5 L19.4 2.9 L20.4 5 L19.4 7.1 Z"),
        detail("M7 16.9 H9 M15 16.9 H17"),
    ),
    "social_wedding_gift" to listOf(
        objectShape(Scarlet, "M3.7 14 Q3.7 11.8 5.9 11.8 H18.1 Q20.3 11.8 20.3 14 V19.5 Q20.3 21 18.6 21 H5.4 Q3.7 21 3.7 19.5 Z"),
        objectShape(Rose, "M3.7 14 Q3.7 11.9 5.9 11.9 H18.1 Q20.3 11.9 20.3 14 V15.7 H3.7 Z"),
        objectShape(Gold, "M9 5 A3.2 3.2 0 1 1 9 11.4 A3.2 3.2 0 1 1 9 5 Z M15 4 A3.15 3.15 0 1 1 15 10.3 A3.15 3.15 0 1 1 15 4 Z"),
        colorShape(Cream, "M9 6.3 A1.9 1.9 0 1 1 9 10.1 A1.9 1.9 0 1 1 9 6.3 Z M15 5.3 A1.85 1.85 0 1 1 15 9 A1.85 1.85 0 1 1 15 5.3 Z"),
        detail("M10.2 17.8 H13.8"),
    ),
    "social_souvenir" to listOf(
        objectShape(Amber, "M5.8 7.2 H18.2 L20 21.2 H4 Z"),
        objectShape(Peach, "M7.4 7.2 H17.2 L18.2 21.2 H6.4 Z"),
        edge("M8.7 7.5 V5.6 Q8.7 3.3 12 3.3 Q15.3 3.3 15.3 5.6 V7.5", 1.4f),
        objectShape(Cream, "M14.6 10.4 L18.5 10.4 L21 14.8 L17.6 17.3 L14.5 12.8 Z"),
        detail("M16.6 11.7 H16.8 M17.3 14.1 L18.2 13.5"),
    ),
    "social_flowers" to listOf(
        edge("M8.8 9.2 L12.3 18 M13 6.8 L12.3 18 M17.5 8.8 L12.3 18", 1.2f),
        objectShape(Mint, "M5 10.5 L12.1 18.5 L19.2 10.1 L16.2 20.1 L12.2 22 L8.2 20.2 Z"),
        colorShape(Teal, "M6.9 13 L12.1 18.5 L17.3 13 Q15.9 18 15.5 19.4 L12.2 21.2 L8.9 19.6 Z"),
        objectShape(Coral, "M8.2 4.5 Q8.2 2.7 10 3.1 Q11.8 3 11.7 4.8 Q13.4 5.4 12.5 7 Q11.8 8.6 10.1 7.9 Q8.7 9.1 7.8 7.7 Q6.4 6.1 8.2 4.5 Z"),
        objectShape(Gold, "M14.1 6.6 Q14.2 4.8 15.8 5 Q17.5 4.8 17.6 6.5 Q19.3 6.9 18.4 8.6 Q17.6 10.2 16.1 9.5 Q14.7 10.2 13.7 9 Q12.5 7.4 14.1 6.6 Z"),
        colorShape(Cream, "M9.7 5.4 H10.6 V6.5 H9.7 Z M15.7 7.3 H16.6 V8.2 H15.7 Z"),
        detail("M9.8 19.8 L15.1 19.7"),
    ),
    "social_chat" to listOf(
        objectShape(Blue, "M8.4 9.3 H18.8 Q21.4 9.3 21.4 11.9 V16.1 Q21.4 18.8 18.8 18.8 H18 V21.3 L14.5 18.8 H8.4 Q7 18.8 7 17.3 V10.8 Q7 9.3 8.4 9.3 Z"),
        objectShape(Mint, "M5 4.3 H14.5 Q17 4.3 17 6.8 V11.7 Q17 14.2 14.5 14.2 H8 L4.8 16.8 V14.2 Q2.5 14 2.5 11.7 V6.8 Q2.5 4.3 5 4.3 Z"),
        detail("M5.5 8.2 H13.5 M5.5 10.8 H10.8 M12 16.3 H17.9"),
    ),
    "social_blessing_packet" to listOf(
        objectShape(Scarlet, "M3.1 7.4 H20.9 V18.8 H3.1 Z"),
        objectShape(Coral, "M3.1 7.4 H20.9 L12 14.1 Z"),
        colorShape(Gold, "M12 11.6 Q10.1 9.5 11.4 8.8 Q12 8.4 12.8 9.1 Q13.5 8.4 14.1 9 Q14.9 10 12 11.6 Z"),
        objectShape(Gold, "M12 12.9 L14.2 14.8 L12 17 L9.8 14.8 Z"),
        detail("M4.7 17.2 L7.8 15.4 M16.2 15.4 L19.3 17.2"),
    ),
)
