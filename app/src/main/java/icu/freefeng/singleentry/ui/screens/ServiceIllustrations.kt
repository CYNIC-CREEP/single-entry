package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.graphics.Color

private val Paper = Color(0xFFFFF2DC)
private val Gold = Color(0xFFECC16B)
private val Rose = Color(0xFFE494A2)
private val Blue = Color(0xFF9CC3DD)
private val Slate = Color(0xFF769BB8)
private val Mint = Color(0xFFABD1BD)
private val Lilac = Color(0xFFC6B2DD)

private data class ServiceArtwork(val kind: String, val layers: List<IllustratedMarkerLayer>)

private fun serviceArtwork(kind: String, vararg layers: IllustratedMarkerLayer) =
    ServiceArtwork("service_$kind", layers.toList())

private val serviceCatalogArtwork = mapOf(
    "multi:travel:行李托运" to serviceArtwork(
        "checked_baggage",
        edge("M8 6.4 V4.5 Q8 3.4 9.2 3.4 H13.4 Q14.6 3.4 14.6 4.5 V6.4"),
        objectShape(Blue, "M4.2 6.6 H18.2 Q19.6 6.6 19.6 8 V18 Q19.6 19.4 18.2 19.4 H4.2 Q2.8 19.4 2.8 18 V8 Q2.8 6.6 4.2 6.6 Z"),
        detail("M6.3 9.5 V16.8 M9.7 9.5 V16.8 M6.5 20.2 V21 M15.7 20.2 V21"),
        objectShape(Gold, "M15.3 9.2 L21.4 11.8 L18.8 18 L14.2 16 L13.4 12.1 Z"),
        detail("M17.1 12.3 L19.3 13.3"),
    ),
    "multi:travel:代驾" to serviceArtwork(
        "hired_driver",
        objectShape(Slate, "M20.2 11.8 A8.2 8.2 0 1 1 3.8 11.8 A8.2 8.2 0 1 1 20.2 11.8 Z"),
        colorShape(Mint, "M12 6 A5.8 5.8 0 1 1 12 17.6 A5.8 5.8 0 1 1 12 6 Z"),
        edge("M6.1 10.4 L12 12 L17.9 10.4 M12 12 V18.1"),
        objectShape(Paper, "M14.1 3.5 L17.7 2.9 L20.1 5.6 L17.8 8.1 L14.4 6.8 Z"),
        detail("M16 5.1 L17 6 L18.5 4.7"),
    ),
    "multi:health:检查检验" to serviceArtwork(
        "lab_test",
        objectShape(Paper, "M8.4 3.5 H15.6 V5.7 H14.6 V9.3 L19.2 16.7 Q21.2 20 17.5 20.4 H6.5 Q2.8 20 4.8 16.7 L9.4 9.3 V5.7 H8.4 Z"),
        colorShape(Mint, "M7.7 13.5 Q10.1 12 12.1 13.3 Q14 14.7 16.3 13.5 L18.9 18 Q19.6 19.1 17 19.3 H7 Q4.4 19.1 5.1 18 Z"),
        detail("M9.2 16.8 H10.2 M14.7 17.5 H15.7 M16.5 5.6 H20.5 M18.5 3.6 V7.6", 0.9f),
    ),
    "multi:health:住院费" to serviceArtwork(
        "hospital_stay",
        edge("M3.6 6.9 V19.9 M20.4 12 V19.9", 1.8f),
        objectShape(Blue, "M3.7 12.2 H20.3 V17.6 H3.7 Z"),
        objectShape(Paper, "M5 9.3 H8.3 Q9.7 9.3 9.7 10.7 V12.2 H5 Z"),
        objectShape(Rose, "M11.1 4.2 H17.2 V10 H11.1 Z"),
        detail("M14.2 5.6 V8.6 M12.7 7.1 H15.7"),
    ),
    "multi:housing:搬家费" to serviceArtwork(
        "moving_service",
        objectShape(Gold, "M3.1 5.1 H16.1 V18.4 H3.1 Z"),
        objectShape(Paper, "M7.1 5.2 H11.8 V10.1 H7.1 Z"),
        edge("M19.1 5.4 V18.5 H16.2 M16.2 20 H19.3", 1.4f),
        objectShape(Blue, "M21.2 20 A1.7 1.7 0 1 1 17.8 20 A1.7 1.7 0 1 1 21.2 20 Z"),
        detail("M5.2 15.7 H9.2"),
    ),
    "multi:housing:装修费" to serviceArtwork(
        "renovation",
        objectShape(Lilac, "M3.5 5 H15.1 Q16.4 5 16.4 6.4 V9.6 Q16.4 11 15.1 11 H3.5 Q2.4 11 2.4 9.6 V6.4 Q2.4 5 3.5 5 Z"),
        edge("M16.4 8 H19.4 V13.1 H11.1 V15.3", 1.6f),
        objectShape(Gold, "M8.7 14.9 H13.5 V20.1 Q13.5 21.1 12.5 21.1 H9.7 Q8.7 21.1 8.7 20.1 Z"),
        detail("M5 7.1 H13.9", 0.9f),
    ),
    "multi:social:节日礼物" to serviceArtwork(
        "holiday_gift",
        objectShape(Rose, "M4.7 10.5 H19.3 V20.2 H4.7 Z"),
        objectShape(Lilac, "M3.7 7.2 H20.3 V11.4 H3.7 Z"),
        colorShape(Paper, "M10.5 7.8 H13.5 V19.5 H10.5 Z"),
        edge("M12 7.1 Q6.1 6.8 8.4 3.9 Q9.9 2.2 12 7.1 Q13.9 2.4 15.7 3.9 Q17.9 6.7 12 7.1"),
        colorShape(Gold, "M17.8 13.8 L18.4 15.1 L19.8 15.3 L18.8 16.2 L19 17.7 L17.8 17 L16.6 17.7 L16.8 16.2 L15.8 15.3 L17.2 15.1 Z"),
    ),
    "multi:entertainment:运动场地费" to serviceArtwork(
        "sports_court",
        objectShape(Mint, "M3.7 5 H20.3 V19 H3.7 Z"),
        edge("M12 5 V19 M3.7 9.2 H6.7 V14.8 H3.7 M20.3 9.2 H17.3 V14.8 H20.3", 1.05f),
        objectShape(Gold, "M14.4 12 A2.4 2.4 0 1 1 9.6 12 A2.4 2.4 0 1 1 14.4 12 Z"),
    ),
    "multi:entertainment:赛事门票" to serviceArtwork(
        "match_ticket",
        objectShape(Gold, "M3 6.7 H21 V9.5 Q18.5 9.6 18.5 12 Q18.5 14.4 21 14.5 V17.3 H3 V14.5 Q5.5 14.4 5.5 12 Q5.5 9.6 3 9.5 Z"),
        detail("M8 8.7 V15.3", 0.9f),
        colorShape(Paper, "M11.6 8.7 H17 V10.4 Q17 13.6 14.3 14 Q11.6 13.6 11.6 10.4 Z"),
        edge("M14.3 14 V15.9 M12.9 15.9 H15.7", 1.05f),
    ),
    "multi:study:学费" to serviceArtwork(
        "tuition",
        objectShape(Lilac, "M3.1 8.4 L12 4.1 L20.9 8.4 L12 12.7 Z"),
        objectShape(Blue, "M7 10.3 V14.5 Q12 17.2 17 14.5 V10.3 L12 12.7 Z"),
        edge("M20.7 8.7 V13.6", 1.1f),
        objectShape(Gold, "M17.8 17.3 A3 3 0 1 1 11.8 17.3 A3 3 0 1 1 17.8 17.3 Z"),
        detail("M14.8 15.8 V18.8 M13.4 17.3 H16.2", 0.9f),
    ),
    "multi:pets:宠物用药" to serviceArtwork(
        "pet_medicine",
        objectShape(Lilac, "M8 3.4 H16 V6.6 H8 Z"),
        objectShape(Paper, "M8.4 6.7 H15.6 Q17.5 8 17.5 9.8 V19.2 Q17.5 20.4 16.3 20.4 H7.7 Q6.5 20.4 6.5 19.2 V9.8 Q6.5 8 8.4 6.7 Z"),
        colorShape(Rose, "M7.7 11.4 H16.3 V17.6 H7.7 Z"),
        detail("M9.6 13.6 H9.7 M11.3 12.7 H11.4 M13 12.7 H13.1 M14.6 13.6 H14.7 M10.6 16 Q10.8 14.6 12.1 14.6 Q13.3 14.6 13.5 16 Z", 1.05f),
    ),
    "multi:pets:笼具" to serviceArtwork(
        "pet_carrier",
        edge("M9.5 5.3 V4 H14.5 V5.3", 1.6f),
        objectShape(Mint, "M5.7 6.2 H18.3 L21 11.8 L19.7 19.4 H4.3 L3 11.8 Z"),
        objectShape(Paper, "M7.8 10.4 H16.2 V17.1 H7.8 Z"),
        detail("M10.4 11 V16.5 M13.4 11 V16.5 M5.1 10.9 V14.6 M18.9 10.9 V14.6", 0.9f),
    ),
    "multi:misc:办证费" to serviceArtwork(
        "credential",
        objectShape(Slate, "M5.4 3.8 H17.5 Q19 3.8 19 5.3 V18.7 Q19 20.2 17.5 20.2 H5.4 Q4 20.2 4 18.7 V5.3 Q4 3.8 5.4 3.8 Z"),
        colorShape(Blue, "M5.2 5.2 H7.1 V18.8 H5.2 Z"),
        objectShape(Gold, "M15.9 11.4 A3.6 3.6 0 1 1 8.7 11.4 A3.6 3.6 0 1 1 15.9 11.4 Z"),
        detail("M9.1 11.4 H15.5 M12.3 8.2 Q9.5 11.4 12.3 14.6 Q15.1 11.4 12.3 8.2 M9.6 17 H15.4", 0.9f),
    ),
)

internal val serviceIllustrationKinds = serviceCatalogArtwork.mapValues { (_, artwork) -> artwork.kind }
internal val serviceIllustrations = serviceCatalogArtwork.values.associate { it.kind to it.layers }
