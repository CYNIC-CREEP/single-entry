package icu.freefeng.singleentry.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The overview has three bounded blocks, not an unbounded transaction list. Measure
 * them and the footer in one pass; do not store sizes or guessed viewport offsets in state.
 */
@Composable
internal fun HomeOverviewLayout(
    contentPadding: PaddingValues,
    spacing: Dp,
    minimumFooterHeight: Dp,
    footer: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val viewportHeight = maxHeight
        val scrollState = rememberScrollState()
        Layout(
            modifier = Modifier.fillMaxWidth().verticalScroll(scrollState, overscrollEffect = null).padding(contentPadding),
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(spacing)) { content() }
                // Symmetric clearance keeps large text away from the right-hand circular composer.
                Box(Modifier.fillMaxWidth().padding(horizontal = 72.dp), contentAlignment = Alignment.Center) { footer() }
            }
        ) { measurables, constraints ->
            val body = measurables[0].measure(constraints.copy(minHeight = 0))
            val gap = spacing.roundToPx()
            val footerMinimum = overviewFooterMinHeightPx(
                viewportHeight.roundToPx(), body.height,
                contentPadding.calculateTopPadding().roundToPx(), contentPadding.calculateBottomPadding().roundToPx(),
                gap, minimumFooterHeight.roundToPx()
            )
            // The footer can grow for large fonts; its minimum only controls normal-size spacing.
            val hint = measurables[1].measure(constraints.copy(minHeight = footerMinimum))
            layout(constraints.maxWidth, body.height + gap + hint.height) {
                body.placeRelative(0, 0)
                hint.placeRelative(0, body.height + gap)
            }
        }
    }
}

internal fun overviewFooterMinHeightPx(
    viewportHeight: Int, contentHeight: Int, topInset: Int, bottomInset: Int, spacing: Int, minimum: Int
): Int = maxOf(minimum, viewportHeight - contentHeight - topInset - bottomInset - spacing)
