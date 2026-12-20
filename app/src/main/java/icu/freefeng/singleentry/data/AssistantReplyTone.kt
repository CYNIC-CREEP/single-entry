package icu.freefeng.singleentry.data

private val seriousTopic = Regex("欠款|欠钱|债|还款|贷款|借款|逾期|催收|焦虑|困难|失业|诈骗|被骗|损失|医疗|医院|看病|医药|住院|手术|丧葬")
private val warning = Regex("失败|错误|异常|无法|未能|未完成|未保存|不允许|没有|警告|风险|重试|跳过|删除|移除|回收站")
private val plainReplyRequested = Regex(
    "(?:不要|不用|无需|不加|别用|别加|不喜欢|不想要).{0,6}(?:表情|颜文字|emoji)|纯文字|只要数字",
    RegexOption.IGNORE_CASE
)

/** Decorate a completed local reply once. Model replies keep their original streamed text. */
internal fun friendlyAssistantReply(text: String, question: String = ""): String {
    if (text.length > 140 || !text.endsWith("。") || warning.containsMatchIn(text) ||
        seriousTopic.containsMatchIn(text) || seriousTopic.containsMatchIn(question) ||
        plainReplyRequested.containsMatchIn(question)
    ) return text
    // A name in a receipt can itself contain a symbol, a keycap or a kaomoji.
    if (text.any { it in "()（）^_~\uFE0F\u20E3" } ||
        text.codePoints().anyMatch { Character.getType(it) == Character.OTHER_SYMBOL.toInt() }
    ) return text

    val icon = when {
        text == "你好，我是小橘。" || text.startsWith("我能帮你**记账、查账、分析消费**") -> "🍊"
        text == "查到了，明细在这里。" -> "📋"
        text.startsWith("已打开导出预览。") -> "📄"
        text.startsWith("已记下 ") && text.endsWith(" 笔收支。") -> "📝"
        text.startsWith("名称已改为「") || text.startsWith("「") && "」的金额已改为 ¥" in text -> "✏️"
        text.startsWith("已撤销") -> "↩️"
        text.startsWith("已完成「") -> "✅"
        text.startsWith("已完成") && "，当前为" in text -> "🎯"
        "，你记了 " in text && "，一共花了 ¥" in text -> "🧾"
        "进账 ¥" in text && "，共 " in text -> "🧾"
        "共花了 **" in text && text.endsWith(" 元**。") -> when {
            "披萨" in text || "比萨" in text || "必胜客" in text -> "🍕"
            "肯德基" in text || "炸鸡" in text || "鸡排" in text -> "🍗"
            "快餐" in text || "汉堡" in text || "麦当劳" in text || "牛约堡" in text -> "🍔"
            else -> "🧾"
        }
        else -> return text
    }
    return "$text $icon"
}
