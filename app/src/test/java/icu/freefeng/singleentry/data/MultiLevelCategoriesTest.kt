package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiLevelCategoriesTest {
    @Test
    fun newSpecificLeavesRecognizeTheirPurchasePhrasesWithoutUnrelatedSecondaryTags() {
        val expected = mapOf(
            "微信读书无限卡" to "multi:subscriptions:图书订阅",
            "域名续费 example.com" to "multi:subscriptions:域名",
            "蔓越莓雪花酥" to "multi:groceries:雪花酥",
            "猪肉纸张" to "multi:groceries:肉纸",
            "超薄肉片" to "multi:groceries:肉纸",
            "厕所无火香薰" to "multi:home_daily:香薰",
            "床褥除螨喷剂" to "multi:home_daily:除螨喷雾",
            "奶香馒头" to "multi:meals:馒头",
            "买了大膜两个" to "multi:meals:大馍",
            "大馒头" to "multi:meals:大馍",
            "桌面手机架" to "multi:digital:手机支架",
            "手机托座" to "multi:digital:手机底座",
            "教学黑板" to "multi:study:黑板",
            "磁吸黑板擦" to "multi:study:黑板擦",
            "无尘粉笔" to "multi:study:粉笔",
            "考点清单" to "multi:study:知识清单",
            "知识地图" to "multi:study:知识图谱",
            "纸质地图册" to "multi:travel:地图"
        )
        expected.forEach { (title, id) -> assertEquals(title, id, classifyMultiExpense(title)) }
        mapOf(
            "猪肉纸张" to "multi:groceries:肉纸",
            "小说订阅" to "multi:subscriptions:图书订阅",
            "大馒头" to "multi:meals:大馍",
            "手机支架" to "multi:digital:手机支架",
            "黑板擦" to "multi:study:黑板擦",
            "粉笔擦" to "multi:study:黑板擦",
            "知识地图" to "multi:study:知识图谱"
        ).forEach { (title, id) -> assertEquals(title, listOf(id), classifyMultiExpenseLeaves(title)) }
        assertEquals(
            setOf("multi:study:黑板擦", "multi:study:黑板", "multi:study:粉笔"),
            classifyMultiExpenseLeaves("黑板 + 黑板擦 + 粉笔").toSet()
        )
        assertTrue("multi:groceries:肉纸" !in classifyMultiExpenseLeaves("新鲜猪肉片"))
        assertTrue("multi:meals:大馍" !in classifyMultiExpenseLeaves("大型大膜片"))
        assertTrue("multi:digital:手机底座" !in classifyMultiExpenseLeaves("手机之家"))
        assertTrue("multi:study:粉笔" !in classifyMultiExpenseLeaves("粉笔公考课程"))
        assertEquals("multi:appliances:除螨仪", classifyMultiExpense("新款除螨仪"))
    }

    @Test
    fun retiredWebReadingIdResolvesToTheRenamedBookSubscription() {
        val legacy = "multi:subscriptions:网文订阅"
        val current = "multi:subscriptions:图书订阅"
        assertEquals(current, canonicalMultiExpenseCategory(legacy))
        assertEquals("图书订阅", categoryOf(legacy).label)
        assertEquals(current, classifyMultiExpense("网文订阅"))
        val order = AppPreferences(multiExpenseItemOrder = mapOf("subscriptions" to listOf(legacy)))
        assertEquals(current, orderedMultiExpenseItems(requireNotNull(multiExpenseGroupOf("subscriptions")), order).first().id)
        val existingEntry = LedgerEntry(
            title = "电子书", amountCents = 900, category = legacy, multiLevelCategory = legacy,
            multiLevelCategories = listOf(legacy, current, "multi:subscriptions:其他订阅")
        )
        val currentEntry = existingEntry.withCurrentMultiExpenseCategories()
        assertEquals(current, currentEntry.category)
        assertEquals(current, currentEntry.multiLevelCategory)
        assertEquals(listOf(current, "multi:subscriptions:其他订阅"), currentEntry.multiLevelCategories)
        assertEquals(existingEntry.amountCents, currentEntry.amountCents)
    }

    @Test
    fun stickerFeedbackAddsHomeDailyLeafWithoutBreakingExistingLabels() {
        assertTrue(requireNotNull(multiExpenseGroupOf("home_daily")).items.any { it.label == "贴纸" })
        listOf("装饰贴纸", "手账贴纸", "卡通贴纸", "不干胶贴纸").forEach {
            assertEquals("multi:home_daily:贴纸", classifyMultiExpense(it))
        }
    }
    @Test
    fun recognizesRequestedHouseholdFeedbackLabelsAndDoesNotConfuseBedsheetWithBed() {
        val labels = requireNotNull(multiExpenseGroupOf("home_daily")).items.map { it.label }
        assertTrue(labels.containsAll(listOf("床单", "被套", "坐垫", "桶盆", "伞")))
        assertEquals("multi:home_daily:床单", classifyMultiExpense("买一套床单"))
        assertEquals("multi:home_daily:被套", classifyMultiExpense("纯棉被罩"))
        assertEquals("multi:home_daily:坐垫", classifyMultiExpense("椅子坐垫"))
        assertEquals("multi:home_daily:桶盆", classifyMultiExpense("塑料脸盆"))
        assertEquals("multi:home_daily:伞", classifyMultiExpense("折叠雨伞"))
    }

    @Test
    fun recognizesShavingFoamFeedbackLabelAndAliases() {
        assertEquals("multi:fashion:剃须泡沫", classifyMultiExpense("剃须泡沫"))
        assertEquals("multi:fashion:剃须泡沫", classifyMultiExpense("男士剃须膏"))
        assertTrue(defaultMultiExpenseGroups.first { it.id == "fashion" }.items.any { it.label == "剃须泡沫" })
    }

    @Test
    fun recognizesLatestMealAndEyeMaskFeedbackWithoutConfusingFreshFish() {
        mapOf(
            "路边锅贴" to "multi:meals:锅贴",
            "肯德基老北京鸡肉卷" to "multi:meals:鸡肉卷",
            "夜市淀粉肠" to "multi:meals:烤肠",
            "火山石烤肠" to "multi:meals:烤肠",
            "太二酸菜鱼" to "multi:meals:酸菜鱼",
            "半天妖烤鱼" to "multi:meals:烤鱼",
            "菜市场买鲈鱼" to "multi:fresh:新鲜鱼",
            "蒸汽眼罩" to "multi:home_daily:眼罩"
        ).forEach { (text, expected) ->
            assertEquals(text, expected, classifyMultiExpense(text))
        }
        assertTrue("multi:fresh:新鲜鱼" !in classifyMultiExpenseLeaves("太二酸菜鱼"))
        assertTrue("multi:fresh:新鲜鱼" !in classifyMultiExpenseLeaves("半天妖烤鱼"))
        listOf("清蒸鲈鱼", "红烧鲫鱼", "水煮鱼").forEach { text ->
            assertEquals(text, "multi-group:meals", classifyMultiExpense(text))
            assertTrue(text, "multi:fresh:新鲜鱼" !in classifyMultiExpenseLeaves(text))
        }
    }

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
            "multi:home_daily:抽纸盒" to "盒装抽纸",
            "multi:groceries:低筋粉" to "低筋面粉",
            "multi:home_daily:锅盖" to "玻璃锅盖",
            "multi:home_daily:食品夹" to "厨房夹",
            "multi:home_daily:收纳架" to "厨房收纳架",
            "multi:fresh:柠檬" to "鲜柠檬",
            "multi:fresh:榴莲" to "榴莲果肉",
            "multi:fresh:番茄" to "西红柿",
            "multi:fresh:茄子" to "长茄子",
            "multi:meals:卤菜" to "熟食卤菜",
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
        assertEquals("multi:home_daily:纸巾", classifyMultiExpense("抽纸"))
        assertEquals("multi:home_daily:抽纸盒", classifyMultiExpense("盒装抽纸"))
        assertEquals("multi:home_daily:抽纸盒", classifyMultiExpense("盒装纸巾"))
        assertEquals("multi:fashion:鞋子", classifyMultiExpense("球鞋"))
        assertEquals("multi:fashion:鞋子", multiExpenseItemOf("multi:fashion:皮鞋")?.id)
        assertEquals("multi:home_daily:纸巾", multiExpenseItemOf("multi:groceries:抽纸")?.id)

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
        assertEquals("multi:meals:卤菜", classifyMultiExpense("熟食卤菜"))
        assertEquals("multi:meals:卤菜", multiExpenseItemOf("multi:fresh:卤菜")?.id)
    }

    @Test
    fun newMealAndApplianceLeavesAreSortedAndRecognized() {
        val meals = requireNotNull(multiExpenseGroupOf("meals"))
        assertEquals(meals.items.map { it.label.length }.sorted(), meals.items.map { it.label.length })
        assertTrue(meals.items.map { it.label }.containsAll(listOf("火锅", "烤肉", "烤鱼", "烤鸭", "家常餐", "卤菜")))
        assertEquals("multi:meals:火锅", classifyMultiExpense("海底捞火锅"))
        assertEquals("multi:meals:烤肉", classifyMultiExpense("寻江禾烤肉"))
        assertEquals("multi:meals:烤鱼", classifyMultiExpense("半天妖烤鱼"))
        assertEquals("multi:meals:烤鸭", classifyMultiExpense("北京烤鸭"))
        assertEquals("multi:meals:家常餐", classifyMultiExpense("老乡鸡点了几个菜"))
        assertEquals("multi:meals:卤菜", classifyMultiExpense("买了一份卤味拼盘"))

        val appliances = requireNotNull(multiExpenseGroupOf("appliances")).items.map { it.label }
        assertTrue(appliances.containsAll(listOf("电瓶", "空气炸锅", "电风扇", "除螨仪", "画", "烘干机")))
        assertEquals("multi:appliances:电瓶", classifyMultiExpense("电动车换电瓶"))
        assertEquals("multi:appliances:空气炸锅", classifyMultiExpense("买空气炸锅"))
        assertEquals("multi:appliances:电风扇", classifyMultiExpense("落地扇"))
        assertEquals("multi:appliances:除螨仪", classifyMultiExpense("床铺除螨机"))
        assertEquals("multi:appliances:画", classifyMultiExpense("客厅装饰画"))
        assertEquals("multi:appliances:烘干机", classifyMultiExpense("滚筒烘干机"))
    }

    @Test
    fun applianceMergesNewKitchenAppliancesAndLegacyIdsStayLossless() {
        val appliances = requireNotNull(multiExpenseGroupOf("appliances"))
        val labels = appliances.items.map { it.label }

        assertTrue(labels.none { it in setOf("书桌", "餐桌", "灯泡") })
        assertTrue(labels.containsAll(listOf("桌子", "灯", "电煮锅", "高压锅", "油烟机", "燃气灶")))
        assertEquals(labels.indexOf("电饭煲") + 1, labels.indexOf("电煮锅"))
        assertEquals(labels.indexOf("电饭煲") + 2, labels.indexOf("高压锅"))

        mapOf(
            "多功能电热锅" to "multi:appliances:电煮锅",
            "苏泊尔电压力锅" to "multi:appliances:高压锅",
            "厨房抽油烟机" to "multi:appliances:油烟机",
            "天然气灶" to "multi:appliances:燃气灶",
            "燃气热水器" to "multi:appliances:热水器",
            "乳胶床垫" to "multi:appliances:床垫",
            "储衣柜" to "multi:appliances:衣柜",
            "新办公桌" to "multi:appliances:桌子",
            "LED灯泡" to "multi:appliances:灯"
        ).forEach { (text, expected) -> assertEquals(text, expected, classifyMultiExpense(text)) }

        assertEquals(listOf("multi:appliances:台灯"), classifyMultiExpenseLeaves("台灯"))
        assertEquals(listOf("multi:housing:灯具维修"), classifyMultiExpenseLeaves("灯具维修"))

        assertEquals("multi:appliances:桌子", multiExpenseItemOf("multi:appliances:书桌")?.id)
        assertEquals("multi:appliances:桌子", multiExpenseItemOf("multi:appliances:餐桌")?.id)
        assertEquals("multi:appliances:灯", multiExpenseItemOf("multi:appliances:灯泡")?.id)

        val legacyOrder = listOf(
            "multi:appliances:书桌",
            "multi:appliances:餐桌",
            "multi:appliances:桌子",
            "multi:appliances:灯泡",
            "multi:appliances:灯"
        ) + appliances.items.map { it.id }
        val normalized = orderedMultiExpenseItems(
            appliances,
            AppPreferences(multiExpenseItemOrder = mapOf("appliances" to legacyOrder))
        )
        assertEquals(1, normalized.count { it.label == "桌子" })
        assertEquals(1, normalized.count { it.label == "灯" })
        assertEquals(appliances.items.size, normalized.size)
        assertEquals(appliances.items.map { it.id }.toSet(), normalized.map { it.id }.toSet())
    }

    @Test
    fun savedMealOrdersAlwaysDisplayFromShortNamesToLongNames() {
        val meals = requireNotNull(multiExpenseGroupOf("meals"))
        val initialDefault = listOf(
            "煲仔饭", "盖浇饭", "炒饭", "寿司",
            "汤面", "拌面", "炒面", "米粉", "螺蛳粉", "酸辣粉", "花甲粉",
            "麻辣烫", "炸鸡", "烧烤", "烤串", "炸串",
            "汉堡", "披萨", "意面", "薯条",
            "饺子", "馄饨", "包子", "馒头", "小笼包", "其他餐食"
        ).map { "multi:meals:$it" }
        val oldDefault = listOf(
            "煲仔饭", "盖浇饭", "炒饭", "寿司",
            "汤面", "拌面", "炒面", "米粉", "凉皮", "螺蛳粉", "酸辣粉", "花甲粉",
            "麻辣烫", "炸鸡", "烧烤", "炸串",
            "汉堡", "披萨", "意面", "薯条",
            "饺子", "馄饨", "包子", "馒头", "小笼包", "关东煮",
            "烤冷面", "卷馍", "手抓饼", "鸡蛋饼", "切饼", "烧饼", "其他餐食"
        ).map { "multi:meals:$it" }

        val migratedInitial = orderedMultiExpenseItems(
            meals,
            AppPreferences(multiExpenseItemOrder = mapOf("meals" to initialDefault))
        )
        assertEquals(meals.items.map { it.id }, migratedInitial.map { it.id })

        val migrated = orderedMultiExpenseItems(
            meals,
            AppPreferences(multiExpenseItemOrder = mapOf("meals" to oldDefault))
        )
        assertEquals(meals.items.map { it.id }, migrated.map { it.id })
        assertEquals(migrated.map { it.label.length }.sorted(), migrated.map { it.label.length })

        val custom = oldDefault.toMutableList().apply { add(0, removeAt(lastIndex)) }
        val preserved = orderedMultiExpenseItems(
            meals,
            AppPreferences(multiExpenseItemOrder = mapOf("meals" to custom))
        )
        assertEquals(preserved.map { it.label.length }.sorted(), preserved.map { it.label.length })
        assertEquals("其他餐食", preserved.first { it.label.length == 4 }.label)

        val arbitraryLegacyOrder = meals.items.asReversed().map { it.id } +
            listOf("multi:meals:已删除旧标签", meals.items.first().id)
        val normalized = orderedMultiExpenseItems(
            meals,
            AppPreferences(multiExpenseItemOrder = mapOf("meals" to arbitraryLegacyOrder))
        )
        assertEquals(normalized.map { it.label.length }.sorted(), normalized.map { it.label.length })
        assertEquals(meals.items.map { it.id }.toSet(), normalized.map { it.id }.toSet())
        assertEquals(meals.items.size, normalized.size)
    }

    @Test
    fun newFruitLeavesAndRenamedGroceryFallbackRemainRecognizable() {
        val fresh = requireNotNull(multiExpenseGroupOf("fresh")).items.map { it.label }
        assertEquals(fresh.indexOf("葡萄") + 1, fresh.indexOf("提子"))
        assertTrue(fresh.containsAll(listOf("菠萝", "菠萝蜜")))

        assertEquals("multi:fresh:提子", classifyMultiExpense("一盒绿色青提"))
        assertEquals("multi:fresh:菠萝", classifyMultiExpense("买凤梨"))
        assertEquals("multi:fresh:菠萝蜜", classifyMultiExpense("波罗蜜果肉"))
        assertEquals("multi:groceries:其他用品", classifyMultiExpense("淘宝购物"))
        assertEquals(
            "multi:groceries:其他用品",
            multiExpenseItemOf("multi:groceries:其他百货")?.id
        )
        assertEquals(
            "multi:groceries:其他用品",
            multiExpenseItemOf("multi:groceries:其他用")?.id
        )
        assertTrue(requireNotNull(multiExpenseGroupOf("groceries")).items.none { it.label == "其他百货" })
    }

    @Test
    fun groceryFallbackStaysLastAcrossLegacyAndCustomSavedOrders() {
        val groceries = requireNotNull(multiExpenseGroupOf("groceries"))
        assertEquals("其他用品", groceries.items.last().label)

        listOf("multi:groceries:其他百货", "multi:groceries:其他用", "multi:groceries:其他用品").forEach { oldId ->
            val saved = listOf(oldId) + groceries.items.take(4).map { it.id }
            val ordered = orderedMultiExpenseItems(
                groceries,
                AppPreferences(multiExpenseItemOrder = mapOf("groceries" to saved))
            )
            assertEquals("其他用品", ordered.last().label)
            assertEquals(1, ordered.count { it.label == "其他用品" })
        }

        val legacySavedOrder = groceries.items.asReversed().map { it.id } +
            listOf("multi:groceries:牛奶", "multi:groceries:纯牛奶", "multi:groceries:饮料")
        val normalized = orderedMultiExpenseItems(
            groceries,
            AppPreferences(multiExpenseItemOrder = mapOf("groceries" to legacySavedOrder))
        )
        assertEquals(
            normalized.dropLast(1).map { it.label.length }.sorted(),
            normalized.dropLast(1).map { it.label.length }
        )
        assertEquals("其他用品", normalized.last().label)
        assertTrue(normalized.none { it.label in setOf("饮料", "瓶装饮料", "牛奶", "纯牛奶") })
        assertEquals(groceries.items.map { it.id }.toSet(), normalized.map { it.id }.toSet())
        assertEquals(groceries.items.size, normalized.size)
    }

    @Test
    fun beerIsAShortDrinkLeafAndRecognizesBeerSpecificDescriptions() {
        val drinks = requireNotNull(multiExpenseGroupOf("drinks"))
        val labels = drinks.items.map { it.label }
        assertTrue("啤酒" in labels)
        assertEquals(labels.map(String::length).sorted(), labels.map(String::length))
        assertTrue(labels.indexOf("啤酒") < labels.indexOfFirst { it.length >= 3 })

        listOf(
            "青岛啤酒六罐装",
            "百威500ml",
            "雪花勇闯天涯",
            "青岛纯生",
            "大乌苏两瓶",
            "福佳白精酿",
            "Kronenbourg 1664白啤",
            "Heineken喜力"
        ).forEach { text ->
            assertEquals(text, "multi:drinks:啤酒", classifyMultiExpense(text))
        }
    }

    @Test
    fun beerRecognitionDoesNotTreatOtherAlcoholOrCookingWineAsBeer() {
        assertEquals("multi:groceries:料酒", classifyMultiExpense("海天葱姜料酒"))
        assertEquals(listOf("multi:groceries:料酒"), classifyMultiExpenseLeaves("海天葱姜料酒"))
        listOf("白酒", "红酒", "黄酒", "米酒", "酒精湿巾").forEach { text ->
            assertTrue(text, "multi:drinks:啤酒" !in classifyMultiExpenseLeaves(text))
        }
    }

    @Test
    fun milkMergeAndPackagedTeaDrinksStayPrecise() {
        val drinks = requireNotNull(multiExpenseGroupOf("drinks"))
        val labels = drinks.items.map { it.label }
        assertTrue("纯牛奶" !in labels)
        assertTrue(labels.containsAll(listOf("牛奶", "瓶装饮料")))
        assertEquals("multi:drinks:牛奶", multiExpenseItemOf("multi:groceries:纯牛奶")?.id)

        listOf("纯牛奶", "鲜牛奶", "巴氏鲜奶", "一箱纯牛奶").forEach { text ->
            assertEquals(text, "multi:drinks:牛奶", classifyMultiExpense(text))
        }
        listOf(
            "康师傅冰红茶", "买了绿茶", "统一绿茶饮料", "农夫山泉东方树叶", "农夫山泉茶pi", "茶π蜜桃乌龙",
            "三得利乌龙茶", "伊藤园绿茶", "维他柠檬茶", "王老吉凉茶", "茉莉蜜茶"
        ).forEach { text ->
            assertEquals(text, "multi:drinks:瓶装饮料", classifyMultiExpense(text))
            assertEquals(text, listOf("multi:drinks:瓶装饮料"), classifyMultiExpenseLeaves(text))
        }

        listOf("柠檬茶", "蜜雪冰城柠檬茶", "古茗柠檬茶").forEach { text ->
            assertEquals(text, "multi:drinks:柠檬茶", classifyMultiExpense(text))
            assertTrue(text, "multi:drinks:瓶装饮料" !in classifyMultiExpenseLeaves(text))
        }

        mapOf(
            "珍珠奶茶饮料" to "multi:drinks:奶茶",
            "绿茶奶茶" to "multi:drinks:奶茶",
            "鲜果茶饮料" to "multi:drinks:果茶",
            "咖啡饮料" to "multi:drinks:咖啡",
            "矿泉水饮料" to "multi:drinks:矿泉水",
            "牛奶饮料" to "multi:drinks:牛奶",
            "乳饮料" to "multi:drinks:乳饮料"
        ).forEach { (text, expected) ->
            assertEquals(text, expected, classifyMultiExpense(text))
            assertTrue(text, "multi:drinks:瓶装饮料" !in classifyMultiExpenseLeaves(text))
        }
    }

    @Test
    fun mushroomLeafIsBesideShiitakeAndRecognizesCommonNames() {
        val fresh = requireNotNull(multiExpenseGroupOf("fresh")).items.map { it.label }
        assertEquals(fresh.indexOf("香菇") + 1, fresh.indexOf("蘑菇"))
        assertEquals("multi:fresh:蘑菇", classifyMultiExpense("买了一盒白蘑菇"))
        assertEquals("multi:fresh:蘑菇", classifyMultiExpense("清炒口蘑"))
        assertEquals("multi:fresh:蘑菇", classifyMultiExpense("杏鲍菇"))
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
        assertEquals(listOf("AI订阅", "API调用"), multiExpenseGroupOf("subscriptions")?.items?.take(2)?.map { it.label })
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
            .filterNot { it.id == "multi:pets:零食" }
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
        assertEquals("multi:subscriptions:AI订阅", classifyMultiExpense("ChatGPT Plus续费"))
        assertEquals("multi:subscriptions:音乐会员", classifyMultiExpense("Spotify会员续费"))
        assertEquals("multi:subscriptions:视频会员", classifyMultiExpense("爱奇艺年度会员"))
        assertEquals("multi:subscriptions:云盘会员", classifyMultiExpense("夸克网盘会员"))
        assertEquals("multi:subscriptions:软件订阅", classifyMultiExpense("Notion会员"))
        assertEquals("multi:subscriptions:软件订阅", classifyMultiExpense("WPS会员续费三个月"))
        assertEquals("multi:subscriptions:软件买断", classifyMultiExpense("购买电脑笔记软件 Typora"))
        assertEquals("multi:drinks:牛奶", classifyMultiExpense("买了一箱牛奶"))
        assertEquals("multi:home_daily:保鲜", classifyMultiExpense("保鲜袋"))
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
    fun legacyLabelsKeepExactEquivalentsWithoutClassifyingTheTitle() {
        val expected = mapOf(
            "mobile" to "multi:digital:话费",
            "cake" to "multi:drinks:蛋糕",
            "lottery" to "multi:entertainment:彩票",
            "laundry" to "multi:fashion:衣物洗护",
            "shower" to "multi-group:home_daily"
        )
        expected.forEach { (legacy, current) ->
            val converted = LedgerEntry(title = "已付款", amountCents = 350, category = legacy).withMultiExpenseTags()
            assertEquals(current, converted.category)
            assertEquals(listOf(current), converted.multiLevelCategories)
            assertEquals(legacy, converted.singleLevelCategory)
            assertEquals(current, categoryOf(current).value)
        }
    }

    @Test
    fun legacyManualTagsPreferTheSavedRowOverTheLatestRuleForTheSameTitle() {
        val first = LedgerEntry(id = 1, title = "茶馆", amountCents = 1_000, category = "meal").withMultiExpenseTags()
        val second = LedgerEntry(id = 2, title = "茶馆", amountCents = 1_200, category = "drink").withMultiExpenseTags()

        assertTrue(matchesLegacyManualExpenseTag(first, rememberedCategory = "drink"))
        assertTrue(matchesLegacyManualExpenseTag(second, rememberedCategory = "drink"))
        assertTrue(matchesLegacyManualExpenseTag(first.copy(singleLevelCategory = null), rememberedCategory = "meal"))
        assertFalse(matchesLegacyManualExpenseTag(first.copy(singleLevelCategory = null), rememberedCategory = "drink"))
    }

    @Test
    fun savedOrderMovesKnownItemsAndAppendsNewDefaults() {
        val preferences = AppPreferences(
            multiExpenseGroupOrder = listOf("misc", "meals")
        )
        assertEquals(listOf("misc", "meals"), orderedMultiExpenseGroups(preferences).take(2).map { it.id })

        val meals = requireNotNull(multiExpenseGroupOf("meals"))
        val reordered = orderedMultiExpenseItems(
            meals,
            AppPreferences(multiExpenseItemOrder = mapOf("meals" to listOf("multi:meals:其他餐食", "multi:meals:凉皮")))
        )
        assertEquals("凉皮", reordered.first { it.label.length == 2 }.label)
        assertEquals(reordered.map { it.label.length }.sorted(), reordered.map { it.label.length })
        assertEquals("其他餐食", reordered.first { it.label.length == 4 }.label)
        assertEquals(meals.items.map { it.id }.toSet(), reordered.map { it.id }.toSet())
        assertEquals(meals.items.size, reordered.size)

        val subscriptions = requireNotNull(multiExpenseGroupOf("subscriptions"))
        val manuallyReorderedSubscriptions = orderedMultiExpenseItems(
            subscriptions,
            AppPreferences(
                multiExpenseItemOrder = mapOf(
                    "subscriptions" to listOf("multi:subscriptions:软件订阅", "multi:subscriptions:AI订阅")
                )
            )
        )
        assertEquals(listOf("软件订阅", "AI订阅"), manuallyReorderedSubscriptions.take(2).map { it.label })
    }

    @Test
    fun digitalHardwareUsesTheRequestedNamesAndSequence() {
        val labels = requireNotNull(multiExpenseGroupOf("digital")).items.map { it.label }
        val tabletIndex = labels.indexOf("平板")
        assertTrue(tabletIndex >= 0)
        assertEquals(listOf("平板", "电脑", "手表", "手环", "表带"), labels.subList(tabletIndex, tabletIndex + 5))
        assertTrue("笔记本支架 should have been removed", "笔记本支架" !in labels)
        assertTrue("the digital laptop label should be renamed", "笔记本" !in labels)
        assertEquals("multi:digital:电脑", classifyMultiExpense("新买的笔记本电脑"))
        assertEquals("multi:digital:表带", classifyMultiExpense("更换手表表带"))
    }

    @Test
    fun nailPolishIsDistinctFromManicureService() {
        assertEquals("multi:fashion:指甲油", classifyMultiExpense("买一瓶甲油胶"))
        assertEquals("multi:fashion:美甲", classifyMultiExpense("去店里做美甲"))
    }

    @Test
    fun leanMeatballIsARegularMealLeafAndRecognizedByAlias() {
        assertEquals("multi:meals:瘦肉丸", classifyMultiExpense("瘦肉丸"))
        assertEquals("multi:meals:瘦肉丸", classifyMultiExpense("瘦肉丸汤"))
        assertEquals("multi:meals:瘦肉丸", classifyMultiExpense("瘦肉丸粉"))
        assertEquals("正餐主食", multiExpenseItemOf("multi:meals:瘦肉丸")?.let { multiExpenseGroupOf(it.groupId)?.label })
    }

    @Test
    fun leanMeatballDoesNotCreateASecondGenericMealTag() {
        val labels = classifyMultiExpenseLeaves("瘦肉丸汤")
        assertEquals(listOf("multi:meals:瘦肉丸"), labels)
        assertTrue(classifyMultiExpenseLeaves("牛肉丸").none { it == "multi:meals:瘦肉丸" })
    }
}
