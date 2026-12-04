package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.graphics.Color

private val Cream = Color(0xFFFFE8B5)
private val Pearl = Color(0xFFF7F1E6)
private val Gold = Color(0xFFF2C670)
private val Amber = Color(0xFFD89A56)
private val Sand = Color(0xFFE4BA91)
private val Rose = Color(0xFFF1AA9E)
private val Coral = Color(0xFFD87868)
private val Brick = Color(0xFFB95758)
private val Lilac = Color(0xFFD2C2E7)
private val Violet = Color(0xFFA391C7)
private val Blue = Color(0xFF8CB7DB)
private val Denim = Color(0xFF648CB4)
private val Aqua = Color(0xFFB8DFE4)
private val Teal = Color(0xFF77AFBA)
private val Mint = Color(0xFFB8D9C3)
private val Leaf = Color(0xFF7BAA8F)
private val Slate = Color(0xFF788D9D)

private data class EntertainmentArtwork(
    val kind: String,
    val layers: List<IllustratedMarkerLayer>
)

private fun entertainment(kind: String, vararg layers: IllustratedMarkerLayer) =
    EntertainmentArtwork("entertainment_item_$kind", layers.toList())

private val entertainmentItems = linkedMapOf(
    "电影票" to entertainment(
        "movie_ticket",
        objectShape(Gold, "M3 6.1 H21 V9.5 A2.5 2.5 0 0 0 21 14.5 V17.9 H3 V14.5 A2.5 2.5 0 0 0 3 9.5 Z"),
        colorShape(Cream, "M5 7.5 H15.9 V16.5 H5 V15.3 Q7 12 5 8.7 Z"),
        objectShape(Brick, "M8.1 9.4 L13 12 L8.1 14.6 Z"),
        detail("M17.4 8.5 V9.4 M17.4 11.6 V12.4 M17.4 14.7 V15.5", 0.9f),
    ),
    "演出票" to entertainment(
        "performance_ticket",
        objectShape(Lilac, "M3.5 7.3 Q5 5 8.8 5 H20.1 V8.8 A2.3 2.3 0 0 0 20.1 13.4 V19 H3.9 V15 A2.3 2.3 0 0 0 3.9 10.4 Z"),
        colorShape(Violet, "M6.5 7.6 H15 V11.8 Q12.5 11 10.8 9.3 Q9.1 11 6.5 11.8 Z"),
        colorShape(Gold, "M10.8 11.4 L11.7 13 L13.5 13.3 L12.2 14.6 L12.5 16.4 L10.8 15.6 L9.2 16.4 L9.4 14.6 L8.1 13.3 L9.9 13 Z"),
        detail("M6.8 16.7 H14.6 M16.6 8 V9 M16.6 11.6 V12.6 M16.6 15.2 V16.2", 0.9f),
    ),
    "演唱会" to entertainment(
        "concert_stage",
        objectShape(Denim, "M3 5.8 L12 3.4 L21 5.8 V18.1 H3 Z"),
        colorShape(Violet, "M5.1 7.5 H18.9 V15.8 H5.1 Z"),
        colorShape(Cream, "M5.9 8.2 H7.1 L11.2 15.4 H7.2 Z M16.9 8.2 H18.1 L16.8 15.4 H12.8 Z"),
        objectShape(Rose, "M10.1 10.7 Q10.1 8.8 12 8.8 Q13.9 8.8 13.9 10.7 V12.3 Q13.9 14 12 14 Q10.1 14 10.1 12.3 Z"),
        edge("M12 14 V16.5 M10.1 16.5 H13.9 M2.5 19.5 H21.5", 1.2f),
    ),
    "话剧" to entertainment(
        "theatre_masks",
        objectShape(Violet, "M9.7 5.6 Q14.8 6.2 20.5 3.8 L20.8 11.5 Q20.3 15.5 16.6 16.8 Q12.8 17.7 10.5 13.8 Z"),
        detail("M14.2 8.5 L15.4 8.1 M17.5 7.6 L18.7 7.1 M15.1 12.5 Q16.2 11.2 17.9 11.8"),
        objectShape(Rose, "M3.2 7.8 Q7.8 10.4 13.4 8.2 L13 15.6 Q12.6 19.4 8 20.5 Q4 19.2 3.1 15.4 Z"),
        colorShape(Cream, "M4.2 8.8 Q6.5 10.1 8.7 10.2 L7.6 18.9 Q4.6 17.6 4.2 14.9 Z"),
        detail("M5.2 12.4 Q6.1 11.7 7.1 12.9 M9.4 12.9 Q10.5 11.8 11.5 12.1 M5.8 15.8 Q8.2 18 10.4 15.8"),
    ),
    "KTV" to entertainment(
        "karaoke_microphone",
        objectShape(Violet, "M5 15.8 L13 8.7 L16.8 12.6 L8.8 19.9 Q7.3 21.2 5.8 19.8 L4.8 18.8 Q3.8 17.5 5 15.8 Z"),
        objectShape(Rose, "M12.1 9.2 Q10.2 6.8 12.6 4.4 Q14.9 2 17.9 3.2 Q20.9 4.4 20.6 7.4 Q20.4 10.4 17.3 12.2 Q14.6 13.6 12.1 9.2 Z"),
        detail("M12.6 5.1 L18.5 10.1 M14.8 3.9 L19.8 8 M10.4 13.8 L11.5 15"),
        colorShape(Gold, "M3.9 8.5 L4.9 10.4 L7 10.7 L5.4 12.2 L5.8 14.2 L3.9 13.2 L2 14.2 L2.4 12.2 L0.9 10.7 L3 10.4 Z"),
    ),
    "桌游" to entertainment(
        "board_game",
        objectShape(Mint, "M3.4 6 L16.9 3.4 L20.9 17.6 L7.6 21 Z"),
        colorShape(Leaf, "M5.1 7 L7.5 6.5 L8.4 9.2 L6 9.7 Z M9 6.2 L11.8 5.6 L12.4 8.4 L9.8 9 Z M6.9 11.4 L9 10.9 L9.9 13.6 L7.7 14.1 Z M8.1 16 L10.4 15.4 L11.2 18.3 L8.9 18.9 Z"),
        objectShape(Rose, "M14.9 11.2 Q14.9 9.5 16.6 9.5 Q18.3 9.5 18.3 11.2 Q18.3 12.3 17.5 13 L19 16.6 H14.2 L15.7 13 Q14.9 12.3 14.9 11.2 Z"),
        objectShape(Pearl, "M5.2 12.7 Q5.2 11.8 6 11.8 H11.2 Q12 11.8 12 12.7 V17.7 Q12 18.6 11.2 18.6 H6 Q5.2 18.6 5.2 17.7 Z"),
        colorShape(Denim, "M6.6 13.3 H7.8 V14.5 H6.6 Z M9.3 15.9 H10.5 V17.1 H9.3 Z"),
    ),
    "密室逃脱" to entertainment(
        "escape_room",
        objectShape(Denim, "M5.1 3.1 H18.8 V20.9 H5.1 Z"),
        objectShape(Slate, "M7.7 5.4 L15.7 4.8 V19.5 L7.7 20.9 Z"),
        colorShape(Blue, "M9.2 6.5 L14.3 6.1 V18.4 L9.2 19.3 Z"),
        edge("M13.2 12.3 H14.2"),
        objectShape(Gold, "M17.6 9.9 Q20.3 9.9 20.3 12.2 Q20.3 13.9 18.8 14.5 V18.9 H17.1 V17.9 H15.9 V16.6 H17.1 V14.5 Q15.3 14 15.3 12.2 Q15.3 9.9 17.6 9.9 Z"),
        colorShape(Cream, "M17.1 11.5 H18.3 V12.7 H17.1 Z"),
    ),
    "剧本杀" to entertainment(
        "mystery_script",
        objectShape(Pearl, "M3 5.7 Q7.3 4.2 12 7 Q16.8 4.2 21 5.7 V17.5 Q16.9 16.2 12 19.4 Q7.4 16.2 3 17.5 Z"),
        colorShape(Lilac, "M12.7 7.7 Q16.9 5.7 19.6 6.7 V15.5 Q16.3 15 12.7 17.4 Z"),
        detail("M12 7.2 V18.8 M5.4 8.4 Q7.7 8.1 10 9.5 M5.4 11 Q7.8 10.7 10 12.1 M5.4 13.5 Q7.3 13.3 9.2 14.2"),
        objectShape(Coral, "M17.5 15.2 L21 18.7 L19.3 20.5 L15.8 16.9 Z"),
        objectShape(Aqua, "M18.9 13.2 A3.8 3.8 0 1 1 11.3 13.2 A3.8 3.8 0 1 1 18.9 13.2 Z"),
        colorShape(Pearl, "M13.1 11.7 Q14.1 10.2 15.8 10.8 Q14.2 11 13.7 12.3 Z"),
    ),
    "电玩城" to entertainment(
        "arcade_cabinet",
        objectShape(Coral, "M7.1 3 H17 L19.5 5.4 V12.1 L21 14.5 L19.4 21 H4.8 V13.7 L6.2 11.1 V4.7 Z"),
        objectShape(Pearl, "M7.3 4.5 H16.8 V6.7 H7.3 Z"),
        objectShape(Denim, "M7.4 8 H17.5 V12.6 H7.4 Z"),
        colorShape(Aqua, "M9.5 9.1 H12 V10.6 H9.5 Z M13.9 10.1 H15.8 V11.5 H13.9 Z"),
        colorShape(Brick, "M6.8 16 H18.3 L17.6 19.9 H6.8 Z"),
        detail("M6.6 14.6 H17.9 M9.9 17.7 H13.8"),
        colorShape(Gold, "M9 13.4 H10.4 V14.7 H9 Z M15.3 13.4 H16.7 V14.7 H15.3 Z"),
    ),
    "网吧" to entertainment(
        "internet_cafe",
        objectShape(Slate, "M3.1 4.7 H19.5 V15.3 H3.1 Z"),
        colorShape(Aqua, "M4.5 6.1 H18.1 V13.9 H4.5 Z"),
        edge("M10.7 15.4 V18 M7.7 18.3 H14 M2.6 20.1 H13.4", 1.3f),
        edge("M13.9 14.4 V12.8 Q13.9 9.1 17.6 9.1 Q21.4 9.1 21.4 12.8 V14.4", 1.35f),
        objectShape(Violet, "M13.2 13.3 H15.5 V17.3 H13.2 Z M19.7 13.3 H22 V17.3 H19.7 Z"),
        detail("M7.4 8.5 H11.5 M7.4 10.6 H10.2"),
    ),
    "棋牌室" to entertainment(
        "mahjong_cards",
        objectShape(Lilac, "M3.3 5.3 L10.6 3.3 L14.9 16.1 L7.5 18.4 Z"),
        colorShape(Coral, "M7.2 8.2 L8.3 6.1 L10.6 8.2 L9.5 10.6 Z"),
        objectShape(Mint, "M11.7 6.3 H19.8 Q21.4 6.3 21.4 7.9 V19.2 Q21.4 20.6 19.9 20.6 H11.7 Q10.3 20.6 10.3 19.1 V7.8 Q10.3 6.3 11.7 6.3 Z"),
        colorShape(Pearl, "M11.5 7.7 H20.1 V17.9 H11.5 Z"),
        colorShape(Leaf, "M13.2 9.3 H14.8 V15.9 H13.2 Z M16.7 9.3 H18.3 V15.9 H16.7 Z"),
        detail("M12.6 18.2 H19.1"),
    ),
    "台球室" to entertainment(
        "billiards",
        objectShape(Sand, "M2.7 6.7 H21.3 V18.7 H2.7 Z"),
        objectShape(Leaf, "M4.4 8.4 H19.6 V16.9 H4.4 Z"),
        colorShape(Slate, "M4.1 8.1 H6 V9.8 H4.1 Z M18 8.1 H19.9 V9.8 H18 Z M4.1 15.5 H6 V17.3 H4.1 Z M18 15.5 H19.9 V17.3 H18 Z"),
        objectShape(Coral, "M15.5 12.1 A1.7 1.7 0 1 1 12.1 12.1 A1.7 1.7 0 1 1 15.5 12.1 Z"),
        colorShape(Pearl, "M11.6 13.9 A1.3 1.3 0 1 1 9 13.9 A1.3 1.3 0 1 1 11.6 13.9 Z"),
        edge("M3.5 20 L9.4 14.7", 1.25f),
    ),
    "彩票" to entertainment(
        "scratch_ticket",
        objectShape(Cream, "M3.5 6.5 L20.3 4.2 L22 16.2 L5.2 18.9 Z"),
        colorShape(Gold, "M5 7.7 L19 5.6 L19.6 9.1 L5.5 11.1 Z"),
        colorShape(Lilac, "M6.7 12.6 L18.9 10.8 L19.4 14.5 L7.2 16.3 Z"),
        detail("M7.3 8.6 L12.9 7.8 M8.1 13.8 L10.8 13.4 M13 13.2 L15.5 12.8"),
        colorShape(Coral, "M13.7 4.6 L14.4 2 L15.4 4.3 L17.9 4.4 L16 5.9 L16.5 8.2 L14.4 7 L12.5 8.5 L12.8 6 L10.9 4.8 Z"),
    ),
    "双色球" to entertainment(
        "double_color_lottery",
        objectShape(Coral, "M14.2 10.2 A5.5 5.5 0 1 1 3.2 10.2 A5.5 5.5 0 1 1 14.2 10.2 Z"),
        objectShape(Blue, "M21 14.2 A5.2 5.2 0 1 1 10.6 14.2 A5.2 5.2 0 1 1 21 14.2 Z"),
        colorShape(Pearl, "M11.1 9.9 A2.45 2.45 0 1 1 6.2 9.9 A2.45 2.45 0 1 1 11.1 9.9 Z M18.2 14 A2.4 2.4 0 1 1 13.4 14 A2.4 2.4 0 1 1 18.2 14 Z"),
        detail("M7.9 9.2 H9.4 L8.7 10.7 M14.9 13.4 H16.4 L15.6 14.2 L16.4 14.4 L15 15"),
    ),
    "大乐透" to entertainment(
        "super_lotto",
        objectShape(Violet, "M5.2 15.6 H18.8 L20.2 19.9 H3.8 Z"),
        objectShape(Aqua, "M19.4 10 A7.4 7.4 0 1 1 4.6 10 A7.4 7.4 0 1 1 19.4 10 Z"),
        objectShape(Coral, "M11.6 12.4 A2.5 2.5 0 1 1 6.6 12.4 A2.5 2.5 0 1 1 11.6 12.4 Z"),
        objectShape(Blue, "M17.5 12.1 A2.3 2.3 0 1 1 12.9 12.1 A2.3 2.3 0 1 1 17.5 12.1 Z"),
        objectShape(Gold, "M14.3 7.2 A2.3 2.3 0 1 1 9.7 7.2 A2.3 2.3 0 1 1 14.3 7.2 Z"),
        detail("M9 18.5 H15 M11.5 6.8 H12.5"),
    ),
    "手游" to entertainment(
        "mobile_game",
        objectShape(Violet, "M7.1 3 H16.9 Q18.7 3 18.7 4.9 V19.1 Q18.7 21 16.9 21 H7.1 Q5.3 21 5.3 19.1 V4.9 Q5.3 3 7.1 3 Z"),
        colorShape(Aqua, "M6.9 5 H17.1 V17.7 H6.9 Z"),
        objectShape(Gold, "M9.8 10.3 H14.1 L15.7 12 L15.4 14.4 L14.1 14.4 L12.8 13.5 H11.2 L9.9 14.4 H8.5 L8.2 12 Z"),
        detail("M9.7 11.7 V13 M9.1 12.3 H10.4 M13.8 12.1 H14.3 M11 19.3 H13"),
    ),
    "端游" to entertainment(
        "desktop_game",
        objectShape(Denim, "M2.8 4.1 H21.2 V15.5 H2.8 Z"),
        colorShape(Violet, "M4.3 5.8 H19.7 V13.8 H4.3 Z"),
        colorShape(Gold, "M12.7 6.3 L8.4 10 H11.5 L10.6 13.4 L15.2 9.2 H12 Z"),
        edge("M12 15.5 V18.5 M8.1 19 H15.9"),
        objectShape(Aqua, "M3.4 18.5 H6.2 Q7.7 20 5.9 20.8 H3.2 Q2.1 19.9 3.4 18.5 Z"),
        detail("M4 19.7 H5.5"),
    ),
    "买断游戏" to entertainment(
        "purchased_game",
        objectShape(Violet, "M4.1 3.5 H15.6 L18.9 6.5 V20.6 H4.1 Z"),
        colorShape(Lilac, "M6 5.2 H15 V16.3 H6 Z"),
        colorShape(Rose, "M7.7 8.7 H13.7 V13.8 H7.7 Z"),
        colorShape(Cream, "M7.4 6.6 H13.8 V7.5 H7.4 Z"),
        objectShape(Mint, "M21.3 16.3 A4.1 4.1 0 1 1 13.1 16.3 A4.1 4.1 0 1 1 21.3 16.3 Z"),
        detail("M15.4 16.1 L16.7 17.4 L19.3 14.7", 1.2f),
    ),
    "卡带" to entertainment(
        "game_cartridge",
        objectShape(Slate, "M5.1 4.1 H18.9 L21 6.3 V18.7 L18.9 20.4 H5.1 L3 18.7 V6.3 Z"),
        objectShape(Mint, "M6 6.1 H18 V13.8 H6 Z"),
        colorShape(Cream, "M7.4 7.5 H16.6 V9.4 H7.4 Z"),
        colorShape(Gold, "M6 17 H7.9 V19.2 H6 Z M9.3 17 H11.2 V19.2 H9.3 Z M12.7 17 H14.6 V19.2 H12.7 Z M16.1 17 H18 V19.2 H16.1 Z"),
        detail("M7.7 11.6 H12.5"),
    ),
    "动漫周边" to entertainment(
        "anime_merch",
        edge("M8.1 9.1 V6.5 Q8.1 3 11.6 3 Q15.1 3 15.1 6.5 V9.1", 1.5f),
        objectShape(Lilac, "M5.5 8.1 H17.2 L19.6 20 H3.4 Z"),
        colorShape(Cream, "M11.5 11 L12.5 13.3 L15 13.5 L13.1 15.2 L13.7 17.6 L11.5 16.3 L9.4 17.6 L9.9 15.2 L8 13.5 L10.5 13.3 Z"),
        objectShape(Rose, "M18.7 7.2 L22 9.9 L19.7 13 L16.4 10.2 Z"),
        detail("M18.4 9.6 L19.2 10.2"),
    ),
    "手办" to entertainment(
        "display_figure",
        objectShape(Slate, "M5.6 18 H18.4 L20.3 20.7 H3.7 Z"),
        objectShape(Violet, "M8.9 10.3 H15.1 L16.6 14.7 L14 14.9 L13.9 18 H11.9 L11.8 15.6 L11.2 18 H9.5 L9.2 14.9 L7.1 14.7 Z"),
        objectShape(Cream, "M7.4 5.6 Q7.4 3 12 3 Q16.6 3 16.6 5.6 V8.5 Q16.3 11.4 12 11.4 Q7.7 11.4 7.4 8.5 Z"),
        colorShape(Coral, "M7.9 5.3 Q9.4 3.5 12 3.7 Q15.6 3.7 16.1 6.4 L14 5.7 L12.4 7 L10.9 5.7 L7.9 6.8 Z"),
        detail("M10 8.2 H10.5 M13.6 8.2 H14.1 M10.3 13 H13.7"),
    ),
    "模型" to entertainment(
        "scale_model",
        objectShape(Rose, "M4.1 12.2 L7.1 11.1 L9.5 7.2 H15.7 L18.2 10.5 L20.8 11.8 V16.2 H3.3 V13.3 Z"),
        colorShape(Aqua, "M9.7 8.3 H12 V11.1 H8.4 Z M13.2 8.3 H15.3 L17 11.1 H13.2 Z"),
        objectShape(Slate, "M9 16.6 A2.2 2.2 0 1 1 4.6 16.6 A2.2 2.2 0 1 1 9 16.6 Z M19.5 16.6 A2.2 2.2 0 1 1 15.1 16.6 A2.2 2.2 0 1 1 19.5 16.6 Z"),
        detail("M11 13.8 H13.4 M3 20.4 H21"),
    ),
    "拼装" to entertainment(
        "building_bricks",
        objectShape(Blue, "M3.3 11.8 L9.2 8.6 L16.8 12.1 V17.6 L10.5 21 L3.3 17.5 Z"),
        colorShape(Denim, "M10.5 15.1 L16.3 12.4 V17.1 L10.5 20.1 Z"),
        objectShape(Gold, "M10.1 6.6 L15.6 3.6 L21.4 6.3 V11.4 L15.6 14.4 L10.1 11.8 Z"),
        colorShape(Amber, "M15.6 9.5 L20.8 6.7 V11.1 L15.6 13.8 Z"),
        objectShape(Cream, "M13.6 5.5 V4.2 L16.5 2.7 L19.1 4.1 V5.4 L16.4 6.8 Z"),
        detail("M3.7 12 L10.5 15.1 V20.2 M10.4 7 L15.6 9.5 V13.7"),
    ),
    "其他娱乐" to entertainment(
        "leisure_wheel",
        edge("M10 14.9 L7 20.9 M14 14.9 L17 20.9 M4.3 21 H19.7", 1.45f),
        objectShape(Lilac, "M18.7 9.1 A6.7 6.7 0 1 1 5.3 9.1 A6.7 6.7 0 1 1 18.7 9.1 Z"),
        colorShape(Aqua, "M17.2 9.1 A5.2 5.2 0 1 1 6.8 9.1 A5.2 5.2 0 1 1 17.2 9.1 Z"),
        detail("M7.6 5.3 L16.4 12.9 M7.6 12.9 L16.4 5.3 M12 3.9 V14.3"),
        objectShape(Gold, "M13.5 9.1 A1.5 1.5 0 1 1 10.5 9.1 A1.5 1.5 0 1 1 13.5 9.1 Z"),
        objectShape(Coral, "M3.2 8.3 H6.3 L5.8 11.3 H3.7 Z M17.7 8.3 H20.8 L20.3 11.3 H18.2 Z"),
    ),
    "手工" to entertainment(
        "handcraft_beads",
        objectShape(Aqua, "M3.5 7.2 L14.9 4.8 L20.4 15.7 L8.6 20.6 Z"),
        colorShape(Teal, "M3.5 7.2 V10 L8.6 22 L20.4 17.3 V15.7 L8.6 20.6 Z"),
        colorShape(Rose, "M8.4 9.5 L10.8 8.9 L11.8 11 L9.4 11.7 Z M12.8 8.5 L15.2 7.9 L16.2 10.1 L13.8 10.8 Z M8 13.2 L10.4 12.5 L11.4 14.7 L9 15.5 Z M13.4 12 L15.8 11.3 L16.9 13.5 L14.5 14.2 Z"),
        colorShape(Gold, "M10.4 10.9 L13.2 10.1 L14.4 12.6 L11.7 13.5 Z"),
        colorShape(Leaf, "M12.1 14.3 L14.2 13.6 L15.2 15.8 L13 16.6 Z"),
        edge("M18.1 5.3 L21.2 10.4 L19.8 11.4", 1.2f),
    ),
)

private val entertainmentGroup = listOf(
    objectShape(Gold, "M12.2 4.3 L20.3 2.7 L21.7 10.3 L13.6 11.8 Z"),
    detail("M14.3 5.6 L18.8 4.7 M14.9 8 L18.9 7.3", 0.9f),
    objectShape(Violet, "M6.4 8 H16.5 Q19.2 8 20.1 11.4 L21.3 16.2 Q22 19.4 19.9 20.1 Q18.4 20.7 16.8 18.6 L14.8 16.4 H9.1 L7.2 18.6 Q5.5 20.7 4 20.1 Q1.9 19.4 2.6 16.2 L3.8 11.4 Q4.7 8 6.4 8 Z"),
    colorShape(Lilac, "M6.7 9.5 H16.2 Q18.1 9.5 18.8 11.7 L19.7 15.4 L16.6 14.2 H7.2 L4.2 15.4 L5.1 11.7 Q5.7 9.5 6.7 9.5 Z"),
    edge("M8.2 10.9 V14.9 M6.2 12.9 H10.2", 1.25f),
    colorShape(Coral, "M14.4 11.5 A1 1 0 1 1 16.4 11.5 A1 1 0 1 1 14.4 11.5 Z"),
    colorShape(Gold, "M16.4 13.7 A1 1 0 1 1 18.4 13.7 A1 1 0 1 1 16.4 13.7 Z"),
)

internal val entertainmentIllustrationKinds: Map<String, String> =
    entertainmentItems.mapValues { (_, item) -> item.kind }

internal val entertainmentIllustrations: Map<String, List<IllustratedMarkerLayer>> =
    entertainmentItems.values.associate { item -> item.kind to item.layers } +
        ("entertainment_group" to entertainmentGroup)

internal val refinementIllustrationKinds: Map<String, Map<String, String>> = mapOf(
    "fashion" to mapOf("罩衫" to "refined_summer_cover_up", "内衣" to "refined_camisole"),
    "meals" to mapOf("凉皮" to "refined_liangpi_ribbons"),
)

internal val refinementIllustrations: Map<String, List<IllustratedMarkerLayer>> = linkedMapOf(
    "refined_summer_cover_up" to listOf(
        objectShape(Aqua, "M8.1 4.2 L10.6 3.6 Q12 5.2 13.4 3.6 L15.9 4.2 L18.7 6.8 L21.8 15.9 L18.8 17.5 L16.8 12.2 Q17.1 16.5 18.3 20 Q15 20.9 12 19 Q9 20.9 5.7 20 Q6.9 16.5 7.2 12.2 L5.2 17.5 L2.2 15.9 L5.3 6.8 Z"),
        colorShape(Pearl, "M10.1 5 L11.8 7.1 Q11.6 13.4 9.1 18.7 Q10.6 18.5 12 17.5 Q13.4 18.5 14.9 18.7 Q12.4 13.4 12.2 7.1 L13.9 5 Q12 5.9 10.1 5 Z"),
        colorShape(Teal, "M3.2 15.3 L5.5 16.5 L5.1 17.1 L2.9 16 Z M20.8 15.3 L18.5 16.5 L18.9 17.1 L21.1 16 Z"),
        detail("M9.6 5 Q11.6 6.9 11.7 9.5 Q11.4 14.6 9.1 18.7 M14.4 5 Q12.4 6.9 12.3 9.5 Q12.6 14.6 14.9 18.7 M6 7.9 L4.8 12 M18 7.9 L19.2 12", 0.9f),
    ),
    "refined_camisole" to listOf(
        edge("M7.2 7.2 L7.5 4 Q7.7 2.5 9.2 2.9 L10.2 7.3 M16.8 7.2 L16.5 4 Q16.3 2.5 14.8 2.9 L13.8 7.3", 1.25f),
        objectShape(Rose, "M6.8 7.2 Q9.5 6.1 12 8.6 Q14.5 6.1 17.2 7.2 L16.9 12.7 L18.2 19.9 Q12 21.8 5.8 19.9 L7.1 12.7 Z"),
        colorShape(Cream, "M7.4 7.8 Q9.5 7.1 12 9.6 Q14.5 7.1 16.6 7.8 L16.6 9 Q14.4 8.3 12 10.6 Q9.6 8.3 7.4 9 Z"),
        colorShape(Coral, "M6.6 18.6 Q12 20.1 17.4 18.6 L17.6 19.4 Q12 21 6.4 19.4 Z"),
        detail("M8.9 12 L8.2 16.6 M15.1 12 L15.8 16.6", 0.85f),
    ),
    "refined_liangpi_ribbons" to listOf(
        objectShape(Blue, "M21.2 13.2 Q21.5 16.9 17.7 19 Q15.3 20.3 12 20.3 Q8.7 20.3 6.3 19 Q2.5 16.9 2.8 13.2 Z"),
        objectShape(Pearl, "M21.5 12.9 A9.5 4.1 0 1 1 2.5 12.9 A9.5 4.1 0 1 1 21.5 12.9 Z"),
        colorShape(Coral, "M3.9 13.1 Q5.8 12.3 7.5 12.6 Q11.8 13.2 13.7 12.2 Q16.8 11.3 20 13 Q18.6 16 12 16 Q5.8 16 3.9 13.1 Z"),
        objectShape(Cream, "M5.8 10.9 Q3.9 8.8 6.3 8.3 L17.9 9.1 Q20 9.2 19 11.1 L16.4 12.1 Q9.5 11 8.4 12.2 Z"),
        objectShape(Pearl, "M4.9 12.6 Q9.6 9.9 15.8 10.8 L18.2 12.5 Q11.7 11.6 7.3 14.4 Z"),
        objectShape(Cream, "M9.3 13.9 Q13.1 11.9 18.5 12.9 L19.6 14.3 Q15.3 14.1 12 15.6 Z"),
        colorShape(Leaf, "M7.2 9 L11.1 7.2 L12 8.1 L8.3 10 Z M12.3 8.5 L16 7.2 L16.6 8.2 L13.1 9.5 Z M13 12.9 L16.5 11.4 L17.2 12.2 L13.7 13.8 Z"),
        colorShape(Brick, "M8 12.7 L8.9 12.2 L9.3 13 L8.5 13.5 Z M16.9 14.4 L17.8 14.1 L18.3 14.8 L17.3 15.2 Z"),
    ),
)
