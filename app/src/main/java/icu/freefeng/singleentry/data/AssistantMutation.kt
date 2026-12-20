package icu.freefeng.singleentry.data

import java.time.YearMonth
import java.util.UUID

internal enum class AssistantPermission { READ_ONLY, CONFIRM, DIRECT }
internal enum class AssistantOperation { TAG, ADD, EDIT, DELETE, BUDGET, NOTE, PLACE }

internal data class AssistantChange(val before: LedgerEntry?, val after: LedgerEntry?)

/** Null month is the default. Null monthly value means the month inherits that default. */
internal data class AssistantBudgetChange(
    val month: YearMonth?,
    val income: Boolean,
    val beforeCents: Long?,
    val afterCents: Long?,
) {
    fun reversed() = copy(beforeCents = afterCents, afterCents = beforeCents)

    fun applyTo(current: AppPreferences): AppPreferences? {
        val defaults = if (income) current.monthlyIncomeTarget else current.monthlyBudget
        val map = if (income) current.monthlyIncomeTargetByMonth else current.monthlyBudgetByMonth
        val existing = if (month == null) defaults else map[month.toString()]
        if (existing?.toBudgetCents() != beforeCents || beforeCents == afterCents) return null
        val amount = afterCents?.let { it / 100.0 }
        if (amount != null && (amount < 0.0 || amount.toBudgetCents() != afterCents)) return null
        if (month == null) {
            if (amount == null) return null
            return if (income) current.copy(monthlyIncomeTarget = amount) else current.copy(monthlyBudget = amount)
        }
        val updated = if (amount == null) map - month.toString() else map + (month.toString() to amount)
        return if (income) current.copy(monthlyIncomeTargetByMonth = updated) else current.copy(monthlyBudgetByMonth = updated)
    }
}

/** A transient preview. Never persisted as a callable action in chat history. */
internal data class AssistantProposal(
    val question: String,
    val operation: AssistantOperation,
    val title: String,
    val changes: List<AssistantChange> = emptyList(),
    val budget: AssistantBudgetChange? = null,
    val chooseOne: Boolean = false,
    val message: String? = null,
    val direct: Boolean = false,
    val allowRule: Boolean = false,
    val requestRule: Boolean = false,
    val requestId: String = UUID.randomUUID().toString()
) {
    val actionable get() = changes.isNotEmpty() || budget != null

    fun canApplyDirectly(permission: AssistantPermission): Boolean {
        if (permission != AssistantPermission.DIRECT || !direct || operation != AssistantOperation.TAG ||
            chooseOne || requestRule || budget != null) return false
        val change = changes.singleOrNull() ?: return false
        val original = change.before ?: return false
        val updated = change.after ?: return false
        if (original.id <= 0 || original == updated) return false
        return when (original.type) {
            EntryType.EXPENSE -> original.withExpenseTags(updated.multiLevelCategories) == updated
            EntryType.INCOME -> original.copy(incomeSource = updated.incomeSource) == updated
            EntryType.NOTE -> false
        }
    }

    fun accepts(selected: List<AssistantChange>, rememberRule: Boolean): Boolean {
        if (!actionable || (rememberRule && !allowRule)) return false
        if (budget != null) return operation == AssistantOperation.BUDGET && changes.isEmpty() && selected.isEmpty()
        if (selected.isEmpty() || (chooseOne && selected.size != 1)) return false
        // Preserve multiplicity for two identical new entries, without accepting extra UI rows.
        val counts = changes.groupingBy { it }.eachCount().toMutableMap()
        return selected.all { change ->
            val remaining = counts.getOrDefault(change, 0)
            counts[change] = remaining - 1
            remaining > 0
        }
    }
}
