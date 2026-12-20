package icu.freefeng.singleentry.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import icu.freefeng.singleentry.LedgerAssistantViewModel
import icu.freefeng.singleentry.AssistantBookkeeper
import icu.freefeng.singleentry.data.ASSISTANT_READ_ONLY
import icu.freefeng.singleentry.data.AssistantChange
import icu.freefeng.singleentry.data.AssistantExport
import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.ambiguousEdit
import icu.freefeng.singleentry.data.assistantExportRequest
import icu.freefeng.singleentry.data.billDateLabel
import icu.freefeng.singleentry.data.localAssistantBills
import icu.freefeng.singleentry.data.lastReadTurn
import icu.freefeng.singleentry.data.isAssistantResume
import icu.freefeng.singleentry.data.resumeAssistantQuery
import icu.freefeng.singleentry.data.AssistantMerchantIndex
import icu.freefeng.singleentry.data.withCurrentFoodSelection
import icu.freefeng.singleentry.data.visibleAssistantAnswer
import icu.freefeng.singleentry.data.wantsBillRows
import icu.freefeng.singleentry.data.showOperationRows
import icu.freefeng.singleentry.data.plainAssistantChat
import icu.freefeng.singleentry.ui.rememberRootMotionEnabled
import icu.freefeng.singleentry.data.AssistantOperation
import icu.freefeng.singleentry.data.AssistantPage
import icu.freefeng.singleentry.data.AssistantPermission
import icu.freefeng.singleentry.data.AssistantProposal
import icu.freefeng.singleentry.data.conversationCommand
import icu.freefeng.singleentry.data.useDisplayedRows
import icu.freefeng.singleentry.data.ordinalBatch
import icu.freefeng.singleentry.data.assistantCapabilityAnswer
import icu.freefeng.singleentry.data.assistantReadOnlyRequest
import icu.freefeng.singleentry.data.requestedOperations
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
private val ChatMessageEdgeHeight = 32.dp

internal fun chatEdgeOpacity(distance: Int, depth: Float): Float =
    if (depth <= 0f) 0f else (distance / depth).coerceIn(0f, 1f)

private fun chatDateLabel(day: String): String =
    runCatching { LocalDate.parse(day).format(ChatDateFormatter) }.getOrDefault(day)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AssistantChatScreen(
    example: String?,
    onExampleConsumed: () -> Unit,
    onExport: (AssistantExport) -> Unit,
    entries: List<LedgerEntry>,
    places: List<Place>,
    preferences: AppPreferences,
    onBack: () -> Unit,
    onConfigure: () -> Unit,
    onAppAction: (AssistantAppAction) -> Unit,
    recognize: (List<LedgerEntry>) -> List<LedgerEntry>,
    bookkeeper: AssistantBookkeeper,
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
    var preparing by remember { mutableStateOf(false) }
    LaunchedEffect(example) {
        if (example != null && (draft.isBlank() || draft == example)) {
            historyDay = null
            draft = example
            onExampleConsumed()
        }
    }
    if (example != null && draft.isNotBlank() && draft != example) {
        GlassAlertDialog(
            onDismissRequest = onExampleConsumed,
            title = { Text("用示例替换草稿？") },
            text = { Text(example) },
            dismissButton = { TextButton(onClick = onExampleConsumed) { Text("保留草稿") } },
            confirmButton = { TextButton(onClick = {
                historyDay = null
                draft = example
                onExampleConsumed()
            }) { Text("替换") } }
        )
    }
    val readOnly = assistant.operationPermission == AssistantPermission.READ_ONLY
    val canSend = assistant.initialized && !assistant.busy && !preparing && !bookkeeper.busy
    var feedbackText by rememberSaveable { mutableStateOf<String?>(null) }
    val messagePositions = rememberSaveableStateHolder()
    val sessions = assistant.chatDays
    val selectedDay = historyDay ?: today
    val isToday = selectedDay == today
    val savedTurns = sessions.firstOrNull { it.day == selectedDay }?.turns.orEmpty()
    val motion = rememberRootMotionEnabled()
    var newTurn by remember { mutableStateOf<String?>(null) }
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val paper = LocalPageBackgroundColor.current
    val ledgerById = remember(entries) { entries.associateBy { it.id } }
    val turns = remember(savedTurns, ledgerById, places) {
        val merchants = AssistantMerchantIndex(places)
        savedTurns.map { it.withCurrentFoodSelection(ledgerById, merchants) }
    }
    val currentLedger by rememberUpdatedState(entries)
    val currentPlaces by rememberUpdatedState(places)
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
    fun report(question: String, message: String, affected: List<LedgerEntry> = emptyList()) {
        assistant.recordLocalLedgerAction(question, message, affected)
        followSentDay = today
    }
    fun applyOperation(plan: AssistantProposal, selected: List<AssistantChange>, rememberRule: Boolean, confirmed: Boolean) {
        assistant.pendingOperation = null
        draft = ""
        bookkeeper.apply(plan, selected, rememberRule, confirmed) { message, rows ->
            report(plan.question, message, rows)
        }
    }
    fun undo() {
        if (!canSend || readOnly) return
        bookkeeper.undo { message, rows -> report("撤销上次操作", message, rows) }
    }
    fun send() {
        val snapshot = facts ?: return
        val question = draft.trim()
        if (!canSend || question.isBlank() || preparing || bookkeeper.busy) return
        val resume = if (isAssistantResume(question)) {
            resumeAssistantQuery(turns) ?: run {
                draft = ""
                report(question, "想接着查哪笔账？请告诉我时间或项目。")
                return
            }
        } else null
        assistantCapabilityAnswer(question, assistant.operationPermission)?.let { answer ->
            draft = ""
            report(question, answer)
            return
        }
        val legacy = assistantLedgerAction(question)
        if (legacy is AssistantLedgerAction.Feedback) {
            focus.clearFocus()
            if (problemUploadState != ProblemUploadState.Uploading) onDismissProblemUploadState()
            feedbackText = legacy.text
            draft = ""
            report(legacy.question, "反馈草稿写好啦，检查后再上传 🍊")
            return
        }
        if (question in setOf("撤销", "撤销上次操作", "撤回", "撤销刚才的操作")) {
            draft = ""
            if (readOnly || bookkeeper.undoTitle == null) {
                report(question, if (readOnly) ASSISTANT_READ_ONLY else "当前没有可撤销的操作。")
            } else undo()
            return
        }
        preparing = true
        scope.launch {
          try {
            val now = System.currentTimeMillis()
            val recent = ordinalBatch(question, turns, ledgerById)
                ?: assistant.recentForOperation(turns, ledgerById, useDisplayedRows(question))
            val export = withContext(Dispatchers.Default) {
                assistantExportRequest(question, entries, recent, places, now,
                    previousLabel = turns.lastOrNull()?.evidence?.singleOrNull()?.label)
            }
            if (export != null && draft.trim() == question) {
                focus.clearFocus()
                draft = ""
                if (export.error != null) report(question, export.error)
                else {
                    report(question, "已打开导出预览。核对后点「导出」保存文件。", export.selection.orEmpty())
                    onExport(export)
                }
                return@launch
            }
            if (!assistant.configured && plainAssistantChat(question)) {
                draft = ""
                report(question, assistantCapabilityAnswer("你能做什么", assistant.operationPermission)
                    ?: "你好，我是小橘。")
                return@launch
            }
            val configured = assistant.configured
            val queryQuestion = resume?.question ?: question
            val bills = withContext(Dispatchers.Default) {
                localAssistantBills(queryQuestion, entries, places, now, configured = configured,
                    previous = if (resume == null) turns.lastReadTurn() else resume.previous)
            }
            if (draft.trim() != question || historyDay != null || assistantChatDay(System.currentTimeMillis()) != today) return@launch
            if (bills != null) {
                focus.clearFocus()
                draft = ""
                if (currentLedger != entries || currentPlaces != places) {
                    report(question, "账本已更新，请重新查询。")
                } else {
                    assistant.recordLocalLedgerAction(question, bills.reply(), list = bills, queryQuestion = queryQuestion)
                }
                followSentDay = today
                return@launch
            }
            // Retries never enter command parsing, direct edits or the operation confirmation flow.
            if (resume != null) {
                if (assistant.ask(snapshot, question, entries, places, preferences, recognize, resume = resume)) {
                    followSentDay = today
                    draft = ""
                }
                return@launch
            }
            val plan = withContext(Dispatchers.Default) {
                conversationCommand(question, entries, recent, places, preferences, now, turns.lastOrNull())
            }
            if (draft.trim() != question || historyDay != null || assistantChatDay(System.currentTimeMillis()) != today) return@launch
            if (readOnly && (plan != null || requestedOperations(question).isNotEmpty() && legacy != null)) {
                draft = ""
                report(question, ASSISTANT_READ_ONLY)
            } else if (plan != null) {
                focus.clearFocus()
                if (!plan.actionable) {
                    draft = ""
                    report(question, plan.message ?: "没有可操作的账目。")
                } else if (plan.canApplyDirectly(assistant.operationPermission)) {
                    applyOperation(plan, plan.changes, false, false)
                } else {
                    val choices = ambiguousEdit(plan, preferences)
                    if (choices == null) assistant.pendingOperation = plan else assistant.clarification = choices
                }
            } else if (legacy is AssistantLedgerAction.Relabel && !readOnly && !assistantReadOnlyRequest(question)) {
                focus.clearFocus()
                pendingRelabel = legacy
            } else if (assistant.ask(snapshot, question, entries, places, preferences, recognize, recent)) {
                followSentDay = today
                draft = ""
            }
          } finally {
            preparing = false
          }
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
                        var following by remember(latest) { mutableStateOf(false) }
                        LaunchedEffect(latest) {
                            if (latest == null || latest == lastSeenQuestion) return@LaunchedEffect
                            val follow = followSentDay == selectedDay
                            if (follow) newTurn = latest
                            if (follow) followSentDay = null
                            val latestQuestionIndex = turns.lastIndex * 2
                            val atRecentTurn = lastSeenQuestion != null && list.firstVisibleItemIndex >=
                                (latestQuestionIndex - 2).coerceAtLeast(0)
                            if (lastSeenQuestion == null || follow || atRecentTurn) {
                                following = true
                                list.scrollToItem(latestQuestionIndex)
                            }
                            lastSeenQuestion = latest
                            // Cards resolve after the first measurement, and an SSE reply grows a line at a time.
                            // Keep the new question in view until its top reaches the toolbar or the user touches the list.
                            if (following) snapshotFlow {
                                following && list.canScrollForward && list.firstVisibleItemIndex < latestQuestionIndex
                            }.collect { needed ->
                                if (needed && following) list.scrollToItem(latestQuestionIndex)
                            }
                        }
                        if (turns.isEmpty()) {
                            AssistantConversationEmpty(
                                ready = assistant.initialized,
                                isToday = isToday,
                                configured = assistant.configured,
                                readOnly = readOnly,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.widthIn(max = 700.dp).fillMaxWidth().fillMaxHeight()
                                    .pointerInput(latest) {
                                        awaitEachGesture {
                                            awaitFirstDown(requireUnconsumed = false)
                                            following = false
                                        }
                                    }
                                    .clipToBounds()
                                    .drawWithCache {
                                        val depth = ChatMessageEdgeHeight.toPx().coerceAtMost(size.height / 4f)
                                        val colors = listOf(paper, paper.copy(alpha = 0.83f),
                                            paper.copy(alpha = 0.46f), paper.copy(alpha = 0.12f), paper.copy(alpha = 0f))
                                        val top = Brush.verticalGradient(colors, endY = depth)
                                        val bottom = Brush.verticalGradient(colors.asReversed(),
                                            startY = size.height - depth, endY = size.height)
                                        onDrawWithContent {
                                            drawContent()
                                            if (depth <= 0f) return@onDrawWithContent
                                            val strip = Size(size.width, depth)
                                            if (list.canScrollBackward) {
                                                val alpha = if (list.firstVisibleItemIndex > 0) 1f
                                                    else chatEdgeOpacity(list.firstVisibleItemScrollOffset, depth)
                                                drawRect(top, size = strip, alpha = alpha)
                                            }
                                            if (list.canScrollForward) {
                                                val layout = list.layoutInfo
                                                val last = layout.visibleItemsInfo.lastOrNull()
                                                val alpha = if (last == null || last.index < layout.totalItemsCount - 1) 1f
                                                    else chatEdgeOpacity(last.offset + last.size + layout.afterContentPadding -
                                                        layout.viewportEndOffset, depth)
                                                drawRect(bottom, Offset(0f, size.height - depth), strip, alpha = alpha)
                                            }
                                        }
                                    },
                                state = list,
                                contentPadding = ledgerPagePadding(top = ChatMessageEdgeHeight, bottom = ChatMessageEdgeHeight),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                turns.forEach { turn ->
                                    item(key = "question-${turn.id}") { UserChatBubble(turn.question) }
                                    item(key = "reply-${turn.id}") {
                                        val pending = assistant.activeChatTurnId == turn.id
                                        AssistantChatReply(turn, ledgerById, pending, if (pending) assistant.streamingReply else "",
                                            onAppAction = onAppAction.takeIf { isToday && canSend },
                                            animate = motion && (pending || turn.id == newTurn || followSentDay == selectedDay && turn.id == latest),
                                            readOnly = readOnly)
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
                        if (bookkeeper.busy) LinearProgressIndicator(Modifier.widthIn(max = 670.dp).fillMaxWidth())
                        AssistantChatComposer(
                            question = draft,
                            onChange = { draft = it.take(800) },
                            canSend = canSend && facts != null && draft.isNotBlank(),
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
    assistant.clarification?.takeIf { isToday && !readOnly }?.let { choice ->
        fun select(plan: AssistantProposal) {
            assistant.clarification = null
            assistant.pendingOperation = plan
        }
        GlassAlertDialog(
            onDismissRequest = { assistant.clarification = null },
            title = { Text("想改哪一项？") },
            text = { Text("改为「${choice.newValue}」", maxLines = 2, overflow = TextOverflow.Ellipsis) },
            dismissButton = { TextButton(onClick = { select(choice.relabel) }) { Text("改标签") } },
            confirmButton = { TextButton(onClick = { select(choice.rename) }) { Text("改名称") } }
        )
    }
    assistant.pendingOperation?.takeIf { isToday && !readOnly }?.let { pending ->
        val plan = remember(pending) { bookkeeper.prepare(pending) }
        AssistantMutationDialog(plan, onDismiss = { assistant.pendingOperation = null }) { selected, rememberRule ->
            applyOperation(plan, selected, rememberRule, true)
        }
    }
    pendingRelabel?.takeUnless { readOnly }?.let { request ->
        val evidence = remember(turns, ledgerById) {
            assistant.recentForOperation(turns, ledgerById, false)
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
                if (ledgerById[original.id] != original || bookkeeper.busy) false else {
                    val plan = AssistantProposal(request.question, AssistantOperation.TAG, "改为$displayName",
                        listOf(AssistantChange(original, updated)))
                    pendingRelabel = null
                    applyOperation(plan, plan.changes, false, true)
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
                contentDescription = "模型和账本操作权限设置"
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
private fun AssistantConversationEmpty(ready: Boolean, isToday: Boolean, configured: Boolean, readOnly: Boolean, modifier: Modifier = Modifier) {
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
            if (readOnly) "当前仅查询。请先选择支持工具调用的模型，查账时可能发送少量匹配名称。"
            else if (configured) "试试「今天早餐8元，午餐15元」或「把本月奶茶全部归入饮品」。查账需要辨认项目时，会发送少量匹配名称给当前模型。"
            else "记账、改分类和设预算可在本机处理。试试「今天早餐8元，午餐15元」。查账分析请先选模型。",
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
    animate: Boolean,
    readOnly: Boolean,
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
        (turn.visibleAssistantAnswer() ?: streamingText).takeIf(String::isNotBlank)?.let { answer ->
            AssistantAnswerText(turn.id, answer, animate, pending)
        }
        turn.error?.takeIf(String::isNotBlank)?.let { message ->
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }
        if (onAppAction != null) {
            turn.actions.filterNot { readOnly && it.page == AssistantPage.REVIEW_TAGS }.forEach { action ->
                OutlinedButton(onClick = { onAppAction(action) }) { Text(action.label) }
            }
        }
        val cards by produceState<List<Pair<String, List<LedgerEntry>>>>(emptyList(), turn.id, turn.evidence, ledgerById) {
            value = withContext(Dispatchers.Default) {
                when {
                    turn.affected.isNotEmpty() && showOperationRows(turn.question) -> {
                        val rows = turn.affected.mapNotNull { it.resolve(ledgerById) }.filterNot { it.type == EntryType.NOTE }
                        if (rows.isEmpty()) emptyList() else listOf(billDateLabel(rows) to rows)
                    }
                    turn.evidence.isNotEmpty() && (turn.local || wantsBillRows(
                        turn.followUp?.question ?: turn.question, verifiedLookup = true
                    )) -> turn.evidence.mapNotNull {
                        val rows = it.resolve(ledgerById).entries
                        if (rows.isEmpty()) null else it.label to rows
                    }
                    else -> emptyList()
                }
            }
        }
        cards.forEachIndexed { index, (label, rows) -> key(index) { AssistantRelatedEntries(label, rows) } }
    }
}

/** Apply formatting only to assistant text. Incomplete delimiters may arrive in separate SSE frames. */
internal fun assistantAnswerMarkdown(text: String, pending: Boolean = false) = buildAnnotatedString {
    val raw = if (pending && text.endsWith('*') && !text.endsWith("**")) text.dropLast(1) else text
    var start = 0
    while (start < raw.length) {
        val open = raw.indexOf("**", start)
        if (open < 0) {
            append(raw.substring(start))
            break
        }
        append(raw.substring(start, open))
        val close = raw.indexOf("**", open + 2)
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            append(raw.substring(open + 2, if (close < 0) raw.length else close))
        }
        if (close < 0) break
        start = close + 2
    }
}

@Composable
private fun AssistantAnswerText(id: String, text: String, animate: Boolean, pending: Boolean) {
    var shown by rememberSaveable(id) { mutableIntStateOf(if (animate) 0 else text.length) }
    val latest by rememberUpdatedState(text)
    // Pace bursts from buffered providers. Already displayed history is never replayed.
    LaunchedEffect(id, animate) {
        if (!animate) return@LaunchedEffect
        snapshotFlow { latest.length }.collect {
            while (shown < latest.length) {
                val current = latest
                val step = (1 + (current.length - shown) / 75).coerceAtMost(12)
                var end = minOf(shown + step, current.length)
                if (end < current.length && current[end - 1].isHighSurrogate()) end++
                shown = end
                kotlinx.coroutines.delay(22)
            }
        }
    }
    val count = if (animate) minOf(shown, text.length) else text.length
    val formatted = remember(text, count, pending) { assistantAnswerMarkdown(text.take(count), pending || count < text.length) }
    SelectionContainer { Text(formatted, style = MaterialTheme.typography.bodyLarge) }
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
