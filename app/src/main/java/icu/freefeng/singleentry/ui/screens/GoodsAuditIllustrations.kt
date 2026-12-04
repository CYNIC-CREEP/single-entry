package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.graphics.Color

private val Cream = Color(0xFFFFF0D2)
private val Gold = Color(0xFFE9BB69)
private val Tan = Color(0xFFC99164)
private val Coral = Color(0xFFE69B93)
private val Rose = Color(0xFFC6798C)
private val Mint = Color(0xFFB4D7BD)
private val Green = Color(0xFF80AD8F)
private val Blue = Color(0xFFA6C9DD)
private val Slate = Color(0xFF799BB4)
private val Lilac = Color(0xFFC7B5DB)

private data class GoodsAuditArtwork(val kind: String, val layers: List<IllustratedMarkerLayer>)

private fun goodsArtwork(kind: String, vararg layers: IllustratedMarkerLayer) =
    GoodsAuditArtwork("goods_audit_$kind", layers.toList())

private val goodsAuditArtwork = mapOf(
    "multi:meals:轻食沙拉" to goodsArtwork(
        "salad",
        objectShape(Mint, "M4 11 Q2.5 7 6 7 Q6 3.8 9.2 5.3 Q11 2.7 13.7 5.1 Q16.8 3.2 17.9 6.4 Q21 6.6 20 11 Z"),
        colorShape(Coral, "M8.5 8.2 A1.4 1.4 0 1 0 5.7 8.2 A1.4 1.4 0 1 0 8.5 8.2 Z M17.8 7.9 A1.3 1.3 0 1 0 15.2 7.9 A1.3 1.3 0 1 0 17.8 7.9 Z"),
        objectShape(Blue, "M3 11.2 H21 Q19.7 18.9 15 20 H9 Q4.3 18.9 3 11.2 Z"),
        detail("M7.1 15 H16.9"),
    ),
    "multi:meals:三明治" to goodsArtwork(
        "sandwich",
        objectShape(Tan, "M3.3 15.4 L17.1 18.9 Q18.7 19.3 20.1 18.3 L20.7 16.4 L7.4 13.8 Z"),
        objectShape(Green, "M3.3 13.1 L7.3 12 L20.8 15.2 L19.6 17 L16.3 16.5 L14.8 16.8 L11.9 15.6 L9.9 15.8 L7.3 14.7 L5.7 15 Z"),
        objectShape(Cream, "M3.5 12.2 L7.9 5.5 Q9 4.2 10.4 4.9 L20.5 13.1 Q21.8 14.4 19.7 14.8 L17.3 15.3 Z"),
        detail("M7.5 11.3 L9.1 8.8 M10.2 11.2 L12.3 12"),
    ),
    "multi:drinks:酒饮" to goodsArtwork(
        "wine",
        objectShape(Green, "M5.2 3.1 H8.4 V7 Q8.5 8.4 9.7 9.3 Q10.5 10 10.5 11.6 V19.1 Q10.5 20.3 9.3 20.3 H4.3 Q3.1 20.3 3.1 19.1 V11.6 Q3.1 10 3.9 9.3 Q5.1 8.4 5.2 7 Z"),
        colorShape(Cream, "M4.2 12.2 H9.4 V16.7 H4.2 Z"),
        objectShape(Cream, "M13.1 7.4 H20.5 L20 11.9 Q19.6 14.6 16.8 14.6 Q14 14.6 13.6 11.9 Z"),
        colorShape(Rose, "M13.9 10.8 H19.7 L19.5 12 Q19 14 16.8 14 Q14.6 14 14.1 12 Z"),
        edge("M16.8 14.6 V19.7 M14.3 19.7 H19.3"),
    ),
    "multi:groceries:面粉" to goodsArtwork(
        "flour",
        objectShape(Cream, "M6.7 4.4 H17.3 L16.3 8.1 Q18.3 9.4 19.2 12.3 L20.5 18.7 Q20.7 20.1 19.1 20.1 H4.9 Q3.3 20.1 3.5 18.7 L4.8 12.3 Q5.7 9.4 7.7 8.1 Z"),
        edge("M7.2 7.4 H16.8"),
        objectShape(Blue, "M7.5 11.5 H16.5 V17.1 H7.5 Z"),
        colorShape(Cream, "M9 15.5 Q9.5 14.2 10.7 14.2 Q12.3 12.4 13.8 14.6 Q15 14.3 15.2 15.5 Z"),
    ),
    "multi:groceries:杂粮" to goodsArtwork(
        "mixed_grains",
        objectShape(Tan, "M5.3 10.9 Q6.4 7.1 9.2 7.4 Q10.5 5.2 12.6 6.7 Q15 5.8 16.3 8 Q18.8 7.9 19.2 10.9 Z"),
        colorShape(Cream, "M7.2 9.4 Q8 8 9.4 8.7 Q9.7 9.7 8.4 9.9 Z M12.5 8.8 Q12 7.8 13.6 7.8 Q15 8.1 14.3 9.2 Z"),
        colorShape(Rose, "M10 10.5 Q10.8 8.9 12 9.6 Q12.4 10.6 11.1 10.8 Z M15.8 10.5 Q15.9 9.2 17.4 9.2 Q18.2 9.7 17.4 10.5 Z"),
        objectShape(Gold, "M3 11 H21 Q20.4 16.5 16.4 18.8 H7.6 Q3.6 16.5 3 11 Z"),
        edge("M8.8 20.1 H15.2"),
    ),
    "multi:fresh:排骨" to goodsArtwork(
        "pork_ribs",
        objectShape(Coral, "M4.3 8.4 Q6.1 3.4 10.3 4.7 L19.5 8 Q21.5 9.1 20.5 12 L17.5 16.5 L4.5 12.5 Q2.6 11.8 4.3 8.4 Z"),
        objectShape(Cream, "M5.4 12.7 L7.5 13.4 L6.9 15.5 Q7.5 16.7 6.6 17.4 Q5.5 18 4.7 17 Q3.3 16.8 3.7 15.5 Q4 14.6 5 14.5 Z"),
        objectShape(Cream, "M10.2 14.2 L12.4 14.9 L11.7 17.1 Q12.1 18.5 10.8 18.9 Q9.8 19.1 9.2 18.3 Q8 17.8 8.6 16.8 Q9 16.1 9.6 16 Z"),
        objectShape(Cream, "M15 15.8 L17.3 16.5 L16.6 18.6 Q17.1 19.8 16 20.2 Q15 20.7 14.2 19.8 Q13.1 19.5 13.5 18.4 Q13.8 17.5 14.5 17.5 Z"),
        detail("M7 7.5 L18.4 10.9 M8.8 9.5 L8.2 11.8 M13 10.8 L12.5 13"),
    ),
    "multi:fresh:鲜鸡腿" to goodsArtwork(
        "raw_drumstick",
        objectShape(Cream, "M13.4 13.7 L15.2 11.9 L18 15.7 Q19.5 15.3 19.8 16.7 Q20.9 17.6 20.2 18.9 Q19.2 20 18.2 19.4 Q16.8 19.5 16.7 18.1 Z"),
        objectShape(Coral, "M4 9.5 Q4.2 5 8.3 4.1 Q12.1 3.1 14.4 6.4 Q16.5 9.4 14.9 12.7 Q13.7 14.9 11.4 14.6 Q8 16 5.5 13.5 Q3.8 12 4 9.5 Z"),
        colorShape(Cream, "M6.1 8.6 Q7 5 10.8 5.7 Q9.3 6.3 8.5 7.8 Q7.5 9.1 6.1 8.6 Z"),
        detail("M7.2 11.5 Q9.8 13.2 12.2 11.4"),
    ),
    "multi:fresh:鲜鸡翅" to goodsArtwork(
        "raw_wing",
        objectShape(Coral, "M3.6 15.9 Q3.5 12.4 7.4 8.9 Q8.3 5.8 11.5 5.3 Q15.3 5 16.1 8.3 L20.2 10.3 Q21.8 11.4 20.7 13.1 Q19.8 14.4 18 13.6 L14.9 12.1 Q12.8 15.8 8.9 16.1 L6.3 19.5 Q4.6 20.1 4.8 18.1 Z"),
        colorShape(Cream, "M13.8 9 L19.9 11.2 Q21 12.7 19.1 13 L15.1 10.8 Z"),
        detail("M9.2 9.6 Q11.3 9.1 12.8 10.6 M5.5 15.5 L8.7 13.4 M8.9 16.2 L10.5 14.1"),
    ),
    "multi:home_daily:纸尿裤" to goodsArtwork(
        "diaper",
        objectShape(Blue, "M3.5 5.3 Q12 6.8 20.5 5.3 L20.1 10.2 Q16.9 10.8 16.4 13.3 L15.3 18.2 Q12 20.1 8.7 18.2 L7.6 13.3 Q7.1 10.8 3.9 10.2 Z"),
        objectShape(Cream, "M4.5 6.8 Q12 8.2 19.5 6.8 L19.2 9.2 Q16 9.7 15.3 12.3 L14.3 17.1 Q12 18.4 9.7 17.1 L8.7 12.3 Q8 9.7 4.8 9.2 Z"),
        colorShape(Mint, "M9.5 10.5 H14.5 V12.9 Q14.5 14.6 12 15.6 Q9.5 14.6 9.5 12.9 Z"),
        detail("M6.5 8.5 L8.3 8.8 M15.7 8.8 L17.5 8.5", 0.8f),
    ),
    "multi:home_daily:垃圾桶" to goodsArtwork(
        "waste_bin",
        edge("M9.1 5.8 V3.9 H14.9 V5.8"),
        objectShape(Slate, "M5.5 8 H18.5 L17.4 19.5 Q17.3 20.3 16.4 20.3 H7.6 Q6.7 20.3 6.6 19.5 Z"),
        objectShape(Blue, "M4.6 5.9 H19.4 Q20.3 5.9 20.3 6.9 V8.1 H3.7 V6.9 Q3.7 5.9 4.6 5.9 Z"),
        detail("M9.3 10.7 L9.7 17.7 M12 10.7 V17.7 M14.7 10.7 L14.3 17.7"),
    ),
    "multi:home_daily:牙线" to goodsArtwork(
        "dental_floss",
        objectShape(Mint, "M4.2 11.1 H15.9 Q17.3 11.1 17.3 12.7 V19 Q17.3 20.4 15.8 20.4 H4.2 Q2.7 20.4 2.7 19 V12.7 Q2.7 11.1 4.2 11.1 Z"),
        objectShape(Cream, "M3.6 11.1 L5.2 7.5 H14 L15.8 11.1 Z"),
        edge("M10.7 7.6 Q10.5 3.4 15.4 4.3 Q18.5 4.5 18 7.3 Q17.5 9.7 20.8 9.6", 1.1f),
        detail("M6.4 15.5 H13.7 M8 17.4 H12.2", 0.9f),
    ),
    "multi:home_daily:洗衣粉" to goodsArtwork(
        "laundry_powder",
        objectShape(Lilac, "M5.5 4.5 H16.2 L19.4 7.4 V19.4 Q19.4 20.2 18.4 20.2 H5.5 Q4.5 20.2 4.5 19.4 V5.5 Q4.5 4.5 5.5 4.5 Z"),
        colorShape(Blue, "M16.3 5.8 L18.4 7.8 V19.3 H16.3 Z"),
        objectShape(Cream, "M6.5 8.5 H14.5 V16.8 H6.5 Z"),
        detail("M10.5 10.1 V14.7 M8.2 12.4 H12.8 M6.3 6.5 H14.6", 0.9f),
    ),
    "multi:appliances:椅子" to goodsArtwork(
        "chair",
        objectShape(Mint, "M6.2 4.2 H11.4 Q12.5 4.2 12.5 5.4 V13 H6.2 Q5.1 13 5.1 11.8 V5.4 Q5.1 4.2 6.2 4.2 Z"),
        objectShape(Tan, "M5.6 12.4 H17.2 Q18.7 12.4 19.3 14.1 L19.7 15.1 H5.1 Z"),
        edge("M6.6 15.3 L6.1 20 M17.9 15.3 L18.5 20 M7.1 17.7 H17.7", 1.35f),
        detail("M7.2 6.5 V10.7 M10.1 6.5 V10.7", 0.85f),
    ),
    "multi:appliances:洗碗机" to goodsArtwork(
        "dishwasher",
        objectShape(Slate, "M4.8 3.9 H19.2 Q20.1 3.9 20.1 4.9 V19.4 Q20.1 20.4 19.2 20.4 H4.8 Q3.9 20.4 3.9 19.4 V4.9 Q3.9 3.9 4.8 3.9 Z"),
        objectShape(Blue, "M5.4 9.2 H18.6 V18.6 H5.4 Z"),
        colorShape(Cream, "M7 15.7 Q7 12 9.7 12 Q12.4 12 12.4 15.7 Z M12.3 15.7 Q12.3 11.7 15.2 11.7 Q18 11.7 18 15.7 Z"),
        detail("M6.2 16.1 H17.9 M6.1 6.5 H10.8 M15 6.5 H15.2 M17.5 6.5 H17.7"),
    ),
    "multi:fashion:防晒" to goodsArtwork(
        "sunscreen",
        objectShape(Coral, "M7 4.2 H17 L16.1 15.1 Q16 16 14.8 16 H9.2 Q8 16 7.9 15.1 Z"),
        objectShape(Cream, "M8.8 16.1 H15.2 V20 H8.8 Z"),
        colorShape(Gold, "M13.8 10.1 A1.8 1.8 0 1 1 10.2 10.1 A1.8 1.8 0 1 1 13.8 10.1 Z"),
        detail("M12 7.1 V7.5 M12 12.7 V13.1 M9 10.1 H9.5 M14.5 10.1 H15 M10 8.2 L10.3 8.5 M13.7 11.8 L14 12.1", 0.75f),
    ),
    "multi:fashion:衣物洗护" to goodsArtwork(
        "garment_care",
        objectShape(Blue, "M8.7 6.8 Q12 7.2 15.3 6.8 L20.8 10 L18.5 14 L16.3 12.8 V20 H7.7 V12.8 L5.5 14 L3.2 10 Z"),
        edge("M10.7 5.9 Q10.7 4.7 12 4.7 Q13 4.7 13 3.8 Q13 2.8 12 2.8", 1.05f),
        objectShape(Mint, "M13.8 14.6 L16 12.9 L17.7 14.6 V18.3 L15.1 20 L13 17.9 Z"),
        detail("M14.6 16.7 L15.3 17.4 L16.6 15.9", 0.85f),
    ),
    "multi:digital:打印机" to goodsArtwork(
        "printer",
        objectShape(Cream, "M6.5 3.8 H17.5 V10.8 H6.5 Z"),
        objectShape(Slate, "M4.3 8.9 H19.7 Q21 8.9 21 10.2 V16.4 H3 V10.2 Q3 8.9 4.3 8.9 Z"),
        objectShape(Cream, "M6.7 13.7 H17.3 V20.3 H6.7 Z"),
        detail("M8.6 16.1 H15.4 M8.6 18.3 H13.5 M17.8 11.4 H19", 0.9f),
    ),
)

internal val goodsAuditIllustrationKinds = goodsAuditArtwork.mapValues { (_, artwork) -> artwork.kind }
internal val goodsAuditIllustrations = goodsAuditArtwork.values.associate { it.kind to it.layers }
