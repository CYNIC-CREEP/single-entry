package icu.freefeng.singleentry.data

import org.junit.Assert.*
import org.junit.Test

class CloudSubmissionErrorTest {
    @Test fun permissionDenialExplainsServerNotPhoneAndKeepsContent() {
        listOf(403 to "forbidden", 500 to "permission denied", 403 to "Refresh without permission").forEach { (code, message) ->
            val result = cloudSubmissionError(200, code, message)
            assertTrue(result.contains("不是手机存储权限"))
            assertTrue(result.contains("内容未清空"))
        }
    }

    @Test fun missingDirectoryAndOtherFailuresDoNotLeakRawServerResponses() {
        assertTrue(cloudSubmissionError(200, 500, "failed get dir: object not found").contains("目录暂不可用"))
        assertFalse(cloudSubmissionError(500, null, "private upstream details").contains("private upstream"))
        assertTrue(cloudSubmissionError(403, null, "").contains("云端拒绝"))
    }
}
