package icu.freefeng.singleentry.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal fun ledgerPageGutter(): Dp = 18.dp * LocalLayoutScale.current + 5.dp

@Composable
internal fun ledgerPagePadding(top: Dp = 0.dp, bottom: Dp = 0.dp): PaddingValues {
    val gutter = ledgerPageGutter()
    return PaddingValues(start = gutter, top = top, end = gutter, bottom = bottom)
}
