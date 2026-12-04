package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.graphics.Color

private val Paper = Color(0xFFFFF1D7)
private val Steel = Color(0xFFDFEBEF)
private val Blue = Color(0xFFA0C9E6)
private val Denim = Color(0xFF709BBC)
private val Mint = Color(0xFFB6DEC7)
private val Jade = Color(0xFF78B6A0)
private val Rose = Color(0xFFF2A9AC)
private val Coral = Color(0xFFDB818B)
private val Apricot = Color(0xFFF2BB95)
private val Gold = Color(0xFFF4C570)
private val Lilac = Color(0xFFCEBDE7)
private val Plum = Color(0xFFA78DC5)

private data class SubscriptionArtwork(val kind: String, val layers: List<IllustratedMarkerLayer>)

private fun subscription(kind: String, vararg layers: IllustratedMarkerLayer) =
    SubscriptionArtwork("subscription_item_$kind", layers.toList())

private val subscriptionDrawings = mapOf(
    "AI订阅" to subscription(
        "ai_chip",
        edge("M3.2 8.5 H6 M3.2 12 H6 M3.2 15.5 H6 M18 8.5 H20.8 M18 12 H20.8 M18 15.5 H20.8 M8.5 3.2 V6 M12 3.2 V6 M15.5 3.2 V6 M8.5 18 V20.8 M12 18 V20.8 M15.5 18 V20.8"),
        objectShape(Lilac, "M7.9 5.8 H16.1 Q18.2 5.8 18.2 7.9 V16.1 Q18.2 18.2 16.1 18.2 H7.9 Q5.8 18.2 5.8 16.1 V7.9 Q5.8 5.8 7.9 5.8 Z"),
        objectShape(Paper, "M12 8.1 Q12.8 11 15.8 12 Q12.8 13 12 15.9 Q11 13 8.1 12 Q11 11 12 8.1 Z"),
    ),
    "API调用" to subscription(
        "api_connectors",
        edge("M2.9 9.1 H5.8 M2.9 14.9 H5.8 M18.2 9.1 H21.1 M18.2 14.9 H21.1", 1.4f),
        objectShape(Mint, "M5.8 7.9 H8.4 Q11 7.9 11 10.1 V11.2 H13.3 V12.8 H11 V13.9 Q11 16.1 8.4 16.1 H5.8 Z"),
        objectShape(Denim, "M18.2 6.8 H15.4 Q13.2 6.8 13.2 9.1 V14.9 Q13.2 17.2 15.4 17.2 H18.2 Z"),
        detail("M8.2 5.6 H15.5 L13.7 3.9 M15.8 18.4 H8.5 L10.3 20.1"),
    ),
    "开发订阅" to subscription(
        "developer_terminal",
        objectShape(Jade, "M4.8 4.4 H19.2 Q21.2 4.4 21.2 6.4 V17.6 Q21.2 19.6 19.2 19.6 H4.8 Q2.8 19.6 2.8 17.6 V6.4 Q2.8 4.4 4.8 4.4 Z"),
        colorShape(Mint, "M4.2 8.2 H19.8 V17.9 H4.2 Z"),
        detail("M4.7 6.5 H5.3 M6.9 6.5 H7.5"),
        edge("M7.1 10.3 L10.4 13.1 L7.1 15.9 M12.8 15.9 H17.1", 1.35f),
    ),
    "软件订阅" to subscription(
        "software_renewal",
        objectShape(Blue, "M5.8 3 H14.8 Q16.5 3 16.5 4.8 V19.2 Q16.5 21 14.8 21 H5.8 Q4 21 4 19.2 V4.8 Q4 3 5.8 3 Z"),
        colorShape(Steel, "M5.5 6 H15 V16.7 H5.5 Z"),
        objectShape(Lilac, "M7 8.1 H12.9 V12.7 H7 Z"),
        detail("M8.9 18.7 H11.6"),
        objectShape(Paper, "M21.8 15.7 A4.3 4.3 0 1 1 13.2 15.7 A4.3 4.3 0 1 1 21.8 15.7 Z"),
        detail("M19.8 15 A2.6 2.6 0 1 0 19.4 17.8 M20 13.5 V15.5 H18"),
    ),
    "软件买断" to subscription(
        "software_license",
        objectShape(Apricot, "M3 5.8 L12 3 L21 5.8 V17.2 L12 21 L3 17.2 Z"),
        colorShape(Paper, "M4 6 L12 3.8 L20 6 L12 8.7 Z"),
        colorShape(Gold, "M12.6 9.5 L20.3 6.7 V16.7 L12.6 20 Z"),
        edge("M3.4 6.3 L12 9.4 L20.6 6.3 M12 9.4 V20.3"),
        detail("M10 12.3 A1.5 1.5 0 1 1 7 12.3 A1.5 1.5 0 1 1 10 12.3 Z M8.5 13.8 V16.8 H10"),
    ),
    "视频会员" to subscription(
        "video_player",
        objectShape(Coral, "M4.6 4.7 H19.4 Q21.1 4.7 21.1 6.5 V17.5 Q21.1 19.3 19.4 19.3 H4.6 Q2.9 19.3 2.9 17.5 V6.5 Q2.9 4.7 4.6 4.7 Z"),
        colorShape(Rose, "M4.5 6.2 H19.5 V15.5 H4.5 Z"),
        objectShape(Paper, "M10 8.2 L15.1 11.1 L10 14 Z"),
        detail("M5.8 17.3 H17.9 M8.5 16.5 V18.1", 0.92f),
    ),
    "音乐会员" to subscription(
        "music_record",
        objectShape(Denim, "M20.9 12 A8.9 8.9 0 1 1 3.1 12 A8.9 8.9 0 1 1 20.9 12 Z"),
        colorShape(Blue, "M6.1 11.1 A6.1 6.1 0 0 1 11.3 6 M17.8 13 A6.1 6.1 0 0 1 12.7 18 Z"),
        objectShape(Mint, "M16.5 12 A4.5 4.5 0 1 1 7.5 12 A4.5 4.5 0 1 1 16.5 12 Z"),
        detail("M12.3 13.7 V9.5 L14.5 10.3 M12.3 13.7 Q11.8 15 10.5 14.3 Q9.5 13.7 10.8 13.1 Q11.6 12.8 12.3 13.1", 1.05f),
    ),
    "图书订阅" to subscription(
        "book_reading",
        objectShape(Jade, "M2.8 6.6 Q7.1 4.2 12 7 Q16.9 4.2 21.2 6.6 V18.3 Q16.8 16.3 12 19.3 Q7.2 16.3 2.8 18.3 Z"),
        colorShape(Paper, "M4.1 7.2 Q7.6 5.8 11.4 8.1 V17.7 Q7.7 15.8 4.1 16.6 Z M12.6 8.1 Q16.4 5.8 19.9 7.2 V16.6 Q16.3 15.8 12.6 17.7 Z"),
        colorShape(Coral, "M17.2 7.1 H18.7 V12.3 L17.9 11.8 L17.2 12.3 Z"),
        detail("M6.1 10.5 L9.7 11.4 M6.1 13.1 L9.7 14 M14.2 12.4 L16.7 11.8 M14.2 14.8 L17.8 14 M12 8.1 V18.2"),
    ),
    "新闻订阅" to subscription(
        "newspaper",
        objectShape(Steel, "M5 3.7 H17.7 V8 H21.1 V17.5 Q21.1 20.3 18.7 20.3 H5.8 Q3.3 20.3 3.3 17.7 V5.6 Q3.3 3.7 5 3.7 Z"),
        colorShape(Blue, "M5.5 9.4 H10.7 V14.3 H5.5 Z"),
        detail("M5.5 6.7 H15.3 M12.7 10 H15.3 M12.7 12.4 H15.3 M12.7 14.8 H15.3 M5.5 17 H15.3 M17.7 8 V17.6 Q17.7 20 19.1 20.1"),
    ),
    "学习会员" to subscription(
        "learning_cap",
        objectShape(Plum, "M6.5 10.5 H17.5 V16.2 Q12 20.3 6.5 16.2 Z"),
        objectShape(Lilac, "M12 4.1 L21 8.7 L12 13.3 L3 8.7 Z"),
        colorShape(Paper, "M6.1 8.7 L12 5.8 L14.5 7 L8.6 10.1 Z"),
        edge("M20.9 8.9 V15.3", 1.05f),
        objectShape(Gold, "M19.9 15.3 L21.4 15.3 L22 18.5 H19.3 Z"),
    ),
    "游戏月卡" to subscription(
        "game_calendar",
        objectShape(Paper, "M4.6 5.3 H19.4 Q21 5.3 21 7 V18.8 Q21 20.5 19.4 20.5 H4.6 Q3 20.5 3 18.8 V7 Q3 5.3 4.6 5.3 Z"),
        colorShape(Coral, "M4.2 6.4 H19.8 V9.9 H4.2 Z"),
        edge("M7.6 3.8 V7.4 M16.4 3.8 V7.4", 1.3f),
        objectShape(Blue, "M8.7 12 H15.3 Q16.5 12 17 13.4 L17.8 16 Q18.2 17.8 16.9 17.8 L14.9 16.5 H9.1 L7.1 17.8 Q5.8 17.8 6.2 16 L7 13.4 Q7.5 12 8.7 12 Z"),
        detail("M8.1 14.3 H10.8 M9.5 13 V15.6 M14.1 14.3 H14.5 M15.6 15.2 H16"),
    ),
    "游戏订阅" to subscription(
        "game_library",
        objectShape(Lilac, "M5.7 4.4 H18.4 Q20.2 4.4 20.2 6.2 V15.9 H5.7 Z"),
        objectShape(Blue, "M4.2 7.3 H16.5 Q18.1 7.3 18.1 9 V17.4 H4.2 Z"),
        objectShape(Mint, "M4 10.3 H15 Q16.7 10.3 16.7 12 V18.2 Q16.7 19.6 15 19.6 H4 Q2.6 19.6 2.6 18.2 V12 Q2.6 10.3 4 10.3 Z"),
        detail("M5.9 15 H9.7 M7.8 13.1 V16.9 M11.7 15.5 H12.2 M13.6 13.8 H14.1"),
    ),
    "购物会员" to subscription(
        "shopping_membership",
        edge("M7.5 8.5 V7 Q7.5 3.5 11 3.5 Q14.5 3.5 14.5 7 V8.5", 1.35f),
        objectShape(Apricot, "M4.1 8.4 H17.9 L19.1 19.9 H2.9 Z"),
        colorShape(Paper, "M5.1 9.8 H9.1 L7.7 18.7 H4.1 Z"),
        objectShape(Mint, "M13 13.1 H20.3 Q21.3 13.1 21.3 14.2 V19.7 Q21.3 20.7 20.3 20.7 H13 Q11.9 20.7 11.9 19.7 V14.2 Q11.9 13.1 13 13.1 Z"),
        detail("M14 16.1 H19.1 M14 18.1 H16.6"),
    ),
    "云盘会员" to subscription(
        "cloud_folder",
        objectShape(Blue, "M6 14.5 Q2.5 14.5 2.5 11.1 Q2.5 7.8 6.3 7.6 Q7.5 4.7 10.7 4.7 Q14 4.7 15.5 7.6 Q20.6 7.2 20.7 11.1 Q20.8 14.5 16.9 14.5 Z"),
        objectShape(Gold, "M6.9 12.1 H11.5 L13.4 13.9 H19.7 Q21.1 13.9 21.1 15.4 V18.9 Q21.1 20.3 19.7 20.3 H6.9 Q5.5 20.3 5.5 18.9 V13.5 Q5.5 12.1 6.9 12.1 Z"),
        colorShape(Paper, "M7 16 H19.6 V18.8 H7 Z"),
    ),
    "云服务器" to subscription(
        "server_rack",
        objectShape(Denim, "M5.3 3.7 H18.7 Q20.5 3.7 20.5 5.5 V18.5 Q20.5 20.3 18.7 20.3 H5.3 Q3.5 20.3 3.5 18.5 V5.5 Q3.5 3.7 5.3 3.7 Z"),
        colorShape(Steel, "M5 5.3 H19 V8.4 H5 Z M5 10.3 H19 V13.6 H5 Z M5 15.3 H19 V18.7 H5 Z"),
        colorShape(Jade, "M6.1 6.1 H7.8 V7.7 H6.1 Z M6.1 11.1 H7.8 V12.7 H6.1 Z M6.1 16.3 H7.8 V17.8 H6.1 Z"),
        detail("M11 7 H17.4 M11 12 H17.4 M11 17 H17.4", 0.9f),
    ),
    "域名" to subscription(
        "domain_globe",
        objectShape(Blue, "M20.6 12 A8.6 8.6 0 1 1 3.4 12 A8.6 8.6 0 1 1 20.6 12 Z"),
        detail("M12 3.9 Q6 12 12 20.1 Q18 12 12 3.9 M4.2 12 H19.8 M6.4 7.4 Q12 9.3 17.6 7.4 M6.4 16.6 Q12 14.7 17.6 16.6"),
        objectShape(Paper, "M13.3 14.3 L21 15.7 L18.5 17.5 L19.8 20.3 L18.1 21.2 L16.7 18.3 L14 20.2 Z"),
    ),
    "网络服务" to subscription(
        "network_nodes",
        edge("M6.3 7 L11.8 12.2 L17.9 7 M11.8 12.2 V18.7", 1.8f),
        objectShape(Jade, "M8.3 7 A2.4 2.4 0 1 1 3.5 7 A2.4 2.4 0 1 1 8.3 7 Z"),
        objectShape(Blue, "M20.5 7 A2.4 2.4 0 1 1 15.7 7 A2.4 2.4 0 1 1 20.5 7 Z"),
        objectShape(Lilac, "M14.4 12.3 A2.6 2.6 0 1 1 9.2 12.3 A2.6 2.6 0 1 1 14.4 12.3 Z"),
        objectShape(Gold, "M14.3 18.8 A2.5 2.5 0 1 1 9.3 18.8 A2.5 2.5 0 1 1 14.3 18.8 Z"),
    ),
    "邮箱会员" to subscription(
        "email_envelope",
        objectShape(Blue, "M4.5 6 H19.5 Q21 6 21 7.6 V17.3 Q21 19 19.5 19 H4.5 Q3 19 3 17.3 V7.6 Q3 6 4.5 6 Z"),
        colorShape(Steel, "M4.6 7.6 H19.4 L12 13.6 Z"),
        edge("M4 7.9 L12 14 L20 7.9 M4 17.4 L9.5 12.2 M20 17.4 L14.5 12.2", 1.05f),
        objectShape(Gold, "M17.8 3.2 L18.6 5.2 L20.7 5.3 L19.1 6.7 L19.6 8.8 L17.8 7.6 L16 8.8 L16.5 6.7 L14.9 5.3 L17 5.2 Z"),
    ),
    "安全软件" to subscription(
        "security_shield",
        objectShape(Jade, "M12 3 L20.2 6.1 V11.9 Q20.2 17.9 12 21.1 Q3.8 17.9 3.8 11.9 V6.1 Z"),
        colorShape(Mint, "M12 4.5 L18.7 7 V11.9 Q18.7 16.9 12 19.5 Z"),
        edge("M9.8 11.4 V9.9 A2.2 2.2 0 0 1 14.2 9.9 V11.4", 1.25f),
        objectShape(Paper, "M8.7 11.5 H15.3 V16.4 H8.7 Z"),
        detail("M12 13.1 V14.8"),
    ),
    "其他会员" to subscription(
        "membership_badge",
        objectShape(Plum, "M9.1 14.9 L7.4 20.4 L11.7 18.4 L15.8 20.4 L14.7 14.9 Z"),
        objectShape(Gold, "M19.1 11.2 A7.1 7.1 0 1 1 4.9 11.2 A7.1 7.1 0 1 1 19.1 11.2 Z"),
        colorShape(Paper, "M12 6.7 L13.2 9.7 L16.5 9.9 L14 12 L14.8 15.2 L12 13.5 L9.2 15.2 L10 12 L7.5 9.9 L10.8 9.7 Z"),
    ),
    "其他订阅" to subscription(
        "renewal_clock",
        edge("M4.6 9.4 A7.9 7.9 0 0 1 19.3 9 L20.3 6.8 M19.4 9 H16.5 M19.4 14.6 A7.9 7.9 0 0 1 4.7 15 L3.7 17.2 M4.6 15 H7.5", 1.5f),
        objectShape(Lilac, "M17.2 12 A5.2 5.2 0 1 1 6.8 12 A5.2 5.2 0 1 1 17.2 12 Z"),
        detail("M12 8.8 V12 L14.1 13.4", 1.25f),
    ),
)

internal val subscriptionIllustrationKinds = subscriptionDrawings.mapValues { (_, drawing) -> drawing.kind }

internal val subscriptionIllustrations = subscriptionDrawings.values.associate { it.kind to it.layers } +
    ("subscription_group" to listOf(
        objectShape(Denim, "M4.3 4.2 H19.7 Q21 4.2 21 5.7 V18.3 Q21 19.8 19.7 19.8 H4.3 Q3 19.8 3 18.3 V5.7 Q3 4.2 4.3 4.2 Z"),
        colorShape(Steel, "M4.5 8.4 H19.5 V18.3 H4.5 Z"),
        detail("M5.1 6.3 H5.8 M7.3 6.3 H8"),
        objectShape(Mint, "M16.2 13.4 A4.2 4.2 0 1 1 7.8 13.4 A4.2 4.2 0 1 1 16.2 13.4 Z"),
        detail("M14.2 12.7 A2.3 2.3 0 1 0 13.6 15.1 M14.3 11.1 V12.9 H12.6"),
    ))
