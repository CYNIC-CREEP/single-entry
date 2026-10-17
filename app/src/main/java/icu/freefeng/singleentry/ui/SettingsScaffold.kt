package icu.freefeng.singleentry.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.LayoutDirection

/** Shared settings chrome. Scrollable pages add the returned inset to contentPadding,
 * not to the viewport, so their content can pass underneath the fading toolbar.
 * Pages with pinned filters may keep applying the inset to their fixed body.
 */
@Composable
internal fun SettingsScaffold(
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Transparent,
    topBar: @Composable () -> Unit,
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    val navigationInsets = WindowInsets.navigationBars.asPaddingValues()
    Box(modifier.fillMaxSize().background(containerColor).statusBarsPadding()) {
        ScrollEdgeLayout(Modifier.fillMaxSize(), topBar) { topInset ->
            content(PaddingValues(top = topInset) + navigationInsets)
        }
        Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding()) { snackbarHost() }
    }
}

/** Adds measured header insets without discarding existing spacing or RTL semantics. */
internal operator fun PaddingValues.plus(other: PaddingValues): PaddingValues {
    val original = this
    return object : PaddingValues {
        override fun calculateLeftPadding(layoutDirection: LayoutDirection) =
            original.calculateLeftPadding(layoutDirection) + other.calculateLeftPadding(layoutDirection)
        override fun calculateRightPadding(layoutDirection: LayoutDirection) =
            original.calculateRightPadding(layoutDirection) + other.calculateRightPadding(layoutDirection)
        override fun calculateTopPadding() = original.calculateTopPadding() + other.calculateTopPadding()
        override fun calculateBottomPadding() = original.calculateBottomPadding() + other.calculateBottomPadding()
    }
}
