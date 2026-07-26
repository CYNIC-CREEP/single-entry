package icu.freefeng.singleentry.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SharedBillManagerTest {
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
