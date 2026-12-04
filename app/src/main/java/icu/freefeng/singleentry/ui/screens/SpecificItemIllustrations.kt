package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.graphics.Color

private val Cream = Color(0xFFFFF2D6)
private val Steel = Color(0xFFD6E1E0)
private val Slate = Color(0xFF637982)
private val Blue = Color(0xFF91B7D6)
private val Aqua = Color(0xFFC2DFE8)
private val Mint = Color(0xFFB6DBC7)
private val Leaf = Color(0xFF75A68B)
private val Lilac = Color(0xFFCEB8DF)
private val Violet = Color(0xFF9F87B9)
private val Rose = Color(0xFFF0AEAB)
private val Coral = Color(0xFFE08072)
private val Pepper = Color(0xFFBC5855)
private val Sand = Color(0xFFE4BA91)
private val Wood = Color(0xFFBA805F)
private val Amber = Color(0xFFF0BD66)

private data class SpecificItem(
    val group: String,
    val label: String,
    val kind: String,
    val illustration: List<IllustratedMarkerLayer>
)

private fun specific(group: String, label: String, kind: String, vararg layers: IllustratedMarkerLayer) =
    SpecificItem(group, label, "specific_$kind", layers.toList())

private val specificItems = listOf(
    specific(
        "appliances", "吹风机", "hair_dryer",
        edge("M13.4 18.9 V20.2 Q13.5 22.2 17 21.3 L20.8 20.1", 1.25f),
        objectShape(Violet, "M12 11.1 H16.6 L15 18.8 H11.8 Z"),
        objectShape(Slate, "M2.7 6.4 L8.6 5.9 L9.6 11.1 L2.7 10.6 Z"),
        objectShape(Rose, "M8.1 5.6 L16.9 4.1 Q21.1 4.1 21.4 8.8 Q21.3 13.1 17.4 13.3 L8.1 11.5 Z"),
        colorShape(Coral, "M17.3 5 Q20.3 5.3 20.6 8.8 Q20.4 11.9 17.8 12 L16.7 11.8 V5.2 Z"),
        detail("M18.5 6.2 V10.8 M13.2 15 H14.4 M5.1 8.4 H7.3"),
    ),
    specific(
        "appliances", "热水壶", "electric_kettle",
        edge("M16.7 7.1 H19.4 Q21.5 7.1 21.5 9.2 L20.9 13.8 Q20.7 15.4 18.1 15.9", 1.65f),
        objectShape(Aqua, "M6.2 9 L2.5 7.4 L3.4 10.4 L5.5 11.9 Z"),
        objectShape(Blue, "M8.6 6.8 H14.8 Q16.2 7.2 17 10.4 L18.4 15.4 Q18.9 18.3 16.3 19.2 H7.7 Q4.2 19.2 4.8 15.7 L6.5 9.9 Q7 7.7 8.6 6.8 Z"),
        objectShape(Steel, "M8.2 5.2 H15.1 V7.3 H8.2 Z M6.2 19.1 H17.2 L18.1 21 H5.3 Z"),
        colorShape(Cream, "M9.5 10.3 H12 L12.9 16.1 H8.6 Z"),
        detail("M10 12 H11.4 M9.6 14.3 H11.8 M15.1 17.1 H16.2"),
    ),
    specific(
        "appliances", "床上桌", "bed_desk",
        objectShape(Wood, "M5.5 12.3 H7.4 L5 20.5 H3.5 Z M16.6 12.3 H18.5 L20.5 20.5 H18.9 Z"),
        objectShape(Sand, "M5.2 8.8 H18.8 L21.5 12.7 H2.5 Z"),
        objectShape(Wood, "M2.5 12.7 H21.5 V14.6 H2.5 Z"),
        objectShape(Aqua, "M9.3 6 L16.7 5 L17.3 9.6 H10 Z"),
        objectShape(Steel, "M10 9.6 H17.3 L15.8 11 H8.4 Z"),
        detail("M5.6 16.2 H18.5 M11.5 7.5 L15.5 6.9"),
    ),
    specific(
        "fashion", "内衣", "bra",
        edge("M6.7 10.1 L5.8 4.2 Q5.8 3.2 7.3 3.4 L9 8.6 M17.3 10.1 L18.2 4.2 Q18.2 3.2 16.7 3.4 L15 8.6", 1.4f),
        objectShape(Rose, "M3 12.2 H6.3 Q7 8.5 9.3 8.8 Q11.2 9.2 12 12 Q12.9 9.2 14.7 8.8 Q17 8.5 17.7 12.2 H21 L20.4 16.8 L17.9 16.8 Q15.8 19.7 12 17.1 Q8.2 19.7 6.1 16.8 L3.6 16.8 Z"),
        colorShape(Cream, "M6.7 12.5 Q7.1 10.1 9 10.2 Q10.6 10.4 11.4 13.8 Q9.1 15 6.7 14 Z M17.3 12.5 Q16.9 10.1 15 10.2 Q13.4 10.4 12.6 13.8 Q14.9 15 17.3 14 Z"),
        detail("M6.1 15.7 Q9.4 17.8 12 15.4 Q14.6 17.8 17.9 15.7 M12 12.7 V14.3"),
    ),
    specific(
        "fashion", "鞋带", "shoelaces",
        objectShape(Blue, "M11.6 12.2 Q6.8 11.4 4.7 7.8 Q2.9 4.9 5.3 4.1 Q8.8 3.5 12 10.8 Q15.2 3.5 18.7 4.1 Q21.1 4.9 19.3 7.8 Q17.2 11.4 12.4 12.2 Z M5.7 6.4 Q7 9.1 10 10.2 Q7.7 5.6 5.7 6.4 Z M18.3 6.4 Q16.3 5.6 14 10.2 Q17 9.1 18.3 6.4 Z"),
        objectShape(Blue, "M11 11.4 L13 12.1 Q10.7 16.9 6.6 19.8 L5 18.1 Q9.1 15 11 11.4 Z M12.3 11.5 L13.6 10.7 Q15.2 15 19.2 17.6 L17.8 19.3 Q13.9 16.5 12.3 11.5 Z"),
        objectShape(Steel, "M5 17.9 L6.8 19.6 L5.1 21.2 L3.8 19.5 Z M17.7 19.1 L19.1 17.5 L20.7 18.8 L19.3 20.4 Z"),
        objectShape(Aqua, "M10.7 10.7 H13.4 V13 H10.7 Z"),
    ),
    specific(
        "fashion", "鞋垫", "insoles",
        objectShape(Lilac, "M16.1 4 Q20.6 3.3 21 8 Q21.1 11.2 18.6 13.5 Q17.4 14.9 17.3 17.4 Q17.1 20.1 14.3 20.3 Q11.6 20.3 11.6 17.8 Q11.5 14.7 13.3 12 Q14.5 10.3 13.8 8.4 Q13 5.5 16.1 4 Z"),
        objectShape(Sand, "M6.2 4.6 Q10.1 3.4 11.2 7.6 Q11.4 9.6 10.2 12 L10.3 17.9 Q10.2 20.9 7 21 Q4.2 20.9 4.1 18.1 L4.5 14.5 Q4.8 12.6 3.4 10 Q1.9 6.3 6.2 4.6 Z"),
        colorShape(Cream, "M6.1 5.8 Q9.8 4.8 9.9 8.6 Q9.3 10.7 8.7 11.3 Q6.1 9.9 4.7 10.6 Q3.1 7.3 6.1 5.8 Z"),
        detail("M6.7 8.2 H7.1 M8.2 9.6 H8.6 M6.4 15.4 V18.8 M16.6 7.1 H17 M18.7 8.7 H19.1 M14.5 16 L14.3 18.4"),
    ),
    specific(
        "fashion", "秋衣", "thermal_top",
        objectShape(Mint, "M8.4 4.3 Q12 6.8 15.6 4.3 L18.9 6.2 L21.8 17.7 L18.3 18.7 L16.8 12.9 L16.8 21 H7.2 V12.9 L5.7 18.7 L2.2 17.7 L5.1 6.2 Z"),
        objectShape(Cream, "M8.7 4.6 Q12 6.8 15.3 4.6 L14.8 6.7 Q12 8.8 9.2 6.7 Z"),
        colorShape(Leaf, "M3.2 15.8 L6 16.4 L5.5 17.9 L2.9 17.3 Z M18 16.4 L20.8 15.8 L21.1 17.3 L18.5 17.9 Z M7.9 19.2 H16.1 V20.3 H7.9 Z"),
        detail("M10 9.5 V17.8 M12 9.8 V17.8 M14 9.5 V17.8", 0.8f),
    ),
    specific(
        "fashion", "帆布包", "canvas_tote",
        edge("M8.2 10.2 V6.3 Q8.2 2.9 12 2.9 Q15.8 2.9 15.8 6.3 V10.2 M10.2 9.5 V6.5 Q10.2 4.9 12 4.9 Q13.8 4.9 13.8 6.5 V9.5", 1.25f),
        objectShape(Cream, "M4.9 9.4 H19.1 L18.4 19.6 Q18.3 21 16.8 21 H7.2 Q5.7 21 5.6 19.6 Z"),
        colorShape(Sand, "M5.9 17.7 Q12 18.8 18.1 17.7 L18 19.6 Q17.9 20.2 16.9 20.2 H7.1 Q6.1 20.2 6 19.6 Z"),
        objectShape(Blue, "M9.1 12.8 H14.9 V15.9 L12 17 L9.1 15.9 Z"),
        detail("M7.4 11 V15.1 M16.7 11 V15.1 M10.4 14.3 H13.5"),
    ),
    specific(
        "home_daily", "湿厕纸", "moist_toilet_tissue",
        objectShape(Lilac, "M3.1 11.3 L6.3 8.2 H18.3 L21.2 11.3 L20.2 18.2 Q12 20.3 4.1 18.2 Z"),
        objectShape(Aqua, "M3.1 11.3 L6.3 8.2 H18.3 L21.2 11.3 L19.5 13 H4.9 Z"),
        objectShape(Cream, "M8.2 10.6 Q8.2 7.2 10.8 6.8 Q12.5 6.4 13.6 4.5 L15.4 9.4 Q12.1 11 8.2 10.6 Z"),
        colorShape(Blue, "M12 13.5 Q14.1 15.2 14.1 16.3 Q14.1 17.8 12 17.8 Q9.9 17.8 9.9 16.3 Q9.9 15.2 12 13.5 Z"),
        detail("M5.3 15.3 L7 15.5 M17 15.5 L18.7 15.3"),
    ),
    specific(
        "home_daily", "钥匙扣", "keychain",
        objectShape(Steel, "M8.3 7.1 A4.15 4.15 0 1 1 16.6 7.1 A4.15 4.15 0 1 1 8.3 7.1 Z M10.4 7.1 A2.05 2.05 0 1 0 14.5 7.1 A2.05 2.05 0 1 0 10.4 7.1 Z"),
        edge("M10.5 10.6 L8.9 12.3 M14.6 10.8 L16.8 12.7", 1.3f),
        objectShape(Amber, "M7.6 11.1 Q10.6 10.2 11.3 13 Q11.7 15.5 8.9 16.1 L7 19 L5.7 18.5 L4.6 20 L3 18.9 L5.8 14.7 Q5.1 12.5 7.6 11.1 Z"),
        objectShape(Mint, "M15.2 13.4 Q17 11.5 19.1 13.4 Q21.4 15.3 20.6 17.2 L17.7 20.5 Q16.7 21.4 15.7 20.2 L12.9 16.7 Z"),
        detail("M8 13.3 H8.3 M16.2 16.6 L17.3 17.6 L19 15.5", 1.25f),
    ),
    specific(
        "study", "粉笔套", "chalk_holder",
        objectShape(Cream, "M14.4 8.8 L17.8 4.3 Q19.7 3.4 21 5.9 L17.7 10.8 Z"),
        objectShape(Aqua, "M4.2 17.2 L13.3 6.7 L17.9 10.5 L9 21 Q7.4 22.2 5.4 20.7 Q3.5 19.2 4.2 17.2 Z"),
        objectShape(Blue, "M11.9 8.4 L13.6 6.5 L18 10.4 L16.2 12.4 Z"),
        colorShape(Mint, "M6.3 17 L11.1 11.5 L13.4 13.4 L8.6 18.9 Z"),
        detail("M7.2 16.1 L9.4 18 M8.5 14.6 L10.7 16.6 M9.8 13.1 L12 15"),
    ),
    specific(
        "digital", "手写板", "writing_tablet",
        objectShape(Slate, "M5 4.1 H17.7 Q19.1 4.1 19.1 5.4 V19.6 Q19.1 21 17.7 21 H5 Q3.6 21 3.6 19.6 V5.5 Q3.6 4.1 5 4.1 Z"),
        objectShape(Aqua, "M5.4 5.9 H17.3 V17.8 H5.4 Z"),
        detail("M7.3 13.4 Q9.1 10.4 10.3 11.5 Q9.5 15.6 13.6 12.8 M7.4 15.6 H12.3 M10.2 19.4 H12.8"),
        objectShape(Blue, "M14 14.8 L19.6 7.5 Q20.4 6.5 21.3 7.4 L22 8.2 L16.3 16 L13.7 17.8 Z"),
    ),
    specific(
        "meals", "麻辣拌", "mala_mix",
        objectShape(Mint, "M3.4 13.6 Q12 10 20.6 13.6 L19.8 16.2 Q17.8 19.1 12 19.5 Q6.3 19.5 4.2 16.2 Z"),
        objectShape(Cream, "M3.4 13.6 C3.4 8.4 20.6 8.4 20.6 13.6 C20.6 17.6 3.4 17.6 3.4 13.6 Z"),
        colorShape(Coral, "M5.2 13.4 Q5.5 11.3 8.9 10.8 Q10.2 9.1 13.3 10.1 Q16.7 9.5 18.7 12.7 Q20 13.9 17.6 14.9 Q12 16.6 6.3 14.8 Z"),
        colorShape(Leaf, "M5.7 11.8 L9.6 10.1 L9.1 12.6 L6.1 13.1 Z M13.7 13.3 L17.6 11.1 L18.4 12.1 L15.2 14.7 Z"),
        colorShape(Amber, "M9.1 13 L11.8 11.6 L13.8 12.5 L11.3 14.8 Z"),
        detail("M7.4 14.1 L8.5 14.4 M12.8 14.5 H13.3 M15.1 10.9 L15.8 11.1"),
    ),
    specific(
        "meals", "麻辣香锅", "mala_dry_pot",
        objectShape(Sand, "M4.3 12 L2.4 10.7 Q1.4 10 2.2 9.1 L6.8 11 Z M18.9 11.2 L21.6 9.6 Q22.8 9.6 22.1 10.9 L19.4 13.2 Z"),
        objectShape(Slate, "M4.2 11.7 H19.9 Q18.9 18.5 12.1 20 Q5.3 18.5 4.2 11.7 Z"),
        objectShape(Steel, "M4.2 11.7 C4.2 8.1 19.9 8.1 19.9 11.7 C19.9 14.4 4.2 14.4 4.2 11.7 Z"),
        colorShape(Pepper, "M6.1 11.5 Q6 9.5 8.7 9.3 Q10.7 7.9 12.7 9.1 Q16.3 8.1 18.2 10.8 Q18.9 12 16.1 12.8 Q11.2 14 6.1 11.5 Z"),
        colorShape(Amber, "M7.1 10.1 L9.1 9.2 L10.4 10.9 L8.4 12.1 Z M12.4 10.7 L14.1 9.2 L16.3 10.4 L14.7 12.5 Z"),
        colorShape(Leaf, "M10.6 9.1 L12.1 7.9 L13.4 9.2 L11.9 10.1 Z"),
        detail("M8 15.1 Q10.1 17.3 12.7 17.7 M10 6.4 Q8.7 5.2 10.4 3.7 M14.1 6.2 Q13.2 5.1 14.8 3.8"),
    ),
)

internal val specificIllustrationKinds: Map<String, Map<String, String>> =
    specificItems.groupBy(SpecificItem::group).mapValues { (_, items) ->
        items.associate { item -> item.label to item.kind }
    }

internal val specificIllustrations: Map<String, List<IllustratedMarkerLayer>> =
    specificItems.associate { item -> item.kind to item.illustration }
