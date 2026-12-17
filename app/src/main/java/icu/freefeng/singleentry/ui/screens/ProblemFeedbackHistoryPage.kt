package icu.freefeng.singleentry.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.data.ProblemFeedbackHistory
import icu.freefeng.singleentry.data.ProblemFeedbackStatus
import icu.freefeng.singleentry.data.UserCloudSubmissionManager
import icu.freefeng.singleentry.ui.DialogSectionSpacing
import icu.freefeng.singleentry.ui.glassDialogFieldColors
import icu.freefeng.singleentry.ui.rememberRootMotionEnabled
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun ProblemFeedbackHistoryPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var history by remember { mutableStateOf(UserCloudSubmissionManager.loadProblemHistory(context)) }
    var refreshing by remember { mutableStateOf(false) }
    var busyId by remember { mutableStateOf<String?>(null) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var editingTexts by remember { mutableStateOf(emptyList<String>()) }
    var deleteCandidate by remember { mutableStateOf<String?>(null) }
    var refreshTurns by remember { mutableIntStateOf(0) }
    val motionEnabled = rememberRootMotionEnabled()
    val refreshRotation by animateFloatAsState(
        targetValue = refreshTurns * 360f,
        animationSpec = if (motionEnabled) tween(440, easing = FastOutSlowInEasing) else snap(),
        label = "feedback_refresh_rotation",
    )
    var failedNames by remember { mutableStateOf(emptySet<String>()) }
    var synchronized by remember { mutableStateOf(false) }

    fun showMessage(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    fun hasEditableCopy(record: ProblemFeedbackHistory): Boolean =
        history.any { it.uploadId == record.uploadId && it.status.allowsSubmitterChanges && it.issues == record.issues }

    fun refresh(manual: Boolean = false) {
        if (refreshing || busyId != null) return
        refreshing = true
        if (manual) refreshTurns++
        scope.launch {
            try {
                val result = UserCloudSubmissionManager.refreshProblemHistory(context)
                val editingRecord = history.firstOrNull { it.uploadId == editingId }
                history = result.records
                if (editingRecord != null && !hasEditableCopy(editingRecord)) editingId = null
                if (history.none { it.uploadId == deleteCandidate && it.status.allowsSubmitterChanges }) {
                    deleteCandidate = null
                }
                failedNames = result.failedRemoteNames
                synchronized = true
                if (result.serviceUnavailable) {
                    showMessage("当前功能暂停开放，已显示本机反馈记录。")
                } else if (failedNames.isNotEmpty()) {
                    showMessage("${failedNames.size} 条反馈暂未同步，已显示本地缓存")
                } else if (manual) {
                    showMessage("已刷新反馈状态")
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                showMessage("暂时无法刷新反馈状态，请稍后再试")
            } finally {
                refreshing = false
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DialogSectionSpacing)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回反馈问题")
            }
            Text(
                "历史反馈",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            IconButton(
                enabled = !refreshing && busyId == null,
                onClick = { refresh(manual = true) }
            ) {
                Box(
                    modifier = Modifier.size(36.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Refresh,
                        if (refreshing) "正在刷新处理状态" else "刷新处理状态",
                        modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = refreshRotation }
                    )
                }
            }
        }
        if (history.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.CloudQueue, null, tint = MaterialTheme.colorScheme.primary)
                Text("还没有历史反馈喔。", modifier = Modifier.padding(top = 10.dp), fontWeight = FontWeight.SemiBold)
                Text(
                    "新上传的问题会保存在这里",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 470.dp).weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(history, key = ProblemFeedbackHistory::uploadId) { record ->
                    val completed = record.status == ProblemFeedbackStatus.COMPLETED
                    val processing = record.status == ProblemFeedbackStatus.PROCESSING
                    val statusLabel = when (record.status) {
                        ProblemFeedbackStatus.PENDING -> "待处理"
                        ProblemFeedbackStatus.PROCESSING -> "处理中"
                        ProblemFeedbackStatus.COMPLETED -> "已解决"
                        ProblemFeedbackStatus.DELETED -> "已删除"
                    }
                    val statusColor = when {
                        completed -> CompletedGreen
                        processing -> MaterialTheme.colorScheme.onSecondaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    val editing = editingId == record.uploadId
                    val confirmingDelete = deleteCandidate == record.uploadId
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = when {
                                completed -> CompletedGreen.copy(alpha = 0.14f)
                                processing -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f)
                            }
                        )
                    ) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    when {
                                        completed -> Icons.Rounded.CheckCircle
                                        processing -> Icons.Rounded.Schedule
                                        else -> Icons.Rounded.CloudQueue
                                    },
                                    null,
                                    tint = if (record.status == ProblemFeedbackStatus.PENDING) {
                                        MaterialTheme.colorScheme.primary
                                    } else statusColor
                                )
                                Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                                    Text(
                                        (if (!synchronized || record.remoteName in failedNames) "上次状态 · " else "") +
                                            statusLabel,
                                        fontWeight = FontWeight.Bold,
                                        color = statusColor
                                    )
                                    Text(
                                        historyTime(record.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (record.status.allowsSubmitterChanges && !editing) {
                                    IconButton(
                                        enabled = busyId == null && !refreshing,
                                        onClick = {
                                            editingId = record.uploadId
                                            editingTexts = record.issues.map { it.text }
                                            deleteCandidate = null
                                        }
                                    ) { Icon(Icons.Rounded.Edit, "修改反馈") }
                                    IconButton(
                                        enabled = busyId == null && !refreshing,
                                        onClick = { deleteCandidate = record.uploadId }
                                    ) { Icon(Icons.Rounded.Delete, "删除反馈", tint = MaterialTheme.colorScheme.error) }
                                }
                            }
                            if (editing) {
                                editingTexts.forEachIndexed { index, text ->
                                    OutlinedTextField(
                                        colors = glassDialogFieldColors(),
                                        value = text,
                                        onValueChange = { value ->
                                            editingTexts = editingTexts.toMutableList().also { it[index] = value.take(2_000) }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("问题 ${index + 1}") },
                                        minLines = 2,
                                        maxLines = 5,
                                        shape = MaterialTheme.shapes.medium
                                    )
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(enabled = busyId == null, onClick = { editingId = null }) { Text("取消") }
                                    TextButton(
                                        enabled = busyId == null && !refreshing,
                                        onClick = {
                                            busyId = record.uploadId
                                            scope.launch {
                                                UserCloudSubmissionManager.updateProblem(context, record.uploadId, editingTexts)
                                                    .onSuccess { updated ->
                                                        history = history.map { if (it.uploadId == updated.uploadId) updated else it }
                                                        editingId = null
                                                    }
                                                    .onFailure {
                                                        history = UserCloudSubmissionManager.loadProblemHistory(context)
                                                        if (!hasEditableCopy(record)) editingId = null
                                                        showMessage(it.message ?: "修改失败，请稍后重试")
                                                    }
                                                busyId = null
                                            }
                                        }
                                    ) {
                                        if (busyId == record.uploadId) CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.padding(6.dp))
                                        else Text("保存")
                                    }
                                }
                            } else {
                                record.issues.forEach { issue ->
                                    Text(
                                        "${issue.number}. ${issue.text.ifBlank { "（图片反馈）" }}",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    if (issue.images.isNotEmpty()) {
                                        Text(
                                            "附 ${issue.images.size} 张图片",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (completed) {
                                    if (record.resolution.isNotBlank()) {
                                        Text(record.resolution, style = MaterialTheme.typography.bodySmall)
                                    }
                                    val details = listOfNotNull(
                                        record.fixedInVersion.takeIf { it.isNotBlank() }?.let { "修复版本 $it" },
                                        record.completedAt?.let { "处理于 ${historyTime(it)}" }
                                    ).joinToString(" · ")
                                    if (details.isNotBlank()) {
                                        Text(details, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            if (confirmingDelete) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(enabled = busyId == null, onClick = { deleteCandidate = null }) { Text("取消") }
                                    TextButton(
                                        enabled = busyId == null && !refreshing,
                                        onClick = {
                                            busyId = record.uploadId
                                            scope.launch {
                                                UserCloudSubmissionManager.deleteProblem(context, record.uploadId)
                                                    .onSuccess {
                                                        history = history.filterNot { it.uploadId == record.uploadId }
                                                        deleteCandidate = null
                                                    }
                                                    .onFailure {
                                                        history = UserCloudSubmissionManager.loadProblemHistory(context)
                                                        if (!hasEditableCopy(record)) deleteCandidate = null
                                                        showMessage(it.message ?: "删除失败，请稍后重试")
                                                    }
                                                busyId = null
                                            }
                                        }
                                    ) { Text("确认删除", color = MaterialTheme.colorScheme.error) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private val CompletedGreen = Color(0xFF2E8B57)

private fun historyTime(timestamp: Long): String =
    SimpleDateFormat("yyyy年M月d日 HH:mm", Locale.CHINA).format(Date(timestamp))
