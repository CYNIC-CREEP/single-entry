package icu.freefeng.singleentry.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import icu.freefeng.singleentry.LedgerAssistantViewModel
import icu.freefeng.singleentry.data.*
import icu.freefeng.singleentry.ui.GlassAlertDialog
import icu.freefeng.singleentry.ui.LedgerControlShape
import icu.freefeng.singleentry.ui.SubpageBackHandler
import icu.freefeng.singleentry.ui.formatMoney
import icu.freefeng.singleentry.ui.rememberRootMotionEnabled
import icu.freefeng.singleentry.ui.glassDialogFieldColors
import icu.freefeng.singleentry.ui.ledgerModuleShadow
import icu.freefeng.singleentry.ui.ledgerPagePadding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
@Composable
internal fun AssistantRelatedEntries(label: String, entries: List<LedgerEntry>) {
    if (entries.isEmpty()) return
    val shape = RoundedCornerShape(22.dp)
    val colors = MaterialTheme.colorScheme
    val height = 60.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
    val summary = remember(entries) { assistantBillSummary(entries) }
    val date = remember { SimpleDateFormat("M月d日", Locale.CHINA) }
    val list = rememberLazyListState()
    val boundary = assistantBillScrollBoundary(entries.size)
    // A drag starting on the fixed heading or bottom inset belongs to the same list.
    val dragRows = if (boundary == null) Modifier else Modifier.scrollable(
        state = list, orientation = Orientation.Vertical, reverseDirection = true
    )
    Card(
        modifier = Modifier.fillMaxWidth().ledgerModuleShadow(shape, strength = 0.6f)
            .then(if (boundary == null) Modifier else Modifier.nestedScroll(boundary)),
        shape = shape, colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant.copy(alpha = 0.42f))
    ) {
        Column(Modifier.fillMaxWidth().then(dragRows).padding(horizontal = 16.dp).padding(top = 14.dp)) {
            Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(summary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))
        }
        LazyColumn(
            modifier = Modifier.fillMaxWidth().height(height * minOf(entries.size, AssistantBillViewportRows)),
            state = list,
            contentPadding = PaddingValues(horizontal = 16.dp),
            userScrollEnabled = boundary != null
        ) {
            items(entries, key = { it.id }) { entry ->
                val income = entry.type == EntryType.INCOME
                Row(Modifier.fillMaxWidth().height(height), horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(entry.title, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val detail = remember(entry) {
                            listOfNotNull(date.format(Date(entry.timestamp)), markerLabelOf(entry)?.takeIf(String::isNotBlank),
                                entry.placeName?.takeIf { it.isNotBlank() && it != entry.title }).distinct().joinToString(" · ")
                        }
                        Text(detail, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text((if (income) "+¥" else "−¥") + formatMoney(entry.amountCents), maxLines = 1,
                        fontWeight = FontWeight.SemiBold, color = if (income) colors.tertiary else colors.onSurface)
                }
            }
        }
        Spacer(Modifier.fillMaxWidth().height(6.dp).then(dragRows))
    }
}
private val AssistantControlGap = 8.dp
private val AssistantControlHeight = 56.dp
private val ProviderTransitionEasing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

@Composable
private fun AssistantProviderSelector(
    selectedProvider: AssistantProvider,
    enabled: Boolean,
    onSelect: (AssistantProvider) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    BoxWithConstraints(Modifier.fillMaxWidth().semantics { contentDescription = "模型服务" }) {
        val fitsOneRow = (maxWidth - AssistantControlGap * 2) / 3 >= 76.dp * fontScale
        val providerChip: @Composable (AssistantProvider, Modifier) -> Unit = { provider, modifier ->
            val selected = provider == selectedProvider
            val fill by animateColorAsState(
                if (selected) colors.primaryContainer else colors.surface,
                tween(160, easing = ProviderTransitionEasing),
                label = "assistant_provider_fill"
            )
            val outline by animateColorAsState(
                colors.onSurface.copy(alpha = if (selected) 0.22f else 0.12f),
                tween(160, easing = ProviderTransitionEasing),
                label = "assistant_provider_border"
            )
            FilterChip(
                selected = selected,
                onClick = { onSelect(provider) },
                modifier = modifier.heightIn(min = 48.dp),
                enabled = enabled,
                shape = LedgerControlShape,
                border = BorderStroke(1.dp, outline),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = fill,
                    selectedContainerColor = fill,
                    selectedLabelColor = colors.onPrimaryContainer
                ),
                label = {
                    Text(
                        text = if (provider == AssistantProvider.CUSTOM) "其他" else provider.label,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
            )
        }
        if (fitsOneRow) {
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(AssistantControlGap)
            ) {
                AssistantProvider.entries.forEach { provider ->
                    providerChip(provider, Modifier.weight(1f).fillMaxHeight())
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(AssistantControlGap)) {
                AssistantProvider.entries.forEach { provider ->
                    providerChip(provider, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
internal fun AssistantSettingsScreen(onFillExample: ((String) -> Unit)? = null, onBack: () -> Unit) {
    val assistant: LedgerAssistantViewModel = viewModel()
    val focus = LocalFocusManager.current
    val snackbar = remember { SnackbarHostState() }
    var adding by rememberSaveable { mutableStateOf(false) }
    var discoverOnOpen by remember { mutableStateOf(false) }
    var provider by rememberSaveable { mutableStateOf(AssistantProvider.DEEPSEEK) }
    var choosingSavedModel by rememberSaveable { mutableStateOf(false) }
    var choosingThinking by rememberSaveable { mutableStateOf(false) }
    var choosingPermission by rememberSaveable { mutableStateOf(false) }
    var showingExamples by rememberSaveable { mutableStateOf(false) }
    var deletionCandidate by rememberSaveable { mutableStateOf<String?>(null) }
    val initialProfileRevision = remember { assistant.profileRevision }
    val profiles = assistant.modelProfiles
    val selected = assistant.selectedProfile
    val showSetup = adding || profiles.isEmpty()
    val feedback = assistant.error.ifBlank { assistant.settingsMessage }

    fun close() {
        focus.clearFocus()
        if (showSetup && profiles.isNotEmpty()) adding = false else onBack()
    }

    LaunchedEffect(assistant.profileRevision) {
        if (assistant.profileRevision > initialProfileRevision) {
            focus.clearFocus()
            adding = false
        }
    }
    LaunchedEffect(feedback) {
        if (feedback.isNotBlank()) {
            snackbar.showSnackbar(feedback, duration = SnackbarDuration.Short)
            assistant.clearSettingsFeedback()
        }
    }
    LaunchedEffect(profiles.isEmpty(), selected?.id) {
        if (profiles.isEmpty()) choosingSavedModel = false
        if (selected == null) choosingThinking = false
    }
    SubpageBackHandler(onBack = ::close)
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        icu.freefeng.singleentry.ui.ScrollEdgeLayout(Modifier.fillMaxWidth().weight(1f), topBar = {
            SettingsTopBar("智能助手", ::close)
        }) { topInset ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = ledgerPagePadding(top = topInset, bottom = if (onFillExample == null) 120.dp else 24.dp),
                verticalArrangement = Arrangement.spacedBy(SettingsGroupGap)
            ) {
                if (!assistant.modelSettingsReady) {
                    item { CircularProgressIndicator(Modifier.size(22.dp)) }
                } else if (showSetup) {
                    item(key = "model-setup") {
                        AssistantModelSetup(
                            assistant = assistant,
                            selectedProvider = provider,
                            discoverOnOpen = discoverOnOpen,
                            onDiscoveryStarted = { discoverOnOpen = false },
                            onProviderChanged = { choice ->
                                if (choice != provider) {
                                    focus.clearFocus()
                                    assistant.clearModelList()
                                    provider = choice
                                }
                            }
                        )
                    }
                } else {
                    item(key = "current-model") {
                        SettingsCard {
                            SettingsRowContent(
                                icon = Icons.Outlined.SmartToy,
                                title = "当前模型",
                                subtitle = selected?.displayName ?: "不使用模型",
                                enabled = !assistant.busy,
                                onClick = { choosingSavedModel = true }
                            )
                            SettingsDivider()
                            val canChoose = selected != null && selected.thinkingOptions.size > 1
                            SettingsRowContent(
                                icon = Icons.Outlined.Psychology,
                                title = "思考等级",
                                subtitle = selected?.thinking?.label ?: "—",
                                enabled = !assistant.busy && canChoose,
                                onClick = { choosingThinking = true }
                            ) {
                                if (canChoose) SettingsChevron()
                            }
                        }
                    }
                    item(key = "switch-model") {
                        SettingsCard {
                            SettingsRow(Icons.Outlined.AddCircleOutline, "添加或配置模型") {
                                selected?.provider?.let { provider = it }
                                assistant.clearModelList()
                                adding = true
                            }
                        }
                    }
                }
                if (assistant.modelSettingsReady && (!adding || profiles.isEmpty())) {
                    item(key = "operation-permission") {
                        SettingsCard {
                            SettingsRowContent(
                                icon = Icons.Outlined.Shield,
                                title = "账本操作权限",
                                subtitle = assistant.operationPermission.label,
                                onClick = {
                                    focus.clearFocus()
                                    choosingPermission = true
                                }
                            )
                            SettingsDivider()
                            SettingsRow(Icons.Outlined.ChatBubbleOutline, "对话示例") {
                                focus.clearFocus()
                                showingExamples = true
                            }
                        }
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )
    }
    if (showingExamples) {
        AssistantExamples(
            readOnly = assistant.operationPermission == AssistantPermission.READ_ONLY,
            onDismiss = { showingExamples = false },
            onFillExample = onFillExample
        )
    }
    if (choosingPermission && assistant.modelSettingsReady) {
        AssistantPermissionSheet(
            selected = assistant.operationPermission,
            onDismiss = { choosingPermission = false },
            onSelect = {
                assistant.setOperationPermission(it)
                choosingPermission = false
            }
        )
    }
    if (choosingSavedModel && profiles.isNotEmpty()) {
        SavedAssistantModelsSheet(
            profiles = profiles,
            selectedId = assistant.selectedModelId,
            enabled = !assistant.busy,
            onDismiss = { choosingSavedModel = false },
            onDiscover = {
                if (selected != null) {
                    assistant.prepareActiveModelDiscovery()
                    provider = selected.provider
                    discoverOnOpen = true
                    choosingSavedModel = false
                    adding = true
                }
            },
            onSelect = {
                assistant.selectModel(it)
                choosingSavedModel = false
            },
            onDelete = { deletionCandidate = it }
        )
    }
    if (choosingThinking && selected != null) {
        AssistantThinkingSheet(
            selected = selected.thinking,
            options = selected.thinkingOptions,
            enabled = !assistant.busy,
            onDismiss = { choosingThinking = false },
            onSelect = {
                assistant.updateThinking(it)
                choosingThinking = false
            }
        )
    }
    val toDelete = profiles.firstOrNull { it.id == deletionCandidate }
    if (toDelete != null) {
        GlassAlertDialog(
            onDismissRequest = { deletionCandidate = null },
            title = { Text("删除模型？") },
            text = { Text(toDelete.displayName) },
            confirmButton = {
                TextButton(enabled = !assistant.busy, onClick = {
                    assistant.deleteModel(toDelete.id)
                    deletionCandidate = null
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deletionCandidate = null }) { Text("取消") } }
        )
    }
}

@Composable
private fun AssistantExamples(
    readOnly: Boolean,
    onDismiss: () -> Unit,
    onFillExample: ((String) -> Unit)?
) {
    val examples = remember(readOnly) {
        buildList {
            if (!readOnly) {
                add("记收支" to "今天早餐8元，午餐15元，收入工资5000元")
                add("更正名称" to "把早餐8元改成咖啡8元")
                add("接着修改" to "把第二笔金额改成16元")
                add("更正金额" to "把昨天午饭的金额改成18元")
                add("修改分类" to "把昨天的拿铁标签改成咖啡")
                add("批量调整" to "把这个月的奶茶全部归入饮品")
                add("追加标签" to "给这笔消费再加一个早餐标签")
                add("修改日期" to "这笔应该记在昨天")
                add("关联地点" to "把昨天的午饭地点改成食堂")
                add("每日备注" to "今天和朋友聚餐，记录一下")
                add("设置预算" to "把下个月预算调整为2000元")
                add("核对重复" to "删除昨天重复记的消费")
            }
            add("查账" to "本月在哪些店吃过饭？")
            add("消费分析" to "这个月哪类小额消费最频繁？最大一笔占了多少？")
            add("分析" to "这个月比上月同期多花在哪里？")
        }
    }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("对话示例") },
        text = {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 440.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    val hint = if (onFillExample == null) "长按示例可以复制。" else "点选示例填入聊天框，编辑后再发送。"
                    val scope = if (readOnly) "当前权限为「仅查询」。" else "「这笔」指上次查询或操作的账目。"
                    Text(hint + scope, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                items(examples, key = { it.first }) { (label, example) ->
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        val select = if (onFillExample == null) Modifier else Modifier.clickable(
                            role = Role.Button, onClickLabel = "填入聊天框"
                        ) {
                            onDismiss()
                            onFillExample(example)
                        }
                        Column(Modifier.fillMaxWidth().then(select).padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            if (onFillExample == null) {
                                SelectionContainer { Text(example, style = MaterialTheme.typography.bodyMedium) }
                            } else Text(example, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } }
    )
}

private val AssistantPermission.label: String
    get() = when (this) {
        AssistantPermission.READ_ONLY -> "仅查询"
        AssistantPermission.CONFIRM -> "确认后执行"
        AssistantPermission.DIRECT -> "允许直接执行"
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssistantPermissionSheet(
    selected: AssistantPermission,
    onDismiss: () -> Unit,
    onSelect: (AssistantPermission) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)
        ) {
            item {
                Text("账本操作权限", Modifier.padding(bottom = 8.dp), style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold)
            }
            items(AssistantPermission.entries) { option ->
                val active = option == selected
                val description = when (option) {
                    AssistantPermission.READ_ONLY -> "小橘可以查账和分析收支，不会改动账本。"
                    AssistantPermission.CONFIRM -> "每次先预览改动，你确认后小橘才会保存。"
                    AssistantPermission.DIRECT -> "只有明确指定新标签且只匹配到一笔账时，小橘才会直接改标签。其他操作仍需确认。"
                }
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().selectable(active, role = Role.RadioButton) { onSelect(option) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(option.label, fontWeight = FontWeight.SemiBold)
                            Text(description, style = MaterialTheme.typography.bodySmall,
                                color = LocalContentColor.current.copy(alpha = 0.8f))
                        }
                        RadioButton(selected = active, onClick = null)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssistantModelSetup(
    assistant: LedgerAssistantViewModel,
    selectedProvider: AssistantProvider,
    discoverOnOpen: Boolean,
    onDiscoveryStarted: () -> Unit,
    onProviderChanged: (AssistantProvider) -> Unit
) {
    val motion = rememberRootMotionEnabled()
    var showModels by remember { mutableStateOf(false) }
    val initialModelsRevision = remember { assistant.modelsRevision }
    LaunchedEffect(discoverOnOpen) {
        if (discoverOnOpen) {
            onDiscoveryStarted()
            assistant.discoverModels(assistant.modelDraft(selectedProvider))
        }
    }
    LaunchedEffect(assistant.modelsRevision) {
        if (assistant.modelsRevision > initialModelsRevision && assistant.models.isNotEmpty()) showModels = true
    }
    Column(verticalArrangement = Arrangement.spacedBy(SettingsGroupGap)) {
        AssistantProviderSelector(
            selectedProvider = selectedProvider,
            enabled = !assistant.settingsBusy,
            onSelect = onProviderChanged
        )
        AnimatedContent(
            targetState = selectedProvider,
            transitionSpec = {
                if (motion) {
                    (fadeIn(tween(170, delayMillis = 40, easing = ProviderTransitionEasing)) togetherWith
                        fadeOut(tween(100, easing = ProviderTransitionEasing))).using(
                        androidx.compose.animation.SizeTransform(clip = true) { _, _ ->
                            tween(200, easing = ProviderTransitionEasing)
                        }
                    )
                } else androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
            },
            label = "assistant_provider_form"
        ) { provider ->
            val active = provider == selectedProvider
            var draft by remember(provider) { mutableStateOf(assistant.modelDraft(provider)) }
            var reveal by remember(provider) { mutableStateOf(false) }
            LaunchedEffect(active) { if (!active) reveal = false }
            fun update(endpoint: String = draft.endpoint, model: String = draft.model, key: String = draft.apiKey) {
                draft = AssistantConfig(endpoint, model, key, autoAnalysisEnabled = false)
                assistant.updateModelDraft(provider, draft)
            }
            val canEdit = active && !assistant.settingsBusy
            val address = remember(draft.endpoint) {
                runCatching { assistantCompletionEndpoint(draft.endpoint) }.getOrNull()
            }
            val hasCredential = address != null && draft.apiKey.isNotBlank() &&
                draft.apiKey.none(Char::isISOControl)
            val canConnect = canEdit && !assistant.busy && hasCredential
            val detected = if (active) assistant.models else emptyList()
            val options = detected.ifEmpty { provider.modelIds.map { AssistantCatalogModel(it) } }

            val fieldColors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent
            )
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SettingsGroupGap)) {
                SettingsCard {
                    if (provider == AssistantProvider.CUSTOM) {
                        TextField(
                            value = draft.endpoint,
                            onValueChange = { text ->
                                val next = text.take(500)
                                val newAddress = runCatching { assistantCompletionEndpoint(next) }.getOrNull()
                                val changedService = address != null && address != newAddress
                                if (changedService) reveal = false
                                assistant.clearModelList()
                                update(endpoint = next, key = if (changedService) "" else draft.apiKey)
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = AssistantControlHeight),
                            enabled = canEdit,
                            label = { Text("HTTPS 地址") },
                            leadingIcon = { SettingsIcon(Icons.Outlined.Language) },
                            singleLine = true,
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                        )
                        SettingsDivider()
                    }
                    TextField(
                        value = draft.apiKey,
                        onValueChange = { text ->
                            val next = text.take(4096)
                            if (next.isBlank()) reveal = false
                            assistant.clearModelList()
                            update(key = next)
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = AssistantControlHeight)
                            .semantics { contentDescription = "API Key" },
                        enabled = canEdit,
                        label = { Text("API Key") },
                        leadingIcon = { SettingsIcon(Icons.Outlined.Key) },
                        singleLine = true,
                        colors = fieldColors,
                        visualTransformation = if (active && reveal) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            if (draft.apiKey.isNotBlank()) IconButton(enabled = canEdit, onClick = { reveal = !reveal }) {
                                Icon(
                                    if (reveal) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    if (reveal) "隐藏 API Key" else "显示 API Key"
                                )
                            }
                        }
                    )
                    SettingsDivider()
                    TextField(
                        value = draft.model,
                        onValueChange = { update(model = it.take(120)) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = AssistantControlHeight)
                            .semantics { contentDescription = "模型选择" },
                        enabled = canEdit,
                        label = { Text("模型 ID") },
                        leadingIcon = { SettingsIcon(Icons.Outlined.SmartToy) },
                        singleLine = true,
                        colors = fieldColors,
                        trailingIcon = {
                            if (options.isNotEmpty()) IconButton(enabled = canEdit, onClick = { showModels = true }) {
                                Icon(Icons.Outlined.KeyboardArrowDown, "选择模型")
                            }
                        }
                    )
                }
                SettingsCard {
                    SettingsRowContent(
                        icon = Icons.Outlined.Search,
                        title = "识别服务端模型",
                        enabled = canConnect,
                        onClick = { assistant.discoverModels(draft) }
                    )
                }
                Button(
                    onClick = { assistant.saveModel(draft) },
                    enabled = canConnect && draft.model.isNotBlank() && draft.model.none(Char::isISOControl),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = LedgerControlShape
                ) { Text("保存") }
                if (active && assistant.settingsBusy) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            if (active && showModels && options.isNotEmpty()) {
                ModelIdPickerSheet(options, provider, detected.isNotEmpty(), draft.model, onDismiss = { showModels = false }) {
                    update(model = it)
                    showModels = false
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun SavedAssistantModelsSheet(
    profiles: List<AssistantModelProfile>,
    selectedId: String?,
    enabled: Boolean,
    onDismiss: () -> Unit,
    onDiscover: () -> Unit,
    onSelect: (String?) -> Unit,
    onDelete: (String) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            item {
                Text("已保存的模型", Modifier.padding(bottom = 6.dp), style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold)
            }
            if (selectedId != null) {
                item(key = "discover") {
                    TextButton(onClick = onDiscover, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("识别当前服务的模型", Modifier.weight(1f))
                    }
                }
            }
            item(key = "local") {
                TextButton(
                    onClick = { onSelect(null) },
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("不使用模型", Modifier.weight(1f))
                    if (selectedId == null) Icon(Icons.Outlined.Check, "已选择")
                }
            }
            items(profiles, key = { it.id }) { profile ->
                Surface(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).combinedClickable(
                        enabled = enabled,
                        role = Role.Button,
                        onClickLabel = "使用 ${profile.model}",
                        onLongClickLabel = "删除 ${profile.model}",
                        onLongClick = { onDelete(profile.id) },
                        onClick = { onSelect(profile.id) }
                    ),
                    shape = MaterialTheme.shapes.medium,
                    color = if (profile.id == selectedId) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface
                ) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(profile.displayName)
                            val source = if (profile.provider == AssistantProvider.CUSTOM) {
                                profile.endpoint.removePrefix("https://").removeSuffix("/chat/completions")
                            } else profile.provider.label
                            Text(
                                if (profile.displayName == profile.model) source else "$source · ${profile.model}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (profile.id == selectedId) Icon(Icons.Outlined.Check, "已选择")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssistantThinkingSheet(
    selected: AssistantThinking,
    options: List<AssistantThinking>,
    enabled: Boolean,
    onDismiss: () -> Unit,
    onSelect: (AssistantThinking) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
            Text("思考等级", Modifier.padding(bottom = 6.dp), style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold)
            options.forEach { option ->
                TextButton(
                    onClick = { onSelect(option) },
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(option.label, Modifier.weight(1f))
                    if (option == selected) Icon(Icons.Outlined.Check, "已选择")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModelIdPickerSheet(
    options: List<AssistantCatalogModel>,
    provider: AssistantProvider,
    detected: Boolean,
    selected: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().imePadding().padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (detected) "服务端模型" else "预置模型", style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold)
            OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), shape = LedgerControlShape,
                label = { Text("搜索模型") }, singleLine = true, colors = glassDialogFieldColors())
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                items(options.filter {
                    it.id.contains(search, ignoreCase = true) || it.displayName(provider).contains(search, ignoreCase = true)
                }, key = { it.id }) { option ->
                    TextButton(onClick = { onSelect(option.id) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        val name = option.displayName(provider)
                        Column(Modifier.weight(1f)) {
                            Text(name)
                            if (name != option.id) Text(option.id, style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (selected == option.id) Icon(Icons.Outlined.Check, "已选择")
                    }
                }
            }
        }
    }
}
