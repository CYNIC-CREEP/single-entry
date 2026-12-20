package icu.freefeng.singleentry.data

import java.io.IOException
import java.math.BigDecimal
import java.math.RoundingMode
import java.net.SocketTimeoutException
import java.text.Normalizer
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener

internal sealed interface PdfAnalysisResult {
    data object Disabled : PdfAnalysisResult
    data class Ready(val text: String, val selectionOnly: Boolean = false) : PdfAnalysisResult
    data class Failed(val reason: String) : PdfAnalysisResult
}

internal const val PDF_ANALYSIS_INSTRUCTIONS = """帮朋友读账单。根据统计值，从候选中挑出最值得说的两个不同重点，最重要的放前面。记录少就选一个。优先选能解释花费差异、彼此有联系的重点，别重复说总数。
每个候选编号对应一组按顺序使用的 {占位符}。用每组的全部占位符，按原顺序写一句简短自然的口语。结合占比大小或金额差异讲清它为什么值得留意。不要猜消费目的或给建议。
手机会把占位符替换为带单位的数额、笔数、日期和类别名。不要重复单位，不要手写数字，不要自行运算或添加其他占位符。每句不超过 70 字，句末用句号。
只输出一个 JSON 对象，格式为 {"items":[{"id":"候选中的原始编号","text":"润色后的句子"}]}。不要用 Markdown。"""

private fun Long.yuan() = BigDecimal.valueOf(this, 2).toPlainString() + " 元"
private fun Long.shareOf(total: Long) = BigDecimal.valueOf(this).movePointRight(2)
    .divide(BigDecimal.valueOf(total.coerceAtLeast(1L)), 1, RoundingMode.HALF_UP).toPlainString() + "%"

/** A closed set of report facts. Only aggregated numbers and opaque labels cross the network. */
internal class PdfAnalysisFacts(snapshot: BillExportSnapshot) {
    private val tokens = linkedMapOf<String, String>()
    private val payload = JSONObject()
    private val drafts: Map<String, String>
    // Send the facts for each angle, never a finished paragraph that the model could just echo.
    val data: String get() {
        val choices = JSONObject()
        drafts.forEach { (id, draft) ->
            choices.put(id, JSONArray(fieldsIn(draft).map { "{$it}" }))
        }
        return JSONObject().put("统计", payload).put("候选", choices).toString()
    }

    private fun fact(key: String, localValue: String, sentValue: String = localValue) {
        tokens[key] = localValue
        payload.put("{$key}", sentValue)
    }

    init {
        val flow = if (snapshot.expenseCount > 0) EntryType.EXPENSE else EntryType.INCOME
        val label = if (flow == EntryType.EXPENSE) "支出" else "收入"
        val rows = snapshot.entries.filter { it.type == flow }
        val total = rows.sumOf { it.amountCents }
        val days = rows.groupBy(snapshot::dateOf).mapValues { (_, day) -> day.sumOf { it.amountCents } }
        fact("期间", when (snapshot.range.period) {
            BillExportPeriod.MONTH -> "这个月"
            BillExportPeriod.YEAR -> "这一年"
            BillExportPeriod.CUSTOM -> "这段时间"
        })
        fact("自然日数", "${snapshot.calendarDays} 天")
        fact("${label}天数", "${days.size} 天")
        fact("总$label", total.yuan())
        fact("${label}笔数", "${rows.size} 笔")
        fact("日均$label", pdfAverage(total, snapshot.calendarDays.toInt()).replace(",", "") + " 元")
        fact("笔均$label", pdfAverage(total, rows.size).replace(",", "") + " 元")
        if (snapshot.expenseCount > 0 && snapshot.incomeCount > 0) {
            fact("总收入", snapshot.incomeCents.yuan())
            fact("收入笔数", "${snapshot.incomeCount} 笔")
            fact("结余", snapshot.balanceCents.yuan())
        }
        if (rows.isNotEmpty() && total > 0) {
            val largest = rows.maxOf { it.amountCents }
            fact("最大单笔", largest.yuan())
            fact("最大单笔占比", largest.shareOf(total))
            if (rows.size > 1) fact("不计最大一笔的$label", (total - largest).yuan())
            val peak = days.maxBy { it.value }
            fact("最高日", peak.key.dayLabel(snapshot), "本期第${peak.key.toEpochDay() - snapshot.range.start.toEpochDay() + 1}天")
            fact("最高日$label", peak.value.yuan())
            if (days.size > 1) {
                val rest = total - peak.value
                fact("除最高日外日均$label", pdfAverage(rest, snapshot.calendarDays.toInt() - 1).replace(",", "") + " 元")
            }
            if (flow == EntryType.EXPENSE) {
                val small = rows.filter { it.amountCents in 1..1000 }
                if (small.isNotEmpty()) {
                    fact("小额上限", "10 元")
                    fact("小额笔数", "${small.size} 笔")
                    fact("小额合计", small.sumOf { it.amountCents }.yuan())
                }
            }
            if (snapshot.options.includeTags) {
                val groups = pdfGroups(snapshot).take(4)
                val counts = rows.groupingBy { pdfPrimaryGroup(it) }.eachCount()
                groups.forEachIndexed { i, (name, amount) ->
                    val id = "类别" + "甲乙丙丁"[i]
                    fact(id, name, "已匿名")
                    fact("$id$label", amount.yuan())
                    fact("${id}占比", amount.shareOf(total))
                    fact("${id}笔数", "${counts[name] ?: 0} 笔")
                }
            }
        }
        // Only offer observations supported by this frozen selection. Drafts contain no user text.
        drafts = buildMap {
            val verb = if (flow == EntryType.EXPENSE) "花了" else "收到了"
            put("count", "{期间}记了{${label}笔数}$label，一共$verb{总$label}。")
            if (days.size > 1) {
                put("daily", "有{${label}天数}记了$label，平均每笔是{笔均$label}。")
                if ("除最高日外日均$label" in tokens) {
                    put("peak", "{最高日}的${label}最多，合计{最高日$label}，其余日子平均每天{除最高日外日均$label}。")
                }
            }
            if ("不计最大一笔的$label" in tokens) {
                put("large", "最大的一笔是{最大单笔}，占全部${label}的{最大单笔占比}，其余的加起来是{不计最大一笔的$label}。")
            }
            if ("小额合计" in tokens && rows.size > 1) {
                put("small", "不超过{小额上限}的支出有{小额笔数}，加起来也有{小额合计}。")
            }
            if ("类别乙" in tokens) {
                put("top", "{类别甲}有{类别甲笔数}$label，合计{类别甲$label}，占全部${label}的{类别甲占比}。")
            }
            if ("结余" in tokens) {
                put("balance", "{期间}收入{总收入}，支出{总支出}，结余是{结余}。")
            }
        }
    }

    private fun LocalDate.dayLabel(snapshot: BillExportSnapshot): String {
        val prefix = if (snapshot.range.start.year != snapshot.range.end.year) "$year 年 " else ""
        return "$prefix${monthValue} 月 ${dayOfMonth} 日"
    }

    // Use escaped braces on Android ICU. 笔数 and 天数 are part of the prose, not redundant units.
    private val token = Regex("""\{([^{}]+)\}(?:\s*([元笔天%％])(?!数|均))?""")
    private fun clean(raw: String) = raw.trim().replace("**", "").replace(Regex("""\s+"""), " ")
        .replace('｛', '{').replace('｝', '}')

    private fun fieldsIn(text: String) = token.findAll(text).map { it.groupValues[1].trim() }.toList()

    /** A selection and its wording are checked separately. An invalid rewrite never supplies numbers. */
    fun review(raw: String): PdfAnalysisResult.Ready? {
        val content = raw.trim().removeSurrounding("```").trim().removePrefix("json").trim()
        if (!content.startsWith("{") || !content.drop(1).trimStart().startsWith('"')) {
            // Compatible services may still answer with a plain paragraph.
            return render(content)?.let { PdfAnalysisResult.Ready(it) }
        }
        if (content.length > 2048) return null
        val response = try {
            val reader = JSONTokener(content)
            val value = reader.nextValue() as? JSONObject ?: return null
            if (reader.nextClean() != '\u0000' || value.length() != 1) return null
            value.optJSONArray("items") ?: return null
        } catch (_: JSONException) {
            return null
        }
        if (response.length() !in 1..2) return null
        val seen = mutableSetOf<String>()
        var polished = false
        val result = StringBuilder()
        for (i in 0 until response.length()) {
            val item = response.optJSONObject(i) ?: return null
            val id = item.opt("id") as? String ?: return null
            val draft = drafts[id] ?: return null
            if (!seen.add(id) || item.length() != 2) return null
            val prose = clean(item.opt("text") as? String ?: return null)
            val words = token.replace(prose, "")
            val rewritten = if (
                prose.length in 6..120 && fieldsIn(prose) == fieldsIn(draft) &&
                words.none(Char::isDigit) && words.count(Char::isLetter) >= 3
            ) render(prose) else null
            val sentence = (rewritten ?: render(draft) ?: return null).let {
                if (it.last() in "。！？!?") it else "$it。"
            }
            if (result.length + sentence.length > 195) break
            if (rewritten != null && prose != draft) polished = true
            result.append(sentence)
        }
        return if (result.isEmpty()) null else PdfAnalysisResult.Ready(result.toString(), selectionOnly = !polished)
    }

    fun render(raw: String): String? {
        val text = clean(raw)
        if (text.length !in 6..360 || "回复达到输出上限" in text) return null
        val fields = fieldsIn(text).toSet()
        if (fields.any { it !in tokens }) return null
        for (match in token.findAll(text)) {
            val value = tokens.getValue(match.groupValues[1].trim())
            val suffix = match.groupValues[2].replace('％', '%')
            if (suffix.isNotEmpty() && !value.endsWith(suffix)) return null
        }
        val references = fields.filterTo(mutableSetOf()) { key -> key != "期间" && tokens.getValue(key).any(Char::isDigit) }
        // Some providers spell out amounts even when asked for tokens. Only accept exact,
        // unit-matched local values, never approximations or numbers from a different field type.
        val figure = Regex("""(?<![0-9.])(-?(?:[0-9]{1,3}(?:,[0-9]{3})+|[0-9]+)(?:\.[0-9]+)?)\s*(元|笔|天|%)""")
        fun amount(match: MatchResult) =
            match.groupValues[1].replace(",", "").toBigDecimal().stripTrailingZeros() to match.groupValues[2]
        val verifiable = tokens.mapNotNull { (key, value) ->
            val rawNumber = figure.matchEntire(value) ?: return@mapNotNull null
            amount(rawNumber) to key
        }.toMap()
        val remaining = Normalizer.normalize(token.replace(text, " "), Normalizer.Form.NFKC)
            .replace('−', '-').replace(Regex("""-\s+(?=\d)"""), "-")
        val other = figure.replace(remaining) { match ->
            val key = verifiable[amount(match)]
            if (key != null) {
                references.add(key)
                ""
            } else match.value
        }
        if (references.size < 2) return null
        val prose = other.replace(Regex("""(?:每|另|这|那|最大|最高|最少|其中|有|单|最贵|最多)的?一笔"""), "")
        if (Regex("""[0-9{}<>#¥$%]|https?://|百分之|[零〇一二两三四五六七八九十百千万亿]+(?:元|块|成|万|天|日|月|次|笔)|类别[甲乙丙丁]""")
                .containsMatchIn(prose)) return null
        val filled = token.replace(text) { tokens.getValue(it.groupValues[1].trim()) }
            .replace(Regex("""(?<=[\u4E00-\u9FFF])(?=\d)"""), " ")
            .replace(Regex("""(?<=\d)(?=[\u4E00-\u9FFF])"""), " ")
        return filled.takeIf { it.length <= 195 }
    }
}

internal class PdfAnalysisReplyException(val reason: String) : Exception(reason)

/** Decode the visible message only. Some compatible endpoints stream despite stream=false. */
internal suspend fun readPdfAnalysisReply(body: String): String {
    val raw = body.removePrefix("\uFEFF").trimStart()
    fun incomplete(): Nothing = throw PdfAnalysisReplyException("模型回复没有写完，请重试。")
    fun empty(): Nothing = throw PdfAnalysisReplyException("模型没有返回分析正文，请重试或切换模型。")
    if (raw.isBlank()) empty()
    if (raw.startsWith("data:") || raw.startsWith("event:") || raw.startsWith(":")) {
        val streamed = readAssistantResponseStream(raw.reader()) {}
        if ("回复达到输出上限" in streamed) incomplete()
        return streamed
    }
    val response = JSONObject(raw)
    if (!response.isNull("error")) throw PdfAnalysisReplyException("模型接口拒绝了分析请求，请检查当前模型。")
    val choice = response.optJSONArray("choices")?.optJSONObject(0) ?: empty()
    when (choice.optString("finish_reason")) {
        "length", "max_tokens" -> incomplete()
        "content_filter" -> throw PdfAnalysisReplyException("服务端未提供这次分析，请切换模型。")
        "tool_calls", "function_call" -> empty()
    }
    val message = choice.optJSONObject("message")
    if ((message?.optJSONArray("tool_calls")?.length() ?: 0) > 0 || message?.isNull("function_call") == false) empty()
    val content = when (val value = message?.opt("content") ?: choice.opt("text")) {
        is String -> value
        is JSONArray -> buildString {
            for (i in 0 until value.length()) {
                val part = value.optJSONObject(i) ?: continue
                if (part.optString("type") in setOf("text", "output_text")) {
                    (part.opt("text") as? String)?.let { append(it) }
                }
            }
        }
        else -> empty()
    }
    return AssistantReplyText().consume(content, complete = true).trim().ifBlank { empty() }
}

/** Only an explicit export confirmation can start a request. A failure never commits a plain PDF. */
internal suspend fun preparePdfAnalysis(
    snapshot: BillExportSnapshot, transport: AssistantTransport? = null, loadConfig: () -> AssistantConfig?
): PdfAnalysisResult {
    if (!snapshot.options.aiAnalysis || !snapshot.options.includeSummary) return PdfAnalysisResult.Disabled
    if (snapshot.transactionCount == 0) return PdfAnalysisResult.Failed("这段时间没有可分析的收支。")
    val config = try {
        loadConfig()?.takeIf { it.isConfigured }
            ?: return PdfAnalysisResult.Failed("请先在「智能助手」中选择模型。")
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        return PdfAnalysisResult.Failed("读取模型配置失败，请重新保存模型。")
    }
    return try {
        val facts = PdfAnalysisFacts(snapshot)
        val prompt = "请选出这份账单里最有意思的重点，按上面的 JSON 格式返回编号和润色后的句子。"
        val raw = withTimeoutOrNull(45_000L) {
            if (transport == null) LedgerAssistantClient.complete(config, prompt, facts.data, mode = AssistantResponseMode.PDF_ANALYSIS)
            else LedgerAssistantClient.complete(config, prompt, facts.data, transport, AssistantResponseMode.PDF_ANALYSIS)
        } ?: return PdfAnalysisResult.Failed("模型回复超时，请稍后重试。")
        try {
            facts.review(raw)
        } catch (_: RuntimeException) {
            return PdfAnalysisResult.Failed("手机未能解析分析内容，请重试或仅导出账单。")
        } ?: return PdfAnalysisResult.Failed("模型回复中的数据无法核对，请重试。")
    } catch (e: CancellationException) {
        throw e
    } catch (e: PdfAnalysisReplyException) {
        PdfAnalysisResult.Failed(e.reason)
    } catch (_: AssistantStreamException) {
        PdfAnalysisResult.Failed("模型的流式回复没有完成，请重试。")
    } catch (_: JSONException) {
        PdfAnalysisResult.Failed("接口未返回可读取的分析内容，请检查模型服务地址。")
    } catch (e: AssistantServiceException) {
        PdfAnalysisResult.Failed(when (e.statusCode) {
            401, 403 -> "模型拒绝访问，请检查密钥与权限。"
            429 -> "模型服务繁忙或额度不足，请稍后重试。"
            else -> "模型服务返回 HTTP ${e.statusCode}，请检查配置。"
        })
    } catch (_: SocketTimeoutException) {
        PdfAnalysisResult.Failed("连接模型超时，请稍后重试。")
    } catch (_: IOException) {
        PdfAnalysisResult.Failed("无法连接模型，请检查网络。")
    } catch (_: Exception) {
        PdfAnalysisResult.Failed("这次分析未完成，请重试或仅导出账单。")
    }
}
