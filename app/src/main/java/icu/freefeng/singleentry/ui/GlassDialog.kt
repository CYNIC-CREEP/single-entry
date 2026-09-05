package icu.freefeng.singleentry.ui

import android.graphics.drawable.ColorDrawable
import android.animation.ValueAnimator
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import kotlin.math.roundToInt

/**
 * Keeps the page behind a dialog readable and calm.
 *
 * The captured page is rendered once behind the whole dialog. Translucent
 * material layers then give the dialog surface its stronger frosted look.
 * Drawing the same snapshot again inside an animated card creates two copies
 * in different coordinate spaces and can produce a shifted ghost header.
 */
@Composable
fun GlassDialogWindowEffect(nativeDepthBlur: Boolean = false) {
    val view = LocalView.current
    val density = view.resources.displayMetrics.density
    val darkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    DisposableEffect(view, density, nativeDepthBlur, darkTheme) {
        val window = (view.parent as? DialogWindowProvider)?.window
        var depthAnimator: ValueAnimator? = null
        window?.let {
            it.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
            WindowCompat.getInsetsController(it, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
            if (!nativeDepthBlur) {
                // GlassAlertDialog paints its aligned backdrop and card in one
                // Compose frame, so no asynchronous vendor window effect is
                // allowed here.
                it.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                it.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                it.attributes = it.attributes.apply {
                    dimAmount = 0f
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) setBlurBehindRadius(0)
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                it.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                it.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                it.attributes = it.attributes.apply {
                    dimAmount = 0f
                    setBlurBehindRadius(0)
                }
                depthAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
                    duration = 210L
                    interpolator = android.view.animation.DecelerateInterpolator()
                    addUpdateListener { animation ->
                        val progress = animation.animatedValue as Float
                        it.attributes = it.attributes.apply {
                            dimAmount = 0.055f * progress
                            setBlurBehindRadius((5f * density * progress).roundToInt())
                        }
                    }
                    start()
                }
            } else {
                it.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                it.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                it.attributes = it.attributes.apply { dimAmount = 0.10f }
            }
        }
        onDispose {
            depthAnimator?.cancel()
            window?.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        }
    }
}

@Composable
fun glassDialogContainerColor(): Color =
    MaterialTheme.colorScheme.surface.copy(alpha = 0.68f)

/** A compact Material-style alert dialog with a shared frosted-glass treatment. */
@Composable
fun GlassAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    shape: Shape = RoundedCornerShape(30.dp),
    nativeDepthBlur: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
    textButtonSpacing: Dp = 10.dp,
    properties: DialogProperties = DialogProperties()
) {
    // Capture the host Activity before creating the platform dialog. It is
    // painted once in the dialog window so the outside blur and the card enter
    // in the same frame without duplicating any host content.
    val hostView = LocalView.current
    val backdrop = remember(hostView, hostView.width, hostView.height) {
        captureBackdrop(hostView)
    }
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = properties.dismissOnBackPress,
            dismissOnClickOutside = properties.dismissOnClickOutside,
            securePolicy = properties.securePolicy,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = properties.decorFitsSystemWindows
        )
    ) {
        val dialogView = LocalView.current
        // Keep the outside depth treatment in the same Compose transition as
        // the card. This prevents the card appearing one frame before blur.
        GlassDialogWindowEffect(nativeDepthBlur = nativeDepthBlur)
        val scheme = MaterialTheme.colorScheme
        var dialogReady by remember { mutableStateOf(false) }
        val dialogProgress by animateFloatAsState(
            targetValue = if (dialogReady) 1f else 0f,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            label = "glass_dialog_entrance"
        )
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            // On Android 12+ the platform window blurs the live Activity directly.
            // Do not draw the captured Activity over it as well: doing both duplicates
            // every title and date behind the dialog when the host has moved or scaled.
            if (!nativeDepthBlur) {
                backdrop?.let { image ->
                    Canvas(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer { alpha = dialogProgress }
                            .blur(4.dp * dialogProgress, BlurredEdgeTreatment.Unbounded)
                    ) {
                        // A Dialog's AndroidComposeView can move after the first
                        // composition when the device applies system-bar insets.
                        // Read both positions at draw time instead of caching the
                        // pre-layout value, otherwise the snapshot is shifted and
                        // the live page shows through as a duplicate/ghost header.
                        val hostPosition = viewScreenPosition(hostView)
                        val dialogPosition = viewScreenPosition(dialogView)
                        drawImage(
                            image = image,
                            topLeft = androidx.compose.ui.geometry.Offset(
                                x = hostPosition.x - dialogPosition.x,
                                y = hostPosition.y - dialogPosition.y
                            )
                        )
                    }
                }
                Box(
                    Modifier
                        .matchParentSize()
                        .graphicsLayer { alpha = dialogProgress }
                        .background(scheme.surface.copy(alpha = 0.045f))
                )
            }
            Box(
                modifier = modifier
                    .padding(horizontal = 22.dp)
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .graphicsLayer {
                        alpha = dialogProgress
                        scaleX = 0.965f + 0.035f * dialogProgress
                        scaleY = 0.965f + 0.035f * dialogProgress
                        translationY = (1f - dialogProgress) * 12.dp.toPx()
                    }
                    .shadow(
                        elevation = 12.dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.08f),
                        spotColor = Color.Black.copy(alpha = 0.10f)
                    )
                    .clip(shape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                scheme.surface.copy(alpha = 0.70f),
                                scheme.surfaceVariant.copy(alpha = 0.56f),
                                scheme.surface.copy(alpha = 0.64f)
                            )
                        )
                    )
                    .border(
                        BorderStroke(1.dp, scheme.onSurface.copy(alpha = 0.09f)),
                        shape
                    )
                    .onGloballyPositioned {
                        if (!dialogReady) dialogReady = true
                    }
            ) {
                Box(
                    Modifier
                        .matchParentSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    scheme.surface.copy(alpha = 0.70f),
                                    scheme.surfaceVariant.copy(alpha = 0.52f),
                                    scheme.surface.copy(alpha = 0.64f)
                                )
                            )
                        )
                )
                Box(
                    Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.11f),
                                    Color.Transparent,
                                    scheme.primaryContainer.copy(alpha = 0.05f)
                                )
                            )
                        )
                )
                Column(Modifier.fillMaxWidth().padding(contentPadding)) {
                    icon?.let {
                        it()
                        Spacer(Modifier.height(14.dp))
                    }
                    title?.let {
                        Column { it() }
                        Spacer(Modifier.height(14.dp))
                    }
                    text?.let {
                        it()
                        Spacer(Modifier.height(textButtonSpacing))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        dismissButton?.let { action ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = scheme.surfaceVariant.copy(alpha = 0.48f),
                                border = BorderStroke(1.dp, scheme.outline.copy(alpha = 0.16f))
                            ) {
                                action()
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = scheme.primaryContainer.copy(alpha = 0.74f),
                            border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.28f))
                        ) {
                            confirmButton()
                        }
                    }
                }
            }
        }
    }
}

private fun viewScreenPosition(view: android.view.View): androidx.compose.ui.geometry.Offset {
    val location = IntArray(2)
    view.getLocationOnScreen(location)
    return androidx.compose.ui.geometry.Offset(location[0].toFloat(), location[1].toFloat())
}

private fun captureBackdrop(view: android.view.View): ImageBitmap? = runCatching {
    if (view.width <= 0 || view.height <= 0) return@runCatching null
    android.graphics.Bitmap.createBitmap(
        view.width,
        view.height,
        android.graphics.Bitmap.Config.ARGB_8888
    ).also { bitmap ->
        view.draw(android.graphics.Canvas(bitmap))
    }.asImageBitmap()
}.getOrNull()

@Composable
fun GlassDialogTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
}
