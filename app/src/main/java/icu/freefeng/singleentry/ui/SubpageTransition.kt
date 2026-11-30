package icu.freefeng.singleentry.ui

import android.animation.ValueAnimator
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path as GraphicsPath
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.abs
import kotlin.math.roundToInt

// Retain the old visible travel time without holding touches after landing.
internal const val DefaultSubpageTransformMillis = 360
internal const val DailyLedgerTransformMillis = 385
private val TransformEasing = CubicBezierEasing(0.25f, 0f, 0.25f, 1f)
internal val LocalSubpageActive = staticCompositionLocalOf { true }
private val LocalOrigins = staticCompositionLocalOf<SubpageOrigins?> { null }

private class SubpageOrigins {
    val byKey = mutableMapOf<Any, SubpageOrigin>()
}

private class SubpageOrigin(
    val layer: GraphicsLayer,
    val color: Color,
    val radius: Float,
    val borderWidth: Float,
    val border: Color
) {
    var coordinates: LayoutCoordinates? = null
}

private data class ResolvedOrigin(val rect: Rect, val origin: SubpageOrigin)

/** Register the outside of the clickable surface, in the host's layout coordinate system. */
@Composable
internal fun Modifier.subpageOrigin(
    key: Any,
    color: Color,
    radius: Dp = 0.dp,
    borderWidth: Dp = 0.dp,
    border: Color = Color.Transparent
): Modifier {
    val registry = LocalOrigins.current ?: return this
    val layer = rememberGraphicsLayer()
    val density = LocalDensity.current
    val origin = remember(layer, color, radius, borderWidth, border, density) {
        with(density) { SubpageOrigin(layer, color, radius.toPx(), borderWidth.toPx(), border) }
    }
    DisposableEffect(registry, key, origin) {
        registry.byKey[key] = origin
        onDispose { if (registry.byKey[key] === origin) registry.byKey.remove(key) }
    }
    return onGloballyPositioned { origin.coordinates = it }.drawWithContent {
        layer.record { this@drawWithContent.drawContent() }
        drawLayer(layer)
    }
}

@Composable
internal fun SubpageBackHandler(enabled: Boolean = true, onBack: () -> Unit) {
    BackHandler(enabled = enabled && LocalSubpageActive.current, onBack = onBack)
}

private class ContainerTransition<Route : Any>(
    val parent: Route,
    val child: Route,
    val sourceKey: Any?,
    opening: Boolean
) {
    val progress = Animatable(if (opening) 0f else 1f)
    var origin by mutableStateOf<ResolvedOrigin?>(null)
}

/**
 * Route ownership stays with the calling screen. A parent that supplies a
 * paged source can stay laid out while its child is open.
 */
@Composable
internal fun <Route : Any> SubpageTransitionHost(
    route: Route,
    parentOf: (Route) -> Route?,
    modifier: Modifier = Modifier,
    originFor: (parent: Route, child: Route) -> Any? = { _, child -> child },
    fallbackOriginFor: (parent: Route, child: Route) -> Any? = { _, _ -> null },
    isActive: Boolean = true,
    preserveState: (Route) -> Boolean = { true },
    durationMillisFor: (child: Route) -> Int = { DefaultSubpageTransformMillis },
    retainParentFor: (child: Route) -> Boolean = { false },
    content: @Composable (Route) -> Unit
) {
    val parents by rememberUpdatedState(parentOf)
    val originsFor by rememberUpdatedState(originFor)
    val fallbackFor by rememberUpdatedState(fallbackOriginFor)
    val durationFor by rememberUpdatedState(durationMillisFor)
    val active = isActive && LocalSubpageActive.current
    val stateHolder = rememberSaveableStateHolder()
    val registries = remember { mutableMapOf<Route, SubpageOrigins>() }
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val focusManager = LocalFocusManager.current
    val host = remember { arrayOfNulls<LayoutCoordinates>(1) }
    var hostSize by remember { mutableStateOf(IntSize.Zero) }
    val geometryKey = Triple(hostSize, density, layoutDirection)
    var lastGeometry by remember { mutableStateOf(geometryKey) }
    var previous by remember { mutableStateOf(route) }
    var transition by remember { mutableStateOf<ContainerTransition<Route>?>(null) }

    LaunchedEffect(route, geometryKey, active) {
        val from = previous
        previous = route
        if (from != route && active) focusManager.clearFocus()
        if (geometryKey != lastGeometry || !active || !ValueAnimator.areAnimatorsEnabled()) {
            lastGeometry = geometryKey
            transition = null
            return@LaunchedEffect
        }
        if (route == from) return@LaunchedEffect
        val existing = transition
        val next = when {
            existing != null && route in listOf(existing.parent, existing.child) -> existing
            parents(route) == from -> ContainerTransition(from, route, originsFor(from, route), opening = true)
            parents(from) == route -> ContainerTransition(route, from, originsFor(route, from), opening = false)
            else -> null
        }
        if (next?.sourceKey == null) {
            transition = null
            return@LaunchedEffect
        }
        transition = next
        fun measuredOrigin(): ResolvedOrigin? {
            val coordinates = host[0]?.takeIf { it.isAttached } ?: return null
            val sources = registries[next.parent]?.byKey ?: return null
            fun resolve(key: Any?): ResolvedOrigin? {
                val source = sources[key] ?: return null
                val point = source.coordinates?.takeIf { it.isAttached } ?: return null
                val raw = coordinates.localBoundingBoxOf(point, clipBounds = false)
                val clipped = coordinates.localBoundingBoxOf(point, clipBounds = true)
                return if (isVisibleSubpageOrigin(raw, clipped, hostSize)) ResolvedOrigin(raw, source) else null
            }
            return resolve(next.sourceKey) ?: resolve(fallbackFor(next.parent, next.child))
        }
        if (next.origin == null) {
            var measured = measuredOrigin()
            if (measured == null) {
                // Returning can restore a LazyColumn which needs a layout pass
                // before its source row re-registers at its scrolled position.
                withFrameNanos { }
                measured = measuredOrigin()
                if (measured == null) {
                    withFrameNanos { }
                    measured = measuredOrigin()
                }
            }
            next.origin = measured
        }
        if (next.origin != null) {
            val target = if (route == next.child) 1f else 0f
            val duration = (durationFor(next.child) * abs(target - next.progress.value)).roundToInt()
            if (duration > 0) next.progress.animateTo(target, tween(duration, easing = LinearEasing))
        }
        if (transition === next) transition = null
    }

    val running = transition
    val retainedParent = parents(previous)?.takeIf { retainParentFor(previous) }
    val rendered = when {
        running != null -> listOf(running.parent, running.child)
        retainedParent != null -> listOf(retainedParent, previous)
        else -> listOf(previous)
    }
    val paper = LocalPageBackgroundColor.current
    Box(
        modifier.fillMaxSize()
            .onSizeChanged { hostSize = it }
            .onGloballyPositioned { host[0] = it }
            .then(if (running == null && active) Modifier else Modifier.blockSubpageTouches())
    ) {
        rendered.forEach { page ->
            key(page) {
                val selected = active && route == page
                val hiddenParent = running == null && page == retainedParent
                val registry = remember(page) { SubpageOrigins() }
                DisposableEffect(page, registry) {
                    registries[page] = registry
                    onDispose { if (registries[page] === registry) registries.remove(page) }
                }
                Box(
                    Modifier.fillMaxSize()
                        .then(if (selected) Modifier else Modifier
                            .focusProperties { canFocus = false }
                            .clearAndSetSemantics { hideFromAccessibility() })
                        .then(when {
                            hiddenParent -> Modifier.blockSubpageTouches().drawWithContent {}
                            running != null && page == running.child -> Modifier.drawWithContent {
                                val source = running.origin
                                if (source != null) drawTransform(source, running.progress.value, paper)
                                // Keep the open child visible while measuring its return target.
                                else if (running.progress.value == 1f) {
                                    drawRect(paper)
                                    drawContent()
                                }
                            }
                            else -> Modifier
                        })
                ) {
                    CompositionLocalProvider(LocalSubpageActive provides selected, LocalOrigins provides registry) {
                        if (preserveState(page)) stateHolder.SaveableStateProvider(page.toString()) { content(page) }
                        else content(page)
                    }
                }
            }
        }
    }
}

private fun Modifier.blockSubpageTouches(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
    }
}

internal fun isVisibleSubpageOrigin(rect: Rect, clipped: Rect, host: IntSize): Boolean =
    rect.width >= 1f && rect.height >= 1f &&
        rect.left >= -1f && rect.top >= -1f &&
        rect.right <= host.width + 1f && rect.bottom <= host.height + 1f &&
        (rect.width * rect.height) <= host.width.toLong() * host.height * 0.82f &&
        abs(rect.left - clipped.left) <= 1f && abs(rect.top - clipped.top) <= 1f &&
        abs(rect.right - clipped.right) <= 1f && abs(rect.bottom - clipped.bottom) <= 1f

internal data class SubpageFrame(
    val bounds: Rect,
    val radius: Float,
    val sourceAlpha: Float,
    val childAlpha: Float,
    val backgroundProgress: Float
)

internal fun subpageFrame(origin: Rect, destination: Rect, radius: Float, time: Float): SubpageFrame {
    val progress = TransformEasing.transform(time.coerceIn(0f, 1f))
    // The old content remains present while the clipped destination is
    // revealed. Use the very same handoff when returning to the source.
    val handoff = smoothStep((progress - 0.28f) / (0.74f - 0.28f))
    return SubpageFrame(
        Rect(
            lerp(origin.left, destination.left, progress),
            lerp(origin.top, destination.top, progress),
            lerp(origin.right, destination.right, progress),
            lerp(origin.bottom, destination.bottom, progress)
        ),
        lerp(minOf(radius, origin.width / 2, origin.height / 2), 0f, progress),
        1f - handoff,
        handoff,
        progress
    )
}

private fun smoothStep(value: Float): Float {
    val p = value.coerceIn(0f, 1f)
    return p * p * (3f - 2f * p)
}

private fun ContentDrawScope.drawTransform(source: ResolvedOrigin, time: Float, paper: Color) {
    if (time <= 0f) return
    if (time >= 1f) {
        drawRect(paper)
        drawContent()
        return
    }
    val frame = subpageFrame(source.rect, Rect(0f, 0f, size.width, size.height), source.origin.radius, time)
    val corner = CornerRadius(frame.radius)
    val path = GraphicsPath().apply { addRoundRect(RoundRect(frame.bounds, corner)) }
    clipPath(path) {
        drawRoundRect(
            color = lerp(source.origin.color.compositeOver(paper), paper, frame.backgroundProgress),
            topLeft = frame.bounds.topLeft,
            size = frame.bounds.size,
            cornerRadius = corner
        )
        if (frame.sourceAlpha > 0f && source.origin.coordinates?.isAttached == true) drawIntoCanvas { canvas ->
            canvas.saveLayer(source.rect, Paint().apply { alpha = frame.sourceAlpha })
            translate(source.rect.left, source.rect.top) { drawLayer(source.origin.layer) }
            canvas.restore()
        }
        if (frame.childAlpha == 1f) this@drawTransform.drawContent()
        else if (frame.childAlpha > 0f) drawIntoCanvas { canvas ->
            canvas.saveLayer(frame.bounds, Paint().apply { alpha = frame.childAlpha })
            this@drawTransform.drawContent()
            canvas.restore()
        }
        if (source.origin.borderWidth > 0f) drawRoundRect(
            color = source.origin.border.copy(alpha = source.origin.border.alpha * (1f - frame.backgroundProgress)),
            topLeft = frame.bounds.topLeft,
            size = frame.bounds.size,
            cornerRadius = corner,
            style = Stroke(source.origin.borderWidth * 2f)
        )
    }
}
