package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.graphics.Color

private val Porcelain = Color(0xFFF8F5E7)
private val Cream = Color(0xFFFFEDC9)
private val Sand = Color(0xFFE4C692)
private val Amber = Color(0xFFE6AF67)
private val Copper = Color(0xFFC8885B)
private val Walnut = Color(0xFF926D58)
private val Coral = Color(0xFFE59697)
private val Rose = Color(0xFFEAB0BA)
private val Red = Color(0xFFAA4959)
private val Mint = Color(0xFFAED5C6)
private val Jade = Color(0xFF74AC98)
private val Blue = Color(0xFFA8CBDD)
private val Denim = Color(0xFF7197B4)
private val Lilac = Color(0xFFCBB8DD)
private val Violet = Color(0xFF9A83BD)
private val Steel = Color(0xFFA8B9BF)
private val Graphite = Color(0xFF79919E)

private data class HealthMarker(val kind: String, val layers: List<IllustratedMarkerLayer>)

private fun health(kind: String, vararg layers: IllustratedMarkerLayer) = HealthMarker("health_$kind", layers.toList())

private val healthMarkers = mapOf(
    "挂号" to health(
        "registration",
        objectShape(Coral, "M3.7 11.5 L19.5 8.3 L20.6 18.4 L4.8 21.4 Z"),
        objectShape(Porcelain, "M2.4 5.3 H20.4 V8.4 Q18.5 8.4 18.5 10.1 Q18.5 11.8 20.4 11.8 V15.3 H2.4 V11.8 Q4.3 11.8 4.3 10.1 Q4.3 8.4 2.4 8.4 Z"),
        colorShape(Red, "M7.5 7.6 H9.3 V9.3 H11 V11.1 H9.3 V12.8 H7.5 V11.1 H5.8 V9.3 H7.5 Z"),
        detail("M13.2 8.2 H16.4 M13.2 10.3 H16.4 M13.2 12.4 H15.5 M8 17.5 L15.8 15.9", 0.92f),
    ),
    "诊疗费" to health(
        "doctor",
        edge("M4.3 4.1 H3.2 V8.8 Q3.2 13.3 7.2 13.3 Q11.3 13.3 11.3 8.8 V4.1 H10.3 M7.2 13.2 V16.7 Q7.2 20.8 11 20.8 Q14.7 20.8 14.7 17.1 L14.7 12.1 Q14.7 9.8 17.2 9.8", 1.8f),
        objectShape(Jade, "M15.4 9.8 A2.2 2.2 0 1 1 19.8 9.8 A2.2 2.2 0 1 1 15.4 9.8 Z"),
        colorShape(Mint, "M16.5 9.8 A1.1 1.1 0 1 1 18.7 9.8 A1.1 1.1 0 1 1 16.5 9.8 Z"),
        objectShape(Amber, "M15.3 18.5 A3.2 3.2 0 1 1 21.7 18.5 A3.2 3.2 0 1 1 15.3 18.5 Z"),
        detail("M18.5 17 V20 M17.5 18.1 H19.5", 0.88f),
    ),
    "体检" to health(
        "checkup",
        objectShape(Denim, "M5 4.4 H19 Q20 4.4 20 5.6 V20.1 Q20 21.2 19 21.2 H5 Q4 21.2 4 20.1 V5.6 Q4 4.4 5 4.4 Z"),
        colorShape(Porcelain, "M5.8 6.1 H18.2 V19.4 H5.8 Z"),
        objectShape(Steel, "M8.5 4.1 H10.3 Q10.3 2.8 12 2.8 Q13.7 2.8 13.7 4.1 H15.5 V6.7 H8.5 Z"),
        colorShape(Jade, "M6.8 12 L9.9 12 L11.1 9.3 L13.2 14 L14.4 11.6 H17.1 V12.8 H15.2 L13.4 16.4 L11.2 11.6 L10.7 13.2 H6.8 Z"),
        detail("M8.6 17.3 H11.2 M13 17.3 H16.2", 0.82f),
    ),
    "疫苗" to health(
        "vaccine",
        objectShape(Porcelain, "M2.7 13.4 Q2.7 12.1 4.1 12.1 H7.6 Q9 12.1 9 13.4 V20 Q9 21.2 7.6 21.2 H4.1 Q2.7 21.2 2.7 20 Z"),
        objectShape(Amber, "M3.5 10.1 H8.2 V12.5 H3.5 Z"),
        colorShape(Blue, "M3.3 15.3 H8.4 V19.1 H3.3 Z"),
        objectShape(Blue, "M9.3 14.3 L15.9 7.7 L18.8 10.6 L12.2 17.2 L9.8 17.9 L8.6 16.7 Z"),
        objectShape(Steel, "M15.3 6.5 L16.45 5.35 L21.15 10.05 L20 11.2 Z M17.4 6.1 L19.1 4.4 L21.9 7.2 L20.2 8.9 Z"),
        edge("M8.6 17.8 L6.2 20.2", 1.1f),
        detail("M13.9 10.3 L15 11.4 M12.3 11.9 L13.4 13 M10.8 13.4 L11.8 14.4", 0.8f),
    ),
    "牙科" to health(
        "tooth",
        objectShape(Porcelain, "M4.7 8.5 Q3.3 4.7 6.6 3.3 Q8.9 2.4 12 4.7 Q15.1 2.4 17.4 3.3 Q20.7 4.7 19.3 8.5 L17.8 13.2 L17.4 18.8 Q17.2 20.9 15.4 20.9 Q13.9 20.9 13.6 19.3 L12.9 14.4 Q12.7 13.4 12 13.4 Q11.3 13.4 11.1 14.4 L10.4 19.3 Q10.1 20.9 8.6 20.9 Q6.8 20.9 6.6 18.8 L6.2 13.2 Z"),
        colorShape(Blue, "M4.9 7.8 Q7.5 11.4 8.3 17.7 Q8.7 19.9 9.6 19.9 Q8.2 21 7.4 19.1 L7 13.1 Z M14.4 19.6 Q15.8 18.7 16.9 12.9 L19 8.7 L17.2 17.8 Q16.6 21 14.4 19.6 Z"),
        detail("M8.3 6 Q10.3 6.9 12 5.45 M15 6.1 Q16.3 5.7 17 6.3", 0.9f),
    ),
    "药物" to health(
        "medicine",
        objectShape(Denim, "M4.5 3.2 L18.5 4.7 Q19.5 4.8 19.4 6 L17.9 19.5 Q17.8 20.6 16.7 20.5 L2.8 19 Q1.7 18.9 1.8 17.7 L3.3 4.25 Q3.4 3.1 4.5 3.2 Z"),
        objectShape(Porcelain, "M6 5.7 A2.55 2.55 0 1 1 6 10.8 A2.55 2.55 0 1 1 6 5.7 Z M13.2 6.4 A2.55 2.55 0 1 1 13.2 11.5 A2.55 2.55 0 1 1 13.2 6.4 Z M5.2 12.5 A2.55 2.55 0 1 1 5.2 17.6 A2.55 2.55 0 1 1 5.2 12.5 Z"),
        detail("M4.8 8.1 L7.2 8.4 M11.9 8.7 L14.5 9 M4.1 14.9 L6.3 15.2", .84f),
        objectShape(Amber, "M10.2 15.5 L13.9 11.8 Q16.1 9.6 18.55 12.05 Q21 14.5 18.8 16.7 L15.1 20.4 Q12.9 22.6 10.45 20.15 Q8 17.7 10.2 15.5 Z"),
        colorShape(Coral, "M10.7 16 L12.4 14.3 L17 18.3 L14.7 20.1 Q12.8 21.8 10.85 19.7 Q8.9 17.6 10.7 16 Z"),
        detail("M12.4 14.2 L17.3 18.7", 1.05f),
    ),
    "眼药水" to health(
        "eye",
        objectShape(Porcelain, "M4.2 11 Q4.2 8.5 7.4 7 V5.8 H12.5 V7 Q15.7 8.5 15.7 11 V19 Q15.7 21 13.7 21 H6.2 Q4.2 21 4.2 19 Z"),
        objectShape(Jade, "M6.7 6.5 L7.7 2.6 H12.2 L13.2 6.5 Z"),
        colorShape(Blue, "M4.9 10.8 H15 V18.4 H4.9 Z"),
        objectShape(Porcelain, "M5.9 14.6 Q10 9.2 14 14.6 Q10 20 5.9 14.6 Z"),
        colorShape(Denim, "M8.4 14.6 A1.55 1.55 0 1 1 11.5 14.6 A1.55 1.55 0 1 1 8.4 14.6 Z"),
        objectShape(Blue, "M19.6 5.3 Q22 9.2 22 10.5 A2.4 2.4 0 0 1 17.2 10.5 Q17.2 9.2 19.6 5.3 Z"),
        colorShape(Porcelain, "M18.3 10 Q18.5 11.2 19.8 11.9 Q17.8 12 18.3 10 Z"),
    ),
    "创可贴" to health(
        "bandage",
        objectShape(Coral, "M2.9 14.3 L14.3 2.9 Q16.3 1 18.25 2.95 L21.05 5.75 Q23 7.7 21.1 9.7 L9.7 21.1 Q7.7 23 5.75 21.05 L2.95 18.25 Q1 16.3 2.9 14.3 Z"),
        objectShape(Cream, "M6.3 10.9 L10.9 6.3 L17.7 13.1 L13.1 17.7 Z"),
        detail("M4.4 15.5 L4.8 15.9 M7.3 18.1 L7.7 18.5 M6.5 13.4 L6.9 13.8 M9.3 16.1 L9.7 16.5 M14.4 5.5 L14.8 5.9 M17.3 8.2 L17.7 8.6 M16.5 3.5 L16.9 3.9 M19.3 6.1 L19.7 6.5", 1.15f),
    ),
    "碘伏" to health(
        "iodine",
        objectShape(Walnut, "M6 9.8 Q6 8 9.2 7 V5.7 H15 V7 Q18 8 18 9.8 V20.3 Q18 21.3 16.7 21.3 H7.3 Q6 21.3 6 20.3 Z"),
        objectShape(Copper, "M8.6 2.9 H15.4 V6.4 H8.6 Z"),
        colorShape(Amber, "M6.8 11.7 H17.2 V19.25 H6.8 Z"),
        colorShape(Cream, "M11.95 12.4 Q15.4 15.8 14.4 17.3 Q13.6 18.45 11.95 18.45 Q10.3 18.45 9.6 17.3 Q8.6 15.8 11.95 12.4 Z"),
        detail("M10.15 3.9 V5.35 M12 3.9 V5.35 M13.85 3.9 V5.35", .8f),
    ),
    "绷带" to health(
        "roll",
        objectShape(Sand, "M3 9.2 Q3 4.4 7.5 4.4 H12 Q16.6 4.4 16.6 9.2 V14.8 Q16.6 19.1 12 19.1 H7.5 Q3 19.1 3 14.8 Z"),
        objectShape(Porcelain, "M4.3 9.2 Q4.3 5.7 8 5.7 Q11.7 5.7 11.7 9.2 Q11.7 12.6 8 12.6 Q4.3 12.6 4.3 9.2 Z"),
        objectShape(Cream, "M13.1 13.4 L21.5 15.6 L20.4 20.2 L11.6 18.4 Z"),
        detail("M6.2 9.3 Q6.2 7.6 8 7.6 Q9.8 7.6 9.8 9.3 Q9.8 10.7 8 10.7 M15.1 15.5 L14.75 17.3 M17.65 16.25 L17.3 18 M20.05 16.8 L19.65 18.45", 0.9f),
    ),
    "口罩" to health(
        "mask",
        edge("M5.5 8.1 Q1 5.5 1.9 12.3 Q2.35 15.7 5.5 15.4 M18.5 8.1 Q23 5.5 22.1 12.3 Q21.65 15.7 18.5 15.4", 1.25f),
        objectShape(Blue, "M5 6.7 Q12 8.2 19 6.7 L20 14.9 Q18.3 17.5 12 19.25 Q5.7 17.5 4 14.9 Z"),
        colorShape(Porcelain, "M5.8 7.6 Q12 8.8 18.2 7.6 L18.4 9.1 Q12 10.7 5.6 9.1 Z"),
        detail("M6 10.7 Q12 12.75 18 10.7 M6.1 13.05 Q12 15.45 17.9 13.05 M7.1 15.4 Q12 17.4 16.9 15.4", 0.95f),
    ),
    "棉签" to health(
        "swab",
        objectShape(Lilac, "M4 5.9 L5.9 4 L20.4 18.5 L18.5 20.4 Z"),
        objectShape(Porcelain, "M2.8 3 Q4.1 1.8 5.5 3.2 L8 5.7 Q9.15 6.85 7.95 8.1 Q6.75 9.3 5.5 8.05 L3 5.55 Q1.7 4.25 2.8 3 Z M16 15.8 Q17.2 14.6 18.4 15.8 L21 18.4 Q22.2 19.6 21.05 20.85 Q19.8 22.1 18.6 20.9 L16 18.3 Q14.8 17.1 16 15.8 Z"),
        objectShape(Jade, "M4.75 18.1 L17.3 5.5 L19.1 7.3 L6.55 19.9 Z"),
        objectShape(Porcelain, "M15.7 5.05 L18.4 2.4 Q19.7 1.1 20.85 2.55 Q22 3.85 20.8 5 L18.1 7.65 Q16.8 8.95 15.6 7.65 Q14.37 6.32 15.7 5.05 Z M2.6 18.4 L5.2 15.8 Q6.4 14.6 7.7 15.9 Q9 17.2 7.75 18.45 L5.15 21 Q3.9 22.25 2.6 21 Q1.3 19.7 2.6 18.4 Z"),
    ),
    "保健品" to health(
        "supplement",
        objectShape(Mint, "M5.1 9.2 Q5.1 7.6 7.9 7 H16.1 Q18.9 7.6 18.9 9.2 V19.7 Q18.9 21.15 17.3 21.15 H6.7 Q5.1 21.15 5.1 19.7 Z"),
        objectShape(Porcelain, "M7.3 3.7 H16.7 V7.7 H7.3 Z"),
        colorShape(Cream, "M5.9 11.1 H18.1 V18.2 H5.9 Z"),
        colorShape(Jade, "M8.8 16.95 Q7.8 13.5 13.9 12.25 Q15.5 16.5 11.35 17.3 Z"),
        detail("M9 17.15 L13.05 13.3 M9 4.8 V6.6 M11.1 4.8 V6.6 M13.3 4.8 V6.6 M15.1 4.8 V6.6", 0.88f),
    ),
    "钙片" to health(
        "bone",
        objectShape(Blue, "M3.3 6.45 L15.3 4.05 L18.15 17.2 L6.05 19.55 Z"),
        colorShape(Porcelain, "M5.1 10.2 L15.65 8.1 L16.6 12.25 L6.02 14.35 Z"),
        colorShape(Denim, "M4.14 7.1 L14.83 4.92 L15.35 7.5 L4.68 9.6 Z"),
        detail("M7.5 11.45 L13.95 10.15 M7.05 16.65 L12.95 15.45", .9f),
        objectShape(Cream, "M14.05 17.1 A3.95 3.95 0 1 1 21.95 17.1 A3.95 3.95 0 1 1 14.05 17.1 Z"),
        detail("M15.5 19.35 L20.5 14.85", 1.05f),
    ),
    "维生素" to health(
        "vitamin",
        objectShape(Coral, "M4.4 8.15 L6.4 6.85 H14.6 L16.6 8.15 V20.4 H4.4 Z"),
        objectShape(Amber, "M6.3 3.4 H14.7 V7.15 H6.3 Z"),
        colorShape(Cream, "M5.3 10.3 H15.7 V17.85 H5.3 Z"),
        detail("M8.2 12.45 H12.8 M8.2 15.5 H10.3"),
        objectShape(Amber, "M13.35 17.3 A4.3 4.3 0 1 1 21.95 17.3 A4.3 4.3 0 1 1 13.35 17.3 Z"),
        colorShape(Cream, "M14.5 17.3 A3.15 3.15 0 1 1 20.8 17.3 A3.15 3.15 0 1 1 14.5 17.3 Z"),
        detail("M17.65 14.5 V20.1 M15.1 16.3 L20.2 18.3 M15.2 18.8 L20 15.8", .72f),
    ),
    "鱼油" to health(
        "fishoil",
        objectShape(Blue, "M2.5 11.65 Q6.7 5.65 12.75 11.65 L16.6 8.35 V15 L12.75 11.65 Q6.7 17.65 2.5 11.65 Z"),
        colorShape(Porcelain, "M5.2 11.7 A.85 .85 0 1 1 6.9 11.7 A.85 .85 0 1 1 5.2 11.7 Z"),
        detail("M7.8 9.85 Q9.6 11.3 7.9 13.7", .85f),
        objectShape(Amber, "M14 14.1 L16.9 11.65 Q19.55 9.35 21.05 11.7 Q22.55 13.8 20.1 15.95 L17.1 18.45 Q14.5 20.55 12.9 18.45 Q11.6 16.2 14 14.1 Z"),
        colorShape(Cream, "M14.55 14.6 L17.45 12.1 Q18.65 11.1 19.5 12.05 L15.15 15.95 Q14.2 16.85 13.75 16.35 Q13.55 15.75 14.55 14.6 Z"),
    ),
    "蛋白粉" to health(
        "protein",
        objectShape(Porcelain, "M4.15 7.6 H16.85 V19.6 Q16.85 21 15.4 21 H5.6 Q4.15 21 4.15 19.6 Z"),
        objectShape(Violet, "M3.4 3.6 H17.6 V8.1 H3.4 Z"),
        colorShape(Lilac, "M5.05 10.55 H15.95 V16.8 H5.05 Z"),
        detail("M6.7 5 V6.8 M9.25 5 V6.8 M11.8 5 V6.8 M14.3 5 V6.8 M7.1 13.75 H11.55", .88f),
        objectShape(Sand, "M12.15 17.05 Q13.95 15.25 16.15 16.4 L20.85 13.8 L21.7 15.05 L17.35 18.15 Q16.9 20.5 14.35 20.65 Q12.2 20.75 11.6 18.85 Q11.25 17.85 12.15 17.05 Z"),
    ),
    "推拿" to health(
        "tuina",
        objectShape(Mint, "M3 17 H21.2 V20.6 H3 Z"),
        objectShape(Sand, "M4 16.3 Q4.8 13.2 8.75 12.8 L15.35 12.3 Q18.7 12.3 20.2 15.4 L20.5 17 H3.7 Z"),
        objectShape(Coral, "M3 5.75 L6.6 4.1 L12.25 9.5 Q13.15 10.35 12.35 11.25 Q11.5 12.15 10.55 11.4 L8.9 10.1 L10 12.2 Q10.35 13.3 9.3 13.65 Q8.45 13.95 7.9 13.2 L5.8 10.8 Z"),
        objectShape(Coral, "M21 5.75 L17.4 4.1 L11.75 9.5 Q10.85 10.35 11.65 11.25 Q12.5 12.15 13.45 11.4 L15.1 10.1 L14 12.2 Q13.65 13.3 14.7 13.65 Q15.55 13.95 16.1 13.2 L18.2 10.8 Z"),
        detail("M9.4 15.15 Q12 14.55 14.6 15.15", .9f),
    ),
    "针灸" to health(
        "acupuncture",
        objectShape(Rose, "M2.8 16.5 Q7.05 14.05 11.4 15.45 Q16 16.85 21.3 15.15 V20.7 H2.8 Z"),
        colorShape(Coral, "M3.6 18.2 Q8 16.2 11.35 17.35 Q16 18.75 20.5 17 V19.85 H3.6 Z"),
        edge("M8.7 10.4 L10.2 16.8 M16.3 9.15 L14.4 16.8", 1.05f),
        objectShape(Amber, "M5.65 4.3 L7.9 3.75 L9.55 10.55 L7.3 11.1 Z"),
        objectShape(Copper, "M16.85 3.25 L19.1 3.9 L17.05 10.6 L14.85 9.9 Z"),
        detail("M6.45 6.25 L8.15 5.8 M6.9 8.15 L8.6 7.7 M16.7 5.25 L18.35 5.75 M16.05 7.3 L17.7 7.8", .83f),
    ),
    "拔罐" to health(
        "cupping",
        objectShape(Lilac, "M3.05 14.1 L4 10.15 Q4.3 6.3 7.15 6.3 Q10 6.3 10.3 10.15 L11.25 14.1 Q11.25 16.4 7.15 16.4 Q3.05 16.4 3.05 14.1 Z"),
        objectShape(Violet, "M3 14.3 Q7.15 12.05 11.3 14.3 Q11.3 16.55 7.15 16.55 Q3 16.55 3 14.3 Z"),
        colorShape(Porcelain, "M4.95 10.65 Q5.4 8 6.7 7.85 L6.95 8.75 Q5.9 9.3 5.95 11.2 Z"),
        objectShape(Blue, "M11.5 16.9 L12.65 11.15 Q13.35 6.65 16.9 6.65 Q20.45 6.65 21.15 11.15 L22.3 16.9 Q22.3 20.15 16.9 20.15 Q11.5 20.15 11.5 16.9 Z"),
        objectShape(Denim, "M11.5 17.1 Q16.9 14.25 22.3 17.1 Q22.3 20.2 16.9 20.2 Q11.5 20.2 11.5 17.1 Z"),
        colorShape(Porcelain, "M13.5 12.35 Q13.85 9.15 15.7 8.5 L16.2 9.4 Q14.8 10.2 14.7 12.8 Z"),
    ),
    "理疗" to health(
        "therapy",
        objectShape(Jade, "M2.6 3.7 H15.2 Q16.1 3.7 16.1 4.6 V15.1 H2.6 Z"),
        colorShape(Mint, "M4.25 5.25 H14.45 V10.35 H4.25 Z"),
        detail("M5.3 7.9 H7 L8.1 6.5 L9.65 9.2 L10.9 7.6 H13.15 M5.45 12.55 H7.3 M9.6 12.55 H12.9", .93f),
        edge("M6.3 15.3 V18.7 Q6.3 20.15 7.9 20.15 H10.35 M13.2 15.3 V17.35 Q13.2 18 14.5 18 H16.85", 1.1f),
        objectShape(Lilac, "M9.9 18.7 H14.3 V21.3 H9.9 Z"),
        objectShape(Blue, "M16.55 15.35 H21.45 V20.15 H16.55 Z"),
    ),
    "按摩" to health(
        "massage",
        objectShape(Violet, "M3.6 5.25 H16 Q18.2 5.25 18.2 7.2 V10.5 Q18.2 12.45 16 12.45 H13.9 L13 20.15 H8.4 L7.55 12.45 H3.6 Z"),
        objectShape(Porcelain, "M18.2 7.35 H20.35 Q22.1 7.35 22.1 8.85 Q22.1 10.35 20.35 10.35 H18.2 Z"),
        colorShape(Lilac, "M4.45 6.2 H15.2 V8.15 H4.45 Z M9.2 13.2 H12.65 L12.25 19.2 H9.65 Z"),
        detail("M6.9 9.85 H10.65 M11.35 14.7 V16.7 M2.1 7.8 H3.6", .95f),
    ),
    "健身卡" to health(
        "gym",
        objectShape(Blue, "M3.15 6.4 L18.85 4.95 Q20.15 4.85 20.25 6.1 L21.12 16.9 Q21.22 18.15 19.9 18.3 L4.15 19.7 Q2.9 19.8 2.8 18.45 L1.93 7.8 Q1.82 6.55 3.15 6.4 Z"),
        colorShape(Denim, "M2.8 8.35 L19.5 6.8 L19.73 9.35 L3.05 10.9 Z"),
        detail("M6.4 14.8 L13.7 14.2 M7.2 13.5 L7.45 16.1 M13 12.9 L13.25 15.55 M5.9 14.1 L6 15.45 M14.12 13.55 L14.26 14.9 M16.5 16.1 L19 15.9", 1.15f),
    ),
    "私教费" to health(
        "trainer",
        objectShape(Denim, "M2.8 7.75 H9.55 L11.35 5.95 Q13.8 4.3 16 6.05 Q18.15 7.8 17.9 10.55 Q17.7 14.45 13.05 14.75 Q9.45 14.95 7.1 11.85 H2.8 Z"),
        colorShape(Blue, "M3.6 8.55 H9.9 L11.9 6.6 Q14 5.35 15.6 6.7 L15.25 7.6 Q13.4 7.1 12.4 8.85 L11.1 10 H3.6 Z"),
        objectShape(Porcelain, "M11.15 10.45 A2.05 2.05 0 1 1 15.25 10.45 A2.05 2.05 0 1 1 11.15 10.45 Z"),
        objectShape(Amber, "M14 17.6 A3.8 3.8 0 1 1 21.6 17.6 A3.8 3.8 0 1 1 14 17.6 Z"),
        detail("M17.8 15.9 V19.3 M16.75 17.15 H18.85", .86f),
    ),
    "瑜伽垫" to health(
        "yoga",
        objectShape(Lilac, "M3 16.7 Q7.1 16.6 10.95 14.1 L11.95 12.4 H18.45 L21.8 17.4 Q22.65 19.2 20.6 20 H4.2 Q2.9 20 2.25 18.65 Z"),
        objectShape(Violet, "M12.2 9.1 Q12.2 6.4 15.1 6.4 H19.85 Q22 6.4 22 9.05 V13.95 Q22 16.4 19.85 16.4 H15.1 Q12.2 16.4 12.2 13.7 Z"),
        objectShape(Mint, "M11.25 11.4 A4.05 4.5 0 1 1 19.35 11.4 A4.05 4.5 0 1 1 11.25 11.4 Z"),
        detail("M13.65 11.4 Q13.65 9.65 15.35 9.65 Q17.05 9.65 17.05 11.4 Q17.05 13.1 15.35 13.1 Q14.45 13.1 14.45 12.15 M6.4 18.25 H17.3", .95f),
    ),
    "哑铃" to health(
        "dumbbell",
        objectShape(Porcelain, "M5.5 14.4 L14.4 5.5 L18.5 9.6 L9.6 18.5 Z"),
        objectShape(Coral, "M2.15 13.5 L5.1 10.55 L13.45 18.9 L10.5 21.85 Z M10.55 5.1 L13.5 2.15 L21.85 10.5 L18.9 13.45 Z"),
        objectShape(Copper, "M4 15.35 L5.55 13.8 L10.2 18.45 L8.65 20 Z M13.8 5.55 L15.35 4 L20 8.65 L18.45 10.2 Z"),
        detail("M11.05 12.8 L13.1 10.75 M12.5 14.2 L14.45 12.25", .82f),
    ),
    "其他医疗" to health(
        "kit",
        objectShape(Steel, "M8.2 6.8 V4.7 Q8.2 3.1 9.8 3.1 H14.2 Q15.8 3.1 15.8 4.7 V6.8 H13.7 V5.2 H10.3 V6.8 Z"),
        objectShape(Mint, "M3.8 6.8 H20.2 Q21.55 6.8 21.55 8.15 V19.15 Q21.55 20.5 20.2 20.5 H3.8 Q2.45 20.5 2.45 19.15 V8.15 Q2.45 6.8 3.8 6.8 Z"),
        colorShape(Jade, "M3.3 8.25 Q3.3 7.65 3.9 7.65 H20.1 Q20.7 7.65 20.7 8.25 V10.75 H3.3 Z"),
        colorShape(Porcelain, "M10.5 11.5 H13.5 V14.1 H16.1 V17.1 H13.5 V19.05 H10.5 V17.1 H7.9 V14.1 H10.5 Z"),
        detail("M4.6 11.65 H6.2 M17.8 11.65 H19.4", .86f),
    ),
)

private val healthGroup = listOf(
    objectShape(Blue, "M3.3 8.75 Q3.3 7.8 4.25 7.8 H8.3 V3.75 Q8.3 2.8 9.25 2.8 H14.75 Q15.7 2.8 15.7 3.75 V7.8 H19.75 Q20.7 7.8 20.7 8.75 V14.25 Q20.7 15.2 19.75 15.2 H15.7 V19.25 Q15.7 20.2 14.75 20.2 H9.25 Q8.3 20.2 8.3 19.25 V15.2 H4.25 Q3.3 15.2 3.3 14.25 Z"),
    colorShape(Mint, "M4.2 9 H9.15 V4.05 H14.85 V9 H19.8 V13.35 H4.2 Z"),
    objectShape(Coral, "M12 19.6 L6.95 15.15 Q4.65 13.05 6.75 10.8 Q8.85 8.55 12 11.35 Q15.15 8.55 17.25 10.8 Q19.35 13.05 17.05 15.15 Z"),
    detail("M7.75 13.8 H9.5 L10.55 12.55 L12 15.25 L13.55 13.25 L14.65 13.8 H16.25", .93f),
)

internal val healthIllustrationKinds: Map<String, String> = healthMarkers.mapValues { it.value.kind }

internal val healthIllustrations: Map<String, List<IllustratedMarkerLayer>> =
    healthMarkers.values.associate { it.kind to it.layers } + ("health_group" to healthGroup)
