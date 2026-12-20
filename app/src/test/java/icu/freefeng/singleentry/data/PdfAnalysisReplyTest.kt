package icu.freefeng.singleentry.data

import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class PdfAnalysisReplyTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val day = LocalDate.of(2026, 12, 17)
    private val date = day.atStartOfDay(zone).toInstant().toEpochMilli()
    private val options = BillExportOptions(includeTags = false, includePlaces = false, aiAnalysis = true)
    private val snapshot = billExportSnapshot(
        listOf(
            LedgerEntry(14, "早餐", 800, timestamp = date, note = "private"),
            LedgerEntry(15, "午餐", 1500, timestamp = date)
        ), BillExportRange(day.withDayOfMonth(1), day), day, zone, options
    )
    private val config = AssistantConfig("https://example.test/v1", "test", "test-placeholder")
    private val response = "本期记了{支出笔数}支出，合计{总支出}。"
    private val expected = PdfAnalysisResult.Ready("本期记了 2 笔支出，合计 23.00 元。")

    private fun json(content: Any, finish: String = "stop"): String {
        val message = JSONObject().put("role", "assistant").put("content", content)
            .put("reasoning_content", "hidden")
        val choice = JSONObject().put("message", message).put("finish_reason", finish)
        return JSONObject().put("choices", JSONArray().put(choice)).toString()
    }

    private suspend fun analyze(body: String) = preparePdfAnalysis(snapshot, AssistantTransport { _, _, _, _ ->
        200 to body
    }) { config }

    private fun selection(vararg drafts: Pair<String, String>): String {
        val items = JSONArray()
        for ((id, text) in drafts) items.put(JSONObject().put("id", id).put("text", text))
        return JSONObject().put("items", items).toString()
    }

    @Test fun modelSelectsAndRewritesSpecificObservationsWithPhoneVerifiedFigures() = runBlocking {
        val chosen = selection(
            "large" to "最大的一笔花了{最大单笔}元，占{最大单笔占比}％，其他支出只有{不计最大一笔的支出}。",
            "small" to "还有不超过{小额上限}的小开销，{小额笔数}共花了{小额合计}。"
        )
        val result = analyze(json("```json\n$chosen\n```")) as PdfAnalysisResult.Ready
        assertFalse(result.selectionOnly)
        assertTrue(result.text, result.text.startsWith("最大的一笔花了 15.00 元，占 65.2%"))
        assertTrue(result.text, "1 笔共花了 8.00 元。" in result.text)
        assertFalse("{" in result.text)
    }

    @Test fun invalidWordingCannotOverrideAnExplicitlySelectedFact() = runBlocking {
        for (rewrite in listOf(
            "花了9999元", "记了{未知笔数}支出，一共{总支出}。",
            "最大一笔{总支出}，记了{支出笔数}。",
            "{期间}记了{支出笔数}支出，一共{总支出}，另外还有99元。"
        )) {
            val result = analyze(json(selection("count" to rewrite))) as PdfAnalysisResult.Ready
            assertTrue(result.selectionOnly)
            assertEquals("这段时间记了 2 笔支出，一共花了 23.00 元。", result.text)
        }
    }

    @Test fun noFabricatedAnalysisWithoutAnActualApplicableModelSelection() = runBlocking {
        for (invalid in listOf(
            selection(), selection("top" to response), selection("peak" to response),
            selection("count" to response, "count" to response),
            selection("count" to response) + " appended", """{"items":["count"]}""",
            """{"items":[{"id":"count","text":null}]}""", """{"items":[{"id":"count"}]}"""
        )) assertTrue(invalid, analyze(json(invalid)) is PdfAnalysisResult.Failed)
    }

    @Test fun onlyAvailableDraftsAreOfferedWithNoLedgerDetails() {
        val rows = snapshot.entries + listOf(
            LedgerEntry(16, "隐私项目", 5100, timestamp = date - 86400000, note = "备注保密", placeName = "门店保密"),
            LedgerEntry(17, "工资", 5000, timestamp = date, type = EntryType.INCOME)
        )
        val facts = PdfAnalysisFacts(billExportSnapshot(rows, snapshot.range, day, zone, options))
        val choices = JSONObject(facts.data).getJSONObject("候选")
        for (hidden in listOf("早餐", "午餐", "工资", "隐私项目", "备注保密", "门店保密", "2026年", "类别甲")) {
            assertFalse(hidden in facts.data)
        }
        assertFalse(choices.has("top"))
        for (key in listOf("peak", "small", "count", "balance", "daily", "large")) {
            assertTrue(choices.getJSONArray(key).length() >= 2)
            val result = facts.review(selection(key to "跳过错误的9999元"))!!
            assertTrue(result.selectionOnly)
            assertFalse(result.text.contains('{'))
            if (key == "balance") assertTrue(result.text, "-24.00 元" in result.text)
        }
        val incomeOnly = PdfAnalysisFacts(billExportSnapshot(listOf(rows.last()), snapshot.range, day, zone, options))
        val incomeSelections = JSONObject(incomeOnly.data).getJSONObject("候选")
        assertEquals(1, incomeSelections.length())
        assertFalse(incomeOnly.data.contains("支出"))
        assertTrue(incomeOnly.review(selection("count" to "无效措辞"))!!.text.contains("50.00 元"))
    }

    @Test fun sendsFieldsForModelWordingRatherThanTextToEcho() {
        val facts = PdfAnalysisFacts(snapshot)
        val topics = JSONObject(facts.data).getJSONObject("候选")
        assertEquals(listOf("{最大单笔}", "{最大单笔占比}", "{不计最大一笔的支出}"),
            topics.getJSONArray("large").let { list -> List(list.length()) { list.getString(it) } })
        assertFalse("其余的加起来" in facts.data)
        val repeated = facts.review(selection("large" to "{最大单笔}，{最大单笔占比}，{不计最大一笔的支出}"))!!
        assertTrue(repeated.selectionOnly)
        assertTrue(repeated.text.contains("15.00 元"))
    }

    @Test fun acceptedPlaceholdersAreRenderedWithLocalValuesOnAllStyles() = runBlocking {
        for (style in PdfStyle.entries) {
            val frozen = snapshot.copy(pdfStyle = style)
            val analysis = preparePdfAnalysis(frozen, AssistantTransport { _,_,_,_ -> 200 to json(response) }) { config }
            assertEquals(expected, analysis)
            val exported = frozen.copy(aiText = (analysis as PdfAnalysisResult.Ready).text)
            assertEquals(expected.text, pdfAnalysisText(exported))
        }
    }

    @Test fun stripsReasoningAndAcceptsVisibleSegmentsIncludingSplitMarkers() = runBlocking {
        val parts = JSONArray()
            .put(JSONObject().put("type", "reasoning").put("text", "不要输出"))
            .put(JSONObject().put("type", "text").put("text", "<think>private</think>本期记了{支出"))
            .put(JSONObject().put("type", "output_text").put("text", "笔数}支出，合计{总支出}。"))
        assertEquals(expected, analyze(json(parts)))
        assertEquals(expected, analyze(json("本期记了**｛ 支出笔数 ｝**笔支出，合计｛总支出｝元。")))
    }

    @Test fun completeStreamIsUsableEvenWhenTheProviderIgnoresStreamFalse() = runBlocking {
        fun event(text: String) = "data: " + JSONObject().put("choices", JSONArray().put(
            JSONObject().put("delta", JSONObject().put("content", text)))) + "\n\n"
        val stream = event("本期记了{支出") + event("笔数}支出，合计{总支出}。")
        assertEquals(expected, analyze(stream + "data: [DONE]\n\n"))
        assertTrue(analyze(stream) is PdfAnalysisResult.Failed)
    }

    @Test fun neverTreatsFailuresOrUnverifiableTextAsTheFinalAnalysis() = runBlocking {
        val failures = listOf(
            json(JSONObject.NULL, "length") to "没有写完",
            json("") to "正文",
            json("总支出9999元，一共2笔。") to "无法核对",
            json("本期记了{支出笔数}，收入{不存在}。") to "无法核对",
            """{"error":{"message":"private"}}""" to "拒绝",
            "<html>bad gateway</html>" to "接口"
        )
        for ((body, expectedHint) in failures) {
            val result = analyze(body)
            assertTrue(result is PdfAnalysisResult.Failed)
            val reason = (result as PdfAnalysisResult.Failed).reason
            assertTrue(reason, expectedHint in reason)
            assertFalse("private" in reason)
        }
    }

    @Test fun punctuationIsNotAThousandsSeparatorAndDuplicateUnitsAreSafe() {
        val facts = PdfAnalysisFacts(snapshot)
        assertEquals("支出共 23 元，2 笔。", facts.render("支出共23元，2笔。"))
        assertEquals("最大一笔有 15.00 元，占 65.2%。", facts.render("最大一笔有{最大单笔}元，占{最大单笔占比}％。"))
        assertNull(facts.render("总共{总支出}笔，一共{支出笔数}。"))
        for (claim in listOf("连续二十天都有支出", "其中网购占百分之九十九", "还有−23元", "还有－ 23元", "其实只有六笔")) {
            assertNull(claim, facts.render("共{支出笔数}笔，花了{总支出}元，$claim。"))
        }
    }
}
