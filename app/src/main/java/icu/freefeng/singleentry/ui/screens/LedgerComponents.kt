package icu.freefeng.singleentry.ui.screens

import android.animation.ValueAnimator

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Dialog
import icu.freefeng.singleentry.ui.LedgerControlShape
import icu.freefeng.singleentry.ui.HomePageSettleSpec
import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.markerLabelOf
import icu.freefeng.singleentry.data.orderedExpenseCategories
import icu.freefeng.singleentry.data.orderedIncomeSources
import icu.freefeng.singleentry.data.orderedMultiExpenseGroups
import icu.freefeng.singleentry.data.orderedMultiExpenseItems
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
    onSwipeDelete: (() -> Unit)? = null,
    swipeActionLabel: String = "删除",
    swipeActionIsDestructive: Boolean = true,
) {
    if (entry.type == EntryType.NOTE) {
        SwipeRevealContainer(
            modifier,
            !selectionMode,
            onSwipeDelete,
            swipeActionLabel,
            swipeActionIsDestructive,
        ) { swipeModifier, handleModifier ->
            Card(
                modifier = swipeModifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer
                )
            ) {
                Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = handleModifier.size(43.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CuteMarkerIcon("note", Modifier.size(26.dp))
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
    val routeDetails = when {
        !entry.routeOrigin.isNullOrBlank() && !entry.routeDestination.isNullOrBlank() ->
            "${entry.routeOrigin} → ${entry.routeDestination}"
        !entry.routeOrigin.isNullOrBlank() -> "从${entry.routeOrigin}出发"
        !entry.routeDestination.isNullOrBlank() -> "前往${entry.routeDestination}"
        else -> null
    }
    val details = if (hideMarkers) "" else listOfNotNull(
        markerLabelOf(entry),
        entry.placeName,
        routeDetails,
        shortTime(entry.timestamp).takeIf { showSpecificTime }
    ).joinToString(" · ")
    SwipeRevealContainer(
        modifier,
        !selectionMode,
        onSwipeDelete,
        swipeActionLabel,
        swipeActionIsDestructive,
    ) { swipeModifier, handleModifier ->
        Card(
            modifier = swipeModifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick),
            shape = MaterialTheme.shapes.medium,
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
                        CuteMarkerIcon(cuteMarkerKey(entry), Modifier.size(24.dp))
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
    actionLabel: String = "删除",
    destructive: Boolean = true,
    content: @Composable (foregroundModifier: Modifier, handleModifier: Modifier) -> Unit
) {
    if (!enabled || onDelete == null) {
        content(modifier, Modifier)
        return
    }
    val density = LocalDensity.current
    val revealWidthPx = with(density) { 82.dp.toPx() }
    val flingThresholdPx = with(density) { 500.dp.toPx() }
    val maxReleaseVelocityPx = with(density) { 1_200.dp.toPx() }
    val reverseDirection = LocalLayoutDirection.current == LayoutDirection.Rtl
    var offsetPx by remember(revealWidthPx) { mutableFloatStateOf(0f) }
    var handleStartedOpen by remember { mutableStateOf(false) }
    var settling by remember { mutableStateOf(false) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    fun stopSettling() {
        settleJob?.cancel()
        settling = false
    }
    fun settle(target: Float, velocity: Float = 0f) {
        stopSettling()
        if (!ValueAnimator.areAnimatorsEnabled() || offsetPx == target) {
            offsetPx = target
            return
        }
        settling = true
        settleJob = scope.launch {
            val reveal = Animatable(offsetPx).apply { updateBounds(0f, revealWidthPx) }
            reveal.animateTo(
                targetValue = target,
                animationSpec = HomePageSettleSpec,
                initialVelocity = velocity.coerceIn(-maxReleaseVelocityPx, maxReleaseVelocityPx)
            ) { offsetPx = value }
            offsetPx = target
            settling = false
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
    val actionRevealed = !settling && offsetPx >= revealWidthPx - 0.5f
    Box(modifier = modifier.fillMaxWidth().clipToBounds()) {
        if (offsetPx > 0.5f) Box(modifier = Modifier.matchParentSize()) {
            Surface(
                modifier = Modifier
                    .padding(3.dp)
                    .fillMaxHeight()
                    .width(76.dp)
                    .then(if (actionRevealed) Modifier.clickable(role = Role.Button, onClick = onDelete)
                    else Modifier.clearAndSetSemantics { hideFromAccessibility() }),
                shape = LedgerControlShape,
                color = (if (destructive) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        actionLabel,
                        color = if (destructive) MaterialTheme.colorScheme.onErrorContainer
                        else MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Bold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
        content(
            Modifier
                .offset { IntOffset(offsetPx.roundToInt(), 0) }
                .semantics {
                    customActions = listOf(
                        CustomAccessibilityAction(if (actionRevealed) "收起操作" else "显示“$actionLabel”操作") {
                            settle(if (actionRevealed) 0f else revealWidthPx)
                            true
                        }
                    )
                }
                .draggable(
                    enabled = offsetPx > 0.5f,
                    state = closeDragState,
                    orientation = Orientation.Horizontal,
                    reverseDirection = reverseDirection,
                    startDragImmediately = settling,
                    onDragStarted = { stopSettling() },
                    onDragStopped = { velocity ->
                        val shouldReveal = ledgerSwipeShouldReveal(offsetPx / revealWidthPx, true, velocity, flingThresholdPx)
                        settle(if (shouldReveal) revealWidthPx else 0f, velocity)
                    }
                ),
            Modifier
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    reverseDirection = reverseDirection,
                    startDragImmediately = settling,
                    onDragStarted = {
                        stopSettling()
                        handleStartedOpen = offsetPx > revealWidthPx * 0.7f
                    },
                    onDragStopped = { velocity ->
                        val shouldReveal = ledgerSwipeShouldReveal(offsetPx / revealWidthPx, handleStartedOpen, velocity, flingThresholdPx)
                        settle(if (shouldReveal) revealWidthPx else 0f, velocity)
                    }
                )
        )
    }
}

internal fun ledgerSwipeShouldReveal(
    fraction: Float,
    startedOpen: Boolean,
    velocity: Float,
    flingThreshold: Float
): Boolean = when {
    velocity >= flingThreshold -> true
    velocity <= -flingThreshold -> false
    startedOpen -> fraction > 0.82f
    else -> fraction >= 0.36f
}

@Composable
fun LedgerSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        Snackbar(
            snackbarData = data,
            shape = MaterialTheme.shapes.medium,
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
    preferences: AppPreferences,
    onDismiss: () -> Unit,
    onSelected: (String) -> Unit
) {
    CompactMarkerDialog(
        title = "标记收入来源",
        options = orderedIncomeSources(preferences)
            .filter { it.value !in preferences.hiddenIncomeSources || it.value == entry.incomeSource }
            .map { MarkerOption(it.value, it.label) },
        incomeOptions = true,
        selected = entry.incomeSource,
        onDismiss = onDismiss,
        onSelected = onSelected
    )
}

@Composable
fun CategoryPickerDialog(
    entry: LedgerEntry,
    preferences: AppPreferences,
    onDismiss: () -> Unit,
    onSelected: (String, List<String>?) -> Unit
) {
    if (preferences.multiLevelExpenseEnabled) {
        MultiLevelExpensePickerDialog(entry, preferences, onDismiss, onSelected)
        return
    }
    CompactMarkerDialog(
        title = "标记“${entry.title}”",
        options = orderedExpenseCategories(preferences)
            .filter { it.value !in preferences.hiddenExpenseCategories || it.value == entry.category }
            .map { MarkerOption(it.value, it.label) },
        selected = entry.category,
        onDismiss = onDismiss,
        onSelected = { onSelected(it, null) }
    )
}

@Composable
private fun MultiLevelExpensePickerDialog(
    entry: LedgerEntry,
    preferences: AppPreferences,
    onDismiss: () -> Unit,
    onSelected: (String, List<String>) -> Unit
) {
    val selectedItem = icu.freefeng.singleentry.data.multiExpenseItemOf(entry.category)
    val selectedGroupId = icu.freefeng.singleentry.data.multiExpenseGroupIdOfCategory(entry.category)
    var groupId by remember(entry.id, entry.category) { mutableStateOf(selectedItem?.groupId ?: selectedGroupId) }
    var pendingGroupId by remember(entry.id, entry.category) { mutableStateOf<String?>(null) }
    var selectedLeafIds by remember(entry.id, entry.category, entry.multiLevelCategories) {
        mutableStateOf(
            entry.multiLevelCategories
                .map { icu.freefeng.singleentry.data.canonicalMultiExpenseCategory(it) }
                .filter { icu.freefeng.singleentry.data.multiExpenseItemOf(it) != null }
                .ifEmpty { selectedItem?.let { listOf(it.id) }.orEmpty() }
        )
    }
    val groups = orderedMultiExpenseGroups(preferences).filter {
        it.id !in preferences.hiddenMultiExpenseGroups || it.id == selectedItem?.groupId
    }
    Dialog(onDismissRequest = onDismiss) {
        GlassDialogWindowEffect(nativeDepthBlur = true)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = glassDialogContainerColor())
        ) {
            Column(Modifier.padding(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 8.dp)) {
                Text(
                    groupId?.let { icu.freefeng.singleentry.data.multiExpenseGroupOf(it)?.label } ?: "请选择标签",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    if (groupId == null) "先选择大类，再选择具体的标签" else "选择后账单会显示这个标签",
                    modifier = Modifier.padding(top = 3.dp, bottom = 12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 430.dp)
                        .elasticVerticalOverscroll(maxTravel = 30.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    val options = if (groupId == null) {
                        groups.map { Triple(it.id, it.label, "group:${it.id}") }
                    } else {
                        val group = groups.firstOrNull { it.id == groupId }
                            ?: icu.freefeng.singleentry.data.multiExpenseGroupOf(groupId!!)
                        group?.let { target ->
                            orderedMultiExpenseItems(target, preferences)
                                .filter { it.id !in preferences.hiddenMultiExpenseItems || it.id == entry.category }
                                .map { Triple(it.id, it.label, it.id) }
                        }.orEmpty()
                    }
                    options.chunked(3).forEach { row ->
                        Row(
                            Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { option ->
                                val selected = if (groupId == null) {
                                    option.first == selectedGroupId || selectedLeafIds.any {
                                        icu.freefeng.singleentry.data.multiExpenseItemOf(it)?.groupId == option.first
                                    }
                                } else {
                                    option.first in selectedLeafIds ||
                                        (!preferences.multiTagSelectionEnabled && option.first == entry.category)
                                }
                                Surface(
                                    modifier = Modifier.weight(1f).clickable {
                                        if (groupId == null) {
                                            groupId = option.first
                                            pendingGroupId = option.first
                                        } else {
                                            if (preferences.multiTagSelectionEnabled) {
                                                selectedLeafIds = if (option.first in selectedLeafIds) {
                                                    selectedLeafIds - option.first
                                                } else {
                                                    selectedLeafIds + option.first
                                                }
                                                pendingGroupId = null
                                            } else {
                                                onSelected(option.first, listOf(option.first))
                                                onDismiss()
                                            }
                                        }
                                    },
                                    shape = LedgerControlShape,
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                                    shadowElevation = if (selected) 3.dp else 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        MultiLevelMarkerIcon(option.third, Modifier.size(28.dp))
                                        Box(Modifier.width(4.dp))
                                        Text(option.second, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            repeat(3 - row.size) { Box(Modifier.weight(1f)) }
                        }
                    }
                }
                Row(
                    modifier = Modifier.align(Alignment.End).padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (groupId != null) {
                        TextButton(onClick = { groupId = null; pendingGroupId = null }) { Text("返回上一级") }
                    } else {
                        TextButton(onClick = onDismiss) { Text("取消") }
                    }
                    TextButton(
                        enabled = pendingGroupId != null ||
                            (preferences.multiTagSelectionEnabled && selectedLeafIds.isNotEmpty()),
                        onClick = {
                            if (preferences.multiTagSelectionEnabled && selectedLeafIds.isNotEmpty()) {
                                val ordered = orderedMultiExpenseGroups(preferences).flatMap { group ->
                                    orderedMultiExpenseItems(group, preferences).map { it.id }
                                }.filter(selectedLeafIds::contains)
                                ordered.firstOrNull()?.let { primary ->
                                    onSelected(primary, ordered)
                                    onDismiss()
                                }
                            } else {
                                pendingGroupId?.let { selected ->
                                    val category = icu.freefeng.singleentry.data.multiExpenseGroupCategory(selected)
                                    onSelected(category, listOf(category))
                                    onDismiss()
                                }
                            }
                        }
                    ) { Text("完成") }
                }
            }
        }
    }
}

private data class MarkerOption(val value: String, val label: String)

@Composable
private fun CompactMarkerDialog(
    title: String,
    options: List<MarkerOption>,
    selected: String?,
    incomeOptions: Boolean = false,
    onDismiss: () -> Unit,
    onSelected: (String) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        GlassDialogWindowEffect(nativeDepthBlur = true)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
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
                                    shape = LedgerControlShape,
                                    color = if (selected == option.value) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                                    shadowElevation = if (selected == option.value) 3.dp else 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CuteMarkerIcon(
                                            markerKey = if (incomeOptions) incomeCuteMarkerKey(option.value)
                                            else expenseCuteMarkerKey(option.value),
                                            modifier = Modifier.size(24.dp)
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
                    shape = LedgerControlShape,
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
