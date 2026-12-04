package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.graphics.Color

private val Cream = Color(0xFFF8ECD5)
private val Amber = Color(0xFFF0BD72)
private val Tan = Color(0xFFD8AE82)
private val Wood = Color(0xFFAC765B)
private val Coral = Color(0xFFE29890)
private val Rose = Color(0xFFF0B2B7)
private val Blue = Color(0xFF9BC0DE)
private val Denim = Color(0xFF7198BC)
private val Aqua = Color(0xFFC0DFE8)
private val Mint = Color(0xFFB1D6C2)
private val Green = Color(0xFF76AF95)
private val Lilac = Color(0xFFD3BDE0)
private val Violet = Color(0xFF9D86BA)
private val Steel = Color(0xFFDCE3E3)
private val Slate = Color(0xFF78909B)

private data class IllustratedChoice(val kind: String, val layers: List<IllustratedMarkerLayer>)

private fun housing(kind: String, vararg layers: IllustratedMarkerLayer) =
    IllustratedChoice("housing_item_$kind", layers.toList())

private fun finance(kind: String, vararg layers: IllustratedMarkerLayer) =
    IllustratedChoice("finance_item_$kind", layers.toList())

private val housingChoices = mapOf(
    "房租" to housing(
        "rent",
        objectShape(Amber, "M5 9.2 H15.9 V20 H5 Z"),
        objectShape(Coral, "M2.4 9.9 L10.4 3.5 L18.2 9.9 L17 11 L10.4 5.9 L3.6 11 Z"),
        colorShape(Cream, "M9 13 H12.3 V19.3 H9 Z"),
        detail("M9 19.4 V13 H12.3 V16.2 M6.6 12.1 H7.6"),
        objectShape(Mint, "M20.5 13.3 A3 3 0 1 1 14.5 13.3 A3 3 0 1 1 20.5 13.3 Z"),
        edge("M17.5 16.4 V21 M17.5 19.3 H20.8 M17.5 21 H19.2", 1.35f),
        detail("M17.1 13.3 H17.9", 1.25f),
    ),
    "房贷" to housing(
        "mortgage",
        objectShape(Blue, "M4 3.3 H16 L19.2 6.7 V20.9 H4 Z"),
        objectShape(Cream, "M6.5 5.7 H14.9 L16.7 7.6 V18.5 H6.5 Z"),
        colorShape(Coral, "M7.7 11.1 L11.5 7.9 L15.3 11.1 L14.1 11.1 V14.3 H8.9 V11.1 Z"),
        detail("M8.5 16.1 H13.1"),
        objectShape(Amber, "M21.6 17.5 A3.8 3.8 0 1 1 14 17.5 A3.8 3.8 0 1 1 21.6 17.5 Z"),
        detail("M16.1 17.5 H19.5 M17.8 15.8 V19.3"),
    ),
    "水费" to housing(
        "water_bill",
        objectShape(Blue, "M4 7.4 H10.1 V5.5 H14.3 V7.4 H17.7 Q21.2 7.4 21.2 10.8 V12.7 H16.6 V11.3 H4 Z"),
        objectShape(Slate, "M2.4 6.7 H5 V12 H2.4 Z"),
        detail("M9.4 4.4 H15.1 M12.3 4.4 V5.5"),
        objectShape(Aqua, "M18.9 14.4 Q15.2 18.7 16.4 20.3 Q17.8 22.3 20.2 20.8 Q22.3 19.1 18.9 14.4 Z"),
        detail("M18 19.8 Q17.4 19.3 17.8 18.7", 0.85f),
    ),
    "电费" to housing(
        "electric_meter",
        objectShape(Slate, "M5.1 3.2 H18.9 Q20 3.2 20 4.3 V19.4 Q20 20.8 18.8 20.8 H5.2 Q4 20.8 4 19.4 V4.3 Q4 3.2 5.1 3.2 Z"),
        objectShape(Aqua, "M6.2 5.4 H17.8 V10.1 H6.2 Z"),
        detail("M8.1 7.8 H9.2 M11.5 7.8 H12.5 M14.8 7.8 H15.9"),
        colorShape(Amber, "M12.4 10.9 L8.4 16.1 H11.2 L10.2 19.5 L15.9 13.6 H13.1 L14.4 10.9 Z"),
        edge("M7 21 V22 M17 21 V22", 1.1f),
    ),
    "燃气费" to housing(
        "gas_bill",
        objectShape(Coral, "M12.2 2.7 Q16.9 6.8 15.8 10.1 Q17.1 9.6 17.8 7.7 Q21.5 13.3 18.1 17.2 Q15.7 20 12.1 19.8 Q7.3 20 5.7 16.3 Q3.9 12.2 8 8.5 Q7.9 11.2 9.4 11.4 Q8.9 7.6 12.2 2.7 Z"),
        colorShape(Amber, "M12.5 10.8 Q16.6 14.3 15.3 17 Q13.9 19.2 11.7 18.7 Q9.5 18.2 9.1 16.1 Q8.7 14.5 10.6 12.7 L11.2 14.3 Z"),
        objectShape(Slate, "M4.3 18.8 H19.7 L21.1 20.7 Q12 22.5 2.9 20.7 Z"),
    ),
    "暖气费" to housing(
        "heating",
        edge("M6.2 6 Q4.7 5 6 3.3 M12 6 Q10.4 5 11.8 3.3 M17.8 6 Q16.3 5 17.6 3.3", 1.1f),
        objectShape(Coral, "M4.3 8 H19.7 Q21 8 21 9.4 V17.6 Q21 19 19.7 19 H4.3 Q3 19 3 17.6 V9.4 Q3 8 4.3 8 Z"),
        colorShape(Amber, "M5.2 10 H18.8 V16.8 H5.2 Z"),
        detail("M7.7 9.6 V17.3 M12 9.6 V17.3 M16.3 9.6 V17.3 M4.7 12 H5.3 M18.8 12 H19.5", 1.2f),
        edge("M6.3 19.1 V21.2 M17.7 19.1 V21.2"),
    ),
    "物业费" to housing(
        "property_management",
        objectShape(Mint, "M3.2 6.6 H13.3 V20.6 H3.2 Z"),
        objectShape(Green, "M2.4 5.3 H14.1 V7.4 H2.4 Z"),
        detail("M5.8 10.1 H6.7 M9.7 10.1 H10.6 M5.8 13.5 H6.7 M9.7 13.5 H10.6 M6.4 20 V16.7 H9.4 V20", 1.05f),
        objectShape(Cream, "M12.7 10 H20.6 V21.2 L18.7 20.4 L16.7 21.2 L14.8 20.4 L12.7 21.2 Z"),
        detail("M14.5 13.3 H18.9 M14.5 15.8 H18.9 M14.5 18.3 H17.4"),
    ),
    "垃圾清运" to housing(
        "wheeled_bin",
        edge("M16.9 4.8 H20.5 L21.6 6.8"),
        objectShape(Green, "M5.4 8 H18.9 L17.5 19.4 H7.1 Z"),
        colorShape(Mint, "M7 9.7 H11.2 L11.7 18 H8.4 Z"),
        objectShape(Mint, "M4.3 5.5 H19.2 L20 8.4 H3.5 Z"),
        detail("M9.9 11.3 L10.7 16.9 M14.1 11.3 L13.5 16.9"),
        objectShape(Slate, "M17.3 20 A2.2 2.2 0 1 1 21.7 20 A2.2 2.2 0 1 1 17.3 20 Z"),
    ),
    "换锁" to housing(
        "replace_lock",
        objectShape(Tan, "M3.4 3.3 H16.1 V21 H3.4 Z"),
        colorShape(Wood, "M5.2 5.3 H13.9 V19.2 H5.2 Z"),
        objectShape(Steel, "M9.2 7.7 H13.8 V16.4 H9.2 Z"),
        detail("M10.9 11.5 H12.3 M11.6 11.5 V13.5"),
        objectShape(Amber, "M13.8 17.3 L18.8 9.8 Q17 7.5 18.9 5.5 L19.2 7.8 L20.8 8.2 L22 6.6 Q22.3 9 20.7 10.3 L15.9 18.8 Q14.2 19.9 13.8 17.3 Z"),
    ),
    "修水管" to housing(
        "pipe_repair",
        objectShape(Blue, "M3.4 4 H10.7 V13 Q10.7 14.5 12.2 14.5 H20.9 V20.8 H11.5 Q4.2 20.8 4.2 13.7 V4 Z"),
        objectShape(Steel, "M2.7 3.4 H11.5 V6.8 H2.7 Z M18.5 13.8 H21.5 V21.5 H18.5 Z"),
        colorShape(Tan, "M7.5 11.7 L13.2 14.5 L10.4 20.1 Q7.5 19.7 5.7 17.1 Z"),
        detail("M7.6 13.5 L11.7 15.5 M6.8 15.5 L10.7 17.5 M6 17.2 L9.6 19.2"),
    ),
    "灯具维修" to housing(
        "light_repair",
        edge("M11.5 2.5 V5.8 M7.6 3.8 H15.6"),
        objectShape(Blue, "M8.8 5.4 H14.2 L19 12.4 H4.0 Z"),
        objectShape(Amber, "M8.8 12.4 H14.4 Q13.9 16.2 11.7 16.2 Q9.4 16.2 8.8 12.4 Z"),
        edge("M7.6 14.9 L6.1 16.1 M11.2 17.0 V18.7", 1.05f),
        objectShape(Coral, "M15 19.2 L16.8 16.5 L19.3 18 L17.4 21.4 Q16.7 22 15 21.2 Q14.3 20.7 15 19.2 Z"),
        objectShape(Steel, "M17.1 16.6 L19.9 12.7 L21.1 13.5 L18.4 17.5 Z"),
    ),
    "疏通" to housing(
        "plunger",
        objectShape(Tan, "M12.7 3.3 Q13.8 2.3 15.4 3.2 Q16.7 3.9 16.1 5.2 L12.7 14.4 L9.3 13.2 Z"),
        objectShape(Coral, "M5 18.6 Q5.3 13 10.8 12.7 Q15.9 12.5 17.1 17.4 L18.8 18.6 H5 Z"),
        objectShape(Rose, "M4.6 18 H18.9 Q21.4 18 21.4 19.7 Q21.4 21.3 18.9 21.3 H4.7 Q2.5 21.3 2.5 19.7 Q2.5 18.2 4.6 18 Z"),
        detail("M11.9 8 L13.7 4.2 M7.8 17.9 Q7.9 15.3 10 14.8"),
    ),
    "开锁" to housing(
        "unlock",
        edge("M7.0 11.9 V8.6 Q7.0 4.1 11.3 4.1 Q15.0 4.1 15.6 7.5", 1.9f),
        objectShape(Amber, "M5.1 11.2 H15.6 Q17.1 11.2 17.1 12.7 V19.1 Q17.1 20.5 15.6 20.5 H5.1 Q3.6 20.5 3.6 19.1 V12.7 Q3.6 11.2 5.1 11.2 Z"),
        colorShape(Slate, "M10.3 13.5 A1.5 1.5 0 0 1 11.1 16.2 V18.2 H9.5 V16.2 A1.5 1.5 0 0 1 10.3 13.5 Z"),
        objectShape(Blue, "M18.9 3.6 A2.7 2.7 0 1 1 18.9 9 A2.7 2.7 0 1 1 18.9 3.6 Z"),
        edge("M18.9 9.1 V14.6 H21.3 M18.9 12.1 H20.5", 1.25f),
        detail("M18.5 6.3 H19.3", 1.15f),
    ),
    "窗帘" to housing(
        "curtains",
        edge("M2.4 4.6 H21.6"),
        objectShape(Lilac, "M4.1 5.1 H11.5 Q10.3 10.1 8.6 12.7 Q6.9 15.9 7.9 20.6 H3.8 Q4.7 17 3.9 14.1 Q3.1 10.4 4.1 5.1 Z"),
        objectShape(Lilac, "M19.9 5.1 H12.5 Q13.7 10.1 15.4 12.7 Q17.1 15.9 16.1 20.6 H20.2 Q19.3 17 20.1 14.1 Q20.9 10.4 19.9 5.1 Z"),
        colorShape(Amber, "M3.5 12.6 L9 12.3 L8.4 14.1 H3.8 Z M20.5 12.6 L15 12.3 L15.6 14.1 H20.2 Z"),
        detail("M6.2 6.8 Q6 9.1 6.6 11 M17.8 6.8 Q18 9.1 17.4 11"),
    ),
    "窗纱" to housing(
        "window_screen",
        objectShape(Slate, "M4.1 3.2 H19.9 V20.8 H4.1 Z"),
        objectShape(Aqua, "M6.4 5.5 H17.6 V18.5 H6.4 Z"),
        detail("M9.1 6 V18 M12 6 V18 M14.9 6 V18 M6.7 8.8 H17.3 M6.7 12 H17.3 M6.7 15.2 H17.3", 0.65f),
        objectShape(Mint, "M17.4 10.3 H20.6 V13.9 H17.4 Z"),
    ),
    "地毯" to housing(
        "rolled_rug",
        objectShape(Coral, "M3.7 7.1 H17.6 Q19.9 7.1 19.9 10 L20.8 17.7 H4.8 Z"),
        colorShape(Amber, "M5.5 8.6 H16.1 L16.5 16.2 H6.4 Z"),
        colorShape(Rose, "M7 12.8 L10.2 10.2 L13.4 12.8 L10.2 15.4 Z"),
        objectShape(Tan, "M16.9 6.2 Q20.8 5.5 20.8 9.4 V16.9 Q17 18 16.9 14.4 Z"),
        detail("M18.3 9.2 Q19.5 8.1 19.5 10.6 V14.8 M6.2 18.2 V20.1 M9.5 18.1 V20.1 M12.8 18.1 V20.1 M16.1 18.1 V20.1", 0.9f),
    ),
    "门禁卡" to housing(
        "access_card",
        objectShape(Blue, "M3.7 7.7 L17.2 4.2 Q19 3.7 19.5 5.5 L21.4 12.7 Q21.9 14.5 20.1 14.9 L6.5 18.5 Q4.7 19 4.2 17.2 L2.3 10 Q1.8 8.2 3.7 7.7 Z"),
        objectShape(Amber, "M5.8 10.7 L9.6 9.7 L10.4 12.7 L6.5 13.7 Z"),
        detail("M12.5 9.4 Q14.8 10.1 14.5 12.6 M14.4 7.7 Q17.4 9 17.1 12.8", 0.95f),
        edge("M8.1 20.2 H19.9", 1f),
    ),
    "其他居住" to housing(
        "home_mailbox",
        objectShape(Lilac, "M4.5 10.2 Q4.5 6 8.2 6 H16.7 Q20.6 6 20.6 10.2 V16.8 H4.5 Z"),
        objectShape(Steel, "M4.1 10.5 Q4.1 6.1 8.1 6.1 Q12 6.1 12 10.5 V16.8 H4.1 Z"),
        objectShape(Rose, "M8 15.7 H10.8 V21.9 H8 Z"),
        colorShape(Amber, "M15.1 3.8 H20 V7 H15.1 Z"),
        detail("M15.1 3.8 V11.1 M6.5 10.6 H9.4 M7 12.8 H9"),
    ),
    "租房押金" to housing(
        "rental_deposit",
        objectShape(Green, "M3.5 13.4 H19.3 L21 15.6 L19.3 19.6 H3.5 Z"),
        objectShape(Mint, "M2.6 11.4 L16.6 8.9 L20.1 14.5 L5.5 17.2 Z"),
        colorShape(Cream, "M6.7 12.8 L11.3 12 L13 14.4 L8.1 15.2 Z"),
        objectShape(Amber, "M13 5.7 A3.1 3.1 0 1 1 6.8 5.7 A3.1 3.1 0 1 1 13 5.7 Z"),
        edge("M12.9 5.8 H20.8 M18.3 5.8 V8.3 M20.8 5.8 V7.5", 1.45f),
        detail("M9.3 5.7 H10.5 M4.9 18 H16.8", 1.1f),
    ),
    "家政保洁" to housing(
        "home_cleaning",
        objectShape(Blue, "M3.5 11.2 H15.7 L14 20.5 H5.2 Z"),
        objectShape(Aqua, "M2.8 10.2 H16.4 V12.9 H2.8 Z"),
        edge("M5 10.2 V8.7 Q5 6.1 9.6 6.1 Q14.2 6.1 14.2 8.7 V10.2", 1.15f),
        objectShape(Coral, "M15.8 6.3 H19.1 V9.4 L21.2 11 V20.6 H15.4 V10.7 L15.8 9.4 Z"),
        objectShape(Amber, "M15.1 4 H21.4 V6.7 H15.1 Z"),
        detail("M6.4 15.5 L7 18.6 M17.1 14.5 H19.4 M11.4 4.7 V6.8 M10.3 5.8 H12.5", 0.95f),
    ),
)

private val housingGroup = listOf(
    objectShape(Blue, "M10.5 7 H20.4 V20.6 H10.5 Z"),
    objectShape(Denim, "M9.7 5.5 H21.2 V8.2 H9.7 Z"),
    detail("M15 10.6 H15.9 M17.8 10.6 H18.7 M15 13.8 H15.9 M17.8 13.8 H18.7 M17.8 16.9 H18.7", 1.05f),
    objectShape(Tan, "M4.2 12.4 H13.7 V20.6 H4.2 Z"),
    objectShape(Coral, "M2.2 12.7 L8.9 7 L15.6 12.7 L14.2 14 L8.9 9.3 L3.6 14 Z"),
    objectShape(Cream, "M7.5 15.3 H10.6 V20.6 H7.5 Z"),
    detail("M4 20.6 H21.5"),
)

private val financeChoices = mapOf(
    "保险费" to finance(
        "premium",
        objectShape(Blue, "M4 3.2 H15.4 L18.8 6.5 V21 H4 Z"),
        objectShape(Cream, "M6.1 5.4 H14.6 L16.6 7.3 V18.7 H6.1 Z"),
        detail("M8.3 8.5 H12.8 M8.3 11.2 H11 M8.3 13.9 H10"),
        objectShape(Mint, "M16.1 11 L21 12.7 V16 Q20.9 19.8 16.1 21.5 Q11.4 19.8 11.2 16 V12.7 Z"),
        detail("M13.8 16 L15.4 17.6 L18.7 14.3", 1.15f),
    ),
    "车险" to finance(
        "car_insurance",
        objectShape(Blue, "M3.4 12.8 L5.7 8 Q6.1 6.9 7.7 6.9 H14.7 Q16.1 6.9 16.7 8 L19.3 12.8 V17.5 H3.4 Z"),
        objectShape(Aqua, "M6.8 8.9 H14.3 L15.7 12.2 H5.5 Z"),
        objectShape(Slate, "M4.1 17 H7.4 V20 H4.1 Z M15.4 17 H18.6 V20 H15.4 Z"),
        detail("M5.2 14.8 H7.4 M9.1 15.9 H13"),
        objectShape(Amber, "M17.8 3.2 L21.8 4.5 V7 Q21.8 10.3 17.8 11.7 Q13.8 10.3 13.8 7 V4.5 Z"),
        detail("M16.3 7.1 L17.3 8.1 L19.2 6.0"),
    ),
    "寿险" to finance(
        "life_insurance",
        objectShape(Lilac, "M3 11.6 Q4.5 4.6 12 4.4 Q19.5 4.6 21 11.6 Q18.5 10 16.4 12 Q14.2 10 12 12 Q9.8 10 7.6 12 Q5.5 10 3 11.6 Z"),
        edge("M12 2.9 V4.5 M12 11.8 V19.4 Q12 21.2 14 21.2"),
        detail("M7.6 11.8 Q8.1 6.4 12 4.6 Q15.8 6.4 16.4 11.8"),
        objectShape(Rose, "M7.1 20.6 Q2.1 17.3 4.5 15.5 Q5.9 14.5 7.1 16.2 Q8.4 14.5 9.8 15.5 Q12 17.5 7.1 20.6 Z"),
        objectShape(Mint, "M16.6 16.6 A2.0 2.0 0 1 1 20.6 16.6 A2.0 2.0 0 1 1 16.6 16.6 Z"),
    ),
    "医疗险" to finance(
        "medical_insurance",
        objectShape(Cream, "M2.7 9.6 H15.1 V19.7 H2.7 Z"),
        objectShape(Steel, "M4.5 7.4 H10.8 V10.3 H4.5 Z"),
        detail("M4.8 13 H10.1 M4.8 16.2 H8.1"),
        objectShape(Blue, "M16 3.3 L21.3 5.2 V11.6 Q21.3 15.9 16 18.2 Q10.7 15.9 10.7 11.6 V5.2 Z"),
        colorShape(Rose, "M14.6 6.8 H17.4 V9.1 H19.6 V11.8 H17.4 V14.1 H14.6 V11.8 H12.4 V9.1 H14.6 Z"),
    ),
    "意外险" to finance(
        "accident_insurance",
        objectShape(Amber, "M3.7 13.9 Q4 7.2 10.5 6.4 Q16.8 6.7 17.6 13.3 L20 14.4 V16.8 H2.9 V14.7 Z"),
        colorShape(Tan, "M8.8 7 Q7.5 10.2 8.7 13.3 H11.9 Q11.1 9.5 12.1 6.8 Z"),
        detail("M5.4 13.9 H16.3 M10.3 8.5 V12.1"),
        objectShape(Mint, "M17.1 9.4 L21.3 11 V15.2 Q21.1 18.3 17.1 20.6 Q12.9 18.3 12.9 15.2 V11 Z"),
        detail("M17.1 12.5 V15.2 M17.1 17.2 V17.4", 1.2f),
    ),
    "股票" to finance(
        "stocks",
        objectShape(Slate, "M3.2 4.1 H20.8 V18.5 H3.2 Z"),
        colorShape(Aqua, "M5 5.9 H19 V16.7 H5 Z"),
        detail("M6.6 6.8 V15.6 M10.1 7.6 V13.9 M13.8 6.5 V14.1 M17.4 6.4 V11.9", 0.8f),
        colorShape(Green, "M5.6 10.8 H7.6 V14.7 H5.6 Z M12.8 8.5 H14.8 V12.9 H12.8 Z M16.4 7.1 H18.4 V10.3 H16.4 Z"),
        colorShape(Coral, "M9.1 9 H11.1 V12.1 H9.1 Z"),
        edge("M8.1 21 H15.9 M12 18.4 V21", 1.3f),
    ),
    "基金" to finance(
        "fund",
        objectShape(Lilac, "M3.5 3.8 H17.4 L20.2 6.5 V21 H3.5 Z"),
        colorShape(Cream, "M5.5 5.4 H16.6 L18.2 7.1 V19.3 H5.5 Z"),
        objectShape(Mint, "M15.6 11.9 A4.7 4.7 0 1 1 6.2 11.9 A4.7 4.7 0 1 1 15.6 11.9 Z"),
        objectShape(Amber, "M10.9 7.2 Q15.6 7.2 15.6 11.9 H10.9 Z"),
        colorShape(Lilac, "M10.9 11.9 L7.9 15.5 Q6.2 14.3 6.2 11.9 Z"),
        detail("M7.3 18.1 H16.3 M17.4 9.1 V16.2"),
    ),
    "虚拟货币" to finance(
        "digital_currency",
        objectShape(Amber, "M12 2.6 L18.8 5.9 L21.4 12 L18.4 18.8 L12 21.6 L5.4 18.8 L2.6 12 L5.6 6 Z"),
        objectShape(Tan, "M12 5.1 L16.9 7.4 L18.5 12 L16.3 16.7 L12 18.8 L7.6 16.7 L5.5 12 L7.6 7.4 Z"),
        detail("M8.2 11.6 L10 9.8 H13.1 L15.5 7.9 M8.7 15.8 L10.8 13.6 H14 L16.7 11.1", 1.1f),
        colorShape(Cream, "M9.3 9.8 A0.8 0.8 0 1 1 10.9 9.8 A0.8 0.8 0 1 1 9.3 9.8 Z M13.3 13.6 A0.8 0.8 0 1 1 14.9 13.6 A0.8 0.8 0 1 1 13.3 13.6 Z"),
    ),
    "理财" to finance(
        "personal_finance",
        objectShape(Rose, "M4.4 11.6 Q5.6 8.1 10.6 7.8 L13.5 5.9 L15 8.4 Q17.3 9.1 18.4 11.4 L21.4 11.8 V15.6 L18.4 16.5 Q17.4 18 15.8 18.7 V20.6 H13 V19 H9 V20.6 H6.2 V17.9 Q3.9 16.3 4.4 11.6 Z"),
        edge("M4.1 12.2 Q2.2 12.9 2.7 10.5"),
        detail("M8.7 10.5 H12.9 M16.1 12.8 V13", 1.17f),
        objectShape(Amber, "M11.1 4.4 A2.2 2.2 0 1 1 6.7 4.4 A2.2 2.2 0 1 1 11.1 4.4 Z"),
        detail("M8.9 3.6 V5.3", 0.85f),
    ),
    "银行手续费" to finance(
        "bank_fee",
        objectShape(Denim, "M2.4 9.1 L10.6 3.6 L18.8 9.1 Z"),
        objectShape(Blue, "M4.3 9.1 H17 V18 H4.3 Z"),
        colorShape(Aqua, "M5.8 10.3 H7.7 V16.4 H5.8 Z M9.7 10.3 H11.6 V16.4 H9.7 Z M13.8 10.3 H15.7 V16.4 H13.8 Z"),
        objectShape(Slate, "M2.5 17.6 H18.8 V19.8 H2.5 Z"),
        objectShape(Amber, "M21.8 16.9 A3.6 3.6 0 1 1 14.6 16.9 A3.6 3.6 0 1 1 21.8 16.9 Z"),
        detail("M16.7 16.9 H19.8", 1.2f),
    ),
    "外币兑换" to finance(
        "currency_exchange",
        objectShape(Mint, "M3.4 6.4 H13 V12.8 H3.4 Z"),
        objectShape(Blue, "M10.8 12.1 H20.8 V18.9 H10.8 Z"),
        detail("M7.4 7.9 L9 10 L10.4 7.9 M9 10 V11.5 M7.8 10.2 H10.2 M14.7 14.4 Q15 13.5 17.6 13.8 M14.7 16.8 Q15.1 17.5 17.6 17.0 M14.4 15.4 H17.3", 0.82f),
        edge("M12.9 4.1 H19.9 L17.9 2.8 M19.9 4.1 L18.1 5.7 M10.7 21 H3.7 L5.6 19.5 M3.7 21 L5.6 22", 1.15f),
    ),
    "其他财务" to finance(
        "financial_records",
        objectShape(Lilac, "M3 6.4 H8.1 L10 8.6 H20.8 V20 H3 Z"),
        objectShape(Cream, "M7 3.4 H16.7 L18.9 5.8 V15.5 H7 Z"),
        detail("M9.1 6.9 H15.9 M9.1 9.1 H15.2"),
        objectShape(Blue, "M2.4 10.3 H21.6 L19.9 20.7 H4.1 Z"),
        colorShape(Aqua, "M5.5 12 H18.6 L17.8 14.5 H5.9 Z"),
        detail("M10 16.7 H14.0", 1.1f),
    ),
    "利息支出" to finance(
        "interest_paid",
        objectShape(Amber, "M17.8 10.7 A7.2 7.2 0 1 1 3.4 10.7 A7.2 7.2 0 1 1 17.8 10.7 Z"),
        objectShape(Cream, "M15.5 10.7 A4.9 4.9 0 1 1 5.7 10.7 A4.9 4.9 0 1 1 15.5 10.7 Z"),
        detail("M8.0 13.1 L13.2 8.3 M8.3 8.2 A0.9 0.9 0 1 1 10.1 8.2 A0.9 0.9 0 1 1 8.3 8.2 Z M11.1 13.1 A0.9 0.9 0 1 1 12.9 13.1 A0.9 0.9 0 1 1 11.1 13.1 Z", 0.9f),
        objectShape(Coral, "M14.6 15.6 H17.2 V12.8 H19.5 V15.6 H22 L18.5 20.8 Z"),
    ),
)

private val financeGroup = listOf(
    objectShape(Mint, "M6.7 4.4 L13.2 2.7 L17.2 4.9 V10 Q16.9 13.7 13.2 15.4 Q8.7 14 7.4 10 Z"),
    detail("M10.1 8.1 L12 9.7 L15 6.4", 1.15f),
    objectShape(Tan, "M4.1 8.8 H17.3 Q19.8 8.8 19.8 11.3 V18.1 Q19.8 20.6 17.3 20.6 H4.1 Q2.6 20.6 2.6 19.1 V10.3 Q2.6 8.8 4.1 8.8 Z"),
    colorShape(Cream, "M4.7 10.1 H16.6 V11.8 H4.7 Z"),
    objectShape(Coral, "M14.9 13.2 H21 V17.9 H14.9 Q13.1 17.9 13.1 15.6 Q13.1 13.2 14.9 13.2 Z"),
    detail("M15.7 15.6 H16.7", 1.15f),
)

internal val housingIllustrationKinds: Map<String, String> = housingChoices.mapValues { it.value.kind }
internal val financeIllustrationKinds: Map<String, String> = financeChoices.mapValues { it.value.kind }

internal val housingIllustrations: Map<String, List<IllustratedMarkerLayer>> =
    housingChoices.values.associate { it.kind to it.layers } + ("housing_group" to housingGroup)

internal val financeIllustrations: Map<String, List<IllustratedMarkerLayer>> =
    financeChoices.values.associate { it.kind to it.layers } + ("finance_group" to financeGroup)
