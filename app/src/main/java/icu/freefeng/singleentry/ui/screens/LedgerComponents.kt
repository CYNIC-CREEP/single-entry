package icu.freefeng.singleentry.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.defaultCategories
import icu.freefeng.singleentry.data.defaultIncomeSources
import icu.freefeng.singleentry.data.markerEmojiOf
import icu.freefeng.singleentry.data.markerLabelOf
import kotlinx.coroutines.withTimeoutOrNull
import icu.freefeng.singleentry.ui.GlassDialogWindowEffect
import icu.freefeng.singleentry.ui.formatSignedMoney
import icu.freefeng.singleentry.ui.glassDialogContainerColor
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.ui.shortTime
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LedgerEntryRow(
    entry: LedgerEntry,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    showSpecificTime: Boolean = false,
    hideMarkers: Boolean = false,
    onClick: () -> Unit,
    onMarkerClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onSwipeDelete: (() -> Unit)? = null
) {
    if (entry.type == EntryType.NOTE) {
        SwipeRevealContainer(modifier, !selectionMode, onSwipeDelete) { swipeModifier, handleModifier ->
            Card(
                modifier = swipeModifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick),
                shape = RoundedCornerShape(19.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer
                )
            ) {
                Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = handleModifier.size(43.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("📝", style = MaterialTheme.typography.titleLarge)
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text("今日备注", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        Text(entry.title, color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.82f))
                    }
                    if (selectionMode) {
                        Icon(
                            if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                        )
                    }
                }
            }
        }
        return
    }
    val details = if (hideMarkers) "" else listOfNotNull(
        markerLabelOf(entry),
        entry.placeName,
        shortTime(entry.timestamp).takeIf { showSpecificTime }
    ).joinToString(" · ")
    SwipeRevealContainer(modifier, !selectionMode, onSwipeDelete) { swipeModifier, handleModifier ->
        Card(
            modifier = swipeModifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick),
            shape = RoundedCornerShape(19.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
            )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(
                    horizontal = if (hideMarkers) 16.dp else 13.dp,
                    vertical = if (hideMarkers && !selectionMode) 9.dp else 11.dp
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!hideMarkers) {
                    Box(
                        modifier = handleModifier.size(43.dp).clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.68f))
                            .clickable(enabled = !selectionMode && onMarkerClick != null) { onMarkerClick?.invoke() },
                        contentAlignment = Alignment.Center
                    ) {
                        if (entry.type == EntryType.EXPENSE) {
                            CategoryMarkerIcon(
                                value = entry.category,
                                fallbackEmoji = markerEmojiOf(entry),
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Text(markerEmojiOf(entry))
                        }
                    }
                }
                Column(
                    Modifier.weight(1f).then(
                        if (hideMarkers) Modifier.padding(end = 10.dp) else Modifier.padding(horizontal = 11.dp)
                    )
                ) {
                    Text(entry.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (details.isNotBlank()) {
                        Text(
                            details,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        formatSignedMoney(if (entry.type == EntryType.EXPENSE) -entry.amountCents else entry.amountCents),
                        color = if (entry.type == EntryType.EXPENSE) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                    if (selectionMode || !hideMarkers) {
                        Icon(
                            if (selectionMode && selected) Icons.Rounded.CheckCircle
                            else if (selectionMode) Icons.Rounded.RadioButtonUnchecked
                            else Icons.Rounded.ChevronRight,
                            null,
                            tint = if (selectionMode) MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.62f),
                            modifier = Modifier.size(if (selectionMode) 22.dp else 17.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SwipeRevealContainer(
    modifier: Modifier,
    enabled: Boolean,
    onDelete: (() -> Unit)?,
    content: @Composable (foregroundModifier: Modifier, handleModifier: Modifier) -> Unit
) {
    if (!enabled || onDelete == null) {
        content(modifier, Modifier)
        return
    }
    val density = LocalDensity.current
    val revealWidthPx = with(density) { 82.dp.toPx() }
    var offsetPx by remember { mutableFloatStateOf(0f) }
    var handleStartedOpen by remember { mutableStateOf(false) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    fun settle(target: Float) {
        settleJob?.cancel()
        settleJob = scope.launch {
            Animatable(offsetPx).animateTo(
                targetValue = target,
                animationSpec = tween(190, easing = FastOutSlowInEasing)
            ) { offsetPx = value }
        }
    }
    val dragState = rememberDraggableState { delta ->
        offsetPx = (offsetPx + delta).coerceIn(0f, revealWidthPx)
    }
    val closeDragState = rememberDraggableState { delta ->
        if (offsetPx > 0f && delta < 0f) {
            offsetPx = (offsetPx + delta).coerceIn(0f, revealWidthPx)
        }
    }
    Box(modifier = modifier.fillMaxWidth().clipToBounds()) {
        Box(modifier = Modifier.matchParentSize()) {
            Surface(
                modifier = Modifier
                    .padding(3.dp)
                    .fillMaxHeight()
                    .width(76.dp)
                    .clickable(onClick = onDelete),
                shape = RoundedCornerShape(17.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(
                    alpha = if (offsetPx > 0.5f) 1f else 0f
                )
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "删除",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontWeight = FontWeight.Bold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
        content(
            Modifier
                .offset { IntOffset(offsetPx.roundToInt(), 0) }
                .draggable(
                    enabled = offsetPx > 0.5f,
                    state = closeDragState,
                    orientation = Orientation.Horizontal,
                    onDragStarted = { settleJob?.cancel() },
                    onDragStopped = {
                        settle(if (offsetPx <= revealWidthPx * 0.82f) 0f else revealWidthPx)
                    }
                ),
            Modifier
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    onDragStarted = {
                        settleJob?.cancel()
                        handleStartedOpen = offsetPx > revealWidthPx * 0.7f
                    },
                    onDragStopped = {
                        settle(
                            if (handleStartedOpen) {
                                if (offsetPx <= revealWidthPx * 0.88f) 0f else revealWidthPx
                            } else {
                                if (offsetPx >= revealWidthPx * 0.36f) revealWidthPx else 0f
                            }
                        )
                    }
                )
        )
    }
}

@Composable
fun LedgerSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        Snackbar(
            snackbarData = data,
            shape = RoundedCornerShape(18.dp),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            actionColor = MaterialTheme.colorScheme.primary,
            dismissActionContentColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
        )
    }
}

/**
 * Shows the recycle-bin undo affordance for exactly three seconds.
 *
 * Using an indefinite Material snackbar inside a timeout keeps the action
 * immediately responsive while avoiding device/vendor differences in the
 * built-in Short duration. Cancelling showSnackbar also removes the current
 * snackbar, so it cannot linger until the user explicitly dismisses it.
 */
suspend fun SnackbarHostState.showRecycleBinUndo(message: String): Boolean =
    withTimeoutOrNull(3_000L) {
        showSnackbar(
            message = message,
            actionLabel = "撤销",
            withDismissAction = false,
            duration = SnackbarDuration.Indefinite
        ) == SnackbarResult.ActionPerformed
    } == true

@Composable
fun IncomeSourcePickerDialog(
    entry: LedgerEntry,
    onDismiss: () -> Unit,
    onSelected: (String) -> Unit
) {
    CompactMarkerDialog(
        title = "标记收入来源",
        options = defaultIncomeSources.map { MarkerOption(it.value, it.label, it.emoji) },
        selected = entry.incomeSource,
        onDismiss = onDismiss,
        onSelected = onSelected
    )
}

@Composable
fun CategoryPickerDialog(
    entry: LedgerEntry,
    onDismiss: () -> Unit,
    onSelected: (String) -> Unit
) {
    CompactMarkerDialog(
        title = "标记“${entry.title}”",
        options = defaultCategories.filter { it.value != "income" }
            .map { MarkerOption(it.value, it.label, it.emoji) },
        selected = entry.category,
        onDismiss = onDismiss,
        onSelected = onSelected
    )
}

private data class MarkerOption(val value: String, val label: String, val emoji: String)

@Composable
private fun CategoryMarkerIcon(
    value: String,
    fallbackEmoji: String,
    modifier: Modifier = Modifier.size(19.dp)
) {
    when (value) {
        "grain" -> Canvas(modifier) {
            val sackLeft = size.width * 0.14f
            val sackTop = size.height * 0.3f
            drawRoundRect(
                color = Color(0xFFD5B27A),
                topLeft = Offset(sackLeft, sackTop),
                size = Size(size.width * 0.72f, size.height * 0.64f),
                cornerRadius = CornerRadius(size.width * 0.14f)
            )
            drawLine(
                color = Color(0xFF9C7543),
                start = Offset(size.width * 0.22f, size.height * 0.38f),
                end = Offset(size.width * 0.78f, size.height * 0.38f),
                strokeWidth = 1.2.dp.toPx()
            )
            repeat(5) { index ->
                val row = index / 3
                val column = index % 3
                drawOval(
                    color = Color(0xFFFFFEF4),
                    topLeft = Offset(
                        size.width * (0.28f + column * 0.17f + row * 0.06f),
                        size.height * (0.48f + row * 0.18f)
                    ),
                    size = Size(size.width * 0.12f, size.height * 0.2f)
                )
            }
        }
        "household" -> Canvas(modifier) {
            val frameWidth = 2.1.dp.toPx()
            val radius = size.minDimension / 2f
            drawCircle(Color(0xFFADB5BD), radius = radius)
            drawCircle(Color(0xFFEAF4F7), radius = radius - frameWidth)
            drawArc(
                color = Color.White.copy(alpha = 0.92f),
                startAngle = 205f,
                sweepAngle = 62f,
                useCenter = false,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }
        "appliance" -> Canvas(modifier) {
            val left = size.width * 0.2f
            val top = size.height * 0.03f
            val applianceSize = Size(size.width * 0.6f, size.height * 0.94f)
            val corner = CornerRadius(size.width * 0.1f)
            drawRoundRect(
                color = Color(0xFFF3F5F6),
                topLeft = Offset(left, top),
                size = applianceSize,
                cornerRadius = corner
            )
            drawRoundRect(
                color = Color(0xFF9EA7AD),
                topLeft = Offset(left, top),
                size = applianceSize,
                cornerRadius = corner,
                style = Stroke(width = 1.4.dp.toPx())
            )
            drawLine(
                color = Color(0xFF9EA7AD),
                start = Offset(left, size.height * 0.42f),
                end = Offset(left + applianceSize.width, size.height * 0.42f),
                strokeWidth = 1.2.dp.toPx()
            )
            val handleX = left + applianceSize.width * 0.72f
            drawLine(
                color = Color(0xFF6F777C),
                start = Offset(handleX, size.height * 0.17f),
                end = Offset(handleX, size.height * 0.34f),
                strokeWidth = 1.4.dp.toPx()
            )
            drawLine(
                color = Color(0xFF6F777C),
                start = Offset(handleX, size.height * 0.51f),
                end = Offset(handleX, size.height * 0.68f),
                strokeWidth = 1.4.dp.toPx()
            )
            drawCircle(
                color = Color(0xFF78A9C2),
                radius = 1.25.dp.toPx(),
                center = Offset(left + applianceSize.width * 0.28f, size.height * 0.22f)
            )
        }
        "junk_food" -> Canvas(modifier) {
            rotate(-18f) {
                val stripWidth = size.width * 0.18f
                repeat(3) { index ->
                    drawRoundRect(
                        color = if (index == 1) Color(0xFFDC4B33) else Color(0xFFF06A3D),
                        topLeft = Offset(size.width * (0.19f + index * 0.22f), size.height * 0.1f),
                        size = Size(stripWidth, size.height * 0.8f),
                        cornerRadius = CornerRadius(stripWidth / 2f)
                    )
                    drawCircle(
                        color = Color(0xFFFFC15A),
                        radius = 0.8.dp.toPx(),
                        center = Offset(size.width * (0.28f + index * 0.22f), size.height * 0.35f)
                    )
                }
            }
        }
        else -> Box(modifier, contentAlignment = Alignment.Center) {
            Text(
                fallbackEmoji,
                modifier = Modifier.offset(y = (-1).dp),
                fontSize = 17.sp,
                lineHeight = 20.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CompactMarkerDialog(
    title: String,
    options: List<MarkerOption>,
    selected: String?,
    onDismiss: () -> Unit,
    onSelected: (String) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        GlassDialogWindowEffect(nativeDepthBlur = true)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = glassDialogContainerColor())
        ) {
            Column(Modifier.padding(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 8.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Text(
                    "轻触一个图标完成标记",
                    modifier = Modifier.padding(top = 3.dp, bottom = 12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 430.dp).elasticVerticalOverscroll(maxTravel = 30.dp).verticalScroll(rememberScrollState())
                ) {
                    options.chunked(3).forEach { row ->
                        Row(
                            Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { option ->
                                Surface(
                                    modifier = Modifier.weight(1f).clickable { onSelected(option.value) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected == option.value) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                                    shadowElevation = if (selected == option.value) 3.dp else 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CategoryMarkerIcon(
                                            value = option.value,
                                            fallbackEmoji = option.emoji,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Box(Modifier.width(3.dp))
                                        Text(
                                            option.label,
                                            maxLines = 1,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (selected == option.value) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                            repeat(3 - row.size) { Box(Modifier.weight(1f)) }
                        }
                    }
                }
                Surface(
                    modifier = Modifier.align(Alignment.End).padding(top = 8.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.height(40.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 0.dp)
                    ) { Text("取消") }
                }
            }
        }
    }
}
