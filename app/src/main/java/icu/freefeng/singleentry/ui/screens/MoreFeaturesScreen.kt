package icu.freefeng.singleentry.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.PinDrop
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import icu.freefeng.singleentry.ui.SettingsScaffold as Scaffold
import icu.freefeng.singleentry.ui.plus
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import icu.freefeng.singleentry.MoreFeatureAction
import icu.freefeng.singleentry.MoreFeatureState
import icu.freefeng.singleentry.ui.GlassAlertDialog
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.DailyReminderManager
import icu.freefeng.singleentry.data.LedgerEntry
import kotlinx.coroutines.withTimeoutOrNull

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreFeaturesScreen(
    entries: List<LedgerEntry>,
    preferences: AppPreferences,
    onPreferencesChanged: (AppPreferences) -> Unit,
    onNavigateLedgerDay: (Long) -> Unit,
    state: MoreFeatureState,
    onBack: () -> Unit,
    onPreview: (MoreFeatureAction) -> Unit,
    onDismissPreviewItem: (String) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onDismissState: () -> Unit
) {
    val context = LocalContext.current
    var showTagManagement by rememberSaveable { mutableStateOf(false) }
    var showReminderSettings by rememberSaveable { mutableStateOf(false) }
    var showAssistantSettings by rememberSaveable { mutableStateOf(false) }
    var exactAlarmsAvailable by remember { mutableStateOf(DailyReminderManager.canScheduleExact(context)) }
    val exactAlarmPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        exactAlarmsAvailable = DailyReminderManager.canScheduleExact(context)
        DailyReminderManager.sync(context, preferences)
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted && preferences.dailyReminderEnabled) {
            onPreferencesChanged(preferences.copy(dailyReminderEnabled = false))
        }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state) {
        val uploadMessage = when (state) {
            is MoreFeatureState.Success -> state.message.takeIf {
                state.action == MoreFeatureAction.UPLOAD_LOGS
            }
            is MoreFeatureState.Error -> state.message.takeIf {
                state.action == MoreFeatureAction.UPLOAD_LOGS
            }
            else -> null
        }
        if (uploadMessage != null) {
            withTimeoutOrNull(2_000L) {
                snackbarHostState.showSnackbar(
                    message = uploadMessage,
                    duration = SnackbarDuration.Indefinite
                )
            }
            onDismissState()
        }
    }
    AnimatedContent(
        targetState = when {
            showTagManagement -> 1
            showReminderSettings -> 2
            showAssistantSettings -> 3
            else -> 0
        },
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            if (targetState == 0) {
                (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith
                    (slideOutHorizontally { it / 5 } + fadeOut())
            } else {
                (slideInHorizontally { it / 4 } + fadeIn()) togetherWith
                    (slideOutHorizontally { -it / 5 } + fadeOut())
            }
        },
        label = "more_features_tag_management_transition"
    ) { page ->
        if (page == 1) {
            TagManagementFlow(
                entries = entries,
                preferences = preferences,
                onPreferencesChanged = onPreferencesChanged,
                onNavigateLedgerDay = onNavigateLedgerDay,
                onClose = { showTagManagement = false }
            )
        } else if (page == 2) {
            DailyReminderSettingsScreen(
                preferences = preferences,
                exactAlarmsAvailable = exactAlarmsAvailable,
                onRequestExactAlarms = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val packageUri = Uri.parse("package:${context.packageName}")
                        val exactAlarmIntent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri)
                        val settingsIntent = exactAlarmIntent.takeIf {
                            it.resolveActivity(context.packageManager) != null
                        } ?: Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
                        exactAlarmPermissionLauncher.launch(settingsIntent)
                    }
                },
                onPreferencesChanged = { value ->
                    onPreferencesChanged(value)
                    if (value.dailyReminderEnabled && Build.VERSION.SDK_INT >= 33) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                onBack = { showReminderSettings = false }
            )
        } else if (page == 3) {
            AssistantSettingsScreen { showAssistantSettings = false }
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = {
                    LedgerSnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = 104.dp)
                    )
                },
                topBar = {
                    TopAppBar(
                        title = { Text("更多功能", fontWeight = FontWeight.Bold) },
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
                    contentPadding = PaddingValues(start = 18.dp, top = 8.dp, end = 18.dp, bottom = 120.dp) + padding,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SettingsCard {
                            SettingsRow(Icons.Rounded.AutoAwesome, "智能助手", "模型连接与本机配置") {
                                showAssistantSettings = true
                            }
                        }
                    }
                    item {
                        SettingsCard {
                            SettingsRow(Icons.Rounded.Notifications, "记账提醒", "每天在设定时间提醒记账") {
                                showReminderSettings = true
                            }
                        }
                    }
                    item { SectionTitle("标签与地点") }
                    item {
                        SettingsCard {
                            SettingsRow(Icons.Rounded.Label, "标签管理", "") {
                                showTagManagement = true
                            }
                            SettingsDivider()
                            SettingsRow(Icons.Rounded.AutoFixHigh, "一键识别标签", "") {
                                onPreview(MoreFeatureAction.RECOGNIZE_TAGS)
                            }
                            SettingsDivider()
                            SettingsRow(Icons.Rounded.PinDrop, "一键识别店铺", "") {
                                onPreview(MoreFeatureAction.RECOGNIZE_PLACES)
                            }
                            SettingsDivider()
                            SettingsRow(Icons.Rounded.SyncAlt, "同步标签", "") {
                                onPreview(MoreFeatureAction.SYNC_TAGS)
                            }
                            SettingsDivider()
                            SettingsRow(Icons.Rounded.CloudUpload, "同步常去地点到云端", "") {
                                onPreview(MoreFeatureAction.SYNC_PLACES)
                            }
                            SettingsDivider()
                            SettingsRow(Icons.Rounded.CloudUpload, "上传日志", "") {
                                onPreview(MoreFeatureAction.UPLOAD_LOGS)
                            }
                        }
                    }
                }
            }
        }
    }

    when (state) {
        MoreFeatureState.Idle -> Unit
        is MoreFeatureState.Preview -> MoreFeaturePreviewDialog(
            state = state,
            onConfirm = onConfirm,
            onDismissItem = onDismissPreviewItem,
            onDismiss = onDismissState
        )
        is MoreFeatureState.Running -> if (state.action != MoreFeatureAction.UPLOAD_LOGS) {
            MoreFeatureProgressDialog(state, onCancel)
        }
        is MoreFeatureState.Success -> if (state.action != MoreFeatureAction.UPLOAD_LOGS) {
            MoreFeatureMessageDialog("处理完成", state.message, onDismissState)
        }
        is MoreFeatureState.Error -> if (state.action != MoreFeatureAction.UPLOAD_LOGS) {
            MoreFeatureMessageDialog("处理未完成", state.message, onDismissState)
        }
    }
}

@Composable
private fun MoreFeaturePreviewDialog(
    state: MoreFeatureState.Preview,
    onConfirm: () -> Unit,
    onDismissItem: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val title = when (state.action) {
        MoreFeatureAction.RECOGNIZE_TAGS -> "标签识别结果"
        MoreFeatureAction.RECOGNIZE_PLACES -> "店铺识别结果"
        MoreFeatureAction.SYNC_TAGS -> "同步标签"
        MoreFeatureAction.SYNC_PLACES -> "同步常去地点"
        MoreFeatureAction.UPLOAD_LOGS -> "上传日志"
    }
    val emptyMessage = when (state.action) {
        MoreFeatureAction.SYNC_TAGS -> "暂时没有需要同步的标签"
        MoreFeatureAction.SYNC_PLACES -> "暂时没有需要同步的地点"
        else -> "暂时没有需要处理的内容"
    }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (state.items.isEmpty()) {
                    Text(
                        emptyMessage,
                        modifier = Modifier.padding(vertical = 12.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        "共 ${state.items.size} 项",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 286.dp)
                            .elasticVerticalOverscroll(maxTravel = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(state.items, key = { it.key }) { item ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(15.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f).padding(vertical = 5.dp)
                                    ) {
                                        Text(item.title, fontWeight = FontWeight.SemiBold)
                                        Text(item.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (state.action == MoreFeatureAction.RECOGNIZE_TAGS) {
                                        IconButton(onClick = { onDismissItem(item.key) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "忽略这条识别结果",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = if (state.items.isEmpty()) onDismiss else onConfirm) {
                Text(if (state.items.isEmpty()) "关闭" else "开始")
            }
        },
        dismissButton = if (state.items.isEmpty()) null else {
            { TextButton(onClick = onDismiss) { Text("取消") } }
        },
        textButtonSpacing = 8.dp
    )
}

@Composable
private fun MoreFeatureProgressDialog(state: MoreFeatureState.Running, onCancel: () -> Unit) {
    val progress = if (state.total == 0) 0f else state.current.toFloat() / state.total
    val title = when (state.action) {
        MoreFeatureAction.RECOGNIZE_TAGS -> "正在分析标签"
        MoreFeatureAction.RECOGNIZE_PLACES -> "正在识别店铺"
        MoreFeatureAction.SYNC_TAGS,
        MoreFeatureAction.SYNC_PLACES -> "正在同步"
        MoreFeatureAction.UPLOAD_LOGS -> "正在上传日志"
    }
    GlassAlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                Text("${state.current} / ${state.total}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = onCancel) { Text("取消") } }
    )
}

@Composable
private fun MoreFeatureMessageDialog(title: String, message: String, onDismiss: () -> Unit) {
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("完成") } }
    )
}
