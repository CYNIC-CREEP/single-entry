package icu.freefeng.singleentry.data

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class AssistantChatRequestsTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val today = LocalDate.of(2026, 12, 17)
    private val start = today.atStartOfDay(zone).toInstant().toEpochMilli()
    private val now = today.atTime(13, 0).atZone(zone).toInstant().toEpochMilli()
    private val places = listOf(Place(7, "老乡鸡", PlaceKind.RESTAURANT))
    private val breakfast = LedgerEntry(1, "早餐", 800, timestamp = start).withExpenseTags(listOf("multi:meals:包子"))
    private val lunch = LedgerEntry(2, "午饭", 1519, placeId = 7, timestamp = now)
    private val dinner = LedgerEntry(3, "老乡鸡晚餐", 2001, timestamp = start - 1)
    private val income = LedgerEntry(4, "工资", 300000, type = EntryType.INCOME, timestamp = start + 1)
    private val note = LedgerEntry(5, "老乡鸡打车", 0, type = EntryType.NOTE, timestamp = now)
    private val future = lunch.copy(id = 6, timestamp = now + 1)
    private val ledger = listOf(breakfast, lunch, dinner, income, note, future)
    private val preferences = AppPreferences()

    private fun daysAgo(days: Long) = today.minusDays(days).atStartOfDay(zone).toInstant().toEpochMilli()
    private fun bills(question: String, rows: List<LedgerEntry> = ledger) =
        localAssistantBills(question, rows, places, now, zone)
    private fun export(question: String, recent: List<LedgerEntry> = emptyList()) =
        assistantExportRequest(question, ledger, recent, places, now, zone)

    @Test fun lookupsIncludeRowsWhileGreetingsAndExplicitSummaryOnlyQuestionsDoNot() {
        for (text in listOf("你好", "小橘，早上好！", "谢谢你", "你是谁？", "你能做什么", "小橘，你有哪些功能？")) {
            assertTrue(text, plainAssistantChat(text))
            assertFalse(text, wantsBillRows(text))
            assertNull(text, bills(text))
        }
        for (text in listOf("今天花了多少钱", "最近一个月老乡鸡吃了几次", "上周打车花了多少", "本月收入有几笔")) {
            assertTrue(text, wantsBillRows(text))
        }
        for (text in listOf("本月账单分析",
            "本周账单和上周相比有什么变化", "昨天的账单只要总额", "不用列出今日账单",
            "导出今天的账单", "把账单里的早餐改为咖啡", "怎么查询账单")) {
            assertFalse(text, wantsBillRows(text))
            assertNull(text, bills(text))
        }
        assertFalse(plainAssistantChat("你好，列出今天的账单"))
        assertTrue(wantsBillRows("列出本月的消费明细并分析"))
        assertNull(bills("列出本月的消费明细并分析"))
    }

    @Test fun todayAndYesterdayUseLocalMidnightExcludeNotesAndStopAtNow() {
        for (text in listOf("今天的账单", "查看今日账目", "列出今天的帐单")) {
            val result = requireNotNull(bills(text))
            assertEquals(text, listOf(lunch, income, breakfast), result.entries)
            assertEquals("2026-12-17", result.label)
        }
        assertEquals(listOf(income), bills("查看今天的收入")!!.entries)
        assertEquals(listOf(lunch, breakfast), bills("查一下今天的支出")!!.entries)
        assertEquals(listOf(dinner), bills("昨日账单")!!.entries)
        assertTrue(bills("昨天的收入记录")!!.entries.isEmpty())
        assertNull(bills("明天的账单"))
    }

    @Test fun ordinaryTotalsShowBillsAndKeepContextAfterReopeningAndCourtesyTurns() {
        val text = "今天花了多少钱"
        val first = localAssistantBills(text, ledger, places, now, zone, configured = true)!!
        assertEquals(listOf(lunch, breakfast), first.entries)
        assertTrue(first.showRows)
        assertTrue(first.reply().contains("23.19"))
        val query = AssistantQueryTurn(text, reusableScope = first.scope)
        val turn = AssistantChatTurn("query", text, answer = first.reply(), followUp = query, local = true)
        val thanks = AssistantChatTurn("thanks", "谢谢", "不客气")
        val day = AssistantChatDay(today.toString(), listOf(turn, thanks))
        val previous = decodeAssistantChatDay(day.day, encodeAssistantChatDay(day)).turns.lastReadTurn()!!
        assertEquals(turn, previous)
        val second = localAssistantBills("那昨天呢？", ledger, places, now, zone, true, previous)!!
        assertEquals(listOf(dinner), second.entries)
        assertTrue(second.showRows)
        assertTrue("20.01" in second.reply())
        assertNull((day.turns + thanks.copy(question = "帮我改一下标签")).lastReadTurn())
    }

    @Test fun explicitSummaryCanBeFollowedByARequestForFreshDetails() {
        val text = "今天花了多少钱，只要总额"
        val result = localAssistantBills(text, ledger, places, now, zone, true)!!
        assertFalse(result.showRows)
        val previous = AssistantChatTurn("q", text, result.reply(), followUp = AssistantQueryTurn(text, reusableScope = result.scope))
        for (details in listOf("给我账单", "明细呢？", "把账单给我", "列出明细")) {
            val updated = localAssistantBills(details, ledger - lunch, places, now, zone, true, previous)!!
            assertEquals(listOf(breakfast), updated.entries)
            assertTrue(updated.showRows)
            assertFalse(updated.reply().contains("23.19"))
        }
        assertTrue(wantsBillRows("那上个月呢", verifiedLookup = true))
        for (nonQuery in listOf("好的", "你可以做什么", "分析本月消费", "查一下餐费，只说金额", "预算还有多少")) {
            assertFalse(nonQuery, wantsBillRows(nonQuery, verifiedLookup = true))
        }
    }

    @Test fun merchantLookupUsesRecordedPlaceOrTitleAcrossExactlyThirtyLocalDays() {
        val boundary = lunch.copy(id = 7, placeId = null, placeName = "老乡鸡", timestamp = daysAgo(29))
        val outside = boundary.copy(id = 8, timestamp = daysAgo(29) - 1)
        val query = "查看最近一个月在老乡鸡的账单"
        val result = requireNotNull(bills(query, ledger + boundary + outside))
        assertEquals("2026-11-18 至 2026-12-17", result.label)
        assertEquals(listOf(lunch, dinner, boundary), result.entries)
        assertEquals("相关支出有 3 笔，共计 50.39 元", assistantBillSummary(result.entries))
    }

    @Test fun sixtyDayTaxiListingUnionsBothTagsOnceAndIgnoresOtherTravelCosts() {
        val taxi = "multi:travel:出租车"
        val rideshare = "multi:travel:网约车"
        val first = breakfast.copy(id = 7, timestamp = daysAgo(59), title = "去车站").withExpenseTags(listOf(taxi))
        val second = first.copy(id = 8, timestamp = daysAgo(23), title = "滴滴").withExpenseTags(listOf(rideshare))
        val both = first.copy(id = 9, timestamp = now, title = "回家").withExpenseTags(listOf(taxi, rideshare))
        val outside = first.copy(id = 10, timestamp = first.timestamp - 1)
        val bus = first.copy(id = 11, title = "公交").withExpenseTags(listOf("multi-group:travel"))
        val result = bills("列出最近两个月的打车账单", ledger + listOf(first, second, both, outside, bus))!!
        assertEquals("2026-10-19 至 2026-12-17", result.label)
        assertEquals(listOf(both, second, first), result.entries)
        assertEquals("相关支出有 3 笔，共计 24.00 元", assistantBillSummary(result.entries))
    }

    @Test fun summaryKeepsDirectionsAndCentsSeparateAndDatesUseAllRows() {
        val rows = listOf(lunch, breakfast, income, dinner, note)
        assertEquals("相关支出有 3 笔，共计 43.20 元\n相关收入有 1 笔，共计 3000.00 元", assistantBillSummary(rows))
        assertEquals("2026-12-16 至 2026-12-17", billDateLabel(rows, zone))
        assertEquals("2026-12-17", billDateLabel(listOf(income, breakfast), zone))
        assertEquals("", assistantBillSummary(listOf(note)))
        assertEquals("相关支出有 2 笔，共计 184467440737095516.14 元",
            assistantBillSummary(listOf(lunch, dinner).map { it.copy(amountCents = Long.MAX_VALUE) }))
    }

    @Test fun ambiguousCoffeeNameOffersTwoIndependentNonDirectChangesOnTheSameRow() {
        fun plan(text: String) = assistantCommand(text, ledger, emptyList(), places, preferences, now, zone)
        val original = plan("把早餐改为咖啡")
        val question = requireNotNull(ambiguousEdit(original, preferences))
        assertEquals("咖啡", question.newValue)
        assertEquals(AssistantOperation.EDIT, question.rename.operation)
        assertEquals(AssistantOperation.TAG, question.relabel.operation)
        assertEquals(AssistantChange(breakfast, breakfast.copy(title = "咖啡")), question.rename.changes.single())
        val label = question.relabel.changes.single()
        assertEquals(breakfast, label.before)
        assertEquals(breakfast.title, label.after!!.title)
        assertEquals(breakfast.amountCents, label.after!!.amountCents)
        assertEquals("multi:drinks:咖啡", label.after!!.category)
        assertFalse(question.rename.canApplyDirectly(AssistantPermission.DIRECT))
        assertFalse(question.relabel.canApplyDirectly(AssistantPermission.DIRECT))
        assertNull(ambiguousEdit(plan("把早餐的名称改为咖啡"), preferences))
        assertNull(ambiguousEdit(plan("把早餐的标签改为咖啡"), preferences))
        assertNull(ambiguousEdit(plan("把早餐改成零食"), preferences))
        assertNull(ambiguousEdit(original, preferences.copy(hiddenMultiExpenseItems = setOf("multi:drinks:咖啡"))))
    }

    @Test fun calendarExportsHaveInclusiveDatesAndNoImplicitFilters() {
        val month = requireNotNull(export("导出本月账单为PDF"))
        assertNull(month.error)
        assertEquals(BillExportFormat.PDF, month.format)
        assertEquals(BillExportRange(today.withDayOfMonth(1), today, BillExportPeriod.MONTH), month.range)
        assertNull(month.selection)
        val custom = requireNotNull(export("导出12月1日到12月17日的账单"))
        assertNull(custom.error)
        assertEquals(BillExportRange(today.withDayOfMonth(1), today), custom.range)
        assertNull(custom.selection)
        val day = requireNotNull(export("导出今天的账单"))
        assertNull(day.error)
        assertEquals(BillExportRange(today, today), day.range)
        assertNull(day.selection)
        assertEquals(BillExportFormat.MARKDOWN, export("把今年的账单导出为Markdown")!!.format)
        assertEquals(BillExportFormat.MARKDOWN, export("生成本月账单MD")!!.format)
        assertEquals(BillExportFormat.TEXT, export("导出昨日账单为TXT")!!.format)
    }

    @Test fun exportsOfMatchesPreserveTheWholeRequestedScopeAndOnlyMatchingRows() {
        val previous = listOf(lunch, dinner)
        val selected = requireNotNull(export("把这些导出成Excel", previous))
        assertNull(selected.error)
        assertEquals(BillExportFormat.EXCEL, selected.format)
        assertEquals(previous, selected.selection)
        assertEquals(BillExportRange(today.minusDays(1), today), selected.range)
        val merchant = requireNotNull(export("把最近一个月老乡鸡的账单导出为PDF"))
        assertNull(merchant.error)
        assertEquals(BillExportFormat.PDF, merchant.format)
        assertEquals(BillExportRange(today.minusDays(29), today), merchant.range)
        assertEquals(previous, merchant.selection)
        assertEquals(3520L, billExportSnapshot(merchant.selection!!, merchant.range!!, today, zone).expenseCents)
    }

    @Test fun exportsRejectFutureInvalidAndUnresolvedScopesWithoutFallingBackToAllEntries() {
        for (text in listOf("把这些导出成Excel", "导出明天的账单", "导出2月30日账单", "导出今天不存在的店铺账单",
            "导出12月17日到12月1日的账单", "导出12月1日到12月18日的账单", "导出昨天和今天的账单")) {
            val request = requireNotNull(export(text))
            assertFalse(text, request.error.isNullOrBlank())
            assertNull(text, request.selection)
            assertNull(text, request.range)
        }
        for (text in listOf("不要导出昨天的账单", "怎么导出账单", "能不能导出成Excel", "今天的账单", "取消导出")) {
            assertNull(text, export(text))
        }
    }

    @Test fun genericExportKeepsDefaultPreviewAndCalendarPeriodsCapOnlyAtToday() {
        assertEquals(AssistantExport(null, null), export("导出账单"))
        assertEquals(AssistantExport(BillExportRange(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30),
            BillExportPeriod.MONTH), null), export("导出上个月账单"))
        assertEquals(AssistantExport(BillExportRange(today.withDayOfYear(1), today, BillExportPeriod.YEAR), null),
            export("导出今年账单"))
        assertEquals(AssistantExport(BillExportRange(today.withDayOfMonth(1), today, BillExportPeriod.MONTH),
            BillExportFormat.MARKDOWN), export("把本月账单导出为Markdown"))
        val explicit = AssistantExport(BillExportRange(today.withDayOfMonth(1), today.minusDays(1)), BillExportFormat.PDF)
        assertEquals(explicit, export("帮我导出12月1日至12月16日账单PDF"))
        assertEquals(explicit, export("导出12月1号到16号的账单为 PDF"))
        val priorYear = today.minusYears(1).minusDays(1)
        assertEquals(BillExportRange(priorYear, priorYear), export("导出去年12月16日账单")!!.range)
        assertEquals(BillExportRange(today.minusDays(1), today), export("导出昨天至今天的账单")!!.range)
    }

    @Test fun followingUpAlwaysIntersectsThePreviousRevisionWithEveryNewQualifier() {
        val previous = listOf(income, dinner, breakfast)
        assertEquals(previous, export("把刚才这些导出为Excel", previous)!!.selection)
        assertEquals(listOf(dinner), export("把这些里面老乡鸡的账单导出为PDF", previous)!!.selection)
        assertEquals(listOf(income), export("把这些里的收入导出为Excel", previous)!!.selection)
        assertEquals(listOf(breakfast), export("把这些今天的支出导出为 Excel", previous)!!.selection)
        assertNotNull(export("把这些里面今天老乡鸡的账单导出为PDF", previous)!!.error)
        assertNotNull(export("把这些里面不存在的名称导出为PDF", previous)!!.error)
        assertNotNull(export("把这些导出为Excel", listOf(dinner, lunch.copy(amountCents = 1)))!!.error)
    }

    @Test fun incomeAndExpenseFiltersAndShopNamesSurviveFormatAndVerbRemoval() {
        val merchant = requireNotNull(export("导出最近一个月老乡鸡的账单为 Excel"))
        assertEquals(BillExportFormat.EXCEL, merchant.format)
        assertEquals(listOf(lunch, dinner), merchant.selection)
        assertEquals(listOf(income), export("只导出本月收入账单")!!.selection)
        assertEquals(listOf(lunch, breakfast, dinner), export("导出本月账单，只要支出")!!.selection)
        val shop = breakfast.copy(id = 9, title = "成都我为你餐厅")
        val different = breakfast.copy(id = 10, title = "都你餐厅")
        val request = assistantExportRequest("帮我导出本月成都我为你餐厅的账单为 Excel", listOf(shop, different),
            emptyList(), emptyList(), now, zone)
        assertEquals(listOf(shop), request!!.selection)
    }
}
