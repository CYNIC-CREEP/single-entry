package icu.freefeng.singleentry.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val ScrollEdgeFadeHeight = 18.dp

/** Scroll content under theme-tinted chrome, with a soft fading edge rather than an opaque strip. */
@Composable
internal fun ScrollEdgeLayout(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit,
    content: @Composable (topInset: Dp) -> Unit
) {
    // Nested page schemes deliberately expose a transparent background; use the actual root color.
    val background = LocalPageBackgroundColor.current
    // Lazy scrolling can draw beyond its main-axis viewport. Clip *inside* the
    // caller's status-bar padding, so scrolled cards never paint over system icons.
    SubcomposeLayout(modifier.clipToBounds()) { constraints ->
        val header = subcompose("header") { Box(Modifier.fillMaxWidth()) { topBar() } }
            .single().measure(constraints.copy(minHeight = 0))
        val inset = header.height.toDp()
        // The first card starts below the gradient at rest. Scrolling still moves it under the header.
        val body = subcompose("body") { content(inset + ScrollEdgeFadeHeight) }.map { it.measure(constraints) }
        val (backplate, fade) = subcompose("chrome") {
            Box(Modifier.fillMaxWidth().height(inset).background(background))
            Box(Modifier.fillMaxWidth().height(ScrollEdgeFadeHeight).background(
                Brush.verticalGradient(listOf(background, background.copy(alpha = 0f)))
            ))
        }.map { it.measure(constraints.copy(minHeight = 0)) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            body.forEach { it.placeRelative(0, 0) }
            backplate.placeRelative(0, 0)
            fade.placeRelative(0, header.height)
            header.placeRelative(0, 0)
        }
    }
}
