package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Test

class FreshProduceRecognitionTest {
    @Test
    fun potatoesAndOtherNewProduceUseTheirOwnLabels() {
        val samples = mapOf(
            "土豆" to "土豆",
            "买了两斤马铃薯" to "土豆",
            "洋芋" to "土豆",
            "洋山芋" to "土豆",
            "洋番薯" to "土豆",
            "蜜薯" to "红薯",
            "山药" to "根茎蔬菜",
            "胡萝卜" to "胡萝卜",
            "青萝卜" to "白萝卜",
            "水果黄瓜" to "黄瓜",
            "西蓝花" to "西兰花",
            "绿花椰菜" to "西兰花",
            "有机花菜" to "花菜",
            "嫩豇豆" to "豆角",
            "圆葱" to "洋葱",
            "车厘子" to "樱桃",
            "赣南脐橙" to "橙子",
            "葡萄柚" to "柚子",
            "鲜桂圆" to "龙眼",
            "鳄梨" to "牛油果",
            "椰青" to "椰子",
            "樱桃番茄" to "番茄",
            "菠萝蜜" to "菠萝蜜",
            "黑珍珠莲雾" to "莲雾",
            "买两盒洋蒲桃" to "莲雾",
            "新鲜芭乐" to "番石榴",
            "阳桃" to "杨桃",
            "泰国红毛丹" to "红毛丹",
            "毛荔枝" to "红毛丹",
            "释迦果" to "番荔枝",
            "番荔枝" to "番荔枝"
        )
        samples.forEach { (name, expected) ->
            assertEquals(name, listOf("multi:fresh:$expected"), classifyMultiExpenseLeaves(name))
            assertEquals(name, "fruit", EntryClassifier.classifyExpense(name))
        }
        assertEquals(
            setOf("multi:fresh:红薯", "multi:fresh:土豆"),
            classifyMultiExpenseLeaves("红薯、洋山芋").toSet()
        )
    }

    @Test
    fun cookedProduceAndPackagedFoodsDoNotAlsoReceiveIngredientLabels() {
        val samples = mapOf(
            "酸辣土豆丝" to "multi:meals:其他餐食",
            "拍黄瓜" to "multi:meals:凉菜",
            "蒜蓉西兰花" to "multi:meals:其他餐食",
            "黄瓜味薯片" to "multi:groceries:薯片",
            "蓝莓干" to "multi:groceries:果干",
            "莲雾果汁" to "multi:drinks:果汁",
            "芭乐汁" to "multi:drinks:果汁",
            "玉米油" to "multi:groceries:玉米油",
            "苹果手机" to "multi:digital:手机",
            "椰子水" to "multi:drinks:椰子水"
        )
        samples.forEach { (name, expected) ->
            assertEquals(name, listOf(expected), classifyMultiExpenseLeaves(name))
        }
        assertEquals("meal", EntryClassifier.classifyExpense("酸辣土豆丝"))
        assertEquals("snack", EntryClassifier.classifyExpense("黄瓜味薯片"))
        assertEquals("digital", EntryClassifier.classifyExpense("苹果手机"))
        assertEquals("drink", EntryClassifier.classifyExpense("芭乐汁"))
        assertEquals("drink", EntryClassifier.classifyExpense("莲雾果汁"))
        assertEquals(
            setOf("multi:fresh:黄瓜", "multi:groceries:薯片"),
            classifyMultiExpenseLeaves("黄瓜味薯片和新鲜黄瓜").toSet()
        )
    }
}
