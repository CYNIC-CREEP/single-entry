package icu.freefeng.singleentry.data

import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

internal data class AssistantLedgerEvidence(
    val label: String,
    val scope: String,
    val summary: String,
    val entries: List<LedgerEntry>,
    val matchedCount: Int,
    val order: AssistantQueryOrder = AssistantQueryOrder.RECENT
)

internal data class AssistantToolResult(val facts: String, val evidence: List<AssistantLedgerEvidence>) {
    val scopeSummary: String get() = evidence.joinToString("；") { it.label + " " + it.scope }
}

private data class AssistantDatedEntry(val entry: LedgerEntry, val date: LocalDate) {
    val tags by lazy {
        (entry.multiLevelCategories + listOfNotNull(entry.multiLevelCategory, entry.category))
            .filter(::isMultiExpenseCategory).map(::canonicalMultiExpenseCategory).distinct()
    }
    val category = (entry.singleLevelCategory ?: entry.category).let { if (it == "food") "meal" else it }
    private val legacyGroup by lazy {
        val fallback = singleCategoryToMultiExpense(category)
        multiExpenseItemOf(fallback)?.groupId ?: multiExpenseGroupIdOfCategory(fallback)
    }
    private val title by lazy { normalizeAssistantText(entry.title) }
    private val place by lazy { normalizeAssistantText(entry.placeName.orEmpty()) }
    private val note by lazy { normalizeAssistantText(entry.note) }
    private val origin by lazy { normalizeAssistantText(entry.routeOrigin.orEmpty()) }
    private val destination by lazy { normalizeAssistantText(entry.routeDestination.orEmpty()) }

    fun matches(filter: AssistantQueryFilter): Boolean {
        val value = filter.value
        return when (filter.kind) {
            AssistantFilterKind.KEYWORD -> listOf(title, place, note, origin, destination).any { value in it }
            AssistantFilterKind.TITLE -> value in title
            AssistantFilterKind.PLACE -> value in place
            AssistantFilterKind.NOTE -> value in note
            AssistantFilterKind.ORIGIN -> value in origin
            AssistantFilterKind.DESTINATION -> value in destination
            AssistantFilterKind.SOURCE -> entry.type == EntryType.INCOME && canonicalIncomeSource(entry.incomeSource) == value
            AssistantFilterKind.CATEGORY -> entry.type == EntryType.EXPENSE && category == value
            AssistantFilterKind.GROUP -> entry.type == EntryType.EXPENSE &&
                (if (tags.isEmpty()) legacyGroup == value else tags.any {
                    multiExpenseItemOf(it)?.groupId == value || multiExpenseGroupIdOfCategory(it) == value
                })
            AssistantFilterKind.TAG -> entry.type == EntryType.EXPENSE && matchesTag(value)
            AssistantFilterKind.DINING -> isAssistantDining(entry, tags.ifEmpty { listOf(category) })
        }
    }

    private fun matchesTag(value: String): Boolean {
        if (value in tags) return true
        // Older single-level records can still match precise recognized names such as “动车票”.
        if (tags.any { multiExpenseItemOf(it) != null }) return false
        val item = multiExpenseItemOf(value) ?: return false
        return (listOf(item.label) + item.keywords).map(::normalizeAssistantText)
            .any { name -> name.length >= 2 && (name in title || name in place) }
    }
}

private fun Iterable<AssistantDatedEntry>.total(): BigDecimal =
    fold(BigDecimal("0.00")) { sum, row -> sum + BigDecimal.valueOf(row.entry.amountCents, 2) }

private fun Iterable<AssistantDatedEntry>.totals(): JSONObject {
    val expenses = filter { it.entry.type == EntryType.EXPENSE }
    val incomes = filter { it.entry.type == EntryType.INCOME }
    val spent = expenses.total()
    val received = incomes.total()
    return JSONObject().put("支出", spent.toPlainString()).put("支出笔数", expenses.size)
        .put("收入", received.toPlainString()).put("收入笔数", incomes.size)
        .put("结余", (received - spent).toPlainString())
}

private val weekLabels = listOf("一", "二", "三", "四", "五", "六", "日")

private fun AssistantQueryScope.filterDescription(): String = buildString {
    append(flow.label)
    fun AssistantQueryFilter.description() = when (kind) {
        AssistantFilterKind.DINING -> label
        else -> "${kind.label}「$label」"
    }
    if (include.isNotEmpty()) append(" · " + include.joinToString(if (matchAll) "且" else "或") { it.description() })
    if (exclude.isNotEmpty()) append(" · 排除" + exclude.joinToString("、") { it.description() })
    if (weekdays.isNotEmpty()) append(" · " + weekdays.sorted().joinToString("、") { "周" + weekLabels[it.ordinal] })
}

/** Execute data-only operations on the authoritative snapshot loaded from the main ledger. */
internal fun runAssistantLedgerTool(
    scopes: List<AssistantQueryScope>,
    entries: List<LedgerEntry>,
    now: Long,
    zone: ZoneId
): AssistantToolResult {
    val rows = entries.asSequence().filter { it.type != EntryType.NOTE && it.timestamp <= now }
        .map { AssistantDatedEntry(it, Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate()) }.toList()
    val earliest = rows.minOfOrNull { it.date }
    val facts = JSONArray()
    val scopeTotals = mutableListOf<JSONObject>()
    val evidence = scopes.mapIndexed { index, scope ->
        val matching = rows.filter { row ->
            val typeMatches = when (scope.flow) {
                AssistantQueryFlow.EXPENSE -> row.entry.type == EntryType.EXPENSE
                AssistantQueryFlow.INCOME -> row.entry.type == EntryType.INCOME
                AssistantQueryFlow.BOTH -> true
            }
            typeMatches && (scope.start == null || row.date >= scope.start) && row.date <= scope.end &&
                (scope.weekdays.isEmpty() || row.date.dayOfWeek in scope.weekdays) &&
                (scope.include.isEmpty() || if (scope.matchAll) scope.include.all(row::matches) else scope.include.any(row::matches)) &&
                scope.exclude.none(row::matches)
        }
        val label = scope.start?.let { if (it == scope.end) "$it" else "$it 至 ${scope.end}" } ?: "截至 ${scope.end}"
        val statsStart = scope.start ?: earliest ?: scope.end
        val calendarDays = (ChronoUnit.DAYS.between(statsStart, scope.end) + 1).coerceAtLeast(1)
        val filterDescription = scope.filterDescription()
        val totals = matching.totals()
        scopeTotals += totals
        val summary = if (matching.isEmpty()) "没有符合条件的已记账目" else {
            val pieces = mutableListOf<String>()
            if (scope.flow != AssistantQueryFlow.INCOME) pieces += "支出 ¥${totals.getString("支出")}（${totals.getInt("支出笔数")} 笔）"
            if (scope.flow != AssistantQueryFlow.EXPENSE) pieces += "收入 ¥${totals.getString("收入")}（${totals.getInt("收入笔数")} 笔）"
            if (scope.flow == AssistantQueryFlow.BOTH) pieces += "结余 ¥${totals.getString("结余")}"
            pieces.joinToString(" · ")
        }
        val ordering = when (scope.order) {
            AssistantQueryOrder.RECENT -> compareByDescending<AssistantDatedEntry> { it.entry.timestamp }
            AssistantQueryOrder.LARGEST -> compareByDescending<AssistantDatedEntry> { it.entry.amountCents }.thenByDescending { it.entry.timestamp }
            AssistantQueryOrder.SMALLEST -> compareBy<AssistantDatedEntry> { it.entry.amountCents }.thenByDescending { it.entry.timestamp }
        }
        val selected = matching.sortedWith(ordering.thenByDescending { it.entry.id }).take(scope.limit)
        val publicScope = filterDescription.takeIf {
            // Original user text is already in the question, but no independently
            // sourced account fields belong in model facts.
            (scope.include + scope.exclude).none { f -> f.kind in privateKinds }
        } ?: "${scope.flow.label} · 按用户指定的关键词筛选"
        totals.put("查询", index + 1).put("日期范围", label).put("筛选范围", publicScope)
            .put("覆盖自然日", calendarDays)
            .put("日均支出", totals.getString("支出").toBigDecimal()
                .divide(BigDecimal.valueOf(calendarDays), 2, RoundingMode.HALF_UP).toPlainString())
            .put("有记录日", matching.map { it.date }.distinct().size)
            .put("主分类汇总", assistantCategoryStats(matching))
            .put("时段汇总", assistantPeriodStats(matching, statsStart, scope.end))
        // Ranked positions and raw transaction fields are rendered by the device.
        if (scope.order != AssistantQueryOrder.RECENT && matching.isNotEmpty()) {
            val amount = BigDecimal.valueOf(selected.first().entry.amountCents, 2).toPlainString()
            totals.put(if (scope.order == AssistantQueryOrder.LARGEST) "最大金额" else "最小金额", amount)
                .put("排序说明", "金额极值由本机核算，逐笔详情在手机下方查看")
        }
        facts.put(totals)
        val orderText = when (scope.order) {
            AssistantQueryOrder.RECENT -> ""
            AssistantQueryOrder.LARGEST -> " · 金额从高到低"
            AssistantQueryOrder.SMALLEST -> " · 金额从低到高"
        }
        AssistantLedgerEvidence(label, filterDescription, summary + orderText, selected.map { it.entry }, matching.size, scope.order)
    }
    val comparisons = JSONArray()
    scopes.indices.forEach { left ->
        for (right in (left + 1) until scopes.size) {
            if (scopes[left].flow != scopes[right].flow) continue
            val difference = JSONObject().put("方向", "查询${left + 1}减查询${right + 1}")
            listOf("支出", "收入", "结余").forEach { field ->
                val amount = scopeTotals[left].getString(field).toBigDecimal() - scopeTotals[right].getString(field).toBigDecimal()
                difference.put("${field}差额", amount.toPlainString())
            }
            comparisons.put(difference)
        }
    }
    val output = JSONObject().put("结果", facts).put("差额", comparisons)
    return AssistantToolResult("以下是依次执行的本机账本只读查询，金额均为元。收支总数按全范围计算，分类和时段表只展示有限汇总。\n$output", evidence)
}

private val privateKinds = setOf(AssistantFilterKind.KEYWORD, AssistantFilterKind.TITLE, AssistantFilterKind.PLACE,
    AssistantFilterKind.NOTE, AssistantFilterKind.ORIGIN, AssistantFilterKind.DESTINATION)

private fun assistantCategoryStats(rows: List<AssistantDatedEntry>): JSONArray {
    val groups = rows.groupBy { row ->
        val entry = row.entry
        if (entry.type == EntryType.INCOME) "收入/" + (incomeSourceOf(entry.incomeSource)?.label ?: "未分类")
        else "支出/" + categoryOf(entry.category).label
    }
    return JSONArray(groups.entries.sortedByDescending { it.value.total() }.take(12).map { (category, matches) ->
        JSONObject().put("类别", category).put("合计", matches.total().toPlainString()).put("笔数", matches.size)
    })
}

private fun assistantPeriodStats(rows: List<AssistantDatedEntry>, start: LocalDate, end: LocalDate): JSONArray {
    val byDay = ChronoUnit.DAYS.between(start, end) <= 14
    val periods = rows.groupBy { if (byDay) it.date.toString() else it.date.toString().take(7) }
    return JSONArray(periods.toSortedMap().entries.toList().takeLast(12).map { (period, matches) ->
        matches.totals().put("时段", period)
    })
}
