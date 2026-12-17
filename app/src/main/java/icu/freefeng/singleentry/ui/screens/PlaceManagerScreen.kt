package icu.freefeng.singleentry.ui.screens

import icu.freefeng.singleentry.ui.SubpageBackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import icu.freefeng.singleentry.ui.SettingsScaffold as Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import icu.freefeng.singleentry.ui.LocalPageBackgroundColor
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.ui.glassDialogFieldColors
import icu.freefeng.singleentry.ui.ledgerPageGutter
import icu.freefeng.singleentry.ui.ledgerPagePadding
import java.text.Collator
import java.util.Locale
import kotlinx.coroutines.launch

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
    // Keep an optimistic screen-local copy. The database callback remains the
    // source of truth, while a catalog tap is visible in this frame instead of
    // waiting for the parent navigation content to be recreated.
    var displayedPlaces by remember { mutableStateOf(places) }
    LaunchedEffect(places) { displayedPlaces = places }
    fun persistPlaceImmediately(place: Place) {
        val optimistic = if (place.id == 0L) place.copy(id = -System.nanoTime()) else place
        displayedPlaces = displayedPlaces
            .filterNot { existing ->
                (place.id != 0L && existing.id == place.id) ||
                    canonicalPlaceKey(existing.name, existing.kind) == canonicalPlaceKey(place.name, place.kind)
            } + optimistic
        onSave(place)
    }
    fun removePlaceImmediately(place: Place) {
        displayedPlaces = displayedPlaces.filterNot { it.id == place.id }
        onDelete(place)
    }
    var editing by remember { mutableStateOf<Place?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var newPlaceKind by remember { mutableStateOf(PlaceKind.RESTAURANT) }
    var deleting by remember { mutableStateOf<Place?>(null) }
    var showCatalog by remember { mutableStateOf(false) }
    var selectedPlace by remember { mutableStateOf<Place?>(null) }
    var editingPlaceEntry by remember { mutableStateOf<LedgerEntry?>(null) }
    var activePlaceSwipeId by remember { mutableStateOf<Long?>(null) }
    var alphabeticalOrder by rememberSaveable { mutableStateOf(true) }
    val visibleKinds = remember {
        listOf(PlaceKind.RESTAURANT, PlaceKind.TEA_DRINK, PlaceKind.SUPERMARKET, PlaceKind.BAKERY, PlaceKind.OTHER)
    }
    val pagerState = rememberPagerState(pageCount = { visibleKinds.size })
    val scope = rememberCoroutineScope()

    SubpageBackHandler(enabled = selectedPlace != null) {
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
                places = displayedPlaces,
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

    LedgerActionViewport(action = {
        Surface(
            modifier = Modifier.size(48.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = CircleShape,
            onClick = {
                editing = null
                newPlaceKind = visibleKinds[pagerState.currentPage]
                showEditor = true
            }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Add, contentDescription = "添加地点")
            }
        }
    }) { viewport, bottomClearance ->
        val navigationBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        Scaffold(
            modifier = viewport,
            containerColor = Color.Transparent,
            topBar = {
                SettingsTopBar(
                    title = if (alphabeticalOrder) "常去地点" else "常见地点",
                    onBack = onBack,
                    onTitleClick = { alphabeticalOrder = !alphabeticalOrder }
                ) {
                    IconButton(
                        onClick = { showCatalog = true }
                    ) {
                        Icon(Icons.Rounded.NearMe, "发现常见餐厅、茶饮和超市")
                    }
                }
            }
        ) { padding ->
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                PlaceTypeOverview(
                    kinds = visibleKinds,
                    places = displayedPlaces,
                    currentPage = pagerState.currentPage,
                    onSelect = { index -> scope.launch { pagerState.animateScrollToPage(index) } }
                )
                // Keep the elastic rows below the pinned filters and the alphabet rail stationary.
                Box(modifier = Modifier.fillMaxWidth().weight(1f).clipToBounds()) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        pageSpacing = 12.dp,
                        beyondViewportPageCount = 1
                    ) { page ->
                        val kind = visibleKinds[page]
                        val group = sortedPlacesForDisplay(
                            displayedPlaces.filter { it.kind == kind },
                            alphabetical = alphabeticalOrder
                        )
                        val listState = rememberLazyListState()
                        val firstIndexForLetter = remember(group) {
                            group.mapIndexed { index, place -> PlaceAlphabet.initial(place.name) to index }
                                .groupBy({ it.first }, { it.second })
                                .mapValues { (_, indexes) -> indexes.first() }
                        }
                        fun jumpToLetter(letter: Char) {
                            val target = firstIndexForLetter[letter]
                                ?: firstIndexForLetter.entries.firstOrNull { it.key > letter }?.value
                                ?: firstIndexForLetter.values.lastOrNull()
                                ?: return
                            scope.launch { listState.scrollToItem(target) }
                        }
                        val bottomPadding = bottomClearance - navigationBottom
                        Box(Modifier.fillMaxSize()) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .placeListEdges(listState, bottomPadding)
                                    .elasticVerticalOverscroll(),
                                contentPadding = ledgerPagePadding(
                                    top = PlaceListTopPadding,
                                    bottom = bottomPadding
                                )
                            ) {
                                if (group.isEmpty()) {
                                    item {
                                        SettingsCard {
                                            Column(
                                                Modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 18.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                PlaceKindIcon(kind, Modifier.size(42.dp))
                                                Text("还没有${kind.label}地点", fontWeight = FontWeight.Bold)
                                                Button(onClick = { editing = null; newPlaceKind = kind; showEditor = true }, modifier = Modifier.padding(top = 14.dp)) {
                                                    Text("添加${kind.label}")
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    itemsIndexed(group, key = { _, place -> place.id }) { index, place ->
                                        PlaceSwipeRow(
                                            place = place,
                                            index = index,
                                            count = group.size,
                                            active = page == pagerState.currentPage && activePlaceSwipeId == place.id,
                                            onActivate = { activePlaceSwipeId = place.id },
                                            onOpen = {
                                                activePlaceSwipeId = null
                                                selectedPlace = place
                                            },
                                            onEdit = {
                                                activePlaceSwipeId = null
                                                editing = place
                                                showEditor = true
                                            },
                                            onRequestDelete = {
                                                activePlaceSwipeId = null
                                                deleting = place
                                            }
                                        )
                                    }
                                }
                            }
                            if (alphabeticalOrder && group.isNotEmpty()) {
                                PlaceManagerAlphabetRail(
                                    modifier = Modifier.align(Alignment.CenterEnd)
                                        .width(18.dp).fillMaxHeight().padding(end = 1.dp, top = 4.dp, bottom = 4.dp),
                                    onLetter = ::jumpToLetter
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        PlaceEditorDialog(
            editing = editing,
            defaultKind = newPlaceKind,
            existingPlaces = displayedPlaces,
            onDismiss = { showEditor = false; editing = null },
            onSave = { persistPlaceImmediately(it); showEditor = false; editing = null }
        )
    }
    if (showCatalog) {
        PlaceCatalogDialog(
            existing = displayedPlaces,
            onDismiss = { showCatalog = false },
            onAdd = ::persistPlaceImmediately,
            onRemove = ::removePlaceImmediately
        )
    }
    deleting?.let { place ->
        GlassAlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("删除“${place.name}”？") },
            text = { Text("已经记过的账仍会保留这个地点名称。") },
            confirmButton = { TextButton(onClick = { removePlaceImmediately(place); deleting = null }) { Text("删除", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("取消") } }
        )
    }
}

@Composable
private fun PlaceManagerAlphabetRail(
    modifier: Modifier = Modifier,
    onLetter: (Char) -> Unit
) {
    val letters = ('A'..'Z').toList()
    fun letterAt(y: Float, height: Float): Char {
        val index = ((y / height) * letters.size).toInt().coerceIn(letters.indices)
        return letters[index]
    }
    Box(
        modifier.pointerInput(Unit) {
            var lastLetter: Char? = null
            detectDragGestures(
                onDragStart = { offset ->
                    letterAt(offset.y, size.height.toFloat()).also {
                        lastLetter = it
                        onLetter(it)
                    }
                },
                onDragEnd = { lastLetter = null },
                onDragCancel = { lastLetter = null },
                onDrag = { change, _ ->
                    change.consume()
                    val letter = letterAt(change.position.y, size.height.toFloat())
                    if (letter != lastLetter) {
                        lastLetter = letter
                        onLetter(letter)
                    }
                }
            )
        }
    ) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            letters.forEach { letter ->
                Text(
                    letter.toString(),
                    modifier = Modifier.clickable { onLetter(letter) },
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    lineHeight = 8.sp
                )
            }
        }
    }
}

@Composable
private fun PlaceTypeOverview(
    kinds: List<PlaceKind>,
    places: List<Place>,
    currentPage: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = ledgerPageGutter(), vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        kinds.forEachIndexed { index, kind ->
            val active = currentPage == index
            val counter = when (kind) {
                PlaceKind.RESTAURANT -> "餐厅"
                PlaceKind.TEA_DRINK -> "茶饮店"
                PlaceKind.SUPERMARKET -> "超市"
                PlaceKind.BAKERY -> "烘焙店"
                PlaceKind.OTHER -> "其他地点"
            }
            Surface(
                onClick = { onSelect(index) },
                shape = MaterialTheme.shapes.large,
                color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlaceKindIcon(kind, Modifier.size(22.dp))
                    Text(
                        "$counter ${places.count { it.kind == kind }}",
                        modifier = Modifier.padding(start = 7.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

private val PlaceListTopPadding = 12.dp

// Leave at least half the viewport unobscured, even in a small split-screen window.
internal fun placeListFadeDepth(heightPx: Float, requestedPx: Float): Float =
    minOf(heightPx / 4f, requestedPx).coerceAtLeast(0f)

// Fade in as the top gap scrolls away, without dimming the first rounded card at rest.
internal fun placeListTopFade(firstIndex: Int, offsetPx: Int, paddingPx: Float): Float =
    if (firstIndex > 0) 1f else (offsetPx / paddingPx.coerceAtLeast(1f)).coerceIn(0f, 1f)

/** Keep the fades fixed to the viewport, outside the elastic translation and below the A–Z rail. */
@Composable
private fun Modifier.placeListEdges(state: LazyListState, bottomPadding: Dp): Modifier {
    val paper = LocalPageBackgroundColor.current
    val clear = paper.copy(alpha = 0f)
    return drawWithCache {
        val paddingPx = PlaceListTopPadding.toPx()
        val top = placeListFadeDepth(size.height, 24.dp.toPx())
        val bottom = placeListFadeDepth(size.height, minOf(80.dp, bottomPadding).toPx())
        val topBrush = Brush.verticalGradient(listOf(paper, clear), endY = top)
        val bottomBrush = Brush.verticalGradient(
            listOf(clear, paper.copy(alpha = 0.65f), paper),
            startY = size.height - bottom,
            endY = size.height
        )
        onDrawWithContent {
            drawContent()
            if (state.canScrollBackward && top > 0f) {
                val alpha = placeListTopFade(state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset, paddingPx)
                drawRect(topBrush, size = Size(size.width, top), alpha = alpha)
            }
            if (state.canScrollForward && bottom > 0f) {
                drawRect(bottomBrush, topLeft = Offset(0f, size.height - bottom), size = Size(size.width, bottom))
            }
        }
    }
}

internal fun sortedPlacesForDisplay(places: List<Place>, alphabetical: Boolean): List<Place> {
    if (!alphabetical) return places.sortedByDescending(Place::createdAt)
    val collator = Collator.getInstance(Locale.CHINA)
    return places.sortedWith { first, second ->
        val byInitial = PlaceAlphabet.initial(first.name).compareTo(PlaceAlphabet.initial(second.name))
        if (byInitial != 0) byInitial else collator.compare(first.name, second.name)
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
    val bakeryCount = remember(catalogSize) { PlaceCatalog.entries.count { it.kind == PlaceKind.BAKERY } }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("发现常见地点") },
        text = {
            Column {
                OutlinedTextField(
                    colors = glassDialogFieldColors(),
                    value = query,
                    onValueChange = { query = it.take(40) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("搜索餐厅、茶饮、超市或烘焙") },
                    placeholder = { Text("请搜索相关地点") },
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
                    CatalogKindTab(
                        modifier = Modifier.weight(1f),
                        selected = selectedKind == PlaceKind.BAKERY,
                        onClick = { kindValue = PlaceKind.BAKERY.value },
                        kind = PlaceKind.BAKERY,
                        count = bakeryCount
                    )
                }
                Text(
                    "共 ${PlaceCatalog.entries.size} 个词条 · 点击可勾选，再点一次取消",
                    modifier = Modifier.padding(vertical = 9.dp, horizontal = 3.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 286.dp).elasticVerticalOverscroll(maxTravel = 30.dp)
                ) {
                    if (results.isEmpty()) {
                        item { Text("没有找到匹配的地点，可以用右下角的加号添加喔。", modifier = Modifier.padding(18.dp)) }
                    }
                    itemsIndexed(results, key = { _, item -> "${item.kind.value}-${item.name}" }) { index, item ->
                        val key = canonicalPlaceKey(item.name, item.kind)
                        val existingPlace = existingByKey[key]
                        val added = existingPlace != null
                        SettingsListItem(index, results.size) {
                            Row(
                                Modifier.fillMaxWidth().clickable {
                                    if (existingPlace != null) onRemove(existingPlace)
                                    else onAdd(Place(name = item.name, kind = item.kind))
                                }.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SettingsIconTile { PlaceKindIcon(item.kind, Modifier.size(24.dp)) }
                                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                    Text(item.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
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
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        sectionSpacing = 10.dp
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
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlaceKindIcon(kind, Modifier.size(15.dp))
            Text(
                " ${kind.label} $count",
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.86f)
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.74f)
            )
        }
    }
}

@Composable
internal fun PlaceEditorDialog(
    editing: Place?,
    defaultKind: PlaceKind,
    existingPlaces: List<Place>,
    initialName: String = "",
    onDismiss: () -> Unit,
    onSave: (Place) -> Unit
) {
    var name by rememberSaveable(editing?.id, initialName) { mutableStateOf(editing?.name ?: initialName) }
    var aliasesText by rememberSaveable(editing?.id) { mutableStateOf(editing?.aliases.orEmpty().joinToString("、")) }
    var kind by remember(editing?.id, defaultKind) { mutableStateOf(editing?.kind ?: defaultKind) }
    var pendingConflict by remember { mutableStateOf<PlaceNameConflict?>(null) }
    var pendingDraft by remember { mutableStateOf<Place?>(null) }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) "添加常去地点" else "修改地点") },
        text = {
            Column {
                OutlinedTextField(
                    colors = glassDialogFieldColors(),
                    value = name, onValueChange = { if (it.length <= 40) name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("地点名称") }, placeholder = { Text("例如：巷口小馆") }, singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
                OutlinedTextField(
                    colors = glassDialogFieldColors(),
                    value = aliasesText,
                    onValueChange = { if (it.length <= 160) aliasesText = it },
                    modifier = Modifier.fillMaxWidth().padding(top = 9.dp),
                    label = { Text("地点别名") },
                    minLines = 1,
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp)
                )
                Text("类型", modifier = Modifier.padding(top = 12.dp), fontWeight = FontWeight.SemiBold)
                PlaceKind.entries.forEach { option ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { kind = option }.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = kind == option, onClick = { kind = option })
                        PlaceKindIcon(option, Modifier.size(22.dp))
                        Text(option.label, Modifier.padding(start = 8.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    val draft = Place(
                        id = editing?.id ?: 0,
                        name = name.trim(),
                        kind = kind,
                        createdAt = editing?.createdAt ?: System.currentTimeMillis(),
                        aliases = parsePlaceAliases(aliasesText, name)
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
        sectionSpacing = 4.dp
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

private fun parsePlaceAliases(raw: String, placeName: String): List<String> = raw
    .split(Regex("[，,、;；\\n]+"))
    .map(String::trim)
    .filter { it.isNotEmpty() && !it.equals(placeName.trim(), ignoreCase = true) }
    .distinctBy { it.lowercase() }
