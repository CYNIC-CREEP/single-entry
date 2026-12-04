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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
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
internal fun AssistantRelatedEntries(evidence: AssistantLedgerEvidence, initiallyExpanded: Boolean) {
    val entries = evidence.entries
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val shape = RoundedCornerShape(20.dp)
    Card(
        modifier = Modifier.fillMaxWidth().ledgerModuleShadow(shape, strength = 0.68f),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f))
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.fillMaxWidth().then(if (entries.isEmpty()) Modifier else Modifier.heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClickLabel = if (expanded) "收起相关账目" else "展开相关账目") {
                        expanded = !expanded
                    }),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(evidence.label, fontWeight = FontWeight.SemiBold)
                    Text(evidence.scope, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (evidence.summary.isNotBlank()) Text(evidence.summary, style = MaterialTheme.typography.bodyMedium)
                    if (entries.isNotEmpty()) Text("相关账目 · ${evidence.matchedCount} 笔", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (entries.isNotEmpty()) Icon(
                    if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null
                )
            }
            if (expanded && entries.isNotEmpty()) {
                val ranked = evidence.order != AssistantQueryOrder.RECENT
                val dates = remember(entries) {
                    val format = SimpleDateFormat("yyyy年M月d日", Locale.CHINA)
                    entries.associate { it.id to format.format(Date(it.timestamp)) }
                }
                val groups = remember(entries, dates, ranked) {
                    if (ranked) mapOf("" to entries) else entries.groupBy { dates.getValue(it.id) }
                }
                groups.forEach { (day, dayEntries) ->
                    if (day.isNotBlank()) Text(day, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    dayEntries.forEach { entry ->
                        Row(
                            Modifier.fillMaxWidth().padding(start = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(entry.title, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                val detail = listOfNotNull(
                                    dates[entry.id].takeIf { ranked },
                                    markerLabelOf(entry)?.takeIf { it.isNotBlank() },
                                    entry.placeName?.takeIf { it.isNotBlank() },
                                    listOfNotNull(entry.routeOrigin, entry.routeDestination)
                                        .filter(String::isNotBlank).joinToString(" → ").takeIf(String::isNotBlank)
                                ).joinToString(" · ")
                                if (detail.isNotBlank()) {
                                    Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text(
                                (if (entry.type == EntryType.INCOME) "+" else "-") + "¥${formatMoney(entry.amountCents)}",
                                fontWeight = FontWeight.Medium,
                                color = if (entry.type == EntryType.INCOME) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                if (entries.size < evidence.matchedCount) {
                    Text("显示 ${entries.size} 笔，共 ${evidence.matchedCount} 笔。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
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
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        val fitsOneRow = (maxWidth - AssistantControlGap * 2) / 3 >= 76.dp * fontScale
        val providerChip: @Composable (AssistantProvider, Modifier) -> Unit = { provider, modifier ->
            val selected = provider == selectedProvider
            val fill by animateColorAsState(
                if (selected) colors.primaryContainer else colors.surface,
                tween(160, easing = ProviderTransitionEasing),
                label = "assistant_provider_fill"
            )
            val outline by animateColorAsState(
                if (selected) colors.outlineVariant else colors.outline.copy(alpha = 0.34f),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AssistantSettingsScreen(onBack: () -> Unit) {
    val assistant: LedgerAssistantViewModel = viewModel()
    val focus = LocalFocusManager.current
    val snackbar = remember { SnackbarHostState() }
    var adding by rememberSaveable { mutableStateOf(false) }
    var provider by rememberSaveable { mutableStateOf(AssistantProvider.DEEPSEEK) }
    var choosingSavedModel by rememberSaveable { mutableStateOf(false) }
    var choosingThinking by rememberSaveable { mutableStateOf(false) }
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
            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = ::close) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回") }
                Text("智能助手", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            }
        }) { topInset ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = ledgerPagePadding(top = topInset + 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!assistant.modelSettingsReady) {
                    item { CircularProgressIndicator(Modifier.size(22.dp)) }
                } else if (showSetup) {
                    item(key = "model-setup") {
                        AssistantModelSetup(
                            assistant = assistant,
                            selectedProvider = provider,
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
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AssistantPreferenceField("当前模型", selected?.model ?: "不使用模型", enabled = !assistant.busy) {
                                choosingSavedModel = true
                            }
                            Text(
                                "账目在手机上筛选。问到店铺或商品时，少量匹配名称会发给所选模型。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    item(key = "thinking") {
                        AssistantPreferenceField(
                            label = "思考等级",
                            value = selected?.thinking?.label ?: "—",
                            enabled = !assistant.busy && selected != null && selected.thinkingOptions.size > 1,
                            onClick = { choosingThinking = true }
                        )
                    }
                    item(key = "switch-model") {
                        OutlinedButton(
                            onClick = {
                                selected?.provider?.let { provider = it }
                                assistant.clearModelList()
                                adding = true
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            shape = LedgerControlShape
                        ) { Text("切换模型") }
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )
    }
    if (choosingSavedModel && profiles.isNotEmpty()) {
        SavedAssistantModelsSheet(
            profiles = profiles,
            selectedId = assistant.selectedModelId,
            enabled = !assistant.busy,
            onDismiss = { choosingSavedModel = false },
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
            text = { Text(toDelete.model) },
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
private fun AssistantPreferenceField(label: String, value: String, enabled: Boolean = true, onClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        OutlinedButton(
            enabled = enabled,
            onClick = onClick,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = LedgerControlShape
        ) {
            Text(value, Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (enabled) Icon(Icons.Rounded.ExpandMore, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssistantModelSetup(
    assistant: LedgerAssistantViewModel,
    selectedProvider: AssistantProvider,
    onProviderChanged: (AssistantProvider) -> Unit
) {
    val motion = rememberRootMotionEnabled()
    var showModels by remember { mutableStateOf(false) }
    val initialModelsRevision = remember { assistant.modelsRevision }
    LaunchedEffect(assistant.modelsRevision) {
        if (assistant.modelsRevision > initialModelsRevision && assistant.models.isNotEmpty()) showModels = true
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column {
            Text("选择模型服务", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            AssistantProviderSelector(
                selectedProvider = selectedProvider,
                enabled = !assistant.settingsBusy,
                onSelect = onProviderChanged
            )
        }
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
            val availableIds = (if (active) assistant.models else emptyList()).ifEmpty { provider.modelIds }

            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (provider == AssistantProvider.CUSTOM) {
                    OutlinedTextField(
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
                        singleLine = true,
                        shape = LedgerControlShape,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft.apiKey,
                        onValueChange = { text ->
                            val next = text.take(4096)
                            if (next.isBlank()) reveal = false
                            assistant.clearModelList()
                            update(key = next)
                        },
                        modifier = Modifier.weight(1f).heightIn(min = AssistantControlHeight)
                            .semantics { contentDescription = "API Key" },
                        enabled = canEdit,
                        placeholder = { Text("API Key") },
                        singleLine = true,
                        shape = LedgerControlShape,
                        visualTransformation = if (active && reveal) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            if (draft.apiKey.isNotBlank()) IconButton(enabled = canEdit, onClick = { reveal = !reveal }) {
                                Icon(
                                    if (reveal) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    if (reveal) "隐藏 API Key" else "显示 API Key"
                                )
                            }
                        }
                    )
                    AssistantSetupAction(Icons.Rounded.Search, "识别模型", canConnect) { assistant.discoverModels(draft) }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft.model,
                        onValueChange = { update(model = it.take(120)) },
                        modifier = Modifier.weight(1f).heightIn(min = AssistantControlHeight)
                            .semantics { contentDescription = "模型选择" },
                        enabled = canEdit,
                        placeholder = { Text("模型选择") },
                        singleLine = true,
                        shape = LedgerControlShape,
                        trailingIcon = {
                            if (availableIds.isNotEmpty()) IconButton(enabled = canEdit, onClick = { showModels = true }) {
                                Icon(Icons.Rounded.ExpandMore, "选择模型")
                            }
                        }
                    )
                    AssistantSetupAction(
                        Icons.Rounded.Bolt, "测试连接并保存模型",
                        canConnect && draft.model.isNotBlank() && draft.model.none(Char::isISOControl)
                    ) { assistant.testAndSaveModel(draft) }
                }
                if (active && assistant.settingsBusy) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            if (active && showModels && availableIds.isNotEmpty()) {
                ModelIdPickerSheet(availableIds, draft.model, onDismiss = { showModels = false }) {
                    update(model = it)
                    showModels = false
                }
            }
        }
    }
}

@Composable
private fun AssistantSetupAction(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    OutlinedIconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp),
        enabled = enabled,
        shape = CircleShape,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = if (enabled) 0.38f else 0.14f))
    ) { Icon(icon, contentDescription = description, modifier = Modifier.size(21.dp)) }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun SavedAssistantModelsSheet(
    profiles: List<AssistantModelProfile>,
    selectedId: String?,
    enabled: Boolean,
    onDismiss: () -> Unit,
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
                Text("当前模型", Modifier.padding(bottom = 6.dp), style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold)
            }
            item(key = "local") {
                TextButton(
                    onClick = { onSelect(null) },
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("不使用模型", Modifier.weight(1f))
                    if (selectedId == null) Icon(Icons.Rounded.Check, "已选择")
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
                            Text(profile.model, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            val source = if (profile.provider == AssistantProvider.CUSTOM) {
                                profile.endpoint.removePrefix("https://").removeSuffix("/chat/completions")
                            } else profile.provider.label
                            Text(
                                source,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (profile.id == selectedId) Icon(Icons.Rounded.Check, "已选择")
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
                    if (option == selected) Icon(Icons.Rounded.Check, "已选择")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModelIdPickerSheet(ids: List<String>, selected: String, onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    var search by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().imePadding().padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("选择模型", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), shape = LedgerControlShape,
                label = { Text("搜索模型") }, singleLine = true, colors = glassDialogFieldColors())
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                items(ids.filter { it.contains(search, ignoreCase = true) }, key = { it }) { id ->
                    TextButton(onClick = { onSelect(id) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(id, Modifier.weight(1f))
                        if (selected == id) Icon(Icons.Rounded.Check, "已选择")
                    }
                }
            }
        }
    }
}
