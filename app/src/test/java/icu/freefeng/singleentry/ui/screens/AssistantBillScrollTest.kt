package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AssistantBillScrollTest {
    @Test fun fiveOrFewerRowsLeaveChatScrollingAlone() {
        for (count in 0..5) assertNull(assistantBillScrollBoundary(count))
        assertNotNull(assistantBillScrollBoundary(6))
    }

    @Test fun onlyVerticalOverflowIsConsumedAfterTheListHasScrolled() {
        val boundary = requireNotNull(assistantBillScrollBoundary(12))
        for (source in listOf(NestedScrollSource.UserInput, NestedScrollSource.SideEffect)) {
            for (y in listOf(-28f, 28f)) {
                val drag = Offset(9f, y)
                assertEquals(Offset.Zero, boundary.onPreScroll(drag, source))
                assertEquals(Offset(0f, y), boundary.onPostScroll(Offset.Zero, drag, source))
                assertEquals(Offset(0f, y / 2), boundary.onPostScroll(drag / 2f, drag / 2f, source))
                assertEquals(Offset.Zero, boundary.onPostScroll(drag, Offset(6f, 0f), source))
            }
        }
    }

    @Test fun flingReachingEitherEdgeDoesNotMoveChatOrCaptureHorizontalVelocity() = runBlocking {
        val boundary = requireNotNull(assistantBillScrollBoundary(6))
        for (y in listOf(-2100f, 2100f)) {
            val speed = Velocity(400f, y)
            assertEquals(Velocity.Zero, boundary.onPreFling(speed))
            assertEquals(Velocity(0f, y), boundary.onPostFling(Velocity.Zero, speed))
            assertEquals(Velocity(0f, y / 2), boundary.onPostFling(Velocity(0f, y / 2), Velocity(400f, y / 2)))
            assertEquals(Velocity.Zero, boundary.onPostFling(speed, Velocity(500f, 0f)))
        }
    }
}
