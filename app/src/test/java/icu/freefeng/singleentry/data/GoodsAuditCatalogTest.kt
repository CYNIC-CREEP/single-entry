package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Test

class GoodsAuditCatalogTest {
    @Test
    fun auditedGoodsRecognizeTheirLabelsAndCommonNames() {
        val cases = mapOf(
            "凯撒轻食沙拉" to "meals:轻食沙拉",
            "早餐三文治" to "meals:三明治",
            "葡萄酒一瓶" to "drinks:酒饮",
            "高筋小麦粉" to "groceries:面粉",
            "杂粮米" to "groceries:杂粮",
            "买猪肋骨" to "fresh:排骨",
            "冰鲜琵琶腿" to "fresh:鲜鸡腿",
            "婴儿拉拉裤" to "home_daily:纸尿裤",
            "废纸篓" to "home_daily:垃圾桶",
            "牙线棒" to "home_daily:牙线",
            "衣物洗涤粉" to "home_daily:洗衣粉",
            "折叠椅" to "appliances:椅子",
            "台式洗碟机" to "appliances:洗碗机",
            "防晒霜" to "fashion:防晒",
            "自助洗衣" to "fashion:衣物洗护",
            "便携标签机" to "digital:打印机",
            "手机充电头" to "digital:充电器"
        )
        cases.forEach { (text, expected) ->
            assertEquals(text, "multi:$expected", classifyMultiExpense(text))
        }
    }

    @Test
    fun rawPoultryAndCookedDishesReceiveDifferentTags() {
        val cases = mapOf(
            "买生鸡翅" to listOf("multi:fresh:鲜鸡翅"),
            "冷冻奥尔良鸡翅" to listOf("multi:fresh:鲜鸡翅"),
            "刚点的炸鸡翅" to listOf("multi:meals:炸鸡"),
            "炭烤鸡翅" to listOf("multi:meals:烧烤"),
            "炸鸡翅、冷冻鸡翅" to listOf("multi:meals:炸鸡", "multi:fresh:鲜鸡翅")
        )
        cases.forEach { (text, expected) ->
            assertEquals(text, expected.toSet(), classifyMultiExpenseLeaves(text).toSet())
        }
        assertEquals("fruit", EntryClassifier.classifyExpense("冷冻奥尔良鸡翅"))
        assertEquals("meal", EntryClassifier.classifyExpense("现做炸鸡翅"))
    }

    @Test
    fun suppliesAndSpecificIngredientsDoNotGetTheEquipmentOrGeneralLabel() {
        assertEquals(listOf("multi:digital:墨盒"), classifyMultiExpenseLeaves("打印机墨盒"))
        assertEquals("consumables", EntryClassifier.classifyExpense("打印机硒鼓"))
        assertEquals(listOf("multi:home_daily:坐垫"), classifyMultiExpenseLeaves("椅子坐垫"))
        assertEquals(listOf("multi:digital:充电器"), classifyMultiExpenseLeaves("手机充电头"))
        assertEquals(listOf("multi:groceries:其他调料"), classifyMultiExpenseLeaves("凯撒沙拉酱"))
        assertEquals(listOf("multi:groceries:低筋粉"), classifyMultiExpenseLeaves("低筋面粉"))
        assertEquals(listOf("multi:groceries:料酒"), classifyMultiExpenseLeaves("葱姜料酒"))
    }
}
