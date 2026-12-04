package icu.freefeng.singleentry.data

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import org.json.JSONArray
import org.json.JSONObject

internal data class AssistantLedgerQuery(
    val context: String,
    val directAnswer: String?,
    /** Unsupported scopes stay local rather than asking the model to guess a total. */
    val clarificationOnly: Boolean = false,
    /** Local rows that match the same date/category scope, kept out of the model payload. */
    val matchingEntries: List<LedgerEntry> = emptyList(),
    val matchingPeriodLabel: String = "",
    val hasSpecificSelector: Boolean = false,
    val matchedCount: Int = 0,
    val hasExplicitPeriod: Boolean = false
)

private val assistantNonFoodGroceries = setOf("纸巾", "抽纸盒", "洗脸巾", "卫生巾", "湿巾", "垃圾袋", "洗洁精", "保鲜", "锅盖", "食品夹", "收纳架", "其他用品")
private val assistantFoodSingle = setOf("food", "meal", "drink", "snack", "grain", "cake", "bread", "fruit", "seasoning", "junk_food")
private val assistantFoodGroups = setOf("meals", "drinks", "fresh")

internal fun isAssistantDining(entry: LedgerEntry, tags: List<String>): Boolean {
    if (entry.type != EntryType.EXPENSE) return false
    val legacyFood = (entry.category.takeUnless(::isMultiExpenseCategory) ?: entry.singleLevelCategory)
        ?.takeIf { it in assistantFoodSingle }
    if (legacyFood != null && singleCategoryToMultiExpense(legacyFood) in tags) return true
    if (tags.any { id ->
        val item = multiExpenseItemOf(id)
        id in assistantFoodSingle ||
            item?.groupId in assistantFoodGroups ||
            (item?.groupId == "groceries" && item.label !in assistantNonFoodGroceries) ||
            multiExpenseGroupIdOfCategory(id) in assistantFoodGroups
    }) return true
    return tags.all { it in setOf("other", "multi-group:misc", "multi:misc:其他杂项") } &&
        (EntryClassifier.classifyExpense(entry.title) in assistantFoodSingle || bareMealMarker(entry.title) != null)
}

/** Select dates and semantic categories locally; never add overlapping tag subtotals. */
internal fun buildAssistantLedgerQuery(
    entries: List<LedgerEntry>,
    question: String,
    fallbackSummary: String,
    nowMillis: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault()
): AssistantLedgerQuery {
    fun normalize(value: String) = Normalizer.normalize(value, Normalizer.Form.NFKC).lowercase()
    val text = normalize(question)
    if (Regex("不算|不包括|不含|除去|排除|除了|扣除").containsMatchIn(text)) {
        val message = "暂不能自动核算带排除条件的组合，请直接指定要统计的分类，例如“近30天正餐主食和饮品甜品支出”。"
        return AssistantLedgerQuery(message, message, clarificationOnly = true)
    }
    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val period = assistantQueryPeriod(text, today)
    period.error?.let { return AssistantLedgerQuery("日期需要澄清：" + it, it, clarificationOnly = true) }
    fun date(entry: LedgerEntry) = Instant.ofEpochMilli(entry.timestamp).atZone(zone).toLocalDate()
    fun money(cents: Long) = BigDecimal.valueOf(cents, 2).toPlainString()
    val valid = entries.filter { it.type != EntryType.NOTE && it.timestamp <= nowMillis }
    val periodEntries = valid.filter { val day = date(it); (period.start == null || day >= period.start) && day <= period.end }
    fun tags(entry: LedgerEntry): List<String> = entry.withMultiExpenseTags().multiLevelCategories
    val diningWords = listOf("餐饮", "吃喝", "吃的喝的", "吃的和喝的", "伙食", "餐食和饮品", "餐食与饮品", "饮食")
    val mealCandidate = listOf(listOf("早餐", "早饭"), listOf("午餐", "午饭"), listOf("晚餐", "晚饭"), listOf("夜宵", "宵夜"))
        .firstOrNull { words -> words.any(text::contains) }
    fun mentioned(value: String) = value.length >= 2 && text.contains(normalize(value))
    val recognizedLeaves = classifyMultiExpenseLeaves(text).toSet()
    val leaves = allMultiExpenseItems.filter { item ->
        item.id in recognizedLeaves && (listOf(item.label) + item.keywords).any(::mentioned)
    }
    val mealWords = mealCandidate?.takeUnless { words ->
        leaves.any { item -> (listOf(item.label) + item.keywords).any { keyword ->
            keyword.length > 2 && mentioned(keyword) && words.any(keyword::contains)
        } }
    }
    val groups = defaultMultiExpenseGroups.filter { mentioned(it.label) }.map { it.id }.toSet()
    val legacyTags = if (leaves.isEmpty() && groups.isEmpty()) {
        defaultCategories.filter { mentioned(it.label) && it.value !in setOf("income", "other") }
            .map { singleCategoryToMultiExpense(it.value) }.toSet()
    } else emptySet()
    val sources = defaultIncomeSources.filter { mentioned(it.label) && it.value != "other" }.map { it.value }.toSet()
    // A specific dish/store alias can map to a broader tag. Querying that name
    // must not mean every transaction in the tag (鸡蛋面 is not all 汤面).
    val aliases = leaves.flatMap { item ->
        item.keywords.filter { it.length > item.label.length && mentioned(it) && !mentioned(item.label) }
    }.distinct()
    val specificNames = aliases.filter { name -> aliases.none { it.length > name.length && it.contains(name) } }
        .takeIf { groups.isEmpty() && legacyTags.isEmpty() && sources.isEmpty() }.orEmpty()
    val namedTitles = valid.map { it.title.trim() }.distinct().filter(::mentioned)
        .sortedByDescending(String::length)
    val namedPlaces = valid.mapNotNull { it.placeName?.trim() }.distinct().filter { place ->
        mentioned(place) && leaves.none { normalize(it.label) == normalize(place) } && place !in diningWords
    }
    val diningScope = diningWords.any(text::contains)
    val specific = diningScope || mealWords != null || leaves.isNotEmpty() || groups.isNotEmpty() || legacyTags.isNotEmpty() || sources.isNotEmpty() || namedTitles.isNotEmpty() || namedPlaces.isNotEmpty()
    val scopeLabel = when {
        namedPlaces.isNotEmpty() -> "问题提及的店铺"
        diningScope -> "餐饮（正餐、饮品甜品、食品零食、粮食调料、生鲜水果；不含日用百货用品）"
        specificNames.isNotEmpty() -> "问题提及的具体名称"
        mealWords != null -> mealWords.first()
        leaves.isNotEmpty() || groups.isNotEmpty() || legacyTags.isNotEmpty() || sources.isNotEmpty() -> "问题指定的分类/标签"
        namedTitles.isNotEmpty() -> "问题提及的账目名称"
        else -> "全部收支"
    }
    val leafIds = leaves.map { it.id }.toSet()
    val expenseWords = Regex("支出|消费|花|收支").containsMatchIn(text)
    val incomeOnly = (text.contains("收入") || sources.isNotEmpty() && legacyTags.isEmpty()) && !expenseWords
    val both = text.contains("收支") || text.contains("收入") && text.contains("支出")
    val matching = periodEntries.filter { entry ->
        if (incomeOnly && entry.type != EntryType.INCOME) return@filter false
        if (!both && expenseWords && entry.type != EntryType.EXPENSE) return@filter false
        if (namedPlaces.isNotEmpty()) {
            val place = entry.placeName?.takeIf(String::isNotBlank) ?: entry.title
            if (namedPlaces.none { normalize(it) in normalize(place) }) return@filter false
        }
        when {
            diningScope -> isAssistantDining(entry, tags(entry))
            specificNames.isNotEmpty() -> entry.type == EntryType.EXPENSE && specificNames.any { name ->
                normalize(entry.title).contains(normalize(name)) || normalize(entry.placeName.orEmpty()).contains(normalize(name))
            }
            mealWords != null -> entry.type == EntryType.EXPENSE && mealWords.any { normalize(entry.title).contains(it) }
            leaves.isNotEmpty() || groups.isNotEmpty() || legacyTags.isNotEmpty() || sources.isNotEmpty() ->
                if (entry.type == EntryType.INCOME) canonicalIncomeSource(entry.incomeSource) in sources
                else tags(entry).any { id ->
                    id in leafIds || id in legacyTags || multiExpenseItemOf(id)?.groupId in groups ||
                        multiExpenseGroupIdOfCategory(id) in groups ||
                        multiExpenseGroupCategory(multiExpenseItemOf(id)?.groupId.orEmpty()) in legacyTags
                } || leaves.any { item ->
                    // Old single-level rows can only say “出行”. Match the concrete
                    // named mode locally, without treating all travel as high-speed rail.
                    (listOf(item.label) + item.keywords).any { name -> name.length >= 2 &&
                        (normalize(entry.title).contains(normalize(name)) ||
                            normalize(entry.placeName.orEmpty()).contains(normalize(name))) }
                }
            namedTitles.isNotEmpty() -> namedTitles.any { normalize(entry.title).contains(normalize(it)) }
            else -> true
        }
    }
    val expenses = matching.filter { it.type == EntryType.EXPENSE }
    val incomes = matching.filter { it.type == EntryType.INCOME }
    val spent = expenses.sumOf { it.amountCents }
    val received = incomes.sumOf { it.amountCents }
    val allSpent = periodEntries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents }
    val first = period.start ?: valid.minOfOrNull(::date) ?: today
    val end = minOf(period.end, today)
    if (first > end) {
        val message = "所选日期范围尚未来到；截至$today，没有可计入该范围的已发生账目。"
        return AssistantLedgerQuery(message, message, clarificationOnly = true)
    }
    val days = (ChronoUnit.DAYS.between(first, end) + 1).coerceAtLeast(0)
    val daily = matching.groupBy(::date).toSortedMap()
    val dayRows = JSONArray().apply {
        daily.entries.toList().takeLast(366).forEach { (day, rows) ->
            put(JSONObject().put("日期", day.toString())
                .put("支出", money(rows.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents }))
                .put("收入", money(rows.filter { it.type == EntryType.INCOME }.sumOf { it.amountCents }))
                .put("笔数", rows.size))
        }
    }
    val categoryRows = JSONArray().apply {
        matching.groupBy { if (it.type == EntryType.INCOME) "收入/" + (incomeSourceOf(it.incomeSource)?.label ?: "未分类")
            else "支出/" + categoryOf(it.category).label }.toSortedMap().forEach { (label, rows) ->
            put(JSONObject().put("主分类", label).put("金额", money(rows.sumOf { it.amountCents })).put("笔数", rows.size))
        }
    }
    val matchedLabels = (leaves.map { it.label } + groups.mapNotNull { multiExpenseGroupOf(it)?.label } +
        legacyTags.map { categoryOf(it).label } + sources.mapNotNull { incomeSourceOf(it)?.label }).distinct()
    val json = JSONObject().put("当前日期", today.toString()).put("日期口径", period.label)
        .put("起始日期", first.toString()).put("截止日期", end.toString()).put("类别口径", scopeLabel)
        .put("本地已按日期和类别筛选", true)
        .put("匹配标签", JSONArray(matchedLabels))
        .put("支出", money(spent)).put("收入", money(received)).put("结余", money(received - spent))
        .put("支出笔数", expenses.size).put("收入笔数", incomes.size)
        .put("最大单笔支出", expenses.maxOfOrNull { it.amountCents }?.let(::money) ?: JSONObject.NULL)
        .put("日均支出", if (days > 0) BigDecimal.valueOf(spent, 2).divide(BigDecimal.valueOf(days), 2, RoundingMode.HALF_UP).toPlainString() else "0.00")
        .put("占同期全部支出百分比", if (allSpent > 0) BigDecimal.valueOf(spent).multiply(BigDecimal(100)).divide(BigDecimal.valueOf(allSpent), 2, RoundingMode.HALF_UP).toPlainString() else JSONObject.NULL)
        .put("主分类明细", categoryRows).put("逐日汇总", dayRows).put("逐日表仅展示最后366个有记录日期", daily.size > 366)
    val context = "当前问题已由本地按每笔发生日期和类别计算，以下结果优先于其他汇总。" +
        "最近一个月按含今天近30个自然日计算，不是下个月；每笔只计一次，多标签取并集。" +
        "逐日表是日期汇总，不含逐笔标题/备注/店铺。零金额仅表示没有相应已记记录。\n" + json +
        if (!period.explicit && !specific) "\n其他全历史背景（不要覆盖本地问题口径）：\n$fallbackSummary" else ""
    val wantsDetails = Regex("详细|展开|建议|预测|趋势|对比|比较|原因|为什么|最多|最少|日均|占比|明细|分布|不算|除了|扣除|仅")
        .containsMatchIn(text.replace(Regex("(不要|不需要|不用|无需)详细(分析)?"), ""))
    val numeric = Regex("多少|几笔|总额|合计|总和").containsMatchIn(text)
    val generic = Regex("^[我目前现在的主账本所有全部累计历史账单记录一共总支出收入消费花了多少钱是多少总和合计几笔？?，,。\\s]+$").matches(text)
    val direct = if (!wantsDetails && numeric && (specific || generic)) {
        val subjects = when {
            namedPlaces.isNotEmpty() -> namedPlaces
            diningScope -> listOf("吃喝")
            specificNames.isNotEmpty() -> specificNames
            mealWords != null -> listOf(mealWords.first())
            matchedLabels.isNotEmpty() -> matchedLabels
            else -> namedTitles
        }
        val subject = subjects.take(3).joinToString("、") + if (subjects.size > 3) "等 ${subjects.size} 项" else ""
        val dateRange = if (first == end) first.toString() else "$first 到 $end"
        val dateLabel = if (period.label.startsWith("指定")) dateRange else period.label
        val amount = when {
            both -> "${subject}支出 ¥${money(spent)}，收入 ¥${money(received)}，结余 ¥${money(received - spent)}"
            text.contains("几笔") -> "${subject}记了 ${if (incomeOnly) incomes.size else expenses.size} 笔"
            incomeOnly -> "${subject}一共进账 ¥${money(received)}，共 ${incomes.size} 笔"
            expenses.isEmpty() -> "账本里还没记到${subject.ifBlank { "这类" }}支出"
            else -> "${subject}一共花了 ¥${money(spent)}，共 ${expenses.size} 笔"
        }
        val reply = "$dateLabel，$amount。"
        if (dateRange == dateLabel) reply else "$reply（$dateRange）"
    } else null
    return AssistantLedgerQuery(
        context = context,
        directAnswer = direct,
        matchingEntries = matching
            .filter { it.type != EntryType.NOTE }
            .sortedByDescending { it.timestamp }
            .take(50),
        matchingPeriodLabel = period.label,
        hasSpecificSelector = specific,
        matchedCount = matching.size,
        hasExplicitPeriod = period.explicit
    )
}
