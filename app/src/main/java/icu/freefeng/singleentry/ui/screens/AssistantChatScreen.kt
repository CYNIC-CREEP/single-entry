package icu.freefeng.singleentry.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import icu.freefeng.singleentry.LedgerAssistantViewModel
import icu.freefeng.singleentry.ProblemUploadState
import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.AssistantAppAction
import icu.freefeng.singleentry.data.AssistantChatDay
import icu.freefeng.singleentry.data.AssistantChatTurn
import icu.freefeng.singleentry.data.AssistantLedgerAction
import icu.freefeng.singleentry.data.LedgerAssistantFacts
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.Place
import icu.freefeng.singleentry.data.ProblemIssueDraft
import icu.freefeng.singleentry.data.assistantChatDay
import icu.freefeng.singleentry.data.assistantLedgerAction
import icu.freefeng.singleentry.data.buildLedgerAssistantFacts
import icu.freefeng.singleentry.ui.GlassAlertDialog
import icu.freefeng.singleentry.ui.LocalPageBackgroundColor
import icu.freefeng.singleentry.ui.LedgerControlShape
import icu.freefeng.singleentry.ui.LedgerPanelCorner
import icu.freefeng.singleentry.ui.SubpageBackHandler
import icu.freefeng.singleentry.ui.ledgerPageGutter
import icu.freefeng.singleentry.ui.ledgerPagePadding
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val ChatDateFormatter = DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.SIMPLIFIED_CHINESE)
private val ChatMessageEdgeHeight = 18.dp

private fun chatDateLabel(day: String): String =
    runCatching { LocalDate.parse(day).format(ChatDateFormatter) }.getOrDefault(day)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AssistantChatScreen(
    entries: List<LedgerEntry>,
    places: List<Place>,
    preferences: AppPreferences,
    onBack: () -> Unit,
    onConfigure: () -> Unit,
    onAppAction: (AssistantAppAction) -> Unit,
    recognize: (List<LedgerEntry>) -> List<LedgerEntry>,
    onSaveRelabel: (LedgerEntry, LedgerEntry) -> Boolean,
    problemUploadState: ProblemUploadState,
    onUploadProblems: (List<ProblemIssueDraft>) -> Unit,
    onDismissProblemUploadState: () -> Unit
) {
    val assistant: LedgerAssistantViewModel = viewModel()
    val clock = rememberHomeReferenceTime()
    val today = remember(clock) { assistantChatDay(clock) }
    var historyDay by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteDay by rememberSaveable { mutableStateOf<String?>(null) }
    var draft by rememberSaveable { mutableStateOf("") }
    var followSentDay by remember { mutableStateOf<String?>(null) }
    var pendingRelabel by remember { mutableStateOf<AssistantLedgerAction.Relabel?>(null) }
    var feedbackText by rememberSaveable { mutableStateOf<String?>(null) }
    val messagePositions = rememberSaveableStateHolder()
    val sessions = assistant.chatDays
    val selectedDay = historyDay ?: today
    val isToday = selectedDay == today
    val turns = sessions.firstOrNull { it.day == selectedDay }?.turns.orEmpty()
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val paper = LocalPageBackgroundColor.current
    val ledgerById = remember(entries) { entries.associateBy { it.id } }
    // Keep the previous computation out of a send when the ledger input changes.
    var facts by remember(entries, places, preferences, clock) { mutableStateOf<LedgerAssistantFacts?>(null) }
    LaunchedEffect(entries, places, preferences, clock) {
        val now = System.currentTimeMillis()
        val current = withContext(Dispatchers.Default) {
            buildLedgerAssistantFacts(entries, preferences, now, places = places)
        }
        assistant.bindFacts(current)
        facts = current
    }
    fun chooseDay(day: String) {
        historyDay = day.takeUnless { it == today }
        scope.launch { drawer.close() }
    }
    fun back() {
        if (drawer.currentValue != DrawerValue.Closed || drawer.targetValue != DrawerValue.Closed) {
            scope.launch { drawer.close() }
        } else {
            onBack()
        }
    }
    fun send() {
        val snapshot = facts ?: return
        when (val action = assistantLedgerAction(draft)) {
            is AssistantLedgerAction.Relabel -> {
                focus.clearFocus()
                pendingRelabel = action
                return
            }
            is AssistantLedgerAction.Feedback -> {
                focus.clearFocus()
                if (problemUploadState != ProblemUploadState.Uploading) onDismissProblemUploadState()
                feedbackText = action.text
                draft = ""
                assistant.recordLocalLedgerAction(action.question, "反馈草稿写好啦，检查后再上传 🍊")
                followSentDay = today
                return
            }
            null -> Unit
        }
        if (assistant.ask(snapshot, draft, entries, places, preferences, recognize)) {
            followSentDay = today
            draft = ""
        }
    }
    SubpageBackHandler(onBack = ::back)
    ModalNavigationDrawer(
        drawerState = drawer,
        gesturesEnabled = drawer.isOpen,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.widthIn(max = 320.dp),
                drawerContainerColor = MaterialTheme.colorScheme.surface
            ) {
                AssistantConversationList(
                    sessions = sessions,
                    today = today,
                    selectedDay = selectedDay,
                    onChoose = ::chooseDay,
                    onDelete = { deleteDay = it },
                    onClose = { scope.launch { drawer.close() } }
                )
            }
        }
    ) {
        Surface(Modifier.fillMaxSize(), color = paper, contentColor = MaterialTheme.colorScheme.onSurface) {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                ChatToolbar(
                    needsModelConfiguration = assistant.modelSettingsReady && !assistant.configured,
                    onHistory = {
                        focus.clearFocus()
                        scope.launch { drawer.open() }
                    },
                    onConfigure = onConfigure,
                    onClose = ::back
                )
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    messagePositions.SaveableStateProvider(selectedDay) {
                        val list = rememberLazyListState()
                        var lastSeenQuestion by rememberSaveable { mutableStateOf<String?>(null) }
                        val latest = turns.lastOrNull()?.id
                        LaunchedEffect(latest) {
                            if (latest == null || latest == lastSeenQuestion) return@LaunchedEffect
                            val follow = followSentDay == selectedDay
                            if (follow) followSentDay = null
                            val latestQuestionIndex = turns.lastIndex * 2
                            val atRecentTurn = lastSeenQuestion != null && list.firstVisibleItemIndex >=
                                (latestQuestionIndex - 2).coerceAtLeast(0)
                            if (lastSeenQuestion == null || follow || atRecentTurn) {
                                list.scrollToItem(latestQuestionIndex)
                            }
                            lastSeenQuestion = latest
                        }
                        if (turns.isEmpty()) {
                            AssistantConversationEmpty(
                                ready = assistant.initialized,
                                isToday = isToday,
                                configured = assistant.configured,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.widthIn(max = 700.dp).fillMaxWidth().fillMaxHeight()
                                    .clipToBounds()
                                    .drawWithCache {
                                        val fadeHeight = ChatMessageEdgeHeight.toPx().coerceAtMost(size.height)
                                        val fade = Brush.verticalGradient(
                                            colors = listOf(paper, paper.copy(alpha = 0f)),
                                            endY = fadeHeight
                                        )
                                        onDrawWithContent {
                                            drawContent()
                                            if (list.canScrollBackward && fadeHeight > 0f) {
                                                drawRect(fade, size = Size(size.width, fadeHeight))
                                            }
                                        }
                                    },
                                state = list,
                                contentPadding = ledgerPagePadding(top = ChatMessageEdgeHeight, bottom = 22.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                turns.forEach { turn ->
                                    item(key = "question-${turn.id}") { UserChatBubble(turn.question) }
                                    item(key = "reply-${turn.id}") {
                                        val pending = assistant.activeChatTurnId == turn.id
                                        AssistantChatReply(turn, ledgerById, pending, if (pending) assistant.streamingReply else "",
                                            onAppAction = onAppAction.takeIf { isToday && !assistant.busy })
                                    }
                                }
                            }
                        }
                    }
                }
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = ledgerPageGutter(), vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (assistant.chatHistoryError.isNotBlank()) {
                        Text(
                            assistant.chatHistoryError,
                            modifier = Modifier.widthIn(max = 670.dp).fillMaxWidth().padding(start = 8.dp, bottom = 6.dp),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (isToday) {
                        AssistantChatComposer(
                            question = draft,
                            onChange = { draft = it.take(800) },
                            canSend = assistant.initialized && !assistant.busy && facts != null && draft.isNotBlank(),
                            onSend = ::send
                        )
                    } else {
                        TextButton(onClick = { historyDay = null }) { Text("返回今天继续聊") }
                    }
                }
            }
        }
    }
    deleteDay?.let { day ->
        GlassAlertDialog(
            onDismissRequest = { deleteDay = null },
            title = { Text("删除这一天的对话？") },
            text = { Text("${chatDateLabel(day)}的对话会从本机移除。") },
            confirmButton = {
                TextButton(onClick = {
                    assistant.deleteChatDay(day)
                    messagePositions.removeState(day)
                    if (historyDay == day) historyDay = null
                    deleteDay = null
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleteDay = null }) { Text("取消") } }
        )
    }
    pendingRelabel?.let { request ->
        val evidence = remember(turns, ledgerById) {
            turns.asReversed().firstOrNull { it.evidence.isNotEmpty() }?.evidence.orEmpty()
                .flatMap { it.resolve(ledgerById).entries }.distinctBy(LedgerEntry::id)
        }
        AssistantRelabelDialog(
            request = request,
            entries = entries,
            recentEntries = evidence,
            preferences = preferences,
            canSuggestWithModel = assistant.configured,
            suggestWithModel = assistant::suggestLedgerRelabel,
            onDismiss = { pendingRelabel = null },
            onApply = { original, updated, displayName ->
                if (!onSaveRelabel(original, updated)) false else {
                    assistant.recordLocalLedgerAction(request.question, "改好啦，新的标签是「$displayName」🍊")
                    followSentDay = today
                    pendingRelabel = null
                    draft = ""
                    true
                }
            },
            onDraftFeedback = { suggestedTag ->
                pendingRelabel = null
                if (problemUploadState != ProblemUploadState.Uploading) onDismissProblemUploadState()
                feedbackText = "建议新增账单标签：$suggestedTag"
                assistant.recordLocalLedgerAction(request.question, "新标签的反馈草稿写好啦，检查后再上传 🍊")
                followSentDay = today
                draft = ""
            }
        )
    }
    feedbackText?.let { initialText ->
        ProblemFeedbackDialog(
            state = problemUploadState,
            onUpload = onUploadProblems,
            onDismissState = onDismissProblemUploadState,
            initialText = initialText,
            onDismiss = {
                feedbackText = null
                onDismissProblemUploadState()
            }
        )
    }
}

@Composable
private fun ChatToolbar(
    needsModelConfiguration: Boolean,
    onHistory: () -> Unit,
    onConfigure: () -> Unit,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onHistory, modifier = Modifier.semantics { contentDescription = "打开每日对话历史" }) {
            val ink = LocalContentColor.current
            Canvas(Modifier.size(22.dp)) {
                val start = 2.dp.toPx()
                val upper = size.height * 0.34f
                val lower = size.height * 0.68f
                val stroke = 2.25.dp.toPx()
                drawLine(ink, Offset(start, upper), Offset(size.width - start, upper), stroke, StrokeCap.Round)
                drawLine(ink, Offset(start, lower), Offset(size.width * 0.63f, lower), stroke, StrokeCap.Round)
            }
        }
        Text(
            "问小橘",
            Modifier.weight(1f).padding(start = 6.dp, end = 2.dp),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        IconButton(
            onClick = onConfigure,
            modifier = Modifier.semantics {
                contentDescription = "模型连接设置"
                if (needsModelConfiguration) stateDescription = "未配置模型"
            }
        ) {
            val tint = if (needsModelConfiguration) colors.error else colors.onSurfaceVariant
            Canvas(Modifier.size(18.dp)) {
                val top = 2.dp.toPx()
                val bottom = size.height - top
                val radius = 2.dp.toPx()
                val stroke = 1.6.dp.toPx()
                val gap = radius + 1.dp.toPx()
                val spacing = 4.dp.toPx()
                fun drawControl(x: Float, y: Float) {
                    drawLine(tint, Offset(x, top), Offset(x, y - gap), stroke, StrokeCap.Round)
                    drawLine(tint, Offset(x, y + gap), Offset(x, bottom), stroke, StrokeCap.Round)
                    drawCircle(tint, radius = radius, center = Offset(x, y), style = Stroke(stroke))
                }
                drawControl(center.x - spacing, size.height * 0.64f)
                drawControl(center.x + spacing, size.height * 0.36f)
            }
        }
        IconButton(onClick = onClose) {
            Surface(
                modifier = Modifier.size(36.dp),
                shape = CircleShape,
                color = colors.surface,
                contentColor = colors.onSurface,
                shadowElevation = 3.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, contentDescription = "返回原页面", modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AssistantConversationList(
    sessions: List<AssistantChatDay>,
    today: String,
    selectedDay: String,
    onChoose: (String) -> Unit,
    onDelete: (String) -> Unit,
    onClose: () -> Unit
) {
    Column(Modifier.fillMaxHeight()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("每日对话", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = "关闭对话历史") }
        }
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (sessions.none { it.day == today }) item(key = "today") {
                TextButton(onClick = { onChoose(today) }, modifier = Modifier.fillMaxWidth()) { Text("今天 · 开始对话") }
            }
            items(sessions, key = { it.day }) { item ->
                val selected = item.day == selectedDay
                Surface(
                    modifier = Modifier.fillMaxWidth().semantics { this.selected = selected }.combinedClickable(
                        role = Role.Button,
                        onClickLabel = "查看此日对话",
                        onLongClickLabel = "删除此日对话",
                        onLongClick = { onDelete(item.day) },
                        onClick = { onChoose(item.day) }
                    ),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            if (item.day == today) "今天 · ${chatDateLabel(item.day)}" else chatDateLabel(item.day),
                            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold
                        )
                        item.turns.firstOrNull()?.question?.let { question ->
                            Text(question, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssistantConversationEmpty(ready: Boolean, isToday: Boolean, configured: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier.padding(26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = CircleShape) {
            Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                Text("问", color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.headlineSmall)
            }
        }
        Text(
            when { !ready -> "正在读取对话"; isToday -> "今天想了解哪笔账？"; else -> "这一天还没有对话" },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        if (ready && isToday) Text(
            if (configured) "模型会按问题调用查账工具。需要辨认账目时，匹配的少量名称会发给当前模型。"
            else "请先选择支持工具调用的模型。",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center
        )
    }
}

private val ChatBubbleShape = RoundedCornerShape(object : CornerSize {
    override fun toPx(shapeSize: Size, density: Density): Float =
        minOf(shapeSize.minDimension / 2f, with(density) { LedgerPanelCorner.toPx() })
})

@Composable
private fun UserChatBubble(text: String) {
    Row(Modifier.fillMaxWidth().padding(start = 28.dp), horizontalArrangement = Arrangement.End) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = ChatBubbleShape
        ) {
            SelectionContainer {
                Text(text, Modifier.padding(horizontal = 14.dp, vertical = 12.dp), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun AssistantChatReply(
    turn: AssistantChatTurn,
    ledgerById: Map<Long, LedgerEntry>,
    pending: Boolean,
    streamingText: String,
    onAppAction: ((AssistantAppAction) -> Unit)?,
) {
    Column(
        Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (pending) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
            Text(
                when {
                    pending && streamingText.isNotBlank() -> "小橘正在回答…"
                    pending && turn.evidence.isNotEmpty() -> "小橘正在整理查账结果…"
                    pending -> "小橘正在处理你的问题…"
                    turn.local -> "小橘 · 本机查账"
                    else -> "小橘"
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
        (turn.answer ?: streamingText).takeIf(String::isNotBlank)?.let { answer ->
            SelectionContainer { Text(answer, style = MaterialTheme.typography.bodyLarge) }
        }
        turn.error?.takeIf(String::isNotBlank)?.let { message ->
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }
        if (onAppAction != null) {
            turn.actions.forEach { action ->
                OutlinedButton(onClick = { onAppAction(action) }) { Text(action.label) }
            }
        }
        val evidence = remember(turn.evidence, ledgerById) { turn.evidence.map { it.resolve(ledgerById) } }
        evidence.forEachIndexed { index, result ->
            key(index) { AssistantRelatedEntries(result, initiallyExpanded = false) }
        }
        if (evidence.indices.any { evidence[it].entries.size < turn.evidence[it].entries.size }) {
            Text("部分相关账目已变更，保留查询时的汇总。", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AssistantChatComposer(question: String, onChange: (String) -> Unit, canSend: Boolean, onSend: () -> Unit) {
    val paper = LocalPageBackgroundColor.current
    val ink = MaterialTheme.colorScheme.onSurface
    Row(
        Modifier.widthIn(max = 670.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        TextField(
            value = question,
            onValueChange = onChange,
            modifier = Modifier.weight(1f),
            placeholder = { Text("问问你的账本") },
            shape = LedgerControlShape,
            maxLines = 5,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = lerp(paper, ink, 0.075f),
                unfocusedContainerColor = lerp(paper, ink, 0.05f),
                focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent
            )
        )
        FilledIconButton(
            onClick = onSend,
            enabled = canSend,
            modifier = Modifier.padding(bottom = 4.dp).size(48.dp),
            shape = CircleShape
        ) { Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "发送问题") }
    }
}
