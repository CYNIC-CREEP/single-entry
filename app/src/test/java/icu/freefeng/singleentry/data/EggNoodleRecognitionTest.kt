package icu.freefeng.singleentry.data

import org.junit.Assert.*
import org.junit.Test

class EggNoodleRecognitionTest {
    @Test fun eggNoodlesUseThePreparedNoodleLeafNotTheIngredient() {
        listOf("鸡蛋面", "番茄鸡蛋面", "西红柿鸡蛋面", "番茄鸡蛋汤面").forEach { title ->
            assertEquals(title, "multi:meals:汤面", classifyMultiExpense(title))
            assertFalse(title, classifyMultiExpenseLeaves(title).any { it.startsWith("multi:fresh:") })
        }
    }

    @Test fun specificFriedAndMixedNoodlesKeepTheirOwnMealTypes() {
        mapOf("鸡蛋炒面" to "multi:meals:炒面", "鸡蛋拌面" to "multi:meals:拌面").forEach { (title, category) ->
            assertEquals(title, category, classifyMultiExpense(title))
            assertFalse(title, classifyMultiExpenseLeaves(title).contains("multi:fresh:鸡蛋"))
        }
        assertFalse(classifyMultiExpenseLeaves("番茄炒蛋").contains("multi:fresh:鸡蛋"))
        assertFalse(classifyMultiExpenseLeaves("鸡蛋炒饭").contains("multi:fresh:鸡蛋"))
    }

    @Test fun purchasingEggsStillUsesTheFreshIngredientLeaf() {
        listOf("鸡蛋", "买鸡蛋", "鸡蛋10个", "散装鸡蛋").forEach { title ->
            assertEquals(title, "multi:fresh:鸡蛋", classifyMultiExpense(title))
            assertFalse(title, classifyMultiExpenseLeaves(title).any { it.startsWith("multi:meals:") })
        }
    }

    @Test fun oldAutomaticEggMisclassificationCanBePreviewedAsARealCorrection() {
        val old = LedgerEntry(id = 42, title = "鸡蛋面", amountCents = 1190,
            category = "multi:fresh:鸡蛋", multiLevelCategories = listOf("multi:fresh:鸡蛋"))
        val proposed = listOfNotNull(classifyMultiExpense(old.title))
        val detail = tagRecognitionChangeDetail(old, proposed, true)!!
        assertTrue(detail.substringBefore("→").contains("生鲜水果/鸡蛋"))
        assertTrue(detail.substringAfter("→").contains("正餐主食/汤面"))
        assertEquals("multi:fresh:鸡蛋", old.category)
        assertEquals(1190L, old.amountCents)
    }
}
