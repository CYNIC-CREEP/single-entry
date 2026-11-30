@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package icu.freefeng.singleentry.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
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
import icu.freefeng.singleentry.ui.LedgerControlShape
import icu.freefeng.singleentry.ui.LedgerPanelCorner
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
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
import icu.freefeng.singleentry.ui.rememberRootMotionEnabled
import icu.freefeng.singleentry.ui.SubpageBackHandler
import icu.freefeng.singleentry.ui.SubpageTransitionHost
import icu.freefeng.singleentry.ui.subpageOrigin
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

private val TagPeriodEasing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

private data class TagPeriodSummary(
    val index: Int,
    val label: String,
    val total: Long,
    val count: Int,
    val activeDays: Int,
    val maximum: Long?,
    val trend: List<Pair<YearMonth, Long>>
)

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
    var multiGroupOrigin by rememberSaveable { mutableStateOf(selectedMultiGroup) }

    fun back() {
        screen = when (screen) {
            TAG_HOME -> { onClose(); TAG_HOME }
            TAG_ANALYSIS -> previousScreen
            TAG_MULTI_ITEMS -> TAG_MULTI_GROUPS
            TAG_MULTI_GROUPS -> TAG_MULTI
            else -> TAG_HOME
        }
    }
    SubpageBackHandler(onBack = ::back)

    SubpageTransitionHost(
        route = screen,
        parentOf = { destination ->
            when (destination) {
                TAG_HOME -> null
                TAG_ANALYSIS -> previousScreen
                TAG_MULTI_ITEMS -> TAG_MULTI_GROUPS
                TAG_MULTI_GROUPS -> TAG_MULTI
                else -> TAG_HOME
            }
        },
        originFor = { _, destination ->
            when (destination) {
                TAG_ANALYSIS -> analysisValue
                TAG_MULTI_ITEMS -> multiGroupOrigin
                else -> destination
            }
        }
    ) { currentScreen ->
        when (currentScreen) {
        TAG_HOME -> SimpleSettingsPage("标签管理", onClose) {
            item { SectionTitle("单级标签") }
            item {
                SettingsCard {
                    SettingsSubpageRow(TAG_EXPENSE, Icons.Rounded.ReceiptLong, "支出标签") { screen = TAG_EXPENSE }
                    SettingsDivider()
                    SettingsSubpageRow(TAG_INCOME, Icons.Rounded.Paid, "收入标签") { screen = TAG_INCOME }
                    SettingsDivider()
                    SettingsSubpageRow(TAG_STYLE, Icons.Rounded.Palette, "标签样式") { screen = TAG_STYLE }
                }
            }
            item { SectionTitle("多级标签") }
            item {
                SettingsCard {
                    SettingsSubpageRow(TAG_MULTI, Icons.Rounded.AccountTree, "多级标签", radius = LedgerPanelCorner) { screen = TAG_MULTI }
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
                onOpen = { value ->
                    multiGroupOrigin = value
                    selectedMultiGroup = value
                    screen = TAG_MULTI_ITEMS
                }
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
    val origin = if (originKey == null) Modifier else Modifier.subpageOrigin(originKey, fill, LedgerPanelCorner)
    Card(
        modifier = modifier.fillMaxWidth()
            .zIndex(if (dragging) 1f else 0f)
            .graphicsLayer { translationY = travel }
            .then(if (dragging) Modifier.shadow(8.dp, MaterialTheme.shapes.large) else Modifier)
            .then(origin)
            .combinedClickable(onClick = { onOpen(row.id) }, onLongClick = {}),
        shape = MaterialTheme.shapes.large,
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
                shape = MaterialTheme.shapes.large,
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
            Card(shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha=.72f))) {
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
                SettingsSubpageRow(TAG_MULTI_GROUPS, Icons.Rounded.Category, "一级标签管理", radius = LedgerPanelCorner, onClick = onManageGroups)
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
                        shape = LedgerControlShape,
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
    // -1 represents the annual overview, followed by the current month and
    // then older months. Buttons and swipes navigate the same ordered periods.
    var monthOffset by rememberSaveable { mutableStateOf(0) }
    val now = remember { YearMonth.now() }
    val annual = monthOffset == -1
    val selectedMonth = now.minusMonths(monthOffset.coerceAtLeast(0).toLong())
    val zone = remember { ZoneId.systemDefault() }
    val monthly = remember(allMatching, zone) {
        allMatching.groupBy { YearMonth.from(Instant.ofEpochMilli(it.timestamp).atZone(zone)) }
    }
    val monthTotals = remember(monthly) { monthly.mapValues { (_, rows) -> rows.sumOf { it.amountCents } } }
    val periodEntries = remember(allMatching, selectedMonth, annual) {
        if (annual) allMatching.filter { Instant.ofEpochMilli(it.timestamp).atZone(zone).year == now.year }
        else monthly[selectedMonth].orEmpty()
    }
    val summary = remember(periodEntries, monthOffset, monthTotals, zone) {
        TagPeriodSummary(
            index = monthOffset,
            label = if (annual) "${now.year}年 · 本年度" else "${selectedMonth.year}年${selectedMonth.monthValue}月",
            total = periodEntries.sumOf { it.amountCents },
            count = periodEntries.size,
            activeDays = periodEntries.map { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }.distinct().size,
            maximum = periodEntries.maxOfOrNull { it.amountCents },
            trend = (5 downTo 0).map {
                val month = selectedMonth.minusMonths(it.toLong())
                month to monthTotals.getOrDefault(month, 0L)
            }
        )
    }
    val motionEnabled = rememberRootMotionEnabled()
    fun changePeriod(delta: Int) { monthOffset = (monthOffset + delta).coerceAtLeast(-1) }
    Scaffold(containerColor = MaterialTheme.colorScheme.background, topBar = { TagTopBar("$label · 标签分析", onBack) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().elasticVerticalOverscroll()
                .pointerInput(monthOffset) {
                    var drag = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { drag = 0f },
                        onDragCancel = { drag = 0f },
                        onHorizontalDrag = { _, amount -> drag += amount },
                        onDragEnd = {
                            if (abs(drag) > 48.dp.toPx()) changePeriod(if (drag > 0) 1 else -1)
                            drag = 0f
                        }
                    )
                },
            contentPadding = PaddingValues(18.dp, 5.dp, 18.dp, 28.dp) + padding,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { changePeriod(1) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "较早周期")
                    }
                    Crossfade(summary.label, Modifier.weight(1f),
                        animationSpec = if (motionEnabled) tween(175, easing = TagPeriodEasing) else snap(),
                        label = "tag_period_label") {
                        Text(it, Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { changePeriod(-1) }, enabled = !annual) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "较新周期")
                    }
                }
            }
            item {
                AnimatedContent(
                    targetState = summary,
                    contentKey = { it.index },
                    transitionSpec = {
                        val direction = if (targetState.index > initialState.index) -1 else 1
                        if (motionEnabled) {
                            (fadeIn(tween(180, easing = TagPeriodEasing)) +
                                slideInHorizontally(tween(180, easing = TagPeriodEasing)) { direction * it / 12 }) togetherWith
                                (fadeOut(tween(125, easing = TagPeriodEasing)) +
                                    slideOutHorizontally(tween(125, easing = TagPeriodEasing)) { -direction * it / 12 })
                        } else {
                            EnterTransition.None togetherWith ExitTransition.None
                        }
                    },
                    label = "tag_period_summary"
                ) { shown ->
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            StatisticTile(if (income) "累计收入" else "累计支出",
                                "¥${formatMoney(shown.total)}", Modifier.weight(1f))
                            StatisticTile("出现频率", "${shown.count}笔 · ${shown.activeDays}天", Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            val average = if (shown.count == 0) 0 else shown.total / shown.count
                            StatisticTile("平均每笔", "¥${formatMoney(average)}", Modifier.weight(1f))
                            StatisticTile("最高一笔", shown.maximum?.let { "¥${formatMoney(it)}" } ?: "暂无", Modifier.weight(1f))
                        }
                        TagTrendCard(shown.trend)
                    }
                }
            }
            item { Text("相关账目 · ${periodEntries.size}笔", fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 3.dp, top = 7.dp)) }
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
private fun TagTrendCard(trend: List<Pair<YearMonth, Long>>) {
    val trendMax = trend.maxOfOrNull { it.second }?.coerceAtLeast(1L) ?: 1L
    val textMeasurer = rememberTextMeasurer()
    val textStyle = MaterialTheme.typography.labelSmall
    val density = LocalDensity.current
    Card(shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(15.dp)) {
            val monthWidth = with(density) {
                (trend.maxOfOrNull { (month, _) ->
                    textMeasurer.measure("${month.monthValue}月", style = textStyle, maxLines = 1, softWrap = false).size.width
                } ?: 0).toDp()
            }
            val amountWidth = with(density) {
                (trend.maxOfOrNull { (_, cents) ->
                    textMeasurer.measure("¥${formatMoney(cents)}", style = textStyle, maxLines = 1, softWrap = false).size.width
                } ?: 0).toDp()
            }
            val inline = maxWidth >= monthWidth + amountWidth + 64.dp
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("近 6 个月趋势", fontWeight = FontWeight.Bold)
                trend.forEach { (month, cents) ->
                    val amount = "¥${formatMoney(cents)}"
                    val progress = (cents.toDouble() / trendMax.toDouble()).toFloat().coerceIn(0f, 1f)
                    if (inline) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("${month.monthValue}月", Modifier.width(monthWidth), style = textStyle)
                            LinearProgressIndicator(progress = { progress }, Modifier.weight(1f).height(7.dp))
                            Text(amount, Modifier.width(amountWidth), textAlign = TextAlign.End, style = textStyle)
                        }
                    } else {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("${month.monthValue}月", Modifier.width(monthWidth), style = textStyle)
                                Text(amount, Modifier.weight(1f), textAlign = TextAlign.End, style = textStyle)
                            }
                            LinearProgressIndicator(progress = { progress }, Modifier.fillMaxWidth().height(7.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatisticTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha=.68f))) {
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
