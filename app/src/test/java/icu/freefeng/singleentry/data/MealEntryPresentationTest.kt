package icu.freefeng.singleentry.data

import org.junit.Assert.*
import org.junit.Test

class MealEntryPresentationTest {
    @Test fun commonAliasesAndInvisibleInputArtifactsStillGetPassiveGlyphs() {
        mapOf("早饭" to "早", "午饭" to "午", "晚饭" to "晚", "宵夜" to "夜",
            "\uFEFF早餐\u200B" to "早", "早\u200B餐" to "早", "\u3000午餐\u3000" to "午").forEach { (title, glyph) ->
            assertEquals(title, glyph, passiveMealMarkerOf(LedgerEntry(title = title, amountCents = 100)))
        }
        assertNull(bareMealMarker("早餐＋咖啡"))
        assertNull(bareMealMarker("早餐9.99"))
        assertNull(bareMealMarker("午餐肉"))
    }
    @Test fun exactBareMealTitlesHavePassiveMarkersAndBelongToMeals() {
        mapOf("早餐" to "早", "午餐" to "午", "晚餐" to "晚", "夜宵" to "夜", "食堂" to "canteen").forEach { (title, marker) ->
            val entry = LedgerEntry(title = " $title ", amountCents = 100, category = "multi:meals:其他餐食")
            assertEquals(marker, passiveMealMarkerOf(entry))
            assertEquals("正餐主食", markerLabelOf(entry))
            assertEquals("multi-group:meals", classifyMultiExpense(title))
            assertEquals("meal", EntryClassifier.classifyExpense(title))
        }
    }

    @Test fun passiveMarkersAreNotNewSelectableCategories() {
        assertTrue(allMultiExpenseItems.none { it.label in listOf("早餐", "午餐", "晚餐", "夜宵", "食堂") })
        assertTrue(defaultCategories.none { it.value.startsWith("passive-meal:") })
    }

    @Test fun otherTitlesIncomeAndNotesKeepTheirExistingMarkersAndLabels() {
        listOf("早餐包子", "午餐面条", "晚餐12", "夜宵烤串", "学校食堂", "食堂充值").forEach { title ->
            assertNull(passiveMealMarkerOf(LedgerEntry(title = title, amountCents = 100)))
        }
        listOf(EntryType.INCOME, EntryType.NOTE).forEach { type ->
            assertNull(passiveMealMarkerOf(LedgerEntry(title = "早餐", amountCents = 100, type = type)))
        }
        assertEquals("其他餐食", markerLabelOf(LedgerEntry(title = "肉夹馍", amountCents = 100, category = "multi:meals:其他餐食")))
        assertEquals("医用", markerLabelOf(LedgerEntry(title = "早餐", amountCents = 100, category = "medical")))
    }

    @Test fun coldDishFeedbackGetsARealLeafAndDoesNotAlsoTagRawProduce() {
        listOf("凉菜", "凉拌菜", "凉拌黄瓜", "凉拌木耳", "凉拌三丝", "凉拌青菜").forEach { title ->
            assertEquals("multi:meals:凉菜", classifyMultiExpense(title))
        }
        assertTrue(classifyMultiExpenseLeaves("凉拌黄瓜").none { it.startsWith("multi:fresh:") })
        assertTrue(classifyMultiExpenseLeaves("凉拌青菜").none { it.startsWith("multi:fresh:") })
        assertEquals("multi:fresh:青菜", classifyMultiExpense("买青菜"))
    }
}
