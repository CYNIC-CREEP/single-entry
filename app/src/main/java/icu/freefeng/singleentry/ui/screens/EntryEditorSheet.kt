package icu.freefeng.singleentry.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.InlineTitleAmount
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.Place
import icu.freefeng.singleentry.data.PlaceRecognizer
import icu.freefeng.singleentry.data.canonicalPlaceKey
import icu.freefeng.singleentry.data.inferPlaceKind
import icu.freefeng.singleentry.data.findInlineTitleAmount
import icu.freefeng.singleentry.data.inlineAmountNeedsConfirmation
import icu.freefeng.singleentry.ui.dateTitle
import icu.freefeng.singleentry.ui.GlassAlertDialog
import icu.freefeng.singleentry.ui.GlassDialogWindowEffect
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.ui.glassDialogContainerColor
import icu.freefeng.singleentry.ui.parseCents
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryEditorSheet(
    editing: LedgerEntry?,
    places: List<Place>,
    recentEntries: List<LedgerEntry> = emptyList(),
    initialTimestamp: Long = System.currentTimeMillis(),
    customEntryTimeEnabled: Boolean = false,
    showRecentFrequent: Boolean = true,
    onAddPlace: (Place) -> Place,
    onDismiss: () -> Unit,
    onSave: (LedgerEntry) -> Unit,
    onDelete: (() -> Unit)?
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amount by rememberSaveable(editing?.id) {
        mutableStateOf(editing?.let { "%.2f".format(it.amountCents / 100.0) } ?: "")
    }
    var title by rememberSaveable(editing?.id) { mutableStateOf(editing?.title.orEmpty()) }
    var note by rememberSaveable(editing?.id) { mutableStateOf(editing?.note.orEmpty()) }
    var routeOrigin by rememberSaveable(editing?.id) { mutableStateOf(editing?.routeOrigin.orEmpty()) }
    var routeDestination by rememberSaveable(editing?.id) { mutableStateOf(editing?.routeDestination.orEmpty()) }
    var entryType by remember(editing?.id) { mutableStateOf(editing?.type ?: EntryType.EXPENSE) }
    var quickIncomeSource by remember(editing?.id) { mutableStateOf(editing?.incomeSource) }
    var selectedPlace by remember(editing?.id) {
        mutableStateOf(
            places.firstOrNull { it.id == editing?.placeId } ?:
                places.firstOrNull { it.name == editing?.placeName } ?:
                editing?.placeName?.takeIf(String::isNotBlank)?.let { placeName ->
                    Place(
                        id = editing.placeId ?: 0,
                        name = placeName,
                        kind = inferPlaceKind(placeName)
                    )
                }
        )
    }
    var selectedPlaceTitle by rememberSaveable(editing?.id) { mutableStateOf(editing?.title.orEmpty()) }
    var placePickerOpen by remember { mutableStateOf(false) }
    var newFrequentPlaceName by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var transferredTitle by rememberSaveable(editing?.id) { mutableStateOf<String?>(null) }
    var pendingAmountTransfer by remember(editing?.id, entryType, title, amount) {
        mutableStateOf<InlineTitleAmount?>(null)
    }
    val inlineAmount = remember(title, entryType, transferredTitle) {
        if (entryType != EntryType.NOTE && title != transferredTitle) findInlineTitleAmount(title) else null
    }
    fun transferTitleAmount(candidate: InlineTitleAmount) {
        if (entryType == EntryType.NOTE || title != candidate.sourceTitle) return
        if (title.trim().equals(selectedPlaceTitle.trim(), ignoreCase = true)) {
            selectedPlaceTitle = candidate.title
        }
        title = candidate.title
        amount = candidate.amountText
        transferredTitle = candidate.title
        pendingAmountTransfer = null
    }
    val baseTimestamp = editing?.timestamp ?: initialTimestamp
    val initialClock = remember(editing?.id, initialTimestamp) {
        Calendar.getInstance().apply { timeInMillis = baseTimestamp }
    }
    var selectedHour by rememberSaveable(editing?.id, initialTimestamp) {
        mutableIntStateOf(initialClock.get(Calendar.HOUR_OF_DAY))
    }
    var selectedMinute by rememberSaveable(editing?.id, initialTimestamp) {
        mutableIntStateOf(initialClock.get(Calendar.MINUTE))
    }
    var timePickerOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val amountCents = parseCents(amount)
    val automaticPlace = remember(entryType, title, places) {
        if (entryType == EntryType.EXPENSE) PlaceRecognizer.recognize(title, places) else null
    }
    val equivalentSavedPlace = remember(title, places) {
        val cleanTitle = title.trim()
        places.firstOrNull { place ->
            cleanTitle.isNotBlank() && (
                cleanTitle.equals(place.name, ignoreCase = true) ||
                    canonicalPlaceKey(cleanTitle, place.kind) == canonicalPlaceKey(place.name, place.kind)
                )
        }
    }
    val selectedPlaceForCurrentTitle = selectedPlace.takeIf {
        title.trim().equals(selectedPlaceTitle.trim(), ignoreCase = true)
    }
    val effectivePlace = selectedPlaceForCurrentTitle ?: equivalentSavedPlace ?: automaticPlace?.id?.let { recognizedId ->
        places.firstOrNull { it.id == recognizedId }
    }
    val currentTitlePlaceKind = when {
        selectedPlaceForCurrentTitle != null -> selectedPlaceForCurrentTitle.kind
        else -> equivalentSavedPlace?.kind ?: automaticPlace?.kind
    }
    val contextMode = remember(entryType, title, editing?.category, currentTitlePlaceKind) {
        entryContextMode(
            type = entryType,
            title = title,
            storedCategory = editing?.category,
            recognizedPlaceKind = currentTitlePlaceKind
        )
    }
    val validAmountAndTitle = title.isNotBlank() && amountCents != null && amountCents > 0
    val showAddFrequentPlace = contextMode == EntryContextMode.FREQUENT_PLACE &&
        validAmountAndTitle &&
        effectivePlace == null
    val quickEntries = remember(recentEntries, entryType, editing?.id) {
        recentEntries.asSequence()
            .filter { it.id != editing?.id && it.type == entryType && it.type != EntryType.NOTE }
            // A record created for an earlier calendar day is still newly recorded.
            // Database ids follow save order, while timestamps represent occurrence time.
            .sortedByDescending { it.id }
            .distinctBy { it.title.trim().lowercase() }
            .take(10)
            .toList()
    }
    val selectEntryType: (EntryType) -> Unit = { nextType ->
        if (editing == null && nextType != entryType) {
            // New expense and income drafts are intentionally independent.
            // Switching type must not carry a tapped quick entry into the other form.
            title = ""
            amount = ""
            note = ""
            routeOrigin = ""
            routeDestination = ""
            quickIncomeSource = null
            selectedPlace = null
            selectedPlaceTitle = ""
            transferredTitle = null
        }
        entryType = nextType
    }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.58f),
        unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
        focusedLabelColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.82f),
        cursorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .elasticVerticalOverscroll(maxTravel = 34.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(if (editing == null) "收进小账本" else "修改这一笔", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    if (editing != null) {
                        Text(dateTitle(editing.timestamp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (onDelete != null) {
                    TextButton(onClick = { confirmDelete = true }) { Text("删除", color = MaterialTheme.colorScheme.error) }
                }
            }
            AnimatedVisibility(
                visible = showRecentFrequent && editing == null && quickEntries.isNotEmpty(),
                enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                exit = fadeOut(tween(100)) + shrinkVertically(tween(180))
            ) {
                Column(Modifier.padding(top = 7.dp)) {
                    Text("最近常记", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .horizontalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        val rows = if (quickEntries.size <= 5) {
                            listOf(quickEntries)
                        } else {
                            listOf(quickEntries.take(5), quickEntries.drop(5))
                        }
                        rows.forEach { rowEntries ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                rowEntries.forEach { quick ->
                                    Surface(
                                        modifier = Modifier
                                            .height(29.dp)
                                            .clickable {
                                                transferredTitle = null
                                                title = quick.title
                                                amount = String.format(Locale.US, "%.2f", quick.amountCents / 100.0)
                                                quickIncomeSource = if (entryType == EntryType.INCOME) {
                                                    quick.incomeSource
                                                } else null
                                                selectedPlace = if (entryType == EntryType.EXPENSE) {
                                                    places.firstOrNull { it.id == quick.placeId }
                                                        ?: places.firstOrNull { it.name == quick.placeName }
                                                } else null
                                                selectedPlaceTitle = quick.title
                                                routeOrigin = if (entryType == EntryType.EXPENSE) quick.routeOrigin.orEmpty() else ""
                                                routeDestination = if (entryType == EntryType.EXPENSE) quick.routeDestination.orEmpty() else ""
                                            },
                                        shape = RoundedCornerShape(13.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                        )
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 9.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                quick.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TypePill("支出", entryType == EntryType.EXPENSE, Modifier.weight(1f)) { selectEntryType(EntryType.EXPENSE) }
                TypePill("收入", entryType == EntryType.INCOME, Modifier.weight(1f)) { selectEntryType(EntryType.INCOME) }
                TypePill("备注", entryType == EntryType.NOTE, Modifier.weight(1f)) { selectEntryType(EntryType.NOTE) }
            }
            Spacer(Modifier.height(14.dp))

            AnimatedContent(
                targetState = entryType,
                transitionSpec = {
                    (fadeIn(tween(220, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(120)))
                        .using(SizeTransform(clip = false))
                },
                label = "entry_type_fields"
            ) { type ->
                Column {
                    if (type == EntryType.NOTE) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { if (it.length <= 300) title = it },
                            modifier = Modifier.fillMaxWidth().height(150.dp),
                            label = { Text("今天想记下的话") },
                            placeholder = { Text("心情、计划，或者今天发生的小事……") },
                            minLines = 5,
                            shape = RoundedCornerShape(18.dp),
                            colors = fieldColors
                        )
                        Text(
                            "每天只保存一条说明；再次添加会更新当天的内容。",
                            modifier = Modifier.padding(start = 4.dp, top = 7.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        OutlinedTextField(
                            value = title,
                            onValueChange = {
                                if (it.length <= 30 && it != title) {
                                    transferredTitle = null
                                    title = it
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(if (type == EntryType.INCOME) "收入来源" else "支出项目") },
                            placeholder = { Text(if (type == EntryType.INCOME) "例如：工资" else "例如：扬州炒饭") },
                            singleLine = true,
                            trailingIcon = inlineAmount?.let { candidate ->
                                {
                                    IconButton(onClick = {
                                        if (inlineAmountNeedsConfirmation(amount, candidate)) {
                                            pendingAmountTransfer = candidate
                                        } else {
                                            transferTitleAmount(candidate)
                                        }
                                    }) {
                                        Icon(
                                            Icons.Rounded.ArrowDownward,
                                            contentDescription = "将 " + candidate.amountText + " 元移到金额栏",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(18.dp),
                            colors = fieldColors
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = amount,
                            onValueChange = { value ->
                                if (value.length <= 12 && value.matches(Regex("\\d{0,8}(\\.\\d{0,2})?"))) amount = value
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(if (type == EntryType.INCOME) "收入金额" else "支出金额") },
                            prefix = { Text("¥ ") },
                            placeholder = { Text("0.00") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(18.dp),
                            colors = fieldColors
                        )
                        if (customEntryTimeEnabled) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp)
                                    .clickable { timePickerOpen = true },
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            if (type == EntryType.INCOME) "收入时间" else "支出时间",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.82f)
                                        )
                                        Text(
                                            String.format(Locale.CHINA, "%02d:%02d", selectedHour, selectedMinute),
                                            modifier = Modifier.padding(top = 2.dp),
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    Icon(
                                        Icons.Rounded.Schedule,
                                        contentDescription = "选择时间",
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = entryType != EntryType.NOTE && validAmountAndTitle,
                enter = fadeIn(tween(180)) + expandVertically(tween(260)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(220))
            ) {
                Column {
                    if (contextMode == EntryContextMode.FREQUENT_PLACE) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                                .clickable { placePickerOpen = true },
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    effectivePlace?.let { "${it.kind.emoji} ${it.name}" }
                                        ?: if (places.isEmpty()) "还没有常去地点" else "选择地点（可选）",
                                    modifier = Modifier.weight(1f),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.outline)
                            }
                        }
                        AnimatedVisibility(
                            visible = showAddFrequentPlace,
                            enter = fadeIn(tween(160)) + expandVertically(tween(220)),
                            exit = fadeOut(tween(100)) + shrinkVertically(tween(180))
                        ) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                                    .clickable {
                                        val cleanName = title.trim()
                                        newFrequentPlaceName = cleanName
                                    },
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "添加“${title.trim()}”到常去地点",
                                        modifier = Modifier.weight(1f),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        "+",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    } else if (contextMode == EntryContextMode.RAIL_ROUTE) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                        ) {
                            Text(
                                "出发地 → 目的地（可选）",
                                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                OutlinedTextField(
                                    value = routeOrigin,
                                    onValueChange = { if (it.length <= 30) routeOrigin = it },
                                    modifier = Modifier.weight(1f),
                                    label = { Text("出发地") },
                                    placeholder = { Text("可不填") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = fieldColors
                                )
                                Text(
                                    "→",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                OutlinedTextField(
                                    value = routeDestination,
                                    onValueChange = { if (it.length <= 30) routeDestination = it },
                                    modifier = Modifier.weight(1f),
                                    label = { Text("目的地") },
                                    placeholder = { Text("可不填") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = fieldColors
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { if (it.length <= 100) note = it },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        label = { Text("备注（可不填）") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = fieldColors
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    val cents = if (entryType == EntryType.NOTE) 0L else amountCents ?: return@Button
                    val expense = entryType == EntryType.EXPENSE
                    val frequentPlaceExpense = expense && contextMode == EntryContextMode.FREQUENT_PLACE
                    val railExpense = expense && contextMode == EntryContextMode.RAIL_ROUTE
                    onSave(
                        LedgerEntry(
                            id = editing?.id ?: 0,
                            title = title.trim(),
                            amountCents = cents,
                            type = entryType,
                            category = when (entryType) {
                                EntryType.EXPENSE -> editing?.category ?: "other"
                                EntryType.INCOME -> "income"
                                EntryType.NOTE -> "note"
                            },
                            incomeSource = if (entryType == EntryType.INCOME) quickIncomeSource else null,
                            placeId = if (frequentPlaceExpense) effectivePlace?.id else null,
                            placeName = if (frequentPlaceExpense) effectivePlace?.name else null,
                            note = if (entryType != EntryType.NOTE) note.trim() else "",
                            timestamp = if (customEntryTimeEnabled && entryType != EntryType.NOTE) {
                                timestampWithClock(baseTimestamp, selectedHour, selectedMinute)
                            } else baseTimestamp,
                            routeOrigin = routeOrigin.trim().takeIf { railExpense && it.isNotEmpty() },
                            routeDestination = routeDestination.trim().takeIf { railExpense && it.isNotEmpty() }
                        )
                    )
                },
                enabled = title.isNotBlank() && (entryType == EntryType.NOTE || amountCents != null),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(17.dp)
            ) { Text("放进小账本", fontWeight = FontWeight.Bold) }
        }
    }

    pendingAmountTransfer?.let { candidate ->
        GlassAlertDialog(
            onDismissRequest = { pendingAmountTransfer = null },
            title = { Text("替换已填写的金额？") },
            text = { Text("金额栏已有 ¥$amount。是否改为 ¥" + candidate.amountText + "，并从项目名称中移除这段金额？") },
            confirmButton = {
                TextButton(onClick = { transferTitleAmount(candidate) }) { Text("替换并移下") }
            },
            dismissButton = {
                TextButton(onClick = { pendingAmountTransfer = null }) { Text("取消") }
            }
        )
    }
    if (confirmDelete && onDelete != null) {
        GlassAlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("删除这笔记录？") },
            text = { Text("删除后就找不回来啦。") },
            confirmButton = { TextButton(onClick = onDelete) { Text("删除", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("取消") } }
        )
    }
    newFrequentPlaceName?.let { name ->
        PlaceEditorDialog(
            editing = null,
            defaultKind = inferPlaceKind(name),
            existingPlaces = places,
            initialName = name,
            onDismiss = { newFrequentPlaceName = null },
            onSave = { place ->
                selectedPlace = onAddPlace(place)
                selectedPlaceTitle = title
                newFrequentPlaceName = null
                Toast.makeText(context, "已添加到常去地点", Toast.LENGTH_SHORT).show()
            }
        )
    }
    if (placePickerOpen) {
        PlacePickerDialog(
            places = places,
            selected = effectivePlace,
            onDismiss = { placePickerOpen = false },
            onSelected = {
                selectedPlace = it
                selectedPlaceTitle = title
                placePickerOpen = false
            }
        )
    }
    if (timePickerOpen) {
        val timeState = rememberTimePickerState(
            initialHour = selectedHour,
            initialMinute = selectedMinute,
            is24Hour = true
        )
        Dialog(onDismissRequest = { timePickerOpen = false }) {
            GlassDialogWindowEffect(nativeDepthBlur = true)
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = glassDialogContainerColor(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                tonalElevation = 0.dp,
                shadowElevation = 16.dp
            ) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                    Text("选择时间", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    TimePicker(
                        state = timeState,
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                        ) { TextButton(onClick = { timePickerOpen = false }) { Text("取消") } }
                        androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.74f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                        ) {
                            TextButton(onClick = {
                                selectedHour = timeState.hour
                                selectedMinute = timeState.minute
                                timePickerOpen = false
                            }) { Text("确定") }
                        }
                    }
                }
            }
        }
    }
}

internal fun timestampWithClock(dayTimestamp: Long, hour: Int, minute: Int): Long =
    Calendar.getInstance().run {
        timeInMillis = dayTimestamp
        set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
        set(Calendar.MINUTE, minute.coerceIn(0, 59))
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        timeInMillis
    }

@Composable
private fun TypePill(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        shape = RoundedCornerShape(17.dp)
    ) {
        Text(
            text,
            modifier = Modifier.padding(vertical = 11.dp),
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}
