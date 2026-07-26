package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Test

class EntryClassifierTest {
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
