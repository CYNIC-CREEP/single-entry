@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package icu.freefeng.singleentry.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import icu.freefeng.singleentry.ui.SettingsScaffold as Scaffold
import icu.freefeng.singleentry.ui.plus
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.categoryOf
import icu.freefeng.singleentry.data.canonicalIncomeSource
import icu.freefeng.singleentry.data.defaultMultiExpenseGroups
import icu.freefeng.singleentry.data.incomeSourceOf
import icu.freefeng.singleentry.data.multiExpenseGroupOf
import icu.freefeng.singleentry.data.multiExpenseItemOf
import icu.freefeng.singleentry.data.orderedExpenseCategories
import icu.freefeng.singleentry.data.orderedIncomeSources
import icu.freefeng.singleentry.data.orderedMultiExpenseGroups
import icu.freefeng.singleentry.data.orderedMultiExpenseItems
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.ui.formatMoney
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.abs

private const val TAG_HOME = "home"
private const val TAG_EXPENSE = "expense"
private const val TAG_INCOME = "income"
private const val TAG_STYLE = "style"
private const val TAG_MULTI = "multi"
private const val TAG_MULTI_GROUPS = "multi_groups"
private const val TAG_MULTI_ITEMS = "multi_items"
private const val TAG_ANALYSIS = "analysis"

private fun tagScreenDepth(screen: String): Int = when (screen) {
    TAG_HOME -> 0
    TAG_EXPENSE, TAG_INCOME, TAG_STYLE, TAG_MULTI -> 1
    TAG_ANALYSIS, TAG_MULTI_GROUPS -> 2
    TAG_MULTI_ITEMS -> 3
    else -> 0
}

@Composable
internal fun TagManagementFlow(
    entries: List<LedgerEntry>,
    preferences: AppPreferences,
    onPreferencesChanged: (AppPreferences) -> Unit,
    onNavigateLedgerDay: (Long) -> Unit,
    onClose: () -> Unit
) {
    var screen by rememberSaveable { mutableStateOf(TAG_HOME) }
    var previousScreen by rememberSaveable { mutableStateOf(TAG_HOME) }
    var analysisValue by rememberSaveable { mutableStateOf("") }
    var analysisIncome by rememberSaveable { mutableStateOf(false) }
    var selectedMultiGroup by rememberSaveable { mutableStateOf(defaultMultiExpenseGroups.first().id) }

    fun back() {
        screen = when (screen) {
            TAG_HOME -> { onClose(); TAG_HOME }
            TAG_ANALYSIS -> previousScreen
            TAG_MULTI_ITEMS -> TAG_MULTI_GROUPS
            TAG_MULTI_GROUPS -> TAG_MULTI
            else -> TAG_HOME
        }
    }
    BackHandler(onBack = ::back)

    AnimatedContent(
        targetState = screen,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            val returning = tagScreenDepth(targetState) < tagScreenDepth(initialState)
            if (returning) {
                (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith
                    (slideOutHorizontally { it / 5 } + fadeOut())
            } else {
                (slideInHorizontally { it / 4 } + fadeIn()) togetherWith
                    (slideOutHorizontally { -it / 5 } + fadeOut())
            }
        },
        label = "tag_management_page_transition"
    ) { currentScreen ->
        when (currentScreen) {
        TAG_HOME -> SimpleSettingsPage("标签管理", onClose) {
            item { SectionTitle("单级标签") }
            item {
                SettingsCard {
                    SettingsRow(Icons.Rounded.ReceiptLong, "支出标签", "") { screen = TAG_EXPENSE }
                    SettingsDivider()
                    SettingsRow(Icons.Rounded.Paid, "收入标签", "") { screen = TAG_INCOME }
                    SettingsDivider()
                    SettingsRow(Icons.Rounded.Palette, "标签样式", "") { screen = TAG_STYLE }
                }
            }
            item { SectionTitle("多级标签") }
            item {
                SettingsCard {
                    SettingsRow(Icons.Rounded.AccountTree, "多级标签", "") { screen = TAG_MULTI }
                }
            }
        }
        TAG_EXPENSE -> {
            val ordered = orderedExpenseCategories(preferences)
            TagOrderPage(
                title = "支出标签管理",
                description = "长按并拖动调整首页标记顺序；点眼睛隐藏或显示；点标签查看分析。",
                rows = ordered.map { TagOrderRow(it.value, it.label, it.value in preferences.hiddenExpenseCategories, false) },
                onBack = { screen = TAG_HOME },
                icon = { CuteMarkerIcon(expenseCuteMarkerKey(it), Modifier.size(28.dp)) },
                onToggle = { value ->
                    onPreferencesChanged(preferences.copy(hiddenExpenseCategories = preferences.hiddenExpenseCategories.toggle(value)))
                },
                onMove = { value, direction ->
                    onPreferencesChanged(preferences.copy(expenseCategoryOrder = moveKey(ordered.map { it.value }, value, direction)))
                },
                onOpen = { value -> previousScreen = TAG_EXPENSE; analysisValue = value; analysisIncome = false; screen = TAG_ANALYSIS }
            )
        }
        TAG_INCOME -> {
            val ordered = orderedIncomeSources(preferences)
            TagOrderPage(
                title = "收入标签管理",
                description = "长按并拖动调整首页标记顺序；点眼睛隐藏或显示；点标签查看分析。",
                rows = ordered.map { TagOrderRow(it.value, it.label, it.value in preferences.hiddenIncomeSources, true) },
                onBack = { screen = TAG_HOME },
                icon = { CuteMarkerIcon(incomeCuteMarkerKey(it), Modifier.size(28.dp)) },
                onToggle = { value ->
                    onPreferencesChanged(preferences.copy(hiddenIncomeSources = preferences.hiddenIncomeSources.toggle(value)))
                },
                onMove = { value, direction ->
                    onPreferencesChanged(preferences.copy(incomeSourceOrder = moveKey(ordered.map { it.value }, value, direction)))
                },
                onOpen = { value -> previousScreen = TAG_INCOME; analysisValue = value; analysisIncome = true; screen = TAG_ANALYSIS }
            )
        }
        TAG_STYLE -> MarkerStyleScreen(preferences, { screen = TAG_HOME }, onPreferencesChanged)
        TAG_MULTI -> MultiLevelSettingsScreen(
            preferences = preferences,
            onBack = { screen = TAG_HOME },
            onPreferencesChanged = onPreferencesChanged,
            onManageGroups = { screen = TAG_MULTI_GROUPS }
        )
        TAG_MULTI_GROUPS -> {
            val ordered = orderedMultiExpenseGroups(preferences)
            TagOrderPage(
                title = "一级标签管理",
                description = "长按拖动排序，隐藏后不会出现在二级标记的一级目录中。",
                rows = ordered.map { TagOrderRow(it.id, it.label, it.id in preferences.hiddenMultiExpenseGroups, false) },
                onBack = { screen = TAG_MULTI },
                icon = { MultiLevelMarkerIcon("group:$it", Modifier.size(28.dp)) },
                onToggle = { value -> onPreferencesChanged(preferences.copy(hiddenMultiExpenseGroups = preferences.hiddenMultiExpenseGroups.toggle(value))) },
                onMove = { value, direction -> onPreferencesChanged(preferences.copy(multiExpenseGroupOrder = moveKey(ordered.map { it.id }, value, direction))) },
                onOpen = { value -> selectedMultiGroup = value; screen = TAG_MULTI_ITEMS }
            )
        }
        TAG_MULTI_ITEMS -> MultiItemManagementScreen(
            preferences = preferences,
            selectedGroupId = selectedMultiGroup,
            onSelectedGroupChanged = { selectedMultiGroup = it },
            onBack = { screen = TAG_MULTI_GROUPS },
            onPreferencesChanged = onPreferencesChanged
        )
        TAG_ANALYSIS -> TagStatisticsScreen(
            value = analysisValue,
            income = analysisIncome,
            entries = entries,
            onBack = { screen = previousScreen },
            onNavigateLedgerDay = onNavigateLedgerDay.takeIf { preferences.jumpToDailyLedger }
        )
        }
    }
}

@Composable
private fun SimpleSettingsPage(
    title: String,
    onBack: () -> Unit,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { TagTopBar(title, onBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().elasticVerticalOverscroll(),
            contentPadding = PaddingValues(18.dp, 8.dp, 18.dp, 120.dp) + padding,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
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

private data class TagOrderRow(val id: String, val label: String, val hidden: Boolean, val income: Boolean)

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
    Scaffold(containerColor = MaterialTheme.colorScheme.background, topBar = { TagTopBar(title, onBack) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().elasticVerticalOverscroll(),
            contentPadding = PaddingValues(18.dp, 4.dp, 18.dp, 120.dp) + padding,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(4.dp, 2.dp, 4.dp, 7.dp)) }
            items(rows, key = { it.id }) { row ->
                ReorderableTagRow(row, icon, onToggle, onMove, onOpen, Modifier.animateItem())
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
    modifier: Modifier = Modifier
) {
    var dragging by remember { mutableStateOf(false) }
    var travel by remember { mutableFloatStateOf(0f) }
    val currentMove by rememberUpdatedState(onMove)
    Card(
        modifier = modifier.fillMaxWidth()
            .zIndex(if (dragging) 1f else 0f)
            .graphicsLayer { translationY = travel }
            .then(if (dragging) Modifier.shadow(8.dp, RoundedCornerShape(18.dp)) else Modifier)
            .combinedClickable(onClick = { onOpen(row.id) }, onLongClick = {}),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (row.hidden) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .48f)
            else MaterialTheme.colorScheme.surface
        )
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
private fun MarkerStyleScreen(
    preferences: AppPreferences,
    onBack: () -> Unit,
    onPreferencesChanged: (AppPreferences) -> Unit
) {
    SimpleSettingsPage("标签样式", onBack) {
        item { Text("两种样式只改变账目标签图标，不会影响账本布局、分类和已有数据。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(4.dp)) }
        items(listOf(0 to "普通", 1 to "个性")) { (style, label) ->
            val selected = preferences.markerStyle == style
            Card(
                modifier = Modifier.fillMaxWidth().combinedClickable(onClick = { onPreferencesChanged(preferences.copy(markerStyle = style)) }, onLongClick = {}),
                shape = RoundedCornerShape(21.dp),
                colors = CardDefaults.cardColors(containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface),
                border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha=.45f)) else null
            ) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    CompositionLocalProvider(LocalMarkerStyle provides style) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CuteMarkerIcon("expense:meal", Modifier.size(30.dp)); CuteMarkerIcon("expense:digital", Modifier.size(30.dp)); CuteMarkerIcon("income:salary", Modifier.size(30.dp))
                        }
                    }
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Text(label, fontWeight = FontWeight.Bold)
                        Text(if (style == 0) "经典清晰的普通标签" else "当前原创可爱绘制风格", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(if (selected) "已选择" else "选择", color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}

@Composable
private fun MultiLevelSettingsScreen(
    preferences: AppPreferences,
    onBack: () -> Unit,
    onPreferencesChanged: (AppPreferences) -> Unit,
    onManageGroups: () -> Unit
) {
    SimpleSettingsPage("多级标签", onBack) {
        item {
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha=.72f))) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("多级标签", fontWeight = FontWeight.Bold)
                    }
                    Switch(checked = preferences.multiLevelExpenseEnabled, onCheckedChange = { onPreferencesChanged(preferences.copy(multiLevelExpenseEnabled = it)) })
                }
            }
        }
        item {
            SettingsCard {
                SettingsRow(Icons.Rounded.Category, "一级标签管理", "", onManageGroups)
            }
        }
        item { Text("多级标签与原有支出标签完全独立。关闭后会恢复原来的单级标签选择，已经使用二级标签的账目仍会保留其标签。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(4.dp)) }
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
    Scaffold(containerColor = MaterialTheme.colorScheme.background, topBar = { TagTopBar("二级标签管理", onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                groups.forEach { option ->
                    Surface(
                        modifier = Modifier.combinedClickable(onClick = { onSelectedGroupChanged(option.id) }, onLongClick = {}),
                        shape = RoundedCornerShape(15.dp),
                        color = if (option.id == group.id) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha=.15f))
                    ) { Text(option.label, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), fontWeight = if (option.id == group.id) FontWeight.Bold else FontWeight.Normal) }
                }
            }
            Text("长按拖动调整“${group.label}”中的顺序；点眼睛可隐藏或显示。", modifier = Modifier.padding(horizontal = 22.dp, vertical = 5.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyColumn(
                modifier = Modifier.fillMaxSize().elasticVerticalOverscroll(),
                contentPadding = PaddingValues(18.dp, 4.dp, 18.dp, 120.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ordered, key = { it.id }) { item ->
                    ReorderableTagRow(
                        row = TagOrderRow(item.id, item.label, item.id in preferences.hiddenMultiExpenseItems, false),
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

@Composable
private fun TagStatisticsScreen(
    value: String,
    income: Boolean,
    entries: List<LedgerEntry>,
    onBack: () -> Unit,
    onNavigateLedgerDay: ((Long) -> Unit)?
) {
    val label = if (income) incomeSourceOf(value)?.label ?: "收入" else categoryOf(value).label
    val allMatching = remember(entries, value, income) {
        entries.filter {
            if (income) {
                it.type == EntryType.INCOME && canonicalIncomeSource(it.incomeSource) == value
            } else {
                it.type == EntryType.EXPENSE && it.category == value
            }
        }
            .sortedByDescending { it.timestamp }
    }
    var monthOffset by rememberSaveable { mutableStateOf(0) }
    var annual by rememberSaveable { mutableStateOf(false) }
    var drag by remember { mutableFloatStateOf(0f) }
    val now = remember { YearMonth.now() }
    val selectedMonth = now.minusMonths(monthOffset.toLong())
    val zone = remember { ZoneId.systemDefault() }
    val periodEntries = remember(allMatching, selectedMonth, annual) {
        if (annual) allMatching.filter { Instant.ofEpochMilli(it.timestamp).atZone(zone).year == now.year }
        else allMatching.filter { YearMonth.from(Instant.ofEpochMilli(it.timestamp).atZone(zone)) == selectedMonth }
    }
    val total = periodEntries.sumOf { it.amountCents }
    val activeDays = periodEntries.map { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }.distinct().size
    val maxEntry = periodEntries.maxByOrNull { it.amountCents }
    val trend = remember(allMatching, annual, selectedMonth) {
        val end = if (annual) now else selectedMonth
        (5 downTo 0).map { end.minusMonths(it.toLong()) }.map { month ->
            month to allMatching.filter { YearMonth.from(Instant.ofEpochMilli(it.timestamp).atZone(zone)) == month }.sumOf { it.amountCents }
        }
    }
    val trendMax = trend.maxOfOrNull { it.second }?.coerceAtLeast(1L) ?: 1L
    Scaffold(containerColor = MaterialTheme.colorScheme.background, topBar = { TagTopBar("$label · 标签分析", onBack) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().elasticVerticalOverscroll()
                .pointerInput(monthOffset, annual) {
                    detectHorizontalDragGestures(
                        onDragStart = { drag = 0f },
                        onHorizontalDrag = { _, amount -> drag += amount },
                        onDragEnd = {
                            if (abs(drag) > 55.dp.toPx()) {
                                if (drag > 0) {
                                    if (annual) annual = false else if (monthOffset == 0) annual = true else monthOffset--
                                } else {
                                    if (annual) { annual = false; monthOffset = 0 } else monthOffset++
                                }
                            }
                            drag = 0f
                        }
                    )
                },
            contentPadding = PaddingValues(18.dp, 5.dp, 18.dp, 120.dp) + padding,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { if (annual) { annual = false; monthOffset = 0 } else monthOffset++ }) { Text("‹") }
                    Text(if (annual) "${now.year}年 · 本年度" else "${selectedMonth.year}年${selectedMonth.monthValue}月", Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                    TextButton(onClick = {
                        if (annual) { annual = false; monthOffset = 0 }
                        else if (monthOffset > 0) monthOffset--
                        else annual = true
                    }) { Text("›") }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    StatisticTile(if (income) "累计收入" else "累计支出", "¥${formatMoney(total)}", Modifier.weight(1f))
                    StatisticTile("出现频率", "${periodEntries.size}笔 · ${activeDays}天", Modifier.weight(1f))
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    StatisticTile("平均每笔", "¥${formatMoney(if (periodEntries.isEmpty()) 0 else total / periodEntries.size)}", Modifier.weight(1f))
                    StatisticTile("最高一笔", maxEntry?.let { "¥${formatMoney(it.amountCents)}" } ?: "暂无", Modifier.weight(1f))
                }
            }
            item {
                Card(shape = RoundedCornerShape(21.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("近 6 个月趋势", fontWeight = FontWeight.Bold)
                        trend.forEach { (month, cents) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${month.monthValue}月", modifier = Modifier.width(35.dp), style = MaterialTheme.typography.labelSmall)
                                LinearProgressIndicator(progress = { cents.toFloat() / trendMax }, modifier = Modifier.weight(1f).height(7.dp))
                                Text("¥${formatMoney(cents)}", modifier = Modifier.width(74.dp), textAlign = TextAlign.End, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
            item { Text("${if (annual) "本年度" else "本月"}完整相关账目 · ${periodEntries.size}笔", fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 3.dp, top = 7.dp)) }
            if (periodEntries.isEmpty()) {
                item { Text("这个时间段还没有使用该标签的账目", modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(periodEntries, key = { it.id }) { entry ->
                    LedgerEntryRow(
                        entry = entry,
                        showSpecificTime = true,
                        onClick = { onNavigateLedgerDay?.invoke(entry.timestamp) },
                        onMarkerClick = onNavigateLedgerDay?.let { navigate -> { navigate(entry.timestamp) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun StatisticTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha=.68f))) {
        Column(Modifier.padding(13.dp)) { Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha=.7f)); Text(value, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 3.dp)) }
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
