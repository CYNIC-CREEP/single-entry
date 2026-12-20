package icu.freefeng.singleentry.data

import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantTagCommandsTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val now = Instant.parse("2026-12-17T06:00:00Z").toEpochMilli()
    private val yesterday = now - 86_400_000L
    private val coffee = "multi:drinks:咖啡"
    private val tea = "multi:drinks:奶茶"
    private val bun = "multi:meals:包子"
    private val breakfast = "multi-group:meals"
    private val latte = LedgerEntry(
        id = 1, title = "拿铁", amountCents = 1299, timestamp = yesterday,
        placeId = 15, placeName = "街角小店", note = "少糖"
    ).withExpenseTags(listOf(tea, bun))

    private fun command(
        text: String,
        rows: List<LedgerEntry> = listOf(latte),
        recent: List<LedgerEntry> = emptyList(),
        preferences: AppPreferences = AppPreferences()
    ) = requireNotNull(assistantTagCommand(text, rows, recent, preferences, now, zone)) { text }

    @Test fun questionsNegationsAndEditsOfOtherFieldsDoNotBecomeTagRequests() {
        listOf(
            "昨天的拿铁应该改成咖啡吗", "把昨天的拿铁标签改成咖啡？", "不要把昨天的拿铁标签改成咖啡",
            "先别改标签", "我已经把拿铁改成了咖啡", "帮我写反馈：把拿铁改成咖啡标签",
            "把昨天的拿铁金额改成12元", "把昨天的拿铁备注改成咖啡", "本月奶茶花了多少"
        ).forEach { text ->
            assertNull(text, assistantTagCommand(text, listOf(latte), listOf(latte), AppPreferences(), now, zone))
        }
    }

    @Test fun humanSnackRequestUsesTheActualProductAndNeverThePetSnackLeaf() {
        val chicken = latte.copy(title = "鸡爪")
        val plan = command("把昨天的鸡爪改成零食", listOf(chicken, chicken.copy(id = 2, timestamp = now)))
        assertEquals(chicken.withExpenseTags(listOf("multi:groceries:鸡爪", bun)), plan.changes.single().after)
        assertFalse(plan.canApplyDirectly(AssistantPermission.DIRECT))
        assertFalse(command("把昨天的拿铁改成零食").actionable)
    }

    @Test fun exactSingleTitleSupportsDirectPermissionButAmbiguityRequiresChoosingOne() {
        val text = "把昨天的拿铁标签改成咖啡"
        val plan = command(text)
        assertEquals(AssistantOperation.TAG, plan.operation)
        assertEquals(AssistantChange(latte, latte.withExpenseTags(listOf(coffee, bun))), plan.changes.single())
        assertTrue(plan.canApplyDirectly(AssistantPermission.DIRECT))
        assertFalse(plan.canApplyDirectly(AssistantPermission.CONFIRM))
        assertFalse(plan.canApplyDirectly(AssistantPermission.READ_ONLY))
        val withRule = command("$text，以后也这样记")
        assertTrue(withRule.allowRule && withRule.requestRule)
        assertFalse(withRule.canApplyDirectly(AssistantPermission.DIRECT))
        val repeated = command(text, listOf(latte, latte.copy(id = 2, amountCents = 998L)))
        assertTrue(repeated.chooseOne)
        assertFalse(repeated.canApplyDirectly(AssistantPermission.DIRECT))
        assertFalse(repeated.accepts(repeated.changes, false))
        assertTrue(repeated.accepts(repeated.changes.take(1), false))
        val hidden = AppPreferences(hiddenMultiExpenseItems = setOf(coffee))
        assertFalse(assistantTagCommand(text, listOf(latte), emptyList(), hidden, now, zone)?.actionable == true)
    }

    @Test fun monthBatchKeepsAmountsOtherLabelsAndDateBoundaries() {
        val first = latte.copy(title = "奶茶", timestamp = Instant.parse("2026-11-30T16:00:00Z").toEpochMilli())
        val second = first.copy(id = 2, title = "珍珠奶茶", amountCents = 500, timestamp = now)
        val rows = listOf(first, second, first.copy(id = 3, timestamp = first.timestamp - 1),
            second.copy(id = 4, timestamp = now + 1), second.copy(id = 5, type = EntryType.NOTE),
            second.copy(id = 6, type = EntryType.INCOME), latte.copy(id = 7))
        val plan = command("把这个月的奶茶全部归入饮品", rows)
        assertFalse(plan.chooseOne)
        assertFalse(plan.canApplyDirectly(AssistantPermission.DIRECT))
        val expected = listOf(first, second).map { it.withExpenseTags(listOf("multi-group:drinks", bun)) }
        assertEquals(expected, plan.changes.map { it.after })
        assertEquals(1799L, plan.changes.sumOf { it.after!!.amountCents })
    }

    @Test fun originalCategoryMatchesSecondaryTagsWithoutOverwritingThePrimary() {
        val secondary = latte.copy(id = 2, title = "组合").withExpenseTags(listOf(bun, tea))
        val titleOnly = latte.copy(id = 3, title = "奶茶").withExpenseTags(listOf(bun))
        val plan = command("把原分类为奶茶的账目全部改成咖啡", listOf(latte, secondary, titleOnly))
        assertEquals(listOf(
            latte.withExpenseTags(listOf(coffee, bun)),
            secondary.withExpenseTags(listOf(bun, coffee))
        ), plan.changes.map { it.after })
        val byParent = command("把原分类为饮品的账目全部改成咖啡", listOf(latte, secondary, titleOnly))
        assertEquals(plan.changes, byParent.changes)
        assertFalse(plan.canApplyDirectly(AssistantPermission.DIRECT))
    }

    @Test fun appendAndRemoveOnlyAffectTheReferencedRowAndNeverRemoveTheLastTag() {
        val text = "给这笔消费再加一个早餐标签"
        val rows = listOf(latte, latte.copy(id = 2))
        assertFalse(command(text, rows).actionable)
        val plan = command(text, rows, listOf(latte))
        val appended = latte.withExpenseTags(listOf(tea, bun, breakfast))
        assertEquals(appended, plan.changes.single().after)
        assertFalse(plan.canApplyDirectly(AssistantPermission.DIRECT))
        assertFalse(command(text, rows, listOf(latte), AppPreferences(multiTagSelectionEnabled = false)).actionable)
        assertFalse(command(text, listOf(appended), listOf(appended)).actionable)
        val remove = "给这笔消费去掉早餐标签"
        assertEquals(latte, command(remove, listOf(appended), listOf(appended)).changes.single().after)
        val only = latte.withExpenseTags(listOf(breakfast))
        assertFalse(command(remove, listOf(only), listOf(only)).actionable)
    }

    @Test fun explicitRuleRequestUsesOnlyRecentRowsAndRejectsConflictingSameTitleRules() {
        val text = "把这些全部改成奶茶，以后也这样记"
        val first = latte.withExpenseTags(listOf(coffee))
        val second = first.copy(id = 2, title = "果茶")
        val rows = listOf(first, second, first.copy(id = 3))
        val plan = command(text, rows, listOf(first, second, first))
        assertEquals(setOf(1L, 2L), plan.changes.map { it.before!!.id }.toSet())
        assertEquals(2, plan.changes.size)
        assertTrue(plan.requestRule && plan.allowRule)
        assertFalse(plan.canApplyDirectly(AssistantPermission.DIRECT))
        assertFalse(command(text, rows).actionable)
        val differentExtras = first.copy(id = 2).withExpenseTags(listOf(coffee, bun))
        val sameNames = listOf(first, differentExtras)
        val conflict = command(text, sameNames, sameNames)
        assertFalse(conflict.requestRule || conflict.allowRule)
        assertTrue(conflict.accepts(conflict.changes, false))
        assertFalse(conflict.accepts(conflict.changes, true))
    }
}
