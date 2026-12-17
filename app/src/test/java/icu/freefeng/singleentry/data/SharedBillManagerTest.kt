package icu.freefeng.singleentry.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SharedBillManagerTest {
    @Test
    fun sameNameWithAnotherValidPasswordCannotSelectADifferentShare() {
        val name = "七月 账单"
        val selectedId = SharedBillManager.shareIdForCredentials(name, "first-test")
        val otherId = SharedBillManager.shareIdForCredentials(name, "second-test")
        assertEquals(name, SharedBillManager.validate("  七月   账单 ", "first-test", selectedId))
        assertEquals(name, SharedBillManager.validate(name, "second-test", otherId))
        assertThrows(IllegalArgumentException::class.java) {
            SharedBillManager.validate(name, "second-test", selectedId)
        }
    }

    @Test
    fun preservesSecondaryTagsAndAcceptsOlderSharesWithOnlyAPrimaryCategory() {
        val tags = listOf("multi:meals:炒饭", "multi:drinks:奶茶")
        val original = LedgerEntry(title = "炒饭和奶茶", amountCents = 3200, category = tags.first(),
            multiLevelCategory = tags.first(), multiLevelCategories = tags)
        val encoded = SharedBillManager.entryJson(original)
        assertEquals(original, SharedBillManager.entryFromJson(encoded))

        encoded.remove("multiLevelCategories")
        encoded.put("category", "food")
        val legacy = SharedBillManager.entryFromJson(encoded)
        assertEquals(listOf("multi-group:meals"), legacy.multiLevelCategories)
        assertEquals("food", legacy.singleLevelCategory)
        assertEquals(original.amountCents, legacy.amountCents)
    }

    @Test
    fun encryptedPayloadRoundTripsAndWrongPasswordFails() {
        val original = "只有正确密码才能看到这份账单".toByteArray()
        val first = SharedBillManager.encryptForStorage(original, "safe-password")
        val second = SharedBillManager.encryptForStorage(original, "safe-password")

        assertNotEquals(String(first), String(second))
        assertArrayEquals(original, SharedBillManager.decryptFromStorage(first, "safe-password"))
        runCatching { SharedBillManager.decryptFromStorage(first, "wrong-password") }
            .onSuccess { error("错误密码不应解密成功") }
    }

    @Test
    fun changingEitherNameOrPasswordChangesRemoteLookupKey() {
        val original = SharedBillManager.shareIdForCredentials("七月账单", "password-1")
        assertNotEquals(original, SharedBillManager.shareIdForCredentials("八月账单", "password-1"))
        assertNotEquals(original, SharedBillManager.shareIdForCredentials("七月账单", "password-2"))
    }
}
