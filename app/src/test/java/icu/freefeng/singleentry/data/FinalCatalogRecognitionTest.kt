package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Test

class FinalCatalogRecognitionTest {
    @Test
    fun parcelLockerStorageIsSeparateFromSendingAPackage() {
        listOf("丰巢", "丰巢超时未取费用", "快递柜超时扣费", "快递柜取件超时", "快递柜保管费").forEach { text ->
            assertEquals(text, listOf("multi:misc:快递保管"), classifyMultiExpenseLeaves(text))
            assertEquals(text, "express", EntryClassifier.classifyExpense(text))
        }
        assertEquals(listOf("multi:misc:快递运费"), classifyMultiExpenseLeaves("丰巢寄件运费"))
        assertEquals(listOf("multi:misc:快递运费"), classifyMultiExpenseLeaves("冰箱快递运费"))
    }

    @Test
    fun notebookAliasesAndHandicraftAreRecognizedWithoutConfusingComputerPurchases() {
        val labels = mapOf(
            "本子" to "multi:study:笔记本",
            "A5线圈本" to "multi:study:笔记本",
            "记事本" to "multi:study:笔记本",
            "草稿纸" to "multi:study:草稿本",
            "演算纸" to "multi:study:草稿本",
            "笔记本电脑" to "multi:digital:电脑",
            "笔记本电脑维修" to "multi:digital:数码维修",
            "拼豆" to "multi:entertainment:手工",
            "钻石画" to "multi:entertainment:手工",
            "手工DIY体验" to "multi:entertainment:手工",
            "手工饺子" to "multi:meals:饺子",
            "竹制牙签" to "multi:home_daily:牙签"
        )
        labels.forEach { (text, expected) ->
            assertEquals(text, listOf(expected), classifyMultiExpenseLeaves(text))
        }
        assertEquals("stationery", EntryClassifier.classifyExpense("草稿纸"))
        assertEquals("fun", EntryClassifier.classifyExpense("拼豆"))
        assertEquals("meal", EntryClassifier.classifyExpense("手工饺子"))
    }

    @Test
    fun broadNewLabelsSeparateServiceAndIngredientPurchases() {
        val labels = mapOf(
            "白粥" to "multi:meals:粥",
            "罐装八宝粥" to "multi:groceries:罐头",
            "茉莉花茶" to "multi:drinks:茶",
            "奶茶" to "multi:drinks:奶茶",
            "马铃薯" to "multi:fresh:土豆",
            "红薯脆片" to "multi:groceries:果蔬脆",
            "家用净水机" to "multi:appliances:净水器",
            "血氧仪" to "multi:health:医疗器械",
            "房租押金" to "multi:housing:租房押金",
            "上门保洁" to "multi:housing:家政保洁",
            "房贷利息" to "multi:finance:利息支出",
            "宠物寄养" to "multi:pets:宠物寄养",
            "牙签牛肉" to "multi:meals:其他餐食"
        )
        labels.forEach { (text, expected) ->
            assertEquals(text, listOf(expected), classifyMultiExpenseLeaves(text))
        }
        assertEquals("investment", EntryClassifier.classifyIncome("存款利息"))
    }
}
