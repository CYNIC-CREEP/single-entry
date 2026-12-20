package icu.freefeng.singleentry.data

import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class AssistantFollowUpsTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val now = Instant.parse("2026-12-17T06:31:00Z").toEpochMilli()
    private val prefs = AppPreferences()
    private val batch = requireNotNull(assistantCommand("今天早餐8元，午餐15元", emptyList(),
        emptyList(), emptyList(), prefs, now, zone)).changes.mapIndexed { index, change ->
        requireNotNull(change.after).copy(id = 11L + index)
    }
    private val breakfast = batch.first()
    private val lunch = batch.last()
    private val history = batch + breakfast.copy(id = 9, timestamp = now - 86400000)

    private fun ask(text: String, recent: List<LedgerEntry> = batch, previous: String? = null,
        entries: List<LedgerEntry> = history) = conversationCommand(text, entries, recent, emptyList(), prefs, now,
            previous?.let { AssistantChatTurn("local", it, "已完成", affected = recent.map(AssistantChatEntryRef::from)) }, zone)

    @Test fun screenshotRenameTouchesOnlyTheJustAddedBreakfastEvenIfThereIsAnOlderOne() {
        for (text in listOf("把早餐改为咖啡", "把早餐8元改成咖啡8元", "把早餐名字改成咖啡", "把早餐改成咖啡", "把早餐8元改为咖啡")) {
            val plan = requireNotNull(ask(text)) { text }
            assertEquals(text, AssistantOperation.EDIT, plan.operation)
            assertEquals(text, listOf(AssistantChange(breakfast, breakfast.copy(title = "咖啡"))), plan.changes)
            assertFalse(plan.chooseOne)
            assertFalse(plan.canApplyDirectly(AssistantPermission.DIRECT))
            assertNull(assistantLedgerAction(text))
        }
        assertEquals(800L, breakfast.amountCents)
        assertEquals(1500L, lunch.amountCents)
    }

    @Test fun ambiguousRowsRequireChoosingAndExplicitDatesTakePriority() {
        assertTrue(ask("把早餐改为咖啡", emptyList())!!.chooseOne)
        val changed = ask("把昨天的早餐改成咖啡")!!.changes.single()
        assertEquals(9L, changed.before?.id)
        assertFalse(ask("把早餐8元改成咖啡18元")!!.actionable)
        assertFalse(ask("把早餐999元改成咖啡8元")!!.actionable)
        assertNull(ask("不要把早餐改为咖啡"))
        assertNull(ask("怎么把早餐改成咖啡？"))
    }

    @Test fun explicitTagAndSpokenCorrectionsAreDistinct() {
        val tag = ask("把今天的早餐标签改成咖啡")!!
        assertEquals(AssistantOperation.TAG, tag.operation)
        val changed = tag.changes.single().after!!
        assertEquals("早餐", changed.title)
        assertEquals("multi:drinks:咖啡", changed.category)
        val corrected = ask("我说的是名字，不是标签", listOf(changed), "把早餐改为咖啡", listOf(changed))!!
        assertEquals(AssistantOperation.EDIT, corrected.operation)
        assertEquals(changed.copy(title = "咖啡"), corrected.changes.single().after)
        assertFalse(corrected.canApplyDirectly(AssistantPermission.DIRECT))
        val renamed = changed.copy(title = "咖啡")
        val noop = ask("我说的是名字，不是标签", listOf(renamed), "把早餐改为咖啡", listOf(renamed))!!
        assertFalse(noop.actionable)
        assertTrue(noop.message!!.contains("已经"))
        assertFalse(ask("我说的是名字，不是标签", emptyList())!!.actionable)
    }

    @Test fun suggestionsCannotReinterpretFieldOrUseANumberFromAnotherField() {
        fun suggest(text: String, rewritten: String) = modelCommandPreview(text, rewritten, history, batch, emptyList(), prefs, now, zone)
        assertNull(suggest("把早餐改为咖啡", "把早餐标签改为咖啡"))
        assertNull(suggest("把早餐标签改为咖啡", "把早餐名字改成咖啡"))
        assertNull(suggest("把今天早餐8元改成咖啡8元", "把今天早餐金额改成18元"))
    }

    @Test fun ordinalAndOmittedSubjectRespectTheLastSelection() {
        val second = ask("把第二笔改成16元")!!
        assertEquals(listOf(AssistantChange(lunch, lunch.copy(amountCents = 1600L))), second.changes)
        assertTrue(useDisplayedRows("把第二笔改成16元"))
        assertFalse(ask("把第3笔改成15元")!!.actionable)
        val recent = listOf(lunch)
        assertEquals("拉面", ask("再改成拉面", recent)!!.changes.single().after?.title)
        assertEquals(1200L, ask("金额改为12元", recent)!!.changes.single().after?.amountCents)
        assertTrue(ask("改为12元")!!.chooseOne)
        assertFalse(ask("再改为12元", emptyList())!!.actionable)
    }

    @Test fun consecutiveOrdinalEditsKeepTheOriginalOrderAndVerifyEveryRevision() {
        fun turn(id: String, rows: List<LedgerEntry>) =
            AssistantChatTurn(id, "编辑", "已保存", affected = rows.map(AssistantChatEntryRef::from))
        val renamed = breakfast.copy(title = "咖啡")
        val turns = listOf(turn("1", batch), turn("2", listOf(renamed)))
        val byId = listOf(renamed, lunch).associateBy { it.id }
        val prior = ordinalBatch("第二笔改成16元", turns, byId)!!
        assertEquals(listOf(renamed, lunch), prior)
        assertEquals(lunch, ask("第二笔改成16元", prior, entries = prior)!!.changes.single().before)
        assertTrue(ordinalBatch("第二笔改成16元", turns, byId - lunch.id)!!.isEmpty())
        assertNull(ordinalBatch("改成16元", turns, byId))
        assertNull(ordinalBatch("第二笔改成16元", turns + turn("3", listOf(lunch.copy(id = 44))), byId))
    }

    @Test fun localReferencesRestoreWithoutWritingRawDetailsOrReplayingAStaleBatch() {
        val turn = AssistantChatTurn("r", "刚才记的两笔", "已保存", affected = batch.map(AssistantChatEntryRef::from))
        val json = encodeAssistantChatDay(AssistantChatDay("2026-12-17", listOf(turn)))
        assertFalse(json.contains("早餐"))
        val decoded = decodeAssistantChatDay("2026-12-17", json).turns.single()
        assertEquals(batch, decoded.operationRows(history.associateBy { it.id }, false))
        assertTrue(decoded.operationRows(mapOf(lunch.id to lunch), false).isEmpty())
        assertTrue(decoded.operationRows(mapOf(lunch.id to lunch, breakfast.id to breakfast.copy(title = "咖啡")), false).isEmpty())
        val old = org.json.JSONObject(json)
        old.getJSONArray("turns").getJSONObject(0).remove("affected")
        assertTrue(decodeAssistantChatDay("2026-12-17", old.toString()).turns.single().affected.isEmpty())
    }

    @Test fun capabilityQuestionsUseTheActualPermission() {
        assertTrue(assistantCapabilityAnswer("你能做什么？", AssistantPermission.READ_ONLY)!!.contains("仅查询"))
        assertTrue(assistantCapabilityAnswer("你现在有哪些权限？", AssistantPermission.DIRECT)!!.contains("直接执行"))
        assertTrue(assistantCapabilityAnswer("你能帮我做些什么", AssistantPermission.CONFIRM)!!.contains("核对"))
        assertNull(assistantCapabilityAnswer("你能帮我分析这个月吗", AssistantPermission.DIRECT))
    }

    @Test fun rememberedRulesNormalizeRepeatedSpacesBeforeDetectingConflicts() {
        val first = breakfast.copy(title = "Coffee Club")
        val second = lunch.copy(title = "coffee  club").withExpenseTags(listOf("multi:meals:包子", "multi:meals:盖浇饭"))
        val both = listOf(first, second)
        val command = ask("把这些全部改成咖啡，以后也这样记", both, entries = both)!!
        assertFalse(command.allowRule)
        assertFalse(command.requestRule)
    }
}
