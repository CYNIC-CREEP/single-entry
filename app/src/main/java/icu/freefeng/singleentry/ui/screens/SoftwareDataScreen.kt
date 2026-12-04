package icu.freefeng.singleentry.ui.screens

import android.Manifest
import android.content.ClipboardManager
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import icu.freefeng.singleentry.ui.LedgerControlShape
import icu.freefeng.singleentry.ui.SettingsScaffold as Scaffold
import icu.freefeng.singleentry.ui.plus
import icu.freefeng.singleentry.ui.ledgerPagePadding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import icu.freefeng.singleentry.BillImportState
import icu.freefeng.singleentry.DataTransferState
import icu.freefeng.singleentry.SharedBillState
import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.ExportedDocument
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.SharedBillManager
import icu.freefeng.singleentry.data.SharedBillRecord
import icu.freefeng.singleentry.ui.compactDayLabel
import icu.freefeng.singleentry.ui.formatMoney
import icu.freefeng.singleentry.ui.formatSignedMoney
import icu.freefeng.singleentry.ui.GlassAlertDialog
import icu.freefeng.singleentry.ui.LocalSubpageActive
import icu.freefeng.singleentry.ui.SubpageBackHandler
import icu.freefeng.singleentry.ui.SubpageTransitionHost
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.ui.subpageOrigin
import icu.freefeng.singleentry.ui.monthKey
import icu.freefeng.singleentry.ui.monthTitle
import icu.freefeng.singleentry.ui.glassDialogFieldColors
import icu.freefeng.singleentry.ui.ledgerModuleShadow
import java.util.Calendar

private enum class ExportKind { PDF, EXCEL, MARKDOWN, TEXT }
private enum class RangeEnd { START, END }
private enum class SoftwareDataPage { HOME, EXPORT, SHARES }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoftwareDataScreen(
    entries: List<LedgerEntry>,
    dataTransferState: DataTransferState,
    billImportState: BillImportState,
    sharedBillState: SharedBillState,
    sharedBillRecords: List<SharedBillRecord>,
    onBack: () -> Unit,
    onBackup: () -> Unit,
    onImportBackup: (Uri) -> Unit,
    onPrepareBillFile: (Uri) -> Unit,
    onPrepareBillText: (String) -> Unit,
    onSetBillImportDate: (Long) -> Unit,
    onConfirmBillImport: () -> Unit,
    onDismissBillImport: () -> Unit,
    onExportPdf: (String) -> Unit,
    onExportExcel: (String) -> Unit,
    onExportMarkdown: (String) -> Unit,
    onExportText: (String) -> Unit,
    onShareBill: (String, String, Long, Long, Int) -> Unit,
    onUpdateSharedBill: (SharedBillRecord, String, Long, Long) -> Unit,
    onExtendSharedBill: (SharedBillRecord, String, Int) -> Unit,
    onDeleteSharedBill: (SharedBillRecord, String) -> Unit,
    onReceiveSharedBill: (String, String) -> Unit,
    onDismissSharedMessage: () -> Unit,
    recycleBinCount: Int,
    onOpenRecycleBin: () -> Unit,
    onClearEntries: () -> Unit,
    onDismissMessage: () -> Unit,
    recycleBinOrigin: Modifier = Modifier
) {
    val context = LocalContext.current
    val busy = dataTransferState is DataTransferState.Working ||
        billImportState == BillImportState.Working || sharedBillState is SharedBillState.Working
    var pendingBackupImport by remember { mutableStateOf<Uri?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var pasteText by remember { mutableStateOf("") }
    var selectedPage by rememberSaveable { mutableStateOf(SoftwareDataPage.HOME) }
    var showShareDialog by remember { mutableStateOf(false) }
    var showReceiveDialog by remember { mutableStateOf(false) }
    var showImportDatePicker by remember { mutableStateOf(false) }
    var showPreviousYearConfirm by remember { mutableStateOf(false) }
    var permissionDenied by remember { mutableStateOf(false) }
    var pendingLegacyAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val backupImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingBackupImport = uri
    }
    val billFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onPrepareBillFile(uri)
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pendingLegacyAction?.invoke() else permissionDenied = true
        pendingLegacyAction = null
    }
    fun withWritePermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        ) action() else {
            pendingLegacyAction = action
            permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }
    val months = entries.map { monthKey(it.timestamp) }.distinct().sortedDescending()

    SubpageBackHandler(enabled = selectedPage != SoftwareDataPage.HOME) { selectedPage = SoftwareDataPage.HOME }
    SubpageTransitionHost(
        route = selectedPage,
        parentOf = { if (it == SoftwareDataPage.HOME) null else SoftwareDataPage.HOME }
    ) { page ->
    if (page == SoftwareDataPage.SHARES) {
        SharedBillManagementScreen(
            entries = entries,
            records = sharedBillRecords,
            busy = busy,
            state = sharedBillState,
            onBack = { selectedPage = SoftwareDataPage.HOME },
            onUpdateRange = onUpdateSharedBill,
            onExtend = onExtendSharedBill,
            onDelete = onDeleteSharedBill,
            onDismissState = onDismissSharedMessage
        )
        return@SubpageTransitionHost
    }
    if (page == SoftwareDataPage.EXPORT) {
        ExportBillScreen(
            entries = entries,
            busy = busy,
            dataTransferState = dataTransferState,
            onBack = { selectedPage = SoftwareDataPage.HOME },
            onDismissMessage = onDismissMessage,
            onExport = { kind, period ->
                withWritePermission {
                    when (kind) {
                        ExportKind.PDF -> onExportPdf(period)
                        ExportKind.EXCEL -> onExportExcel(period)
                        ExportKind.MARKDOWN -> onExportMarkdown(period)
                        ExportKind.TEXT -> onExportText(period)
                    }
                }
            }
        )
        return@SubpageTransitionHost
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("软件数据", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回") } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().elasticVerticalOverscroll(),
            contentPadding = ledgerPagePadding(bottom = 120.dp) + padding,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { SectionTitle("共享账单") }
            item {
                SettingsCard {
                    DataActionRow(
                        Icons.Rounded.Share,
                        "创建共享账单",
                        null,
                        !busy
                    ) { showShareDialog = true }
                    SettingsDivider()
                    DataActionRow(
                        Icons.Rounded.CloudDownload,
                        "接收共享账单",
                        null,
                        !busy
                    ) { showReceiveDialog = true }
                    SettingsDivider()
                    DataActionRow(
                        Icons.Rounded.EditCalendar,
                        "账单管理",
                        null,
                        !busy,
                        modifier = Modifier.subpageOrigin(SoftwareDataPage.SHARES, MaterialTheme.colorScheme.surface)
                    ) { selectedPage = SoftwareDataPage.SHARES }
                }
            }
            item { SectionTitle("导入与导出") }
            item {
                SettingsCard {
                    DataActionRow(
                        Icons.Rounded.Description,
                        "导入账单",
                        "XLSX · CSV · DOCX · TXT · Markdown",
                        !busy
                    ) {
                        billFileLauncher.launch(
                            arrayOf(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                "text/csv", "text/tab-separated-values", "text/plain", "text/markdown"
                            )
                        )
                    }
                    SettingsDivider()
                    DataActionRow(
                        Icons.Rounded.ContentPaste,
                        "粘贴导入",
                        null,
                        !busy
                    ) {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        pasteText = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                        showPasteDialog = true
                    }
                    SettingsDivider()
                    DataActionRow(
                        Icons.Rounded.FileDownload,
                        "导出账单",
                        null,
                        months.isNotEmpty() && !busy,
                        modifier = Modifier.subpageOrigin(SoftwareDataPage.EXPORT, MaterialTheme.colorScheme.surface)
                    ) { selectedPage = SoftwareDataPage.EXPORT }
                }
            }
            item { SectionTitle("迁移与备份") }
            item {
                SettingsCard {
                    DataActionRow(Icons.Rounded.FileDownload, "备份到本地", null, !busy) {
                        withWritePermission(onBackup)
                    }
                    SettingsDivider()
                    DataActionRow(Icons.Rounded.UploadFile, "恢复本地数据", null, !busy) {
                        backupImportLauncher.launch(arrayOf("application/json", "text/json", "text/plain"))
                    }
                }
            }
            item { SectionTitle("安全与恢复") }
            item {
                SettingsCard {
                    DataActionRow(
                        Icons.Rounded.RestoreFromTrash,
                        "回收站",
                        "$recycleBinCount 条 · 保留 24 小时",
                        true,
                        modifier = recycleBinOrigin
                    ) { onOpenRecycleBin() }
                }
            }
            item { SectionTitle("危险操作") }
            item {
                SettingsCard {
                    DataActionRow(
                        Icons.Rounded.DeleteForever,
                        "清空记账记录",
                        if (entries.isEmpty()) "暂无记录" else "${entries.size} 条记录",
                        entries.isNotEmpty(),
                        danger = true
                    ) { showClearConfirm = true }
                }
            }
        }
    }

    if (!LocalSubpageActive.current) return@SubpageTransitionHost
    pendingBackupImport?.let { uri ->
        GlassAlertDialog(
            onDismissRequest = { pendingBackupImport = null },
            title = { Text("恢复并替换当前数据？") },
            text = { Text("当前账目、地点和个性化设置会被备份内容替换。") },
            confirmButton = { TextButton(onClick = { onImportBackup(uri); pendingBackupImport = null }) { Text("开始恢复") } },
            dismissButton = { TextButton(onClick = { pendingBackupImport = null }) { Text("取消") } }
        )
    }
    if (showPasteDialog) {
        GlassAlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { Text("粘贴账单文字") },
            text = {
                OutlinedTextField(
                    colors = glassDialogFieldColors(),
                    value = pasteText,
                    onValueChange = { pasteText = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 210.dp, max = 420.dp),
                    placeholder = { Text("例如：\n7月1日\n老乡鸡 21.04\n家教 +160") },
                    shape = MaterialTheme.shapes.medium
                )
            },
            confirmButton = {
                TextButton(enabled = pasteText.isNotBlank(), onClick = { onPrepareBillText(pasteText); showPasteDialog = false }) {
                    Text("智能识别")
                }
            },
            dismissButton = { TextButton(onClick = { showPasteDialog = false }) { Text("取消") } }
        )
    }
    if (showShareDialog) {
        ShareBillDialog(
            entries = entries,
            onDismiss = { showShareDialog = false },
            onShare = { name, password, start, end, days ->
                showShareDialog = false
                onShareBill(name, password, start, end, days)
            }
        )
    }
    if (showReceiveDialog) {
        ReceiveSharedBillDialog(
            onDismiss = { showReceiveDialog = false },
            onReceive = { name, password ->
                showReceiveDialog = false
                onReceiveSharedBill(name, password)
            }
        )
    }
    if (showClearConfirm) {
        GlassAlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("清空所有记账记录？") },
            text = { Text("常去地点和设置会保留；账目会进入回收站并保留 24 小时。") },
            confirmButton = {
                TextButton(onClick = { onClearEntries(); showClearConfirm = false }) {
                    Text("确认清空", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("取消") } }
        )
    }
    if (permissionDenied) {
        DataMessageDialog("无法写入 Download", "请允许存储权限后重试。此权限只用于 Android 8 和 9 的公共文件。", onDismiss = {
            permissionDenied = false
        })
    }
    when (billImportState) {
        is BillImportState.Preview -> {
            val preview = billImportState.data
            val expense = preview.entries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents }
            val income = preview.entries.filter { it.type == EntryType.INCOME }.sumOf { it.amountCents }
            if (showPreviousYearConfirm && preview.inferredPreviousYearDates.isNotEmpty()) {
                GlassAlertDialog(
                    onDismissRequest = { showPreviousYearConfirm = false },
                    title = { Text("确认按上一年导入？") },
                    text = {
                        Text(
                            buildString {
                                append("检测到下列日期在今年尚未到达，将按上一年的日期导入：\n\n")
                                append(preview.inferredPreviousYearDates.joinToString("\n") { "• ${it.year}年${it.monthValue}月${it.dayOfMonth}日" })
                            }
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            showPreviousYearConfirm = false
                            onConfirmBillImport()
                        }) { Text("按上一年导入") }
                    },
                    dismissButton = { TextButton(onClick = { showPreviousYearConfirm = false }) { Text("返回检查") } }
                )
            } else {
                GlassAlertDialog(
                    onDismissRequest = {
                        showPreviousYearConfirm = false
                        onDismissBillImport()
                    },
                    title = { Text("识别到 ${preview.entries.size} 笔账目") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (preview.requiresDate) {
                                Text("原文没有明确日期，请先指定这些账目属于哪一天。", color = MaterialTheme.colorScheme.error)
                                TextButton(onClick = { showImportDatePicker = true }) { Text("选择账单日期") }
                            }
                            Text("支出 ¥${formatMoney(expense)} · 收入 ¥${formatMoney(income)} · 结余 ${formatSignedMoney(income - expense)}")
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 265.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                preview.entries
                                    .sortedBy { it.timestamp }
                                    .groupBy { fullDateLabel(it.timestamp) }
                                    .forEach { (date, dayEntries) ->
                                        Text(
                                            date,
                                            modifier = Modifier.padding(top = 3.dp),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        dayEntries.forEach { entry ->
                                            Text(
                                                "${entry.title}  ${formatSignedMoney(if (entry.type == EntryType.INCOME) entry.amountCents else -entry.amountCents)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                            }
                            if (preview.ignoredLines > 0) {
                                Text("已自动忽略 ${preview.ignoredLines} 行标题或无效信息", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            enabled = !preview.requiresDate,
                            onClick = {
                                if (preview.inferredPreviousYearDates.isNotEmpty()) {
                                    showPreviousYearConfirm = true
                                } else {
                                    onConfirmBillImport()
                                }
                            }
                        ) { Text("确认导入") }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            showPreviousYearConfirm = false
                            onDismissBillImport()
                        }) { Text("取消") }
                    }
                )
            }
        }
        is BillImportState.Error -> DataMessageDialog("识别失败", billImportState.message, onDismissBillImport)
        BillImportState.Working -> WorkingDialog("正在智能识别…")
        BillImportState.Idle -> Unit
    }
    if (showImportDatePicker) {
        RoundedDatePickerDialog(
            selectedDay = System.currentTimeMillis(),
            onDismiss = { showImportDatePicker = false },
            onSelected = { onSetBillImportDate(it); showImportDatePicker = false }
        )
    }
    when (sharedBillState) {
        is SharedBillState.Working -> WorkingDialog(sharedBillState.message)
        is SharedBillState.Success -> DataMessageDialog("完成", sharedBillState.message, onDismissSharedMessage)
        is SharedBillState.Error -> DataMessageDialog("共享账单失败", sharedBillState.message, onDismissSharedMessage)
        SharedBillState.Idle -> Unit
    }
    when (dataTransferState) {
        is DataTransferState.Working -> WorkingDialog(dataTransferState.message)
        is DataTransferState.Success -> DataMessageDialog(
            title = dataTransferState.title,
            message = dataTransferState.message,
            onDismiss = onDismissMessage,
            actionLabel = dataTransferState.document?.let { "分享" },
            onAction = dataTransferState.document?.let { document ->
                { shareDocument(context, document) }
            }
        )
        is DataTransferState.Error -> DataMessageDialog("操作失败", dataTransferState.message, onDismissMessage)
        DataTransferState.Idle -> Unit
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExportBillScreen(
    entries: List<LedgerEntry>,
    busy: Boolean,
    dataTransferState: DataTransferState,
    onBack: () -> Unit,
    onDismissMessage: () -> Unit,
    onExport: (ExportKind, String) -> Unit
) {
    val context = LocalContext.current
    var selectedKind by remember { mutableStateOf<ExportKind?>(null) }
    val months = remember(entries) { entries.map { monthKey(it.timestamp) }.distinct().sortedDescending() }
    val years = remember(months) { months.map { it.substringBefore('-') }.distinct().sortedDescending() }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("导出账单", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().elasticVerticalOverscroll(),
            contentPadding = ledgerPagePadding(bottom = 80.dp) + padding,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SettingsCard {
                    DataActionRow(Icons.Rounded.PictureAsPdf, "PDF 报告", null, !busy) {
                        selectedKind = ExportKind.PDF
                    }
                    SettingsDivider()
                    DataActionRow(Icons.Rounded.TableChart, "Excel 表格", null, !busy) {
                        selectedKind = ExportKind.EXCEL
                    }
                    SettingsDivider()
                    DataActionRow(Icons.Rounded.Description, "TXT 文本", null, !busy) {
                        selectedKind = ExportKind.TEXT
                    }
                    SettingsDivider()
                    DataActionRow(Icons.Rounded.Description, "Markdown", null, !busy) {
                        selectedKind = ExportKind.MARKDOWN
                    }
                }
            }
        }
    }

    selectedKind?.let { kind ->
        val options = if (kind == ExportKind.PDF) {
            buildList {
                years.forEach { year ->
                    add(Triple(year, "${year}年度", entries.count { monthKey(it.timestamp).startsWith(year) }))
                    months.filter { it.startsWith("$year-") }.forEach { month ->
                        add(Triple(month, monthTitle(month), entries.count { monthKey(it.timestamp) == month }))
                    }
                }
            }
        } else {
            months.map { month -> Triple(month, monthTitle(month), entries.count { monthKey(it.timestamp) == month }) }
        }
        GlassAlertDialog(
            onDismissRequest = { selectedKind = null },
            title = {
                Text(
                    when (kind) {
                        ExportKind.PDF -> "选择 PDF 账单范围"
                        ExportKind.EXCEL -> "选择 Excel 账单月份"
                        ExportKind.MARKDOWN -> "选择 Markdown 账单月份"
                        ExportKind.TEXT -> "选择 TXT 账单月份"
                    }
                )
            },
            text = {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(options, key = { it.first }) { (period, label, count) ->
                        ExportMonthOption(
                            monthLabel = label,
                            count = count,
                            onClick = {
                                selectedKind = null
                                onExport(kind, period)
                            }
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { selectedKind = null }) { Text("取消") } },
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            sectionSpacing = 2.dp
        )
    }
    when (dataTransferState) {
        is DataTransferState.Working -> WorkingDialog(dataTransferState.message)
        is DataTransferState.Success -> DataMessageDialog(
            title = dataTransferState.title,
            message = dataTransferState.message,
            onDismiss = onDismissMessage,
            actionLabel = dataTransferState.document?.let { "分享" },
            onAction = dataTransferState.document?.let { document ->
                { shareDocument(context, document) }
            }
        )
        is DataTransferState.Error -> DataMessageDialog("操作失败", dataTransferState.message, onDismissMessage)
        DataTransferState.Idle -> Unit
    }
}

private fun fullDateLabel(timestamp: Long): String = Calendar.getInstance().run {
    timeInMillis = timestamp
    "${get(Calendar.YEAR)}年${get(Calendar.MONTH) + 1}月${get(Calendar.DAY_OF_MONTH)}日"
}

@Composable
private fun ExportMonthOption(
    monthLabel: String,
    count: Int,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val containerColor by animateColorAsState(
        targetValue = if (pressed) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f)
        },
        label = "export_month_press"
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = LedgerControlShape,
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(monthLabel, fontWeight = FontWeight.SemiBold)
            Text("$count 条", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.76f))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SharedBillManagementScreen(
    entries: List<LedgerEntry>,
    records: List<SharedBillRecord>,
    busy: Boolean,
    state: SharedBillState,
    onBack: () -> Unit,
    onUpdateRange: (SharedBillRecord, String, Long, Long) -> Unit,
    onExtend: (SharedBillRecord, String, Int) -> Unit,
    onDelete: (SharedBillRecord, String) -> Unit,
    onDismissState: () -> Unit
) {
    var rangeRecord by remember { mutableStateOf<SharedBillRecord?>(null) }
    var extendRecord by remember { mutableStateOf<SharedBillRecord?>(null) }
    var deleteRecord by remember { mutableStateOf<SharedBillRecord?>(null) }
    val cardShape = MaterialTheme.shapes.large
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("账单管理", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().elasticVerticalOverscroll(),
            contentPadding = ledgerPagePadding(top = 12.dp, bottom = 12.dp) + padding,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (records.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().ledgerModuleShadow(cardShape),
                        shape = cardShape,
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Text("还没有在本机创建过共享账单", modifier = Modifier.padding(22.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            items(records, key = SharedBillRecord::id) { record ->
                val expired = record.expiresAt in 1..System.currentTimeMillis()
                Surface(
                    modifier = Modifier.fillMaxWidth().ledgerModuleShadow(cardShape),
                    shape = cardShape,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(Modifier.padding(horizontal = 15.dp, vertical = 13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(record.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (expired) "已失效" else "${daysRemaining(record.expiresAt)} 天后失效",
                                color = if (expired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        Text(
                            "${fullDayLabel(record.rangeStart)} 至 ${fullDayLabel(record.rangeEnd)} · ${record.entryCount} 条",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(enabled = !busy, onClick = { rangeRecord = record }) { Text("修改范围") }
                            TextButton(enabled = !busy, onClick = { extendRecord = record }) { Text("延长时间") }
                            TextButton(enabled = !busy, onClick = { deleteRecord = record }) {
                                Text("删除", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    rangeRecord?.let { record ->
        SharedBillRangeDialog(
            entries = entries,
            record = record,
            onDismiss = { rangeRecord = null },
            onConfirm = { password, start, end ->
                rangeRecord = null
                onUpdateRange(record, password, start, end)
            }
        )
    }
    extendRecord?.let { record ->
        SharedBillExtendDialog(
            record = record,
            onDismiss = { extendRecord = null },
            onConfirm = { password, days ->
                extendRecord = null
                onExtend(record, password, days)
            }
        )
    }
    deleteRecord?.let { record ->
        SharedBillDeleteDialog(
            record = record,
            onDismiss = { deleteRecord = null },
            onConfirm = { password ->
                deleteRecord = null
                onDelete(record, password)
            }
        )
    }
    when (state) {
        is SharedBillState.Working -> WorkingDialog(state.message)
        is SharedBillState.Success -> DataMessageDialog("完成", state.message, onDismissState)
        is SharedBillState.Error -> DataMessageDialog("共享账单失败", state.message, onDismissState)
        SharedBillState.Idle -> Unit
    }
}

@Composable
private fun SharedBillRangeDialog(
    entries: List<LedgerEntry>,
    record: SharedBillRecord,
    onDismiss: () -> Unit,
    onConfirm: (String, Long, Long) -> Unit
) {
    var start by rememberSaveable(record.id) { mutableStateOf(record.rangeStart) }
    var end by rememberSaveable(record.id) { mutableStateOf(record.rangeEnd) }
    var password by rememberSaveable(record.id) { mutableStateOf("") }
    var selecting by remember { mutableStateOf<RangeEnd?>(null) }
    val lower = minOf(start, end)
    val upper = maxOf(start, end) + SharedBillManager.DAY_MILLIS - 1
    val count = entries.count { it.timestamp in lower..upper }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("修改共享账单范围") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(record.name, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { selecting = RangeEnd.START }, modifier = Modifier.weight(1f)) { Text("从 ${compactDayLabel(start)}") }
                    TextButton(onClick = { selecting = RangeEnd.END }, modifier = Modifier.weight(1f)) { Text("到 ${compactDayLabel(end)}") }
                }
                Text("新范围内共有 $count 条记录", style = MaterialTheme.typography.bodySmall)
                SharedBillPasswordField(password) { password = it }
            }
        },
        confirmButton = { TextButton(enabled = count > 0 && password.length >= 6, onClick = { onConfirm(password, start, end) }) { Text("更新") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
    selecting?.let { target ->
        RoundedDatePickerDialog(
            selectedDay = if (target == RangeEnd.START) start else end,
            onDismiss = { selecting = null },
            onSelected = { if (target == RangeEnd.START) start = it else end = it; selecting = null }
        )
    }
}

@Composable
private fun SharedBillExtendDialog(
    record: SharedBillRecord,
    onDismiss: () -> Unit,
    onConfirm: (String, Int) -> Unit
) {
    var password by rememberSaveable(record.id) { mutableStateOf("") }
    var days by rememberSaveable(record.id) { mutableStateOf(30) }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("延长共享时间") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("“${record.name}”当前失效时间：${fullDayLabel(record.expiresAt)}")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(7, 30, 90).forEach { option ->
                        Surface(
                            modifier = Modifier.weight(1f).clickable { days = option },
                            shape = LedgerControlShape,
                            color = if (days == option) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ) { Text("+$option 天", modifier = Modifier.padding(vertical = 8.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
                    }
                }
                SharedBillPasswordField(password) { password = it }
            }
        },
        confirmButton = { TextButton(enabled = password.length >= 6, onClick = { onConfirm(password, days) }) { Text("确认延期") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable
private fun SharedBillDeleteDialog(
    record: SharedBillRecord,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var password by rememberSaveable(record.id) { mutableStateOf("") }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("删除共享账单？") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("删除“${record.name}”后，对方将无法再接收这份共享账单。")
                SharedBillPasswordField(password) { password = it }
            }
        },
        confirmButton = { TextButton(enabled = password.length >= 6, onClick = { onConfirm(password) }) { Text("确认删除", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable
private fun SharedBillPasswordField(value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        colors = glassDialogFieldColors(),
        value = value,
        onValueChange = { onValueChange(it.take(64)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("共享密码") },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        shape = LedgerControlShape
    )
}

private fun fullDayLabel(timestamp: Long): String = java.text.SimpleDateFormat("yyyy年M月d日", java.util.Locale.CHINA)
    .format(java.util.Date(timestamp))

private fun daysRemaining(expiresAt: Long): Long = ((expiresAt - System.currentTimeMillis()) / SharedBillManager.DAY_MILLIS)
    .coerceAtLeast(0) + 1

@Composable
private fun ShareBillDialog(
    entries: List<LedgerEntry>,
    onDismiss: () -> Unit,
    onShare: (String, String, Long, Long, Int) -> Unit
) {
    val now = remember { System.currentTimeMillis() }
    var start by rememberSaveable {
        mutableStateOf(Calendar.getInstance().apply { timeInMillis = now; set(Calendar.DAY_OF_MONTH, 1) }.timeInMillis)
    }
    var end by rememberSaveable { mutableStateOf(now) }
    var selecting by remember { mutableStateOf<RangeEnd?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var shareDays by rememberSaveable { mutableStateOf(SharedBillManager.DEFAULT_SHARE_DAYS) }
    val lower = Calendar.getInstance().apply {
        timeInMillis = minOf(start, end); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val upper = Calendar.getInstance().apply {
        timeInMillis = maxOf(start, end); set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59)
    }.timeInMillis
    val count = entries.count { it.timestamp in lower..upper }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("创建共享账单") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("选择账单范围", fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { selecting = RangeEnd.START }, modifier = Modifier.weight(1f)) { Text("从 ${compactDayLabel(start)}") }
                    TextButton(onClick = { selecting = RangeEnd.END }, modifier = Modifier.weight(1f)) { Text("到 ${compactDayLabel(end)}") }
                }
                Text("范围内共有 $count 条记录（包含每日备注）", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("共享有效期", fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(7, 30, 90).forEach { days ->
                        Surface(
                            modifier = Modifier.weight(1f).clickable { shareDays = days },
                            shape = LedgerControlShape,
                            color = if (shareDays == days) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text("$days 天", modifier = Modifier.padding(vertical = 8.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                    }
                }
                OutlinedTextField(
                    colors = glassDialogFieldColors(),
                    value = name,
                    onValueChange = { name = it.take(40) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("账单名称") },
                    placeholder = { Text("例如：七月旅行账单") },
                    singleLine = true,
                    shape = LedgerControlShape
                )
                OutlinedTextField(
                    colors = glassDialogFieldColors(),
                    value = password,
                    onValueChange = { password = it.take(64) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("共享密码（至少 6 位）") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = LedgerControlShape
                )
                Text("名称或密码任意一项错误，对方都无法找到并解密账单。", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(enabled = name.trim().length >= 2 && password.length >= 6 && count > 0, onClick = {
                onShare(name.trim(), password, start, end, shareDays)
            }) { Text("加密并共享") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
    selecting?.let { target ->
        RoundedDatePickerDialog(
            selectedDay = if (target == RangeEnd.START) start else end,
            onDismiss = { selecting = null },
            onSelected = { if (target == RangeEnd.START) start = it else end = it; selecting = null }
        )
    }
}

@Composable
private fun ReceiveSharedBillDialog(onDismiss: () -> Unit, onReceive: (String, String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("接收共享账单") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    colors = glassDialogFieldColors(),
                    value = name,
                    onValueChange = { name = it.take(40) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("别人告诉你的账单名称") },
                    singleLine = true,
                    shape = LedgerControlShape
                )
                OutlinedTextField(
                    colors = glassDialogFieldColors(),
                    value = password,
                    onValueChange = { password = it.take(64) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("共享密码") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = LedgerControlShape
                )
                Text("验证成功后，账目会追加到当前小账本。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            TextButton(enabled = name.trim().length >= 2 && password.length >= 6, onClick = { onReceive(name.trim(), password) }) {
                Text("验证并接收")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable
private fun WorkingDialog(message: String) {
    GlassAlertDialog(
        onDismissRequest = {},
        title = { Text(message) },
        text = { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { CircularProgressIndicator() } },
        confirmButton = {}
    )
}

@Composable
private fun DataActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String?,
    enabled: Boolean,
    danger: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(horizontal = 15.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIcon(icon, danger)
        Column(Modifier.weight(1f).padding(horizontal = 11.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun DataMessageDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            if (actionLabel != null && onAction != null) {
                TextButton(onClick = onAction) { Text(actionLabel) }
            } else {
                TextButton(onClick = onDismiss) { Text("知道了") }
            }
        },
        dismissButton = {
            if (actionLabel != null) TextButton(onClick = onDismiss) { Text("完成") }
        },
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        sectionSpacing = 16.dp
    )
}

private fun shareDocument(context: Context, document: ExportedDocument) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = document.mimeType
        putExtra(Intent.EXTRA_STREAM, document.uri)
        clipData = ClipData.newUri(context.contentResolver, "single entry 账单", document.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "分享账单"))
}
