package icu.freefeng.singleentry.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.ui.LedgerPanelCorner

/** A single rounded group whose rows are still independently lazy, draggable and swipeable. */
@Composable
internal fun SettingsListItem(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surface,
    content: @Composable BoxScope.() -> Unit
) {
    val first = index == 0
    val last = index == count - 1
    val top = if (first) LedgerPanelCorner else 0.dp
    val bottom = if (last) LedgerPanelCorner else 0.dp
    val shape = RoundedCornerShape(top, top, bottom, bottom)
    Box(modifier.fillMaxWidth().clip(shape).background(color)) {
        content()
        if (!last) SettingsDivider(Modifier.align(Alignment.BottomCenter))
    }
}
