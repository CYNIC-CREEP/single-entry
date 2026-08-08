package icu.freefeng.singleentry.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.PinDrop
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.MoreFeatureAction
import icu.freefeng.singleentry.MoreFeatureState
import icu.freefeng.singleentry.ui.GlassAlertDialog
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.LedgerEntry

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
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onDismissState: () -> Unit
) {
    var showTagManagement by rememberSaveable { mutableStateOf(false) }
    AnimatedContent(
        targetState = showTagManagement,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            if (!targetState) {
                (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith
                    (slideOutHorizontally { it / 5 } + fadeOut())
            } else {
                (slideInHorizontally { it / 4 } + fadeIn()) togetherWith
                    (slideOutHorizontally { -it / 5 } + fadeOut())
            }
        },
        label = "more_features_tag_management_transition"
    ) { showingTagManagement ->
        if (showingTagManagement) {
            TagManagementFlow(
                entries = entries,
                preferences = preferences,
                onPreferencesChanged = onPreferencesChanged,
                onNavigateLedgerDay = onNavigateLedgerDay,
                onClose = { showTagManagement = false }
            )
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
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
                    modifier = Modifier.fillMaxSize().padding(padding).elasticVerticalOverscroll(),
                    contentPadding = PaddingValues(start = 18.dp, top = 8.dp, end = 18.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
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
                        }
                    }
                }
            }
        }
    }

    when (state) {
        MoreFeatureState.Idle -> Unit
        is MoreFeatureState.Preview -> MoreFeaturePreviewDialog(state, onConfirm, onDismissState)
        is MoreFeatureState.Running -> MoreFeatureProgressDialog(state, onCancel)
        is MoreFeatureState.Success -> MoreFeatureMessageDialog("处理完成", state.message, onDismissState)
        is MoreFeatureState.Error -> MoreFeatureMessageDialog("同步未全部完成", state.message, onDismissState)
    }
}

@Composable
private fun MoreFeaturePreviewDialog(
    state: MoreFeatureState.Preview,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val title = when (state.action) {
        MoreFeatureAction.RECOGNIZE_TAGS -> "确认标签识别结果"
        MoreFeatureAction.RECOGNIZE_PLACES -> "确认店铺识别结果"
        MoreFeatureAction.SYNC_TAGS -> "确认同步标签"
        MoreFeatureAction.SYNC_PLACES -> "确认上传地点"
    }
    val description = when (state.action) {
        MoreFeatureAction.RECOGNIZE_TAGS -> "只补充或修正自动识别的标签，手动标记过的账目不会被修改。"
        MoreFeatureAction.RECOGNIZE_PLACES -> "只为尚未标注地点的账目识别店铺，不会覆盖已有地点。"
        MoreFeatureAction.SYNC_TAGS -> "把你记住的同名标签同步到其他相同账目。"
        MoreFeatureAction.SYNC_PLACES -> "以下自定义地点将上传到你的云端常见地点词库。"
    }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (state.items.isEmpty()) {
                    Text("目前没有需要处理的内容", modifier = Modifier.padding(vertical = 18.dp))
                } else {
                    Text("共 ${state.items.size} 项", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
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
                                Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                    Text(item.title, fontWeight = FontWeight.SemiBold)
                                    Text(item.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = if (state.items.isEmpty()) onDismiss else onConfirm) {
                Text(if (state.items.isEmpty()) "知道了" else "开始")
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
