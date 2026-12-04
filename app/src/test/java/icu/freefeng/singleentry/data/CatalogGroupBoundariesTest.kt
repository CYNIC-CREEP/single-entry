package icu.freefeng.singleentry.data

import org.junit.Assert.*
import org.junit.Test

class CatalogGroupBoundariesTest {
    @Test
    fun readyToDrinkItemsAndIceCreamShareTheDrinkGroup() {
        val examples = mapOf(
            "东方树叶乌龙茶" to "瓶装饮料",
            "整箱纯牛奶" to "牛奶",
            "豆奶" to "豆奶",
            "乳饮料" to "乳饮料",
            "雪花啤酒" to "啤酒",
            "超市买冰淇淋" to "冰淇淋"
        )
        examples.forEach { (text, label) ->
            assertEquals(text, listOf("multi:drinks:$label"), classifyMultiExpenseLeaves(text))
        }
        assertEquals(listOf("multi:groceries:芝士"), classifyMultiExpenseLeaves("芝士片"))
        assertEquals(listOf("multi:groceries:料酒"), classifyMultiExpenseLeaves("葱姜料酒"))
        assertEquals("drink", EntryClassifier.classifyExpense("一箱牛奶"))
        assertEquals("drink", EntryClassifier.classifyExpense("雪糕"))
    }

    @Test
    fun householdConsumablesAndQualifiedDuplicatesDoNotGetTwoUnrelatedTags() {
        val examples = mapOf(
            "抽纸" to "home_daily:纸巾",
            "纸巾盒" to "home_daily:抽纸盒",
            "湿厕纸" to "home_daily:湿厕纸",
            "垃圾袋" to "home_daily:垃圾袋",
            "厨房洗洁精" to "home_daily:洗洁精",
            "洗面奶" to "fashion:洗面奶",
            "羊毛手套" to "fashion:手套",
            "洗碗手套" to "home_daily:手套",
            "标签纸" to "study:标签纸",
            "热敏标签纸" to "digital:标签纸",
            "猫咪罐头" to "pets:罐头",
            "黄桃罐头" to "groceries:罐头",
            "宠物疫苗" to "pets:疫苗",
            "流感疫苗" to "health:疫苗",
            "狗狗体检" to "pets:体检",
            "体检" to "health:体检",
            "砂锅米粉" to "meals:米粉",
            "袋装米粉" to "groceries:米粉"
        )
        examples.forEach { (text, label) ->
            assertEquals(text, listOf("multi:$label"), classifyMultiExpenseLeaves(text))
        }
        assertEquals("multi-group:groceries", classifyMultiExpense("零食"))
        assertEquals(listOf("multi:pets:零食"), classifyMultiExpenseLeaves("宠物零食"))
        assertEquals(
            setOf("multi:health:体检", "multi:pets:体检"),
            classifyMultiExpenseLeaves("狗狗体检、公司入职体检").toSet()
        )
    }

    @Test
    fun oldRowsAndPreferenceIdsResolveToTheNewGroupsAndNames() {
        val oldPrimary = "multi:groceries:饮料"
        val migrated = LedgerEntry(
            title = "旧账", amountCents = 1200, category = oldPrimary, multiLevelCategory = oldPrimary,
            multiLevelCategories = listOf(oldPrimary, "multi:misc:快递保管费", "multi:groceries:纯牛奶", "multi:drinks:牛奶")
        ).withCurrentMultiExpenseCategories()
        assertEquals(1200L, migrated.amountCents)
        assertEquals("multi:drinks:瓶装饮料", migrated.category)
        assertEquals(migrated.category, migrated.multiLevelCategory)
        assertEquals(listOf("multi:drinks:瓶装饮料", "multi:misc:快递保管", "multi:drinks:牛奶"), migrated.multiLevelCategories)
        assertEquals("home_daily", multiExpenseItemOf("multi:groceries:保鲜")?.groupId)
        assertEquals("fashion", multiExpenseItemOf("multi:home_daily:洗面奶")?.groupId)
        assertEquals("multi:drinks:冰淇淋", multiExpenseItemOf("multi:groceries:冰淇淋")?.id)
        assertEquals(listOf("multi:misc:快递保管"), classifyMultiExpenseLeaves("丰巢快递保管费"))
        assertEquals(listOf("multi:misc:快递运费"), classifyMultiExpenseLeaves("丰巢寄件运费"))
        assertEquals(18, defaultMultiExpenseGroups.size)
        assertEquals(746, allMultiExpenseItems.size)
        assertTrue(allMultiExpenseItems.none { it.id == oldPrimary })
    }
}
