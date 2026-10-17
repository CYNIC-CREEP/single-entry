package icu.freefeng.singleentry.data

import java.math.BigDecimal
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import org.json.JSONArray
import org.json.JSONObject

/** Complete main-ledger aggregates for questions, independent of the monthly report context. */
internal fun buildLedgerAssistantQuestionSummary(
    entries: List<LedgerEntry>,
    preferences: AppPreferences,
    nowMillis: Long,
    zone: ZoneId
): String {
    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val recorded = entries.filter { it.type != EntryType.NOTE && it.timestamp <= nowMillis }
    fun money(cents: Long) = BigDecimal.valueOf(cents, 2).toPlainString()
    fun categoryLabel(id: String): String {
        val item = multiExpenseItemOf(id)
        return if (item != null) {
            (multiExpenseGroupOf(item.groupId)?.label ?: item.groupId) + "/" + item.label
        } else categoryOf(id).takeUnless { it.value == "other" && id != "other" }?.label ?: "未识别标签"
    }
    fun LedgerEntry.storedMultiTags(): List<String> {
        val stored = multiLevelCategories.filter(::isMultiExpenseCategory)
        return stored.ifEmpty {
            listOfNotNull(multiLevelCategory?.takeIf(::isMultiExpenseCategory)
                ?: category.takeIf(::isMultiExpenseCategory))
        }.map(::canonicalMultiExpenseCategory).distinct()
    }

    fun totals(rows: List<LedgerEntry>): JSONObject {
        val expenses = rows.filter { it.type == EntryType.EXPENSE }
        val incomes = rows.filter { it.type == EntryType.INCOME }
        val spent = expenses.sumOf { it.amountCents }
        val received = incomes.sumOf { it.amountCents }
        fun buckets(values: List<Pair<String, LedgerEntry>>): JSONArray = JSONArray().apply {
            values.groupBy({ it.first }, { it.second }).toSortedMap().forEach { (label, matching) ->
                put(JSONObject().put("标签", label).put("金额", money(matching.sumOf { it.amountCents }))
                    .put("笔数", matching.size))
            }
        }
        return JSONObject()
            .put("支出", money(spent)).put("收入", money(received)).put("结余", money(received - spent))
            .put("支出笔数", expenses.size).put("收入笔数", incomes.size)
            // Exactly one primary category per expense; these totals never double-count.
            .put("支出主分类", buckets(expenses.map { categoryLabel(it.category) to it }))
            .put("收入来源", buckets(incomes.map { (incomeSourceOf(it.incomeSource)?.label ?: "未分类收入") to it }))
            .put("已保存单级标签", buckets(expenses.mapNotNull { entry ->
                (entry.singleLevelCategory ?: entry.category.takeUnless(::isMultiExpenseCategory))
                    ?.let { categoryLabel(it) to entry }
            }))
            // A multi-tagged transaction legitimately appears in several label buckets.
            .put("已保存多级标签", buckets(expenses.flatMap { entry ->
                entry.storedMultiTags().map { categoryLabel(it) to entry }
            }))
    }

    val byMonth = recorded.groupBy { YearMonth.from(Instant.ofEpochMilli(it.timestamp).atZone(zone)) }
    val months = JSONArray()
    (byMonth.keys + YearMonth.from(today)).sorted().forEach { month ->
        val budget = preferences.budgetForMonth(month)
        fun budgetMoney(value: Double) = if (value.isFinite()) {
            money((value * 100).toLong().coerceAtLeast(0L))
        } else "0.00"
        months.put(totals(byMonth[month].orEmpty())
            .put("月份", month.toString())
            .put("支出预算", budgetMoney(budget.expenseBudget))
            .put("收入目标", budgetMoney(budget.incomeTarget)))
    }
    val catalog = JSONObject()
        .put("单级支出", JSONArray(defaultCategories.filterNot { it.value == "income" }.map { it.label }))
        .put("收入来源", JSONArray(defaultIncomeSources.map { it.label }))
        .put("多级支出", JSONArray(defaultMultiExpenseGroups.map { group ->
            JSONObject().put("一级", group.label).put("二级", JSONArray(group.items.map { it.label }))
        }))
    val payload = JSONObject()
        .put("截止日期", today.toString())
        .put("首笔日期", recorded.minOfOrNull { it.timestamp }?.let {
            Instant.ofEpochMilli(it).atZone(zone).toLocalDate().toString()
        } ?: JSONObject.NULL)
        .put("末笔日期", recorded.maxOfOrNull { it.timestamp }?.let {
            Instant.ofEpochMilli(it).atZone(zone).toLocalDate().toString()
        } ?: JSONObject.NULL)
        .put("当前标签模式", if (preferences.multiLevelExpenseEnabled) "多级" else "单级")
        .put("全部历史合计", totals(recorded))
        .put("全部月份", months)
        .put("标签目录", catalog)
    return "以下是主账本全部历史的本地核算，金额单位为人民币元。没有近三个月或前十分类限制。\n" +
        "范围为截止当前时刻的有效收支；不含备注、回收站、未来记录或隔离的其他账单。" +
        "每笔有效账目在总额中只计一次。标签统计不受隐藏设置影响；单级和多级是同一支出的不同视图，不能相加。" +
        "多标签统计中同一笔全额计入各标签，标签金额之间可能重叠，不能相加作为总支出。" +
        "月份未列出表示当月没有收支。只发送汇总与内置标签目录，不发送逐笔标题、备注、店铺、个人资料或连接凭据。\n" +
        payload.toString()
}
