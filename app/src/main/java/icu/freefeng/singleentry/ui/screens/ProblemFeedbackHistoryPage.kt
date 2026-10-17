package icu.freefeng.singleentry.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.data.ProblemFeedbackHistory
import icu.freefeng.singleentry.data.ProblemFeedbackStatus
import icu.freefeng.singleentry.data.UserCloudSubmissionManager
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun ProblemFeedbackHistoryPage() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var history by remember { mutableStateOf(UserCloudSubmissionManager.loadProblemHistory(context)) }
    var refreshing by remember { mutableStateOf(false) }
    var busyId by remember { mutableStateOf<String?>(null) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var editingTexts by remember { mutableStateOf(emptyList<String>()) }
    var deleteCandidate by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var failedNames by remember { mutableStateOf(emptySet<String>()) }
    var synchronized by remember { mutableStateOf(false) }

    fun refresh() {
        if (refreshing) return
        refreshing = true
        message = null
        scope.launch {
            try {
                val result = UserCloudSubmissionManager.refreshProblemHistory(context)
                history = result.records
                failedNames = result.failedRemoteNames
                synchronized = true
                if (failedNames.isNotEmpty()) message = "${failedNames.size} 条反馈未能同步，显示本地缓存；暂不能确认最新状态。请稍后刷新。"
            } finally { refreshing = false }
        }
    }

    LaunchedEffect(Unit) { refresh() }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "你上传过的问题",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            IconButton(enabled = !refreshing, onClick = ::refresh) {
                if (refreshing) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.padding(8.dp))
                } else {
                    Icon(Icons.Rounded.Refresh, "刷新处理状态")
                }
            }
        }
        message?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Text(
            if (refreshing) "正在核对云端处理状态…"
            else if (synchronized && failedNames.isEmpty()) "状态由作者核验后更新，不会随安装包升级自动改变。"
            else "当前显示上次保存的状态，待云端核对。",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (history.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.CloudQueue, null, tint = MaterialTheme.colorScheme.primary)
                Text("还没有历史反馈", modifier = Modifier.padding(top = 10.dp), fontWeight = FontWeight.SemiBold)
                Text(
                    "新上传的问题会保存在这里",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 470.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(history, key = ProblemFeedbackHistory::uploadId) { record ->
                    val completed = record.status == ProblemFeedbackStatus.COMPLETED
                    val editing = editingId == record.uploadId
                    val confirmingDelete = deleteCandidate == record.uploadId
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (completed) CompletedGreen.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f)
                        )
                    ) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.CloudQueue,
                                    null,
                                    tint = if (completed) CompletedGreen else MaterialTheme.colorScheme.primary
                                )
                                Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                                    Text(
                                        (if (!synchronized || record.remoteName in failedNames) "上次状态 · " else "") +
                                            if (completed) "已完成" else "待处理",
                                        fontWeight = FontWeight.Bold,
                                        color = if (completed) CompletedGreen else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        historyTime(record.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!completed && !editing) {
                                    IconButton(
                                        enabled = busyId == null,
                                        onClick = {
                                            editingId = record.uploadId
                                            editingTexts = record.issues.map { it.text }
                                            deleteCandidate = null
                                            message = null
                                        }
                                    ) { Icon(Icons.Rounded.Edit, "修改反馈") }
                                    IconButton(
                                        enabled = busyId == null,
                                        onClick = { deleteCandidate = record.uploadId; message = null }
                                    ) { Icon(Icons.Rounded.Delete, "删除反馈", tint = MaterialTheme.colorScheme.error) }
                                }
                            }
                            if (editing) {
                                editingTexts.forEachIndexed { index, text ->
                                    OutlinedTextField(
                                        value = text,
                                        onValueChange = { value ->
                                            editingTexts = editingTexts.toMutableList().also { it[index] = value.take(2_000) }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("问题 ${index + 1}") },
                                        minLines = 2,
                                        maxLines = 5,
                                        shape = RoundedCornerShape(13.dp)
                                    )
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(enabled = busyId == null, onClick = { editingId = null }) { Text("取消") }
                                    TextButton(
                                        enabled = busyId == null,
                                        onClick = {
                                            busyId = record.uploadId
                                            scope.launch {
                                                UserCloudSubmissionManager.updateProblem(context, record.uploadId, editingTexts)
                                                    .onSuccess { updated ->
                                                        history = history.map { if (it.uploadId == updated.uploadId) updated else it }
                                                        editingId = null
                                                    }
                                                    .onFailure { message = it.message ?: "修改失败，请稍后重试" }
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
                            }
                            if (confirmingDelete) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(enabled = busyId == null, onClick = { deleteCandidate = null }) { Text("取消") }
                                    TextButton(
                                        enabled = busyId == null,
                                        onClick = {
                                            busyId = record.uploadId
                                            scope.launch {
                                                UserCloudSubmissionManager.deleteProblem(context, record.uploadId)
                                                    .onSuccess {
                                                        history = history.filterNot { it.uploadId == record.uploadId }
                                                        deleteCandidate = null
                                                    }
                                                    .onFailure { message = it.message ?: "删除失败，请稍后重试" }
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
