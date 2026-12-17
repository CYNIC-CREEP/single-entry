package icu.freefeng.singleentry.ui.screens

import android.animation.ValueAnimator

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.ui.graphics.Shape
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
import androidx.compose.ui.window.DialogProperties
import icu.freefeng.singleentry.ui.LedgerControlShape
import icu.freefeng.singleentry.ui.HomePageSettleSpec
import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.ExpenseTagSearch
import icu.freefeng.singleentry.data.markerLabelOf
import icu.freefeng.singleentry.data.canonicalIncomeSource
import icu.freefeng.singleentry.data.defaultIncomeSources
import icu.freefeng.singleentry.data.orderedMultiExpenseGroups
import icu.freefeng.singleentry.data.orderedMultiExpenseItems
import icu.freefeng.singleentry.data.withMultiExpenseTags
import kotlinx.coroutines.withTimeoutOrNull
import icu.freefeng.singleentry.ui.GlassAlertDialog
import icu.freefeng.singleentry.ui.formatSignedMoney
import icu.freefeng.singleentry.ui.ledgerModuleShadow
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
    showCardShadow: Boolean = true,
) {
    val shape = MaterialTheme.shapes.medium
    val shadowShape = shape.takeIf { showCardShadow }
    if (entry.type == EntryType.NOTE) {
        SwipeRevealContainer(
            modifier,
            !selectionMode,
            onSwipeDelete,
            swipeActionLabel,
            swipeActionIsDestructive,
            shadowShape,
        ) { swipeModifier, handleModifier ->
            Card(
                modifier = swipeModifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick),
                shape = shape,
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
        shadowShape,
    ) { swipeModifier, handleModifier ->
        Card(
            modifier = swipeModifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick),
            shape = shape,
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
    shadowShape: Shape? = null,
    content: @Composable (foregroundModifier: Modifier, handleModifier: Modifier) -> Unit
) {
    val cardModifier = if (shadowShape == null) modifier else modifier.ledgerModuleShadow(shadowShape, strength = 0.60f)
    if (!enabled || onDelete == null) {
        content(cardModifier, Modifier)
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
    Box(modifier = cardModifier.fillMaxWidth().clipToBounds()) {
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
fun CategoryPickerDialog(
    entry: LedgerEntry,
    preferences: AppPreferences,
    onDismiss: () -> Unit,
    onSelected: (String, List<String>) -> Unit
) {
    val categoryEntry = entry.withMultiExpenseTags()
    val selectedItem = icu.freefeng.singleentry.data.multiExpenseItemOf(categoryEntry.category)
    val selectedGroupId = icu.freefeng.singleentry.data.multiExpenseGroupIdOfCategory(categoryEntry.category)
    var browseGroupId by remember(entry.id, categoryEntry.category) { mutableStateOf(selectedItem?.groupId ?: selectedGroupId) }
    var searchQuery by remember(entry.id) { mutableStateOf<String?>(null) }
    var searchGroupId by remember(entry.id) { mutableStateOf<String?>(null) }
    val searching = searchQuery != null && searchGroupId == null
    val groupId = searchGroupId ?: browseGroupId
    var pendingGroupId by remember(entry.id, categoryEntry.category) { mutableStateOf<String?>(null) }
    var selectedLeafIds by remember(entry.id, categoryEntry.category, categoryEntry.multiLevelCategories) {
        mutableStateOf(
            categoryEntry.multiLevelCategories
                .map { icu.freefeng.singleentry.data.canonicalMultiExpenseCategory(it) }
                .filter { icu.freefeng.singleentry.data.multiExpenseItemOf(it) != null }
                .ifEmpty { selectedItem?.let { listOf(it.id) }.orEmpty() }
        )
    }
    fun chooseLeaf(id: String) {
        if (preferences.multiTagSelectionEnabled) {
            selectedLeafIds = if (id in selectedLeafIds) selectedLeafIds - id else selectedLeafIds + id
            pendingGroupId = null
        } else {
            onSelected(id, listOf(id))
            onDismiss()
        }
    }

    fun backFromSearch() {
        if (searchGroupId != null) {
            searchGroupId = null
            pendingGroupId = null
        } else {
            searchQuery = null
        }
    }
    GlassAlertDialog(
        onDismissRequest = { if (searchQuery != null) backFromSearch() else onDismiss() },
        properties = DialogProperties(decorFitsSystemWindows = false),
        title = {
            if (searching) {
                TagSearchField(searchQuery.orEmpty()) { searchQuery = it }
            } else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(groupId?.let { icu.freefeng.singleentry.data.multiExpenseGroupOf(it)?.label } ?: "请选择标签")
                    Text(
                        if (groupId == null) "先选择大类，再选择具体的标签" else "选择后账单会显示这个标签",
                        modifier = Modifier.padding(top = 3.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TagSearchButton {
                    if (searchGroupId != null) backFromSearch() else searchQuery = ""
                }
            }
        },
        text = {
            if (searching) {
                val catalog = remember(preferences) { ExpenseTagSearch(preferences) }
                TagSearchResults(catalog, searchQuery.orEmpty(), selectedLeafIds) { option ->
                    if (option.item == null) {
                        searchGroupId = option.group.id
                        pendingGroupId = option.group.id
                    } else {
                        chooseLeaf(option.id)
                    }
                }
            } else Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 430.dp)
                    .elasticVerticalOverscroll(maxTravel = 30.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val options = if (groupId == null) {
                    orderedMultiExpenseGroups(preferences)
                        .filter { it.id !in preferences.hiddenMultiExpenseGroups || it.id == selectedGroupId }
                        .map { Triple(it.id, it.label, "group:${it.id}") }
                } else {
                    icu.freefeng.singleentry.data.multiExpenseGroupOf(groupId)?.let { target ->
                        orderedMultiExpenseItems(target, preferences)
                            .filter { it.id !in preferences.hiddenMultiExpenseItems || it.id in selectedLeafIds }
                            .map { Triple(it.id, it.label, it.id) }
                    }.orEmpty()
                }
                if (options.isEmpty()) {
                    Text("没有可见的标签，可用右上角搜索。", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                options.chunked(3).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { option ->
                            val selected = if (groupId == null) {
                                option.first == selectedGroupId || selectedLeafIds.any {
                                    icu.freefeng.singleentry.data.multiExpenseItemOf(it)?.groupId == option.first
                                }
                            } else {
                                option.first in selectedLeafIds ||
                                    (!preferences.multiTagSelectionEnabled && option.first == categoryEntry.category)
                            }
                            Surface(
                                modifier = Modifier.weight(1f).clickable {
                                    if (groupId == null) {
                                        browseGroupId = option.first
                                        pendingGroupId = option.first
                                    } else {
                                        chooseLeaf(option.first)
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
        },
        dismissButton = {
            if (searchQuery != null) {
                TextButton(onClick = ::backFromSearch) { Text(if (searching) "退出搜索" else "返回搜索") }
            } else if (groupId != null) {
                TextButton(onClick = { browseGroupId = null; pendingGroupId = null }) { Text("返回上一级") }
            } else {
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        },
        confirmButton = {
            TextButton(
                enabled = (!searching && pendingGroupId != null) ||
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
    )
}

@Composable
fun IncomeSourcePickerDialog(
    entry: LedgerEntry,
    onDismiss: () -> Unit,
    onSelected: (String) -> Unit
) {
    val selected = canonicalIncomeSource(entry.incomeSource)
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("标记收入来源")
                Text(
                    "轻触一个图标完成标记",
                    modifier = Modifier.padding(top = 3.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 430.dp)
                    .elasticVerticalOverscroll(maxTravel = 30.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                defaultIncomeSources.chunked(3).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth(),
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
                                        markerKey = incomeCuteMarkerKey(option.value),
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
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
