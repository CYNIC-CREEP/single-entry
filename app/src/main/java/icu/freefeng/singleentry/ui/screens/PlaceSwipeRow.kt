package icu.freefeng.singleentry.ui.screens

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.data.Place
import icu.freefeng.singleentry.ui.HomePageSettleSpec
import icu.freefeng.singleentry.ui.ledgerModuleShadow
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private val PlaceRowShape = RoundedCornerShape(17.dp)
private val PlaceActionWidth = 76.dp
private val PlaceActionInset = 3.dp

internal enum class PlaceSwipeAction(val fraction: Float) {
    Delete(1f),
    Edit(-1f)
}

internal fun placeSwipeTarget(
    fraction: Float,
    startedOpen: PlaceSwipeAction?,
    velocity: Float,
    flingThreshold: Float
): PlaceSwipeAction? {
    if (fraction == 0f) return null
    val action = if (fraction > 0f) PlaceSwipeAction.Delete else PlaceSwipeAction.Edit
    return action.takeIf {
        ledgerSwipeShouldReveal(abs(fraction), startedOpen == action, velocity * action.fraction, flingThreshold)
    }
}

@Composable
internal fun PlaceSwipeRow(
    place: Place,
    containerColor: Color,
    active: Boolean,
    onActivate: () -> Unit,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val density = LocalDensity.current
    val revealWidthPx = with(density) { (PlaceActionWidth + PlaceActionInset * 2).toPx() }
    val flingThresholdPx = with(density) { 500.dp.toPx() }
    val maxReleaseVelocityPx = with(density) { 1_200.dp.toPx() }
    var fraction by remember { mutableFloatStateOf(0f) }
    var settledAction by remember { mutableStateOf<PlaceSwipeAction?>(null) }
    var startedOpen by remember { mutableStateOf<PlaceSwipeAction?>(null) }
    var dragFromForeground by remember { mutableStateOf(false) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()

    fun settle(action: PlaceSwipeAction?, velocity: Float = 0f) {
        settleJob?.cancel()
        settleJob = null
        val target = action?.fraction ?: 0f
        if (!ValueAnimator.areAnimatorsEnabled() || fraction == target) {
            fraction = target
            settledAction = action
            dragFromForeground = action != null
            return
        }
        settledAction = null
        dragFromForeground = true
        settleJob = scope.launch {
            Animatable(fraction).apply { updateBounds(-1f, 1f) }.animateTo(
                targetValue = target,
                animationSpec = HomePageSettleSpec,
                initialVelocity = velocity.coerceIn(-maxReleaseVelocityPx, maxReleaseVelocityPx) / revealWidthPx
            ) { fraction = value }
            fraction = target
            settledAction = action
            dragFromForeground = action != null
            settleJob = null
        }
    }

    LaunchedEffect(active) {
        if (!active && fraction != 0f) settle(null)
    }

    val dragState = rememberDraggableState { delta ->
        fraction = (fraction + delta / revealWidthPx).coerceIn(-1f, 1f)
    }
    // When the row is closed, its icon owns the gesture and the body can page to another place type.
    // Once revealed, the icon may be offscreen, so the entire visible card can close the action.
    val swipeModifier = Modifier.draggable(
        state = dragState,
        orientation = Orientation.Horizontal,
        startDragImmediately = settleJob != null,
        onDragStarted = {
            onActivate()
            settleJob?.cancel()
            settleJob = null
            startedOpen = settledAction
            settledAction = null
        },
        onDragStopped = { velocity -> settle(placeSwipeTarget(fraction, startedOpen, velocity, flingThresholdPx), velocity) }
    )

    fun openEditor() {
        settle(null)
        onEdit()
    }

    fun requestDelete() {
        settle(null)
        onRequestDelete()
    }

    Box(Modifier.fillMaxWidth().ledgerModuleShadow(PlaceRowShape, strength = 0.68f).clip(PlaceRowShape)) {
        val exposedAction = when {
            fraction > 0f -> PlaceSwipeAction.Delete
            fraction < 0f -> PlaceSwipeAction.Edit
            else -> null
        }
        if (exposedAction != null) {
            val deleting = exposedAction == PlaceSwipeAction.Delete
            val enabled = settledAction == exposedAction
            Box(Modifier.matchParentSize()) {
                Surface(
                    modifier = Modifier.align(if (deleting) AbsoluteAlignment.CenterLeft else AbsoluteAlignment.CenterRight)
                        .padding(PlaceActionInset)
                        .width(PlaceActionWidth)
                        .fillMaxHeight()
                        .then(
                            if (enabled) Modifier.clickable(
                                role = Role.Button,
                                onClick = if (deleting) ::requestDelete else ::openEditor
                            ) else Modifier.clearAndSetSemantics { hideFromAccessibility() }
                        ),
                    shape = PlaceRowShape,
                    color = if (deleting) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (deleting) {
                            Text("删除", color = MaterialTheme.colorScheme.onErrorContainer, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(
                                Icons.Rounded.Edit,
                                "编辑地点",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    }
                }
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth().absoluteOffset { IntOffset((fraction * revealWidthPx).roundToInt(), 0) }
                .semantics {
                    customActions = listOf(
                        CustomAccessibilityAction("编辑地点") { openEditor(); true },
                        CustomAccessibilityAction("删除地点") { requestDelete(); true }
                    )
                }
                .then(if (dragFromForeground) swipeModifier else Modifier)
                .clickable(onClick = onOpen),
            shape = PlaceRowShape,
            colors = CardDefaults.cardColors(containerColor = containerColor)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 7.dp, end = 13.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(48.dp).then(if (dragFromForeground) Modifier else swipeModifier),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(36.dp)) {
                        Box(contentAlignment = Alignment.Center) { PlaceKindIcon(place.kind, Modifier.size(25.dp)) }
                    }
                }
                Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(place.name, fontWeight = FontWeight.SemiBold)
                    if (place.aliases.isNotEmpty()) {
                        Text(
                            "别名：${place.aliases.joinToString("、")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
