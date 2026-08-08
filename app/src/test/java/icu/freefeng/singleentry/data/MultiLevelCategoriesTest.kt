package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiLevelCategoriesTest {
    @Test
    fun roundThreeTaxonomyAddsRequestedLeavesAndKeepsLegacyIdsReadable() {
        val expectedLeaves = mapOf(
            "multi:meals:关东煮" to "日式关东煮",
            "multi:groceries:芝士" to "奶酪片",
            "multi:groceries:大米" to "一袋大米",
            "multi:groceries:面条" to "一捆面条",
            "multi:groceries:麦片" to "即食燕麦",
            "multi:groceries:芝麻" to "熟芝麻",
            "multi:groceries:白醋" to "白米醋",
            "multi:groceries:抽纸盒" to "盒装抽纸",
            "multi:groceries:低筋粉" to "低筋面粉",
            "multi:groceries:锅盖" to "玻璃锅盖",
            "multi:groceries:食品夹" to "厨房夹",
            "multi:groceries:收纳架" to "厨房收纳架",
            "multi:fresh:柠檬" to "鲜柠檬",
            "multi:fresh:榴莲" to "榴莲果肉",
            "multi:fresh:番茄" to "西红柿",
            "multi:fresh:茄子" to "长茄子",
            "multi:fresh:卤菜" to "熟食卤菜",
            "multi:fresh:青菜" to "绿叶菜",
            "multi:fresh:辣椒" to "小米椒",
            "multi:home_daily:餐盘" to "饭盘",
            "multi:home_daily:碟子" to "蘸料碟",
            "multi:home_daily:炉子" to "卡式炉",
            "multi:home_daily:刮勺" to "硅胶刮刀",
            "multi:home_daily:餐具" to "刀叉勺",
            "multi:fashion:罩衫" to "罩衣",
            "multi:fashion:睡裙" to "睡眠裙",
            "multi:fashion:马甲" to "无袖马甲",
            "multi:fashion:睡衣" to "睡衣套装",
            "multi:fashion:羽绒服" to "长款羽绒服",
            "multi:fashion:鞋子" to "运动鞋"
        )
        expectedLeaves.forEach { (expected, text) ->
            assertEquals(text, expected, classifyMultiExpense(text))
        }

        assertEquals("生鲜水果", multiExpenseGroupOf("fresh")?.label)
        assertEquals("multi-group:fresh", classifyMultiExpense("买菜"))
        assertEquals("multi:groceries:纸巾", classifyMultiExpense("抽纸"))
        assertEquals("multi:groceries:抽纸盒", classifyMultiExpense("盒装抽纸"))
        assertEquals("multi:groceries:抽纸盒", classifyMultiExpense("盒装纸巾"))
        assertEquals("multi:fashion:鞋子", classifyMultiExpense("球鞋"))
        assertEquals("multi:fashion:鞋子", multiExpenseItemOf("multi:fashion:皮鞋")?.id)
        assertEquals("multi:groceries:纸巾", multiExpenseItemOf("multi:groceries:抽纸")?.id)

        val fashionLabels = requireNotNull(multiExpenseGroupOf("fashion")).items.map { it.label }
        assertTrue(fashionLabels.none { it in setOf("球鞋", "皮鞋", "凉鞋") })
        assertTrue(fashionLabels.containsAll(listOf("罩衫", "睡裙", "马甲", "睡衣", "羽绒服", "鞋子")))
    }

    @Test
    fun cookedDishesAreNotMisclassifiedAsRawIngredients() {
        listOf("辣椒炒肉", "番茄炒蛋", "青椒肉丝", "牛肉面").forEach { text ->
            assertEquals(text, "multi-group:meals", classifyMultiExpense(text))
        }
        assertEquals("multi:fresh:辣椒", classifyMultiExpense("买辣椒"))
        assertEquals("multi:groceries:面条", classifyMultiExpense("一捆面条"))
    }

    @Test
    fun everyGroupListsShortLabelsBeforeLongLabels() {
        defaultMultiExpenseGroups.forEach { group ->
            val items = when (group.id) {
                "subscriptions" -> group.items.drop(2)
                "travel" -> group.items.drop(6)
                else -> group.items
            }
            val lengths = items.map { it.label.length }
            assertEquals(lengths.sorted(), lengths)
        }
        assertEquals(listOf("GPT订阅", "API调用"), multiExpenseGroupOf("subscriptions")?.items?.take(2)?.map { it.label })
        assertEquals(
            listOf("地铁", "公交", "火车", "高铁", "飞机", "客车"),
            multiExpenseGroupOf("travel")?.items?.take(6)?.map { it.label }
        )
    }

    @Test
    fun shippingAndTravelLabelsUseTheNewNamesWithoutBreakingLegacyEntries() {
        listOf("京东快递", "菜鸟快递", "德邦快递", "顺丰快递", "冰箱运费").forEach { text ->
            assertEquals(text, "multi:misc:快递运费", classifyMultiExpense(text))
        }
        assertEquals(
            listOf("multi:misc:快递运费"),
            classifyMultiExpenseLeaves("冰箱运费")
        )
        assertEquals("multi:misc:快递运费", singleCategoryToMultiExpense("express"))

        assertEquals("multi:travel:地铁", classifyMultiExpense("轻轨通勤"))
        assertEquals("multi:travel:公交", classifyMultiExpense("乘公交车"))
        assertEquals("multi:travel:火车", classifyMultiExpense("火车票"))
        assertEquals("multi:travel:高铁", classifyMultiExpense("高铁票"))
        assertEquals("multi:travel:飞机", classifyMultiExpense("飞机票"))
        assertEquals("multi:travel:客车", classifyMultiExpense("客车票"))
        assertEquals("multi:travel:改签费", classifyMultiExpense("高铁改签手续费"))
        assertEquals("multi:travel:退票费", classifyMultiExpense("火车退票手续费"))
        assertEquals("multi:travel:公交卡", classifyMultiExpense("公交卡充值"))
        assertEquals("multi:travel:地铁卡", classifyMultiExpense("地铁卡充值"))

        assertEquals("multi:travel:高铁", multiExpenseItemOf("multi:travel:高铁票")?.id)
        assertEquals("multi:travel:火车", multiExpenseItemOf("multi:travel:火车票")?.id)
        assertEquals("multi:travel:飞机", multiExpenseItemOf("multi:travel:飞机票")?.id)
        assertEquals("multi:travel:客车", multiExpenseItemOf("multi:travel:客车票")?.id)
        assertEquals("multi:travel:退票费", multiExpenseItemOf("multi:travel:退款手续费")?.id)
    }

    @Test
    fun protectionAndNewFreshItemsAreRecognized() {
        assertEquals("multi:home_daily:保护套", classifyMultiExpense("冈本安全套"))
        assertEquals("multi:fresh:哈密瓜", classifyMultiExpense("买了一个哈密瓜"))
        assertEquals("multi:fresh:猪肉", classifyMultiExpense("菜市场猪肉"))
    }
    @Test
    fun taxonomyHasEighteenGroupsAndStableUniqueLeafIds() {
        assertEquals(18, defaultMultiExpenseGroups.size)
        assertTrue(allMultiExpenseItems.size > 200)
        assertTrue(allMultiExpenseItems.size < 4096)
        assertEquals(allMultiExpenseItems.size, allMultiExpenseItems.map { it.id }.toSet().size)
        allMultiExpenseItems.forEach { item ->
            assertTrue(item.id.startsWith("multi:${item.groupId}:"))
            assertNotNull("${item.label} should be recognizable", classifyMultiExpense(item.label))
        }
        defaultCategories.filter { it.value != "income" }.forEach { category ->
            val mapped = singleCategoryToMultiExpense(category.value)
            assertNotNull(
                category.value,
                multiExpenseGroupIdOfCategory(mapped) ?: multiExpenseItemOf(mapped)?.groupId
            )
        }
    }

    @Test
    fun everyUnambiguousLeafNameClassifiesBackToItself() {
        allMultiExpenseItems.groupBy { it.label }.values
            .filter { it.size == 1 }
            .flatten()
            .forEach { item ->
                assertEquals("wrong leaf for ${item.label}", item.id, classifyMultiExpense(item.label))
            }
    }

    @Test
    fun recognizesImportantAliasesAndKeepsMultiNamespace() {
        assertEquals("multi:home_daily:保护套", classifyMultiExpense("杜蕾斯安全套"))
        assertEquals("multi:study:报名费", classifyMultiExpense("CET6考试报名"))
        assertEquals("multi:travel:网约车", classifyMultiExpense("滴滴出行"))
        assertEquals("multi:travel:共享电车", classifyMultiExpense("哈啰电单车骑行"))
        assertEquals("multi:travel:共享电车", classifyMultiExpense("青桔骑行"))
        assertEquals("multi:travel:改签费", classifyMultiExpense("高铁改签手续费"))
        assertEquals("multi:travel:退票费", classifyMultiExpense("飞机退票手续费"))
        assertEquals("multi:pets:罐头", classifyMultiExpense("猫罐头"))
        assertEquals("multi:subscriptions:API调用", classifyMultiExpense("OpenAI API Token支出"))
        assertEquals("multi:subscriptions:API调用", classifyMultiExpense("token费用 18.50"))
        assertEquals("multi:subscriptions:API调用", classifyMultiExpense("API费用"))
        assertEquals("multi-group:meals", singleCategoryToMultiExpense("meal"))
        assertEquals("multi-group:health", singleCategoryToMultiExpense("medical"))
        assertEquals("multi:study:教辅", classifyMultiExpense("高数课程讲义"))
        assertEquals("multi:study:铅笔", classifyMultiExpense("自动铅笔替芯"))
        assertEquals("multi:study:打印复印", classifyMultiExpense("A4打印纸费用"))
        assertEquals("multi:drinks:果茶", classifyMultiExpense("蜜雪冰城柠檬水"))
        assertEquals("multi-group:groceries", classifyMultiExpense("东门生活超市"))
        assertEquals("multi:subscriptions:GPT订阅", classifyMultiExpense("ChatGPT Plus续费"))
        assertEquals("multi:subscriptions:音乐会员", classifyMultiExpense("Spotify会员续费"))
        assertEquals("multi:subscriptions:视频会员", classifyMultiExpense("爱奇艺年度会员"))
        assertEquals("multi:subscriptions:云盘会员", classifyMultiExpense("夸克网盘会员"))
        assertEquals("multi:subscriptions:软件订阅", classifyMultiExpense("Notion会员"))
        assertEquals("multi:subscriptions:软件订阅", classifyMultiExpense("WPS会员续费三个月"))
        assertEquals("multi:subscriptions:软件买断", classifyMultiExpense("购买电脑笔记软件 Typora"))
        assertEquals("multi:groceries:牛奶", classifyMultiExpense("买了一箱牛奶"))
        assertEquals("multi:groceries:保鲜", classifyMultiExpense("保鲜袋"))
        assertEquals("multi:groceries:香油", classifyMultiExpense("芝麻香油"))
        assertEquals("multi:social:祝福红包", classifyMultiExpense("生日红包"))
        assertEquals("multi:pets:美容", classifyMultiExpense("宠物美容洗澡"))
        assertEquals("multi:pets:疫苗", classifyMultiExpense("宠物疫苗"))
        assertEquals("multi:meals:烤冷面", classifyMultiExpense("烤冷面+烧饼"))
        assertEquals("multi:meals:凉皮", classifyMultiExpense("陕西凉皮"))
        assertEquals("multi:meals:盖浇饭", classifyMultiExpense("隆江猪脚饭"))
        assertEquals("multi:meals:盖浇饭", classifyMultiExpense("黄焖鸡米饭"))
        assertEquals("multi:meals:切饼", classifyMultiExpense("葱油饼"))
        assertEquals("multi:drinks:酸奶", classifyMultiExpense("芒果酸奶"))
        assertEquals(
            setOf("multi:meals:炸鸡", "multi:meals:汉堡"),
            classifyMultiExpenseLeaves("炸鸡汉堡套餐").toSet()
        )
        assertEquals("multi-group:meals", classifyMultiExpense("老乡鸡"))
        assertEquals("multi-group:drinks", classifyMultiExpense("霸王茶姬"))
        assertEquals("multi:study:教辅", classifyMultiExpense("赵礼显数学讲义"))
        assertEquals("multi:groceries:方便面", classifyMultiExpense("红烧牛肉泡面"))
        assertEquals("multi:drinks:冰淇淋", classifyMultiExpense("香草雪糕"))
        assertEquals("正餐主食", multiExpenseGroupOf("meals")?.label)
        assertTrue(allMultiExpenseItems.none { it.id in setOf(
            "multi:meals:烤串",
            "multi:entertainment:刮刮乐",
            "multi:entertainment:游戏皮肤",
            "multi:entertainment:月卡",
            "multi:entertainment:季卡",
            "multi:entertainment:网游",
            "multi:study:自动铅",
            "multi:study:A4打印纸",
            "multi:groceries:保鲜膜",
            "multi:groceries:保鲜袋",
            "multi:groceries:芝麻香油",
            "multi:subscriptions:工具订阅",
            "multi:subscriptions:笔记会员"
        ) })
    }

    @Test
    fun savedOrderMovesKnownItemsAndAppendsNewDefaults() {
        val preferences = AppPreferences(
            expenseCategoryOrder = listOf("other", "meal"),
            incomeSourceOrder = listOf("other", "salary"),
            multiExpenseGroupOrder = listOf("misc", "meals")
        )
        assertEquals(listOf("other", "meal"), orderedExpenseCategories(preferences).take(2).map { it.value })
        assertEquals(listOf("other", "salary"), orderedIncomeSources(preferences).take(2).map { it.value })
        assertEquals(listOf("misc", "meals"), orderedMultiExpenseGroups(preferences).take(2).map { it.id })

        val meals = requireNotNull(multiExpenseGroupOf("meals"))
        val reordered = orderedMultiExpenseItems(
            meals,
            AppPreferences(multiExpenseItemOrder = mapOf("meals" to listOf("multi:meals:其他餐食", "multi:meals:凉皮")))
        )
        assertEquals(listOf("其他餐食", "凉皮"), reordered.take(2).map { it.label })
        assertEquals(meals.items.map { it.id }.toSet(), reordered.map { it.id }.toSet())
        assertEquals(meals.items.size, reordered.size)

        val subscriptions = requireNotNull(multiExpenseGroupOf("subscriptions"))
        val manuallyReorderedSubscriptions = orderedMultiExpenseItems(
            subscriptions,
            AppPreferences(
                multiExpenseItemOrder = mapOf(
                    "subscriptions" to listOf("multi:subscriptions:软件订阅", "multi:subscriptions:GPT订阅")
                )
            )
        )
        assertEquals(listOf("软件订阅", "GPT订阅"), manuallyReorderedSubscriptions.take(2).map { it.label })
    }

    @Test
    fun digitalHardwareUsesTheRequestedNamesAndSequence() {
        val labels = requireNotNull(multiExpenseGroupOf("digital")).items.map { it.label }
        val tabletIndex = labels.indexOf("平板")
        assertTrue(tabletIndex >= 0)
        assertEquals(listOf("平板", "电脑", "手表", "手环"), labels.subList(tabletIndex, tabletIndex + 4))
        assertTrue("笔记本支架 should have been removed", "笔记本支架" !in labels)
        assertTrue("the digital laptop label should be renamed", "笔记本" !in labels)
        assertEquals("multi:digital:电脑", classifyMultiExpense("新买的笔记本电脑"))
    }
}
