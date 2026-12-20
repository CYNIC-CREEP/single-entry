package icu.freefeng.singleentry.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class AssistantEntryCommandsTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val today = LocalDate.of(2026, 12, 17)
    private val now = today.atTime(10, 30).atZone(zone).toInstant().toEpochMilli()
    private val yesterday = now - 86_400_000L
    private val lunch = LedgerEntry(id = 1, title = "午饭", amountCents = 1250, timestamp = yesterday)
    private val breakfast = lunch.copy(id = 2, title = "早餐", timestamp = now)
    private val shop = Place(9, "学校食堂", PlaceKind.RESTAURANT, aliases = listOf("小食堂"))
    private val ledger = listOf(lunch, breakfast)
    private fun parse(
        text: String, rows: List<LedgerEntry> = ledger, recent: List<LedgerEntry> = emptyList(),
        preferences: AppPreferences = AppPreferences()
    ) = assistantEntryCommand(text, rows, recent, listOf(shop), preferences, now, zone)

    @Test fun addsASinglePreviewForMultipleDaysAndDirections() {
        val pair = requireNotNull(parse("今天早餐8元，午餐15元"))
        assertEquals(AssistantOperation.ADD, pair.operation)
        assertEquals(listOf("早餐", "午餐"), pair.changes.map { it.after?.title })
        assertEquals(listOf(800L, 1500L), pair.changes.map { it.after?.amountCents })
        assertTrue(pair.changes.all { it.before == null && it.after?.id == 0L })
        assertTrue(pair.changes.all { it.after!!.multiLevelCategories.isNotEmpty() })
        val mixed = parse("请帮我记一笔昨天午饭12.50元，收入工资3,100元，今天支出公交2块钱")!!.changes.map { it.after!! }
        assertEquals(listOf(yesterday, yesterday - 1, now - 2), mixed.map { it.timestamp })
        assertEquals(listOf(1250L, 310000L, 200L), mixed.map { it.amountCents })
        assertEquals(EntryType.INCOME, mixed[1].type)
        assertEquals("salary", mixed[1].incomeSource)
        assertEquals("公交", mixed[2].title)
        assertFalse(pair.canApplyDirectly(AssistantPermission.DIRECT))
    }

    @Test fun datesAndAmountsAreStrictAndInvalidBatchesAreNeverPartiallyAccepted() {
        listOf("记一笔早餐0元", "记一笔午饭-18元", "记一笔早餐8.001元", "记昨天公交2元，午饭",
            "记2026年2月29日午饭18元", "记明天午饭18元", "记2026-12-18午饭18元", "记早餐999999999元",
            "记一笔12元", "记一笔123456789午饭", "记一笔12.345午饭", "记午餐15元，晚餐16.001元",
            "记下个月午饭18元", "记周一公交2元", "记上个月早餐8元",
            "把昨天的午饭金额改成0", "把昨天的午饭改成-3元", "把昨天的午饭改成18.123元", "把昨天午饭的日期改为明天",
            "把昨天的午饭日期改为2026-02-30", "设置13月预算1000元", "本月预算改为2.444元"
        ).forEach { assertNotEquals(it, true, parse(it)?.actionable) }
    }

    @Test fun changingOneFieldKeepsAllOtherFieldsAndAmbiguousMatchesNeedAChoice() {
        val renamed = parse("把昨天的午饭改成黄焖鸡")!!.changes.single()
        assertEquals(AssistantChange(lunch, lunch.copy(title = "黄焖鸡")), renamed)
        assertEquals("City Cafe", parse("修改昨天午饭的名称为 City Cafe")!!.changes.single().after!!.title)
        assertEquals(lunch.copy(amountCents = 1800), parse("刚才那笔实际是18元", recent = listOf(lunch))!!.changes.single().after)
        assertEquals(breakfast.copy(timestamp = yesterday), parse("这笔应该记在昨天", recent = listOf(breakfast))!!.changes.single().after)
        val repeat = lunch.copy(id = 8, amountCents = 1234)
        val ambiguous = parse("将昨天午饭金额改为16.01元", listOf(lunch, repeat))!!
        assertTrue(ambiguous.chooseOne)
        assertEquals(listOf(lunch, repeat), ambiguous.changes.map { it.before })
        assertFalse(ambiguous.accepts(ambiguous.changes, false))
        assertFalse(parse("刚才那笔实际是18元")!!.actionable)
        assertFalse(parse("这笔改成18元", recent = listOf(lunch.copy(title = "旧记录")))!!.actionable)
        assertFalse(parse("把昨天的香蕉改成苹果", recent = listOf(lunch))!!.actionable)
    }

    @Test fun typedPlaceWinsOverAutomaticRecognitionAndUsesSavedAlias() {
        val entry = parse("帮我记一笔肯德基汉堡15元，地点小食堂")!!.changes.single().after!!
        assertEquals("学校食堂", entry.placeName)
        assertEquals(9L, entry.placeId)
        val other = parse("在小食堂吃了午饭12元，记录一下")!!.changes.single().after!!
        assertEquals("午饭", other.title)
        assertEquals("学校食堂", other.placeName)
        val update = parse("把昨天午饭的地点改成小食堂")!!
        assertEquals(AssistantOperation.PLACE, update.operation)
        assertEquals(lunch.copy(placeName = shop.name, placeId = 9), update.changes.single().after)
    }

    @Test fun deleteOnlyExtrasFromTheRequestedDayAndKeepAllDistinctRows() {
        val extra = lunch.copy(id = 3, timestamp = lunch.timestamp + 60_000L)
        val rows = listOf(extra, lunch, breakfast, breakfast.copy(id = 7), lunch.copy(id = 8, note = "外卖"),
            lunch.copy(id = 9, placeName = "学校食堂"), lunch.copy(id = 10, type = EntryType.INCOME))
        val deletion = parse("删除昨天重复记的两笔消费", rows)!!
        assertEquals(AssistantOperation.DELETE, deletion.operation)
        assertEquals(listOf(AssistantChange(extra, null)), deletion.changes)
        assertTrue(deletion.message!!.contains("保留"))
        assertFalse(parse("删除昨天重复的消费")!!.actionable)
        assertFalse(parse("删除上周所有的消费")!!.actionable)
        assertFalse(parse("删除这几笔")!!.actionable)
        assertFalse(parse("删除昨天的两笔消费")!!.actionable)
        val recent = parse("把这几笔都删掉", rows, listOf(lunch, breakfast))!!
        assertEquals(setOf(lunch, breakfast), recent.changes.map { it.before }.toSet())
        assertFalse(recent.chooseOne)
        val displayed = parse("删除上面显示的账目", rows, listOf(extra, breakfast))!!
        assertEquals(setOf(extra, breakfast), displayed.changes.map { it.before }.toSet())
        assertFalse(displayed.chooseOne)
        assertFalse(parse("删除刚才的午饭", rows, listOf(breakfast))!!.actionable)
        val sameDay = parse("删除昨天所有支出", rows)!!
        assertEquals(4, sameDay.changes.size)
        assertFalse(sameDay.chooseOne)
    }

    @Test fun notesAreSeparateFromTransactionsAndAppendToExistingDayUnlessExplicitlyReplaced() {
        val note = parse("今天和朋友聚餐，记录一下")!!.changes.single().after!!
        assertEquals(EntryType.NOTE, note.type)
        assertEquals("和朋友聚餐", note.title)
        assertEquals(0L, note.amountCents)
        val old = note.copy(id = 6)
        val append = parse("今天添加备注：天气晴", listOf(old))!!.changes.single()
        assertEquals(AssistantChange(old, old.copy(title = "和朋友聚餐\n天气晴")), append)
        val replace = parse("把今天的备注改成下雨了", listOf(old))!!.changes.single()
        assertEquals(old.copy(title = "下雨了"), replace.after)
        val transactionNote = parse("把昨天午饭的备注改成打包带走")!!.changes.single()
        assertEquals(lunch.copy(note = "打包带走"), transactionNote.after)
    }

    @Test fun budgetFieldsHaveIndependentOverridesAndNullIsDifferentFromZero() {
        val next = YearMonth.of(2027, 1)
        val change = parse("把下个月预算调整为2000元")!!.budget!!
        assertEquals(AssistantBudgetChange(next, false, null, 200000L), change)
        assertEquals(AssistantBudgetChange(next, true, null, 650000L),
            parse("设置2027年1月收入目标6500元")!!.budget)
        assertEquals(AssistantBudgetChange(null, false, 300000L, 190099L),
            parse("把平均支出预算改为1900.99元")!!.budget)
        assertEquals(AssistantBudgetChange(null, true, 0L, 100000L),
            parse("把平均收入目标调整为1000元")!!.budget)
        val zero = parse("本月预算设为0元")!!.budget!!
        assertEquals(0L, zero.afterCents)
        val reset = parse("把本月预算恢复为平均值", preferences = zero.applyTo(AppPreferences())!!)!!.budget
        assertEquals(zero.reversed(), reset)
    }

    @Test fun queriesNegationsAlreadyCompletedOperationsAndTagsStayOutOfEntryPreviews() {
        listOf("今天早餐8元，午餐15元，一共多少钱？", "记了几笔", "今天支出是多少", "查一下昨天午饭",
            "我已经把昨天午饭改成黄焖鸡了", "今天预算还有多少", "别删昨天的午饭", "不要把这笔改成18元",
            "帮我把午饭的分类改成正餐主食", "这笔应该是什么标签", "帮我把这笔记在餐饮标签",
            "怎么删除昨天的午饭", "把今天的预算改成2000元合适吗", "昨天的午饭改成18元了吗",
            "今天的支出有哪些超过10元", "今天备注是什么", "昨天支出还有几笔大于10元"
        ).forEach { assertNull(it, parse(it, recent = listOf(lunch))) }
    }

    @Test fun dispatchDistinguishesAProductNameFromATagAndAStatementFromAQuestion() {
        fun command(text: String) = assistantCommand(text, ledger, listOf(breakfast), listOf(shop), AppPreferences(), now, zone)
        val rename = command("把昨天的午饭改成黄焖鸡")!!
        assertEquals(AssistantOperation.EDIT, rename.operation)
        assertEquals("黄焖鸡", rename.changes.single().after!!.title)
        assertEquals(AssistantOperation.TAG, command("把昨天的午饭标签改成盖浇饭")!!.operation)
        assertEquals(AssistantOperation.EDIT, command("这笔应该记在昨天")!!.operation)
        assertNull(command("这笔应该记在昨天吗？"))
    }
}
