package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Test

class AssistantReplyToneTest {
    @Test fun localRepliesKeepAllOriginalTextAndNeverAccumulateIcons() {
        for ((text, icon) in listOf(
            "你好，我是小橘。" to "🍊",
            "查到了，明细在这里。" to "📋",
            "已记下 2 笔收支。" to "📝",
            "已打开导出预览。核对后点「导出」保存文件。" to "📄",
            "名称已改为「咖啡」，金额仍为 ¥8.00。" to "✏️",
            "「早餐」的金额已改为 ¥12.00。" to "✏️",
            "已完成「更改分类」，共 2 笔。以后同名项目沿用这次的标签。" to "✅",
            "已撤销「修改名称」。" to "↩️",
            "已完成调整平均支出预算，当前为¥1800.00。" to "🎯",
            "近 30 天，快餐共花了 **260.10 元**。" to "🍔",
            "这个月，必胜客共花了 **45.80 元**。" to "🍕",
            "上个月，肯德基共花了 **29.00 元**。" to "🍗"
        )) {
            val first = friendlyAssistantReply(text)
            assertEquals("$text $icon", first)
            assertEquals(first, friendlyAssistantReply(first))
        }
    }

    @Test fun warningsSensitiveQuestionsAndUnknownTextStayPlain() {
        for (text in listOf(
            "账本已更新，请重新查询。", "当前没有可撤销的操作。", "未能完成操作，请重新核对账本。",
            "已完成「修改名称」，共 1 笔。另有 1 笔已变化，已跳过。",
            "已完成「删除账目」，共 1 笔。可在回收站恢复。", "已撤销「删除账目」。",
            "名称已改为「住院费」，金额仍为 ¥1000.00。", "想接着查哪笔账？", "我是普通文本。"
        )) assertEquals(text, friendlyAssistantReply(text))
        val receipt = "已记下 1 笔收支。"
        for (question in listOf("今天还款500元", "帮我记下医药费32元", "不要表情，记早餐8元", "今天看病150元", "记早餐8元，别用 Emoji")) {
            assertEquals(receipt, friendlyAssistantReply(receipt, question))
        }
        assertEquals("$receipt 📝", friendlyAssistantReply(receipt, "记一杯不加糖的拿铁"))
    }

    @Test fun existingEmojiKaomojiAndLongNamesAreNeverRewritten() {
        for (name in listOf("🍊果汁", "早餐 (^_^)", "礼物❤️", "今天1️⃣", "☕", "公交卡".repeat(60))) {
            val original = "名称已改为「$name」，金额仍为 ¥8.00。"
            assertEquals(original, friendlyAssistantReply(original))
        }
    }
}
