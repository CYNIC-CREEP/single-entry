@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package icu.freefeng.singleentry.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import icu.freefeng.singleentry.ui.LedgerControlShape
import icu.freefeng.singleentry.ui.LedgerPanelCorner
import icu.freefeng.singleentry.ui.SettingsScaffold as Scaffold
import icu.freefeng.singleentry.ui.plus
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.draw.shadow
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
import icu.freefeng.singleentry.ui.ledgerModuleShadow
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
                    description = "长按拖动排序，隐藏后不会出现在记账标签的一级目录中。",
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

@Composable
private fun TagTopBar(title: String, onBack: () -> Unit) {
    TopAppBar(
        title = { Text(title, fontWeight = FontWeight.Bold) },
        navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回") } },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.background
        )
    )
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
    Scaffold(containerColor = MaterialTheme.colorScheme.background, topBar = { TagTopBar(title, onBack) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().elasticVerticalOverscroll(),
            contentPadding = PaddingValues(gutter, 4.dp, gutter, 120.dp) + padding,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(4.dp, 2.dp, 4.dp, 7.dp)) }
            items(rows, key = { it.id }) { row ->
                ReorderableTagRow(row, icon, onToggle, onMove, onOpen, Modifier.animateItem(), originKey = row.id)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReorderableTagRow(
    row: TagOrderRow,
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
    val fill = if (row.hidden) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .48f)
    else MaterialTheme.colorScheme.surface
    val shape = MaterialTheme.shapes.large
    val shadow = if (dragging) Modifier.shadow(8.dp, shape) else Modifier.ledgerModuleShadow(shape)
    val origin = if (originKey == null) Modifier else Modifier.subpageOrigin(originKey, fill, LedgerPanelCorner)
    Card(
        modifier = modifier.fillMaxWidth()
            .zIndex(if (dragging) 1f else 0f)
            .graphicsLayer { translationY = travel }
            .then(shadow)
            .then(origin)
            .combinedClickable(onClick = { onOpen(row.id) }, onLongClick = {}),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = fill)
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 13.dp, top = 9.dp, bottom = 9.dp, end = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(modifier = Modifier.size(42.dp), shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha=.55f)) {
                Box(contentAlignment = Alignment.Center) { icon(row.id) }
            }
            Text(
                row.label,
                modifier = Modifier.weight(1f).padding(horizontal = 11.dp),
                fontWeight = FontWeight.SemiBold,
                color = if (row.hidden) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface
            )
            IconButton(onClick = { onToggle(row.id) }) {
                Icon(if (row.hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, if (row.hidden) "显示" else "隐藏", tint = if (row.hidden) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary)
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
                Icon(Icons.Rounded.DragHandle, "长按拖动", tint = MaterialTheme.colorScheme.outline.copy(alpha=.68f))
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
    Scaffold(containerColor = MaterialTheme.colorScheme.background, topBar = { TagTopBar("二级标签管理", onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = gutter, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                groups.forEach { option ->
                    Surface(
                        modifier = Modifier.combinedClickable(onClick = { onSelectedGroupChanged(option.id) }, onLongClick = {}),
                        shape = LedgerControlShape,
                        color = if (option.id == group.id) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha=.15f))
                    ) { Text(option.label, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), fontWeight = if (option.id == group.id) FontWeight.Bold else FontWeight.Normal) }
                }
            }
            Text("长按拖动调整“${group.label}”中的顺序；点眼睛可隐藏或显示。", modifier = Modifier.padding(horizontal = gutter + 4.dp, vertical = 5.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyColumn(
                modifier = Modifier.fillMaxSize().elasticVerticalOverscroll(),
                contentPadding = PaddingValues(gutter, 4.dp, gutter, 120.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ordered, key = { it.id }) { item ->
                    ReorderableTagRow(
                        row = TagOrderRow(item.id, item.label, item.id in preferences.hiddenMultiExpenseItems),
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
