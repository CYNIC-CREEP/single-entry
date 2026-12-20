package icu.freefeng.singleentry.data

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

internal data class AssistantIntentQuestion(
    val rename: AssistantProposal,
    val relabel: AssistantProposal,
    val newValue: String
)

/** Both choices refer to the same validated records. The model cannot supply row IDs or write data. */
internal fun ambiguousEdit(
    plan: AssistantProposal?, preferences: AppPreferences
): AssistantIntentQuestion? {
    if (plan == null || plan.operation != AssistantOperation.EDIT || !plan.actionable ||
        hasTagIntent(plan.question) || Regex("名字|名称|标题|改名|项目名|备注|地点|日期|金额|不是标签|只改名").containsMatchIn(plan.question)
    ) return null
    val first = plan.changes.firstOrNull()?.after ?: return null
    val name = first.title
    if (name == "零食") return null // This exact name is a pet-only label.
    val choices = assistantTagOptions(first, preferences)
    val option = assistantExactTag(name, choices) ?: return null
    val updates = plan.changes.map { (before, after) ->
        if (before == null || before.type != first.type || before.title == name || before.copy(title = name) != after)
            return null
        val updated = AssistantRelabelPlan(before, option.id).prepareConfirmed(before, preferences) ?: return null
        AssistantChange(before, updated)
    }
    return AssistantIntentQuestion(plan.copy(direct = false),
        AssistantProposal(plan.question, AssistantOperation.TAG, "修改标签", updates, chooseOne = plan.chooseOne),
        name)
}

internal fun plainAssistantChat(question: String): Boolean {
    val text = question.trim().replace(Regex("""[\s，,。!！?？~～]"""), "")
    return text.length <= 50 && Regex(
        "^(?:(?:嗨|哈喽|你好呀?|您好|早上好|晚上好|早安|晚安|谢谢你?|好的|再见|小橘){1,4}" +
            "|(?:你好|您好|嗨|小橘|请问){0,3}你(?:现在|能|可以|会|都|有|还|到底|帮我){0,6}(?:做什么|做些什么|做哪些事|干嘛|干什么|哪些功能|什么功能|什么权限|哪些权限|是谁)(?:呀|呢|啊)?)$"
    ).matches(text)
}

private val billTerms = Regex("账单|帐单|明细|账目|流水|消费记录|支出记录|收入记录|哪几笔|列出|列一下|逐笔|查账")
private val analysisTerms = Regex("分析|预算|占比|趋势|对比|相比|比较|变化|习惯|原因|总结|建议")
private val listWords = Regex("列出|列一下|列给我|查看|查询|查找|查一下|看看|明细|哪几笔|逐笔|显示|找出")
private val modifying = Regex("修改|更改|改为|改成|换成|设为|分类为|归入|归为|删除|删掉|移除|记一笔|添加|录入|导出|打标签|加标签")
private val totalsOnly = Regex("""(?:只要|只需|只看|只说|只报|只告诉我|仅看)(?:总额|总数|总计|合计|金额|数字|结果|多少钱)|(?:不要|不用|不必|不需要|无需|别|不)(?:列出|展示|显示|列|展开)?(?:明细|账单|账目|逐笔)""")
private val foodTotals = Regex("""(?:总共|一共|共计|合计)?(?:花费|花掉|花|用|消费|支出|付)?了?(?:多少(?:钱|元|笔|次)?|几笔|几次)|(?:消费|支出)?总额""")
private val hideBills = Regex("(?:不要|不用|无需|不必|别|不想|不需要|不).{0,5}(?:展示|显示|列|明细|账单|展开|逐笔)|只(?:要|需|看|说|报|告诉).{0,9}(?:总|合计|多少|金额|数字|结果)")

/** Transaction lookups include their rows by default. Analyses and conversations stay compact. */
internal fun wantsBillRows(question: String, verifiedLookup: Boolean = false): Boolean {
    val text = question.trim().replace("帐单", "账单")
    if (hideBills.containsMatchIn(text) || totalsOnly.containsMatchIn(text)) return false
    if (plainAssistantChat(text) || modifying.containsMatchIn(text) ||
        Regex("不用列|不要列|别列|无需列|不显示|不要显示|不用显示|只要总|只看总|只要数字|只报数字|不用给账单|不要明细|不用明细|怎么查|如何查|能做什么|可以干嘛|打开页面|进入设置").containsMatchIn(text)) return false
    if (analysisTerms.containsMatchIn(text) && !Regex("列出|明细|哪几笔|逐笔").containsMatchIn(text)) return false
    return verifiedLookup || billTerms.containsMatchIn(text) || assistantAsksForSimpleTotals(text) ||
        listWords.containsMatchIn(text) &&
        Regex("支出|收入|消费|花费|账|记录|打车|付款").containsMatchIn(text)
}

/** Explicit ranking limits concern the requested set. A tool's default page size does not. */
internal fun AssistantLedgerEvidence.rowsForChat(question: String): List<LedgerEntry> {
    val recentFirst = compareByDescending<LedgerEntry> { it.timestamp }.thenByDescending { it.id }
    val comparator = when (order) {
        AssistantQueryOrder.LARGEST -> compareByDescending<LedgerEntry> { it.amountCents }.then(recentFirst)
        AssistantQueryOrder.SMALLEST -> compareBy<LedgerEntry> { it.amountCents }.then(recentFirst)
        AssistantQueryOrder.RECENT -> recentFirst
    }
    val number = Regex("""(?:前|最[大小新近高低]的?|后|列出|只看|只要)\s*([一二两三四五六七八九十]|\d+)\s*[笔条]""")
        .find(question)?.groupValues?.get(1)
    val limit = number?.let { it.toIntOrNull() ?: ("一二三四五六七八九十".indexOf(it.replace('两','二')) + 1) }
    val sorted = allMatches.sortedWith(comparator)
    return if (limit == null || limit <= 0) sorted else sorted.take(limit)
}

internal fun showOperationRows(question: String): Boolean =
    !question.contains("导出") && (hasTagIntent(question) ||
        Regex("改|换|调为|调整|移到|挪到|应该记在|实际是|更正|纠正|名称|名字").containsMatchIn(question))

internal fun assistantBillSummary(rows: List<LedgerEntry>): String {
    fun line(type: EntryType, label: String): String? {
        val subset = rows.filter { it.type == type }
        if (subset.isEmpty()) return null
        val total = subset.fold(BigDecimal("0.00")) { sum, entry -> sum + BigDecimal.valueOf(entry.amountCents, 2) }
        return "相关${label}有 ${subset.size} 笔，共计 ${total.toPlainString()} 元"
    }
    return listOfNotNull(line(EntryType.EXPENSE, "支出"), line(EntryType.INCOME, "收入")).joinToString("\n")
}

internal fun billDateLabel(rows: List<LedgerEntry>, zone: ZoneId = ZoneId.systemDefault()): String {
    if (rows.isEmpty()) return ""
    fun date(millis: Long) = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
    val first = date(rows.minOf { it.timestamp })
    val last = date(rows.maxOf { it.timestamp })
    return if (first == last) first.toString() else "$first 至 $last"
}

private val dateWords = Regex(
    """(?:\d{4}[-/.]\d{1,2}[-/.]\d{1,2}|(?:\d{4}年)?\d{1,2}月(?:\d{1,2}日)?|\d{4}-\d{2}|\d{4}年|""" +
        """(?:最近|近|过去)(?:(?:\d+|[一二两三四五六七八九十])个?(?:月|年|周|天|星期)|半年)|上个月|这个月|今天|今日|昨天|前天|本月|上月|本周|这周|上周|今年|去年|本年)"""
)
private val singleDay = Regex("""(?:\d{4}[-/.]\d{1,2}[-/.]\d{1,2}|(?:\d{4}年)?\d{1,2}月\d{1,2}日|今天|今日|昨天|前天)""")
private val requestPrefix = Regex("""^(?:请问|请|帮我|麻烦|给我|看看|看一下|看下|查一下|查找|查询|查看|找出|显示|列出|列给我|列一下|查账|查|把|将|一份|我的|我在|从)""")
private val billQualifier = Regex(
    """^(?:所有|全部|每笔|逐笔|只看|只要|仅限|仅|只|在|的|里面|其中|中的|里的|收支|收入|支出|消费)|""" +
        """(?:的)?(?:账单|账目|流水|明细|记录|收支|所有|全部|(?:仅限|只看|只要|仅|只)?(?:收入|支出|消费))$"""
)
private val previousRows = Regex("""刚才查到的|上次查到的|刚查的|刚才|这些|这几笔|上面|上一条|上次|查询结果|这笔|显示的|展示的|这份""")
private val exportVerb = Regex("""导出|另存为|生成""")
private val formatSuffix = Regex(
    """(?:为|成)?\s*(pdf|excel|xlsx|csv|表格|markdown|md|txt|文本)(?:格式|文件)?$""", RegexOption.IGNORE_CASE
)

private fun cleanDates(value: String, today: LocalDate) = value.trim().replace("昨日", "昨天").replace("帐单", "账单")
    .replace(Regex("""(?<=\d)号"""), "日")
    .replace(Regex("""(\d+月\d+)(?=[到至])"""), "$1日")
    .replace(Regex("""(去年|前年|今年)(?=\d{1,2}月)""")) {
        val offset = when (it.value) { "去年" -> 1; "前年" -> 2; else -> 0 }
        "${today.year - offset}年"
    }
    .replace(Regex("""((?:\d{4}年)?\d{1,2}月)(\d{1,2}日)(至|到)(\d{1,2}日)"""), "$1$2$3$1$4")

private data class BillQuery(val range: BillExportRange?, val target: String, val flow: EntryType?) {
    val filtered get() = target.isNotEmpty() || flow != null
}

/** Parse only the date tokens and boundary words. Shop names may contain words such as 成、为、我. */
private fun billQuery(request: String, today: LocalDate): BillQuery? {
    val dates = dateWords.findAll(request).take(3).toList()
    var remaining = request
    val range = if (dates.isEmpty()) null else {
        val first = dates.first()
        val last = dates.last()
        if (dates.size > 2) return null
        if (dates.size == 2 && request.substring(first.range.last + 1, last.range.first).trim() !in
            setOf("到", "至", "~", "—", "-")) return null
        val parsed = assistantQueryPeriod(first.value, today)
        val through = if (dates.size == 1) parsed else assistantQueryPeriod(last.value, today)
        val start = parsed.start ?: return null
        if (parsed.error != null || through.error != null || start.year < 1 || start > today ||
            through.start?.isAfter(today) == true || through.end < start ||
            (singleDay.matches(last.value) && through.end > today)) return null
        val month = YearMonth.from(start)
        val period = when {
            dates.size == 2 || assistantRollingPeriodExpression.matches(first.value) -> BillExportPeriod.CUSTOM
            start == month.atDay(1) && parsed.end == month.atEndOfMonth() -> BillExportPeriod.MONTH
            start.dayOfYear == 1 && parsed.end == start.withDayOfYear(start.lengthOfYear()) -> BillExportPeriod.YEAR
            else -> BillExportPeriod.CUSTOM
        }
        remaining = request.removeRange(first.range.first..last.range.last)
        BillExportRange(start, minOf(today, through.end), period)
    }
    var income = false
    var expense = false
    var body = remaining.trim(' ', '，', '。', '！', '？', '?', '、')
    while (body.isNotEmpty()) {
        val token = requestPrefix.find(body) ?: billQualifier.find(body) ?: break
        when {
            token.value.endsWith("收入") -> income = true
            token.value.endsWith("支出") || token.value.endsWith("消费") -> expense = true
        }
        body = body.removeRange(token.range).trim(' ', '，', '、')
    }
    val flow = when {
        income == expense -> null
        income -> EntryType.INCOME
        else -> EntryType.EXPENSE
    }
    return BillQuery(range, body.trim('「', '」', '“', '”'), flow)
}

private fun BillQuery.matching(
    entries: List<LedgerEntry>, places: List<Place>, now: Long, zone: ZoneId
): List<LedgerEntry>? {
    val food = foodFilter(target)
    if (food != null && flow != EntryType.INCOME) {
        // A previous selection may be much older than the default window for a new question.
        val selectedDates = range ?: entries.takeIf { it.isNotEmpty() }?.let { rows ->
            val first = Instant.ofEpochMilli(rows.minOf { it.timestamp }).atZone(zone).toLocalDate()
            BillExportRange(first, Instant.ofEpochMilli(now).atZone(zone).toLocalDate())
        } ?: return emptyList()
        return foodBills(food, selectedDates, entries, places, now, zone).entries
    }
    val index = if (target.isNotEmpty()) AssistantMerchantIndex(places) else null
    val merchant = index?.exactName(target)
    val taxi = target in setOf("打车", "打车费")
    val tags = if (taxi) setOf("multi:travel:出租车", "multi:travel:网约车")
        else allMultiExpenseItems.filter { it.label == target }.mapTo(mutableSetOf()) { it.id }
    if (target.isNotBlank() && !taxi && merchant == null && tags.size != 1 &&
        entries.none { it.title.contains(target, true) || it.placeName?.contains(target, true) == true }) return null
    val from = range?.start?.atStartOfDay(zone)?.toInstant()?.toEpochMilli() ?: Long.MIN_VALUE
    val through = range?.end?.plusDays(1)?.atStartOfDay(zone)?.toInstant()?.toEpochMilli() ?: Long.MAX_VALUE
    return entries.filter { entry ->
        entry.type != EntryType.NOTE && (flow == null || entry.type == flow) &&
            entry.timestamp in from until through && entry.timestamp <= now &&
            (target.isBlank() || entry.title.contains(target, true) || entry.placeName?.contains(target, true) == true ||
                merchant != null && index.matches(entry, merchant.name) ||
                entry.type == EntryType.EXPENSE && entry.withMultiExpenseTags().multiLevelCategories.any { it in tags })
    }
}

internal data class AssistantBillList(
    val label: String, val entries: List<LedgerEntry>,
    val scope: AssistantQueryScope? = null, val showRows: Boolean = true,
    val response: String? = null
) {
    fun reply(): String {
        response?.let { return it }
        val subject = scope?.include?.singleOrNull()?.label
            ?: return if (entries.isEmpty()) "这个范围内没有符合条件的收支。" else "查到了，明细在这里。"
        val period = scope.periodLabel ?: label
        if (entries.isEmpty()) return "${period}没有查到${subject}支出。"
        val total = entries.fold(BigDecimal("0.00")) { sum, row -> sum + BigDecimal.valueOf(row.amountCents, 2) }
        return "$period，${subject}共花了 **${total.toPlainString()} 元**。"
    }
}

private fun foodFilter(subject: String): AssistantQueryFilter? {
    val value = when (subject) {
        "快餐", "快餐店", "快餐类", "快餐和汉堡", "汉堡和快餐", "汉堡快餐", "快餐汉堡" -> "快餐"
        "汉堡", "汉堡包", "汉堡店", "汉堡类" -> "汉堡"
        else -> return assistantFastFoodBrand(subject)?.let { AssistantQueryFilter(AssistantFilterKind.MERCHANT, it, it) }
    }
    return AssistantQueryFilter(AssistantFilterKind.FAST_FOOD, value, value)
}

private val foodPrefix = Regex("""^(?:请问|帮我|给我|麻烦|只告诉我|我想知道|我想|看看|查询|查一?下|查找|查|统计一?下|统计|算一?下|算算|列出|列一下|显示|我|最近|近期|在|吃了?|买了?|点了?|花在|的|那|请)""")
private val foodSuffix = Regex("""(?:的|消费|支出|花费|账单|账目|明细|记录|呢|啊|吗|吧|呀|列出来|给我看看)$""")
private val omitHomeMeals = Regex(
    """(?:那|再|请|把)*(?:不算|去掉|排除|不包括|不计入)(?:老乡鸡|乡村基)(?:(?:和|、|还有|以及|跟|及)?(?:老乡鸡|乡村基))?(?:的话|以后|之后|后)?(?:还剩多少|还有多少|花了多少|重新算一下|再算一下)?(?:钱|元)?(?:呢|吧)?"""
)

// Accept only a single, fully understood subject. Never silently strip exclusions or a second condition.
private fun foodSubject(target: String): AssistantQueryFilter? {
    var text = target.trim(' ', '，', ',')
    while (text.isNotEmpty()) {
        val boundary = foodPrefix.find(text) ?: foodSuffix.find(text) ?: foodTotals.find(text)?.takeIf {
            it.range.last == text.lastIndex || it.range.first == 0
        } ?: break
        text = text.removeRange(boundary.range).trim(' ', '，', ',')
    }
    return foodFilter(text)
}

private fun foodBills(
    filter: AssistantQueryFilter, range: BillExportRange?, entries: List<LedgerEntry>,
    places: List<Place>, now: Long, zone: ZoneId, showRows: Boolean = true
): AssistantBillList {
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val scope = AssistantQueryScope(
        range?.start ?: today.minusDays(29), range?.end ?: today, AssistantQueryFlow.EXPENSE,
        listOf(filter), emptyList(), false, emptySet(), AssistantQueryOrder.RECENT, 5,
        periodLabel = "近 30 天".takeIf { range == null }
    )
    val evidence = runAssistantLedgerTool(listOf(scope), entries, now, zone,
        merchants = AssistantMerchantIndex(places)).evidence.single()
    return AssistantBillList(evidence.label, evidence.rowsForChat(""), scope, showRows)
}

private fun localFoodBills(
    text: String, entries: List<LedgerEntry>, places: List<Place>, now: Long,
    zone: ZoneId, today: LocalDate, previous: AssistantChatTurn?
): AssistantBillList? {
    if (text.length > 160 || modifying.containsMatchIn(text) || analysisTerms.containsMatchIn(text)) return null
    val prior = previous?.takeIf { it.local && it.error == null }?.followUp?.reusableScope
    val priorFilter = prior?.include?.singleOrNull()?.takeIf { it == foodFilter(it.value) }
    if (priorFilter != null) {
        if (priorFilter.kind == AssistantFilterKind.FAST_FOOD && prior.start != null &&
            omitHomeMeals.matches(text.replace(Regex("""[\s，,。？！?!]"""), ""))) {
            return foodBills(priorFilter, BillExportRange(prior.start, prior.end), entries, places, now, zone)
        }
        val time = assistantDateFollowUpPeriods(text, today)?.singleOrNull()
        if (time?.start != null) {
            return foodBills(priorFilter, BillExportRange(time.start, time.end), entries, places, now, zone)
        }
    }
    // Remove the whole instruction before the general parser consumes words like “明细”.
    val query = billQuery(totalsOnly.replace(text, ""), today) ?: return null
    if (query.flow == EntryType.INCOME) return null
    val continuation = priorFilter != null && (text.startsWith("那") || text.trimEnd('？','?').endsWith("呢"))
    if (!continuation && query.range == null && !foodTotals.containsMatchIn(text) &&
        !listWords.containsMatchIn(text) && !billTerms.containsMatchIn(text) &&
        !totalsOnly.containsMatchIn(text) && !text.contains("最近")) return null
    val filter = foodSubject(query.target) ?: return null
    val range = query.range ?: if (continuation && prior?.start != null && "最近" !in text && "近期" !in text)
        BillExportRange(prior.start, prior.end) else null
    return foodBills(filter, range, entries, places, now, zone,
        showRows = !totalsOnly.containsMatchIn(text) && !hideBills.containsMatchIn(text))
}

private val detailsFollowUp = Regex(
    """(?:那|请|给我|帮我|把|再|想看|我想看|看看|看下|看一下|显示|展示|列出|发我|发一下|返回|具体的|相关的?|上面那几笔的?|刚才的?|上次的?|这些|对应的?|的)*(?:账单|账目|明细|记录|流水|哪几笔|具体哪几笔)(?:明细|给我|列出来|发给我|看看|呢|吧|吗|也给我)?"""
)

/** Expressions of thanks do not erase the last topic. Never look past an unrelated operation. */
internal fun List<AssistantChatTurn>.lastReadTurn(): AssistantChatTurn? =
    asReversed().firstOrNull { !isAssistantCourtesy(it.question) }?.takeIf {
        it.error == null && it.affected.isEmpty() && !containsAssistantDsml(it.answer.orEmpty()) &&
            (it.followUp?.reusableScope != null || it.evidence.isNotEmpty())
    }

private fun readScope(
    scope: AssistantQueryScope, entries: List<LedgerEntry>, places: List<Place>, now: Long, zone: ZoneId,
    ranking: String = "", showRows: Boolean = true
): AssistantBillList {
    val result = runAssistantLedgerTool(listOf(scope), entries, now, zone, merchants = AssistantMerchantIndex(places))
    val card = result.evidence.single()
    val rows = card.rowsForChat(ranking)
    val answer = when {
        rows.isEmpty() -> "这个范围内没有符合条件的收支。"
        rows.size != card.matchedCount -> "查到了，明细在这里。"
        else -> result.totalsReply
    }
    return AssistantBillList(card.label, rows, scope, showRows, answer)
}

/** Re-execute the same filter against current entries. Never reuse a stale amount from chat text. */
private fun followUpBills(
    text: String, previous: AssistantChatTurn, entries: List<LedgerEntry>, places: List<Place>,
    now: Long, zone: ZoneId, today: LocalDate
): AssistantBillList? {
    if (previous.error != null || previous.affected.isNotEmpty() || containsAssistantDsml(previous.answer.orEmpty())) return null
    val scope = previous.followUp?.reusableScope
    val compact = text.replace(Regex("""[\s，,。！？!?]"""), "")
    if (compact.length <= 40 && detailsFollowUp.matches(compact)) {
        if (scope != null && previous.evidence.size <= 1) {
            return readScope(scope, entries, places, now, zone, previous.followUp.question)
        }
        val rows = previous.operationRows(entries.associateBy { it.id }, displayedOnly = false)
        if (rows.isNotEmpty()) return AssistantBillList(previous.evidence.singleOrNull()?.label ?: billDateLabel(rows, zone), rows)
        return null
    }
    if (scope == null) return null
    val time = assistantDateFollowUpPeriods(text, today)?.singleOrNull() ?: return null
    return readScope(scope.copy(start = time.start, end = time.end, periodLabel = time.label),
        entries, places, now, zone, previous.followUp.question)
}

private val amountEnding = Regex(
    """(?:总共|一共|共计|合计)?(?:花费|花掉|花|用|消费|支出|收入|进账|赚|付|有)?了?(?:多少(?:钱|元|笔|次)?|几笔|几次|总额)$"""
)

/** Fast path for simple dated totals. Ambiguous subjects and compound filters go to the agent. */
private fun localTotalScope(text: String, today: LocalDate, places: List<Place>): AssistantQueryScope? {
    val cleaned = totalsOnly.replace(text, "").trim(' ', '，', ',')
    if (!assistantAsksForSimpleTotals(cleaned) || modifying.containsMatchIn(text) ||
        analysisTerms.containsMatchIn(text)) return null
    val query = billQuery(cleaned, today) ?: return null
    val range = query.range ?: return null
    val amount = amountEnding.find(query.target) ?: return null
    val subject = query.target.removeRange(amount.range).trim().removePrefix("我").removePrefix("在")
        .removeSuffix("的").trim()
    val income = query.flow == EntryType.INCOME || Regex("收入|进账|赚").containsMatchIn(amount.value)
    val filters = when (subject) {
        "" -> emptyList()
        "餐饮", "饮食", "伙食", "吃喝" -> listOf(AssistantQueryFilter(AssistantFilterKind.DINING, "餐饮", "餐饮"))
        "打车", "打车费" -> listOf("出租车", "网约车").map { AssistantQueryFilter(AssistantFilterKind.TAG, "multi:travel:$it", it) }
        else -> listOf(assistantExactCategoryFilter(subject) ?: AssistantMerchantIndex(places).exactName(subject)?.asFilter()
            ?: return null)
    }
    if (filters.any { (it.kind == AssistantFilterKind.SOURCE) != income }) return null
    return AssistantQueryScope(range.start, range.end,
        if (income) AssistantQueryFlow.INCOME else AssistantQueryFlow.EXPENSE,
        filters, emptyList(), false, emptySet(), AssistantQueryOrder.RECENT, 5)
}

/** Offline listing for literal date, shop and tag requests. Complex analysis remains with the selected model. */
internal fun localAssistantBills(
    question: String, entries: List<LedgerEntry>, places: List<Place>, now: Long,
    zone: ZoneId = ZoneId.systemDefault(), configured: Boolean = false, previous: AssistantChatTurn? = null
): AssistantBillList? {
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val text = cleanDates(question, today)
    if (previous != null) followUpBills(text, previous, entries, places, now, zone, today)?.let { return it }
    localFoodBills(text, entries, places, now, zone, today, previous)?.let { return it }
    localTotalScope(text, today, places)?.let {
        return readScope(it, entries, places, now, zone, showRows = wantsBillRows(text))
    }
    if (configured || !wantsBillRows(question) || analysisTerms.containsMatchIn(question)) return null
    val query = billQuery(text, today) ?: return null
    val range = query.range ?: return null
    val rows = query.matching(entries, places, now, zone) ?: return null
    val label = if (range.start == range.end) range.start.toString() else "${range.start} 至 ${range.end}"
    return AssistantBillList(label, rows.sortedWith(compareByDescending<LedgerEntry> { it.timestamp }.thenByDescending { it.id }))
}

internal data class AssistantExport(
    val range: BillExportRange?,
    val format: BillExportFormat?,
    val selection: List<LedgerEntry>? = null,
    val error: String? = null,
    val options: BillExportOptions? = null
)

private val analysisExport = Regex("""(?:用于|适合|供|做)?数据分析(?:用|模式|版)?的?|精简(?:格式|模式|版)|(?:仅|只)(?:保留|导出|要)日期[、，, 及和与]*(?:账单名(?:称)?|项目名(?:称)?|名称)[、，, 及和与]*(?:收入[和与、，, ]*支出|收支)金额""")
private const val optionalField = """(?:备注|标签|分类|地点|店铺|时间|汇总|总结)"""
private val excludedFields = Regex("""(?:不含|不带|不要|不保留|去掉|移除|去除|隐藏|不导出)(?:所有|全部)?$optionalField(?:[和、及与，, ]*$optionalField)*""")

internal fun assistantExportRequest(
    question: String, entries: List<LedgerEntry>, recent: List<LedgerEntry>, places: List<Place>, now: Long,
    zone: ZoneId = ZoneId.systemDefault(), previousLabel: String? = null
): AssistantExport? {
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val request = cleanDates(question, today).trimEnd('。', '！', '!', ' ')
    val fields = excludedFields.findAll(request).joinToString { it.value }
    val analysis = analysisExport.containsMatchIn(request)
    val options = when {
        analysis -> BillExportOptions.Analysis
        fields.isBlank() -> null
        else -> BillExportOptions(includeTime = "时间" !in fields, includeTags = "标签" !in fields && "分类" !in fields,
            includeNotes = "备注" !in fields, includePlaces = "店铺" !in fields && "地点" !in fields,
            includeSummary = "汇总" !in fields && "总结" !in fields)
    }
    val text = request.replace(analysisExport, "").replace(excludedFields, "").trim(' ', '，', ',')
    if (!Regex("导出|另存为|生成.{0,25}(?:PDF|Excel|CSV|TXT|Markdown|MD|账单文件)", RegexOption.IGNORE_CASE).containsMatchIn(text) ||
        Regex("不要|无需|不用|别导|别生成|如何|怎么|能否|能不能|支持|取消|不想|为什么|[？?]|吗$").containsMatchIn(text)) return null
    val formatToken = formatSuffix.find(text)
    val format = when (formatToken?.groupValues?.get(1)?.lowercase()) {
        "pdf" -> BillExportFormat.PDF
        "csv" -> BillExportFormat.CSV
        "excel", "xlsx", "表格" -> BillExportFormat.EXCEL
        "markdown", "md" -> BillExportFormat.MARKDOWN
        "txt", "文本" -> BillExportFormat.TEXT
        else -> null
    }
    fun invalid(reason: String) = AssistantExport(null, format, error = reason)
    val subject = text.removeSuffix(formatToken?.value.orEmpty()).replaceFirst(exportVerb, "").trim(' ', '，', ',')
    val selected = previousRows.containsMatchIn(subject)
    val query = billQuery(subject.replace(previousRows, "").removeSuffix("账单文件"), today)
        ?: return invalid("请提供有效的日期范围，结束日期不能晚于今天。")
    if (!selected && !query.filtered) return AssistantExport(query.range, format, options = options)
    if (!selected && query.range == null && query.target.isNotEmpty()) {
        return invalid("请指定时间范围，或先查账再导出这些结果。")
    }
    // Intersect with the last verified rows. An empty or stale match must never fall back to the full ledger.
    val source = if (selected) {
        if (recent.isEmpty()) return invalid("没有可导出的上次结果，请先查账。")
        val current = entries.toHashSet()
        if (recent.any { it !in current }) return invalid("上次结果已有变化，请重新查账后再导出。")
        recent
    } else entries
    val matches = query.matching(source, places, now, zone)
        ?: return invalid("无法确定筛选条件，请先查出需要的账目，再说「把这些导出为 PDF」。")
    if (matches.isEmpty()) return invalid("这个范围没有符合条件的账目。")
    val subset = if (selected) matches else matches.sortedWith(compareByDescending<LedgerEntry> { it.timestamp }.thenByDescending { it.id })
    val previousRange = if (selected && previousLabel != null) runCatching {
        val bounds = previousLabel.split(" 至 ")
        BillExportRange(LocalDate.parse(bounds.first()), LocalDate.parse(bounds.last()))
    }.getOrNull() else null
    val range = query.range ?: previousRange ?: run {
        val dates = subset.map { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }
        BillExportRange(dates.min(), dates.max())
    }
    return AssistantExport(range, format, subset, options = options)
}
