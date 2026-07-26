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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import icu.freefeng.singleentry.ui.compactDayLabel
import icu.freefeng.singleentry.ui.formatMoney
import icu.freefeng.singleentry.ui.formatSignedMoney
import icu.freefeng.singleentry.ui.GlassAlertDialog
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.ui.monthKey
import icu.freefeng.singleentry.ui.monthTitle
import java.util.Calendar

private enum class ExportKind { PDF, EXCEL, MARKDOWN }
private enum class RangeEnd { START, END }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoftwareDataScreen(
    entries: List<LedgerEntry>,
    dataTransferState: DataTransferState,
    billImportState: BillImportState,
    sharedBillState: SharedBillState,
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
    onShareBill: (String, String, Long, Long) -> Unit,
    onReceiveSharedBill: (String, String) -> Unit,
    onDismissSharedMessage: () -> Unit,
    recycleBinCount: Int,
    onOpenRecycleBin: () -> Unit,
    onClearEntries: () -> Unit,
    onDismissMessage: () -> Unit
) {
    val context = LocalContext.current
    val busy = dataTransferState is DataTransferState.Working ||
        billImportState == BillImportState.Working || sharedBillState is SharedBillState.Working
    var pendingBackupImport by remember { mutableStateOf<Uri?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var pasteText by remember { mutableStateOf("") }
    var exportKind by remember { mutableStateOf<ExportKind?>(null) }
    var showShareDialog by remember { mutableStateOf(false) }
    var showReceiveDialog by remember { mutableStateOf(false) }
    var showImportDatePicker by remember { mutableStateOf(false) }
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
            modifier = Modifier.fillMaxSize().padding(padding).elasticVerticalOverscroll(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 120.dp),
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
                }
            }
            item { SectionTitle("导入与导出") }
            item {
                SettingsCard {
                    DataActionRow(
                        Icons.Rounded.Description,
                        "导入账单",
                        "XLSX · CSV · DOCX · Markdown",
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
                        Icons.Rounded.PictureAsPdf,
                        "导出PDF",
                        null,
                        months.isNotEmpty() && !busy
                    ) { exportKind = ExportKind.PDF }
                    SettingsDivider()
                    DataActionRow(
                        Icons.Rounded.TableChart,
                        "导出Excel",
                        null,
                        months.isNotEmpty() && !busy
                    ) { exportKind = ExportKind.EXCEL }
                    SettingsDivider()
                    DataActionRow(
                        Icons.Rounded.Description,
                        "导出MD",
                        null,
                        months.isNotEmpty() && !busy
                    ) { exportKind = ExportKind.MARKDOWN }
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
                        true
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
                    value = pasteText,
                    onValueChange = { pasteText = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 210.dp, max = 420.dp),
                    placeholder = { Text("例如：\n7月1日\n- 老乡鸡 21.04\n庄同学家教+160") },
                    shape = RoundedCornerShape(16.dp)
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
    exportKind?.let { kind ->
        GlassAlertDialog(
            onDismissRequest = { exportKind = null },
            title = {
                Text(
                    when (kind) {
                        ExportKind.PDF -> "导出哪个月的 PDF？"
                        ExportKind.EXCEL -> "导出哪个月的 Excel？"
                        ExportKind.MARKDOWN -> "导出哪个月的 Markdown？"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    months.forEach { month ->
                        ExportMonthOption(
                            monthLabel = monthTitle(month),
                            count = entries.count { monthKey(it.timestamp) == month },
                            onClick = {
                                exportKind = null
                                withWritePermission {
                                    when (kind) {
                                        ExportKind.PDF -> onExportPdf(month)
                                        ExportKind.EXCEL -> onExportExcel(month)
                                        ExportKind.MARKDOWN -> onExportMarkdown(month)
                                    }
                                }
                            }
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { exportKind = null }) { Text("取消") } },
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            textButtonSpacing = 2.dp
        )
    }
    if (showShareDialog) {
        ShareBillDialog(
            entries = entries,
            onDismiss = { showShareDialog = false },
            onShare = { name, password, start, end ->
                showShareDialog = false
                onShareBill(name, password, start, end)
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
            GlassAlertDialog(
                onDismissRequest = onDismissBillImport,
                title = { Text("识别到 ${preview.entries.size} 笔账目") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (preview.requiresDate) {
                            Text("原文没有明确日期，请先指定这些账目属于哪一天。", color = MaterialTheme.colorScheme.error)
                            TextButton(onClick = { showImportDatePicker = true }) { Text("选择账单日期") }
                        }
                        Text("支出 ¥${formatMoney(expense)} · 收入 ¥${formatMoney(income)} · 结余 ${formatSignedMoney(income - expense)}")
                        preview.entries.take(6).forEach {
                            Text(
                                "${it.title}  ${formatSignedMoney(if (it.type == EntryType.INCOME) it.amountCents else -it.amountCents)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (preview.entries.size > 6) Text("…还有 ${preview.entries.size - 6} 笔")
                        if (preview.ignoredLines > 0) Text("已自动忽略 ${preview.ignoredLines} 行标题或无效信息", style = MaterialTheme.typography.labelSmall)
                    }
                },
                confirmButton = {
                    TextButton(enabled = !preview.requiresDate, onClick = onConfirmBillImport) { Text("确认导入") }
                },
                dismissButton = { TextButton(onClick = onDismissBillImport) { Text("取消") } }
            )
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
        shape = RoundedCornerShape(16.dp),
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

@Composable
private fun ShareBillDialog(
    entries: List<LedgerEntry>,
    onDismiss: () -> Unit,
    onShare: (String, String, Long, Long) -> Unit
) {
    val now = remember { System.currentTimeMillis() }
    var start by rememberSaveable {
        mutableStateOf(Calendar.getInstance().apply { timeInMillis = now; set(Calendar.DAY_OF_MONTH, 1) }.timeInMillis)
    }
    var end by rememberSaveable { mutableStateOf(now) }
    var selecting by remember { mutableStateOf<RangeEnd?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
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
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("账单名称") },
                    placeholder = { Text("例如：七月旅行账单") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it.take(64) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("共享密码（至少 6 位）") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
                Text("名称或密码任意一项错误，对方都无法找到并解密账单。", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(enabled = name.trim().length >= 2 && password.length >= 6 && count > 0, onClick = {
                onShare(name.trim(), password, start, end)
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
                    value = name,
                    onValueChange = { name = it.take(40) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("别人告诉你的账单名称") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it.take(64) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("共享密码") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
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
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(horizontal = 15.dp, vertical = 13.dp),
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
        }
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
