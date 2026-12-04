package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class AssistantChatHistoryTest {
    private val day = "2026-11-23"

    @Test fun chatUsesTheLocalCalendarDate() {
        val instant = Instant.parse("2026-11-22T16:10:00Z").toEpochMilli()
        assertEquals(day, assistantChatDay(instant, ZoneId.of("Asia/Shanghai")))
        assertEquals("2026-11-22", assistantChatDay(instant, ZoneId.of("UTC")))
    }

    @Test fun historyRoundTripPreservesRepliesAndValidFollowUpWithoutStoringRawLedgerRows() {
        val entry = LedgerEntry(42L, "private-ledger-title", 2400L, placeName = "private-shop", note = "private-note")
        val evidence = AssistantChatEvidence.from(
            AssistantLedgerEvidence("今天", "餐饮", "支出 ¥24.00", listOf(entry), 1)
        )
        val followUp = AssistantQueryTurn("今天餐饮花了多少", "今天 · 餐饮")
        val turn = AssistantChatTurn("sent", followUp.question, answer = "24 元", evidence = listOf(evidence),
            followUp = followUp, contextKey = "ledger-and-config")
        val session = AssistantChatDay(day, listOf(turn, AssistantChatTurn("failed", "你好", error = "连接失败")))
        val encoded = encodeAssistantChatDay(session)
        listOf("private-ledger-title", "private-shop", "private-note").forEach { assertFalse(it in encoded) }
        val loaded = decodeAssistantChatDay(day, encoded)
        assertEquals(session, loaded)
        assertEquals(
            followUp.copy(conversation = listOf(AssistantConversationPair(followUp.question, "24 元"))),
            loaded.previousQuestion("ledger-and-config")
        )
        assertNull(loaded.previousQuestion("changed-ledger-or-config"))
        assertEquals(listOf(entry), loaded.turns.first().evidence.single().resolve(mapOf(entry.id to entry)).entries)
        assertEquals(emptyList<LedgerEntry>(), evidence.resolve(mapOf(entry.id to entry.copy(amountCents = 3000L))).entries)
    }

    @Test fun reopenedConversationReusesOneVerifiedCopyOnlyUnderTheSameLedgerRevision() {
        val verified = AssistantQueryTurn("本月餐饮多少", "本月餐饮", verifiedFacts = "已核实 ¥24.00")
        val query = AssistantChatTurn(
            "a", verified.question, answer = "一共 24 元。", followUp = verified,
            contextKey = "ledger-v1", conversationKey = "same-model"
        )
        val follow = query.copy(id = "b", question = "是不是有点多", answer = "要看预算。",
            followUp = verified.copy(verifiedFacts = "", continuesQuery = true))
        val encoded = encodeAssistantChatDay(AssistantChatDay(day, listOf(query, follow)))
        assertEquals(1, Regex("verifiedFacts").findAll(encoded).count())
        val saved = decodeAssistantChatDay(day, encoded)
        val recent = saved.previousQuestion("ledger-v1", "same-model")!!
        assertEquals(verified.verifiedFacts, recent.verifiedFacts)
        assertEquals(listOf(query.question, follow.question), recent.conversation.map { it.question })
        val stale = saved.previousQuestion("ledger-v2", "same-model")!!
        assertEquals(verified.scopeSummary, stale.scopeSummary)
        assertEquals("", stale.verifiedFacts)
        assertFalse(stale.continuesQuery)
        assertNull(saved.previousQuestion("ledger-v2", "different-model"))
    }

    @Test fun namesInAReplyRemainInLocalHistoryWithoutBeingResentAsConversationContext() {
        val detailQuery = AssistantQueryTurn("我吃过什么火锅呀", "本月火锅", verifiedFacts = "3 笔")
        val saved = AssistantChatDay(day, listOf(
            AssistantChatTurn("details", detailQuery.question, answer = "这次查到 private-shop。",
                followUp = detailQuery, contextKey = "ledger-and-config")
        ))
        val reopened = decodeAssistantChatDay(day, encodeAssistantChatDay(saved))
        assertEquals("这次查到 private-shop。", reopened.turns.single().answer)
        val previous = requireNotNull(reopened.previousQuestion("ledger-and-config"))
        assertEquals("3 笔", previous.verifiedFacts)
        assertEquals(detailQuery.question, previous.conversation.single().question)
        assertFalse(previous.conversationContext().contains("private-shop"))
    }

    @Test fun incompleteSavedQuestionIsRecoverableAsInterruptedAfterReopen() {
        val pending = AssistantChatTurn("pending", "本月花了多少")
        val loaded = decodeAssistantChatDay(day, encodeAssistantChatDay(AssistantChatDay(day, listOf(pending))))
        assertEquals(pending.copy(error = ASSISTANT_INTERRUPTED_CHAT), loaded.turns.single())
    }

    @Test fun lateOrSupersededReplyCannotRestoreDeletedHistory() {
        val pending = AssistantChatTurn("old", "第一条")
        val reply = pending.copy(answer = "第一条回复")
        val original = listOf(AssistantChatDay(day, listOf(pending)))
        assertEquals(listOf(reply), completeAssistantChatTurn(original, day, reply).single().turns)
        assertEquals(emptyList<AssistantChatDay>(), completeAssistantChatTurn(emptyList(), day, reply))
        val recreated = listOf(AssistantChatDay(day, listOf(AssistantChatTurn("new", "新对话"))))
        assertSame(recreated, completeAssistantChatTurn(recreated, day, reply))
    }
}
