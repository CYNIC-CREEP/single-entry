package icu.freefeng.singleentry.update

internal fun unreadReleaseHighlights(version: String, acknowledgedVersion: String?): List<String>? {
    if (!isStableUpdateVersion(version) || version == acknowledgedVersion) return null
    return when (version) {
        "1.5.0" -> listOf(
            "更新首页、账单分析和页面切换体验",
            "升级小橘账单助手，支持查账和继续追问",
            "优化标签图标与识别，加入小赖手写和日夜切换动效"
        )
        else -> null
    }
}
