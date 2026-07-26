package icu.freefeng.singleentry.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * A quiet, elastic vertical edge treatment shared by the app's scroll pages.
 * It also works when a list is shorter than the viewport.
 */
@Composable
fun Modifier.elasticVerticalOverscroll(
    maxTravel: Dp = 54.dp,
    reboundDampingRatio: Float = 0.78f
): Modifier {
    val density = LocalDensity.current
    val maxPx = with(density) { maxTravel.toPx() }
    val motion = remember { ElasticOverscrollMotion() }
    val connection = remember(maxPx, reboundDampingRatio, motion) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (
                    source != NestedScrollSource.UserInput ||
                    motion.offsetY == 0f ||
                    !isVerticalIntent(available)
                ) {
                    return Offset.Zero
                }

                // A reverse drag should first pull the displaced page back under
                // the finger. Consuming only the Y distance needed to reach zero
                // keeps the remaining motion available to the actual list.
                if (available.y * motion.offsetY < 0f) {
                    motion.beginUserGesture()
                    val followFinger = 0.82f
                    val rawDistanceToRest = -motion.offsetY / followFinger
                    val consumedY = if (abs(available.y) >= abs(rawDistanceToRest)) {
                        motion.offsetY = 0f
                        rawDistanceToRest
                    } else {
                        motion.offsetY += available.y * followFinger
                        available.y
                    }
                    return Offset(x = 0f, y = consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && isVerticalIntent(available)) {
                    motion.beginUserGesture()
                    val progress = (abs(motion.offsetY) / maxPx).coerceIn(0f, 1f)
                    // Stronger response at the edge, then progressively firmer
                    // resistance so a deliberate pull is visible without letting
                    // the whole page travel too far. This smooth polynomial avoids
                    // a pow() call on every pointer frame.
                    val easedProgress = progress * (2f - progress)
                    val resistance = 0.45f - 0.27f * easedProgress
                    motion.offsetY =
                        (motion.offsetY + available.y * resistance).coerceIn(-maxPx, maxPx)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                motion.settle(reboundDampingRatio)
                return Velocity.Zero
            }
        }
    }
    return this
        .nestedScroll(connection)
        // Reading the state from this layer lambda invalidates only drawing; it
        // does not recompose or remeasure the scrolling page on every frame.
        .graphicsLayer { translationY = motion.offsetY }
}

private fun isVerticalIntent(available: Offset): Boolean {
    if (abs(available.y) < 0.5f) return false
    return abs(available.y) > abs(available.x) * 1.08f
}

private class ElasticOverscrollMotion {
    private val offsetState = mutableFloatStateOf(0f)
    private val rebound = Animatable(0f)

    // These are gesture bookkeeping, not UI state. Keeping them as plain fields
    // avoids snapshot writes and observation work on every pointer event.
    private var gestureActive = false
    private var gestureGeneration = 0

    var offsetY: Float
        get() = offsetState.floatValue
        set(value) {
            offsetState.floatValue = value
        }

    fun beginUserGesture() {
        if (!gestureActive) {
            gestureActive = true
            gestureGeneration += 1
        }
    }

    suspend fun settle(dampingRatio: Float) {
        gestureActive = false
        val start = offsetY
        if (start == 0f) return

        val generationAtRelease = gestureGeneration
        // Reuse one Animatable for the lifetime of this modifier instead of
        // allocating a new animation object after every fling.
        rebound.snapTo(start)
        rebound.animateTo(
            targetValue = 0f,
            animationSpec = spring(
                dampingRatio = dampingRatio,
                stiffness = 88f,
                visibilityThreshold = 0.35f
            )
        ) {
            // A new drag takes ownership synchronously. The previous rebound may
            // finish internally, but it can no longer write visual state.
            if (generationAtRelease == gestureGeneration) {
                offsetY = value
            }
        }
        if (generationAtRelease == gestureGeneration) {
            offsetY = 0f
        }
    }
}
