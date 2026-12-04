package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.graphics.Color

private val Paper = Color(0xFFFFF1D7)
private val Honey = Color(0xFFF2C46F)
private val Tan = Color(0xFFD5A37C)
private val Coral = Color(0xFFE99391)
private val Wine = Color(0xFFC07390)
private val Mint = Color(0xFFA4CDB4)
private val Jade = Color(0xFF76AA9C)
private val Blue = Color(0xFFA2C9DF)
private val Slate = Color(0xFF7EA4BC)
private val Lilac = Color(0xFFC7B7DF)
private val Purple = Color(0xFF9A83BC)

private data class MiscArtwork(val kind: String, val layers: List<IllustratedMarkerLayer>)

private fun miscArtwork(kind: String, vararg layers: IllustratedMarkerLayer) =
    MiscArtwork("misc_item_$kind", layers.toList())

private val miscItems = mapOf(
    "快递运费" to miscArtwork(
        "parcel_truck",
        objectShape(Honey, "M2.7 5.9 H13.9 V16.7 H2.7 Z"),
        objectShape(Slate, "M13.9 9.1 H17.4 L21 12.7 V16.7 H13.9 Z"),
        colorShape(Blue, "M15 10.3 H17 L19.5 12.9 H15 Z"),
        objectShape(Paper, "M8.5 16.9 A2 2 0 1 1 4.5 16.9 A2 2 0 1 1 8.5 16.9 Z M19.2 16.9 A2 2 0 1 1 15.2 16.9 A2 2 0 1 1 19.2 16.9 Z"),
        detail("M6.1 9.3 H10.6 M6.1 11.8 H8.8"),
    ),
    "快递保管" to miscArtwork(
        "parcel_locker",
        objectShape(Slate, "M3.6 3.3 H16.1 Q17.5 3.3 17.5 4.7 V20.5 H3.6 Z"),
        objectShape(Blue, "M5.3 5.2 H15.7 V9.2 H5.3 Z M5.3 11 H15.7 V14.8 H5.3 Z"),
        colorShape(Blue, "M5.5 16.4 H14.8 V18.8 H5.5 Z"),
        detail("M8 7.2 H10 M8 13 H10"),
        edge("M15.8 14.9 V13.9 A2.2 2.2 0 0 1 20.2 13.9 V14.9"),
        objectShape(Honey, "M14.5 15 H21.5 V19.5 Q21.5 20.4 20.7 20.4 H15.4 Q14.5 20.4 14.5 19.5 Z"),
        detail("M18 17.1 V18.4"),
    ),
    "数字藏品" to miscArtwork(
        "collectible_frame",
        objectShape(Lilac, "M3.5 4.2 H20.5 V19.8 H3.5 Z"),
        objectShape(Blue, "M6.1 6.9 H17.9 V17.1 H6.1 Z"),
        colorShape(Mint, "M6.8 15.1 L10 11.4 L12.7 14.2 L14.7 12.3 L17.2 15.4 V16.3 H6.8 Z"),
        colorShape(Honey, "M14.6 8.4 L15.1 9.8 L16.5 10.3 L15.1 10.8 L14.6 12.2 L14.1 10.8 L12.7 10.3 L14.1 9.8 Z"),
    ),
    "加密资产" to miscArtwork(
        "crypto_tokens",
        objectShape(Purple, "M10.9 9.4 A5.6 5.6 0 1 1 22.1 9.4 A5.6 5.6 0 1 1 10.9 9.4 Z"),
        detail("M16.1 6.7 L18.6 9.5 L16.1 12.3 L13.7 9.5 Z"),
        objectShape(Honey, "M2.2 13.7 A6.6 6.6 0 1 1 15.4 13.7 A6.6 6.6 0 1 1 2.2 13.7 Z"),
        colorShape(Paper, "M5.4 13.7 L8.8 9.6 L12.2 13.7 L8.8 17.8 Z"),
        detail("M8.8 9.6 V17.8 M5.4 13.7 H12.2", 0.9f),
    ),
    "捐款" to miscArtwork(
        "donation_box",
        objectShape(Jade, "M4 11.3 H20 V19.2 Q20 20.3 18.9 20.3 H5.1 Q4 20.3 4 19.2 Z"),
        objectShape(Mint, "M5.8 8.5 H18.2 L20 11.3 H4 Z"),
        edge("M8.5 10.2 H15.5", 1f),
        objectShape(Honey, "M11.8 3.1 A2.4 2.4 0 1 1 11.8 7.9 A2.4 2.4 0 1 1 11.8 3.1 Z"),
        colorShape(Paper, "M11.9 14.5 Q10.2 12.7 8.9 14.2 Q7.7 15.8 11.9 18.4 Q16.1 15.8 14.9 14.2 Q13.6 12.7 11.9 14.5 Z"),
    ),
    "水滴筹" to miscArtwork(
        "fundraising_drop",
        objectShape(Blue, "M12 2.8 C15.4 7.2 19.3 10.5 19.3 14.7 A7.3 7.3 0 0 1 4.7 14.7 C4.7 10.5 8.6 7.2 12 2.8 Z"),
        colorShape(Paper, "M12 12.8 Q9.4 10.3 8.1 12.9 Q6.9 15.1 12 18.4 Q17.1 15.1 15.9 12.9 Q14.6 10.3 12 12.8 Z"),
        detail("M7.4 10.7 Q8.1 9.1 9.6 7.9", 0.8f),
    ),
    "慈善" to miscArtwork(
        "helping_hand",
        objectShape(Coral, "M14.9 5.7 Q12.9 3.3 10.7 5 Q8.9 6.9 10.7 9 Q12.2 10.7 14.9 12.2 Q17.6 10.7 19.1 9 Q20.9 6.9 19.1 5 Q16.9 3.3 14.9 5.7 Z"),
        objectShape(Tan, "M5.2 14.6 L9 12.9 Q9.7 12.6 10.6 13 L14 14.7 Q15 15.2 14.7 16.2 L18.7 13.5 Q20 12.8 20.7 13.6 Q21.3 14.4 20.5 15.2 L16.6 18.6 Q15.8 19.3 14.5 19.3 H5.2 Z"),
        objectShape(Jade, "M2.8 14.4 H6.5 V20.1 H2.8 Z"),
        detail("M10.2 15.2 L12.5 16.4 Q13.8 17 14.7 16.2"),
    ),
    "罚款" to miscArtwork(
        "penalty_ticket",
        objectShape(Wine, "M5.6 3.3 H18.5 V21 L16.3 19.9 L14.1 21 L12 19.9 L9.8 21 L7.7 19.9 L5.6 21 Z"),
        objectShape(Paper, "M12 6.1 L16.2 13.4 H7.8 Z"),
        detail("M12 8.9 V10.4 M12 11.9 V12 M8.4 16.6 H15.5", 1f),
    ),
    "滞纳金" to miscArtwork(
        "overdue_hourglass",
        objectShape(Paper, "M6.8 5.1 H17.2 Q17.1 9 14.3 11.4 Q13.6 12 14.3 12.6 Q17.1 15 17.2 18.9 H6.8 Q6.9 15 9.7 12.6 Q10.4 12 9.7 11.4 Q6.9 9 6.8 5.1 Z"),
        colorShape(Honey, "M8.8 8.3 H15.2 Q14.6 9.7 12 11.4 Q9.4 9.7 8.8 8.3 Z M8.4 17.3 Q12 13.9 15.6 17.3 V18.1 H8.4 Z"),
        objectShape(Purple, "M5.8 3.8 H18.2 V5.5 H5.8 Z M5.8 18.5 H18.2 V20.2 H5.8 Z"),
    ),
    "赔偿" to miscArtwork(
        "compensation_transfer",
        objectShape(Mint, "M3.3 9.7 H17.5 V19.1 H3.3 Z"),
        colorShape(Paper, "M6.4 11.4 H14.5 Q14.5 13 16 13 V16 Q14.5 16 14.5 17.5 H6.4 Q6.4 16 4.9 16 V13 Q6.4 13 6.4 11.4 Z"),
        detail("M8.9 13.4 L10.4 15.1 L11.9 13.4 M10.4 15 V16.3"),
        objectShape(Honey, "M14.8 5.5 H18.1 V3.5 L22 7.2 L18.1 10.9 V8.9 H14.8 Z"),
    ),
    "备用金" to miscArtwork(
        "reserve_safe",
        objectShape(Slate, "M4 4.4 H20 V18.8 H4 Z"),
        objectShape(Blue, "M6.1 6.4 H17.9 V16.7 H6.1 Z"),
        objectShape(Honey, "M12 8.4 A3.2 3.2 0 1 1 12 14.8 A3.2 3.2 0 1 1 12 8.4 Z"),
        detail("M12 10.1 V13.1 M10.6 11.6 H13.4 M16.3 10.3 V12.9"),
        edge("M6 19 V20.3 M18 19 V20.3", 1.3f),
    ),
    "备忘支出" to miscArtwork(
        "expense_note",
        objectShape(Honey, "M4.7 4 H19.3 V15.2 L14.5 20 H4.7 Z"),
        objectShape(Paper, "M14.5 15.2 H19.3 L14.5 20 Z"),
        objectShape(Coral, "M8.6 3.7 A1.6 1.6 0 1 1 8.6 6.9 A1.6 1.6 0 1 1 8.6 3.7 Z"),
        detail("M8 9.5 H16 M8 12.1 H15 M8 14.7 H12.2"),
    ),
    "漏记补录" to miscArtwork(
        "restore_entry",
        objectShape(Lilac, "M4.4 5.4 H17.9 V20.2 H4.4 Z"),
        objectShape(Paper, "M6.4 7.2 H15.9 V18.2 H6.4 Z"),
        objectShape(Purple, "M8.2 4.1 H10 Q10.1 2.8 11.2 2.8 Q12.3 2.8 12.4 4.1 H14.1 V6.7 H8.2 Z"),
        detail("M8.7 10.2 H13.3 M8.7 13.2 H12.4 M8.7 16 H11.1"),
        objectShape(Mint, "M17.6 12.9 A4 4 0 1 1 17.6 20.9 A4 4 0 1 1 17.6 12.9 Z"),
        detail("M17.6 14.9 V18.9 M15.6 16.9 H19.6", 1.2f),
    ),
)

internal val miscIllustrationKinds: Map<String, String> = miscItems.mapValues { (_, item) -> item.kind }

internal val miscIllustrations: Map<String, List<IllustratedMarkerLayer>> =
    miscItems.values.associate { it.kind to it.layers } + (
        "misc_group" to listOf(
            objectShape(Slate, "M3.4 9.3 H20.6 V19.2 Q20.6 20.5 19.1 20.5 H4.9 Q3.4 20.5 3.4 19.2 Z"),
            objectShape(Blue, "M5.1 5.8 H18.9 Q20.1 5.8 20.8 7.1 L21.5 9.3 H2.5 L3.2 7.1 Q3.9 5.8 5.1 5.8 Z"),
            objectShape(Paper, "M8.8 12.4 H15.2 V16.7 H8.8 Z"),
            detail("M10.4 14.6 H13.6"),
            objectShape(Honey, "M10.2 4.9 V4.4 Q10.2 3.4 11.2 3.4 H12.8 Q13.8 3.4 13.8 4.4 V4.9 Z"),
        )
    )
