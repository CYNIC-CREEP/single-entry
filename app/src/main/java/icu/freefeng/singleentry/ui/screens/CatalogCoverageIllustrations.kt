package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.graphics.Color

private val Blue = Color(0xFF83ABC9)
private val Aqua = Color(0xFF92CAC0)
private val Mint = Color(0xFFB8D9A6)
private val Peach = Color(0xFFF1B386)
private val Gold = Color(0xFFECC375)
private val Cream = Color(0xFFFFF3DA)
private val Rose = Color(0xFFE4A3A7)
private val Violet = Color(0xFFC3B1DB)

private data class CoverageDrawing(
    val group: String,
    val label: String,
    val kind: String,
    val layers: List<IllustratedMarkerLayer>
)

private fun coverage(group: String, label: String, kind: String, vararg layers: IllustratedMarkerLayer) =
    CoverageDrawing(group, label, "coverage_$kind", layers.toList())

private val coverageDrawings = listOf(
    coverage("meals", "粥", "porridge",
        objectShape(Blue, "M3.3 10.4 H20.7 L18.8 16 Q17.4 20.2 12 20.2 Q6.6 20.2 5.2 16 Z"),
        objectShape(Cream, "M3.3 10.6 A8.7 3.8 0 1 1 20.7 10.6 A8.7 3.8 0 1 1 3.3 10.6 Z"),
        colorShape(Gold, "M6.1 10 L8 9.5 L9.1 10.8 L7.4 11.7 Z M11.5 9.2 L13.6 9.8 L12.9 11.3 L11.1 10.9 Z M15.4 11.9 L17.6 10.8 L18.6 11.7 L16.2 12.8 Z"),
        detail("M8.3 16.5 Q12 18 15.7 16.5 M9 4.8 Q10 3.8 9.4 2.8 M13.5 4.4 Q14.5 3.5 14 2.5")
    ),
    coverage("drinks", "茶", "tea",
        objectShape(Aqua, "M5 7.1 H16.8 L15.8 16.7 Q15.5 19.2 13.2 19.6 H8.5 Q6.1 19.1 5.8 16.7 Z"),
        objectShape(Cream, "M5 7.2 A5.9 2.5 0 1 1 16.8 7.2 A5.9 2.5 0 1 1 5 7.2 Z"),
        edge("M16.7 9.9 H18.1 Q21.5 9.2 21.3 13 Q21.1 16.1 16.3 15.8"),
        colorShape(Mint, "M7.3 13.2 Q10.9 9.9 14.9 13.1 L14.6 16.7 Q11.1 18.1 7.7 16.4 Z"),
        objectShape(Mint, "M8.7 5.1 Q7 2.1 3.2 2.8 Q4.2 6.9 8.7 5.1 Z"),
        detail("M4.8 3.9 L7.4 5 M10.3 11.7 V15.9 M10.3 15.8 H12.7")
    ),
    coverage("home_daily", "牙签", "toothpicks",
        objectShape(Cream, "M6.5 9.7 H17.5 L16.5 20.7 H7.5 Z"),
        colorShape(Aqua, "M7.4 11.6 H16.6 L16 18.8 H8 Z"),
        edge("M8.5 9.7 L7.5 4.1 M11 9.5 L10.8 2.7 M13.2 9.5 L14 3.4 M15.6 9.6 L17.3 4.7", 1.35f),
        detail("M9.5 13.4 H14.7 M10.1 16.2 H14.1")
    ),
    coverage("appliances", "净水器", "water_filter",
        objectShape(Blue, "M4.7 4.4 H17.7 Q19.1 4.4 19.1 5.9 V19.4 Q19.1 21 17.5 21 H5.1 Q3.5 21 3.5 19.4 V5.8 Q3.5 4.4 4.7 4.4 Z"),
        objectShape(Cream, "M6.2 8.4 H10.7 V17.7 Q10.7 19 9.6 19 H7.3 Q6.2 19 6.2 17.7 Z M12.2 8.4 H16.7 V17.7 Q16.7 19 15.6 19 H13.3 Q12.2 19 12.2 17.7 Z"),
        colorShape(Aqua, "M7 13.6 H10 V17.5 H7 Z M13 13.6 H15.9 V17.5 H13 Z"),
        edge("M19.2 6.8 H21.3 Q22.2 6.8 22.2 8 V10.2"),
        detail("M7 6.5 H15.9 M8.4 11.2 H8.8 M14.5 11.2 H15")
    ),
    coverage("health", "医疗器械", "medical_device",
        objectShape(Blue, "M4.8 4.1 H15.4 Q17.2 4.1 17.2 6 V16.5 Q17.2 18.7 15 18.7 H5 Q3 18.7 3 16.5 V6 Q3 4.1 4.8 4.1 Z"),
        objectShape(Cream, "M5.8 6.8 H14.6 V13.8 H5.8 Z"),
        detail("M6.6 10.6 H8.2 L9.2 8.7 L10.5 12.2 L11.7 9.9 H13.5"),
        objectShape(Rose, "M9.5 15.7 A.6 .6 0 1 1 10.7 15.7 A.6 .6 0 1 1 9.5 15.7 Z"),
        edge("M17.1 12.5 Q23.2 11.9 21.9 18.2 Q21.4 20.8 17 21.3 H9")
    ),
    coverage("pets", "宠物寄养", "pet_boarding",
        objectShape(Peach, "M4.5 10 L12 3.8 L19.5 10 V20.4 H4.5 Z"),
        objectShape(Rose, "M2.3 10.9 L12 2.8 L21.7 10.9 L20.3 12.5 L12 5.9 L3.7 12.5 Z"),
        objectShape(Cream, "M8 20.2 V14.7 Q8 11.7 12 11.7 Q16 11.7 16 14.7 V20.2 Z"),
        colorShape(Violet, "M9.9 15.4 A.8 .8 0 1 1 11.5 15.4 A.8 .8 0 1 1 9.9 15.4 Z M12.5 15.4 A.8 .8 0 1 1 14.1 15.4 A.8 .8 0 1 1 12.5 15.4 Z M10.4 17.9 Q12 15.7 13.6 17.9 Q13.9 19 12 18.8 Q10.1 19.1 10.4 17.9 Z")
    ),
)

internal val coverageIllustrationKinds: Map<String, Map<String, String>> =
    coverageDrawings.groupBy { it.group }.mapValues { (_, drawings) -> drawings.associate { it.label to it.kind } }

internal val coverageIllustrations: Map<String, List<IllustratedMarkerLayer>> =
    coverageDrawings.associate { it.kind to it.layers }
