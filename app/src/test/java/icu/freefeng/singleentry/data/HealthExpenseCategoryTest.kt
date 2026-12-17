package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthExpenseCategoryTest {
    private val medication = "multi:health:药物"
    private val eyeDrops = "multi:health:眼药水"
    private val legacyMedicines = listOf("感冒药", "胃药", "退烧药", "止咳药")

    @Test fun oldMedicineIdsShareOneCurrentLeafAndKeepTheirOrder() {
        val health = requireNotNull(multiExpenseGroupOf("health"))
        assertEquals(1, health.items.count { it.id == medication })
        assertFalse(health.items.any { it.label in legacyMedicines })
        for (label in legacyMedicines) {
            val oldId = "multi:health:$label"
            assertEquals(medication, canonicalMultiExpenseCategory(oldId))
            assertEquals("药物", multiExpenseItemOf(oldId)?.label)
        }

        assertEquals(eyeDrops, canonicalMultiExpenseCategory(eyeDrops))
        assertEquals("眼药水", multiExpenseItemOf(eyeDrops)?.label)
        val savedOrder = listOf("multi:health:感冒药", eyeDrops, "multi:health:创可贴")
        val preferences = AppPreferences(multiExpenseItemOrder = mapOf("health" to savedOrder))
        val orderedIds = orderedMultiExpenseItems(health, preferences).map(MultiExpenseItem::id)
        assertEquals(listOf(medication, eyeDrops, "multi:health:创可贴"), orderedIds.take(3))
        assertEquals(1, orderedIds.count { it == medication })
    }

    @Test fun explicitMedicineNamesAndFormerLeafNamesUseMedication() {
        val names = legacyMedicines + listOf("药物", "布洛芬缓释胶囊", "外用药膏", "眼药膏", "处方药", "药 2 盒")
        for (name in names) {
            assertEquals(name, medication, classifyMultiExpense(name))
            assertEquals(name, "medical", EntryClassifier.classifyExpense(name))
        }
    }

    @Test fun eyeDropsHaveTheirOwnLeafWithoutAlsoMatchingMedication() {
        for (name in listOf("眼药水", "药店买眼药水", "玻璃酸钠滴眼液", "滴眼剂", "眼药液", "人工泪液", "润眼液")) {
            assertEquals(name, listOf(eyeDrops), classifyMultiExpenseLeaves(name))
            assertEquals(name, "medical", EntryClassifier.classifyExpense(name))
        }
        assertEquals(setOf(eyeDrops, medication), classifyMultiExpenseLeaves("滴眼液、感冒药").toSet())
        assertEquals(listOf("multi:pets:宠物用药"), classifyMultiExpenseLeaves("宠物眼药水"))
        assertEquals(setOf(eyeDrops, "multi:pets:宠物用药"), classifyMultiExpenseLeaves("猫用滴眼液、眼药水").toSet())
    }

    @Test fun suppliesSupplementsAndToothpasteKeepTheirOwnLabels() {
        val labels = mapOf(
            "创可贴" to "multi:health:创可贴",
            "鱼油胶囊" to "multi:health:鱼油",
            "保健品" to "multi:health:保健品",
            "云南白药牙膏" to "multi:home_daily:牙膏",
        )
        for ((name, expected) in labels) assertEquals(name, expected, classifyMultiExpense(name))
        assertEquals("daily", EntryClassifier.classifyExpense("云南白药牙膏"))
        assertEquals("health_supplement", EntryClassifier.classifyExpense("保健品"))
        assertFalse(classifyMultiExpenseLeaves("发膏 山药").contains(medication))
        assertTrue(classifyMultiExpenseLeaves("布洛芬和创可贴").containsAll(listOf(medication, "multi:health:创可贴")))
    }
}
