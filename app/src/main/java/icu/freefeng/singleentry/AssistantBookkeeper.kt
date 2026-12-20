package icu.freefeng.singleentry

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import icu.freefeng.singleentry.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Main-thread command owner shared by chat and the ledger. Receipts only live for this app session. */
internal class AssistantBookkeeper(
    private val scope: CoroutineScope,
    private val database: LedgerDatabase,
    private val rules: EntryRuleMemory,
    private val settings: AssistantSettingsStore,
    private val currentPreferences: () -> AppPreferences,
    private val updatePreferences: (AppPreferences) -> Unit,
    private val refresh: suspend () -> Unit
) {
    private data class Receipt(
        val title: String,
        val result: AssistantStorageResult? = null,
        val rules: EntryRuleMemory.RuleUndo? = null,
        val budget: AssistantBudgetChange? = null
    )

    private var receipt by mutableStateOf<Receipt?>(null)
    val undoTitle get() = receipt?.title
    var busy by mutableStateOf(false)
        private set
    private val submitted = linkedSetOf<String>()

    fun reset() { receipt = null }

    fun prepare(proposal: AssistantProposal): AssistantProposal {
        if (proposal.operation != AssistantOperation.ADD) return proposal
        val allowMultiple = currentPreferences().multiTagSelectionEnabled
        return proposal.copy(changes = proposal.changes.map { change ->
            val entry = change.after ?: return@map change
            val updated = when (entry.type) {
                EntryType.INCOME -> entry.copy(incomeSource = rules.incomeSource(entry.title) ?: entry.incomeSource)
                EntryType.EXPENSE -> rules.exactExpenseTags(entry.title).takeIf { it.isNotEmpty() }
                    ?.let { entry.withExpenseTags(if (allowMultiple) it else it.take(1)) } ?: entry
                else -> entry
            }
            change.copy(after = updated)
        })
    }

    fun apply(
        proposal: AssistantProposal, selected: List<AssistantChange>, remember: Boolean, confirmed: Boolean,
        onResult: (String, List<LedgerEntry>) -> Unit
    ) {
        if (busy || proposal.requestId in submitted) return
        val permission = settings.operationPermission
        if (permission == AssistantPermission.READ_ONLY || (!confirmed && !proposal.canApplyDirectly(permission))) {
            onResult("当前权限不允许这次操作，账本没有变化。", emptyList())
            return
        }
        if (!proposal.accepts(selected, remember)) {
            onResult("请重新选择需要操作的账目。", emptyList())
            return
        }
        submitted.add(proposal.requestId)
        if (submitted.size > 100) submitted.remove(submitted.first())
        execute(proposal.title, selected, proposal.budget, remember, null, onResult)
    }

    fun undo(onResult: (String, List<LedgerEntry>) -> Unit) {
        val saved = receipt ?: return
        if (busy || settings.operationPermission == AssistantPermission.READ_ONLY) return
        execute(saved.title, emptyList(), saved.budget?.reversed(), false, saved, onResult)
    }

    private fun execute(
        title: String, selected: List<AssistantChange>, budget: AssistantBudgetChange?, remember: Boolean,
        undo: Receipt?, onResult: (String, List<LedgerEntry>) -> Unit
    ) {
        busy = true
        scope.launch {
            var committed = false
            try {
                val prefix = if (undo == null) "已完成" else "已撤销"
                if (budget != null) {
                    val updated = budget.applyTo(currentPreferences())
                    if (updated == null) {
                        onResult("预算已变化，本次没有覆盖。", emptyList())
                    } else {
                        updatePreferences(updated)
                        receipt = if (undo == null) Receipt(title, budget = budget) else null
                        val amount = budget.afterCents?.let { "¥" + java.math.BigDecimal.valueOf(it, 2).toPlainString() } ?: "沿用平均值"
                        onResult("$prefix$title，当前为$amount。", emptyList())
                    }
                    return@launch
                }
                val result = withContext(Dispatchers.IO) {
                    if (undo == null) database.applyAssistantChanges(selected)
                    else database.undoAssistantChanges(checkNotNull(undo.result))
                }
                val applied = result.changes
                if (applied.isEmpty()) {
                    if (undo != null) receipt = null
                    onResult("账目已变化或不再符合条件，没有修改任何记录。", emptyList())
                    return@launch
                }
                committed = true
                if (undo != null) {
                    receipt = null
                    rules.undoAssistantRules(checkNotNull(undo.rules), applied)
                } else {
                    val ruleUndo = rules.applyAssistantRules(applied, remember)
                    receipt = Receipt(title, result, ruleUndo)
                }
                refresh()
                val rows = applied.mapNotNull { it.after }
                val message = buildString {
                    val single = applied.singleOrNull()
                    val old = single?.before
                    val new = single?.after
                    when {
                        undo != null -> append("已撤销「$title」。")
                        applied.all { it.before == null && it.after?.type != EntryType.NOTE } ->
                            append("已记下 ${rows.size} 笔收支。")
                        old != null && new != null && new.type != EntryType.NOTE && old.title != new.title ->
                            append("名称已改为「${new.title}」，金额仍为 ¥${java.math.BigDecimal.valueOf(new.amountCents, 2).toPlainString()}。")
                        old != null && new != null && old.amountCents != new.amountCents ->
                            append("「${new.title}」的金额已改为 ¥${java.math.BigDecimal.valueOf(new.amountCents, 2).toPlainString()}。")
                        else -> append("$prefix「$title」，共 ${applied.size} 笔。")
                    }
                    if (result.skipped > 0) append("另有 ${result.skipped} 笔已变化，已跳过。")
                    if (remember) append("以后同名项目沿用这次的标签。")
                    if (undo == null && rows.isEmpty()) append("可在回收站恢复。")
                }
                onResult(message, rows)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                onResult(if (committed) "写入已完成，刷新失败，请重新打开账本核对。" else "未能完成操作，请重新核对账本。", emptyList())
            } finally {
                busy = false
            }
        }
    }
}
