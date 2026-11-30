package icu.freefeng.singleentry.ui

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

internal val LocalDarkTheme = staticCompositionLocalOf { false }
internal val LocalThemeReveal = staticCompositionLocalOf<ThemeReveal?> { null }

internal class ThemeReveal(
    val captureLayer: GraphicsLayer,
    private val scope: CoroutineScope
) {
    internal data class Frame(val image: ImageBitmap, val origin: Offset)

    var windowOrigin = Offset.Zero
    var captureRequest by mutableStateOf<CompletableDeferred<Unit>?>(null)
        private set
    var frame by mutableStateOf<Frame?>(null)
        private set
    private var busy = false
    val isRevealing get() = frame != null
    private val radiusProgress = Animatable(0f)
    val progress get() = radiusProgress.value

    fun switchFrom(originInWindow: Offset?, change: () -> Unit) {
        if (busy) return
        if (originInWindow == null || !ValueAnimator.areAnimatorsEnabled()) {
            change()
            return
        }
        busy = true
        scope.launch {
            try {
                val previous = capture(originInWindow)
                captureRequest = null
                if (previous != null) {
                    radiusProgress.snapTo(0f)
                    frame = previous
                }
                change()
                if (previous != null) {
                    withFrameNanos { }
                    radiusProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(DefaultSubpageTransformMillis, easing = FastOutSlowInEasing)
                    )
                }
            } finally {
                captureRequest = null
                frame = null
                busy = false
            }
        }
    }

    private suspend fun capture(originInWindow: Offset): Frame? {
        val recorded = CompletableDeferred<Unit>()
        captureRequest = recorded
        return try {
            withTimeoutOrNull(200L) {
                recorded.await()
                withFrameNanos { }
                Frame(captureLayer.toImageBitmap(), originInWindow - windowOrigin)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: RuntimeException) {
            // An unavailable rendering surface can still change its palette.
            null
        }
    }
}

internal fun Modifier.themeReveal(reveal: ThemeReveal): Modifier =
    onGloballyPositioned { reveal.windowOrigin = it.positionInWindow() }.drawWithCache {
        val mask = Path()
        val width = size.width.roundToInt()
        val height = size.height.roundToInt()
        onDrawWithContent {
            // Record only on request, at the same size and origin as the reveal overlay.
            val request = reveal.captureRequest
            if (request != null && !request.isCompleted && width > 0 && height > 0) {
                reveal.captureLayer.record { this@onDrawWithContent.drawContent() }
                drawLayer(reveal.captureLayer)
                request.complete(Unit)
            } else {
                drawContent()
            }
            val frame = reveal.frame ?: return@onDrawWithContent
            if (frame.image.width != width || frame.image.height != height) return@onDrawWithContent
            val radius = themeRevealRadius(frame.origin, size.width, size.height) * reveal.progress
            if (radius <= 0f) {
                drawImage(frame.image)
            } else {
                mask.reset()
                mask.addOval(Rect(frame.origin, radius))
                clipPath(mask, ClipOp.Difference) { drawImage(frame.image) }
            }
        }
    }

internal fun themeRevealRadius(origin: Offset, width: Float, height: Float): Float =
    hypot(maxOf(abs(origin.x), abs(width - origin.x)), maxOf(abs(origin.y), abs(height - origin.y)))
