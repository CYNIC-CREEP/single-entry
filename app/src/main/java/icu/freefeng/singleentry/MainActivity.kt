package icu.freefeng.singleentry

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalView
import icu.freefeng.singleentry.ui.SingleEntryApp
import icu.freefeng.singleentry.ui.SingleEntryTheme
import icu.freefeng.singleentry.ui.screens.LocalMarkerStyle

class MainActivity : ComponentActivity() {
    private val viewModel by viewModels<LedgerViewModel>()

    override fun attachBaseContext(newBase: Context) {
        val lightConfiguration = Configuration(newBase.resources.configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_NO
        }
        super.attachBaseContext(newBase.createConfigurationContext(lightConfiguration))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(UiModeManager::class.java)
                .setApplicationNightMode(UiModeManager.MODE_NIGHT_NO)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.decorView.isForceDarkAllowed = false
        }
        setContent {
            val nightMode = viewModel.preferences.nightMode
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
            SingleEntryTheme(preferences = viewModel.preferences) {
                CompositionLocalProvider(LocalMarkerStyle provides viewModel.preferences.markerStyle) {
                    SingleEntryApp(viewModel)
                }
            }
        }
    }
}
