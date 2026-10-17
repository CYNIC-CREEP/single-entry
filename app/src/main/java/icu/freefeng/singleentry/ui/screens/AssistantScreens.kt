package icu.freefeng.singleentry.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import icu.freefeng.singleentry.LedgerAssistantViewModel
import icu.freefeng.singleentry.AssistantAppSession
import icu.freefeng.singleentry.data.*
import icu.freefeng.singleentry.ui.formatMoney
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun LedgerAssistantScreen(
    entries: List<LedgerEntry>,
    preferences: AppPreferences,
    onConfigure: () -> Unit,
    onBackToOverview: () -> Unit,
    isVisible: Boolean = true
) {
    val assistant: LedgerAssistantViewModel = viewModel()
    val referenceTime = rememberHomeReferenceTime()
    var facts by remember { mutableStateOf<LedgerAssistantFacts?>(null) }
    var showQuestion by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var foreground by remember { mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            foreground = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(entries, preferences, referenceTime) {
        // referenceTime triggers re-entry/date changes, but can predate a newly saved entry.
        val capturedAt = System.currentTimeMillis()
        facts = withContext(Dispatchers.Default) { buildLedgerAssistantFacts(entries, preferences, capturedAt) }
    }
    val sessionStartedAt = AssistantAppSession.startedAt
    LaunchedEffect(facts?.summary, facts?.questionSummary, assistant.initialized, assistant.configRevision, assistant.busy, isVisible, foreground, sessionStartedAt) {
        val current = facts ?: return@LaunchedEffect
        assistant.bindFacts(current)
        if (!isVisible || !foreground || assistant.busy) return@LaunchedEffect
        if (!assistant.shouldAutomaticallyAnalyze(current)) return@LaunchedEffect
        delay(800L)
        assistant.generateReport(current, automatic = true)
    }

    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        icu.freefeng.singleentry.ui.ScrollEdgeLayout(Modifier.fillMaxSize(), topBar = {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TextButton(onClick = onBackToOverview) {
                    Text("下滑返回概览", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }) { topInset ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                overscrollEffect = null,
                contentPadding = PaddingValues(start = 22.dp, top = topInset + 10.dp, end = 22.dp, bottom = 140.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "title") {
                    Text("小橘分析师", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                    Text("消费观察、预算提醒与趋势预测", Modifier.padding(top = 6.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                facts?.let { current ->
                    item(key = "metrics") { AssistantMetrics(current) }
                    if (current.categoryTotals.isNotEmpty()) {
                        item(key = "categories") {
                            AssistantSection("支出结构 · 本地核算") {
                                current.categoryTotals.take(3).forEach { (label, cents) ->
                                    Row(Modifier.fillMaxWidth()) {
                                        Text(label, Modifier.weight(1f))
                                        Text("¥${formatMoney(cents)}", fontWeight = FontWeight.Medium)
                                    }
                                    LinearProgressIndicator(
                                        progress = { if (current.monthExpenseCents > 0) (cents.toDouble() / current.monthExpenseCents).toFloat().coerceIn(0f, 1f) else 0f },
                                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        drawStopIndicator = {}
                                    )
                                }
                            }
                        }
                    }
                }
                item(key = "analysis_status") {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("AI 主动观察", fontWeight = FontWeight.SemiBold)
                            Text(
                                when {
                                    !assistant.configured -> "配置后进入本页即可主动分析"
                                    assistant.reportBusy -> "正在整理观察与建议…"
                                    !assistant.autoAnalysisEnabled -> "自动分析已关闭，可手动生成"
                                    assistant.reportAt > 0 -> "更新于 ${SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(Date(assistant.reportAt))}"
                                    else -> "首次进入生成，之后保留上次观察"
                                },
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (assistant.configured) {
                            TextButton(onClick = { facts?.let { assistant.generateReport(it) } }, enabled = !assistant.busy && (facts?.transactionCount ?: 0) > 0) {
                                Text(if (assistant.report == null) "生成" else "刷新")
                            }
                        }
                    }
                    if (assistant.reportStale) Text("账目已变化，当前保留上次报告；可手动刷新。",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!assistant.configured) item(key = "configure") {
                    Button(onClick = onConfigure, modifier = Modifier.fillMaxWidth()) { Text("配置模型连接") }
                }
                if (assistant.reportBusy) item(key = "progress") {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp)))
                }
                if (assistant.reportError.isNotBlank()) item(key = "error") {
                    Text("${assistant.reportError}。已暂停自动重试，可点击刷新。", color = MaterialTheme.colorScheme.error)
                }
                val report = assistant.report
                if (report != null) {
                    listOf("消费观察" to report.overview, "预算提醒" to report.budget,
                        "月底预测" to report.forecast, "行动建议" to report.suggestions).forEach { (title, body) ->
                        if (body.isNotBlank()) item(key = title) {
                            AssistantSection("$title · AI") { SelectionContainer { Text(body, style = MaterialTheme.typography.bodyLarge) } }
                        }
                    }
                } else if (!assistant.reportBusy) item(key = "empty_analysis") {
                    AssistantSection("等待新的观察") {
                        Text(
                            if ((facts?.transactionCount ?: 0) == 0) "先记录几笔收支，小橘会根据真实账目分析。"
                            else "本地统计已经准备好，模型观察会展示在这里。",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                item(key = "privacy") {
                    Text("主动分析只发送分类汇总、收支和预算；不发送逐笔明细、备注或店铺。可在更多功能中关闭。预测基于已记录数据，仅供消费规划参考。",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        FloatingActionButton(
            onClick = { showQuestion = true },
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding()
                .padding(end = 20.dp, bottom = 78.dp).size(60.dp),
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) { Icon(Icons.Rounded.QuestionAnswer, "问一问 AI", Modifier.size(24.dp)) }
    }
    if (showQuestion) AssistantQuestionSheet(
        assistant, facts, onDismiss = { showQuestion = false },
        onConfigure = { showQuestion = false; onConfigure() }
    )
}

@Composable
private fun AssistantSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssistantMetrics(facts: LedgerAssistantFacts) {
    FlowRow(Modifier.fillMaxWidth(), maxItemsInEachRow = 2,
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val remaining = facts.budgetCents - facts.monthExpenseCents
        listOf(
            "本月支出" to "¥${formatMoney(facts.monthExpenseCents)}",
            (if (remaining < 0 && facts.budgetCents > 0) "预算超出" else "预算剩余") to
                if (facts.budgetCents > 0) "¥${formatMoney(kotlin.math.abs(remaining))}" else "未设置",
            "月底消费估算" to (facts.projectedMonthExpenseCents?.let { "¥${formatMoney(it)}" } ?: "样本不足"),
            "记录覆盖" to "${facts.observedDays} 天"
        ).forEach { (label, value) ->
            Card(
                modifier = Modifier.weight(1f), shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp).heightIn(min = 76.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssistantQuestionSheet(
    assistant: LedgerAssistantViewModel,
    facts: LedgerAssistantFacts?,
    onDismiss: () -> Unit,
    onConfigure: () -> Unit
) {
    var question by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 600.dp).verticalScroll(rememberScrollState()).imePadding()
                .padding(start = 22.dp, end = 22.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("问一问小橘", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(question, { question = it.take(800) }, Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp), minLines = 2, maxLines = 5,
                placeholder = { Text("例如：所有账单累计支出多少？") })
            if (assistant.configured) {
                Button(onClick = { facts?.let { assistant.ask(it, question) } },
                    enabled = !assistant.busy && facts != null && question.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                    Text(if (assistant.busy) "正在处理…" else "发送问题")
                }
            } else Button(onClick = onConfigure, modifier = Modifier.fillMaxWidth()) { Text("先配置模型连接") }
            if (assistant.questionError.isNotBlank()) Text(assistant.questionError, color = MaterialTheme.colorScheme.error)
            if (assistant.answer.isNotBlank()) SelectionContainer { Text(assistant.answer) }
            Text("默认简短回答，可要求详细分析。提问会发送问题、主账本全历史收支及标签汇总，不发送逐笔明细或备注；服务商可能计费。",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun AssistantSettingsScreen(onBack: () -> Unit) {
    val assistant: LedgerAssistantViewModel = viewModel()
    var provider by remember { mutableStateOf(AssistantProvider.DEEPSEEK) }
    var endpoint by remember { mutableStateOf(AssistantProvider.DEEPSEEK.baseUrl) }
    var model by remember { mutableStateOf(AssistantProvider.DEEPSEEK.modelIds.first()) }
    var apiKey by remember { mutableStateOf("") }
    var autoAnalysis by remember { mutableStateOf(true) }
    var revealKey by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(false) }
    var showModels by remember { mutableStateOf(false) }
    val initialModelsRevision = remember { assistant.modelsRevision }
    LaunchedEffect(Unit) {
        assistant.clearSettingsFeedback()
        val config = assistant.loadConfiguration()
        if (config.endpoint.isNotBlank()) {
            endpoint = config.endpoint
            provider = AssistantProvider.forEndpoint(config.endpoint)
            model = config.model
        }
        apiKey = config.apiKey
        autoAnalysis = config.autoAnalysisEnabled
        loaded = true
    }
    LaunchedEffect(assistant.modelsRevision) {
        if (assistant.modelsRevision > initialModelsRevision && assistant.models.isNotEmpty()) showModels = true
    }
    fun config() = AssistantConfig(endpoint, model, apiKey, autoAnalysis)
    BackHandler(onBack = onBack)
    icu.freefeng.singleentry.ui.ScrollEdgeLayout(Modifier.fillMaxSize().statusBarsPadding(), topBar = {
            Row(Modifier.padding(horizontal = 22.dp, vertical = 8.dp)) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回") }
                Text("智能助手", Modifier.padding(top = 10.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            }
    }) { topInset ->
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = topInset + 8.dp, bottom = 130.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("选择模型服务", fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistantProvider.entries.forEach { choice ->
                    FilterChip(
                        selected = provider == choice, enabled = loaded && !assistant.busy, label = { Text(choice.label) },
                        onClick = {
                            if (provider != choice) {
                                provider = choice
                                endpoint = choice.baseUrl
                                model = choice.modelIds.firstOrNull().orEmpty()
                                apiKey = "" // Never reuse a credential across different service origins.
                                assistant.clearModelList()
                            }
                        }
                    )
                }
            }
        }
        if (provider == AssistantProvider.CUSTOM) item {
            OutlinedTextField(endpoint, { endpoint = it.take(500); assistant.clearModelList() }, Modifier.fillMaxWidth(),
                enabled = loaded && !assistant.busy, label = { Text("HTTPS 服务地址") }, singleLine = true,
                shape = RoundedCornerShape(22.dp), placeholder = { Text("https://你的中转站/v1") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
        } else item {
            Text("已预置官方地址和默认模型，只需填写对应的 Key。", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(endpoint.removeSuffix("/chat/completions"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (provider == AssistantProvider.MIMO) Text("Token Plan 请选自定义并填写平台提供的专属地址。",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            OutlinedTextField(
                apiKey, { apiKey = it.take(4096); assistant.clearModelList() }, Modifier.fillMaxWidth(),
                enabled = loaded && !assistant.busy, label = { Text("API Key") }, singleLine = true,
                shape = RoundedCornerShape(22.dp),
                visualTransformation = if (revealKey) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = { TextButton(onClick = { revealKey = !revealKey }) { Text(if (revealKey) "隐藏" else "显示") } }
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { assistant.discoverModels(config()) },
                    enabled = loaded && !assistant.busy && apiKey.isNotBlank() && endpoint.isNotBlank(),
                    shape = RoundedCornerShape(20.dp)) { Text("识别") }
                OutlinedTextField(model, { model = it.take(120); assistant.clearSettingsFeedback() }, Modifier.weight(1f),
                    enabled = loaded && !assistant.busy, label = { Text("模型名称") }, singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    trailingIcon = {
                        IconButton(onClick = { showModels = true }, enabled = assistant.models.isNotEmpty() || provider.modelIds.isNotEmpty()) {
                            Icon(Icons.Rounded.ExpandMore, "选择模型")
                        }
                    })
            }
            Text("识别读取服务端模型列表；未提供列表时可选预置模型，也可手填。",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("进入助手主动分析", fontWeight = FontWeight.SemiBold)
                    Text("自动分析间隔12小时，重新进入应用时按需更新。仅发送汇总，也可手动刷新。",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = autoAnalysis, onCheckedChange = { autoAnalysis = it; assistant.clearSettingsFeedback() }, enabled = loaded && !assistant.busy)
            }
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { assistant.saveConfiguration(config()) }, enabled = loaded && !assistant.busy) { Text("保存配置") }
                OutlinedButton(onClick = { assistant.testConnection(config()) }, enabled = loaded && !assistant.busy) { Text("测试连接") }
            }
        }
        if (assistant.busy) item { Text("正在处理…", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (assistant.settingsMessage.isNotBlank()) item { Text(assistant.settingsMessage) }
        if (assistant.error.isNotBlank()) item { Text(assistant.error, color = MaterialTheme.colorScheme.error) }
        item {
            Text("本地核算 → 消费观察 → 预算提醒 → 预测解释 → 行动建议",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Key 仅在本机加密保存，不进入备份。切换服务会清空输入的 Key，避免发送给不同服务。模型分析和连接测试可能计费。",
                Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            TextButton(onClick = {
                assistant.clearConfiguration()
                if (!assistant.busy) { endpoint = provider.baseUrl; model = provider.modelIds.firstOrNull().orEmpty(); apiKey = "" }
            }, enabled = loaded && !assistant.busy) { Text("清除本机配置", color = MaterialTheme.colorScheme.error) }
        }
    }
    }
    if (showModels) {
        var search by remember { mutableStateOf("") }
        val liveModels = assistant.models
        val ids = liveModels.ifEmpty { provider.modelIds }
        ModalBottomSheet(onDismissRequest = { showModels = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Column(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(if (liveModels.isEmpty()) "预置模型 · 尚未检测" else "服务返回的模型", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
                    label = { Text("搜索模型") }, singleLine = true)
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                    items(ids.filter { it.contains(search, ignoreCase = true) }, key = { it }) { id ->
                        TextButton(onClick = { model = id; showModels = false; assistant.clearSettingsFeedback() }, modifier = Modifier.fillMaxWidth()) {
                            Text(id, Modifier.weight(1f))
                            if (model == id) Icon(Icons.Rounded.Check, "已选择")
                        }
                    }
                }
                TextButton(onClick = { showModels = false }) { Text("返回手动填写") }
            }
        }
    }
}
