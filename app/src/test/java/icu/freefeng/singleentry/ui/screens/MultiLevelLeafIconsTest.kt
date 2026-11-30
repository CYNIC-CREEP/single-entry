package icu.freefeng.singleentry.ui.screens

import icu.freefeng.singleentry.data.allMultiExpenseItems
import icu.freefeng.singleentry.data.MultiExpenseItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiLevelLeafIconsTest {
    @Test fun betaTwelveLeavesUseDistinctObjectDrawings() {
        val addedKinds = allMultiExpenseItems.mapNotNull(::latestLeafIconKind)
        assertEquals(16, addedKinds.size)
        assertEquals(addedKinds.size, addedKinds.toSet().size)
        assertEquals(latestLeafIconKinds, addedKinds.toSet())
        assertEquals("subscription_book", multiLeafIconKindFor(MultiExpenseItem("subscriptions", "网文订阅")))
    }

    @Test fun stickerHasItsOwnSemanticDrawing() {
        assertEquals("home_sticker", multiLeafIconKindFor(MultiExpenseItem("home_daily", "贴纸")))
        assertTrue("home_sticker" in everydaySemanticLeafKinds)
    }
    private fun item(group: String, label: String) =
        allMultiExpenseItems.first { it.groupId == group && it.label == label }

    @Test
    fun everyLeafHasAUniqueVisualFingerprint() {
        val fingerprints = allMultiExpenseItems.map(::multiLeafVisualFingerprint)
        assertEquals(allMultiExpenseItems.size, fingerprints.toSet().size)
    }

    @Test
    fun criticizedFashionAndStudyItemsUseRealObjectSilhouettes() {
        assertEquals("fashion_shaving_foam", multiLeafIconKindFor(item("fashion", "剃须泡沫")))
        assertEquals("skirt", multiLeafIconKindFor(item("fashion", "裙子")))
        assertEquals("underwear", multiLeafIconKindFor(item("fashion", "内裤")))
        assertEquals("study_notebook", multiLeafIconKindFor(item("study", "笔记本")))
        assertEquals("study_folder", multiLeafIconKindFor(item("study", "文件夹")))
        assertEquals("study_stapler", multiLeafIconKindFor(item("study", "订书机")))
        assertEquals("study_compass", multiLeafIconKindFor(item("study", "圆规")))
        assertEquals("study_protractor", multiLeafIconKindFor(item("study", "量角器")))
        assertEquals("study_pencil", multiLeafIconKindFor(item("study", "铅笔")))
        assertEquals("study_tutorial_books", multiLeafIconKindFor(item("study", "教辅")))
        assertEquals("study_exam_paper", multiLeafIconKindFor(item("study", "试卷")))
        assertEquals("study_label_strip", multiLeafIconKindFor(item("study", "标签纸")))
        assertEquals("study_training_school", multiLeafIconKindFor(item("study", "培训班")))
        assertEquals("study_registration_fee", multiLeafIconKindFor(item("study", "报名费")))
        assertEquals("fashion_coat", multiLeafIconKindFor(item("fashion", "外套")))
        assertEquals("fashion_sweater", multiLeafIconKindFor(item("fashion", "毛衣")))
        assertEquals("shower_gel", multiLeafIconKindFor(item("home_daily", "沐浴露")))
        assertEquals("conditioner", multiLeafIconKindFor(item("home_daily", "护发素")))
        assertEquals("housing_carpet", multiLeafIconKindFor(item("housing", "地毯")))
        assertEquals("unclog", multiLeafIconKindFor(item("housing", "疏通")))
        assertEquals("access_card", multiLeafIconKindFor(item("housing", "门禁卡")))
        assertEquals("shrimp", multiLeafIconKindFor(item("fresh", "鲜虾")))
        assertEquals("crab", multiLeafIconKindFor(item("fresh", "螃蟹")))
        assertEquals("fresh_tofu", multiLeafIconKindFor(item("fresh", "豆腐")))
        assertEquals("noodle_cup", multiLeafIconKindFor(item("groceries", "方便面")))
        assertEquals("icecream", multiLeafIconKindFor(item("drinks", "冰淇淋")))
    }

    @Test
    fun requestedEverydayGroupsUseSemanticShapesInsteadOfGenericFallbacks() {
        val genericKinds = setOf("vehicle", "hotel", "device", "cable", "printer", "medical", "medicine", "fitness")
        listOf("travel", "digital", "health").forEach { group ->
            val kinds = allMultiExpenseItems.filter { it.groupId == group }.map(::multiLeafIconKindFor)
            assertTrue("$group still contains a generic fallback", kinds.none(genericKinds::contains))
        }
        assertEquals("travel_hotel", multiLeafIconKindFor(item("travel", "酒店")))
        assertEquals("fashion_haircut", multiLeafIconKindFor(item("fashion", "理发")))
        assertEquals("fashion_hairdye", multiLeafIconKindFor(item("fashion", "烫染")))
        assertEquals("home_laundry_pods", multiLeafIconKindFor(item("home_daily", "洗衣凝珠")))
        assertEquals("home_condom", multiLeafIconKindFor(item("home_daily", "保护套")))
        assertEquals("health_tooth", multiLeafIconKindFor(item("health", "牙科")))
        assertEquals("digital_camera", multiLeafIconKindFor(item("digital", "相机")))
    }

    @Test
    fun requestedHouseholdAndFreshItemsHaveDistinctObjectShapes() {
        val householdLabels = listOf(
            "纸巾", "厨房纸", "湿巾", "拖把", "扫帚", "簸箕", "抹布", "钢丝球", "马桶刷",
            "收纳盒", "收纳箱", "衣架", "晾衣架", "挂钩", "螺丝刀", "扳手", "衣领净"
        )
        val householdKinds = householdLabels.map { multiLeafIconKindFor(item("home_daily", it)) }
        assertEquals(householdKinds.size, householdKinds.toSet().size)
        val freshLabels = listOf("白菜", "生菜", "油麦菜", "空心菜", "芹菜", "韭菜", "香菇", "金针菇", "豆腐", "腐竹", "千张")
        val freshKinds = freshLabels.map { multiLeafIconKindFor(item("fresh", it)) }
        assertEquals(freshKinds.size, freshKinds.toSet().size)
        assertTrue(allMultiExpenseItems.none { it.label == "棉柔巾" })
    }

    @Test
    fun latestHouseholdFeedbackLabelsUseRecognizableDistinctObjects() {
        val kinds = listOf("床单", "被套", "坐垫", "桶盆", "伞", "眼罩")
            .map { multiLeafIconKindFor(item("home_daily", it)) }
        assertEquals(
            listOf("home_bedsheet", "home_duvet_cover", "home_cushion", "home_bucket_basin", "home_umbrella", "home_eye_mask"),
            kinds
        )
        assertEquals(kinds.size, kinds.toSet().size)
    }

    @Test
    fun everySubscriptionUsesADifferentSemanticShape() {
        val subscriptionItems = allMultiExpenseItems.filter { it.groupId == "subscriptions" }
        val kinds = subscriptionItems.map(::multiLeafIconKindFor)
        assertEquals(subscriptionItems.size, kinds.toSet().size)
        assertTrue(kinds.containsAll(listOf("gpt", "api", "video_player", "music_stream", "game_subscription", "cloud_drive", "app", "software_buyout", "subscription_other")))
    }

    @Test
    fun everyStudyItemUsesAnObjectFirstSemanticDrawing() {
        val studyKinds = allMultiExpenseItems.filter { it.groupId == "study" }.map(::multiLeafIconKindFor)
        assertTrue(studyKinds.all(studySemanticLeafKinds::contains))
        assertEquals(studyKinds.size, studyKinds.toSet().size)
    }

    @Test
    fun criticizedGroupsNoLongerReuseTheSameShape() {
        listOf("social", "pets", "finance", "entertainment", "misc").forEach { group ->
            val items = allMultiExpenseItems.filter { it.groupId == group }
            val kinds = items.map(::multiLeafIconKindFor)
            assertEquals("$group still contains duplicate silhouettes", items.size, kinds.toSet().size)
        }
        assertEquals("api", multiLeafIconKindFor(item("subscriptions", "API调用")))
        assertEquals("chicken", multiLeafIconKindFor(item("meals", "炸鸡")))
        assertEquals("fries", multiLeafIconKindFor(item("meals", "薯条")))
        assertEquals("social_red_packet", multiLeafIconKindFor(item("social", "压岁钱")))
        assertEquals("social_family_meal", multiLeafIconKindFor(item("social", "家庭聚餐")))
        assertEquals("social_flowers", multiLeafIconKindFor(item("social", "鲜花")))
        assertEquals("travel_change_fee", multiLeafIconKindFor(item("travel", "改签费")))
        assertEquals("travel_refund_fee", multiLeafIconKindFor(item("travel", "退票费")))
    }

    @Test
    fun transitTicketsCardsAndShippingUseDistinctRecognizableKinds() {
        val transitLabels = listOf("地铁", "公交", "火车", "高铁", "飞机", "客车", "改签费", "退票费")
        val transitKinds = transitLabels.map { multiLeafIconKindFor(item("travel", it)) }
        assertEquals(
            listOf(
                "travel_metro", "travel_bus", "travel_train", "travel_highspeed",
                "travel_plane", "travel_coach", "travel_change_fee", "travel_refund_fee"
            ),
            transitKinds
        )
        assertEquals(transitKinds.size, transitKinds.toSet().size)

        assertEquals("travel_bus_card", multiLeafIconKindFor(item("travel", "公交卡")))
        assertEquals("travel_metro_card", multiLeafIconKindFor(item("travel", "地铁卡")))
        assertEquals("shipping_fee", multiLeafIconKindFor(item("misc", "快递运费")))

        // Historical persisted labels continue to resolve to the redesigned objects.
        assertEquals("travel_highspeed", multiLeafIconKindFor(MultiExpenseItem("travel", "高铁票")))
        assertEquals("travel_train", multiLeafIconKindFor(MultiExpenseItem("travel", "火车票")))
        assertEquals("travel_plane", multiLeafIconKindFor(MultiExpenseItem("travel", "飞机票")))
        assertEquals("travel_coach", multiLeafIconKindFor(MultiExpenseItem("travel", "客车票")))
        assertEquals("travel_refund_fee", multiLeafIconKindFor(MultiExpenseItem("travel", "退款手续费")))
    }

    @Test
    fun digitalCasesFilmsAndStandsUseDifferentObjectSilhouettes() {
        val casesAndFilms = listOf("手机壳", "平板壳", "手机膜", "电脑膜")
            .map { multiLeafIconKindFor(item("digital", it)) }
        assertEquals(
            listOf("digital_phone_case", "digital_tablet_case", "digital_phone_film", "digital_computer_film"),
            casesAndFilms
        )
        assertEquals(casesAndFilms.size, casesAndFilms.toSet().size)

        val stands = listOf("手机支架", "平板支架", "电脑支架")
            .map { multiLeafIconKindFor(item("digital", it)) }
        assertEquals(
            listOf("digital_phone_stand", "digital_tablet_stand", "digital_computer_stand"),
            stands
        )
        assertEquals(stands.size, stands.toSet().size)
        assertEquals("digital_laptop", multiLeafIconKindFor(item("digital", "电脑")))
        assertEquals("digital_mousepad", multiLeafIconKindFor(item("digital", "鼠标垫")))
        assertEquals("digital_usb", multiLeafIconKindFor(item("digital", "U盘")))
        assertEquals("digital_ink", multiLeafIconKindFor(item("digital", "墨盒")))
        assertEquals("fashion_lotion", multiLeafIconKindFor(item("fashion", "水乳")))
        assertEquals("fashion_nail_polish", multiLeafIconKindFor(item("fashion", "指甲油")))
        assertEquals("digital_watch_strap", multiLeafIconKindFor(item("digital", "表带")))
        assertTrue(allMultiExpenseItems.none { it.id == "multi:digital:笔记本支架" })
    }

    @Test
    fun criticizedDigitalPairsUseDifferentRealWorldSilhouettes() {
        assertEquals(
            listOf("digital_charger", "digital_carcharger"),
            listOf("充电器", "车充").map { multiLeafIconKindFor(item("digital", it)) }
        )
        assertEquals(
            listOf("digital_drive", "digital_external_drive"),
            listOf("硬盘", "移动硬盘").map { multiLeafIconKindFor(item("digital", it)) }
        )
        assertEquals(
            listOf("digital_broadband", "digital_router"),
            listOf("宽带", "路由器").map { multiLeafIconKindFor(item("digital", it)) }
        )
        assertEquals(
            listOf("digital_a4_paper", "digital_photo_paper", "digital_label_paper"),
            listOf("A4纸", "相纸", "标签纸").map { multiLeafIconKindFor(item("digital", it)) }
        )
    }

    @Test
    fun roundThreeRequestedLabelsUseDistinctRealWorldSilhouettes() {
        fun kind(group: String, label: String) = multiLeafIconKindFor(MultiExpenseItem(group, label))

        val fashion = listOf("外套", "毛衣", "罩衫", "睡裙", "马甲", "睡衣", "羽绒服", "鞋子")
            .map { kind("fashion", it) }
        assertEquals(
            listOf("fashion_coat", "fashion_sweater", "fashion_blouse", "fashion_nightdress", "fashion_vest", "fashion_pajamas", "fashion_down_coat", "fashion_shoes"),
            fashion
        )
        assertEquals(fashion.size, fashion.toSet().size)

        val groceries = listOf("芝士", "大米", "面条", "麦片", "芝麻", "白醋", "抽纸盒", "低筋粉", "锅盖", "食品夹", "收纳架")
            .map { kind("groceries", it) }
        assertEquals(groceries.size, groceries.toSet().size)
        assertTrue(groceries.all(everydaySemanticLeafKinds::contains))

        val fresh = listOf("柠檬", "榴莲", "番茄", "茄子", "青菜", "辣椒")
            .map { kind("fresh", it) }
        assertEquals(fresh.size, fresh.toSet().size)
        assertTrue(fresh.all(everydaySemanticLeafKinds::contains))

        val home = listOf("餐盘", "碟子", "炉子", "刮勺", "餐具")
            .map { kind("home_daily", it) }
        assertEquals(home.size, home.toSet().size)
        assertTrue(home.all(everydaySemanticLeafKinds::contains))
        assertEquals("oden", kind("meals", "关东煮"))
        assertEquals("tissue_box", kind("groceries", "纸巾"))
        assertEquals("home_tissue", kind("home_daily", "纸巾"))
        assertEquals("home_tissue", kind("home_daily", "抽纸"))
    }

    @Test
    fun newMealsAndAppliancesUseDistinctRealWorldSilhouettes() {
        val mealLabels = listOf("麻辣烫", "火锅", "炸鸡", "烤鸭", "烤肉", "烤鱼", "家常餐", "卤菜")
        val mealKinds = mealLabels.map { multiLeafIconKindFor(item("meals", it)) }
        assertEquals(
            listOf("malatang", "hotpot", "chicken", "roast_duck", "roast_meat", "grilled_fish", "home_meal", "deli_plate"),
            mealKinds
        )
        assertEquals(mealKinds.size, mealKinds.toSet().size)

        val applianceLabels = listOf(
            "洗衣机", "烘干机", "空气炸锅", "吸尘器", "除螨仪", "电风扇", "电瓶", "画",
            "鞋柜", "书架", "置物架", "电视柜", "插排", "插座", "其他家电"
        )
        val applianceKinds = applianceLabels.map { multiLeafIconKindFor(item("appliances", it)) }
        assertEquals(
            listOf(
                "washer", "dryer", "air_fryer", "vacuum", "mite_vacuum", "electric_fan", "battery", "wall_art",
                "shoe_cabinet", "bookshelf", "storage_shelf", "tv_cabinet", "power_strip", "socket", "other_appliance"
            ),
            applianceKinds
        )
        assertEquals(applianceKinds.size, applianceKinds.toSet().size)
    }

    @Test
    fun criticizedAppliancesUseDedicatedNonInterchangeableSilhouettes() {
        val labels = listOf(
            "衣柜", "桌子", "灯", "台灯", "热水器", "床垫", "电煮锅", "高压锅", "油烟机", "燃气灶"
        )
        val kinds = labels.map { multiLeafIconKindFor(item("appliances", it)) }

        assertEquals(
            listOf(
                "wardrobe", "table", "light_fixture", "table_lamp", "water_heater",
                "mattress", "electric_pot", "pressure_cooker", "range_hood", "gas_stove"
            ),
            kinds
        )
        assertEquals(kinds.size, kinds.toSet().size)
        assertEquals("light_fixture", multiLeafIconKindFor(MultiExpenseItem("appliances", "灯泡")))
    }

    @Test
    fun otherUseAndNewFruitsUseRequestedDistinctIcons() {
        fun kind(group: String, label: String) =
            multiLeafIconKindFor(MultiExpenseItem(group, label))

        assertEquals("groceries_other_use", kind("groceries", "其他用品"))
        assertEquals("groceries_other_use", kind("groceries", "其他用"))
        // Keep old persisted data visually compatible after the label migration.
        assertEquals("groceries_other_use", kind("groceries", "其他百货"))

        val fruitKinds = listOf("葡萄", "提子", "菠萝", "菠萝蜜")
            .map { kind("fresh", it) }
        assertEquals(
            listOf("grapes", "fruit_green_grapes", "fruit_pineapple", "fruit_jackfruit"),
            fruitKinds
        )
        assertEquals(fruitKinds.size, fruitKinds.toSet().size)
        assertTrue(fruitKinds.drop(1).all(everydaySemanticLeafKinds::contains))
        assertEquals("fruit_jackfruit", kind("fresh", "波罗蜜"))
    }

    @Test
    fun freshTofuMushroomAndOtherProduceHaveDedicatedIcons() {
        fun kind(label: String) = multiLeafIconKindFor(MultiExpenseItem("fresh", label))

        val kinds = listOf("豆腐", "香菇", "蘑菇", "其他生鲜").map(::kind)
        assertEquals(
            listOf("fresh_tofu", "fresh_shiitake", "fresh_mushroom", "fresh_other"),
            kinds
        )
        assertEquals(kinds.size, kinds.toSet().size)
        assertTrue(kinds.all(everydaySemanticLeafKinds::contains))
    }

    @Test
    fun beerUsesItsOwnSemanticRealWorldIcon() {
        val beer = multiLeafIconKindFor(MultiExpenseItem("groceries", "啤酒"))

        assertEquals("groceries_beer", beer)
        assertTrue(beer in everydaySemanticLeafKinds)
        assertTrue(beer !in setOf("bottle", "can", "drink_box", "groceries_other_use"))
    }

    @Test
    fun bottledDrinkIsDistinctAndMilkKeepsTheMilkCaseIcon() {
        val drink = multiLeafIconKindFor(MultiExpenseItem("groceries", "饮料"))
        val milk = multiLeafIconKindFor(MultiExpenseItem("groceries", "牛奶"))

        assertEquals("groceries_bottled_drink", drink)
        assertTrue(drink in everydaySemanticLeafKinds)
        assertTrue(drink !in setOf("bottle", "drink_box", "milk_carton", "milk_case"))
        assertEquals("milk_case", milk)
    }
}
