package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MealVehicleCookwareRecognitionTest {
    @Test
    fun cookedDumplingsAndWontonsUseTheirExistingMealTags() {
        listOf("水饺", "煎饺", "蒸饺", "虾仁水饺", "猪肉白菜饺子").forEach { title ->
            assertEquals(title, listOf("multi:meals:饺子"), classifyMultiExpenseLeaves(title))
            assertEquals(title, "meal", EntryClassifier.classifyExpense(title))
        }
        listOf("馄饨", "鲜肉馄饨", "云吞", "雲吞", "抄手").forEach { title ->
            assertEquals(title, "multi:meals:馄饨", classifyMultiExpense(title))
            assertEquals(title, "meal", EntryClassifier.classifyExpense(title))
        }
        assertEquals("multi:meals:锅贴", classifyMultiExpense("锅贴饺"))
    }

    @Test
    fun frozenDumplingsKeepTheGroceryTag() {
        listOf("速冻水饺", "冷冻水饺", "速冻煎饺").forEach { title ->
            assertEquals(title, listOf("multi:groceries:速冻水饺"), classifyMultiExpenseLeaves(title))
            assertEquals(title, "shopping", EntryClassifier.classifyExpense(title))
        }
        assertEquals(
            setOf("multi:groceries:速冻水饺", "multi:meals:饺子"),
            classifyMultiExpenseLeaves("速冻水饺和刚出锅的煎饺").toSet()
        )
    }

    @Test
    fun vehicleChargesNeverBecomeElectricityBillsOrChargerPurchases() {
        listOf("加油", "汽车加油", "摩托车油费", "95号汽油").forEach { title ->
            assertEquals(title, "multi:travel:汽油费", classifyMultiExpense(title))
            assertEquals(title, "transport", EntryClassifier.classifyExpense(title))
        }
        listOf("电动车充电", "电瓶车充电", "电动汽车充电", "新能源车充电费", "充电桩电费").forEach { title ->
            assertEquals(title, listOf("multi:travel:充电费"), classifyMultiExpenseLeaves(title))
            assertEquals(title, "transport", EntryClassifier.classifyExpense(title))
        }
        listOf("电动车充电器", "汽车充电桩安装", "手机充电费", "共享充电宝充电费").forEach { title ->
            assertFalse(title, "multi:travel:充电费" in classifyMultiExpenseLeaves(title))
            assertFalse(title, EntryClassifier.classifyExpense(title) == "transport")
        }
        assertEquals("multi:housing:电费", classifyMultiExpense("住宅电费"))
    }

    @Test
    fun cookwareTagsSeparatePotsToolsDishesAndElectricAppliances() {
        mapOf(
            "锅" to "multi:home_daily:锅",
            "买锅" to "multi:home_daily:锅",
            "平底锅" to "multi:home_daily:锅",
            "砂锅" to "multi:home_daily:锅",
            "炒锅" to "multi:home_daily:炒锅",
            "汤锅" to "multi:home_daily:汤锅",
            "锅铲套装" to "multi:home_daily:锅具",
            "硅胶锅铲" to "multi:home_daily:铲子",
            "电煮锅" to "multi:appliances:电煮锅",
            "电压力锅" to "multi:appliances:高压锅"
        ).forEach { (title, expected) ->
            assertEquals(title, expected, classifyMultiExpense(title))
        }
        listOf("砂锅米线", "砂锅米粉", "火锅", "自热锅").forEach { title ->
            assertFalse(title, "multi:home_daily:锅" in classifyMultiExpenseLeaves(title))
        }
    }
}
