package icu.freefeng.singleentry.data

import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class BillShopInsightsTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val day = LocalDate.of(2026, 12, 17)
    private val now = day.atStartOfDay(zone).toInstant().toEpochMilli()
    private fun row(id: Long, cents: Long, place: String? = "秘密小店", days: Int = 0) =
        LedgerEntry(id, "私人项目", cents, placeName = place, note = "私人备注", timestamp = now - days * 86400000L)
    private val rows = listOf(row(1, 1099), row(2, 1000, days = 1), row(3, 900, "另一家"),
        row(4, 200000).copy(type = EntryType.INCOME), row(5, 0).copy(type = EntryType.NOTE),
        row(6, 2000, null))
    private val enabled = BillExportOptions(aiAnalysis = true)
    private fun preview(options: BillExportOptions = enabled) =
        billExportSnapshot(rows, BillExportRange(day.minusDays(5), day), day, zone, options)
    private val config = AssistantConfig("https://example.test/v1", "local-test", "test-value")

    @Test fun onlyRecordedExpensePlacesProduceShopFacts() {
        val shops = billShops(preview())
        assertEquals(listOf(BillShop("秘密小店", 2099, 2, 2), BillShop("另一家", 900, 1, 1)), shops)
        assertTrue(billShops(preview(enabled.copy(includePlaces = false))).isEmpty())
        val facts = PdfAnalysisFacts(preview())
        assertFalse(facts.data.contains("秘密小店"))
        assertEquals("这段时间记了 4 笔支出，一共 49.99 元。", facts.render("这段时间记了{支出笔数}支出，一共{总支出}。"))
        assertNull(facts.render("一共消费了999元。"))
        assertNull(facts.render("{总支出}，其中还有{未知}。"))
        assertNull(facts.render("{支出笔数}支出共999元。"))
    }

    @Test fun disabledOrDetailOnlyExportsNeverOpenTheProvider() = runBlocking {
        for (options in listOf(BillExportOptions(),
                enabled.copy(includeSummary = false), BillExportOptions.Analysis)) {
            val result = preparePdfAnalysis(preview(options)) { fail("credential read without consent"); null }
            assertEquals(PdfAnalysisResult.Disabled, result)
        }
    }

    @Test fun sendsOnlyAnonymousSummariesAndSubstitutesVerifiedNumbers() = runBlocking {
        var received = ""
        val mock = AssistantTransport { _, _, _, bytes ->
            received = requireNotNull(bytes).toString(Charsets.UTF_8)
            val choice = JSONObject().put("finish_reason", "stop").put("message",
                JSONObject().put("content", "最大一笔是{最大单笔}，其他几笔一共{不计最大一笔的支出}。"))
            200 to JSONObject().put("choices", JSONArray().put(choice)).toString()
        }
        val report = preparePdfAnalysis(preview(enabled.copy(includePlaces = false, includeTags = false)), mock) { config }
        assertTrue(received.isNotBlank())
        for (hidden in listOf("私人备注", "私人项目", "秘密小店", "另一家", "2026-12", config.apiKey)) {
            assertFalse(hidden, hidden in received)
        }
        assertFalse(received.contains("{类别甲}"))
        assertEquals(PdfAnalysisResult.Ready("最大一笔是 20.00 元，其他几笔一共 29.99 元。"), report)
    }

    @Test fun noConnectionOrConfigurationIsReportedBeforeSaving() = runBlocking {
        val result = preparePdfAnalysis(preview(), AssistantTransport { _,_,_,_ -> 503 to "" }) { config }
        assertTrue((result as PdfAnalysisResult.Failed).reason.contains("503"))
        val missing = preparePdfAnalysis(preview()) { null } as PdfAnalysisResult.Failed
        assertTrue(missing.reason.contains("选择模型"))
    }

    @Test fun emptyShopAndIncomeOnlySnapshotsStillRequestRealAnalysis() = runBlocking {
        val input = rows.filter { it.type == EntryType.INCOME }.map { it.copy(placeName = null) }
        val snapshot = billExportSnapshot(input, BillExportRange(day, day), day, zone, enabled)
        assertTrue(billShops(snapshot).isEmpty())
        var calls = 0
        val mock = AssistantTransport { _, _, _, bytes ->
            calls++
            val payload = JSONObject(requireNotNull(bytes).toString(Charsets.UTF_8))
            val facts = payload.getJSONArray("messages").getJSONObject(1).getString("content")
            assertTrue(facts.contains("{总收入}"))
            assertFalse(facts.contains("总支出"))
            200 to """{"choices":[{"message":{"content":"记下了{收入笔数}收入，总共{总收入}。"},"finish_reason":"stop"}]}"""
        }
        val report = preparePdfAnalysis(snapshot, mock) { config }
        assertEquals(1, calls)
        assertEquals(PdfAnalysisResult.Ready("记下了 1 笔收入，总共 2000.00 元。"), report)
    }

    @Test fun anUnverifiedResponseCannotBeRecordedAsSuccessfulAnalysis() = runBlocking {
        val invalid = AssistantTransport { _, _, _, _ ->
            200 to """{"choices":[{"message":{"content":"本月花了9999元，一共20笔。"},"finish_reason":"stop"}]}"""
        }
        val failed = preparePdfAnalysis(preview(), invalid) { config }
        assertTrue(failed is PdfAnalysisResult.Failed)
        val facts = PdfAnalysisFacts(preview())
        assertNotNull(facts.render("记了4笔支出，一共49.99元。"))
        assertNull(facts.render("记了4笔支出，一共49.99元，另有0.01元。"))
        assertNull(facts.render("记了49.99笔支出，一共4元。"))
    }

    @Test fun chatAcceptsCsvWithFieldRequestsAndStillRequiresAnExportVerb() {
        fun parse(text: String) = assistantExportRequest(text, rows, emptyList(), emptyList(), now, zone)
        val simple = parse("导出本月账单为CSV，只保留日期、账单名、收入和支出金额")!!
        assertNull(simple.error)
        assertEquals(BillExportFormat.CSV, simple.format)
        assertEquals(BillExportOptions.Analysis, simple.options)
        val private = parse("把本月账单导出为CSV，去除所有备注和标签")!!
        assertNull(private.error)
        assertEquals(BillExportFormat.CSV, private.format)
        assertEquals(BillExportOptions(includeNotes = false, includeTags = false), private.options)
        assertNull(parse("不要导出本月CSV"))
        assertNull(parse("如何使用CSV格式导出"))
    }
}
