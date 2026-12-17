package icu.freefeng.singleentry.ui.screens

import icu.freefeng.singleentry.data.allMultiExpenseItems
import icu.freefeng.singleentry.data.classifyMultiExpenseLeaves
import icu.freefeng.singleentry.data.MultiExpenseItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiLevelLeafIconsTest {
    @Test fun specificFoodAndCookwareTitlesUseTheirOwnIllustrations() {
        mapOf(
            "瓦味鸡爪" to "snack_packaged_claw",
            "佤味鸡翅尖" to "snack_packaged_wing",
            "泡椒凤爪" to "snack_chicken_feet",
            "铁锅" to "home_item_pan",
            "盐" to "grocery_salt"
        ).forEach { (title, expected) ->
            val id = classifyMultiExpenseLeaves(title).single()
            assertEquals(title, expected, multiLeafIconKindFor(allMultiExpenseItems.single { it.id == id }))
            assertTrue(expected in illustratedCategoryMarkerKinds)
        }
    }

    @Test fun betaTwelveLeavesUseDistinctObjectDrawings() {
        val addedKinds = allMultiExpenseItems.mapNotNull(::latestLeafIconKind)
        assertEquals(16, addedKinds.size)
        assertEquals(addedKinds.size, addedKinds.toSet().size)
        assertEquals(latestLeafIconKinds, addedKinds.toSet())
        assertEquals("subscription_item_book_reading", multiLeafIconKindFor(MultiExpenseItem("subscriptions", "网文订阅")))
    }

    @Test fun stickerHasItsOwnSemanticDrawing() {
        assertEquals("home_item_sticker", multiLeafIconKindFor(MultiExpenseItem("home_daily", "贴纸")))
        assertTrue("home_item_sticker" in illustratedCategoryMarkerKinds)
    }
    private fun item(group: String, label: String) =
        allMultiExpenseItems.first { it.groupId == group && it.label == label }

    @Test
    fun everyFashionAndPetLeafHasItsOwnFilledIllustration() {
        listOf("fashion" to 47, "pets" to 26).forEach { (group, count) ->
            val kinds = allMultiExpenseItems.filter { it.groupId == group }.map(::multiLeafIconKindFor)
            assertEquals(count, kinds.size)
            assertEquals("$group still shares a silhouette", count, kinds.toSet().size)
            assertTrue("$group still relies on fallback artwork", kinds.all(illustratedCategoryMarkerKinds::contains))
            assertTrue(kinds.none { it.endsWith("_group") })
        }
        assertTrue(illustratedCategoryMarkerKinds.containsAll(listOf("fashion_group", "pets_group")))
    }

    @Test
    fun legacyExpenseMarkersUseTheCurrentCatalog() {
        assertEquals("expense:multi-group:fashion", expenseCuteMarkerKey("clothing"))
        assertEquals("expense:multi-group:meals", expenseCuteMarkerKey("meal"))
        val leaf = item("fashion", "帽子")
        assertEquals("expense:${leaf.id}", expenseCuteMarkerKey(leaf.id))
    }

    @Test
    fun sodaAndEnergyDrinksUseDistinctIllustrations() {
        val soda = multiLeafIconKindFor(item("drinks", "碳酸饮料"))
        val energy = multiLeafIconKindFor(item("drinks", "功能饮料"))

        assertEquals("drink_soda_bottle", soda)
        assertEquals("drink_energy_can", energy)
        assertTrue(illustratedCategoryMarkerKinds.containsAll(listOf(soda, energy)))
    }

    @Test
    fun healthcareHouseholdAppliancesAndGroceryLeavesUseTheirOwnColoredArt() {
        val expected = mapOf("health" to 30, "home_daily" to 86, "appliances" to 46, "groceries" to 89)
        val art = healthIllustrations + homeIllustrations + applianceIllustrations + groceryIllustrations +
            specificIllustrations + savorySnackIllustrations + sweetSnackIllustrations + coverageIllustrations +
            goodsAuditIllustrations + serviceIllustrations
        expected.forEach { (group, count) ->
            val selected = allMultiExpenseItems.filter { it.groupId == group }.map(::multiLeafIconKindFor)
            assertEquals(count, selected.size)
            assertEquals("Repeated drawing in $group", count, selected.toSet().size)
            assertTrue(selected.all { kind ->
                !kind.endsWith("_group") && art[kind]?.any { it.fill.alpha == 1f } == true
            })
        }
        assertEquals("grocery_rice_noodle_bowl", multiLeafIconKindFor(item("groceries", "米线")))
        assertEquals("grocery_rice_vermicelli", multiLeafIconKindFor(item("groceries", "米粉")))
        assertEquals("appliance_item_electric_blanket", multiLeafIconKindFor(item("appliances", "电热毯")))
        assertEquals("health_medicine", multiLeafIconKindFor(MultiExpenseItem("health", "感冒药")))
        assertEquals("health_eye", multiLeafIconKindFor(item("health", "眼药水")))
        assertTrue(illustratedCategoryMarkerKinds.containsAll(listOf("health_group", "home_group", "appliance_group", "grocery_group")))
    }

    @Test
    fun newlyAddedLabelsUseTheirOwnArtworkWithoutReplacingNearbyTags() {
        val newKinds = specificIllustrationKinds.flatMap { (group, labels) ->
            labels.map { (label, expected) ->
                val kind = multiLeafIconKindFor(item(group, label))
                val effectiveKind = refinementIllustrationKinds[group]?.get(label)
                    ?: digitalIllustrationKinds[label]?.takeIf { group == "digital" }
                    ?: expected
                assertEquals(effectiveKind, kind)
                kind
            }
        }
        assertEquals(14, newKinds.toSet().size)
        assertTrue(newKinds.all(illustratedCategoryMarkerKinds::contains))
        assertTrue(multiLeafIconKindFor(item("meals", "麻辣烫")) !in newKinds)
        val spicy = listOf("辣条", "素毛肚", "魔芋零食").map { multiLeafIconKindFor(item("groceries", it)) }
        assertEquals(3, spicy.toSet().size)
        assertTrue(spicy.all(illustratedCategoryMarkerKinds::contains))
    }

    @Test
    fun housingFinanceEntertainmentAndDigitalUseDistinctColoredIllustrations() {
        val expected = mapOf("housing" to 22, "finance" to 13, "entertainment" to 27, "digital" to 54)
        val drawings = housingIllustrations + financeIllustrations + entertainmentIllustrations + digitalIllustrations +
            goodsAuditIllustrations + serviceIllustrations
        expected.forEach { (group, count) ->
            val kinds = allMultiExpenseItems.filter { it.groupId == group }.map(::multiLeafIconKindFor)
            assertEquals(count, kinds.size)
            assertEquals(count, kinds.toSet().size)
            assertTrue(kinds.all { kind -> drawings[kind]?.any { layer -> layer.fill.alpha == 1f } == true })
        }
        assertTrue(illustratedCategoryMarkerKinds.containsAll(listOf("housing_group", "finance_group", "entertainment_group", "digital_group")))
        assertEquals("refined_summer_cover_up", multiLeafIconKindFor(item("fashion", "罩衫")))
        assertEquals("refined_camisole", multiLeafIconKindFor(item("fashion", "内衣")))
        assertEquals("refined_liangpi_ribbons", multiLeafIconKindFor(item("meals", "凉皮")))
        coverageIllustrationKinds.forEach { (group, labels) ->
            labels.forEach { (label, expectedKind) ->
                assertEquals(expectedKind, multiLeafIconKindFor(item(group, label)))
            }
        }
    }

    @Test
    fun everyLeafHasAUniqueVisualFingerprint() {
        val fingerprints = allMultiExpenseItems.map(::multiLeafVisualFingerprint)
        assertEquals(allMultiExpenseItems.size, fingerprints.toSet().size)
    }

    @Test
    fun criticizedFashionAndStudyItemsUseRealObjectSilhouettes() {
        assertEquals("fashion_shaving_foam", multiLeafIconKindFor(item("fashion", "剃须泡沫")))
        assertEquals("fashion_skirt", multiLeafIconKindFor(item("fashion", "裙子")))
        assertEquals("fashion_underwear", multiLeafIconKindFor(item("fashion", "内裤")))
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
        assertEquals("home_item_body_wash", multiLeafIconKindFor(item("home_daily", "沐浴露")))
        assertEquals("home_item_conditioner", multiLeafIconKindFor(item("home_daily", "护发素")))
        assertEquals("housing_item_rolled_rug", multiLeafIconKindFor(item("housing", "地毯")))
        assertEquals("housing_item_plunger", multiLeafIconKindFor(item("housing", "疏通")))
        assertEquals("housing_item_access_card", multiLeafIconKindFor(item("housing", "门禁卡")))
        assertEquals("fresh_item_shrimp", multiLeafIconKindFor(item("fresh", "鲜虾")))
        assertEquals("fresh_item_crab", multiLeafIconKindFor(item("fresh", "螃蟹")))
        assertEquals("fresh_item_tofu", multiLeafIconKindFor(item("fresh", "豆腐")))
        assertEquals("grocery_instant_noodles", multiLeafIconKindFor(item("groceries", "方便面")))
        assertEquals("drink_ice_cream", multiLeafIconKindFor(item("drinks", "冰淇淋")))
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
        assertEquals("home_item_detergent_pods", multiLeafIconKindFor(item("home_daily", "洗衣凝珠")))
        assertEquals("home_item_protective_sleeve", multiLeafIconKindFor(item("home_daily", "保护套")))
        assertEquals("health_tooth", multiLeafIconKindFor(item("health", "牙科")))
        assertEquals("digital_item_camera", multiLeafIconKindFor(item("digital", "相机")))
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
    fun everyFreshProduceUsesItsOwnIllustratedSubject() {
        val kinds = allMultiExpenseItems.filter { it.groupId == "fresh" }.map(::multiLeafIconKindFor)

        assertEquals(89, kinds.size)
        assertEquals(kinds.size, kinds.toSet().size)
        assertTrue(kinds.all { it in freshIllustrations || it in goodsAuditIllustrations })
        assertTrue("fresh_group" in illustratedCategoryMarkerKinds)
        assertEquals("fresh_item_potato", multiLeafIconKindFor(item("fresh", "土豆")))
    }

    @Test
    fun latestHouseholdFeedbackLabelsUseRecognizableDistinctObjects() {
        val kinds = listOf("床单", "被套", "坐垫", "桶盆", "伞", "眼罩")
            .map { multiLeafIconKindFor(item("home_daily", it)) }
        assertEquals(
            listOf("home_item_bed_sheet", "home_item_duvet_cover", "home_item_seat_cushion", "home_item_bucket_basin", "home_item_umbrella", "home_item_sleep_mask"),
            kinds
        )
        assertEquals(kinds.size, kinds.toSet().size)
    }

    @Test
    fun everySubscriptionUsesADifferentSemanticShape() {
        val subscriptionItems = allMultiExpenseItems.filter { it.groupId == "subscriptions" }
        val kinds = subscriptionItems.map(::multiLeafIconKindFor)
        assertEquals(21, subscriptionItems.size)
        assertEquals(subscriptionItems.size, kinds.toSet().size)
        assertEquals(subscriptionIllustrationKinds.values.toSet(), kinds.toSet())
        assertTrue(illustratedCategoryMarkerKinds.containsAll(kinds + "subscription_group"))
        assertEquals("subscription_item_ai_chip", multiLeafIconKindFor(item("subscriptions", "AI订阅")))
        assertEquals("subscription_item_game_calendar", multiLeafIconKindFor(item("subscriptions", "游戏月卡")))
        assertEquals("subscription_item_game_library", multiLeafIconKindFor(item("subscriptions", "游戏订阅")))
    }

    @Test
    fun drinksStudyAndSocialLeavesAllUseDistinctColoredIllustrations() {
        val expectedCounts = mapOf("drinks" to 25, "study" to 55, "social" to 19)
        val illustrations = drinkIllustrations + studyIllustrations + socialIllustrations + specificIllustrations +
            coverageIllustrations + groceryIllustrations + goodsAuditIllustrations + serviceIllustrations
        expectedCounts.forEach { (group, count) ->
            val kinds = allMultiExpenseItems.filter { it.groupId == group }.map(::multiLeafIconKindFor)
            assertEquals(count, kinds.size)
            assertEquals("$group still shares a leaf illustration", count, kinds.toSet().size)
            assertTrue("$group fell back to a group icon", kinds.none { it.endsWith("_group") })
            assertTrue(kinds.all { kind ->
                illustrations[kind]?.any { layer -> layer.fill.alpha == 1f } == true
            })
        }
        assertTrue(illustratedCategoryMarkerKinds.containsAll(listOf("drink_group", "study_group", "social_group")))
    }

    @Test
    fun criticizedGroupsNoLongerReuseTheSameShape() {
        listOf("social", "pets", "finance", "entertainment", "misc").forEach { group ->
            val items = allMultiExpenseItems.filter { it.groupId == group }
            val kinds = items.map(::multiLeafIconKindFor)
            assertEquals("$group still contains duplicate silhouettes", items.size, kinds.toSet().size)
        }
        assertEquals("subscription_item_api_connectors", multiLeafIconKindFor(item("subscriptions", "API调用")))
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
        assertEquals("misc_item_parcel_truck", multiLeafIconKindFor(item("misc", "快递运费")))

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
            listOf("digital_item_phone_case", "digital_item_tablet_folio", "digital_item_phone_film", "digital_item_computer_film"),
            casesAndFilms
        )
        assertEquals(casesAndFilms.size, casesAndFilms.toSet().size)

        val stands = listOf("手机支架", "平板支架", "电脑支架")
            .map { multiLeafIconKindFor(item("digital", it)) }
        assertEquals(
            listOf("digital_item_phone_stand", "digital_item_tablet_stand", "digital_item_laptop_riser"),
            stands
        )
        assertEquals(stands.size, stands.toSet().size)
        assertEquals("digital_item_computer", multiLeafIconKindFor(item("digital", "电脑")))
        assertEquals("digital_item_mouse_pad", multiLeafIconKindFor(item("digital", "鼠标垫")))
        assertEquals("digital_item_usb_drive", multiLeafIconKindFor(item("digital", "U盘")))
        assertEquals("digital_item_ink_cartridge", multiLeafIconKindFor(item("digital", "墨盒")))
        assertEquals("fashion_lotion", multiLeafIconKindFor(item("fashion", "水乳")))
        assertEquals("fashion_nail_polish", multiLeafIconKindFor(item("fashion", "指甲油")))
        assertEquals("digital_item_watch_strap", multiLeafIconKindFor(item("digital", "表带")))
        assertTrue(allMultiExpenseItems.none { it.id == "multi:digital:笔记本支架" })
    }

    @Test
    fun criticizedDigitalPairsUseDifferentRealWorldSilhouettes() {
        assertEquals(
            listOf("digital_item_charger", "digital_item_car_charger"),
            listOf("充电器", "车充").map { multiLeafIconKindFor(item("digital", it)) }
        )
        assertEquals(
            listOf("digital_item_hard_drive", "digital_item_portable_drive"),
            listOf("硬盘", "移动硬盘").map { multiLeafIconKindFor(item("digital", it)) }
        )
        assertEquals(
            listOf("digital_item_fiber_service", "digital_item_router"),
            listOf("宽带", "路由器").map { multiLeafIconKindFor(item("digital", it)) }
        )
        assertEquals(
            listOf("digital_item_a4_paper", "digital_item_photo_paper", "digital_item_label_paper"),
            listOf("A4纸", "相纸", "标签纸").map { multiLeafIconKindFor(item("digital", it)) }
        )
    }

    @Test
    fun roundThreeRequestedLabelsUseDistinctRealWorldSilhouettes() {
        fun kind(group: String, label: String) = multiLeafIconKindFor(MultiExpenseItem(group, label))

        val fashion = listOf("外套", "毛衣", "罩衫", "睡裙", "马甲", "睡衣", "羽绒服", "鞋子")
            .map { kind("fashion", it) }
        assertEquals(
            listOf("fashion_coat", "fashion_sweater", "refined_summer_cover_up", "fashion_nightdress", "fashion_vest", "fashion_pajamas", "fashion_down_coat", "fashion_shoes"),
            fashion
        )
        assertEquals(fashion.size, fashion.toSet().size)

        val groceries = listOf("芝士", "大米", "面条", "麦片", "芝麻", "白醋", "抽纸盒", "低筋粉", "锅盖", "食品夹", "收纳架")
            .map { kind("groceries", it) }
        assertEquals(groceries.size, groceries.toSet().size)
        assertTrue(groceries.all(illustratedCategoryMarkerKinds::contains))

        val fresh = listOf("柠檬", "榴莲", "番茄", "茄子", "青菜", "辣椒")
            .map { kind("fresh", it) }
        assertEquals(fresh.size, fresh.toSet().size)
        assertTrue(fresh.all(illustratedCategoryMarkerKinds::contains))

        val home = listOf("餐盘", "碟子", "炉子", "刮勺", "餐具")
            .map { kind("home_daily", it) }
        assertEquals(home.size, home.toSet().size)
        assertTrue(home.all(illustratedCategoryMarkerKinds::contains))
        assertEquals("oden", kind("meals", "关东煮"))
        assertEquals("grocery_pocket_tissues", kind("groceries", "纸巾"))
        assertEquals("home_item_tissue_box", kind("home_daily", "纸巾"))
        assertEquals("home_item_tissue_box", kind("home_daily", "抽纸"))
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
                "appliance_item_washing_machine", "appliance_item_dryer", "appliance_item_air_fryer", "appliance_item_vacuum", "appliance_item_mite_vacuum", "appliance_item_fan", "appliance_item_accumulator", "appliance_item_wall_art",
                "appliance_item_shoe_cabinet", "appliance_item_bookcase", "appliance_item_utility_shelves", "appliance_item_tv_console", "appliance_item_power_strip", "appliance_item_wall_socket", "appliance_item_toaster"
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
                "appliance_item_wardrobe", "appliance_item_table", "appliance_item_light_bulb", "appliance_item_desk_lamp", "appliance_item_water_heater",
                "appliance_item_mattress", "appliance_item_electric_hotpot", "appliance_item_pressure_cooker", "appliance_item_hood", "appliance_item_gas_stove"
            ),
            kinds
        )
        assertEquals(kinds.size, kinds.toSet().size)
        assertEquals("appliance_item_light_bulb", multiLeafIconKindFor(MultiExpenseItem("appliances", "灯泡")))
    }

    @Test
    fun otherUseAndNewFruitsUseRequestedDistinctIcons() {
        fun kind(group: String, label: String) =
            multiLeafIconKindFor(MultiExpenseItem(group, label))

        assertEquals("grocery_other_use", kind("groceries", "其他用品"))
        assertEquals("grocery_other_use", kind("groceries", "其他用"))
        // Keep old persisted data visually compatible after the label migration.
        assertEquals("grocery_other_use", kind("groceries", "其他百货"))

        val fruitKinds = listOf("葡萄", "提子", "菠萝", "菠萝蜜")
            .map { kind("fresh", it) }
        assertEquals(
            listOf("fresh_item_grapes", "fresh_item_green_grapes", "fresh_item_pineapple", "fresh_item_jackfruit"),
            fruitKinds
        )
        assertEquals(fruitKinds.size, fruitKinds.toSet().size)
        assertTrue(fruitKinds.all(illustratedCategoryMarkerKinds::contains))
        assertEquals("fresh_item_jackfruit", kind("fresh", "波罗蜜"))
    }

    @Test
    fun freshTofuMushroomAndOtherProduceHaveDedicatedIcons() {
        fun kind(label: String) = multiLeafIconKindFor(MultiExpenseItem("fresh", label))

        val kinds = listOf("豆腐", "香菇", "蘑菇", "其他生鲜").map(::kind)
        assertEquals(
            listOf("fresh_item_tofu", "fresh_item_shiitake", "fresh_item_mushroom", "fresh_item_produce_crate"),
            kinds
        )
        assertEquals(kinds.size, kinds.toSet().size)
        assertTrue(kinds.all(illustratedCategoryMarkerKinds::contains))
    }

    @Test
    fun beerUsesItsOwnSemanticRealWorldIcon() {
        val beer = multiLeafIconKindFor(MultiExpenseItem("groceries", "啤酒"))

        assertEquals("grocery_beer", beer)
        assertTrue(beer in illustratedCategoryMarkerKinds)
        assertTrue(beer !in setOf("bottle", "can", "drink_box", "groceries_other_use"))
    }

    @Test
    fun bottledDrinkIsDistinctAndMilkKeepsTheMilkCaseIcon() {
        val drink = multiLeafIconKindFor(MultiExpenseItem("groceries", "饮料"))
        val milk = multiLeafIconKindFor(MultiExpenseItem("groceries", "牛奶"))

        assertEquals("grocery_bottled_drink", drink)
        assertTrue(drink in illustratedCategoryMarkerKinds)
        assertTrue(drink !in setOf("bottle", "drink_box", "milk_carton", "milk_case"))
        assertEquals("grocery_milk_case", milk)
    }
}
