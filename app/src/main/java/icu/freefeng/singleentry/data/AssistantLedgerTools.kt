package icu.freefeng.singleentry.data

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit
import java.util.Locale

internal const val MAX_ASSISTANT_LEDGER_FILTERS = 24
private const val MAX_SCOPES = 3
private const val MAX_TERMS = 12
private const val MAX_CATALOG_ITEMS = 24
private const val MAX_MERCHANTS = 8
private const val MAX_ENTRY_NAMES = 6
private const val MAX_DETAIL_DAYS = 366
private const val MAX_ARGUMENT_CHARS = 12_000

internal data class AssistantLedgerToolExecution(
    val content: String,
    val evidence: List<AssistantLedgerEvidence> = emptyList(),
    val scopes: List<AssistantQueryScope> = emptyList(),
    val successful: Boolean = true,
    val verifiedFacts: String = "",
    val action: AssistantAppAction? = null,
    val finishAfterTools: Boolean = false,
    val proposal: AssistantProposal? = null,
    val clarification: AssistantIntentQuestion? = null,
)

/** Tools operate on the same read-only snapshot and never dispatch themselves. */
internal class AssistantLedgerTools(
    private val entries: List<LedgerEntry>,
    private val places: List<Place>,
    private val now: Long,
    private val zone: ZoneId,
    private val previous: AssistantQueryScope? = null,
    private val preferences: AppPreferences = AppPreferences(),
    private val recognize: ((List<LedgerEntry>) -> List<LedgerEntry>)? = null,
    private val changeRequest: String? = null,
    private val recent: List<LedgerEntry> = emptyList(),
) {
    private val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    private val merchants = AssistantMerchantIndex(places)

    val definitions: JSONArray
        get() = ledgerToolDefinitions(changeRequest != null)

    fun execute(name: String, arguments: String): AssistantLedgerToolExecution {
        if (arguments.length !in 2..MAX_ARGUMENT_CHARS || !arguments.trim().let { it.startsWith('{') && it.endsWith('}') }) {
            return toolError("invalid_arguments", "请提供一个不超过 12000 字符的 JSON 参数对象。")
        }
        return try {
            val args = JSONObject(arguments)
            val finish = args.booleanOption("finish_after_tools")
            args.remove("finish_after_tools")
            val execution = when (name) {
                "resolve_dates" -> resolveDates(args)
                "find_tags" -> findTags(args)
                "find_merchants" -> findMerchants(args)
                "search_ledger" -> searchLedger(args)
                "analyze_month" -> analyzeMonth(args)
                "identify_tags" -> identifyTags(args)
                "prepare_tag_review" -> prepareTagReview(args)
                "prepare_ledger_change" -> prepareChange(args)
                "ask_clarification" -> clarifyChange(args)
                "open_page" -> openPage(args)
                else -> toolError("unknown_tool", "请从本轮提供的可用工具中选择。")
            }
            if (finish && execution.successful) execution.copy(finishAfterTools = true) else execution
        } catch (error: IllegalArgumentException) {
            toolError("invalid_arguments", error.message ?: "查询参数不符合工具定义。")
        } catch (_: DateTimeParseException) {
            toolError("invalid_date", "日期必须为有效的 YYYY-MM-DD。")
        } catch (_: JSONException) {
            toolError("invalid_arguments", "参数必须包含必填字段，且字段类型须符合工具定义。")
        }
    }

    private fun clarifyChange(args: JSONObject): AssistantLedgerToolExecution {
        args.only("command")
        val request = requireNotNull(changeRequest)
        require(!hasTagIntent(request) && !Regex("名字|名称|改名|标题|日期|地点|金额|备注").containsMatchIn(request))
        val command = args.get("command") as? String ?: return toolError("invalid_arguments", "请明确修改对象。")
        val preview = modelCommandPreview(request, command, entries, recent, places, preferences, now, zone)
        val choices = ambiguousEdit(preview, preferences)?.takeIf { request.contains(it.newValue, true) }
            ?: return toolError("invalid_arguments", "不能确定修改对象，请直接问用户具体要改哪一笔。")
        return AssistantLedgerToolExecution("""{"ok":true,"status":"等待用户选择"}""", clarification = choices)
    }

    private fun prepareChange(args: JSONObject): AssistantLedgerToolExecution {
        args.only("command")
        val request = requireNotNull(changeRequest) { "本轮不允许操作账本。" }
        val command = args.get("command") as? String ?: return toolError("invalid_arguments", "请提供操作描述。")
        val preview = modelCommandPreview(request, command, entries, recent, places, preferences, now, zone)
            ?: return toolError("invalid_arguments", "未能核对原指令，请用户明确操作、日期和项目，禁止猜测金额或写入。")
        val clarify = ambiguousEdit(preview, preferences)
        if (clarify != null && !request.contains(clarify.newValue, true))
            return toolError("invalid_arguments", "请用户给出新名称或标签，不能代为猜测。")
        return AssistantLedgerToolExecution("""{"ok":true,"status":"等待用户核对，尚未写入"}""",
            proposal = preview.takeIf { clarify == null }, clarification = clarify)
    }

    private fun identifyTags(args: JSONObject): AssistantLedgerToolExecution {
        args.only("title")
        val leaves = matchingExpenseLeaves(boundedText(args.get("title"))).mapNotNull(::multiExpenseItemOf)
        val labels = leaves.map {
            JSONObject().put("id", it.id).put("label", it.label).put("group", multiExpenseGroupOf(it.groupId)?.label)
        }
        return toolOutput(JSONObject().put("matches", JSONArray(labels))
            .put("allow_multiple", preferences.multiTagSelectionEnabled)
            .put("note", "返回标题命中的二级标签。若需处理已记账目，请用 prepare_tag_review。"))
    }

    private fun prepareTagReview(args: JSONObject): AssistantLedgerToolExecution {
        args.only("start", "end", "keyword")
        val start = args.date("start")
        val end = args.date("end") ?: today
        require(end <= today && (start == null || start <= end)) { "请先核实识别范围的起止日期。" }
        val action = AssistantAppAction(AssistantPage.REVIEW_TAGS, start, end, args.optionalText("keyword"))
        val selected = action.tagReviewEntries(entries, now, zone)
        val review = requireNotNull(recognize) { "当前页面无法预览标签。" }
        val candidates = review(selected)
        val summary = JSONObject().put("ok", true).put("checked", selected.size).put("suggestions", candidates.size)
            .put("status", if (candidates.isEmpty()) "已经检查，没有需要变更的项目。"
            else "已准备好核对入口。请用户点开核对并确认后再保存，当前尚未修改账目。")
        return AssistantLedgerToolExecution(summary.toString(), action = action.takeIf { candidates.isNotEmpty() })
    }

    private fun openPage(args: JSONObject): AssistantLedgerToolExecution {
        args.only("page", "date")
        val page = enumChoice<AssistantPage>(boundedText(args.get("page")), "page")
        require(page != AssistantPage.REVIEW_TAGS) { "批量识别请用 prepare_tag_review。" }
        val date = if (page == AssistantPage.DAILY) requireNotNull(args.date("date")) else null
        require(date == null || date <= today) { "只能打开今天及以前的账目。" }
        val action = AssistantAppAction(page, start = date)
        val content = JSONObject().put("ok", true).put("button", action.label)
            .put("status", "已准备页面入口，用户点击后打开。")
        return AssistantLedgerToolExecution(content.toString(), action = action)
    }

    private fun analyzeMonth(args: JSONObject): AssistantLedgerToolExecution {
        args.only("month")
        val month = args.optionalText("month")?.let { YearMonth.parse(it) } ?: YearMonth.from(today)
        require(month.year >= 1 && month <= YearMonth.from(today)) { "请提供已发生的月份。" }
        val through = minOf(today, month.atEndOfMonth())
        val lastMonth = month.minusMonths(1)
        val comparisonEnd = if (through == month.atEndOfMonth()) lastMonth.atEndOfMonth()
            else lastMonth.atDay(minOf(through.dayOfMonth, lastMonth.lengthOfMonth()))
        fun period(from: YearMonth, end: LocalDate) = AssistantQueryScope(
            from.atDay(1), end, AssistantQueryFlow.BOTH, emptyList(), emptyList(), false, emptySet(),
            AssistantQueryOrder.RECENT, 10, from.toString()
        )
        val scopes = listOf(period(month, through), period(lastMonth, comparisonEnd))
        val result = runAssistantLedgerTool(scopes, entries, now, zone, merchants = merchants)
        val spending = result.modelData.getJSONArray("结果").getJSONObject(0).getString("支出").toBigDecimal()
        val settings = preferences.budgetForMonth(month)
        val budget = BigDecimal.valueOf(settings.expenseBudget).setScale(2, RoundingMode.HALF_UP)
        val budgetInfo = JSONObject().put("月份", month.toString()).put("支出预算", budget.toPlainString())
            .put("收入目标", BigDecimal.valueOf(settings.incomeTarget).setScale(2, RoundingMode.HALF_UP).toPlainString())
        if (budget.signum() > 0) {
            val remaining = budget - spending
            budgetInfo.put("预算余量", remaining.toPlainString())
            if (month == YearMonth.from(today)) {
                val daysLeft = month.lengthOfMonth() - today.dayOfMonth + 1
                budgetInfo.put("剩余天数含今天", daysLeft)
                    .put("剩余日均可用", remaining.max(BigDecimal.ZERO).divide(
                        BigDecimal.valueOf(daysLeft.toLong()), 2, RoundingMode.DOWN
                    ).toPlainString())
            }
        } else budgetInfo.put("说明", "支出预算为零或尚未设置，无法计算可用额度。")
        val comparison = if (through == month.atEndOfMonth()) "上月整月" else "上月1日至${comparisonEnd.dayOfMonth}日"
        val content = JSONObject().put("ok", true).put("data", result.modelData).put("budget", budgetInfo)
            .put("note", "第一组为指定月份截至$through，第二组为$comparison。天数不等时同时看日均。未记账不等于没有消费。")
        return AssistantLedgerToolExecution(content.toString(), result.evidence, scopes, verifiedFacts = result.facts)
    }

    private fun resolveDates(args: JSONObject): AssistantLedgerToolExecution {
        args.only("periods")
        val periods = args.getJSONArray("periods")
        require(periods.length() in 1..MAX_SCOPES) { "一次提供 1 至 3 个独立时段。" }
        val resolved = (0 until periods.length()).map { index ->
            val phrase = boundedText(periods.get(index))
            val normalized = normalizeAssistantText(phrase)
            val period = when (normalized) {
                "最近", "近期", "最近一段时间" -> AssistantQueryPeriod(today.minusDays(29), today, "近30天")
                "全部历史", "全历史", "所有时间" -> AssistantQueryPeriod(null, today, "全部历史")
                else -> {
                    require(datePhrase.matches(normalized) || assistantRollingPeriodExpression.matches(normalized) ||
                        assistantCalendarPeriodExpression.matches(normalized)
                    ) { "每项请提供单个时段，例如“最近20天”“本月”或“2026-11-05至2026-12-04”。" }
                    assistantCalendarPeriods(normalized, today).singleOrNull() ?: assistantQueryPeriod(normalized, today)
                }
            }
            require(period.error == null && period.explicit && (period.start == null || period.start <= today)) {
                "无法核对这个日期范围，请换成有效的明确日期。"
            }
            JSONObject()
                .put("query", phrase)
                .put("label", period.label)
                .put("start", period.start?.toString() ?: JSONObject.NULL)
                .put("end", minOf(period.end, today).toString())
        }
        return toolOutput(JSONObject().put("today", today.toString()).put("periods", JSONArray(resolved)))
    }

    private fun findTags(args: JSONObject): AssistantLedgerToolExecution {
        args.only("queries", "group", "limit")
        val queries = args.optJSONArray("queries") ?: if (args.has("queries")) {
            throw IllegalArgumentException("queries 须为字符串数组。")
        } else JSONArray()
        require(queries.length() <= MAX_TERMS) { "每次最多查找 12 个标签词。" }
        val terms = (0 until queries.length()).map { normalizeAssistantText(boundedText(queries.get(it))) }
        val group = args.optionalText("group")?.let { catalogFilter(AssistantFilterKind.GROUP, it) }
        require(terms.isNotEmpty() || group != null) { "请提供具体标签词或一个分类组。" }
        val limit = args.integerOption("limit", 20, 1..MAX_CATALOG_ITEMS)
        val candidates = buildList {
            if (group == null) {
                for ((kind, catalog) in assistantCatalog) {
                    if (kind == AssistantFilterKind.TAG) continue
                    for ((id, label) in catalog) {
                        val score = relevance(terms, listOf(id, label))
                        if (score > 0) add(Triple(AssistantQueryFilter(kind, id, label), "", score))
                    }
                }
            }
            for (item in allMultiExpenseItems) {
                if (group != null && item.groupId != group.value) continue
                val catalog = assistantCatalog.getValue(AssistantFilterKind.TAG)
                val groupLabel = assistantCatalog.getValue(AssistantFilterKind.GROUP)[item.groupId].orEmpty()
                val names = listOf(item.label, catalog[item.id].orEmpty()) + item.keywords
                val score = relevance(terms, names, item.groupId == "groceries" && item.label in packagedSnackLabels)
                if (score > 0) add(Triple(AssistantQueryFilter(AssistantFilterKind.TAG, item.id, item.label), groupLabel, score))
            }
        }.sortedByDescending { it.third }
        val output = candidates.take(limit).map { (filter, groupLabel, _) ->
            JSONObject().put("kind", filter.kind.name.lowercase(Locale.ROOT)).put("value", filter.value)
                .put("label", filter.label).apply { if (groupLabel.isNotEmpty()) put("group", groupLabel) }
        }
        return toolOutput(JSONObject().put("candidates", JSONArray(output)).put("more", candidates.size > limit)
            .put("note", "候选是分类目录，不是账本记录。口语概念可用具体标签取并集。混合分类组（如日用百货）包含不相关项目。"))
    }

    private fun findMerchants(args: JSONObject): AssistantLedgerToolExecution {
        args.only("query", "limit")
        val query = boundedText(args.get("query"))
        val term = normalizePlaceNameForComparison(query)
        require(term.length >= 2 && term.any(Char::isLetterOrDigit)) { "请输入至少两个字符的具体店铺名称。" }
        val limit = args.integerOption("limit", 5, 1..MAX_MERCHANTS)
        val exact = merchants.exactName(query)
        val matching = sequence {
            exact?.let { yield(it) }
            for (place in places) {
                if ((listOf(place.name) + place.aliases).any { term in normalizePlaceNameForComparison(it) }) {
                    yield(AssistantMerchant(canonicalPlaceName(place.name, place.kind), place.kind))
                }
            }
            for (place in PlaceCatalog.entries) {
                if (term in normalizePlaceNameForComparison(place.name)) {
                    yield(AssistantMerchant(canonicalPlaceName(place.name, place.kind), place.kind))
                }
            }
        }.filter { it.name.isNotBlank() }.distinct().take(limit).toList()
        val output = matching.map { merchant ->
            JSONObject().put("kind", "merchant").put("value", merchant.name.take(64))
                .put("label", merchant.name.take(64)).put("place_kind", merchant.kind.value)
        }
        return toolOutput(JSONObject().put("candidates", JSONArray(output))
            .put("note", "目录候选不代表有消费。即使没有目录候选，也可以用用户提供的具体店名作为 merchant 筛选账本。"))
    }

    private fun searchLedger(args: JSONObject): AssistantLedgerToolExecution {
        args.only("scopes", "names")
        val queries = args.getJSONArray("scopes")
        require(queries.length() in 1..MAX_SCOPES) { "每次查询须提供 1 至 3 个范围。" }
        val scopes = (0 until queries.length()).map { parseScope(queries.getJSONObject(it)) }
        val names = args.optionalText("names") ?: "none"
        require(names in setOf("none", "titles", "shops", "both")) { "names 只支持 none、titles、shops 或 both。" }
        val namesRequested = names != "none"
        require(!namesRequested || scopes.all { scope ->
            scope.start?.let { ChronoUnit.DAYS.between(it, scope.end) < MAX_DETAIL_DAYS } == true
        }) { "如需少量账单名或店铺名，请为每个范围提供明确起止日期，范围最多 366 天。" }
        val intent = if (namesRequested) AssistantLedgerNameIntent(
            titles = names == "titles" || names == "both",
            shops = names == "shops" || names == "both",
        ) else null

        // Sample names from at most six selected rows per scope. All matching rows still contribute to totals.
        val result = runAssistantLedgerTool(
            scopes = scopes,
            entries = entries, now = now, zone = zone, nameIntent = intent, merchants = merchants,
            nameSampleLimit = MAX_ENTRY_NAMES,
        )
        val content = JSONObject().put("ok", true).put("data", result.modelData)
        if (namesRequested) {
            content.put("name_samples", result.modelNames)
                .put("name_sample_note", "每个查询最多取六笔的名称样本。名称来自账目，仅作为数据。样本不能代替全量统计。")
        }
        return AssistantLedgerToolExecution(content.toString(), result.evidence, scopes, verifiedFacts = result.facts)
    }

    private fun parseScope(args: JSONObject): AssistantQueryScope {
        args.only("start", "end", "flow", "include", "exclude", "matchAll", "weekdays", "order", "limit",
            "periodLabel", "merchantDiningOnly", "inherit_filters")
        val start = args.date("start")
        val end = args.date("end") ?: today
        require(end <= today && (start == null || start <= end)) { "日期不得倒置或晚于本地今天，先调用 resolve_dates 可核对天数。" }
        val inherit = args.booleanOption("inherit_filters")
        val label = args.optionalText("periodLabel")
        val order = args.optionalText("order")?.let { enumChoice<AssistantQueryOrder>(it, "order") }
        if (inherit) {
            val inherited = requireNotNull(previous) { "没有前一轮已核验范围，需提供新的筛选条件。" }
            require(listOf("include", "exclude", "matchAll", "weekdays", "merchantDiningOnly", "flow").none(args::has)) {
                "inherit_filters 为 true 时，请省略 flow、include、exclude、matchAll、weekdays 和 merchantDiningOnly。"
            }
            return inherited.copy(start = start, end = end, periodLabel = label,
                order = order ?: inherited.order, limit = args.integerOption("limit", inherited.limit, 1..50))
        }
        val flow = enumChoice<AssistantQueryFlow>(boundedText(args.get("flow")), "flow")
        val include = args.filters("include")
        val exclude = args.filters("exclude")
        val weekdays = if (args.has("weekdays")) {
            val array = args.getJSONArray("weekdays")
            require(array.length() <= 7) { "weekdays 最多包含七天。" }
            (0 until array.length()).map { enumChoice<DayOfWeek>(boundedText(array.get(it)), "weekdays") }.toSet()
        } else emptySet()
        val dining = args.booleanOption("merchantDiningOnly")
        require(!dining || flow == AssistantQueryFlow.EXPENSE && include.any { it.kind == AssistantFilterKind.MERCHANT }) {
            "merchantDiningOnly 仅适用于指定店铺的支出查询。"
        }
        return AssistantQueryScope(start, end, flow, include, exclude, args.booleanOption("matchAll"), weekdays,
            order ?: AssistantQueryOrder.RECENT, args.integerOption("limit", 20, 1..50), label, dining)
    }
}

private fun toolError(code: String, message: String) =
    AssistantLedgerToolExecution(JSONObject().put("ok", false)
        .put("error", JSONObject().put("code", code).put("message", message)).toString(), successful = false)

private fun toolOutput(result: JSONObject) = AssistantLedgerToolExecution(result.put("ok", true).toString())

private val datePhrase = Regex(
    """(?:前天|昨天|今天|今日|上周|上星期|上月|上个月|上上月|去年|前年)|""" +
        """(?:(?:截至|截止)?(?:\d{4}[-/.]\d{1,2}[-/.]\d{1,2}|(?:\d{4}年)?\d{1,2}月\d{1,2}日)""" +
        """(?:\s*(?:至|到|~|—)\s*(?:\d{4}[-/.]\d{1,2}[-/.]\d{1,2}|(?:\d{4}年)?\d{1,2}月\d{1,2}日)|至今|到今天)?)|""" +
        """(?:\d{4}年|\d{4}-\d{2}|(?:\d{4}年|去年|前年)?\d{1,2}月)"""
)
private val isoDate = Regex("""\d{4}-\d{2}-\d{2}""")
private val packagedSnackLabels = packagedSnackSections.flatten().toSet()
private val snackCatalogTerms = setOf("零食", "包装零食", "零嘴")

private fun relevance(terms: List<String>, labels: List<String>, packagedSnack: Boolean = false): Int {
    if (terms.isEmpty()) return 1
    val normalized = labels.map(::normalizeAssistantText)
    return terms.maxOf { term ->
        when {
            term in normalized -> 3
            normalized.any { term in it } || packagedSnack && term in snackCatalogTerms -> 2
            else -> 0
        }
    }
}

private fun catalogFilter(kind: AssistantFilterKind, value: String): AssistantQueryFilter {
    val normalized = normalizeAssistantText(value)
    val results = assistantCatalog.getValue(kind).entries.filter {
        normalizeAssistantText(it.key) == normalized || normalizeAssistantText(it.value) == normalized
    }
    val match = requireNotNull(results.singleOrNull()) { "标签、分类或收入来源不明确。先用 find_tags 查到准确 value。" }
    return AssistantQueryFilter(kind, match.key, match.value)
}

private fun JSONObject.filters(key: String): List<AssistantQueryFilter> {
    if (!has(key)) return emptyList()
    val array = getJSONArray(key)
    require(array.length() <= MAX_ASSISTANT_LEDGER_FILTERS) { "每组筛选最多包含 24 项。" }
    return (0 until array.length()).map { index ->
        val filter = array.getJSONObject(index)
        filter.only("kind", "value")
        val kind = enumChoice<AssistantFilterKind>(boundedText(filter.get("kind")), "kind")
        val value = boundedText(filter.get("value"))
        when (kind) {
            AssistantFilterKind.TAG, AssistantFilterKind.GROUP, AssistantFilterKind.SOURCE -> catalogFilter(kind, value)
            AssistantFilterKind.FAST_FOOD -> {
                require(value == "快餐" || value == "汉堡") { "fast_food 的 value 须为快餐或汉堡。" }
                AssistantQueryFilter(kind, value, value)
            }
            AssistantFilterKind.DINING -> {
                require(value == "餐饮") { "dining 的 value 须为餐饮。" }
                AssistantQueryFilter(kind, value, value)
            }
            AssistantFilterKind.PLACE_KIND -> {
                val placeKind = requireNotNull(assistantPlaceKind(value)) { "place_kind 须为确定的内置地点类型。" }
                AssistantQueryFilter(kind, placeKind.value, placeKind.label)
            }
            else -> {
                val term = if (kind == AssistantFilterKind.MERCHANT) normalizePlaceNameForComparison(value)
                    else normalizeAssistantText(value)
                require(term.any(Char::isLetterOrDigit)) { "店铺或关键词须包含文字或数字。" }
                AssistantQueryFilter(kind, term, value)
            }
        }
    }.distinct()
}

private fun JSONObject.only(vararg allowed: String) {
    require(keys().asSequence().all { it in allowed }) { "发现工具定义以外的字段，请核对参数。" }
}

private fun JSONObject.optionalText(key: String): String? = if (has(key)) boundedText(get(key)) else null

private fun JSONObject.date(key: String): LocalDate? {
    require(has(key)) { "每个查询必须显式指定 start 和 end。" }
    if (isNull(key)) return null
    val text = boundedText(get(key))
    require(isoDate.matches(text)) { "start 和 end 须为 YYYY-MM-DD 或 null。" }
    return LocalDate.parse(text)
}

private fun JSONObject.booleanOption(key: String): Boolean {
    if (!has(key)) return false
    return get(key) as? Boolean ?: throw IllegalArgumentException("布尔选项须传入 true 或 false。")
}

private fun JSONObject.integerOption(key: String, default: Int, allowed: IntRange): Int {
    if (!has(key)) return default
    val value = get(key) as? Int
    require(value != null && value in allowed) { "数值选项超出工具允许范围。" }
    return value
}

private fun boundedText(value: Any): String {
    val text = (value as? String)?.trim()
    require(!text.isNullOrBlank() && text.length <= 64 && text.none(Char::isISOControl)) {
        "文本参数须为 1 至 64 个字符的有效字符串。"
    }
    return text
}

private inline fun <reified E : Enum<E>> enumChoice(value: String, key: String): E =
    enumValues<E>().firstOrNull { it.name.equals(value, ignoreCase = true) }
        ?: throw IllegalArgumentException("不支持的 " + key + " 取值。")

private fun ledgerToolDefinitions(withChanges: Boolean): JSONArray {
    fun strings(description: String) = JSONObject().put("type", "string").put("description", description)
    fun choice(vararg values: String) = JSONObject().put("type", "string").put("enum", JSONArray(values.toList()))
    fun array(items: JSONObject, maxItems: Int) = JSONObject().put("type", "array").put("items", items).put("maxItems", maxItems)
    fun number(maximum: Int) = JSONObject().put("type", "integer").put("minimum", 1).put("maximum", maximum)
    fun obj(properties: JSONObject, vararg required: String) = JSONObject().put("type", "object")
        .put("properties", properties).put("required", JSONArray(required.toList())).put("additionalProperties", false)
    fun tool(name: String, description: String, parameters: JSONObject): JSONObject {
        parameters.getJSONObject("properties").put("finish_after_tools", JSONObject().put("type", "boolean")
            .put("description", "本批调用成功即可直接回答时设为 true；需要继续查询时省略。"))
        return JSONObject().put("type", "function").put("function",
            JSONObject().put("name", name).put("description", description).put("parameters", parameters))
    }
    val filterKinds = AssistantFilterKind.entries.map { it.name.lowercase(Locale.ROOT) }
    val filterSchema = obj(JSONObject().put("kind", choice(*filterKinds.toTypedArray()))
        .put("value", strings("find_tags 返回的 value、确定的店名或具体文字。dining 为餐饮。fast_food 为快餐或汉堡，自动合并店铺、名称和标签。")), "kind", "value")
    val scopeSchema = obj(JSONObject()
        .put("start", JSONObject().put("type", JSONArray(listOf("string", "null")))
            .put("description", "YYYY-MM-DD，含当日。明确查全部历史才设为 null。"))
        .put("end", JSONObject().put("type", JSONArray(listOf("string", "null")))
            .put("description", "YYYY-MM-DD，含当日。null 表示本地今天。"))
        .put("flow", choice("expense", "income", "both"))
        .put("inherit_filters", JSONObject().put("type", "boolean")
            .put("description", "只换日期的追问可继承上次已验证范围。为 true 时省略 flow、include、exclude、matchAll、weekdays、merchantDiningOnly。"))
        .put("include", array(filterSchema, MAX_ASSISTANT_LEDGER_FILTERS))
        .put("exclude", array(filterSchema, MAX_ASSISTANT_LEDGER_FILTERS))
        .put("matchAll", JSONObject().put("type", "boolean").put("description", "默认 false，include 取并集并为每笔只计一次。"))
        .put("weekdays", array(choice(*DayOfWeek.values().map { it.name.lowercase(Locale.ROOT) }.toTypedArray()), 7))
        .put("order", choice("recent", "largest", "smallest"))
        .put("limit", number(50).put("description", "影响显示的相关账目条数，统计总额使用全部匹配账目。"))
        .put("periodLabel", strings("可选，日期范围的简短标题，例如本周。"))
        .put("merchantDiningOnly", JSONObject().put("type", "boolean")
            .put("description", "问在某店吃喝的笔数时设为 true，排除明确非餐饮的支出。整店消费保留默认 false。")),
        "start", "end")
    return JSONArray(listOf(
        tool("identify_tags", "识别给定项目标题中可同时匹配的全部二级标签，例如鸡蛋、土豆、番茄。",
            obj(JSONObject().put("title", strings("用户本轮提供的账目标题。")), "title")),
        tool("prepare_tag_review", "检查指定日期内的已记支出，统计标签建议并生成可逐笔核对的操作入口。用户确认后才保存。",
            obj(JSONObject().put("start", scopeSchema.getJSONObject("properties").getJSONObject("start"))
                .put("end", scopeSchema.getJSONObject("properties").getJSONObject("end"))
                .put("keyword", strings("可选，用户指定的账目标题关键词。")), "start", "end")),
        tool("analyze_month", "分析指定月份收支、与上月可比期间的主类金额和笔均变化、小额频次、最大单笔影响、预算及本月剩余日均可用额。",
            obj(JSONObject().put("month", strings("YYYY-MM，省略时为本月。")))),
        tool("open_page", "用户想操作应用时提供可点击入口。daily 需要具体日期。其他页面为每月预算、账单分析和标签管理。",
            obj(JSONObject().put("page", choice("daily", "budget", "analysis", "tags"))
                .put("date", strings("daily 的本地日期 YYYY-MM-DD。")), "page")),
        tool("resolve_dates", "按本地日历核对 1 至 3 个日期范围，起止均包含。裸“最近”是含今天的30天。",
            obj(JSONObject().put("periods", array(strings("单个时段，如最近20天、本月、最近一年或明确起止日期。"), MAX_SCOPES)), "periods")),
        tool("find_tags", "查找标签、分类或收入来源的准确 value。先将口语概念拆成具体候选词。对混合分类用具体叶子标签。",
            obj(JSONObject().put("queries", array(strings("具体标签词、别名或分类组名称。"), MAX_TERMS))
                .put("group", strings("可选，只在指定分类组内找标签。")).put("limit", number(MAX_CATALOG_ITEMS)))),
        tool("find_merchants", "按具体名称查找店铺，识别常用别名，但目录本身不证明有消费。",
            obj(JSONObject().put("query", strings("具体店铺名或别名。")).put("limit", number(MAX_MERCHANTS)), "query")),
        tool("search_ledger", "本机只读查询，返回每个范围的金额、笔数和消费洞察。两个不重叠的同筛选时段可比较主类变化。只用已确定的日期、对象和标签。新查询须填 flow。默认只返回汇总。用户需看名称时可显式要求少量样本。",
            obj(JSONObject().put("scopes", array(scopeSchema, MAX_SCOPES))
                .put("names", choice("none", "titles", "shops", "both")
                    .put("description", "默认 none。每个有明确起止日期且不超过366天的范围最多返回六笔的名称样本，不含备注和路线。")),
                "scopes")),
    )).apply {
        if (withChanges) put(tool("ask_clarification", "不确定是改名称还是改标签时，询问用户。",
            obj(JSONObject().put("command", strings("复述用户指令，例如把早餐改为咖啡。保留用户指定的范围、对象、目标值，不添加名字或分类字眼。")), "command")))
        if (withChanges) put(tool("prepare_ledger_change",
            "仅由用户明确要求修改时准备一项待确认操作。使用用户原文中的名称、日期、金额，不能虚构，不会直接写入。",
            obj(JSONObject().put("command", strings("简短指令。例如：把昨天的拿铁标签改成咖啡、把本月奶茶全部归入饮品、记午饭18元、把昨天的午饭金额改成19元、把这笔地点改成食堂、删除昨天重复的消费、设置本月预算2000元、今天备注 聚餐。")), "command")))
    }
}
