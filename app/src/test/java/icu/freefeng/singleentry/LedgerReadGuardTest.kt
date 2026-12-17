package icu.freefeng.singleentry

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class LedgerReadGuardTest {
    @Test
    fun anOldStartupReadCannotOverwriteAnInsertEditOrBackupRestore() = runBlocking {
        val guard = LedgerReadGuard()
        val original = listOf("早餐")
        for (newRows in listOf(original + "午餐", listOf("修改后的早餐"), emptyList(), listOf("恢复的账目"))) {
            val started = CompletableDeferred<Unit>()
            val resume = CompletableDeferred<Unit>()
            var stored = original
            var reads = 0
            val loading = async {
                guard.readLatest {
                    reads++
                    val captured = stored
                    started.complete(Unit)
                    resume.await()
                    captured
                }
            }
            started.await()
            stored = newRows
            guard.changed()
            resume.complete(Unit)
            assertEquals(newRows, loading.await())
            assertEquals(2, reads)
        }
    }

    @Test
    fun aSecondChangeDuringTheRetryAlsoInvalidatesItsSnapshot() = runBlocking {
        val guard = LedgerReadGuard()
        var reads = 0
        val result = guard.readLatest {
            reads++
            if (reads < 3) guard.changed()
            reads
        }
        assertEquals(3, result)
    }
}
