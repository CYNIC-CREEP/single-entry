package icu.freefeng.singleentry.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.data.*
import icu.freefeng.singleentry.ui.GlassAlertDialog
import icu.freefeng.singleentry.ui.formatMoney
import icu.freefeng.singleentry.ui.monthTitle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val previewDay = DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.CHINA)
private val previewTime = DateTimeFormatter.ofPattern("yyyy年M月d日 HH:mm", Locale.CHINA)

@Composable
internal fun AssistantMutationDialog(
    proposal: AssistantProposal,
    onDismiss: () -> Unit,
    onConfirm: (List<AssistantChange>, Boolean) -> Unit
) {
    val rows = proposal.changes
    val chooseOne = proposal.chooseOne
    val batch = !chooseOne && rows.size > 1
    val deleting = proposal.operation == AssistantOperation.DELETE
    // Unposted entries can share an ID, so selection follows their position in this preview.
    var chosen by remember(proposal) { mutableIntStateOf(-1) }
    val excluded = remember(proposal) { mutableStateMapOf<Int, Unit>() }
    fun selected(index: Int) = if (chooseOne) index == chosen else index !in excluded
    var applyRule by remember(proposal) { mutableStateOf(proposal.allowRule && proposal.requestRule) }
    var submitted by remember(proposal) { mutableStateOf(false) }
    val canConfirm = !submitted && when {
        proposal.budget != null -> true
        chooseOne -> chosen in rows.indices
        else -> excluded.size < rows.size
    }
    val colors = MaterialTheme.colorScheme

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(when (proposal.operation) {
                AssistantOperation.ADD -> "核对收支"
                AssistantOperation.BUDGET -> "核对新金额"
                else -> proposal.title
            })
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp)
                    .then(if (chooseOne) Modifier.selectableGroup() else Modifier),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                proposal.message?.takeIf(String::isNotBlank)?.let { message ->
                    item { Text(message, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant) }
                }
                if (deleting) {
                    item {
                        Text("确认后，所选账目会移到回收站。", style = MaterialTheme.typography.bodyMedium,
                            color = colors.error)
                    }
                }
                if (proposal.allowRule) {
                    item {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .toggleable(value = applyRule, role = Role.Switch) { applyRule = it },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("以后同名项目沿用这组标签", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = applyRule, onCheckedChange = null)
                        }
                    }
                }
                proposal.budget?.let { budget -> item { BudgetPreview(budget) } }
                if (chooseOne) {
                    item { Text("请选择一笔账目。", style = MaterialTheme.typography.bodyMedium) }
                }
                itemsIndexed(rows) { index, change ->
                    val before = change.before
                    val after = change.after
                    if (!batch && !chooseOne && before != null && after != null) {
                        if (proposal.operation == AssistantOperation.EDIT && before.title != after.title &&
                            before.copy(title = after.title) == after) {
                            RenameConfirmation(before, after.title)
                            return@itemsIndexed
                        }
                        if (proposal.operation == AssistantOperation.TAG) {
                            TagConfirmation(before, after)
                            return@itemsIndexed
                        }
                    }
                    val checked = selected(index)
                    val selection = when {
                        chooseOne -> Modifier.selectable(checked, role = Role.RadioButton) { chosen = index }
                        batch -> Modifier.toggleable(checked, role = Role.Checkbox) { value ->
                            if (value) excluded.remove(index) else excluded[index] = Unit
                        }
                        else -> Modifier
                    }
                    Surface(shape = MaterialTheme.shapes.large, color = colors.surfaceContainerLow) {
                        Row(
                            Modifier.fillMaxWidth().then(selection).padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (chooseOne) RadioButton(selected = checked, onClick = null)
                            else if (batch) Checkbox(checked = checked, onCheckedChange = null)
                            EntryPreview(change, Modifier.weight(1f))
                        }
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        confirmButton = {
            val confirm: () -> Unit = {
                if (!submitted && canConfirm) {
                    submitted = true
                    onConfirm(rows.filterIndexed { index, _ -> selected(index) }, applyRule)
                }
            }
            TextButton(
                enabled = canConfirm,
                onClick = confirm,
                colors = ButtonDefaults.textButtonColors(contentColor = if (deleting) colors.error else colors.onPrimaryContainer)
            ) { Text(if (deleting) "删除" else "保存") }
        }
    )
}

@Composable
private fun RenameConfirmation(entry: LedgerEntry, title: String) {
    val emphasis = SpanStyle(fontWeight = FontWeight.SemiBold)
    Text(buildAnnotatedString {
        append("是否将 ${entry.previewDayLabel()} 原名称为 ")
        withStyle(emphasis) { append(entry.title) }
        append(" 的账单修改为 ")
        withStyle(emphasis) { append(title) }
        append("？")
    })
}

@Composable
private fun TagConfirmation(before: LedgerEntry, after: LedgerEntry) {
    val emphasis = SpanStyle(fontWeight = FontWeight.SemiBold)
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(buildAnnotatedString {
                append("是否将 ")
                withStyle(emphasis) { append(before.title) }
                append(if (before.type == EntryType.INCOME) " 的收入来源从 " else " 的标签从 ")
                withStyle(emphasis) { append(before.previewTags()) }
                append(" 替换为 ")
                withStyle(emphasis) { append(after.previewTags()) }
                append("？")
            }, style = MaterialTheme.typography.bodyMedium)
            Text(before.previewDayLabel(), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(before.previewMoney(), fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun BudgetPreview(budget: AssistantBudgetChange) {
    val period = budget.month?.let { monthTitle(it.toString()) } ?: "平均每月"
    val name = if (budget.income) "收入目标" else "支出预算"
    fun amount(cents: Long?) = cents?.let { "¥${formatMoney(it)}" } ?: "沿用平均值"
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("$period · $name", fontWeight = FontWeight.SemiBold)
            PreviewField("金额", amount(budget.beforeCents), amount(budget.afterCents))
            if (budget.month == null) {
                Text("已单独设置${name}的月份会保留原设置。", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EntryPreview(change: AssistantChange, modifier: Modifier) {
    val original = change.before ?: change.after ?: return
    val revised = change.after ?: original
    val dailyNote = original.type == EntryType.NOTE
    val sameAmount = original.amountCents == revised.amountCents && original.type == revised.type
    val sameDate = original.timestamp == revised.timestamp
    val sameTitle = original.title == revised.title
    val tags = remember(original) { if (dailyNote) "" else original.previewTags() }
    val nextTags = remember(revised) { if (dailyNote) "" else revised.previewTags() }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        if (!dailyNote && (sameTitle || sameAmount)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (sameTitle) Text(original.title, Modifier.padding(end = 8.dp), fontWeight = FontWeight.SemiBold)
                if (sameAmount) {
                    Text(original.previewMoney(), fontWeight = FontWeight.SemiBold,
                        color = if (original.type == EntryType.INCOME) MaterialTheme.colorScheme.tertiary
                        else MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        val summary = remember(original, sameDate, tags, nextTags) {
            listOfNotNull(
                if (sameDate) original.previewDate() else null,
                tags.takeIf { it.isNotBlank() && it == nextTags }
            ).joinToString(" · ")
        }
        if (summary.isNotEmpty()) {
            Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (dailyNote || !sameTitle) {
            PreviewField(if (dailyNote) "备注" else "名称", original.title, revised.title)
        }
        if (!sameDate) PreviewField("日期", original.previewDate(), revised.previewDate())
        if (!sameAmount) PreviewField("金额", original.previewMoney(), revised.previewMoney())
        if (!dailyNote) {
            if (tags != nextTags) PreviewField(if (original.type == EntryType.INCOME) "来源" else "标签", tags, nextTags)
            PreviewField("地点", original.previewPlace(), revised.previewPlace())
            PreviewField("路线", original.previewRoute(), revised.previewRoute())
            PreviewField("备注", original.note, revised.note)
        }
    }
}

@Composable
private fun PreviewField(name: String, before: String?, after: String?) {
    val old = before.orEmpty()
    val new = after.orEmpty()
    if (old.isBlank() && new.isBlank()) return
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    if (old == new) {
        Text("$name　$old", style = MaterialTheme.typography.bodySmall, color = muted)
    } else {
        Text("原$name　${old.ifBlank { "无" }}", style = MaterialTheme.typography.bodySmall, color = muted)
        Text("新$name　${new.ifBlank { "无" }}", style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
    }
}

private fun LedgerEntry.previewDate() = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault())
    .format(if (type == EntryType.NOTE) previewDay else previewTime)

private fun LedgerEntry.previewDayLabel() = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).format(previewDay)

private fun LedgerEntry.previewMoney() =
    (if (type == EntryType.INCOME) "+¥" else "−¥") + formatMoney(amountCents)

private fun LedgerEntry.previewPlace() =
    placeName?.let { if (placeId == null) it else "$it（已关联）" }

private fun LedgerEntry.previewRoute() =
    listOfNotNull(routeOrigin, routeDestination).filter(String::isNotBlank).joinToString(" → ")

private fun LedgerEntry.previewTags(): String {
    if (type == EntryType.INCOME) return incomeSourceOf(incomeSource)?.label ?: "未设置"
    return withMultiExpenseTags().multiLevelCategories.joinToString("、") { tag ->
        val item = multiExpenseItemOf(tag)
        val group = item?.let { multiExpenseGroupOf(it.groupId) }
        if (item != null && group != null) "${group.label}/${item.label}" else categoryOf(tag).label
    }
}
