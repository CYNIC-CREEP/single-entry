package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.graphics.Color

private val Cream = Color(0xFFFFEEC7)
private val Gold = Color(0xFFF0BD71)
private val Toast = Color(0xFFBD804F)
private val Cocoa = Color(0xFF9C6454)
private val Orange = Color(0xFFEA9D64)
private val Coral = Color(0xFFDA7D76)
private val Berry = Color(0xFFBE6376)
private val Pink = Color(0xFFF2B0BC)
private val Violet = Color(0xFFB49BCB)
private val Blue = Color(0xFF9FC1DB)
private val Mint = Color(0xFFA8CEB3)
private val Green = Color(0xFF719A73)

private data class SweetSnack(
    val kind: String,
    val layers: List<IllustratedMarkerLayer>
)

private fun sweetSnack(kind: String, vararg layers: IllustratedMarkerLayer) =
    SweetSnack("snack_" + kind, layers.toList())

private val sweetSnacks = linkedMapOf(
    "威化" to sweetSnack(
        "wafer",
        objectShape(Cocoa, "M4.3 10.5 L16.5 5.6 L21 9.3 V13 L8.7 18.2 L4.3 14.5 Z"),
        objectShape(Gold, "M3 8.3 L15.2 3.3 L20 7.1 V10.4 L7.9 15.6 L3 11.7 Z"),
        colorShape(Cream, "M3.8 8.5 L15.1 4 L19.2 7.2 L7.9 12.2 Z"),
        detail("M6.2 7.5 L10.6 10.8 M9 6.4 L13.4 9.6 M11.8 5.3 L16.2 8.4 M6 10.1 L17.2 5.5 M8 13.9 L19.7 8.8 M9.2 16.4 L20 11.9", .85f),
    ),
    "蛋卷" to sweetSnack(
        "egg_roll",
        objectShape(Toast, "M12.1 8.2 L17.4 16.4 Q18.8 18.5 17.2 19.9 Q15.5 21.3 13.7 19.6 L7.2 12.2 Q5.8 10.5 7.5 9 Q9.8 6.9 12.1 8.2 Z"),
        objectShape(Gold, "M13.8 4.1 L20.4 13.5 Q21.9 15.5 20.2 17.1 Q18.4 18.7 16.5 16.9 L9.1 8.1 Q7.9 6.6 9.4 5 Q11.6 3 13.8 4.1 Z"),
        objectShape(Cream, "M19.5 12.7 Q21.8 13.6 21 15.8 Q20.1 18 18 17.5 Q15.7 16.9 16.3 14.7 Q17.1 12.5 19.5 12.7 Z"),
        detail("M18 14.6 Q19.2 13.8 19.9 14.9 Q20.2 16 19 16.4 M10.5 7.4 L15.4 13.4 M12.6 6.4 L16.7 11.8 M8.8 11.4 L13.6 17.1", .9f),
    ),
    "麻花" to sweetSnack(
        "fried_twist",
        objectShape(Toast, "M4.8 17.8 Q2.6 16.1 4.1 13.5 Q5.5 11.1 8.8 11.2 Q9.5 8.2 13.1 8 Q14.7 4.5 18 4.7 Q21.2 4.7 20.9 7.5 Q20.7 10 17.4 11 Q16.4 14.9 12.9 15.3 Q10.7 19.2 7.5 19.4 Q6 19.5 4.8 17.8 Z"),
        objectShape(Gold, "M4 15.9 Q4.5 12.9 7.2 13.5 Q10.1 14.1 11.3 11.7 Q12.4 9.1 15.1 9.7 Q18.6 10.5 20.4 7.4 Q20.8 10.5 17.1 12.2 Q14.1 13.5 12.2 13 Q9.8 17.5 6.7 17.8 Q4.9 17.7 4 15.9 Z"),
        colorShape(Orange, "M5 13.2 Q6.1 11.6 8.8 12.1 Q10.4 9.3 13.5 9 Q14.7 6 18 5.6 L19.6 6.7 Q18.7 8.5 16.3 8.7 Q12.5 8.4 11.1 11 Q9.3 14.7 5 13.2 Z"),
        detail("M7.8 17.6 L9.3 16.7 M12.5 12.9 L14.4 12.4 M16.1 8.7 Q18 8.4 19.1 7.1", .88f),
    ),
    "沙琪玛" to sweetSnack(
        "sachima",
        objectShape(Toast, "M3.5 10.4 L14.7 4.5 L20.8 8.4 L20.6 16 L9.5 20.5 L3.5 16.7 Z"),
        objectShape(Gold, "M3.5 10.4 L14.7 4.5 L20.8 8.4 L9.5 14 Z"),
        colorShape(Cream, "M7 9.8 L10.3 8.4 L12 9.2 L11.2 10.4 L8.6 11.2 Z M12.5 7.3 L15.4 6.4 L17.6 7.8 L15.7 9.2 L14 8.8 Z M10.4 14.8 L13.1 13.8 L13.5 15.7 L10.6 16.9 Z M15 12.4 L19 10.8 L19.1 13.1 L16 14.3 Z"),
        detail("M5.1 13 L7.7 14.5 M5.1 15.8 L7.7 17.4 M12.5 18 L15.2 16.7 M16.9 16 L19 15.1", .9f),
    ),
    "果干" to sweetSnack(
        "dried_fruit",
        objectShape(Cocoa, "M4 12 Q3.7 8.2 7.8 7.2 Q11.8 6.2 13.6 10 Q14.4 13.8 11.7 15.2 Q6.4 18.2 4 12 Z"),
        objectShape(Orange, "M8.9 8.4 Q11.3 4.4 16.5 4.7 Q20.7 5 20 9 Q19.2 13.1 16.5 15.5 Q13.9 18 10.5 16.5 Q7.4 14.8 8.9 8.4 Z"),
        objectShape(Gold, "M9.6 15.5 Q10.1 12.1 14.8 11.7 Q18.9 11.6 19.9 15.1 Q20.3 18.8 16.2 19.9 Q12 21.1 9.6 15.5 Z"),
        detail("M10.7 10.3 Q12.2 7.7 15.9 6.7 M12.4 17.1 Q14.4 18.3 17.4 16.4 M5.8 10.5 Q5.9 13.1 8.3 13.9", .9f),
    ),
    "蜜饯" to sweetSnack(
        "preserved_fruit",
        objectShape(Orange, "M6.4 8.3 H17.6 Q19.7 9.1 19.7 11.4 V18.2 Q19.7 20.7 17.4 20.7 H6.6 Q4.3 20.7 4.3 18.2 V11.4 Q4.3 9.1 6.4 8.3 Z"),
        objectShape(Pink, "M6.4 4.7 H17.6 Q18.5 4.7 18.5 5.7 V8.6 H5.5 V5.7 Q5.5 4.7 6.4 4.7 Z"),
        objectShape(Cream, "M6.2 11.4 H17.8 V17.9 H6.2 Z"),
        colorShape(Berry, "M8.6 14.3 Q8.6 12.5 10.5 12.5 Q12.3 12.5 12.3 14.4 Q12.3 16.2 10.4 16.2 Q8.6 16.2 8.6 14.3 Z M12.1 15 Q12.1 13.3 13.9 13.3 Q15.7 13.3 15.7 15 Q15.7 16.8 13.9 16.8 Q12.1 16.8 12.1 15 Z"),
        detail("M8.1 5.9 V7.4 M12 5.9 V7.4 M15.9 5.9 V7.4", .85f),
    ),
    "山楂片" to sweetSnack(
        "hawthorn_slices",
        objectShape(Berry, "M4.4 10.7 Q4.6 7.3 8.8 6.7 Q13.1 6.1 14.9 8.5 Q16.1 10 15 13.6 Q13.9 16.6 9 16.8 Q4.1 16.9 4.4 10.7 Z"),
        objectShape(Coral, "M4.3 10.6 Q4.4 7.4 8.8 6.7 Q13.3 6 15 8.5 Q16.1 11.2 12.3 12.7 Q8.5 14.1 5.7 12.6 Q4.3 11.9 4.3 10.6 Z"),
        objectShape(Berry, "M10.6 14.8 Q12.2 11.2 16.1 11 Q19.8 10.8 21.1 14.3 Q22 17.7 18.5 19.1 Q14.5 20.7 11.8 18.6 Q10 17.2 10.6 14.8 Z"),
        colorShape(Pink, "M11.7 14.5 Q13.5 11.9 16.6 12 Q19.1 12 20.1 14.3 Q20.2 16.7 17.3 17.7 Q14.4 18.8 12.3 17 Q11.4 16.4 11.7 14.5 Z"),
        detail("M7.2 10 L8.4 9.9 M9.5 8.3 L10.4 8.2 M13.8 15.6 L14.7 15.4 M16.8 13.7 L17.8 13.8 M16 16.8 H16.6", .86f),
    ),
    "果蔬脆" to sweetSnack(
        "produce_crisps",
        objectShape(Orange, "M3.3 6.4 Q6.3 4 10.4 6.3 Q12.8 8.4 11.3 12.1 Q8.3 14.9 4.3 13.2 Q1.8 11.2 3.3 6.4 Z"),
        colorShape(Gold, "M4.5 7.4 Q7.3 5.8 10 7.3 Q11 9.9 9.8 11.3 Q7.2 12.6 4.8 11.9 Q3.6 10 4.5 7.4 Z"),
        objectShape(Violet, "M8.3 15.5 L11.6 12.3 L16.1 13.5 L16.9 17.6 L13.8 21 L9.6 19.7 Z"),
        colorShape(Cream, "M10.1 15.5 L12 13.7 L14.8 14.6 L15.4 17.3 L13.3 19.4 L10.8 18.5 Z"),
        objectShape(Green, "M16.9 4 L21.1 6.4 L21 10.7 L17.5 13.2 L13.7 11.1 L13.3 7.1 Z"),
        colorShape(Mint, "M17 6 L19.5 7.5 L19.4 9.9 L17.5 11.3 L15.2 10.1 L14.9 7.8 Z"),
        detail("M16.6 8.4 H17.1 M18 9.2 H18.4 M6.1 8.6 Q7.9 7.6 9 9 M12.2 16.7 H13.2", .82f),
    ),
    "果冻" to sweetSnack(
        "jelly_cup",
        objectShape(Pink, "M4.1 9 H19.9 L18.3 18.2 Q18 19.7 16.1 19.7 H7.9 Q6 19.7 5.7 18.2 Z"),
        colorShape(Berry, "M5.3 12.8 Q12 14 18.7 12.8 L17.7 18 Q17.4 18.9 16.1 18.9 H7.9 Q6.6 18.9 6.3 18 Z"),
        objectShape(Blue, "M3.4 8.7 Q3.4 6.1 11.9 5.9 L19.7 5.5 L22 7.7 L20.7 9.6 Q15.5 11.6 8 10.6 Q3.4 10.1 3.4 8.7 Z"),
        colorShape(Cream, "M7.3 8.5 Q13.5 7 18.7 7.4 L18.4 8.2 Q12.4 9.6 7.3 8.5 Z M8.2 13.7 Q10.8 14 10.5 16.6 Q8.5 18 8.2 13.7 Z"),
        detail("M14 15.4 H14.5 M16.2 16.8 H16.7", .9f),
    ),
    "软糖" to sweetSnack(
        "gummy_bear",
        objectShape(Gold, "M16.7 4.7 Q17.9 4.1 18.8 5.3 Q19.9 5.3 20.5 6.4 Q21.1 7.7 20 8.5 Q19.5 10.6 17.8 11.1 Q15.8 11.5 14.6 9.5 Q13.3 9.1 13.7 7.6 Q14.1 6.5 15.3 6.4 Q15.4 5.1 16.7 4.7 Z"),
        objectShape(Coral, "M6.8 6.3 Q8.7 5.6 9.8 7.9 Q12.1 7.8 13.1 9.9 Q14 11.6 12.8 13.2 Q15.1 13.2 15.4 15.2 Q15.3 16.8 13.2 16.6 L13.7 18.7 Q13.9 20.7 11.9 20.7 Q10.3 20.8 9.7 19.2 Q9.1 20.8 7.4 20.7 Q5.5 20.7 5.8 18.8 L6.2 16.6 Q4.2 17 4.1 15.2 Q4.2 13.4 6.3 13.2 Q5.2 11.2 6.7 9.2 Q5.3 8.5 5.8 7.3 Q6.1 6.6 6.8 6.3 Z"),
        colorShape(Pink, "M7.3 15.6 Q7.9 13.7 10.6 14.5 Q12.3 15.2 11.9 17.2 Q11 18.6 8.6 18.2 Q7.4 17.5 7.3 15.6 Z"),
        detail("M8.7 11 H9 M11.1 11 H11.4 M9.6 12.5 Q10.1 13 10.6 12.4", .9f),
    ),
    "棉花糖" to sweetSnack(
        "marshmallows",
        objectShape(Violet, "M13.5 6.2 Q15.7 3.5 19.3 5.2 Q21.6 6.3 21 8.7 L19.8 12.6 Q19.1 15 15.8 14.3 Q12.5 13.6 12.6 11 Z"),
        objectShape(Pink, "M13.5 6.2 Q14.5 4 17.4 4.5 Q20.3 5 21 7 Q21.2 9 18.2 9.2 Q14.8 9.5 13.5 6.2 Z"),
        objectShape(Pink, "M3.8 12 Q4.1 9.5 8.8 9 Q13.7 8.7 14.6 11.4 L15 16 Q15.1 18.9 9.5 19.6 Q4.2 20.1 3.8 17.2 Z"),
        objectShape(Cream, "M3.8 12 Q4 9.7 8.7 9.1 Q13.3 8.6 14.6 11.4 Q14.6 13.7 9.6 14.4 Q4.5 15 3.8 12 Z"),
        detail("M5.5 16.2 Q6.7 17.5 8.4 17.4 M16.5 6.1 Q17.9 5.7 19 6.9", .86f),
    ),
    "布丁" to sweetSnack(
        "caramel_pudding",
        objectShape(Blue, "M2.7 17 Q3.2 14.9 12 14.7 Q20.8 14.8 21.3 17 Q21 20.5 12 20.8 Q3 20.5 2.7 17 Z"),
        objectShape(Gold, "M7.1 8.1 Q12 6.1 16.9 8.1 L18.8 16 Q18.7 18.1 12 18.3 Q5.3 18.1 5.2 16 Z"),
        objectShape(Cocoa, "M7.1 8.1 Q7.8 5.4 12 5.2 Q16.2 5.4 16.9 8.1 L17.5 10.5 Q16.6 11.3 15.6 11.1 L14.8 13.3 L13.8 13.6 L13.3 11.2 L11.5 11.2 L10.8 12.6 L9.8 12.5 L9.4 10.9 Q7.1 10.9 6.6 10.1 Z"),
        colorShape(Cream, "M7.6 12.5 Q8.4 13.3 9.1 13.4 L8.7 16.2 H7.1 Z"),
        detail("M9.2 7.6 Q11.1 6.8 13.4 7.1 M12.2 15.1 V16.2 M15.8 14.3 L16.2 15.9", .88f),
    ),
    "零食礼包" to sweetSnack(
        "snack_assortment",
        edge("M8.4 7.7 V6.6 Q8.4 3 11.5 3 Q14.7 3 14.7 6.6 V7.7", 1.4f),
        objectShape(Gold, "M4.3 8.4 L16.4 7.7 L17.6 19.1 Q16.8 20.1 5.1 20.3 Z"),
        colorShape(Orange, "M14.4 8.4 L16.4 8.3 L17 18.9 L14.7 19.5 Z"),
        objectShape(Pink, "M16 12.6 L20.5 11.7 L21.4 20.1 L16.9 21.1 Z"),
        objectShape(Mint, "M7.1 12.3 L9.3 13.4 L11.6 12.4 L11.4 14.7 L10.6 15.2 L11.1 17.4 L9.1 16.7 L7.3 17.5 L7.5 15.3 L5.7 13.9 Z"),
        detail("M18.1 14.1 L19.4 13.8 M18.5 16 L19.7 15.7", .88f),
    ),
)

internal val sweetSnackIllustrationKinds: Map<String, String> = sweetSnacks.mapValues { (_, snack) -> snack.kind }

internal val sweetSnackIllustrations: Map<String, List<IllustratedMarkerLayer>> =
    sweetSnacks.values.associate { it.kind to it.layers }
