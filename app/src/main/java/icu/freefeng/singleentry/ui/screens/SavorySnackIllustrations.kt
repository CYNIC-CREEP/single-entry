package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.graphics.Color

private val Cream = Color(0xFFFFF3DA)
private val PaleGold = Color(0xFFF6D68B)
private val Gold = Color(0xFFEDB668)
private val Toast = Color(0xFFD58C4C)
private val Brown = Color(0xFFAA6049)
private val Brick = Color(0xFFC76655)
private val Coral = Color(0xFFE9937B)
private val Pink = Color(0xFFF2B2A6)
private val Green = Color(0xFF79A58A)
private val Mint = Color(0xFFBCDDC3)
private val Aqua = Color(0xFFACD5D7)
private val Blue = Color(0xFF8BAFC9)
private val Lilac = Color(0xFFD2BDE2)
private val Slate = Color(0xFFC5D7DA)

private data class SavorySnackArtwork(val kind: String, val layers: List<IllustratedMarkerLayer>)

private fun snack(kind: String, vararg layers: IllustratedMarkerLayer) =
    SavorySnackArtwork("snack_$kind", layers.toList())

private val savorySnacks = mapOf(
    "锅巴" to snack(
        "scorched_rice",
        objectShape(Toast, "M4.5 8.5 L14.6 5.6 L20.7 8.3 L20 15.6 L14.8 19.4 L5.6 17.1 L3.8 13 Z"),
        objectShape(Gold, "M3.2 5.1 L7.4 3.9 L16 4.5 L18.8 7.5 L18.1 13.4 L14 15.5 L4.4 14.1 L3 11 Z"),
        colorShape(Cream, "M5.5 6.5 L8 5.5 L11.4 6.2 L10.2 7.6 L6.4 8.5 Z M12.6 10.3 L15.4 9.1 L16.2 10.6 L15.4 12.5 L12.6 12.8 Z"),
        detail("M6 10.8 L7.2 11.6 M10 9.5 H10.7 M13 7.4 L14.6 7.8 M7.5 13 L8.8 13.4 M15.8 16.4 L17.4 15.5")
    ),
    "米饼" to snack(
        "rice_cracker",
        objectShape(Gold, "M6.4 14.3 Q6.4 7.3 13.5 6.8 Q20.5 6.7 21.2 13.4 Q21.3 20.1 14.4 20.8 Q7.2 21 6.4 14.3 Z"),
        objectShape(PaleGold, "M2.9 10.7 Q3.2 4.4 9.5 3.6 Q16.5 3.1 17.4 9.7 Q18 16.3 11.3 17.6 Q4.4 18.6 2.9 10.7 Z"),
        colorShape(Cream, "M5 9.3 Q6.3 5.5 10.2 5.5 Q13 5.3 14.5 7.5 Q12.1 6.4 10.2 8.2 Q7.7 10 5 9.3 Z"),
        detail("M7 12.2 L7.9 12.8 M10.2 9.9 H11 M12.4 13.6 L13.3 12.9 M8.7 15.1 H9.4 M17.8 16.3 L18.7 15.7")
    ),
    "虾条" to snack(
        "shrimp_sticks",
        objectShape(Coral, "M5.2 12.9 L4.6 5.3 Q4.6 4 5.9 3.8 Q7.1 3.7 7.4 5 L8.5 12.9 Z"),
        objectShape(PaleGold, "M9.3 12.7 L9.8 3.8 Q9.9 2.7 11.3 2.7 Q12.9 2.8 12.8 4.2 L12.7 12.7 Z"),
        objectShape(Coral, "M14 13 L16.5 5 Q17 3.8 18.4 4.3 Q19.6 4.8 19.1 6 L17.6 13 Z"),
        objectShape(Blue, "M4 10.7 H20 L17.8 20.8 H6.2 Z"),
        colorShape(Cream, "M7.9 14.6 H16.1 L15.3 17.5 H8.7 Z"),
        detail("M9.6 16.2 H14.4 M5.9 6.8 L6.4 9 M11.2 6.2 L11.1 8.8 M17.3 7.3 L16.7 9.7")
    ),
    "虾片" to snack(
        "shrimp_crisps",
        objectShape(Pink, "M5 13 Q2.2 8.1 5.8 5.4 Q9 3 13.2 6.6 Q15.5 10 12.6 14 L10 16.9 Z"),
        objectShape(PaleGold, "M9.7 14.8 Q8.6 9.7 12.7 7.5 Q16.8 5.1 20 8.1 Q22.9 11.2 19.3 16.5 L15.7 19.1 Z"),
        objectShape(Cream, "M3.4 16.2 Q4.3 12.3 8.1 12.2 Q11.7 11.6 14.7 14.2 Q17 16.8 15.2 19.3 L10.8 20.4 L5.5 19.9 Z"),
        detail("M6.4 7.5 Q9 6.1 10.2 8.5 M14.7 9.7 Q17.4 8.6 18.9 10.3 M5.9 16.7 Q8.8 14.8 12.7 16.9")
    ),
    "爆米花" to snack(
        "popcorn",
        objectShape(PaleGold, "M4.4 11.4 Q2.8 9 5.5 7.8 Q4.6 5.1 7.6 4.7 Q9 3.2 10.9 5 Q12.6 2.3 14.8 4.5 Q17.6 3.7 18.3 6.6 Q21.5 7.2 20.6 10 Q21.6 11.4 19.3 12.3 H5.6 Z"),
        objectShape(Coral, "M4.1 11.1 H20 L17.8 21.1 H6.2 Z"),
        colorShape(Cream, "M7.4 11.8 H9.5 L10.3 20.2 H8.4 Z M14.6 11.8 H16.7 L15.6 20.2 H13.8 Z"),
        detail("M7.8 7 Q9.3 6.9 9.7 8.5 M13 6.6 Q14.7 6.4 15.4 8 M17.3 9.3 H18.6")
    ),
    "干脆面" to snack(
        "crunchy_noodles",
        objectShape(Green, "M4 3.7 H20 L19.1 6 L20 18 L19.9 20.6 H4.1 V18 L5 6.1 Z"),
        colorShape(Mint, "M5 4.4 H19 L18.4 6.3 H5.6 Z M5 18 H19 V19.7 H5 Z"),
        objectShape(PaleGold, "M7.1 8 L16.7 7.1 L17 16.2 L7.4 17 Z"),
        detail("M8.6 10.7 Q9.5 9.1 10.4 10.5 T12.5 10.3 T14.4 10.1 L15.6 9.6 M8.7 13.7 Q9.6 12.1 10.6 13.5 T12.6 13.3 T14.8 13 L15.7 12.6")
    ),
    "素毛肚" to snack(
        "plant_tripe",
        objectShape(Brick, "M8.2 6.1 L16.2 3.3 L20.6 6.7 L19.4 11.3 L20.2 15.4 L14.6 19.7 L8.1 17.6 Z"),
        objectShape(Coral, "M3.3 8.3 L8.2 4.8 L14 6.4 L15.4 10.4 L13.9 13.4 L13 18.7 L7.5 20.3 L3.9 16.9 L4.4 13 Z"),
        colorShape(Pink, "M4.7 8.9 L8.5 6.3 L12.9 7.2 L13.4 9.7 L8.3 10.7 L5.2 12 Z M15.4 5.3 L17.3 4.8 L19.2 7.4 L18.7 9.2 L16 9.8 Z"),
        detail("M6.1 9.2 L7.2 17.5 M8.6 7.7 L9.7 18.1 M11.6 8.4 L12 14.2 M16 11.9 L16.4 16.4 M18.2 11.1 L18.2 14.6")
    ),
    "魔芋零食" to snack(
        "konjac_snack",
        objectShape(Aqua, "M5.8 3.4 H19 L18.5 7.2 L20.4 19.9 Q20.6 21 19.3 21 H4.8 Q3.5 21 3.9 19.8 L5.7 7.2 Z"),
        colorShape(Mint, "M5.3 14.2 Q9.2 11.2 13 14.2 Q16.1 16.3 18.8 14.2 L19.4 19.9 H4.7 Z"),
        objectShape(Cream, "M7.4 7.1 H16.6 L17.6 15.6 H6.6 Z"),
        detail("M6.1 5.3 H18.6 M8.3 11 Q8.8 8.9 11.6 9.1 Q14.4 9.3 13.2 11 Q12.4 12 10.2 11.9 Q8.8 12 9.8 13.2 Q11.6 14.4 14.7 12.1")
    ),
    "豆干" to snack(
        "dried_tofu",
        objectShape(Brown, "M9.7 5.5 L17.8 3.7 L21 6.9 V13.3 L13.1 15.4 L9.7 12.2 Z"),
        colorShape(Gold, "M11 6.2 L17.7 4.7 L19.9 6.9 L13.2 8.5 Z"),
        objectShape(Toast, "M2.8 10.7 L10 8.7 L15.3 12.2 V18.2 L7 20.5 L2.8 17.4 Z"),
        colorShape(PaleGold, "M3.9 11 L9.9 9.8 L13.8 12.2 L7.1 14.1 Z"),
        detail("M7 14.1 V19.2 M5.5 11.7 L6.4 12.3 M10.2 11.3 H11.1 M13.2 8.5 V10.5 M16.5 11.9 L18.7 11.3")
    ),
    "鱼豆腐" to snack(
        "fish_tofu",
        objectShape(Coral, "M10.3 5.9 L18.4 4.2 L21.2 7.2 L20.9 13.9 L13.4 15.9 L10.1 13 Z"),
        colorShape(Cream, "M11.4 6.6 L18.4 5.2 L20.1 7.2 L13.5 8.8 Z"),
        objectShape(PaleGold, "M2.9 11.1 L10.2 8.7 L15.6 11.6 L15.2 18.3 L7.3 20.1 L2.9 17.1 Z"),
        colorShape(Cream, "M3.9 11.3 L10.1 9.7 L14.3 11.7 L7.4 13.7 Z"),
        colorShape(Toast, "M7.4 14.3 L14.5 12.5 L14.2 17.7 L7.4 19.2 Z"),
        detail("M7.9 11.4 H8.6 M10.6 11 H11.4 M9 16.7 Q10.3 15.3 11.8 16.2 L13.1 15.4 M16.4 10.5 H17.3")
    ),
    "海带零食" to snack(
        "kelp_ribbons",
        objectShape(Green, "M3.1 7.7 Q7 4.4 10.1 8.2 Q12 10.3 14.6 7 Q17.7 3.4 21 6.4 L19.1 10.6 Q16.4 8.2 14.7 11 Q11.5 15.4 8.4 11.5 Q6.5 9.2 3.2 12 Z"),
        objectShape(Mint, "M3 15.2 Q6.1 11.9 9.6 15.2 Q12 17.7 14.6 15.1 Q17.8 11.5 21 15 L19.8 18.7 Q17.2 16.4 15.4 19 Q12.3 22 8.8 19 Q6 16.7 3 19 Z"),
        colorShape(Coral, "M13.5 12.3 Q17 10.6 18.8 12.3 Q16.7 14 13.5 12.3 Z"),
        detail("M5 9.6 Q7.4 7.7 8.7 9.5 M15.8 8.9 Q17.5 7.3 19 8.4 M4.8 17 Q6.4 15.6 8.1 17 M15.3 17.6 Q16.9 16.1 18.7 17")
    ),
    "海苔" to snack(
        "seaweed_sheets",
        objectShape(Mint, "M5.6 8.5 L18.5 4.7 L21.1 16.4 L8.1 20.3 Z"),
        objectShape(Green, "M3.3 6.5 L16.3 3.8 L18.9 15.7 L6 18.5 Z"),
        colorShape(Mint, "M4.7 7.5 L7.2 7 L9.2 16.7 L7 17.2 Z"),
        detail("M8.6 8 L10.2 7.7 M13.1 7 L14.4 6.7 M9.3 11.3 L11.1 11 M12.4 13.9 L14.7 13.5 M16.7 17.6 L19.5 16.9")
    ),
    "牛肉干" to snack(
        "beef_jerky",
        objectShape(Brown, "M3.1 7.2 L8.4 5.3 L14.4 5.8 L17.7 3.6 L20.6 6.4 L19.8 10.1 L21 12.8 L18.8 17.6 L14.4 19.9 L10.2 18.4 L6.9 20.3 L3.4 17.2 L4.2 13.4 Z"),
        colorShape(Coral, "M5 8.5 L9 6.7 L13.3 7.4 L17.5 5.5 L19 6.7 L17.3 9 L13.9 10 L8.5 9.6 L5.1 11 Z"),
        detail("M5.4 14 L9.4 11.7 L14.7 12.5 L18.7 10.9 M6.7 17.3 L10.1 15 L14.2 16.5 L18.1 14.5 M15 17.7 L17.2 17")
    ),
    "猪肉脯" to snack(
        "pork_jerky",
        objectShape(Brown, "M7.8 5.1 L19.1 4.4 L21 16.5 L10 19.1 L7.8 14.4 Z"),
        colorShape(Toast, "M17.6 6 L18.7 5.7 L20 15.7 L18 16.3 Z"),
        objectShape(Brick, "M3.2 6.2 L14.5 7.5 L16.4 19.4 L5.8 20.9 L3.1 16.5 Z"),
        colorShape(Coral, "M4.5 7.5 L13.6 8.8 L14.3 12.2 L4.5 11.7 Z"),
        detail("M5.7 14 L13.5 14.8 M6.9 17.3 L13.5 17.1 M7.1 10.5 H8.7 M11.3 10.9 H12.1")
    ),
    "肉松" to snack(
        "meat_floss",
        objectShape(Gold, "M3.6 13.7 Q2.4 10.9 5.2 9.6 Q5 7.2 8 7.4 Q9.2 4.6 11.9 6 Q14.4 5.1 15.6 8.2 Q18.3 7.5 18.8 10.3 Q21.4 11.1 20.3 14 Z"),
        objectShape(Blue, "M3 13.3 H21 Q20.4 18.4 16.3 20.2 H7.8 Q3.8 18.7 3 13.3 Z"),
        colorShape(Aqua, "M4.6 14.8 H19.4 Q18.9 16.8 17.6 17.8 H6.2 Q5 16.8 4.6 14.8 Z"),
        detail("M6.5 10.6 Q7.6 9.3 8.7 10.9 M10.2 8.1 Q11.2 7.4 12.5 8.9 M11.1 11.5 Q12.7 10.4 14 11.7 M15.5 10.2 L17.2 11.4")
    ),
    "凤爪" to snack(
        "chicken_feet",
        objectShape(Gold, "M8 20.3 L8.1 16.3 L5.9 13.9 L3.7 13 Q2 12.2 2.8 10.7 Q3.4 9.4 4.8 10.1 L8.4 11.6 L7.7 6.1 Q7.5 4.5 9 4.3 Q10.7 4.1 10.8 5.8 L11.7 10 L13.7 4.5 Q14.3 2.9 15.8 3.5 Q17 4 16.5 5.7 L15.5 10.6 L18.8 7.3 Q20 6.2 21 7.4 Q21.9 8.4 20.8 9.5 L17.1 14 L15 16 L14.6 20.3 Z"),
        colorShape(Cream, "M9.5 17 H13.7 L13.6 19.5 H9.3 Z"),
        detail("M8.7 12.1 Q11.5 10.9 14.5 12.5 M9.7 14.4 Q11.5 13.6 13.4 14.7 M8.1 7.1 L10.8 6.8 M12.8 7.2 L15.9 8.1 M16.9 11.4 L18.4 12.6")
    ),
    "鸡爪" to snack(
        "packaged_claw",
        objectShape(Coral, "M4.1 3 H19.9 L19.2 6 Q21 12 19.2 18 L19.9 21 H4.1 L4.8 18 Q3 12 4.8 6 Z"),
        colorShape(Brick, "M4.8 6 H19.2 Q20.3 10 19.7 14 Q13.1 10.6 4.5 13 Z"),
        detail("M4.8 6 H19.2 M4.8 18 H19.2"),
        objectShape(PaleGold, "M9.8 16.3 L10 14 L6.8 11.7 Q5.6 10 7.4 9.5 L10.2 10.8 L9.5 8.5 Q9.6 6.7 11.4 7.5 L12.3 10.3 L14 7.9 Q15.8 7.3 15.8 9 L14.8 11.9 L16.8 11 Q18.8 11 17.9 12.8 L14 14.9 L13.7 16.3 Z"),
        colorShape(Toast, "M10.8 13 L14.2 12.7 L13.1 14.2 L12.9 15.6 H10.7 Z")
    ),
    "鸡翅" to snack(
        "packaged_wing",
        objectShape(Toast, "M2.9 14.6 Q3.4 11.5 8.4 6.8 Q11.2 4.2 14.5 5.3 Q19.3 7 21 14.9 Q21.8 19.1 19.3 19.3 Q17.9 19.4 16.8 16.9 L13.1 12.4 Q10.7 16.1 6.5 17.7 Q2.4 18.6 2.9 14.6 Z"),
        colorShape(Brick, "M4 15.3 Q10.3 14.8 13 10.3 Q16.7 11.9 20.1 17.6 Q19.4 19.1 17.5 16 L13.1 11.6 Q9.6 16.5 5 17 Z"),
        colorShape(PaleGold, "M5.1 12.7 Q8.9 6.1 12.8 6.4 Q11.3 7.5 9.5 9.7 Z M15.6 7 L17.5 8.9 L17.1 9.8 L15.2 8.3 Z"),
        detail("M7.3 11.4 L8.9 13.1 M9.5 9.1 L11.1 10.8 M13.1 12.4 Q15.3 10.6 14.5 8.7 M17.9 12.7 L18.6 12.4")
    ),
    "鸭脖" to snack(
        "duck_neck",
        objectShape(Brown, "M3.1 15.7 L12.3 4.1 Q13.5 3.1 15.2 4.5 L20.8 8.6 Q22.2 9.8 21 11.3 L11.9 21 Q10.8 22 9.2 20.9 Z"),
        colorShape(Brick, "M5 15.2 L12.9 5.7 Q13.7 5 14.8 6.1 L19.6 9.4 L11.2 18.6 Z"),
        objectShape(Pink, "M2.8 15.8 Q4.5 13.8 8.3 16.7 Q11.2 18.7 11.7 21 Q10.4 22 6.4 19.7 Q3.1 17.8 2.8 15.8 Z"),
        colorShape(Cream, "M5.2 16.6 Q6.4 16.2 8.4 18.1 Q9.9 19.4 9 19.5 Q7.8 19.4 5.2 16.6 Z"),
        detail("M7 11 Q10.5 10.5 15 16.4 M9.3 8.1 Q13.2 7.9 17.5 13.6 M11.8 5.2 Q15.4 5.2 19.9 10.8")
    ),
    "卤蛋" to snack(
        "braised_egg",
        objectShape(Toast, "M3.6 13.3 Q3.7 8.1 7 5.3 Q10.1 2.2 12.9 6.1 Q16.2 11.2 13.3 15 Q11.3 18.1 7.4 17.7 Q4 17.3 3.6 13.3 Z"),
        colorShape(Gold, "M5.2 11.4 Q6.1 7.4 8.8 6.3 Q9.4 6.1 9.9 7 Q7.1 8.3 6.6 12.5 Z"),
        objectShape(Cream, "M10.3 15.3 Q11.9 10.1 16.4 9.7 Q20.6 9.7 21 14.6 Q21.7 19.2 17 20.6 Q12.6 22 10.8 18.6 Q10 17 10.3 15.3 Z"),
        objectShape(Gold, "M13.2 16.3 Q13.3 13.6 16.5 13.1 Q19 13.3 19.1 16 Q18.8 18.6 16 18.6 Q13.4 18.4 13.2 16.3 Z"),
        detail("M11 11.6 Q10.6 12.9 9.6 13.7")
    ),
    "鱿鱼丝" to snack(
        "squid_strips",
        objectShape(Lilac, "M3.2 8.6 L19.8 6.8 L21 17.9 L5.3 20.9 Z"),
        colorShape(Cream, "M4.7 10.1 L18.9 8.4 L19.7 16.9 L6.2 19.4 Z"),
        edge("M6.7 13.4 Q8.2 10.1 10.1 12.7 Q12.3 15.8 14.9 11 M8.2 16.6 Q10.6 13.5 12.2 16.4 Q14.1 18.5 17.7 13.2", 1.55f),
        colorShape(Coral, "M7.6 11.2 L9.8 10 L10.4 10.6 L8 12 Z M14.5 15.9 L17.3 13.4 L17.9 14.1 L15.2 17.2 Z"),
        detail("M5 7.3 L17.3 5.3")
    ),
    "小鱼干" to snack(
        "dried_fish",
        objectShape(Blue, "M3.1 10.7 Q8.4 5.2 15 8.6 L20.7 5.8 L19.4 9.7 L20.5 12.6 L15 11.5 Q8 14.9 3.1 10.7 Z"),
        colorShape(Slate, "M4.7 10.4 Q9.4 8.2 14.8 9.5 L14.8 10.6 Q9 12.9 4.7 10.4 Z"),
        objectShape(Aqua, "M4.2 17.2 Q8.3 13 13.2 15.5 L17.4 13.5 L16.7 16.5 L18.1 19 L13.2 18.2 Q8.4 21.5 4.2 17.2 Z"),
        detail("M6.6 10.2 H7.3 M10.5 9.4 L11.2 11 M7.3 17 H7.9 M10.3 16.4 L10.9 18.3")
    ),
    "蟹味棒" to snack(
        "crab_sticks",
        objectShape(Brick, "M4 6.4 L14.3 3.5 L20.2 5.6 L20 9.2 L9.2 12 L4 10.3 Z"),
        objectShape(Cream, "M4 6.4 L9.3 8.5 L9.2 12 L4 10.3 Z"),
        objectShape(Coral, "M3.5 13.6 L14.8 10.4 L21.1 12.9 L20.9 16.8 L9.1 20.5 L3.5 18 Z"),
        objectShape(Cream, "M3.5 13.6 L9.2 16.2 L9.1 20.5 L3.5 18 Z"),
        detail("M6 15.7 L7.3 16.3 M11.6 16 L18.8 13.9 M11.3 8.4 L18.2 6.7 M5.9 8.5 L7.1 9")
    )
)

internal val savorySnackIllustrationKinds: Map<String, String> =
    savorySnacks.mapValues { it.value.kind }

internal val savorySnackIllustrations: Map<String, List<IllustratedMarkerLayer>> =
    savorySnacks.values.associate { it.kind to it.layers }
