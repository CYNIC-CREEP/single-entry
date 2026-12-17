package icu.freefeng.singleentry.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class DataTransferManagerTest {
    @Test
    fun backupSnapshotRetainsPlacesAndEntryReferencesTogether() {
        val place = Place(42, "测试餐厅", PlaceKind.RESTAURANT, aliases = listOf("午餐店"))
        val entry = LedgerEntry(9, "午饭", 1800, placeId = place.id, placeName = place.name)
        val snapshot = BackupData(listOf(entry), listOf(place), AppPreferences())
        val restored = DataTransferManager.decodeBackup(DataTransferManager.encodeBackup(snapshot))
        assertEquals(place, restored.places.single())
        assertEquals(place.id, restored.entries.single().placeId)
        assertEquals(place.name, restored.entries.single().placeName)
    }

    @Test
    fun backupWriterRejectsOutputThatWouldExceedTheRestoreLimit() {
        val snapshot = BackupData(emptyList(), emptyList(), AppPreferences(profileName = "小橘🍊"))
        val limit = DataTransferManager.encodeBackup(snapshot).length
        val text = DataTransferManager.encodeBackup(snapshot, limit)
        assertEquals(text, DataTransferManager.readBackupText(text.reader(), limit))
        assertThrows(IllegalStateException::class.java) {
            DataTransferManager.encodeBackup(snapshot, limit - 1)
        }
    }

    @Test
    fun backupReadLimitCountsDecodedCharactersAcrossBuffers() {
        val text = "账".repeat(DEFAULT_BUFFER_SIZE - 1) + "🍊日常"
        val stream = text.byteInputStream().reader(Charsets.UTF_8)
        assertEquals(text, DataTransferManager.readBackupText(stream, text.length))
    }

    @Test
    fun oversizedBackupStopsAtTheFirstExcessCharacter() {
        val limit = DEFAULT_BUFFER_SIZE + 2
        val reader = ("x".repeat(limit) + "溢出内容").reader()
        val failure = assertThrows(IllegalStateException::class.java) {
            DataTransferManager.readBackupText(reader, limit)
        }
        assertEquals("备份文件过大", failure.message)
        assertEquals('出'.code, reader.read())
    }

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
        assertEquals(DEFAULT_CLIPBOARD_ENTRY_LIMIT, backup.preferences.clipboardEntryLimit)
        assertTrue(backup.preferences.clipboardUseEntryDates)
        assertEquals("+", backup.preferences.clipboardSeparators)
    }

    @Test
    fun restoresClipboardRecognitionOptions() {
        val backup = DataTransferManager.decodeBackup(
            """{
                "formatVersion": 1,
                "places": [],
                "entries": [],
                "preferences": {"clipboardEntryLimit":0,"clipboardUseEntryDates":false,"clipboardSeparators":"+；+ "}
            }""".trimIndent()
        )

        assertNull(backup.preferences.clipboardEntryLimit)
        assertEquals(5, backup.preferences.withClipboardUnlimited(false).clipboardEntryLimit)
        assertFalse(backup.preferences.clipboardUseEntryDates)
        assertEquals("+；", backup.preferences.clipboardSeparators)
    }

    @Test
    fun unlimitedModeRestoresThePreviousCustomLimitEvenAfterImport() {
        val unlimited = AppPreferences(clipboardEntryLimit = 12).withClipboardUnlimited(true)
        assertNull(unlimited.clipboardEntryLimit)
        assertEquals(12, unlimited.withClipboardUnlimited(false).clipboardEntryLimit)
        val restored = DataTransferManager.decodeBackup(
            """{"formatVersion":1,"places":[],"entries":[],
               "preferences":{"clipboardEntryLimit":0,"clipboardLastFiniteLimit":12}}"""
        ).preferences
        assertNull(restored.clipboardEntryLimit)
        assertEquals(12, restored.withClipboardUnlimited(false).clipboardEntryLimit)
    }
}
