package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity

internal const val AssistantBillViewportRows = 5

internal fun assistantBillScrollBoundary(entryCount: Int): NestedScrollConnection? =
    if (entryCount > AssistantBillViewportRows) BillScrollBoundary else null

// Let the inner list scroll first. At either end, keep its remaining vertical drag
// and fling inside the card, even when the gesture starts exactly at that end.
private object BillScrollBoundary : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        Offset(0f, available.y)

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
        Velocity(0f, available.y)
}
