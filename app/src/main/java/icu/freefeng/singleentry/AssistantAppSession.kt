package icu.freefeng.singleentry

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue

/** Single-Activity foreground sessions; page navigation and configuration recreation do not count. */
internal object AssistantAppSession {
    var startedAt by mutableLongStateOf(0L)
        private set
    private var foreground = false

    fun onStart(nowMillis: Long = System.currentTimeMillis()) {
        if (!foreground) startedAt = nowMillis
        foreground = true
    }

    fun onStop(changingConfigurations: Boolean) {
        if (!changingConfigurations) foreground = false
    }
}
