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
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.withSaveLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

internal const val ThemeTransitionMillis = 700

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
                        animationSpec = tween(ThemeTransitionMillis, easing = FastOutSlowInEasing)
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
        val layerPaint = Paint()
        val bounds = Rect(Offset.Zero, size)
        val fadeWidth = 32.dp.toPx()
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
            val radius = themeRevealRadius(frame.origin, size.width, size.height, fadeWidth) * reveal.progress
            if (radius <= 0f) {
                drawImage(frame.image)
            } else {
                val featherStart = (1f - fadeWidth / radius).coerceAtLeast(0f)
                drawContext.canvas.withSaveLayer(bounds, layerPaint) {
                    drawImage(frame.image)
                    drawCircle(
                        brush = Brush.radialGradient(
                            0f to Color.Black,
                            featherStart to Color.Black,
                            1f to Color.Transparent,
                            center = frame.origin,
                            radius = radius
                        ),
                        radius = radius,
                        center = frame.origin,
                        blendMode = BlendMode.DstOut
                    )
                }
            }
        }
    }

internal fun themeRevealRadius(origin: Offset, width: Float, height: Float, fadeWidth: Float = 0f): Float =
    hypot(maxOf(abs(origin.x), abs(width - origin.x)), maxOf(abs(origin.y), abs(height - origin.y))) + fadeWidth
