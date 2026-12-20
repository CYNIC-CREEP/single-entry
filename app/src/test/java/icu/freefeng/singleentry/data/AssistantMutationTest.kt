package icu.freefeng.singleentry.data

import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantMutationTest {
    private val row = LedgerEntry(id = 8L, title = "拿铁", amountCents = 1200L, timestamp = 1000L)
        .withExpenseTags(listOf("multi:drinks:奶茶"))
    private val updated = row.withExpenseTags(listOf("multi:drinks:咖啡"))
    private val change = AssistantChange(row, updated)
    private val proposal = AssistantProposal(
        "把拿铁标签改成咖啡", AssistantOperation.TAG, "更改分类", listOf(change), direct = true
    )
    private val month = YearMonth.of(2026, 12)
    private val budget = AssistantBudgetChange(month, income = false, beforeCents = null, afterCents = 0L)

    @Test fun directModeIsLimitedToSingleUnambiguousTagOnlyChanges() {
        val direct = AssistantPermission.DIRECT
        assertTrue(proposal.canApplyDirectly(direct))
        assertFalse(proposal.canApplyDirectly(AssistantPermission.CONFIRM))
        assertFalse(proposal.canApplyDirectly(AssistantPermission.READ_ONLY))
        AssistantOperation.entries.filterNot { it == AssistantOperation.TAG }.forEach {
            assertFalse(proposal.copy(operation = it).canApplyDirectly(direct))
        }
        listOf(
            proposal.copy(direct = false), proposal.copy(chooseOne = true), proposal.copy(budget = budget),
            proposal.copy(allowRule = true, requestRule = true),
            proposal.copy(changes = emptyList()), proposal.copy(changes = listOf(change, change))
        ).forEach { assertFalse(it.canApplyDirectly(direct)) }
        listOf(
            AssistantChange(null, updated.copy(id = 0)), AssistantChange(row, null), AssistantChange(row, row),
            AssistantChange(row, updated.copy(amountCents = 1)), AssistantChange(row, updated.copy(note = "新备注")),
            AssistantChange(row, updated.copy(id = 9)), AssistantChange(row, updated.copy(placeName = "新地点"))
        ).forEach { assertFalse(proposal.copy(changes = listOf(it)).canApplyDirectly(direct)) }
    }

    @Test fun incomeSourceCanChangeDirectlyButNeitherTheAmountNorDailyNotesCan() {
        val income = LedgerEntry(id = 9L, title = "工资", type = EntryType.INCOME,
            amountCents = 200_000L, category = "income", incomeSource = "other")
        val salary = income.copy(incomeSource = "salary")
        fun direct(before: LedgerEntry, after: LedgerEntry) =
            proposal.copy(changes = listOf(AssistantChange(before, after))).canApplyDirectly(AssistantPermission.DIRECT)
        assertTrue(direct(income, salary))
        assertFalse(direct(income, salary.copy(amountCents = 1L)))
        val note = LedgerEntry(id = 10L, title = "今天", type = EntryType.NOTE, amountCents = 0, category = "note")
        assertFalse(direct(note, note.copy(title = "新备注")))
    }

    @Test fun selectedRowsAndRulesMustBelongToTheSameProposal() {
        val other = AssistantChange(row.copy(id = 9), updated.copy(id = 9))
        val batch = proposal.copy(changes = listOf(change, other), allowRule = true)
        assertTrue(batch.accepts(listOf(other), true))
        assertTrue(batch.accepts(listOf(other, change), false))
        assertFalse(batch.accepts(emptyList(), false))
        assertFalse(batch.accepts(listOf(change, change), false))
        assertFalse(batch.accepts(listOf(change.copy(after = updated.copy(title = "替换"))), false))
        assertFalse(proposal.accepts(listOf(change), true))
        assertFalse(batch.copy(chooseOne = true).accepts(batch.changes, false))
        assertTrue(batch.copy(chooseOne = true).accepts(listOf(change), false))
        val add = AssistantChange(null, row.copy(id = 0))
        val twice = AssistantProposal("记两笔", AssistantOperation.ADD, "新增", listOf(add, add))
        assertTrue(twice.accepts(listOf(add, add), false))
        assertFalse(twice.accepts(listOf(add, add, add), false))
    }

    @Test fun budgetSelectionNeverIncludesLedgerRowsAndRequiresConfirmation() {
        val plan = AssistantProposal("本月预算设为零", AssistantOperation.BUDGET, "调整预算", budget = budget)
        assertTrue(plan.actionable)
        assertTrue(plan.accepts(emptyList(), false))
        assertFalse(plan.accepts(emptyList(), true))
        assertFalse(plan.accepts(listOf(change), false))
        assertFalse(plan.copy(operation = AssistantOperation.TAG).accepts(emptyList(), false))
        assertFalse(plan.copy(changes = listOf(change)).accepts(emptyList(), false))
        assertFalse(plan.copy(direct = true).canApplyDirectly(AssistantPermission.DIRECT))
        assertFalse(plan.copy(budget = null).actionable)
    }

    @Test fun explicitZeroAndInheritedBudgetRemainDistinctAndUndoRejectsLaterEdits() {
        val original = AppPreferences(monthlyBudget = 2500.0,
            monthlyBudgetByMonth = mapOf("2026-11" to 1000.0), monthlyIncomeTargetByMonth = mapOf("2026-12" to 3500.0))
        val zero = requireNotNull(budget.applyTo(original))
        assertEquals(original.copy(monthlyBudgetByMonth = mapOf("2026-11" to 1000.0, "2026-12" to 0.0)), zero)
        assertEquals(MonthlyBudgetValues(0.0, 3500.0), zero.budgetForMonth(month))
        assertNull(budget.applyTo(zero))
        assertEquals(original, budget.reversed().applyTo(zero))
        val later = zero.copy(monthlyBudgetByMonth = mapOf("2026-12" to 123.45))
        assertNull(budget.reversed().applyTo(later))
        assertEquals(2500.0, original.budgetForMonth(month).expenseBudget, 0.0)
    }

    @Test fun incomeChangesKeepCentPrecisionAndDoNotTouchExpenseOrMonthlyOverrides() {
        val original = AppPreferences(monthlyBudget = 321.0, monthlyIncomeTarget = 0.29,
            monthlyIncomeTargetByMonth = mapOf("2026-12" to 900.0))
        val average = AssistantBudgetChange(null, true, 29L, 120_029L)
        val changed = requireNotNull(average.applyTo(original))
        assertEquals(original.copy(monthlyIncomeTarget = 1200.29), changed)
        assertEquals(original, average.reversed().applyTo(changed))
        assertNull(average.copy(afterCents = null).applyTo(original))
        assertNull(average.copy(afterCents = -1L).applyTo(original))
        assertNull(average.copy(afterCents = 29L).applyTo(original))
        val inherit = AssistantBudgetChange(month, true, 90_000L, null)
        val inherited = requireNotNull(inherit.applyTo(changed))
        assertEquals(MonthlyBudgetValues(321.0, 1200.29), inherited.budgetForMonth(month))
        assertEquals(changed, inherit.reversed().applyTo(inherited))
    }
}
