package icu.freefeng.singleentry

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Capture, invalidate and publish on the main thread. Only the database read suspends. */
internal class LedgerReadGuard {
    private var revision = 0L

    fun changed() {
        revision++
    }

    suspend fun <T> readLatest(read: suspend () -> T): T {
        while (true) {
            currentCoroutineContext().ensureActive()
            val startedAt = revision
            val result = read()
            if (startedAt == revision) return result
        }
    }
}
