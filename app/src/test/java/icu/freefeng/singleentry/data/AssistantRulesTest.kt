package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantRulesTest {
    private val coffee = "multi:drinks:咖啡"
    private val tea = "multi:drinks:奶茶"
    private val meals = "multi-group:meals"
    private val exact = mutableMapOf<String, String>()
    private val learned = mutableMapOf<String, String>()
    private val legacy = mutableMapOf<String, String>()
    private val income = mutableMapOf<String, String>()
    private val rules = AssistantRules(exact, learned, legacy, income)

    @Test fun sameTitleCanHaveIndependentExpenseAndIncomeRulesAndSearchUsesFriendlyLabels() {
        assertTrue(rules.save(null, EntryType.EXPENSE, "  Coffee   Club  ", listOf(coffee, meals, coffee)))
        assertFalse(rules.save(null, EntryType.EXPENSE, "COFFEE club", listOf(tea)))
        assertTrue(rules.save(null, EntryType.INCOME, "coffee club", listOf("refund")))
        val all = rules.all()
        assertEquals(2, all.size)
        assertTrue(all.all { it.matches("  COFFEE\tclub ") && !it.learned })
        val expense = all.single { it.matches("咖啡") }
        assertTrue(expense.matches("饮品甜品"))
        assertTrue(expense.matches("正餐主食"))
        assertEquals(listOf(coffee, meals), expense.tags)
        assertEquals(listOf(coffee, meals), expenseRuleTags(exact["coffee club"]))
        assertEquals("refund", all.single { it.matches("退款") }.tags.single())
        assertTrue(rules.remove(expense))
        assertEquals(EntryType.INCOME, rules.all().single().type)
    }

    @Test fun explicitRuleShadowsOlderLayersAndDeletingItDoesNotReviveThem() {
        legacy["拿铁"] = "meal"
        learned["拿铁"] = tea
        exact["拿铁"] = coffee
        income["拿铁"] = "salary"
        val expense = rules.all().single { it.type == EntryType.EXPENSE }
        assertEquals(listOf(coffee), expense.tags)
        assertFalse(expense.learned)
        assertTrue(rules.remove(expense))
        assertTrue(exact.isEmpty() && learned.isEmpty() && legacy.isEmpty())
        assertEquals("salary", income["拿铁"])
        assertEquals(1, AssistantRules(exact, learned, legacy, income).all().size)
    }

    @Test fun historicalAliasesRemainReadableAndSavingALearnedRuleMakesItExplicit() {
        legacy["早饭"] = "meal"
        learned["出差"] = "multi:travel:高铁票"
        income["家教费"] = "part_time"
        val all = rules.all()
        assertEquals(listOf(meals), all.single { it.title == "早饭" }.tags)
        assertEquals("salary", all.single { it.title == "家教费" }.tags.single())
        val old = all.single { it.title == "出差" }
        assertTrue(old.learned)
        assertEquals(listOf("multi:travel:高铁"), old.tags)
        assertTrue(rules.save(old, old.type, old.title, old.tags))
        assertEquals("multi:travel:高铁", exact[old.title])
        assertFalse(rules.all().single { it.title == old.title }.learned)
    }

    @Test fun invalidSelectionsCannotReplaceAnExistingRuleOrIntroduceAnUnknownTag() {
        assertFalse(rules.save(null, EntryType.NOTE, "每日备注", listOf(coffee)))
        assertFalse(rules.save(null, EntryType.EXPENSE, "  ", listOf(coffee)))
        assertFalse(rules.save(null, EntryType.EXPENSE, "拿铁", emptyList()))
        assertFalse(rules.save(null, EntryType.EXPENSE, "拿铁", listOf("multi:drinks:不存在")))
        assertFalse(rules.save(null, EntryType.INCOME, "工资", listOf("salary", "refund")))
        assertFalse(rules.save(null, EntryType.INCOME, "工资", listOf(coffee)))
        assertTrue(rules.all().isEmpty())
        assertTrue(rules.save(null, EntryType.EXPENSE, "拿铁", listOf(coffee)))
        val original = rules.all().single()
        assertFalse(rules.save(original, EntryType.EXPENSE, "早餐", listOf("salary")))
        assertFalse(rules.save(original, EntryType.INCOME, "拿铁", listOf("salary")))
        assertEquals(original, rules.all().single())
    }

    @Test fun renameChecksForConflictsBeforeRemovingTheOriginalAndRejectsAStaleEditor() {
        learned["早饭"] = meals
        exact["奶茶"] = tea
        val old = rules.all().single { it.title == "早饭" }
        assertFalse(rules.save(old, old.type, " 奶茶 ", listOf(coffee)))
        assertEquals(meals, learned["早饭"])
        assertEquals(tea, exact["奶茶"])
        assertTrue(rules.save(old, old.type, "早咖啡", listOf(coffee)))
        assertTrue(learned.isEmpty())
        assertEquals(coffee, exact["早咖啡"])
        assertFalse(rules.save(old, old.type, old.title, listOf(meals)))
        assertFalse(rules.remove(old))
    }

    @Test fun laterEditsEvenBackToTheSameValueInvalidateOnlyThatRulesUndo() {
        exact["拿铁"] = coffee
        val key = EntryType.EXPENSE to "拿铁"
        val version = rules.changed(key)
        val original = rules.all().single()
        assertTrue(rules.save(null, EntryType.INCOME, "拿铁", listOf("refund")))
        assertTrue(rules.unchanged(key, version))
        assertTrue(rules.remove(original))
        assertTrue(rules.save(null, EntryType.EXPENSE, "拿铁", listOf(coffee)))
        assertFalse(rules.unchanged(key, version))
        assertFalse(rules.remove(original))
        assertFalse(rules.save(original, EntryType.EXPENSE, "拿铁", listOf(tea)))
        assertEquals(coffee, exact["拿铁"])
    }
}
