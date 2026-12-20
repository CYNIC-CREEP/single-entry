package icu.freefeng.singleentry.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.DataTransferState
import icu.freefeng.singleentry.data.*
import icu.freefeng.singleentry.ui.GlassAlertDialog
import icu.freefeng.singleentry.ui.LedgerControlShape
import icu.freefeng.singleentry.ui.LocalLedgerDockHeight
import icu.freefeng.singleentry.ui.LocalSubpageActive
import icu.freefeng.singleentry.ui.SettingsScaffold
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.ui.formatMoney
import icu.freefeng.singleentry.ui.formatSignedMoney
import icu.freefeng.singleentry.ui.ledgerModuleShadow
import icu.freefeng.singleentry.ui.ledgerPagePadding
import icu.freefeng.singleentry.ui.plus
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class ExportPicker { PERIOD, START, END, FIELDS }
private val dateFormat = DateTimeFormatter.ofPattern("yyyy.MM.dd", Locale.CHINA)
private val dayFormat = DateTimeFormatter.ofPattern("M月d日 EEEE", Locale.CHINA)

// Only the fields belong to the saved form. Model analysis always requires a fresh opt-in.
private val exportFieldsSaver = listSaver<BillExportOptions, Boolean>(
    save = { listOf(it.includeTime, it.includeTags, it.includePlaces, it.includeNotes, it.includeSummary) },
    restore = { BillExportOptions(it[0], it[1], it[2], it[3], it[4]) }
)

internal fun BillExportOptions.forFormat(format: BillExportFormat) =
    copy(includeSummary = includeSummary && format != BillExportFormat.CSV, aiAnalysis = false)

// Time and summary only affect presentation. Filtering rows depends on the other fields.
internal fun BillExportOptions.previewFilter() = copy(includeTime = false, includeSummary = false, aiAnalysis = false)

internal fun BillExportSnapshot.canExport(range: BillExportRange, today: LocalDate, requested: BillExportOptions): Boolean =
    transactionCount > 0 && this.range == range.copy(end = minOf(today, range.end)) &&
        options.previewFilter() == requested.previewFilter()

private fun exportPeriod(anchor: LocalDate, period: BillExportPeriod): BillExportRange {
    val month = YearMonth.from(anchor)
    return if (period == BillExportPeriod.YEAR) {
        BillExportRange(anchor.withDayOfYear(1), anchor.withDayOfYear(anchor.lengthOfYear()), period)
    } else BillExportRange(month.atDay(1), month.atEndOfMonth(), BillExportPeriod.MONTH)
}

@Composable
internal fun ExportBillScreen(
    entries: List<LedgerEntry>,
    showSpecificTime: Boolean,
    busy: Boolean,
    dataTransferState: DataTransferState,
    onBack: () -> Unit,
    onDismissMessage: () -> Unit,
    onExport: (BillExportSnapshot, BillExportFormat) -> Unit,
    initialRange: BillExportRange? = null,
    initialFormat: BillExportFormat? = null,
    selectionOnly: Boolean = false,
    initialOptions: BillExportOptions? = null
) {
    val clock = rememberHomeReferenceTime()
    val zone = remember(clock) { ZoneId.systemDefault() }
    val today = Instant.ofEpochMilli(clock).atZone(zone).toLocalDate()
    val withPermission = rememberDownloadPermission()
    val seed = remember(entries, initialRange, selectionOnly, today, zone) {
        val tomorrow = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        fun day(timestamp: Long?) = timestamp?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() } ?: today
        val last = day(entries.asSequence().map { it.timestamp }.filter { it < tomorrow }.maxOrNull())
        initialRange ?: if (selectionOnly) BillExportRange(day(entries.minOfOrNull { it.timestamp }), last)
        else exportPeriod(last, BillExportPeriod.MONTH)
    }
    var format by rememberSaveable { mutableStateOf(initialFormat ?: BillExportFormat.PDF) }
    var fields by rememberSaveable(stateSaver = exportFieldsSaver) {
        mutableStateOf(initialOptions?.copy(aiAnalysis = false) ?: BillExportOptions())
    }
    var period by rememberSaveable { mutableStateOf(seed.period) }
    var anchor by rememberSaveable { mutableStateOf(seed.start) }
    var from by rememberSaveable { mutableStateOf(seed.start) }
    var through by rememberSaveable { mutableStateOf(minOf(seed.end, today)) }
    var picker by rememberSaveable { mutableStateOf<ExportPicker?>(null) }
    // Keep the exact rows and fields visible at the time the user opened the style sheet.
    var pendingPdf by remember { mutableStateOf<BillExportSnapshot?>(null) }
    fun selectedRange() = if (period == BillExportPeriod.CUSTOM) BillExportRange(from, through) else exportPeriod(anchor, period)
    val range = selectedRange()
    val effective = range.copy(end = minOf(range.end, today))
    val valid = effective.start <= effective.end
    val options = fields.forFormat(format)
    val filter = options.previewFilter()
    // Keep the last complete date range on screen until the next one is ready. A changed
    // ledger, time zone or field visibility invalidates even that display-only fallback.
    var snapshot by remember(entries, zone, filter) { mutableStateOf<BillExportSnapshot?>(null) }
    LaunchedEffect(entries, effective, zone, filter) {
        if (valid && snapshot?.range != effective) snapshot = withContext(Dispatchers.Default) {
            billExportSnapshot(entries, effective, today, zone, filter).also { it.byDay }
        }
    }
    val preview = snapshot.takeIf { valid }
    val active = LocalSubpageActive.current
    val bottom = if (LocalLedgerDockHeight.current == null) 24.dp else 112.dp
    SettingsScaffold(
        topBar = {
            SettingsTopBar("导出账单", onBack) {
                FilledTonalIconButton(
                    onClick = { picker = ExportPicker.FIELDS },
                    enabled = active && !busy,
                    modifier = Modifier.padding(end = 4.dp)
                ) {
                    Icon(Icons.Rounded.Menu, contentDescription = "导出字段", modifier = Modifier.size(22.dp))
                }
                Button(
                    onClick = {
                        val selected = format
                        val requested = fields.forFormat(selected)
                        // Re-read the controls in case a selection changed before the next frame.
                        if (preview != null && preview.canExport(selectedRange(), today, requested)) {
                            val frozen = preview.copy(options = requested)
                            if (selected == BillExportFormat.PDF) pendingPdf = frozen
                            else withPermission { onExport(frozen, selected) }
                        }
                    },
                    enabled = active && !busy && preview?.canExport(range, today, options) == true,
                    modifier = Modifier.padding(end = 12.dp),
                    shape = LedgerControlShape,
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Icon(Icons.Rounded.FileDownload, null, Modifier.size(19.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("导出")
                }
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().elasticVerticalOverscroll(),
            contentPadding = ledgerPagePadding(bottom = bottom) + padding
        ) {
            if (selectionOnly) item {
                Text("仅在上次查询的 ${entries.size} 条记录中筛选",
                    Modifier.padding(start = 8.dp, bottom = 10.dp),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item { ExportFormats(format) { format = it } }
            item {
                SettingsCard(Modifier.padding(top = SettingsGroupGap)) {
                    PeriodSelector(period) { next ->
                        if (next == BillExportPeriod.CUSTOM && period != next) {
                            from = range.start
                            through = minOf(range.end, today)
                        } else if (period == BillExportPeriod.CUSTOM) {
                            anchor = minOf(from, today)
                        }
                        period = next
                    }
                    if (period == BillExportPeriod.CUSTOM) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            DateChoice("开始日期", from, Modifier.weight(1f)) { picker = ExportPicker.START }
                            Text("至", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            DateChoice("结束日期", through, Modifier.weight(1f)) { picker = ExportPicker.END }
                        }
                    } else {
                        PeriodRow(range, today, onChoose = { picker = ExportPicker.PERIOD }) { anchor = it }
                    }
                }
            }
            item {
                Spacer(Modifier.height(SettingsGroupGap))
                when {
                    !valid -> EmptyPreview("开始日期不能晚于结束日期或今天。")
                    preview == null -> Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(24.dp))
                    }
                    else -> Box(Modifier.fillMaxWidth().animateContentSize(tween(200, easing = FastOutSlowInEasing))) {
                        if (options.includeSummary) ExportSummary(preview) else DetailsHeading(preview)
                    }
                }
            }
            if (preview != null) {
                if (preview.transactionCount == 0) item {
                    EmptyPreview(if (preview.noteCount > 0) "这段时间只有备注，请选择含收支的日期。"
                        else "这段时间没有账目，换个日期试试吧。")
                }
                if (options == BillExportOptions.Analysis && preview.entries.isNotEmpty()) {
                    item {
                        SettingsListItem(0, preview.entries.size + 1) {
                            AnalysisColumns("日期", "项目名", "收入", "支出", header = true)
                        }
                    }
                    itemsIndexed(preview.entries, contentType = { _, _ -> "analysis" }) { index, entry ->
                        SettingsListItem(index + 1, preview.entries.size + 1) {
                            val amount = formatMoney(entry.amountCents)
                            AnalysisColumns(
                                preview.dateOf(entry).toString(), entry.title,
                                if (entry.type == EntryType.INCOME) amount else "",
                                if (entry.type == EntryType.EXPENSE) amount else ""
                            )
                        }
                    }
                } else preview.byDay.forEach { (date, rows) ->
                    item(contentType = "day") {
                        Text(
                            (if (preview.range.start.year != preview.range.end.year) "${date.year}年" else "") + date.format(dayFormat),
                            Modifier.padding(start = 8.dp, top = 18.dp, bottom = 8.dp),
                            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    itemsIndexed(rows, contentType = { _, _ -> "entry" }) { index, entry ->
                        SettingsListItem(index, rows.size) { PreviewEntry(entry, preview.zone, options, showSpecificTime) }
                    }
                }
            }
        }
    }

    if (!active) return
    pendingPdf?.let { frozen ->
        PdfStyleSheet(frozen, enabled = !busy, onDismiss = { pendingPdf = null }) { style, analyze ->
            if (!busy && pendingPdf === frozen) {
                pendingPdf = null
                val confirmed = frozen.copy(
                    pdfStyle = style,
                    options = frozen.options.copy(aiAnalysis = analyze && frozen.options.includeSummary)
                )
                withPermission { onExport(confirmed, BillExportFormat.PDF) }
            }
        }
    }
    when (picker) {
        ExportPicker.FIELDS -> ExportFieldsDialog(format, fields, onDismiss = { picker = null }) {
            fields = it
            picker = null
        }
        ExportPicker.PERIOD -> PeriodPicker(entries, range, today, zone, options.includeNotes, onDismiss = { picker = null }) {
            anchor = it
            picker = null
        }
        ExportPicker.START, ExportPicker.END -> {
            val start = picker == ExportPicker.START
            ExportDatePicker(if (start) from else through, today, start, onDismiss = { picker = null }) {
                if (start) from = it else through = it
                picker = null
            }
        }
        null -> Unit
    }
    DataTransferDialogs(dataTransferState, onDismissMessage)
}

@Composable
private fun ExportFormats(format: BillExportFormat, onSelect: (BillExportFormat) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < 0.5f
    val shape = RoundedCornerShape(31.dp)
    val gap = 2.dp
    val formats = BillExportFormat.entries
    val index = animateFloatAsState(
        targetValue = format.ordinal.toFloat(),
        animationSpec = tween(230, easing = FastOutSlowInEasing),
        label = "export_format_position"
    )
    Surface(
        modifier = Modifier.fillMaxWidth().ledgerModuleShadow(shape, strength = 0.2f),
        shape = shape, color = colors.surface
    ) {
        Row(
            Modifier.padding(7.dp).fillMaxWidth().selectableGroup().drawBehind {
                val spacing = gap.roundToPx().toFloat()
                val width = (size.width - spacing * formats.lastIndex).coerceAtLeast(0f) / formats.size
                val position = if (layoutDirection == LayoutDirection.Rtl) formats.lastIndex - index.value else index.value
                drawRoundRect(
                    color = colors.primaryContainer,
                    topLeft = Offset(position * (width + spacing), 0f),
                    size = Size(width, size.height),
                    cornerRadius = CornerRadius(24.dp.toPx())
                )
            },
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            formats.forEach { choice ->
                val (icon, tint) = when (choice) {
                    BillExportFormat.PDF -> Icons.Rounded.PictureAsPdf to if (dark) Color(0xFFFFAB99) else Color(0xFFB34D3C)
                    BillExportFormat.EXCEL -> Icons.Rounded.TableChart to if (dark) Color(0xFF9DD6B6) else Color(0xFF337859)
                    BillExportFormat.CSV -> Icons.Rounded.GridOn to if (dark) Color(0xFFFFCB84) else Color(0xFFA16412)
                    BillExportFormat.MARKDOWN -> Icons.Rounded.Code to if (dark) Color(0xFF9EC6FF) else Color(0xFF456EB0)
                    BillExportFormat.TEXT -> Icons.Rounded.Description to colors.onSurfaceVariant
                }
                val selected = format == choice
                val labelColor by animateColorAsState(
                    if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    animationSpec = tween(150), label = "export_format_label"
                )
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(24.dp))
                        .selectable(selected, role = Role.RadioButton) { onSelect(choice) }
                        .padding(vertical = 11.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(icon, null, Modifier.size(26.dp), tint = tint)
                    Text(choice.label, style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = labelColor)
                }
            }
        }
    }
}

@Composable
private fun ExportFieldsDialog(
    format: BillExportFormat, current: BillExportOptions, onDismiss: () -> Unit, onSave: (BillExportOptions) -> Unit
) {
    var draft by rememberSaveable(stateSaver = exportFieldsSaver) { mutableStateOf(current) }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("导出字段") },
        scrollText = true,
        text = {
            Column(Modifier.fillMaxWidth()) {
                FieldOption("具体时间", draft.includeTime) { draft = draft.copy(includeTime = it) }
                FieldOption("标签与收入来源", draft.includeTags) { draft = draft.copy(includeTags = it) }
                FieldOption("地点与路线", draft.includePlaces) { draft = draft.copy(includePlaces = it) }
                FieldOption("账目备注与每日备注", draft.includeNotes) { draft = draft.copy(includeNotes = it) }
                if (format != BillExportFormat.CSV) {
                    FieldOption("账单汇总", draft.includeSummary) { draft = draft.copy(includeSummary = it) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(draft) }) { Text("完成") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable
private fun FieldOption(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, role = Role.Checkbox, onValueChange = onChange),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Checkbox(checked, onCheckedChange = null, modifier = Modifier.padding(8.dp))
    }
}

@Composable
private fun PeriodSelector(selected: BillExportPeriod, onSelect: (BillExportPeriod) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp).fillMaxWidth().selectableGroup()
        .background(colors.surfaceContainer, LedgerControlShape).padding(4.dp)) {
        BillExportPeriod.entries.forEach { period ->
            val active = period == selected
            val label = when (period) {
                BillExportPeriod.MONTH -> "按月"
                BillExportPeriod.YEAR -> "按年"
                BillExportPeriod.CUSTOM -> "自定义"
            }
            Box(
                Modifier.weight(1f).clip(LedgerControlShape)
                    .background(if (active) colors.surface else Color.Transparent)
                    .selectable(active, role = Role.RadioButton) { onSelect(period) }
                    .heightIn(min = 40.dp), contentAlignment = Alignment.Center
            ) {
                Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    color = if (active) colors.onSurface else colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun PeriodRow(range: BillExportRange, today: LocalDate, onChoose: () -> Unit, onSelect: (LocalDate) -> Unit) {
    val annual = range.period == BillExportPeriod.YEAR
    val unit = if (annual) "一年" else "个月"
    fun move(step: Long) = if (annual) range.start.plusYears(step) else range.start.plusMonths(step)
    Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onSelect(move(-1)) }, enabled = range.start.year > 1 || !annual && range.start.monthValue > 1) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "上$unit")
        }
        Row(Modifier.weight(1f).heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onChoose),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Text(range.label, fontWeight = FontWeight.SemiBold)
            Icon(Icons.Rounded.KeyboardArrowDown, null, Modifier.size(20.dp))
        }
        IconButton(onClick = { onSelect(move(1)) }, enabled = range.end < today) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "下$unit")
        }
    }
}

@Composable
private fun DateChoice(label: String, day: LocalDate, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick).padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(day.format(dateFormat), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PeriodPicker(
    entries: List<LedgerEntry>, range: BillExportRange, today: LocalDate, zone: ZoneId, includeNotes: Boolean,
    onDismiss: () -> Unit, onSelect: (LocalDate) -> Unit
) {
    val periods by produceState<Map<BillExportRange, Int>?>(null, entries, range.period, today, zone, includeNotes) {
        value = withContext(Dispatchers.Default) {
            entries.asSequence().filter { includeNotes || it.type != EntryType.NOTE }
                .map { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }
                .filter { it <= today }.groupingBy { exportPeriod(it, range.period) }.eachCount()
                .toSortedMap(compareByDescending { it.start })
        }
    }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (range.period == BillExportPeriod.YEAR) "选择年份" else "选择月份") },
        text = {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 400.dp)) {
                val choices = periods
                if (choices == null) item { CircularProgressIndicator(Modifier.size(24.dp)) }
                else if (choices.isEmpty()) item { Text("还没有账目。") }
                else items(choices.keys.toList()) { choice ->
                    val selected = range.start == choice.start
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 52.dp).selectable(selected, role = Role.RadioButton) {
                            onSelect(choice.start)
                        }.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(choice.label, Modifier.weight(1f))
                        Text("${choices[choice]} 条", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (selected) Icon(Icons.Rounded.Check, "已选择", Modifier.size(20.dp))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExportDatePicker(
    date: LocalDate, today: LocalDate, start: Boolean, onDismiss: () -> Unit, onSelect: (LocalDate) -> Unit
) {
    // Material date pickers represent calendar days at UTC midnight, independent of the ledger time zone.
    val state = rememberDatePickerState(
        initialSelectedDateMillis = minOf(date, today).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        yearRange = minOf(1900, date.year)..today.year,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcDay(utcTimeMillis) <= today
        }
    )
    val day = state.selectedDateMillis?.let(::utcDay)
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (start) "选择开始日期" else "选择结束日期", Modifier.padding(start = 12.dp)) },
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 14.dp),
        scrollText = true,
        text = {
            DatePicker(state, Modifier.fillMaxWidth().height(370.dp), title = null, headline = null,
                showModeToggle = false, colors = DatePickerDefaults.colors(containerColor = Color.Transparent))
        },
        confirmButton = { TextButton(enabled = day != null && day <= today, onClick = { day?.let(onSelect) }) { Text("确定") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

private fun utcDay(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

@Composable
private fun DetailsHeading(snapshot: BillExportSnapshot) {
    Column(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 10.dp)) {
        SummaryLine {
            Text("明细预览", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(snapshot.range.dateLabel(), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun BillExportRange.dateLabel() = if (start == end) start.format(dateFormat)
    else "${start.format(dateFormat)} – ${end.format(dateFormat)}"

@Composable
private fun AnalysisColumns(date: String, name: String, income: String, expense: String, header: Boolean = false) {
    val textStyle = if (header) MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        else MaterialTheme.typography.bodySmall
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(date, Modifier.weight(1.35f), style = textStyle)
        Text(name, Modifier.weight(1.15f), style = textStyle)
        Text(income, Modifier.weight(1f), style = textStyle, textAlign = TextAlign.End)
        Text(expense, Modifier.weight(1f), style = textStyle, textAlign = TextAlign.End)
    }
}

@Composable
private fun ExportSummary(snapshot: BillExportSnapshot) {
    val colors = MaterialTheme.colorScheme
    val values = listOf(
        "支出" to "¥${formatMoney(snapshot.expenseCents)}",
        "收入" to "¥${formatMoney(snapshot.incomeCents)}",
        "结余" to "¥${formatMoney(snapshot.balanceCents)}"
    )
    val amountStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
    val measure = rememberTextMeasurer()
    val muted = colors.onSecondaryContainer.copy(alpha = 0.75f)
    SettingsCard(color = colors.secondaryContainer) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SummaryLine {
                Text("账单预览", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(end = 8.dp))
                Text(snapshot.range.dateLabel(), style = MaterialTheme.typography.bodySmall, color = muted)
            }
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val width = with(LocalDensity.current) { ((maxWidth - 12.dp) / 3).roundToPx() }
                val fits = values.all { (_, amount) -> measure.measure(amount, amountStyle, softWrap = false).size.width <= width }
                if (fits) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        values.forEach { (label, amount) ->
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(label, style = MaterialTheme.typography.labelMedium, color = muted)
                                Text(amount, style = amountStyle)
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        values.forEach { (label, amount) ->
                            SummaryLine {
                                Text(label, style = MaterialTheme.typography.bodyMedium, color = muted)
                                Text(amount, style = amountStyle)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SummaryLine(content: @Composable FlowRowScope.() -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
private fun EmptyPreview(message: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 12.dp), contentAlignment = Alignment.Center) {
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    }
}

internal fun exportPreviewDetails(
    entry: LedgerEntry, zone: ZoneId, options: BillExportOptions, showSpecificTime: Boolean
): String {
    if (entry.type == EntryType.NOTE) return ""
    return listOfNotNull(
        if (showSpecificTime && options.includeTime) Instant.ofEpochMilli(entry.timestamp).atZone(zone).format(exportClock) else null,
        if (options.includeTags) markerLabelOf(entry) else null,
        if (options.includePlaces) entry.exportLocation() else null
    ).filter(String::isNotBlank).joinToString(" · ")
}

@Composable
private fun PreviewEntry(
    entry: LedgerEntry, zone: ZoneId, options: BillExportOptions, showSpecificTime: Boolean
) {
    val note = entry.type == EntryType.NOTE
    val expense = entry.type == EntryType.EXPENSE
    val colors = MaterialTheme.colorScheme
    val details = remember(entry, options, zone, showSpecificTime) {
        exportPreviewDetails(entry, zone, options, showSpecificTime)
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(11.dp), verticalAlignment = Alignment.CenterVertically) {
        if (options.includeTags) SettingsIconTile { CuteMarkerIcon(cuteMarkerKey(entry), Modifier.size(25.dp)) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(if (note) "每日备注" else entry.title, fontWeight = FontWeight.SemiBold)
            if (details.isNotBlank()) {
                Text(details, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            val text = if (options.includeNotes) entry.exportNote() else ""
            if (text.isNotBlank()) Text(text, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
        if (!note) {
            Text(formatSignedMoney(if (expense) -entry.amountCents else entry.amountCents),
                fontWeight = FontWeight.Bold, color = if (expense) colors.onSurface else colors.secondary)
        }
    }
}
