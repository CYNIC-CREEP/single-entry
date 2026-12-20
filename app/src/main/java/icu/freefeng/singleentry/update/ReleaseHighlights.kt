package icu.freefeng.singleentry.update

internal fun unreadReleaseHighlights(version: String, acknowledgedVersion: String?): List<String>? {
    if (!isStableUpdateVersion(version) || version == acknowledgedVersion) return null
    return when (version) {
        "1.5.0" -> listOf(
            "更新首页、账单分析和页面切换体验",
            "升级小橘账单助手，支持查账和继续追问",
            "优化标签图标与识别，加入小赖手写和日夜切换动效"
        )
        "1.5.1" -> listOf(
            "首页预算卡可从支出卡下方抽出，主要页面留白对齐",
            "标签管理直达一级标签，更新标签图标和自动识别",
            "小橘支持流式回答，可按店铺查账和继续追问"
        )
        "1.5.2" -> listOf(
            "小橘能按多个时间段查账、分析预算，还能帮你核对标签",
            "一笔支出可自动识别多个标签，点放大镜就能跨分类搜索",
            "本月和平均预算分开显示，左右滑动概览就能切换月份",
            "剪贴板识别支持指定日期、笔数上限和分隔符"
        )
        "1.5.3" -> listOf(
            "小橘能批量记账、改标签",
            "查账可看明细，还能接着问",
            "导出时可自选日期和字段",
            "PDF 新增三种风格和 AI 解读"
        )
        else -> null
    }
}
