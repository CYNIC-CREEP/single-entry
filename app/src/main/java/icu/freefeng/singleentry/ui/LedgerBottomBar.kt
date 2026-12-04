package icu.freefeng.singleentry.ui

import android.animation.ValueAnimator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sign

internal enum class RootTab(val label: String, val icon: ImageVector) {
    HOME("首页", Icons.Rounded.Home),
    PROFILE("我", Icons.Rounded.Person)
}

@Composable
internal fun rememberRootMotionEnabled(): Boolean {
    val durationScale = rememberCoroutineScope().coroutineContext[MotionDurationScale]
    return durationScale?.let { it.scaleFactor > 0f } ?: ValueAnimator.areAnimatorsEnabled()
}

private val RootSwitchEasing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
private val BottomRailMaxWidth = 144.dp
private val BottomLensGap = 4.dp

/** One path for every root destination. The pager owns both the accepted target and scroll. */
internal suspend fun PagerState.moveToRootTab(tab: RootTab, motionEnabled: Boolean) {
    val page = tab.ordinal
    if (page == targetPage && (isScrollInProgress || currentPageOffsetFraction == 0f)) return
    if (!motionEnabled) {
        scrollToPage(page)
        return
    }
    scroll {
        updateTargetPage(page)
        val pageStride = layoutInfo.pageSize + layoutInfo.pageSpacing
        val distance = (page - currentPage - currentPageOffsetFraction) * pageStride
        var consumed = 0f
        animate(0f, distance, animationSpec = tween(260, easing = RootSwitchEasing)) { position, _ ->
            consumed += scrollBy(position - consumed)
        }
    }
}

@Composable
internal fun LedgerBottomBar(
    selectedTab: RootTab,
    motionEnabled: Boolean,
    modifier: Modifier = Modifier,
    onSelected: (RootTab) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val gesture = remember { BottomBarGesture() }
    val latestSelection by rememberUpdatedState(onSelected)
    val tabBounds = remember { mutableStateMapOf<RootTab, Rect>() }
    var barBounds by remember { mutableStateOf(Rect.Zero) }
    fun localSlots() = tabBounds.mapValues { (_, bounds) -> bounds.translate(-barBounds.topLeft) }

    val direction = LocalLayoutDirection.current
    val geometry = barBounds.size to direction
    var lastGeometry by remember { mutableStateOf<Pair<Size, LayoutDirection>?>(null) }
    val center = remember { Animatable(0f) }
    val water = remember { Animatable(0f) }
    var previousTab by remember { mutableStateOf(selectedTab) }
    LaunchedEffect(selectedTab, motionEnabled) {
        val from = previousTab
        previousTab = selectedTab
        if (!motionEnabled) {
            water.snapTo(0f)
        } else if (from != selectedTab) {
            val oldX = tabBounds[from]?.center?.x
            val newX = tabBounds[selectedTab]?.center?.x
            val travel = if (oldX != null && newX != null) newX - oldX
            else (selectedTab.ordinal - from.ordinal).toFloat() * if (direction == LayoutDirection.Rtl) -1f else 1f
            // One impulse on a committed tab change. Reversing direction disturbs
            // the current surface rather than starting a second lens or an idle loop.
            water.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.43f, stiffness = 380f, visibilityThreshold = 0.012f),
                initialVelocity = sign(travel) * 25f
            )
        }
    }
    val previewTab by remember {
        derivedStateOf {
            gesture.dragX?.let { bottomBarTargetAt(localSlots(), it) } ?: gesture.pressedTab
        }
    }
    val targetSlot = tabBounds[gesture.pressedTab ?: selectedTab]?.translate(-barBounds.topLeft)
    val targetX = targetSlot?.center?.x
    val release = gesture.release
    LaunchedEffect(targetX, geometry, release, motionEnabled) {
        val x = targetX ?: return@LaunchedEffect
        if (lastGeometry != geometry || !motionEnabled) {
            center.snapTo(x)
            lastGeometry = geometry
            release?.needsSeed = false
            return@LaunchedEffect
        }
        if (release?.needsSeed == true) {
            center.snapTo(release.x)
            release.needsSeed = false
        }
        center.animateTo(x, spring(dampingRatio = 0.88f, stiffness = 330f, visibilityThreshold = 0.5f))
    }
    // A touch can go down and up between frames. Let a quick tap finish its
    // press feedback, while releasing a drag immediately hands off to the spring.
    val tapPulse = gesture.tapPulse
    LaunchedEffect(tapPulse, motionEnabled) {
        if (tapPulse != null) {
            if (motionEnabled) delay(145)
            if (gesture.tapPulse === tapPulse) gesture.tapPulse = null
        }
    }
    val expanding = gesture.pressedTab != null || tapPulse != null
    val growth = animateFloatAsState(
        targetValue = if (motionEnabled && expanding) 1f else 0f,
        animationSpec = if (expanding) tween(110, easing = RootSwitchEasing)
        else spring(dampingRatio = 0.87f, stiffness = 420f),
        label = "bottom_rail_and_lens_lift"
    )
    Box(
        modifier.fillMaxWidth().navigationBarsPadding()
            .padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.widthIn(max = BottomRailMaxWidth).fillMaxWidth()
                .onGloballyPositioned { barBounds = it.rootRect() }
                .pointerInput(geometry) {
                    // One owner handles touch taps and drags. Child tabs remain
                    // selectable for keyboard/accessibility activation.
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        if (down.isConsumed) return@awaitEachGesture
                        val slots = localSlots()
                        if (slots.size != RootTab.entries.size) return@awaitEachGesture
                        val startingTab = slots.entries.firstOrNull { down.position in it.value }?.key
                            ?: bottomBarTargetAt(slots, down.position.x) ?: return@awaitEachGesture
                        val startX = slots.getValue(startingTab).center.x
                        down.consume()
                        gesture.tapPulse = null
                        gesture.pressedTab = startingTab
                        var horizontalDrag = false
                        var dragAnchorX = startX
                        var slopX = 0f
                        var destination: RootTab? = null
                        try {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val current = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (current.isConsumed) break
                                val delta = current.position - down.position
                                if (!horizontalDrag && abs(delta.y) > viewConfiguration.touchSlop && abs(delta.y) > abs(delta.x)) {
                                    current.consume()
                                    break
                                }
                                if (!horizontalDrag && abs(delta.x) > viewConfiguration.touchSlop) {
                                    horizontalDrag = true
                                    // Grab the lens where it is drawn, even if it is
                                    // still springing towards the pressed tab.
                                    dragAnchorX = gesture.release?.takeIf { it.needsSeed }?.x
                                        ?: if (geometry == lastGeometry) center.value else startX
                                    slopX = sign(delta.x) * viewConfiguration.touchSlop
                                }
                                if (horizontalDrag) {
                                    gesture.dragX = bottomBarDragCenter(slots, dragAnchorX, delta.x - slopX)
                                }
                                current.consume()
                                val outsideVertically = current.position.y < -size.height || current.position.y > size.height * 2f
                                if (outsideVertically) break
                                if (!current.pressed) {
                                    destination = if (horizontalDrag) {
                                        bottomBarTargetAt(slots, gesture.dragX ?: startX)
                                    } else if (current.position.y in 0f..size.height.toFloat()) startingTab else null
                                    break
                                }
                            }
                        } finally {
                            gesture.dragX?.let { gesture.release = LensRelease(it) }
                            gesture.dragX = null
                            gesture.pressedTab = null
                        }
                        destination?.let { tab ->
                            if (!horizontalDrag) gesture.tapPulse = Any()
                            latestSelection(tab)
                        }
                    }
                }
                .drawBehind {
                    val lift = if (motionEnabled) growth.value.coerceIn(0f, 1f) else 0f
                    val rail = bottomRailBounds(size, lift, 3.dp.toPx())
                    drawBarCapsule(rail, colors)
                    val slot = targetSlot ?: return@drawBehind
                    val x = gesture.dragX ?: gesture.release?.takeIf { it.needsSeed }?.x
                        ?: if (motionEnabled && geometry == lastGeometry) center.value else slot.center.x
                    val lens = bottomLensBounds(slot, x, size, rail, lift, BottomLensGap.roundToPx().toFloat(), 3.dp.toPx())
                    val wave = if (motionEnabled) water.value.coerceIn(-1f, 1f) else 0f
                    drawTabLens(bottomLensFluidBounds(lens, wave), colors, lift, wave)
                }
        ) {
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(BottomLensGap)
                    .selectableGroup()
            ) {
                for (tab in RootTab.entries) {
                    BottomNavItem(
                        tab = tab,
                        selected = tab == selectedTab,
                        emphasized = tab == (previewTab ?: selectedTab),
                        motionEnabled = motionEnabled,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                            .onGloballyPositioned { tabBounds[tab] = it.rootRect() },
                        onClick = { latestSelection(tab) }
                    )
                }
            }
        }
    }
}

private class BottomBarGesture {
    var pressedTab by mutableStateOf<RootTab?>(null)
    var dragX by mutableStateOf<Float?>(null)
    var release by mutableStateOf<LensRelease?>(null)
    var tapPulse by mutableStateOf<Any?>(null)
}

private class LensRelease(val x: Float) {
    var needsSeed by mutableStateOf(true)
}

private fun LayoutCoordinates.rootRect(): Rect = Rect(positionInRoot(), Size(size.width.toFloat(), size.height.toFloat()))

@Composable
private fun BottomNavItem(
    tab: RootTab,
    selected: Boolean,
    emphasized: Boolean,
    motionEnabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val targetTint = if (emphasized) colors.onPrimaryContainer else colors.onSurfaceVariant
    val tint = animateColorAsState(targetTint, tween(150, easing = RootSwitchEasing), label = "nav_item_tint")
    Box(
        modifier.heightIn(min = 48.dp).selectable(
            selected = selected,
            role = Role.Tab,
            interactionSource = null,
            indication = null,
            onClick = onClick
        ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            tab.icon,
            contentDescription = tab.label,
            modifier = Modifier.size(22.dp),
            tint = if (motionEnabled) tint.value else targetTint
        )
    }
}

internal fun bottomBarSelectedFill(colors: ColorScheme): Color = lerp(colors.surface, colors.primaryContainer, 0.78f)

private fun DrawScope.drawBarCapsule(bounds: Rect, colors: ColorScheme) {
    val dark = colors.surface.luminance() < 0.5f
    val shadow = if (dark) Color.Black else lerp(colors.primary, colors.onSurface, 0.65f)
    for (step in 6 downTo 1) {
        val spread = (step * 0.68f).dp.toPx()
        drawRoundRect(
            color = shadow.copy(alpha = (if (dark) 0.032f else 0.021f) * (7 - step) / 6f),
            topLeft = bounds.topLeft + Offset(-spread, 2.dp.toPx() - spread),
            size = Size(bounds.width + spread * 2, bounds.height + spread * 2),
            cornerRadius = CornerRadius(bounds.height / 2 + spread)
        )
    }
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(colors.surface, lerp(colors.surface, colors.surfaceContainer, 0.62f)),
            startY = bounds.top,
            endY = bounds.bottom
        ),
        topLeft = bounds.topLeft,
        size = bounds.size,
        cornerRadius = CornerRadius(bounds.height / 2)
    )
}

private fun DrawScope.drawTabLens(rect: Rect, colors: ColorScheme, lift: Float, wave: Float) {
    val dark = colors.surface.luminance() < 0.5f
    val fill = bottomBarSelectedFill(colors)
    val rounding = minOf(rect.height, rect.width) / 2f
    val motion = abs(wave)
    val depth = maxOf(lift, motion * 0.82f)
    val glassEdge = lerp(fill, colors.primary, if (dark) 0.23f else 0.14f)
    if (depth > 0.01f) {
        for (step in 4 downTo 1) {
            val spread = (step * 0.9f).dp.toPx() * depth
            val wake = Offset(wave * (1 + step * 0.2f).dp.toPx(), (0.9f + motion * 1.8f).dp.toPx())
            drawRoundRect(
                color = glassEdge.copy(alpha = (if (dark) 0.15f else 0.10f) * depth * (5 - step) / 4f),
                topLeft = rect.topLeft + wake - Offset(spread, spread),
                size = Size(rect.width + 2 * spread, rect.height + 2 * spread),
                cornerRadius = CornerRadius(rounding + spread)
            )
        }
    }
    if (lift <= 0f) {
        drawRoundRect(
            color = fill,
            topLeft = rect.topLeft,
            size = rect.size,
            cornerRadius = CornerRadius(rounding)
        )
        return
    }

    // Pressing brings back the refraction. Fade it into the solid fill as the lens settles.
    fun refract(tint: Color) = lerp(fill, tint, lift)
    drawRoundRect(
        brush = Brush.verticalGradient(
            0f to refract(lerp(fill, colors.surface, if (dark) 0.28f else 0.48f).copy(alpha = 0.91f)),
            0.42f to refract(fill.copy(alpha = if (dark) 0.68f else 0.54f)),
            0.79f to refract(lerp(fill, glassEdge, 0.30f).copy(alpha = 0.85f)),
            1f to refract(glassEdge.copy(alpha = if (dark) 0.69f else 0.77f)),
            startY = rect.top,
            endY = rect.bottom
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = CornerRadius(rounding)
    )
    val outline = Path().apply { addRoundRect(RoundRect(rect, CornerRadius(rounding))) }
    clipPath(outline) {
        val glint = Color.White.copy(alpha = ((if (dark) 0.16f else 0.49f) + motion * 0.12f) * lift)
        drawOval(
            brush = Brush.radialGradient(
                listOf(glint, Color.Transparent),
                center = Offset(rect.center.x + rect.width * (wave * 0.26f - 0.15f), rect.top + rect.height * 0.11f),
                radius = rect.width * 0.47f
            ),
            topLeft = rect.topLeft,
            size = rect.size
        )
        if (motion > 0.01f) drawLensCaustic(rect, wave, dark, lift)
    }
    val highlightInset = 0.45.dp.toPx()
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = (if (dark) 0.44f else 0.94f) * lift),
                Color.Transparent,
                glassEdge.copy(alpha = (if (dark) 0.30f else 0.40f) * lift)
            ),
            startY = rect.top,
            endY = rect.bottom
        ),
        topLeft = rect.topLeft + Offset(highlightInset, highlightInset),
        size = Size(rect.width - highlightInset * 2f, rect.height - highlightInset * 2f),
        cornerRadius = CornerRadius(rounding - highlightInset),
        style = Stroke(highlightInset * 2f)
    )
}

private fun DrawScope.drawLensCaustic(rect: Rect, wave: Float, dark: Boolean, pressure: Float) {
    val energy = abs(wave)
    val x = rect.center.x + wave * rect.width * 0.32f
    val lift = rect.height * energy * 0.19f
    val crest = rect.top + rect.height * 0.24f
    val width = rect.width * 0.48f
    val reflectedLight = Path().apply {
        moveTo(x - width, crest + lift)
        cubicTo(x - width * 0.42f, crest - lift, x + width * 0.16f, crest - lift, x + width, crest + lift)
        cubicTo(x + width * 0.18f, crest + lift * 0.47f, x - width * 0.40f, crest + lift * 0.28f, x - width, crest + lift)
        close()
    }
    drawPath(
        path = reflectedLight,
        brush = Brush.horizontalGradient(
            listOf(
                Color.Transparent,
                Color.White.copy(alpha = energy * pressure * (if (dark) 0.37f else 0.77f)),
                Color.Transparent
            ),
            startX = x - width,
            endX = x + width
        )
    )
}

internal fun bottomLensFluidBounds(rest: Rect, wave: Float): Rect {
    val energy = abs(wave)
    val spread = rest.width * 0.024f * energy
    val lift = rest.height * 0.045f * wave
    return Rect(rest.left - spread, rest.top - lift, rest.right + spread, rest.bottom + lift * 0.35f)
}

internal fun bottomBarTargetAt(slots: Map<RootTab, Rect>, x: Float): RootTab? =
    slots.minByOrNull { (_, slot) -> abs(x - slot.center.x) }?.key

internal fun bottomBarDragCenter(slots: Map<RootTab, Rect>, startX: Float, deltaX: Float): Float =
    (startX + deltaX).coerceIn(slots.minOf { it.value.center.x }, slots.maxOf { it.value.center.x })

internal fun bottomRailBounds(bar: Size, pressure: Float, maxBottomGrowth: Float): Rect {
    val lift = pressure.coerceIn(0f, 1f)
    val outward = bar.width * 0.020f * lift
    val growth = bar.height * 0.10f * lift
    val bottom = minOf(growth / 2f, maxBottomGrowth)
    return Rect(-outward, -(growth - bottom), bar.width + outward, bar.height + bottom)
}

internal fun bottomLensBounds(
    slot: Rect,
    centerX: Float,
    baseRail: Size,
    rail: Rect,
    pressure: Float,
    gap: Float,
    overhang: Float
): Rect {
    val progress = pressure.coerceIn(0f, 1f)
    val insideWidth = baseRail.width - gap * 2f
    val restHeight = baseRail.height - gap * 2f
    val restWidth = maxOf(slot.width, restHeight).coerceAtMost(insideWidth)
    // The row shares this inset. At either end, the thumb and rail caps
    // share a center: subtracting gap from their radii gives the same
    // clearance all the way round the arc, as on the straight edges.
    val restCenterX = centerX.coerceIn(gap + restWidth / 2f, baseRail.width - gap - restWidth / 2f)
    val fullHeight = restHeight * 1.40f
    val fullWidth = maxOf(restWidth * 1.13f, fullHeight).coerceAtMost(baseRail.width)
    val width = restWidth + (fullWidth - restWidth) * progress
    val height = restHeight + (fullHeight - restHeight) * progress
    val x = restCenterX + (centerX - restCenterX) * progress
    val bottom = minOf(baseRail.height / 2f + height / 2f, rail.bottom + overhang * progress)
    val leftLimit = gap + (rail.left - overhang - gap) * progress
    val rightLimit = baseRail.width - gap + (rail.right + overhang - baseRail.width + gap) * progress
    return Rect(maxOf(x - width / 2f, leftLimit), bottom - height,
        minOf(x + width / 2f, rightLimit), bottom)
}
