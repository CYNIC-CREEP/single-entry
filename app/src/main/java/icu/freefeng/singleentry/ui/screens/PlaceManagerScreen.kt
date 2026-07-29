package icu.freefeng.singleentry.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.Place
import icu.freefeng.singleentry.data.PlaceCatalog
import icu.freefeng.singleentry.data.PlaceKind
import icu.freefeng.singleentry.data.PlaceNameConflict
import icu.freefeng.singleentry.data.PlaceNameConflictType
import icu.freefeng.singleentry.data.canonicalPlaceKey
import icu.freefeng.singleentry.data.findPlaceNameConflict
import icu.freefeng.singleentry.ui.GlassAlertDialog
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaceManagerScreen(
    entries: List<LedgerEntry>,
    places: List<Place>,
    preferences: AppPreferences,
    onBack: () -> Unit,
    onSaveEntry: (LedgerEntry) -> Unit,
    onAddPlaceFromEntry: (Place) -> Place,
    onSave: (Place) -> Unit,
    onDelete: (Place) -> Unit
) {
    var editing by remember { mutableStateOf<Place?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var newPlaceKind by remember { mutableStateOf(PlaceKind.RESTAURANT) }
    var deleting by remember { mutableStateOf<Place?>(null) }
    var showCatalog by remember { mutableStateOf(false) }
    var selectedPlace by remember { mutableStateOf<Place?>(null) }
    var editingPlaceEntry by remember { mutableStateOf<LedgerEntry?>(null) }
    val visibleKinds = remember { listOf(PlaceKind.RESTAURANT, PlaceKind.TEA_DRINK, PlaceKind.SUPERMARKET) }
    val pagerState = rememberPagerState(pageCount = { visibleKinds.size })

    BackHandler(enabled = selectedPlace != null) {
        editingPlaceEntry = null
        selectedPlace = null
    }

    selectedPlace?.let { place ->
        val matchingEntries = entries.filter { entry ->
            entry.type == EntryType.EXPENSE && (
                entry.placeId == place.id ||
                    entry.placeName?.trim()?.equals(place.name.trim(), ignoreCase = true) == true
                )
        }
        KeywordStatisticsScreen(
            keyword = place.name,
            entries = matchingEntries,
            onBack = {
                editingPlaceEntry = null
                selectedPlace = null
            },
            onEntryClick = { editingPlaceEntry = it }
        )
        editingPlaceEntry?.let { entry ->
            EntryEditorSheet(
                editing = entry,
                places = places,
                recentEntries = entries,
                customEntryTimeEnabled = preferences.showSpecificTime && preferences.customEntryTimeEnabled,
                showRecentFrequent = preferences.showRecentFrequent,
                onAddPlace = onAddPlaceFromEntry,
                onDismiss = { editingPlaceEntry = null },
                onSave = { updated ->
                    onSaveEntry(updated)
                    editingPlaceEntry = null
                },
                onDelete = null
            )
        }
        return
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("常去地点", fontWeight = FontWeight.Bold)
                        Text("餐厅、茶饮、超市都可以自己取名", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回") } },
                actions = {
                    IconButton(onClick = { showCatalog = true }) {
                        Icon(Icons.Rounded.NearMe, "发现常见餐厅、茶饮和超市")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background
                )
            )
            }
        ) { padding ->
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        pageSpacing = 12.dp,
                        beyondViewportPageCount = 1
                    ) { page ->
                        val kind = visibleKinds[page]
                        val group = places.filter { it.kind == kind } +
                            if (kind == PlaceKind.SUPERMARKET) places.filter { it.kind == PlaceKind.OTHER } else emptyList()
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 18.dp)
                        ) {
                            PlaceCountSummaryCard(
                                kind = kind,
                                count = places.count { it.kind == kind },
                                modifier = Modifier.padding(top = 10.dp)
                            )
                            Box(modifier = Modifier.height(22.dp))
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().weight(1f).elasticVerticalOverscroll(),
                                contentPadding = PaddingValues(bottom = 120.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                if (group.isEmpty()) {
                                    item {
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(24.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                        ) {
                                            Column(
                                                Modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 18.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(kind.emoji, style = MaterialTheme.typography.displaySmall)
                                                Text("还没有${kind.label}地点", fontWeight = FontWeight.Bold)
                                                Text("左右滑动可切换地点类型", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Button(onClick = { editing = null; newPlaceKind = kind; showEditor = true }, modifier = Modifier.padding(top = 14.dp)) {
                                                    Text("添加${kind.label}")
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    items(group, key = { it.id }) { place ->
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { selectedPlace = place },
                                            shape = RoundedCornerShape(17.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                        ) {
                                            Row(
                                                Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(36.dp)) {
                                                    Box(contentAlignment = Alignment.Center) { Text(place.kind.emoji) }
                                                }
                                                Text(place.name, modifier = Modifier.weight(1f).padding(horizontal = 10.dp), fontWeight = FontWeight.SemiBold)
                                                IconButton(
                                                    onClick = { editing = place; showEditor = true },
                                                    modifier = Modifier.size(40.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Edit, "修改", modifier = Modifier.size(21.dp))
                                                }
                                                IconButton(onClick = { deleting = place }, modifier = Modifier.size(40.dp)) {
                                                    Icon(
                                                        Icons.Rounded.DeleteOutline,
                                                        "删除",
                                                        modifier = Modifier.size(21.dp),
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    PlacePagerIndicator(
                        currentPage = pagerState.currentPage,
                        pageCount = visibleKinds.size,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 104.dp)
                    )
                }
            }
        }
        FloatingActionButton(onClick = {
                editing = null
                newPlaceKind = visibleKinds[pagerState.currentPage]
                showEditor = true
            }, modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 78.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Icon(Icons.Rounded.Add, "添加地点")
        }
    }

    if (showEditor) {
        PlaceEditorDialog(
            editing = editing,
            defaultKind = newPlaceKind,
            existingPlaces = places,
            onDismiss = { showEditor = false; editing = null },
            onSave = { onSave(it); showEditor = false; editing = null }
        )
    }
    if (showCatalog) {
        PlaceCatalogDialog(
            existing = places,
            onDismiss = { showCatalog = false },
            onAdd = onSave,
            onRemove = onDelete
        )
    }
    deleting?.let { place ->
        GlassAlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("删除“${place.name}”？") },
            text = { Text("已经记过的账仍会保留这个地点名称。") },
            confirmButton = { TextButton(onClick = { onDelete(place); deleting = null }) { Text("删除", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("取消") } }
        )
    }
}

@Composable
private fun PlaceCountSummaryCard(
    kind: PlaceKind,
    count: Int,
    modifier: Modifier = Modifier
) {
    val counterLabel = when (kind) {
        PlaceKind.RESTAURANT -> "餐厅"
        PlaceKind.TEA_DRINK -> "茶饮店"
        PlaceKind.SUPERMARKET -> "超市"
        PlaceKind.OTHER -> "地点"
    }
    Card(
        modifier = modifier.fillMaxWidth().height(84.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.52f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(kind.emoji, style = MaterialTheme.typography.titleLarge)
                }
            }
            Column(modifier = Modifier.padding(start = 14.dp)) {
                Text(
                    "常去地点",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                )
                Text(
                    "已添加 $count 家$counterLabel",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun PlacePagerIndicator(
    currentPage: Int,
    pageCount: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { index ->
            val indicatorWidth by animateDpAsState(
                targetValue = if (currentPage == index) 16.dp else 6.dp,
                animationSpec = tween(220),
                label = "place_summary_indicator"
            )
            Box(
                Modifier
                    .padding(horizontal = 3.dp)
                    .size(indicatorWidth, 6.dp)
                    .clip(CircleShape)
                    .background(
                        if (currentPage == index) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                    )
            )
        }
    }
}

@Composable
private fun PlaceCatalogDialog(
    existing: List<Place>,
    onDismiss: () -> Unit,
    onAdd: (Place) -> Unit,
    onRemove: (Place) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var kindValue by rememberSaveable { mutableStateOf(PlaceKind.RESTAURANT.value) }
    val selectedKind = PlaceKind.entries.first { it.value == kindValue }
    val catalogSize = PlaceCatalog.entries.size
    val results = remember(query, selectedKind, catalogSize) { PlaceCatalog.search(query, selectedKind) }
    val existingByKey = existing.associateBy { canonicalPlaceKey(it.name, it.kind) }
    val restaurantCount = remember(catalogSize) { PlaceCatalog.entries.count { it.kind == PlaceKind.RESTAURANT } }
    val teaDrinkCount = remember(catalogSize) { PlaceCatalog.entries.count { it.kind == PlaceKind.TEA_DRINK } }
    val supermarketCount = remember(catalogSize) { PlaceCatalog.entries.count { it.kind == PlaceKind.SUPERMARKET } }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("发现常见地点") },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.take(40) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("搜索餐厅、茶饮或超市") },
                    placeholder = { Text("田三卷馍、卡旺卡、大润发……") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CatalogKindTab(
                        modifier = Modifier.weight(1f),
                        selected = selectedKind == PlaceKind.RESTAURANT,
                        onClick = { kindValue = PlaceKind.RESTAURANT.value },
                        kind = PlaceKind.RESTAURANT,
                        count = restaurantCount
                    )
                    CatalogKindTab(
                        modifier = Modifier.weight(1f),
                        selected = selectedKind == PlaceKind.TEA_DRINK,
                        onClick = { kindValue = PlaceKind.TEA_DRINK.value },
                        kind = PlaceKind.TEA_DRINK,
                        count = teaDrinkCount
                    )
                    CatalogKindTab(
                        modifier = Modifier.weight(1f),
                        selected = selectedKind == PlaceKind.SUPERMARKET,
                        onClick = { kindValue = PlaceKind.SUPERMARKET.value },
                        kind = PlaceKind.SUPERMARKET,
                        count = supermarketCount
                    )
                }
                Text(
                    "共 ${PlaceCatalog.entries.size} 个词条 · 点击可勾选，再点一次取消",
                    modifier = Modifier.padding(vertical = 9.dp, horizontal = 3.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 286.dp).elasticVerticalOverscroll(maxTravel = 30.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (results.isEmpty()) {
                        item { Text("没有找到，可以使用右下角 + 自定义添加", modifier = Modifier.padding(18.dp)) }
                    }
                    items(results, key = { "${it.kind.value}-${it.name}" }) { item ->
                        val key = canonicalPlaceKey(item.name, item.kind)
                        val existingPlace = existingByKey[key]
                        val added = existingPlace != null
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (existingPlace != null) onRemove(existingPlace)
                                else onAdd(Place(name = item.name, kind = item.kind))
                            },
                            shape = RoundedCornerShape(15.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        ) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(item.kind.emoji)
                                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                    Text(item.name, fontWeight = FontWeight.SemiBold)
                                    Text(item.kind.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(
                                    if (added) Icons.Rounded.Check else Icons.Rounded.AddCircleOutline,
                                    if (added) "取消勾选" else "勾选",
                                    tint = if (added) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("完成") } },
        nativeDepthBlur = false,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        textButtonSpacing = 10.dp
    )
}

@Composable
private fun CatalogKindTab(
    kind: PlaceKind,
    count: Int,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.height(34.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.82f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                "${kind.emoji} ${kind.label} $count",
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.86f)
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.74f)
            )
        }
    }
}

@Composable
private fun PlaceEditorDialog(
    editing: Place?,
    defaultKind: PlaceKind,
    existingPlaces: List<Place>,
    onDismiss: () -> Unit,
    onSave: (Place) -> Unit
) {
    var name by rememberSaveable(editing?.id) { mutableStateOf(editing?.name.orEmpty()) }
    var kind by remember(editing?.id, defaultKind) { mutableStateOf(editing?.kind ?: defaultKind) }
    var pendingConflict by remember { mutableStateOf<PlaceNameConflict?>(null) }
    var pendingDraft by remember { mutableStateOf<Place?>(null) }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) "添加常去地点" else "修改地点") },
        text = {
            Column {
                OutlinedTextField(
                    value = name, onValueChange = { if (it.length <= 40) name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("地点名称") }, placeholder = { Text("例如：巷口小馆") }, singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
                Text("类型", modifier = Modifier.padding(top = 12.dp), fontWeight = FontWeight.SemiBold)
                PlaceKind.entries.forEach { option ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { kind = option }.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = kind == option, onClick = { kind = option })
                        Text("${option.emoji} ${option.label}")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    val draft = Place(
                        editing?.id ?: 0,
                        name.trim(),
                        kind,
                        editing?.createdAt ?: System.currentTimeMillis()
                    )
                    val conflict = findPlaceNameConflict(
                        name = draft.name,
                        kind = draft.kind,
                        existing = existingPlaces,
                        excludedId = editing?.id ?: 0L
                    )
                    if (conflict == null) {
                        onSave(draft)
                    } else {
                        pendingDraft = draft
                        pendingConflict = conflict
                    }
                }
            ) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        textButtonSpacing = 4.dp
    )
    pendingConflict?.let { conflict ->
        val isExact = conflict.type == PlaceNameConflictType.EXACT
        val relation = if (isExact) "相同" else "非常相似"
        GlassAlertDialog(
            onDismissRequest = {
                pendingConflict = null
                pendingDraft = null
            },
            title = { Text("发现相似地点") },
            text = {
                Text(
                    "已找到“${conflict.place.name}”，名称与当前输入$relation。" +
                        if (isExact) "相同地点不会重复添加。" else "请确认是否仍要保存。"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingConflict = null
                    pendingDraft = null
                }) { Text("返回修改") }
            },
            dismissButton = if (isExact) null else {
                {
                    TextButton(onClick = {
                        val draft = pendingDraft
                        pendingConflict = null
                        pendingDraft = null
                        if (draft != null) onSave(draft)
                    }) { Text("仍然保存") }
                }
            }
        )
    }
}
