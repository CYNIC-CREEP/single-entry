package icu.freefeng.singleentry.data

import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class AssistantLedgerActionsTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val now = Instant.parse("2026-11-29T15:00:00Z").toEpochMilli()
    private val original = LedgerEntry(
        id = 7, title = "奶茶", amountCents = 1500, category = "other", timestamp = now - 60_000L
    )

    @Test fun normalCategoryBreakdownStaysReadOnly() {
        assertNull(assistantLedgerAction("今天花了多少钱，帮我分类一下"))
        assertNull(assistantLedgerAction("本月不同标签各花了多少"))
        val request = assistantLedgerAction("把今天的奶茶标签改成饮品") as AssistantLedgerAction.Relabel
        assertEquals("饮品", request.requestedTag)
        assertEquals(original, findAssistantRelabelCandidates(request, listOf(original), emptyList(), now, zone).autoSelect)
    }

    @Test fun duplicateTitlesRequireSelectionAndEmptyContextDoesNotGuess() {
        val duplicate = original.copy(id = 8)
        val named = assistantLedgerAction("把今天的奶茶标签改成饮品") as AssistantLedgerAction.Relabel
        val two = findAssistantRelabelCandidates(named, listOf(original, duplicate), emptyList(), now, zone)
        assertEquals(listOf(original, duplicate), two.rows)
        assertNull(two.autoSelect)
        val relative = assistantLedgerAction("把这笔标签改成饮品") as AssistantLedgerAction.Relabel
        assertNull(findAssistantRelabelCandidates(relative, listOf(original), emptyList(), now, zone).autoSelect)
        assertEquals(original, findAssistantRelabelCandidates(relative, listOf(original), listOf(original), now, zone).autoSelect)
    }

    @Test fun explicitShopRequestsRequireSelectionAndAdviceStaysReadOnly() {
        listOf("这个分类不对", "海底捞这笔应该怎么分类？", "不要改这笔标签，只告诉我是什么分类",
            "把海底捞的备注改成火锅", "我已经把标签改成了火锅").forEach { question ->
            assertNull(question, assistantLedgerAction(question))
        }
        val first = original.copy(id = 8, title = "菌汤锅", placeName = "海底捞")
        val second = original.copy(id = 9, title = "番茄锅", placeName = "海底捞")
        val request = assistantLedgerAction("帮我把海底捞这笔重新分类") as AssistantLedgerAction.Relabel
        val candidates = findAssistantRelabelCandidates(request, listOf(original, first, second), emptyList(), now, zone)
        assertEquals(listOf(first, second), candidates.rows)
        assertNull(candidates.autoSelect)
        val exact = assistantLedgerAction("把海底捞的番茄锅改成火锅标签") as AssistantLedgerAction.Relabel
        assertEquals("火锅", exact.requestedTag)
        assertEquals(second, findAssistantRelabelCandidates(exact, listOf(first, second), emptyList(), now, zone).autoSelect)
        val unmatched = assistantLedgerAction("把这笔没记的甜甜圈改成主食标签") as AssistantLedgerAction.Relabel
        assertNull(findAssistantRelabelCandidates(unmatched, listOf(first), listOf(first), now, zone).autoSelect)
    }

    @Test fun confirmRechecksRevisionAndOnlyChangesPermittedTagFields() {
        val preferences = AppPreferences()
        val plan = AssistantRelabelPlan(original, "multi-group:drinks")
        assertNull(plan.prepareConfirmed(original.copy(amountCents = 1600), preferences))
        assertNull(plan.prepareConfirmed(original, preferences.copy(hiddenMultiExpenseGroups = setOf("drinks"))))
        assertEquals(original.copy(category = "multi-group:drinks", multiLevelCategory = "multi-group:drinks",
            multiLevelCategories = listOf("multi-group:drinks")),
            plan.prepareConfirmed(original, preferences))
        assertNull(plan.prepareConfirmed(original.copy(type = EntryType.NOTE), preferences))
    }

    @Test fun feedbackIsASeparateDraftAndModelRecommendationRequiresAnExactKnownId() {
        val feedback = assistantLedgerAction("帮我写反馈：图标太复杂，建议简化") as AssistantLedgerAction.Feedback
        assertEquals("图标太复杂，建议简化", feedback.text)
        val option = AssistantTagOption("drink", "饮品")
        assertEquals(option, assistantSuggestedTagFromReply(" drink ", listOf(option)))
        assertNull(assistantSuggestedTagFromReply("推荐 drink 🍊", listOf(option)))
        assertNull(assistantSuggestedTagFromReply("new-tag", listOf(option)))
    }
}
