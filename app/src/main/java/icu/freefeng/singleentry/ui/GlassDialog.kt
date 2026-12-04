package icu.freefeng.singleentry.ui

import android.graphics.drawable.ColorDrawable
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.widthIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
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

internal val DialogSectionSpacing = 12.dp
private const val DialogScrimAlpha = 0.28f

@Composable
fun GlassDialogWindowEffect(dimBackground: Boolean = false) {
    val view = LocalView.current
    val darkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    DisposableEffect(view, dimBackground, darkTheme) {
        val window = (view.parent as? DialogWindowProvider)?.window
        window?.let {
            it.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
            WindowCompat.getInsetsController(it, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
            it.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            if (dimBackground) it.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            else it.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            it.setDimAmount(if (dimBackground) DialogScrimAlpha else 0f)
        }
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND) }
    }
}

@Composable
fun glassDialogContainerColor(): Color =
    MaterialTheme.colorScheme.surface.copy(alpha = 1f)

internal fun softenedDialogOutline(surface: Color, outline: Color, focused: Boolean): Color =
    lerp(surface, outline, if (focused) 0.86f else 0.66f)

@Composable
internal fun glassDialogOutlineColor(focused: Boolean = false): Color =
    MaterialTheme.colorScheme.let { softenedDialogOutline(it.surface, it.outline, focused) }

@Composable
internal fun glassDialogFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = glassDialogOutlineColor(focused = true),
    unfocusedBorderColor = glassDialogOutlineColor(),
)

@Composable
fun GlassAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
    sectionSpacing: Dp = DialogSectionSpacing,
    properties: DialogProperties = DialogProperties(),
    scrollText: Boolean = false,
    titleSpacing: Dp = sectionSpacing
) {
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
        GlassDialogWindowEffect()
        val scheme = MaterialTheme.colorScheme
        var dialogReady by remember { mutableStateOf(false) }
        val dialogProgress by animateFloatAsState(
            targetValue = if (dialogReady) 1f else 0f,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            label = "glass_dialog_entrance"
        )
        val imeInsets = if (properties.decorFitsSystemWindows) Modifier else Modifier.imePadding()
        val cardColor = glassDialogContainerColor()
        val dismiss by rememberUpdatedState(onDismissRequest)
        val outsideTap = if (properties.dismissOnClickOutside) {
            Modifier.pointerInput(Unit) { detectTapGestures { dismiss() } }
        } else {
            Modifier
        }
        // The full-window scrim handles outside taps. Keep the card in the hit
        // target chain so taps in its padding never fall through to the scrim.
        val cardHitTarget = if (properties.dismissOnClickOutside) {
            Modifier.pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent()
                }
            }
        } else {
            Modifier
        }
        Box(Modifier.fillMaxSize().then(imeInsets), contentAlignment = Alignment.Center) {
            Box(
                Modifier.matchParentSize()
                    .then(outsideTap)
                    .graphicsLayer { alpha = dialogProgress }
                    .background(scheme.scrim.copy(alpha = DialogScrimAlpha))
            )
            Box(
                modifier = modifier
                    .padding(horizontal = 22.dp, vertical = 12.dp)
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = 0.975f + 0.025f * dialogProgress
                        scaleY = scaleX
                    }
                    .shadow(6.dp, shape, clip = false)
                    .clip(shape)
                    .then(cardHitTarget)
                    .background(cardColor)
                    .border(BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.4f)), shape)
                    .onGloballyPositioned { dialogReady = true }
            ) {
                CompositionLocalProvider(LocalContentColor provides scheme.onSurface) {
                    Column(
                        Modifier.fillMaxWidth()
                            .graphicsLayer { alpha = dialogProgress }
                            .padding(contentPadding)
                    ) {
                        icon?.let {
                            it()
                            Spacer(Modifier.height(12.dp))
                        }
                        title?.let {
                            ProvideTextStyle(MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)) {
                                it()
                            }
                            Spacer(Modifier.height(titleSpacing))
                        }
                        text?.let {
                            // Reserve room for actions and keep a finite height for nested lists.
                            val content = Modifier.weight(1f, fill = false).fillMaxWidth()
                            Box(if (scrollText) content.verticalScroll(rememberScrollState()) else content) {
                                it()
                            }
                            Spacer(Modifier.height(sectionSpacing))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            dismissButton?.invoke()
                            Surface(shape = LedgerControlShape, color = scheme.primaryContainer) {
                                confirmButton()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GlassDialogTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
}
