package icu.freefeng.singleentry.data

import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class AssistantLedgerNamesTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val now = Instant.parse("2026-09-01T02:00:00Z").toEpochMilli()
    private val august = Instant.parse("2026-08-22T02:00:00Z").toEpochMilli()
    private val scope = AssistantQueryScope(
        LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31),
        AssistantQueryFlow.EXPENSE, emptyList(), emptyList(), false, emptySet(), AssistantQueryOrder.RECENT, 10
    )

    @Test fun ordinaryTimeAndAmountQuestionsDoNotRequestLedgerNames() {
        listOf("在哪个月花得最多", "买的是什么时候", "最近的账目金额是多少", "店名的费用是多少",
            "这份明细多少钱", "八月份吃喝花了多少", "我买的是什么价位").forEach { question ->
            assertNull(question, assistantLedgerNameIntent(question))
        }
    }

    @Test fun detailIntentIdentifiesRequestedNameFields() {
        assertEquals(AssistantLedgerNameIntent(titles = true, shops = true), assistantLedgerNameIntent("我吃过什么火锅呀"))
        assertEquals(AssistantLedgerNameIntent(titles = false, shops = true), assistantLedgerNameIntent("我在哪里买的"))
        assertEquals(AssistantLedgerNameIntent(titles = true, shops = false), assistantLedgerNameIntent("有哪些商品"))
        assertEquals(AssistantLedgerNameIntent(titles = true, shops = true, recent = true),
            assistantLedgerNameIntent("最近的高铁订单"))
    }

    @Test fun requestedNamesComeFromMatchedRowsAndStaySeparateFromFacts() {
        val entries = listOf(
            LedgerEntry(id = 1, title = "海底捞", placeName = " 海底捞 ", amountCents = 1000, timestamp = august,
                note = "不发送的备注", routeOrigin = "不发送的路线"),
            LedgerEntry(id = 2, title = " 菌汤锅 ", placeName = "海底捞", amountCents = 2000, timestamp = august - 100),
            LedgerEntry(id = 3, title = "其他月份不相关", placeName = "其他餐馆", amountCents = 2500, timestamp = now),
            LedgerEntry(id = 4, title = "仅备忘录", type = EntryType.NOTE, amountCents = 0, timestamp = august)
        )
        val ordinary = runAssistantLedgerTool(listOf(scope), entries, now, zone)
        assertTrue(ordinary.nameFacts.isBlank())
        assertFalse(ordinary.facts.contains("海底捞"))
        val intent = requireNotNull(assistantLedgerNameIntent("我吃过什么火锅呀"))
        val detail = runAssistantLedgerTool(listOf(scope), entries, now, zone, nameIntent = intent)
        assertEquals(ordinary.facts, detail.facts)
        assertEquals(ordinary.evidence, detail.evidence)
        val names = JSONArray(detail.nameFacts.substringAfterLast('\n')).getJSONObject(0)
        val shops = names.getJSONArray("已记店铺")
        assertEquals(1, shops.length())
        assertEquals("海底捞", shops.getJSONObject(0).getString("名称"))
        assertEquals(2, shops.getJSONObject(0).getInt("笔数"))
        val titles = names.getJSONArray("账目名称")
        assertEquals(1, titles.length())
        assertEquals("菌汤锅", titles.getJSONObject(0).getString("名称"))
        listOf("不发送的备注", "不发送的路线", "其他餐馆", "仅备忘录").forEach {
            assertFalse(it, detail.nameFacts.contains(it))
        }
        assertTrue(assistantLedgerNamesReply(entries.take(2), intent).orEmpty().contains("海底捞"))
    }

    @Test fun wholeLedgerPlanRequiresRecentDetailsAndNameListIsCapped() {
        val entries = (1..8).map { id ->
            LedgerEntry(id = id.toLong(), title = "商品$id", placeName = "店铺$id", amountCents = 100, timestamp = august - id)
        }
        val unbounded = scope.copy(start = null, end = LocalDate.of(2026, 9, 1))
        val intent = AssistantLedgerNameIntent(titles = true, shops = true)
        val broad = runAssistantLedgerTool(listOf(unbounded), entries, now, zone, nameIntent = intent)
        assertTrue(broad.nameFacts.isBlank())
        val recent = runAssistantLedgerTool(listOf(unbounded), entries, now, zone, nameIntent = intent.copy(recent = true))
        val detail = JSONArray(recent.nameFacts.substringAfterLast('\n')).getJSONObject(0)
        assertEquals(6, detail.getJSONArray("账目名称").length())
        assertEquals(6, detail.getJSONArray("已记店铺").length())
        assertEquals(8, detail.getInt("匹配笔数"))
    }
}
