package icu.freefeng.singleentry

import android.app.UiModeManager
import android.database.ContentObserver
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import icu.freefeng.singleentry.ui.SingleEntryApp
import icu.freefeng.singleentry.ui.SingleEntryTheme
import icu.freefeng.singleentry.ui.themeColorScheme
import icu.freefeng.singleentry.ui.screens.LocalMarkerStyle
import icu.freefeng.singleentry.data.DailyReminderManager

class MainActivity : ComponentActivity() {
    private val viewModel by viewModels<LedgerViewModel>()
    private var systemDarkMode by mutableStateOf(false)
    private var pendingSystemDarkMode = false
    private var systemNightObserverRegistered = false

    private val systemNightObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            refreshSystemDarkMode(applyNow = window.decorView.hasWindowFocus())
        }
    }

    private fun readSystemDarkMode(): Boolean {
        // UiModeManager#getNightMode reads the phone-wide setting. Reading this
        // Activity's resources is incorrect here because this app intentionally
        // keeps its Android resource qualifier stable while Compose crossfades.
        return when (getSystemService(UiModeManager::class.java).nightMode) {
            UiModeManager.MODE_NIGHT_YES -> true
            UiModeManager.MODE_NIGHT_NO -> false
            else -> Settings.Secure.getInt(
                contentResolver,
                "ui_night_mode",
                UiModeManager.MODE_NIGHT_NO
            ) == UiModeManager.MODE_NIGHT_YES
        }
    }

    private fun refreshSystemDarkMode(applyNow: Boolean) {
        val next = readSystemDarkMode()
        pendingSystemDarkMode = next
        if (applyNow && systemDarkMode != next) {
            systemDarkMode = next
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DailyReminderManager.ensureChannel(this)
        systemDarkMode = readSystemDarkMode()
        pendingSystemDarkMode = systemDarkMode
        val initial = viewModel.preferences
        val initialNightMode = resolveDarkTheme(initial.followSystemNightMode, systemDarkMode, initial.nightMode)
        window.setBackgroundDrawable(ColorDrawable(themeColorScheme(initial.themePalette, initialNightMode).background.toArgb()))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Compose owns the visible day/night palette. Keeping Android resources
            // in a stable light mode prevents a persisted app-local override from
            // recreating or flashing the whole activity when the system mode changes.
            getSystemService(UiModeManager::class.java)
                .setApplicationNightMode(UiModeManager.MODE_NIGHT_NO)
        }
        contentResolver.registerContentObserver(
            Settings.Secure.getUriFor("ui_night_mode"),
            false,
            systemNightObserver
        )
        systemNightObserverRegistered = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.decorView.isForceDarkAllowed = false
        }
        setContent {
            val nightMode = resolveDarkTheme(
                followSystemNightMode = viewModel.preferences.followSystemNightMode,
                systemDarkMode = systemDarkMode,
                manualNightMode = viewModel.preferences.nightMode
            )
            val composeView = LocalView.current
            SideEffect {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    composeView.isForceDarkAllowed = false
                    composeView.rootView.isForceDarkAllowed = false
                    window.decorView.isForceDarkAllowed = false
                }
                enableEdgeToEdge(
                    statusBarStyle = if (nightMode) SystemBarStyle.dark(Color.TRANSPARENT)
                    else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                    navigationBarStyle = if (nightMode) SystemBarStyle.dark(Color.TRANSPARENT)
                    else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                )
            }
            SingleEntryTheme(
                preferences = viewModel.preferences,
                darkTheme = nightMode
            ) {
                CompositionLocalProvider(LocalMarkerStyle provides viewModel.preferences.markerStyle) {
                    SingleEntryApp(viewModel)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        AssistantAppSession.onStart()
    }

    override fun onStop() {
        AssistantAppSession.onStop(isChangingConfigurations)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        // Returning from notification/exact-alarm settings should immediately
        // rebuild the pending alarm with the latest permission state.
        DailyReminderManager.sync(this, viewModel.preferences)
        // Read the global setting now, but let the visible transition begin only
        // after the notification shade or another foreground window has gone away.
        refreshSystemDarkMode(applyNow = window.decorView.hasWindowFocus())
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            val next = readSystemDarkMode()
            pendingSystemDarkMode = next
            if (systemDarkMode != pendingSystemDarkMode) {
                systemDarkMode = pendingSystemDarkMode
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        refreshSystemDarkMode(applyNow = window.decorView.hasWindowFocus())
    }

    override fun onDestroy() {
        if (systemNightObserverRegistered) {
            contentResolver.unregisterContentObserver(systemNightObserver)
            systemNightObserverRegistered = false
        }
        super.onDestroy()
    }
}

internal fun resolveDarkTheme(
    followSystemNightMode: Boolean,
    systemDarkMode: Boolean,
    manualNightMode: Boolean
): Boolean = if (followSystemNightMode) systemDarkMode else manualNightMode
