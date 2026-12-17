package icu.freefeng.singleentry.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import icu.freefeng.singleentry.data.CLOUD_PAUSED
import icu.freefeng.singleentry.data.ProjectDirectory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.ui.LedgerControlShape
import icu.freefeng.singleentry.ProblemUploadState
import icu.freefeng.singleentry.data.ProblemIssueDraft
import icu.freefeng.singleentry.ui.DialogSectionSpacing
import icu.freefeng.singleentry.ui.GlassAlertDialog
import icu.freefeng.singleentry.ui.glassDialogOutlineColor
import icu.freefeng.singleentry.ui.glassDialogFieldColors

private data class IssueEditor(
    val id: Int,
    val text: String = "",
    val images: List<Uri> = emptyList()
)

@Composable
fun ProblemFeedbackDialog(
    state: ProblemUploadState,
    onUpload: (List<ProblemIssueDraft>) -> Unit,
    onDismissState: () -> Unit,
    initialText: String = "",
    onDismiss: () -> Unit
) {
    val cloud = rememberCloudCheck(ProjectDirectory.FEEDBACK)
    val issues = remember { mutableStateListOf(IssueEditor(1, text = initialText.take(2_000))) }
    var nextId by remember { mutableIntStateOf(2) }
    var imageTargetId by remember { mutableStateOf<Int?>(null) }
    var showHistory by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { selected ->
        val target = imageTargetId
        val index = issues.indexOfFirst { it.id == target }
        if (index >= 0 && selected.isNotEmpty()) {
            issues[index] = issues[index].copy(images = (issues[index].images + selected).distinct().take(5))
        }
        imageTargetId = null
    }
    val uploading = state == ProblemUploadState.Uploading

    GlassAlertDialog(
        onDismissRequest = { if (!uploading) onDismiss() },
        modifier = Modifier.heightIn(max = 760.dp),
        sectionSpacing = if (showHistory) DialogSectionSpacing else 8.dp,
        titleSpacing = 2.dp,
        title = if (showHistory) null else {
            {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("反馈问题", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    IconButton(
                        enabled = !uploading,
                        onClick = { showHistory = true },
                        modifier = Modifier.semantics { contentDescription = "查看历史反馈" }
                    ) {
                        RoundedTriangleIcon(
                            modifier = Modifier.size(24.dp),
                            color = MaterialTheme.colorScheme.onSurface,
                            filled = false
                        )
                    }
                }
            }
        },
        text = {
            if (showHistory) {
                ProblemFeedbackHistoryPage(onBack = { showHistory = false })
            } else if (cloud.available == false && state != ProblemUploadState.Success) {
                Text("$CLOUD_PAUSED 仍可查看本机反馈记录。")
            } else Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (state is ProblemUploadState.Error) {
                    Text(
                        state.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 500.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    itemsIndexed(issues, key = { _, issue -> issue.id }) { index, issue ->
                        val visibleState = remember(issue.id) {
                            MutableTransitionState(issue.id == 1).apply { targetState = true }
                        }
                        AnimatedVisibility(
                            visibleState = visibleState,
                            enter = fadeIn(tween(180)) +
                                expandVertically(
                                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                                    expandFrom = Alignment.Top,
                                ) +
                                slideInVertically(
                                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                                    initialOffsetY = { it / 10 },
                                ),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("问题 ${index + 1}", modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                                if (issues.size > 1) {
                                    IconButton(
                                        enabled = !uploading,
                                        onClick = { issues.removeAt(index) }
                                    ) { Icon(Icons.Rounded.Close, "删除这个问题") }
                                }
                            }
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    colors = glassDialogFieldColors(),
                                    value = issue.text,
                                    onValueChange = { value -> issues[index] = issue.copy(text = value.take(2_000)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !uploading,
                                    placeholder = { Text("请描述问题") },
                                    minLines = 3,
                                    maxLines = 7,
                                    shape = MaterialTheme.shapes.medium
                                )
                                IconButton(
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(3.dp),
                                    enabled = !uploading && issue.images.size < 5,
                                    onClick = {
                                        imageTargetId = issue.id
                                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                                ) {
                                    Icon(Icons.Rounded.Add, "添加图片", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            issue.images.forEachIndexed { imageIndex, uri ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.AttachFile, null, tint = MaterialTheme.colorScheme.primary)
                                    Text(
                                        uri.lastPathSegment ?: "图片 ${imageIndex + 1}",
                                        modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    IconButton(
                                        enabled = !uploading,
                                        onClick = {
                                            issues[index] = issue.copy(images = issue.images.filterIndexed { i, _ -> i != imageIndex })
                                        }
                                    ) { Icon(Icons.Rounded.Close, "移除图片") }
                                }
                            }
                            }
                        }
                    }
                    item {
                        OutlinedButton(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            enabled = !uploading && issues.size < 20,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            border = BorderStroke(1.dp, glassDialogOutlineColor()),
                            shape = LedgerControlShape,
                            onClick = {
                                issues += IssueEditor(nextId)
                                nextId++
                            }
                        ) {
                            Text(
                                "另一个问题",
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        },
        confirmButton = if (showHistory) {
            { TextButton(onClick = { showHistory = false }) { Text("返回") } }
        } else if (cloud.available != true && state != ProblemUploadState.Success) {
            {
                TextButton(enabled = cloud.available == false, onClick = cloud::retry) {
                    Text(if (cloud.available == null) "正在连接…" else "重新连接")
                }
            }
        } else {
            {
            TextButton(
                enabled = !uploading,
                onClick = {
                    if (state == ProblemUploadState.Success) {
                        onDismissState()
                        onDismiss()
                    } else {
                        onDismissState()
                        onUpload(issues.map { ProblemIssueDraft(it.text, it.images) })
                    }
                }
            ) {
                if (uploading) CircularProgressIndicator(modifier = Modifier.padding(5.dp), strokeWidth = 2.dp)
                else Text(if (state == ProblemUploadState.Success) "完成" else "上传")
            }
            }
        },
        dismissButton = if (showHistory || uploading) null else {
            { TextButton(onClick = onDismiss) { Text("取消") } }
        }
    )
}
