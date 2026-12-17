package icu.freefeng.singleentry.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import icu.freefeng.singleentry.ui.LedgerControlShape
import icu.freefeng.singleentry.ui.SettingsScaffold as Scaffold
import icu.freefeng.singleentry.ui.plus
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.defaultMultiExpenseGroups
import icu.freefeng.singleentry.data.multiExpenseGroupOf
import icu.freefeng.singleentry.data.orderedMultiExpenseGroups
import icu.freefeng.singleentry.data.orderedMultiExpenseItems
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.ui.ledgerPageGutter
import icu.freefeng.singleentry.ui.SubpageBackHandler
import icu.freefeng.singleentry.ui.SubpageTransitionHost
import icu.freefeng.singleentry.ui.subpageOrigin
import kotlin.math.abs

private enum class TagPage { GROUPS, ITEMS }

@Composable
internal fun TagManagementFlow(
    preferences: AppPreferences,
    onPreferencesChanged: (AppPreferences) -> Unit,
    onClose: () -> Unit
) {
    var screen by rememberSaveable { mutableStateOf(TagPage.GROUPS) }
    var selectedGroup by rememberSaveable { mutableStateOf(defaultMultiExpenseGroups.first().id) }
    var originatingGroup by rememberSaveable { mutableStateOf(selectedGroup) }

    SubpageBackHandler {
        if (screen == TagPage.GROUPS) onClose()
        else screen = TagPage.GROUPS
    }
    SubpageTransitionHost(
        route = screen,
        parentOf = { if (it == TagPage.ITEMS) TagPage.GROUPS else null },
        originFor = { _, destination -> originatingGroup.takeIf { destination == TagPage.ITEMS } }
    ) { page ->
        when (page) {
            TagPage.GROUPS -> {
                val ordered = orderedMultiExpenseGroups(preferences)
                TagOrderPage(
                    title = "标签管理",
                    description = "长按右侧横线拖动排序。点眼睛可隐藏或显示标签。",
                    rows = ordered.map { TagOrderRow(it.id, it.label, it.id in preferences.hiddenMultiExpenseGroups) },
                    onBack = onClose,
                    icon = { MultiLevelMarkerIcon("group:$it", Modifier.size(28.dp)) },
                    onToggle = { id ->
                        onPreferencesChanged(preferences.copy(
                            hiddenMultiExpenseGroups = preferences.hiddenMultiExpenseGroups.toggle(id)
                        ))
                    },
                    onMove = { id, direction ->
                        onPreferencesChanged(preferences.copy(
                            multiExpenseGroupOrder = moveKey(ordered.map { it.id }, id, direction)
                        ))
                    },
                    onOpen = { id ->
                        originatingGroup = id
                        selectedGroup = id
                        screen = TagPage.ITEMS
                    }
                )
            }
            TagPage.ITEMS -> MultiItemManagementScreen(
                preferences = preferences,
                selectedGroupId = selectedGroup,
                onSelectedGroupChanged = { selectedGroup = it },
                onBack = { screen = TagPage.GROUPS },
                onPreferencesChanged = onPreferencesChanged
            )
        }
    }
}

private data class TagOrderRow(val id: String, val label: String, val hidden: Boolean)

@Composable
private fun TagOrderPage(
    title: String,
    description: String,
    rows: List<TagOrderRow>,
    onBack: () -> Unit,
    icon: @Composable (String) -> Unit,
    onToggle: (String) -> Unit,
    onMove: (String, Int) -> Unit,
    onOpen: (String) -> Unit
) {
    val gutter = ledgerPageGutter()
    Scaffold(containerColor = MaterialTheme.colorScheme.background, topBar = { SettingsTopBar(title, onBack) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().elasticVerticalOverscroll(),
            contentPadding = PaddingValues(gutter, 12.dp, gutter, 120.dp) + padding
        ) {
            item { Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(4.dp, 0.dp, 4.dp, 12.dp)) }
            itemsIndexed(rows, key = { _, row -> row.id }) { index, row ->
                ReorderableTagRow(row, index, rows.size, icon, onToggle, onMove, onOpen, Modifier.animateItem(), originKey = row.id)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReorderableTagRow(
    row: TagOrderRow,
    index: Int,
    count: Int,
    icon: @Composable (String) -> Unit,
    onToggle: (String) -> Unit,
    onMove: (String, Int) -> Unit,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
    originKey: String? = null
) {
    var dragging by remember { mutableStateOf(false) }
    var travel by remember { mutableFloatStateOf(0f) }
    val currentMove by rememberUpdatedState(onMove)
    val fill = when {
        dragging -> MaterialTheme.colorScheme.primaryContainer
        row.hidden -> MaterialTheme.colorScheme.surfaceContainerLow
        else -> MaterialTheme.colorScheme.surface
    }
    val origin = if (originKey == null) Modifier else Modifier.subpageOrigin(originKey, fill, 0.dp)
    SettingsListItem(
        index, count,
        modifier = modifier
            .zIndex(if (dragging) 1f else 0f)
            .graphicsLayer { translationY = travel }
            .then(origin),
        color = fill
    ) {
        Row(
            Modifier.fillMaxWidth().combinedClickable(onClick = { onOpen(row.id) }, onLongClick = {})
                .heightIn(min = 56.dp).padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsIconTile { icon(row.id) }
            Text(
                row.label,
                modifier = Modifier.weight(1f).padding(horizontal = 11.dp),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = if (row.hidden) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface
            )
            IconButton(onClick = { onToggle(row.id) }) {
                Icon(
                    if (row.hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    if (row.hidden) "显示" else "隐藏",
                    tint = if (row.hidden) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface
                )
            }
            Box(
                modifier = Modifier.size(48.dp).pointerInput(row.id) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { dragging = true; travel = 0f },
                        onDragCancel = { dragging = false; travel = 0f },
                        onDragEnd = { dragging = false; travel = 0f },
                        onDrag = { change, amount ->
                            change.consume()
                            travel += amount.y
                            val threshold = 56.dp.toPx()
                            while (abs(travel) >= threshold) {
                                val direction = if (travel > 0) 1 else -1
                                currentMove(row.id, direction)
                                travel -= threshold * direction
                            }
                        }
                    )
                },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.DragHandle, "长按拖动", tint = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

@Composable
private fun MultiItemManagementScreen(
    preferences: AppPreferences,
    selectedGroupId: String,
    onSelectedGroupChanged: (String) -> Unit,
    onBack: () -> Unit,
    onPreferencesChanged: (AppPreferences) -> Unit
) {
    val groups = orderedMultiExpenseGroups(preferences)
    val group = multiExpenseGroupOf(selectedGroupId) ?: groups.first()
    val ordered = orderedMultiExpenseItems(group, preferences)
    val gutter = ledgerPageGutter()
    Scaffold(containerColor = MaterialTheme.colorScheme.background, topBar = { SettingsTopBar("二级标签管理", onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = gutter, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                groups.forEach { option ->
                    Surface(
                        onClick = { onSelectedGroupChanged(option.id) },
                        shape = LedgerControlShape,
                        color = if (option.id == group.id) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                    ) { Text(option.label, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), fontWeight = if (option.id == group.id) FontWeight.Bold else FontWeight.Normal) }
                }
            }
            Text("长按右侧横线调整“${group.label}”中的顺序。点眼睛可隐藏或显示标签。", modifier = Modifier.padding(horizontal = gutter + 4.dp, vertical = 5.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyColumn(
                modifier = Modifier.fillMaxSize().elasticVerticalOverscroll(),
                contentPadding = PaddingValues(gutter, 8.dp, gutter, 120.dp)
            ) {
                itemsIndexed(ordered, key = { _, item -> item.id }) { index, item ->
                    ReorderableTagRow(
                        row = TagOrderRow(item.id, item.label, item.id in preferences.hiddenMultiExpenseItems),
                        index = index,
                        count = ordered.size,
                        icon = { MultiLevelMarkerIcon(it, Modifier.size(28.dp)) },
                        onToggle = { value -> onPreferencesChanged(preferences.copy(hiddenMultiExpenseItems = preferences.hiddenMultiExpenseItems.toggle(value))) },
                        onMove = { value, direction ->
                            val next = moveKey(ordered.map { it.id }, value, direction)
                            onPreferencesChanged(preferences.copy(multiExpenseItemOrder = preferences.multiExpenseItemOrder + (group.id to next)))
                        },
                        onOpen = { value -> onPreferencesChanged(preferences.copy(hiddenMultiExpenseItems = preferences.hiddenMultiExpenseItems.toggle(value))) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

private fun Set<String>.toggle(value: String): Set<String> = if (value in this) this - value else this + value

private fun moveKey(current: List<String>, value: String, direction: Int): List<String> {
    val mutable = current.distinct().toMutableList()
    val from = mutable.indexOf(value)
    if (from < 0) return current
    val to = (from + direction).coerceIn(0, mutable.lastIndex)
    if (from != to) {
        val item = mutable.removeAt(from)
        mutable.add(to, item)
    }
    return mutable
}
