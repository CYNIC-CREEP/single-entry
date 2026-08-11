package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Test

class EntryClassifierTest {
    @Test
    fun markerOrderAndNewIncomeSourcesMatchPickerLayout() {
        assertEquals(
            listOf("meal", "snack", "drink", "grain", "cake", "bread", "fruit"),
            defaultCategories.take(7).map { it.value }
        )
        assertEquals(
            defaultIncomeSources.map { it.label.length }.sorted(),
            defaultIncomeSources.map { it.label.length }
        )
        assertEquals(false, defaultIncomeSources.any { it.value == "part_time" })
        assertEquals(true, defaultIncomeSources.any { it.value == "second_hand" })
        assertEquals("invoice_reimbursement", EntryClassifier.classifyIncome("差旅报销款"))
        assertEquals("entertainment", EntryClassifier.classifyIncome("娱乐收入"))
        assertEquals("salary", EntryClassifier.classifyIncome("周末兼职工资"))
        assertEquals("second_hand", EntryClassifier.classifyIncome("闲鱼卖出二手键盘"))
        assertEquals("工资", incomeSourceOf("part_time")?.label)
    }

    @Test
    fun recognizesNewPreciseMarkersBeforeBroadMealWords() {
        assertEquals("junk_food", EntryClassifier.classifyExpense("无骨鸡爪 19.9"))
        assertEquals("junk_food", EntryClassifier.classifyExpense("泡面 5"))
        assertEquals("skincare", EntryClassifier.classifyExpense("补水面膜 29"))
        assertEquals("tableware", EntryClassifier.classifyExpense("烘焙玻璃杯 3.83"))
        assertEquals("medical", EntryClassifier.classifyExpense("碘伏和棉签 8"))
        assertEquals("digital", EntryClassifier.classifyExpense("无线鼠标 49"))
        assertEquals("clothing", EntryClassifier.classifyExpense("袜子 12"))
        assertEquals("daily", EntryClassifier.classifyExpense("卫生巾 15"))
    }

    @Test
    fun broadFoodAndRestaurantTermsBecomeMeals() {
        assertEquals("meal", EntryClassifier.classifyExpense("卤肉饭17"))
        assertEquals("meal", EntryClassifier.classifyExpense("凉皮 8"))
        assertEquals("meal", EntryClassifier.classifyExpense("KFC 29.9"))
        assertEquals("meal", EntryClassifier.classifyExpense("pizzahut双人餐88"))
    }

    @Test
    fun recognizesNewServiceAndSubscriptionMarkers() {
        assertEquals("haircut", EntryClassifier.classifyExpense("剪发加洗头 35"))
        assertEquals("lottery", EntryClassifier.classifyExpense("刮刮乐 20"))
        assertEquals("vpn", EntryClassifier.classifyExpense("梯子一个月 12"))
        assertEquals("vpn", EntryClassifier.classifyExpense("机场订阅续费 20"))
        assertEquals("shower", EntryClassifier.classifyExpense("澡堂洗澡 8"))
        assertEquals("laundry", EntryClassifier.classifyExpense("洗衣机洗衣服和烘干衣服 10"))
        assertEquals("laundry", EntryClassifier.classifyExpense("干洗外套 28"))
        assertEquals("appliance", EntryClassifier.classifyExpense("购买洗衣机 1999"))
    }

    @Test
    fun recognizesNewHousingClothingAndShoppingMarkers() {
        assertEquals("utilities", EntryClassifier.classifyExpense("七月水电费"))
        assertEquals("housing", EntryClassifier.classifyExpense("本月房租"))
        assertEquals("express", EntryClassifier.classifyExpense("寄件快递费"))
        assertEquals("express", EntryClassifier.classifyExpense("冰箱运费"))
        assertEquals("express", EntryClassifier.classifyExpense("顺丰快递"))
        assertEquals("souvenir", EntryClassifier.classifyExpense("旅行纪念品"))
        assertEquals("accessories", EntryClassifier.classifyExpense("买了一对耳环"))
        assertEquals("hat", EntryClassifier.classifyExpense("渔夫帽"))
        assertEquals("makeup", EntryClassifier.classifyExpense("补货口红和粉底"))
        assertEquals("accessories", EntryClassifier.classifyExpense("买发卡和发箍"))
        assertEquals("health_supplement", EntryClassifier.classifyExpense("复合维生素和鱼油"))
        assertEquals("r18", EntryClassifier.classifyExpense("杜蕾斯安全套"))
        assertEquals("transaction_fee", EntryClassifier.classifyExpense("银行卡手续费"))
        assertEquals("agency_fee", EntryClassifier.classifyExpense("租房中介费"))
        assertEquals("mending", EntryClassifier.classifyExpense("裁缝店缝补裤脚"))
        assertEquals("exam_registration", EntryClassifier.classifyExpense("CET6考试报名费"))
    }

    @Test
    fun recognizesRoundThreeFoodClothingAndHouseholdTerms() {
        assertEquals("grain", EntryClassifier.classifyExpense("买一袋大米"))
        assertEquals("grain", EntryClassifier.classifyExpense("即食燕麦片"))
        assertEquals("snack", EntryClassifier.classifyExpense("奶酪芝士片"))
        assertEquals("fruit", EntryClassifier.classifyExpense("只写买菜"))
        assertEquals("fruit", EntryClassifier.classifyExpense("番茄茄子和青菜"))
        assertEquals("fruit", EntryClassifier.classifyExpense("青提和菠萝"))
        assertEquals("fruit", EntryClassifier.classifyExpense("波罗蜜果肉"))
        assertEquals("clothing", EntryClassifier.classifyExpense("长款羽绒服"))
        assertEquals("clothing", EntryClassifier.classifyExpense("罩衫和睡裙"))
        assertEquals("kitchenware", EntryClassifier.classifyExpense("买锅盖和食品夹"))
        assertEquals("tableware", EntryClassifier.classifyExpense("餐盘碟子和筷子"))
        assertEquals("tissue", EntryClassifier.classifyExpense("盒装抽纸"))
        assertEquals("meal", EntryClassifier.classifyExpense("便利店关东煮"))
        assertEquals("meal", EntryClassifier.classifyExpense("辣椒炒肉"))
        assertEquals("meal", EntryClassifier.classifyExpense("番茄炒蛋"))
        assertEquals("meal", EntryClassifier.classifyExpense("牛肉面"))
    }

    @Test
    fun everyVisibleMarkerHasAnAutomaticRecognitionRuleOrFallback() {
        assertEquals(
            defaultCategories.map { it.value }.toSet() - setOf("income", "other"),
            EntryClassifier.supportedExpenseCategories()
        )
        assertEquals(
            defaultIncomeSources.map { it.value }.toSet() - "other",
            EntryClassifier.supportedIncomeSources()
        )
    }

    @Test
    fun incomeMarkerUsesItsIncomeSourceInsteadOfExpenseCategory() {
        val salary = LedgerEntry(
            title = "七月工资",
            amountCents = 8_000_00,
            type = EntryType.INCOME,
            category = "other",
            incomeSource = "salary"
        )
        val generalIncome = salary.copy(incomeSource = null)
        val otherIncome = salary.copy(incomeSource = "other")

        defaultIncomeSources.forEach { source ->
            val entry = salary.copy(incomeSource = source.value)
            assertEquals(source.emoji, markerEmojiOf(entry))
            assertEquals(source.label, markerLabelOf(entry))
        }
        assertEquals("💼", markerEmojiOf(salary))
        assertEquals("工资", markerLabelOf(salary))
        assertEquals("🌱", markerEmojiOf(generalIncome))
        assertEquals("收入", markerLabelOf(generalIncome))
        assertEquals("💰", markerEmojiOf(otherIncome))
    }
}
