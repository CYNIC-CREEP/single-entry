package icu.freefeng.singleentry.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import icu.freefeng.singleentry.LedgerViewModel
import icu.freefeng.singleentry.data.*
import icu.freefeng.singleentry.ui.GlassAlertDialog
import icu.freefeng.singleentry.ui.LedgerControlShape
import icu.freefeng.singleentry.ui.SettingsScaffold
import icu.freefeng.singleentry.ui.glassDialogFieldColors
import icu.freefeng.singleentry.ui.ledgerPagePadding
import icu.freefeng.singleentry.ui.plus
import kotlinx.coroutines.launch

@Composable
internal fun AssistantRuleManager(onBack: () -> Unit) {
    val ledger = viewModel<LedgerViewModel>()
    val memory = ledger.assistantRules
    val revision by memory.ruleChanges.collectAsState()
    val rules = remember(memory, revision) { memory.allRules() }
    var search by rememberSaveable { mutableStateOf("") }
    val results = remember(rules, search) { rules.filter { it.matches(search) } }
    var creating by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<AssistantRule?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val busy = ledger.assistantBookkeeper.busy
    fun close() {
        creating = false
        editing = null
    }
    fun finish(success: Boolean, message: String) {
        close()
        if (success) search = ""
        scope.launch { snackbar.showSnackbar(if (success) message else "规则已变化，请重新选择。") }
    }

    SettingsScaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            SettingsTopBar("标签规则", onBack) {
                TextButton(enabled = !busy, onClick = { creating = true }) { Text("新增规则") }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = ledgerPagePadding(bottom = 108.dp) + padding
        ) {
            item {
                Column(Modifier.padding(bottom = SettingsGroupGap), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("新记同名项目时优先使用指定标签，已有账目保持不变。规则只保存在本机。",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    RuleSearchField(search, "搜索项目名、标签或收入来源") { search = it }
                }
            }
            if (results.isEmpty()) {
                item {
                    SettingsCard {
                        Text(if (rules.isEmpty()) "还没有规则。点右上角「新增规则」，或在问小橘时选择记住标签。"
                            else "没有找到匹配的规则。",
                            modifier = Modifier.padding(18.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            itemsIndexed(results, key = { _, rule -> "${rule.type}:${rule.title}" }) { index, rule ->
                SettingsListItem(index, results.size) {
                    Row(
                        Modifier.fillMaxWidth().clickable(enabled = !busy, role = Role.Button) { editing = rule }
                            .padding(horizontal = 15.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val income = rule.type == EntryType.INCOME
                        SettingsIconTile {
                            if (income) CuteMarkerIcon(incomeCuteMarkerKey(rule.tags.first()), Modifier.size(26.dp))
                            else MultiLevelMarkerIcon(rule.tags.first(), Modifier.size(26.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(rule.title, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            val source = if (income) "收入" else if (rule.learned) "支出 · 自动记忆" else "支出"
                            Text("$source · ${rule.labels}", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                        SettingsChevron()
                    }
                }
            }
        }
    }

    if (creating || editing != null) {
        val original = editing
        RuleEditor(original, ledger.preferences, rules, busy, ::close,
            onSave = { type, title, tags ->
                if (!ledger.assistantBookkeeper.busy)
                    finish(memory.saveRule(original, type, title, tags, ledger.entries), "已保存标签规则")
            },
            onDelete = {
                if (!ledger.assistantBookkeeper.busy && original != null)
                    finish(memory.removeRule(original, ledger.entries), "已删除标签规则")
            })
    }
}

@Composable
private fun RuleSearchField(query: String, hint: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = query, onValueChange = onChange, singleLine = true, modifier = Modifier.fillMaxWidth(),
        colors = glassDialogFieldColors(), shape = LedgerControlShape,
        placeholder = { Text(hint, style = MaterialTheme.typography.bodyMedium) },
        leadingIcon = { Icon(Icons.Rounded.Search, null) },
        trailingIcon = if (query.isEmpty()) null else {
            { IconButton(onClick = { onChange("") }) { Icon(Icons.Rounded.Close, "清空搜索") } }
        }
    )
}

@Composable
private fun RuleEditor(
    original: AssistantRule?, preferences: AppPreferences, rules: List<AssistantRule>, busy: Boolean,
    onDismiss: () -> Unit, onSave: (EntryType, String, List<String>) -> Unit, onDelete: () -> Unit
) {
    var title by remember { mutableStateOf(original?.title.orEmpty()) }
    var type by remember { mutableStateOf(original?.type ?: EntryType.EXPENSE) }
    var tags by remember { mutableStateOf(original?.tags.orEmpty()) }
    var picking by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    val income = type == EntryType.INCOME
    val name = normalizedRuleTitle(title)
    val duplicate = name != original?.title && rules.any { it.type == type && it.title == name }
    val changed = original == null || name != original.title || original.learned || tags != original.tags
    if (deleting && original != null) {
        GlassAlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("删除这条规则？") },
            text = { Text("以后记录「${original.title}」时会重新自动识别，已有账目保持不变。") },
            scrollText = true,
            dismissButton = { TextButton(onClick = { deleting = false }) { Text("取消") } },
            confirmButton = { TextButton(enabled = !busy, onClick = onDelete) { Text("确认删除", color = MaterialTheme.colorScheme.error) } }
        )
        return
    }
    if (picking) {
        if (income) {
            IncomeSourcePickerDialog(
                entry = LedgerEntry(title = title, type = type, amountCents = 0, incomeSource = tags.firstOrNull()),
                onDismiss = { picking = false },
                onSelected = { tags = listOf(it); picking = false }
            )
        } else {
            RuleExpensePicker(preferences, tags, { picking = false }) { tags = it; picking = false }
        }
        return
    }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (original == null) "新增规则" else if (income) "编辑收入规则" else "编辑支出规则") },
        scrollText = true,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (original == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(EntryType.EXPENSE, EntryType.INCOME).forEach { option ->
                            FilterChip(selected = type == option, onClick = {
                                if (type != option) { type = option; tags = emptyList() }
                            }, label = { Text(if (option == EntryType.EXPENSE) "支出" else "收入") })
                        }
                    }
                }
                OutlinedTextField(
                    title, { title = it }, Modifier.fillMaxWidth(), singleLine = true, isError = duplicate,
                    label = { Text("项目名称") }, shape = LedgerControlShape, colors = glassDialogFieldColors()
                )
                if (duplicate) Text("已有同名规则，请从列表中编辑。", color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall)
                Surface(onClick = { picking = true }, shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(if (income) "收入来源" else "支出标签", style = MaterialTheme.typography.labelLarge)
                            Text(tags.joinToString("、") { ruleTagLabel(type, it) }.ifEmpty { "点击选择" })
                        }
                        SettingsChevron()
                    }
                }
                val hint = when {
                    original?.learned == true -> "这是手动改标签时留下的记忆。保存后，同名新支出会优先使用这条规则。"
                    !income && !preferences.multiTagSelectionEnabled && tags.size > 1 -> "当前只使用第一个标签。开启多标签后会使用全部标签。"
                    else -> "完整名称匹配，忽略英文大小写。保存不会改动已有账目。"
                }
                Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (original != null) TextButton(onClick = { deleting = true }) {
                    Text("删除规则", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        confirmButton = {
            TextButton(enabled = !busy && changed && !duplicate && name.isNotBlank() && tags.isNotEmpty(),
                onClick = { onSave(type, title, tags) }) { Text("保存") }
        }
    )
}

/** Unlike the entry picker, a saved rule can mix groups and leaves. The first choice stays primary. */
@Composable
private fun RuleExpensePicker(
    preferences: AppPreferences, tags: List<String>, onDismiss: () -> Unit, onSave: (List<String>) -> Unit
) {
    val catalog = remember(preferences) { ExpenseTagSearch(preferences) }
    var search by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(tags) }
    val options = remember(catalog, search) { catalog.find(search) }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择支出标签") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RuleSearchField(search, "搜索标签或别名") { search = it }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("已选 ${selected.size} 个，首个为主标签", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    TextButton(enabled = selected.isNotEmpty(), onClick = { selected = emptyList() }) { Text("清空") }
                }
                key(search) {
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 340.dp)) {
                        if (options.isEmpty()) item { Text("没有找到匹配的标签。") }
                        items(options, key = ExpenseTagChoice::id) { choice ->
                            val checked = choice.id in selected
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 52.dp).toggleable(checked, role = Role.Checkbox) {
                                    selected = if (it) selected + choice.id else selected - choice.id
                                },
                                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically
                            ) {
                                MultiLevelMarkerIcon(choice.id, Modifier.size(26.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(choice.label)
                                    val parent = if (choice.item == null) "一级标签" else choice.group.label
                                    Text(if (choice.hidden) "$parent · 已隐藏" else parent,
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Checkbox(checked = checked, onCheckedChange = null)
                            }
                        }
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        confirmButton = { TextButton(enabled = selected.isNotEmpty(), onClick = { onSave(selected) }) { Text("完成") } }
    )
}
