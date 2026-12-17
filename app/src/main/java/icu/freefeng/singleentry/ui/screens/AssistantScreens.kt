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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AssistantSettingsScreen(onBack: () -> Unit) {
    val assistant: LedgerAssistantViewModel = viewModel()
    val focus = LocalFocusManager.current
    val snackbar = remember { SnackbarHostState() }
    var adding by rememberSaveable { mutableStateOf(false) }
    var discoverOnOpen by remember { mutableStateOf(false) }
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
            SettingsTopBar("智能助手", ::close)
        }) { topInset ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = ledgerPagePadding(top = topInset, bottom = 24.dp),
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
                    item(key = "privacy") {
                        Text(
                            "账目在手机上筛选。所选模型会收到问题和查询汇总，必要时还会收到少量匹配的店铺或商品名称。",
                            modifier = Modifier.padding(horizontal = 12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                        modifier = Modifier.alpha(if (canConnect) 1f else 0.48f),
                        enabled = canConnect,
                        onClick = { assistant.discoverModels(draft) }
                    )
                    SettingsDivider()
                    val canTest = canConnect && draft.model.isNotBlank() && draft.model.none(Char::isISOControl)
                    SettingsRowContent(
                        icon = Icons.Outlined.Bolt,
                        title = "测试工具调用并保存",
                        subtitle = "验证工具调用和结果回传，测试时不会发送账目。",
                        modifier = Modifier.alpha(if (canTest) 1f else 0.48f),
                        enabled = canTest,
                        onClick = { assistant.testAndSaveModel(draft) },
                        trailing = {}
                    )
                }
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
