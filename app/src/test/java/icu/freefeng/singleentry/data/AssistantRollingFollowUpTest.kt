package icu.freefeng.singleentry.data

import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantRollingFollowUpTest {
    private val today = LocalDate.of(2026, 12, 4)
    private val merchants = AssistantMerchantIndex(emptyList())
    private val followUp = "那最近一周呢，最近一年呢"

    @Test fun beta1HistoryRecoversMerchantAndOriginalDiningAfterAMissedFollowUp() {
        val original = AssistantQueryTurn(
            "最近吃了几次老乡鸡呀", "近30天 支出 · 店铺「老乡鸡」",
            verifiedFacts = "19笔", merchantName = "老乡鸡"
        )
        val reconsidered = original.copy(question = "请思考后回答")
        val day = AssistantChatDay(today.toString(), listOf(
            AssistantChatTurn("1", original.question, answer = "19笔", local = true, followUp = original, contextKey = "ledger"),
            AssistantChatTurn("2", reconsidered.question, answer = "19笔", followUp = reconsidered, contextKey = "ledger"),
            AssistantChatTurn("3", followUp, answer = "带上时间和想查的东西就好", local = true,
                followUp = AssistantQueryTurn(followUp), contextKey = "ledger")
        ))
        val previous = decodeAssistantChatDay(day.day, encodeAssistantChatDay(day)).previousQuestion("ledger")
        val scopes = requireNotNull(buildAssistantRollingFollowUp(followUp, today, previous, merchants))

        assertEquals(listOf(LocalDate.of(2026, 11, 28), LocalDate.of(2025, 12, 5)), scopes.map { it.start })
        assertEquals(listOf(today, today), scopes.map { it.end })
        assertEquals(listOf("近7天", "近365天"), scopes.map { it.periodLabel })
        assertTrue(scopes.all { it.include.single().label == "老乡鸡" && it.merchantDiningOnly })
    }

    @Test fun aVerifiedScopeRoundTripsAndChangesOnlyDates() {
        val scope = AssistantQueryScope(
            today.minusDays(29), today, AssistantQueryFlow.EXPENSE,
            listOf(AssistantQueryFilter(AssistantFilterKind.MERCHANT, "老乡鸡", "老乡鸡")),
            listOf(AssistantQueryFilter(AssistantFilterKind.KEYWORD, "退款", "退款")),
            true, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), AssistantQueryOrder.RECENT, 20,
            periodLabel = "近30天", merchantDiningOnly = true,
        )
        val turn = AssistantQueryTurn("看看老乡鸡周末吃了几次，排除退款", reusableScope = scope)
        val day = AssistantChatDay(today.toString(), listOf(
            AssistantChatTurn("1", turn.question, answer = "一笔", followUp = turn, contextKey = "ledger", conversationKey = "same-model")
        ))
        val previous = decodeAssistantChatDay(day.day, encodeAssistantChatDay(day)).previousQuestion("changed-ledger", "same-model")
        val scopes = requireNotNull(buildAssistantRollingFollowUp(followUp, today, previous, merchants))
        assertEquals(scope, previous?.reusableScope)
        assertEquals(scope.copy(start = today.minusDays(6), periodLabel = "近7天"), scopes[0])
        assertEquals(scope.copy(start = today.minusDays(364), periodLabel = "近365天"), scopes[1])
        assertEquals(scopes[0], assistantReusableScope(scopes))
        assertNull(assistantReusableScope(scopes + scope.copy(exclude = emptyList())))
        assertNull(buildAssistantRollingFollowUp("那最近一周的高铁呢，最近一年呢", today, previous, merchants))
        assertNull(buildAssistantRollingFollowUp(followUp, today, AssistantQueryTurn("这里没有查账"), merchants))
    }
}
