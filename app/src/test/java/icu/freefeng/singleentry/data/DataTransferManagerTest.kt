package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DataTransferManagerTest {
    @Test
    fun decodesOlderBackupIntoTheCurrentHierarchyWithoutDroppingIncomeSources() {
        val backup = DataTransferManager.decodeBackup(
            """{
                "formatVersion": 1,
                "places": [],
                "entries": [
                    {"id": 1, "title": "移动自动扣款", "amountCents": 1000, "type": "expense",
                     "timestamp": 1796300000000, "category": "mobile", "singleLevelCategory": null},
                    {"id": 2, "title": "午饭", "amountCents": 1800, "type": "expense",
                     "timestamp": 1796300000000, "category": "meal", "multiLevelCategory": "multi:meals:炒饭",
                     "multiLevelCategories": ["multi:meals:炒饭", "multi:drinks:咖啡"]},
                    {"id": 3, "title": "工资", "amountCents": 210000, "type": "income",
                     "timestamp": 1796300000000, "category": "income", "incomeSource": "salary",
                     "singleLevelCategory": null, "multiLevelCategory": null}
                ],
                "preferences": {"multiLevelExpenseEnabled": false, "multiTagSelectionEnabled": true}
            }""".trimIndent()
        )

        assertEquals("multi:digital:话费", backup.entries[0].category)
        assertEquals(listOf("multi:digital:话费"), backup.entries[0].multiLevelCategories)
        assertEquals(listOf("multi:meals:炒饭", "multi:drinks:咖啡"), backup.entries[1].multiLevelCategories)
        assertEquals("salary", backup.entries[2].incomeSource)
        assertNull(backup.entries[2].singleLevelCategory)
        assertNull(backup.entries[2].multiLevelCategory)
        assertTrue(backup.preferences.multiTagSelectionEnabled)
    }
}
