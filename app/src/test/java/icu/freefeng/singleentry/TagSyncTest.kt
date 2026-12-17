package icu.freefeng.singleentry

import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.classifyMultiExpenseLeaves
import icu.freefeng.singleentry.data.tagRecognitionProposalKey
import org.junit.Assert.assertEquals
import org.junit.Test

class TagSyncTest {
    @Test
    fun `branded snack repairs preserve extras and skip unrelated protected or already fixed rows`() {
        fun expense(id: Long, title: String, vararg tags: String) = LedgerEntry(
            id = id, title = title, amountCents = 499, timestamp = 100L, note = "原始备注",
            category = tags.first(), multiLevelCategory = tags.first(), multiLevelCategories = tags.toList()
        )
        val oldWing = "multi:fresh:鲜鸡翅"
        val newWing = "multi:groceries:鸡翅"
        val newClaw = "multi:groceries:鸡爪"
        val extra = "multi:drinks:咖啡"
        val records = listOf(
            expense(1, "佤味鸡爪", "multi-group:groceries"),
            expense(2, "瓦味鸡爪", "multi:groceries:凤爪"),
            expense(3, "佤味鸡翅尖", oldWing, extra),
            expense(4, "瓦味鸡翅尖", oldWing),
            expense(5, "瓦味鸡翅尖", oldWing),
            expense(6, "佤味鸡翅尖、鲜鸡翅", oldWing),
            expense(7, "瓦味鸡爪", extra),
            expense(8, "佤味鸡翅尖", oldWing).copy(type = EntryType.INCOME),
            expense(9, "泡椒凤爪", "multi:groceries:凤爪"),
            expense(0, "佤味鸡翅尖", oldWing)
        )
        val updated = snackTagRepairUpdates(records, isManual = { it.id == 4L }) { entry, proposed ->
            entry.id == 5L && proposed == listOf(newWing)
        }
        assertEquals(listOf(
            expense(1, "佤味鸡爪", newClaw),
            expense(2, "瓦味鸡爪", newClaw),
            expense(3, "佤味鸡翅尖", newWing, extra)
        ), updated)
        assertEquals(emptyList<LedgerEntry>(), snackTagRepairUpdates(updated, { false }) { _, _ -> false })
    }

    @Test
    fun `empty recognition notices close after two seconds while actionable previews stay open`() {
        for (action in MoreFeatureAction.entries) {
            val empty = MoreFeatureState.Preview(action, emptyList())
            assertEquals(2000L, empty.autoDismissMillis)
            assertEquals(null, empty.copy(notice = "上传失败").autoDismissMillis)
            assertEquals(null, empty.copy(items = listOf(MoreFeaturePreviewItem("1", "盐", "食盐"))).autoDismissMillis)
        }
    }

    @Test
    fun `confirmed leaf names survive conflicting remembered leaves and old groups`() {
        val cases = listOf(
            Triple("年糕淀粉肠", "multi:meals:烤肠", "multi:groceries:淀粉"),
            Triple("淀粉肠", "multi:meals:烤肠", "multi-group:groceries"),
            Triple("泡芙", "multi:drinks:泡芙", "multi:drinks:蛋糕"),
            Triple("洗衣凝珠", "multi:home_daily:洗衣凝珠", "multi:fashion:衣物洗护")
        )
        for ((title, actual, stale) in cases) {
            val item = LedgerEntry(id = 2, title = title, amountCents = 600, category = actual,
                multiLevelCategory = actual, multiLevelCategories = listOf(actual))
            assertEquals(title, listOf(actual), classifyMultiExpenseLeaves(title))
            for (multiple in listOf(false, true)) {
                val updates = buildExpenseTagSyncUpdates(listOf(item), multiple, { false }) { listOf(stale) }
                assertEquals(title, emptyList<LedgerEntry>(), updates)
            }
        }
        assertEquals(listOf("multi:groceries:淀粉"), classifyMultiExpenseLeaves("玉米淀粉").filter { it.endsWith(":淀粉") })
        assertEquals(setOf("multi:meals:烤肠", "multi:groceries:淀粉"), classifyMultiExpenseLeaves("淀粉肠和淀粉").toSet())
    }

    @Test
    fun `rejecting one sync suggestion preserves other entries and allows a new suggestion`() {
        val entry = LedgerEntry(id = 7, title = "小店", amountCents = 800, category = "multi-group:meals")
        val rejected = tagRecognitionProposalKey(entry, listOf("multi:meals:汤面"))
        fun sync(rule: String) = buildExpenseTagSyncUpdates(
            listOf(entry, entry.copy(id = 8)), false, { false },
            isDismissed = { before, tags -> tagRecognitionProposalKey(before, tags) == rejected },
            multiRule = { listOf(rule) }
        ).map { it.id }
        assertEquals(listOf(8L), sync("multi:meals:汤面"))
        assertEquals(listOf(7L, 8L), sync("multi:meals:炒饭"))
    }

    @Test
    fun `multi-level sync copies primary and complete leaf list`() {
        val target = LedgerEntry(
            id = 2,
            title = "同一家店",
            amountCents = 1200,
            type = EntryType.EXPENSE,
            category = "multi-group:meals",
            singleLevelCategory = "meal",
            multiLevelCategory = "multi-group:meals",
            multiLevelCategories = listOf("multi-group:meals")
        )

        val updates = buildExpenseTagSyncUpdates(
            sourceEntries = listOf(target),
            multiTagSelectionEnabled = true,
            isManual = { false },
            multiRule = { listOf("multi:meals:炒饭", "multi:meals:拌面") }
        )

        assertEquals(1, updates.size)
        assertEquals("multi:meals:炒饭", updates.single().category)
        assertEquals("multi:meals:炒饭", updates.single().multiLevelCategory)
        assertEquals(listOf("multi:meals:炒饭", "multi:meals:拌面"), updates.single().multiLevelCategories)
        assertEquals("meal", updates.single().singleLevelCategory)
    }

    @Test
    fun `sync normalizes a legacy target while retaining its original category`() {
        val target = LedgerEntry(
            id = 3,
            title = "重复账目",
            amountCents = 900,
            category = "other",
            multiLevelCategory = "multi-group:groceries",
            multiLevelCategories = listOf("multi-group:groceries")
        )

        val updated = buildExpenseTagSyncUpdates(
            sourceEntries = listOf(target),
            multiTagSelectionEnabled = false,
            isManual = { false },
            multiRule = { listOf("multi:groceries:牛奶", "multi:groceries:大米") }
        ).single()

        assertEquals("multi:drinks:牛奶", updated.category)
        assertEquals("other", updated.singleLevelCategory)
        assertEquals("multi:drinks:牛奶", updated.multiLevelCategory)
        assertEquals(listOf("multi:drinks:牛奶"), updated.multiLevelCategories)
    }

    @Test
    fun `manual targets are never overwritten`() {
        val target = LedgerEntry(id = 4, title = "手动账目", amountCents = 500, category = "meal")
        val updates = buildExpenseTagSyncUpdates(
            sourceEntries = listOf(target),
            multiTagSelectionEnabled = false,
            isManual = { true },
            multiRule = { listOf("multi-group:drinks") }
        )
        assertEquals(emptyList<LedgerEntry>(), updates)
    }

    @Test
    fun `a remembered parent group does not replace precise saved tags`() {
        val reported = listOf(
            Triple("火腿肠", "multi:groceries:火腿肠", "multi-group:groceries"),
            Triple("洗洁精", "multi:home_daily:洗洁精", "multi-group:home_daily"),
            Triple("钢化膜", "multi:digital:手机膜", "multi-group:digital"),
            Triple("帆布包", "multi:fashion:帆布包", "multi-group:groceries"),
            Triple("垃圾袋", "multi:home_daily:垃圾袋", "multi-group:groceries"),
            Triple("青桔", "multi:travel:共享电车", "multi-group:travel"),
            Triple("詹记", "multi:drinks:蛋糕", "multi-group:groceries"),
            Triple("聚惠时光特价超市（饮料）", "multi:drinks:瓶装饮料", "multi-group:groceries")
        )
        val entries = reported.mapIndexed { index, (title, leaf, _) ->
            val tags = listOf(leaf, "multi:drinks:咖啡")
            LedgerEntry(
                id = index + 1L, title = title, amountCents = 100, category = leaf,
                multiLevelCategory = leaf, multiLevelCategories = tags
            )
        }
        val groupByTitle = reported.associate { (title, _, group) -> title to group }

        for (multi in listOf(false, true)) {
            val updates = buildExpenseTagSyncUpdates(entries, multi, { false }) {
                listOf(groupByTitle.getValue(it))
            }
            assertEquals(emptyList<LedgerEntry>(), updates)
        }
    }

    @Test
    fun `a parent rule can use the title to recover a concrete tag`() {
        val group = "multi-group:groceries"
        val entry = LedgerEntry(
            id = 1, title = "火腿肠", amountCents = 100, category = group,
            multiLevelCategory = group, multiLevelCategories = listOf(group)
        )

        val update = buildExpenseTagSyncUpdates(listOf(entry), false, { false }) { listOf(group) }.single()

        assertEquals("multi:groceries:火腿肠", update.category)
        assertEquals(listOf(update.category), update.multiLevelCategories)
    }

    @Test
    fun `new and recognized entries share the same protection against coarse rules`() {
        val fruit = LedgerEntry(title = "海南莲雾", amountCents = 1800)
        assertEquals(
            listOf("multi:fresh:莲雾"),
            resolveExpenseRule(fruit, listOf("multi-group:fresh"), allowMultiple = false)
        )
        val saved = listOf("multi:digital:手机膜", "multi:home_daily:洗洁精")
        val entry = LedgerEntry(
            id = 42, title = "钢化膜", amountCents = 100, category = saved.first(),
            multiLevelCategory = saved.first(), multiLevelCategories = saved
        )
        assertEquals(saved, resolveExpenseRule(entry, listOf("multi-group:digital"), allowMultiple = false))
        assertEquals(saved, resolveExpenseRule(entry, listOf("multi-group:groceries"), allowMultiple = true))
    }

    @Test
    fun `an explicit leaf correction updates the primary without erasing saved extras in single selection mode`() {
        val previous = "multi:meals:其他餐食"
        val extra = "multi:drinks:咖啡"
        val entry = LedgerEntry(
            id = 1, title = "鸡蛋拉面", amountCents = 100, category = previous,
            multiLevelCategory = previous, multiLevelCategories = listOf(previous, extra)
        )

        val update = buildExpenseTagSyncUpdates(listOf(entry), false, { false }) {
            listOf("multi:meals:汤面", "multi:fresh:鸡蛋")
        }.single()

        assertEquals("multi:meals:汤面", update.category)
        assertEquals(listOf(update.category, extra), update.multiLevelCategories)
    }

    @Test
    fun `a noodle bowl matches tableware and keeps separately mentioned instant noodles`() {
        val previous = "multi:groceries:方便面"
        val entry = LedgerEntry(
            id = 1, title = "泡面碗", amountCents = 100, category = previous,
            multiLevelCategory = previous, multiLevelCategories = listOf(previous)
        )

        val update = buildExpenseTagSyncUpdates(listOf(entry), false, { false }) {
            listOf("multi-group:home_daily")
        }.single()

        assertEquals("multi:home_daily:餐具", update.category)
        assertEquals(listOf(update.category), classifyMultiExpenseLeaves("泡面碗"))
        assertEquals(setOf(update.category, previous), classifyMultiExpenseLeaves("泡面碗和泡面").toSet())
    }
}
