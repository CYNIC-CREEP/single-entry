package icu.freefeng.singleentry.data

import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

private val primaryGroups by lazy {
    buildMap {
        for (group in defaultMultiExpenseGroups) {
            put(multiExpenseGroupCategory(group.id), group.label)
            group.items.forEach { put(it.id, group.label) }
        }
    }
}

private class ExpenseSum {
    var total = BigDecimal("0.00")
        private set
    var count = 0
        private set

    fun add(amount: BigDecimal) {
        total += amount
        count++
    }

    fun mean() = if (count == 0) null else
        total.divide(BigDecimal.valueOf(count.toLong()), 2, RoundingMode.HALF_UP).toPlainString()
}

private class SmallPayments {
    val payments = ExpenseSum()
    val days = mutableSetOf<LocalDate>()
}

/** Aggregate all matching expenses before display limits. Never retain names, locations, or notes. */
internal class AssistantSpendingInsights {
    private val spending = ExpenseSum()
    private val days = mutableSetOf<LocalDate>()
    private val groups = mutableMapOf<String, ExpenseSum>()
    private val small = ExpenseSum()
    private val smallGroups = mutableMapOf<String, SmallPayments>()
    private var largest = BigDecimal("0.00")
    private var largestCount = 0
    private var largestGroup: String? = null

    fun add(day: LocalDate, cents: Long, primaryTag: String?) {
        val amount = BigDecimal.valueOf(cents, 2)
        val group = primaryGroups[primaryTag] ?: "未分类"
        days.add(day)
        spending.add(amount)
        groups.getOrPut(group, ::ExpenseSum).add(amount)
        if (amount > largest) {
            largest = amount
            largestCount = 1
            largestGroup = group
        } else if (amount == largest) {
            largestCount++
            if (largestGroup != group) largestGroup = null
        }
        if (cents in 1L..1_000L) {
            small.add(amount)
            val bucket = smallGroups.getOrPut(group, ::SmallPayments)
            bucket.payments.add(amount)
            bucket.days.add(day)
        }
    }

    private fun percent(amount: BigDecimal) = amount.movePointRight(2)
        .divide(spending.total, 2, RoundingMode.HALF_UP).toPlainString()

    fun summary(): JSONObject {
        val result = JSONObject().put("支出天数", days.size)
        if (spending.total.signum() <= 0) return result.put("提示", "没有可供分析的正额支出。")
        val frequent = smallGroups.entries.filter { it.value.days.size >= 3 }
            .sortedWith(compareByDescending<Map.Entry<String, SmallPayments>> { it.value.payments.count }
                .thenByDescending { it.value.payments.total }.thenBy { it.key })
            .take(2).map { (label, group) ->
                JSONObject().put("主类", label).put("天数", group.days.size)
                    .put("笔数", group.payments.count).put("金额", group.payments.total.toPlainString())
            }
        val smallInfo = JSONObject().put("笔数", small.count).put("金额", small.total.toPlainString())
            .put("占支出百分比", percent(small.total))
        if (frequent.isNotEmpty()) smallInfo.put("高频主类", JSONArray(frequent))
            .put("口径", "按主标签所属大类，单笔不超过10元且至少3天有记录，按笔数列前2类。")
        result.put("笔均支出", spending.mean()).put("10元以内", smallInfo)
            .put("最大单笔", JSONObject().put("金额", largest.toPlainString()).put("主类", largestGroup)
                .put("占支出百分比", percent(largest)).put("并列笔数", largestCount)
                .put("去掉一笔后支出", (spending.total - largest).toPlainString()))
        if (days.size < 3) result.put("提示", "仅有${days.size}天支出记录，不足以推断长期习惯。")
        return result
    }

    /** Compare the full groups, not a difference of the truncated category rankings. */
    fun difference(other: AssistantSpendingInsights): JSONObject {
        val result = JSONObject()
        if (spending.total.signum() <= 0 || other.spending.total.signum() <= 0) {
            return result.put("提示", "至少一组缺少正额支出，只能报告账面差额，不能推断增长或下降。")
        }
        val changes = (groups.keys + other.groups.keys).mapNotNull { label ->
            val first = groups[label] ?: ExpenseSum()
            val second = other.groups[label] ?: ExpenseSum()
            val delta = first.total - second.total
            if (delta.signum() == 0 && first.count == second.count) return@mapNotNull null
            delta to JSONObject().put("主类", label).put("支出差额", delta.toPlainString())
                .put("第一组支出", first.total.toPlainString()).put("第二组支出", second.total.toPlainString())
                .put("第一组笔数", first.count).put("第二组笔数", second.count)
                .put("第一组笔均", first.mean()).put("第二组笔均", second.mean())
        }.sortedWith(compareByDescending<Pair<BigDecimal, JSONObject>> { it.first.abs() }
            .thenBy { it.second.getString("主类") })
        result.put("口径", "第一组减第二组，每笔只归入主标签所属大类，按差额绝对值列前4类。")
            .put("支出笔数差", spending.count - other.spending.count)
            .put("主类变化", JSONArray(changes.take(4).map { it.second }))
        if (changes.size > 4) {
            val rest = changes.drop(4).fold(BigDecimal("0.00")) { sum, change -> sum + change.first }
            result.put("其余主类净差额", rest.toPlainString())
        }
        if (spending.count > 1 && other.spending.count > 1) {
            result.put("各去掉最大一笔后支出差额",
                ((spending.total - largest) - (other.spending.total - other.largest)).toPlainString())
        }
        if (days.size < 3 || other.days.size < 3) result.put("提示", "至少一组支出记录不足3天，差额只反映已记账目。")
        return result
    }
}
