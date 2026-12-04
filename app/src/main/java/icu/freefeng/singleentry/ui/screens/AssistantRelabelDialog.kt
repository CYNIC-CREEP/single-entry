package icu.freefeng.singleentry.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.AssistantLedgerAction
import icu.freefeng.singleentry.data.AssistantRelabelPlan
import icu.freefeng.singleentry.data.AssistantTagOption
import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.assistantExactTag
import icu.freefeng.singleentry.data.assistantExistingTag
import icu.freefeng.singleentry.data.assistantLocalTagSuggestion
import icu.freefeng.singleentry.data.assistantTagOptions
import icu.freefeng.singleentry.data.findAssistantRelabelCandidates
import icu.freefeng.singleentry.data.markerLabelOf
import icu.freefeng.singleentry.data.normalizeAssistantText
import icu.freefeng.singleentry.ui.GlassAlertDialog
import icu.freefeng.singleentry.ui.LedgerControlShape
import icu.freefeng.singleentry.ui.dateTitle
import icu.freefeng.singleentry.ui.formatMoney
import icu.freefeng.singleentry.ui.glassDialogFieldColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun AssistantRelabelDialog(
    request: AssistantLedgerAction.Relabel,
    entries: List<LedgerEntry>,
    recentEntries: List<LedgerEntry>,
    preferences: AppPreferences,
    canSuggestWithModel: Boolean,
    suggestWithModel: suspend (String, List<AssistantTagOption>) -> AssistantTagOption?,
    onDismiss: () -> Unit,
    onApply: (LedgerEntry, LedgerEntry, String) -> Boolean,
    onDraftFeedback: (String) -> Unit
) {
    val snapshot = remember(request) {
        findAssistantRelabelCandidates(request, entries, recentEntries, System.currentTimeMillis())
    }
    var entry by remember(request) { mutableStateOf(snapshot.autoSelect) }
    var entryFilter by remember(request) { mutableStateOf("") }
    val choices = remember(entry, preferences) { entry?.let { assistantTagOptions(it, preferences) }.orEmpty() }
    val match = request.requestedTag?.let { assistantExactTag(it, choices) }
    var selected by remember(entry, choices) {
        mutableStateOf(match ?: entry?.takeIf { request.requestedTag == null }
            ?.let { assistantLocalTagSuggestion(it, preferences, choices) })
    }
    var selectTag by remember(entry, choices) { mutableStateOf(selected == null && request.requestedTag == null) }
    var tagFilter by remember(entry) { mutableStateOf("") }
    var showDescription by remember(entry) { mutableStateOf(false) }
    var description by remember(entry) { mutableStateOf("") }
    var asking by remember { mutableStateOf(false) }
    var status by remember(entry) { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val current = entry
    val proposed = selected
    val tagWasNotFound = current != null && request.requestedTag != null && match == null && proposed == null
    val matchingNameIsAmbiguous = request.requestedTag?.let { tag ->
        choices.count { normalizeAssistantText(it.label) == normalizeAssistantText(tag) } > 1
    } == true
    val entryChanged = current != null && entries.firstOrNull { it.id == current.id } != current
    val canConfirm = !asking && !entryChanged && current != null && proposed != null &&
        proposed.id != assistantExistingTag(current)

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        scrollText = true,
        shape = MaterialTheme.shapes.extraLarge,
        title = { Text(if (current == null) "要改哪笔账目？" else "预览标签修改") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (current == null) {
                    if (snapshot.rows.isEmpty()) {
                        Text("没找到符合范围的账目。试试换个日期或项目名称 🍊")
                    } else {
                        OutlinedTextField(
                            colors = glassDialogFieldColors(),
                            value = entryFilter,
                            onValueChange = { entryFilter = it.take(80) },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("搜项目或店铺") },
                            shape = LedgerControlShape,
                            singleLine = true
                        )
                        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 225.dp)) {
                            val keyword = normalizeAssistantText(entryFilter)
                            items(snapshot.rows.filter {
                                keyword in normalizeAssistantText(it.title) ||
                                    keyword in normalizeAssistantText(it.placeName.orEmpty())
                            }.take(40), key = LedgerEntry::id) { candidate ->
                                AssistantRelabelRow(
                                    title = candidate.title,
                                    subtitle = listOfNotNull(dateTitle(candidate.timestamp), candidate.placeName?.takeIf(String::isNotBlank),
                                        markerLabelOf(candidate)?.takeIf(String::isNotBlank)).joinToString(" · "),
                                    end = relabelMoney(candidate),
                                    onClick = { entry = candidate }
                                )
                            }
                        }
                    }
                } else {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(current.title, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("${dateTitle(current.timestamp)} · ${relabelMoney(current)}", style = MaterialTheme.typography.bodySmall)
                            current.placeName?.takeIf(String::isNotBlank)?.let { place ->
                                Text("已记店铺 $place", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                "原标签：${markerLabelOf(current).orEmpty().ifBlank { "未分类" }}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                "新标签：${proposed?.displayName ?: "待选择"}",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    if (tagWasNotFound) {
                        val requested = requireNotNull(request.requestedTag)
                        Text(if (matchingNameIsAmbiguous) "有多个「$requested」，请按分类选一个。"
                            else "现有标签里找不到「$requested」喔。")
                        if (!matchingNameIsAmbiguous) {
                            TextButton(onClick = { onDraftFeedback(requested) }) { Text("写新增标签反馈") }
                        }
                    }
                    if (proposed != null && proposed.id == assistantExistingTag(current)) {
                        Text("这笔已经是这个标签啦。", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(enabled = !asking, onClick = { selectTag = !selectTag; showDescription = false }) {
                            Text(if (selectTag) "收起标签" else "选择标签")
                        }
                        if (canSuggestWithModel) {
                            TextButton(enabled = !asking, onClick = { showDescription = !showDescription; selectTag = false }) {
                                Text("请小橘推荐")
                            }
                        }
                    }
                    if (selectTag) {
                        OutlinedTextField(
                            colors = glassDialogFieldColors(),
                            value = tagFilter,
                            onValueChange = { tagFilter = it.take(80) },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("搜现有标签") },
                            shape = LedgerControlShape,
                            singleLine = true
                        )
                        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 180.dp)) {
                            val available = choices.filter {
                                normalizeAssistantText(it.displayName).contains(normalizeAssistantText(tagFilter))
                            }
                            items(available, key = AssistantTagOption::id) { option ->
                                AssistantRelabelRow(title = option.displayName, onClick = {
                                    selected = option
                                    selectTag = false
                                    status = ""
                                })
                            }
                        }
                    }
                    if (showDescription) {
                        OutlinedTextField(
                            colors = glassDialogFieldColors(),
                            value = description,
                            onValueChange = { description = it.take(160) },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("描述一下要分类的东西") },
                            shape = MaterialTheme.shapes.large,
                            enabled = !asking,
                            maxLines = 2
                        )
                        Text("只向配置的模型发送你填写的描述和可选标签。", style = MaterialTheme.typography.bodySmall)
                        TextButton(enabled = !asking && description.isNotBlank(), onClick = {
                            scope.launch {
                                asking = true
                                status = ""
                                try {
                                    val result = suggestWithModel(description, choices)
                                    if (result == null) status = "还没找到合适的标签，可手动选一个。"
                                    else {
                                        selected = result
                                        showDescription = false
                                    }
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    status = "模型暂时没连上，可手动选一个。"
                                } finally {
                                    asking = false
                                }
                            }
                        }) { Text(if (asking) "推荐中…" else "发送描述") }
                    }
                }
                if (entryChanged) {
                    Text("这笔账刚有变化，重新打开后再选吧。", style = MaterialTheme.typography.bodySmall)
                } else if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            if (current != null) TextButton(enabled = canConfirm, onClick = {
                val option = proposed ?: return@TextButton
                val latest = entries.firstOrNull { it.id == current.id }
                val update = AssistantRelabelPlan(current, option.id).prepareConfirmed(latest, preferences)
                if (update == null || !onApply(current, update, option.displayName)) {
                    status = "账目刚有变化，先取消，再重新选择这笔吧。"
                }
            }) { Text("确认修改") }
        },
        dismissButton = {
            Row {
                if (current != null && snapshot.rows.size > 1) {
                    TextButton(enabled = !asking, onClick = { entry = null }) { Text("换一笔") }
                }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        }
    )
}

private fun relabelMoney(entry: LedgerEntry): String {
    val sign = if (entry.type == EntryType.INCOME) "+" else "−"
    return "$sign¥${formatMoney(entry.amountCents)}"
}

@Composable
private fun AssistantRelabelRow(
    title: String,
    subtitle: String? = null,
    end: String? = null,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        end?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
    }
}
