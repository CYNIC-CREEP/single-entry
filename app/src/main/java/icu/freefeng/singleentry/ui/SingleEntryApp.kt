package icu.freefeng.singleentry.ui

import android.content.ClipboardManager
import android.content.Context
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import icu.freefeng.singleentry.BuildConfig
import icu.freefeng.singleentry.LedgerViewModel
import icu.freefeng.singleentry.data.AssistantPage
import icu.freefeng.singleentry.data.AssistantExport
import icu.freefeng.singleentry.DataTransferState
import icu.freefeng.singleentry.ui.screens.ExportBillScreen
import icu.freefeng.singleentry.ui.screens.AnalysisScreen
import icu.freefeng.singleentry.ui.screens.BudgetManagementScreen
import icu.freefeng.singleentry.ui.screens.MoreFeatureDialogs
import icu.freefeng.singleentry.ui.screens.TagManagementFlow
import icu.freefeng.singleentry.UpdateState
import icu.freefeng.singleentry.ui.screens.ProfileScreen
import icu.freefeng.singleentry.ui.screens.AssistantChatScreen
import icu.freefeng.singleentry.ui.screens.AssistantSettingsScreen
import icu.freefeng.singleentry.ui.screens.TodayScreen
import icu.freefeng.singleentry.update.BAIDU_RELEASE_PAGE_URL
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.CoroutineStart

private enum class AssistantDestination { CHAT, SETTINGS, BUDGET, TAGS, ANALYSIS, EXPORT }
internal val LocalLedgerDockHeight = staticCompositionLocalOf<Dp?> { null }
private val clipboardDateLabel = DateTimeFormatter.ofPattern("uuuu年M月d日")

@Composable
fun SingleEntryApp(viewModel: LedgerViewModel) {
    // The old three-tab pager saved Profile at index 2. Give the two-tab
    // layout a separate restoration key so upgrades cannot restore that index.
    val pagerState = key("home-profile-pager") { rememberPagerState(pageCount = { RootTab.entries.size }) }
    val scope = rememberCoroutineScope()
    val navigationMotionEnabled = rememberRootMotionEnabled()
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val screenState = rememberSaveableStateHolder()
    var assistantDestination by rememberSaveable { mutableStateOf<AssistantDestination?>(null) }
    var assistantExample by rememberSaveable { mutableStateOf<String?>(null) }
    var chatExport by remember { mutableStateOf<AssistantExport?>(null) }
    var ledgerManagerClipboardDay by remember { mutableStateOf<Long?>(null) }
    var requestedLedgerDay by remember { mutableStateOf<Long?>(null) }
    fun navigateRoot(tab: RootTab) {
        if (tab != RootTab.HOME) requestedLedgerDay = null
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            pagerState.moveToRootTab(tab, navigationMotionEnabled)
        }
    }
    fun openLedgerDay(timestamp: Long) {
        requestedLedgerDay = timestamp
        navigateRoot(RootTab.HOME)
    }
    fun openUpdateLink(url: String) {
        try {
            uriHandler.openUri(url)
            viewModel.dismissUpdateMessage()
        } catch (_: IllegalArgumentException) {
            Toast.makeText(context, "暂时无法打开下载链接", Toast.LENGTH_SHORT).show()
        }
    }
    BackHandler(enabled = assistantDestination == null && pagerState.targetPage != RootTab.HOME.ordinal) {
        navigateRoot(RootTab.HOME)
    }

    LaunchedEffect(Unit) {
        // Keep the first interactive frame free for navigation. Update checks are
        // already performed on IO, but starting them after the entrance frame also
        // avoids competing state changes during cold start.
        delay(1_200)
        if (viewModel.preferences.autoCheckUpdates) viewModel.checkForUpdates()
    }

    DisposableEffect(
        lifecycleOwner, context, view, viewModel.preferences.autoClipboardRecognition,
        viewModel.preferences.clipboardEntryLimit, viewModel.preferences.clipboardUseEntryDates,
        viewModel.preferences.clipboardSeparators,
    ) {
        var lastInspectedClip: Pair<Long, String>? = null

        fun inspectClipboard() {
            if (!viewModel.preferences.autoClipboardRecognition) return
            runCatching {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = clipboard.primaryClip ?: return@runCatching
                if (clip.itemCount > 0) {
                    // coerceToText may synchronously query another app's content
                    // provider for a URI and freeze every touch for several seconds.
                    // Automatic bookkeeping only accepts actual text clips.
                    val text = clip.getItemAt(0).text?.toString() ?: return@runCatching
                    val copiedAt = clip.description.timestamp
                    val identity = copiedAt to text
                    if (identity == lastInspectedClip) return@runCatching
                    if (viewModel.clipboardSaving || viewModel.clipboardSuggestions.isNotEmpty()) return@runCatching
                    lastInspectedClip = identity
                    viewModel.considerClipboardText(text, copiedAt)
                }
            }
        }

        fun inspectWhenForeground() {
            if (
                lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
                view.hasWindowFocus()
            ) {
                inspectClipboard()
            }
        }

        val firstInspectionNotBefore = SystemClock.uptimeMillis() + 1_500L
        val inspectionRunnable = Runnable(::inspectWhenForeground)
        fun scheduleInspection() {
            val waitMillis = maxOf(120L, firstInspectionNotBefore - SystemClock.uptimeMillis())
            view.removeCallbacks(inspectionRunnable)
            view.postDelayed(inspectionRunnable, waitMillis)
        }

        val observer = LifecycleEventObserver { _, event ->
            // Android 10+ only allows clipboard reads once the app window is actually focused.
            // ON_RESUME can arrive before that, so post once and let the focus listener below
            // perform the reliable read when the window becomes interactive.
            if (event == Lifecycle.Event.ON_RESUME) scheduleInspection()
        }
        val focusListener = android.view.ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
            if (hasFocus) scheduleInspection()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        view.viewTreeObserver.addOnWindowFocusChangeListener(focusListener)
        onDispose {
            view.removeCallbacks(inspectionRunnable)
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (view.viewTreeObserver.isAlive) {
                view.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener)
            }
        }
    }

    fun returnToChat() { assistantDestination = AssistantDestination.CHAT }
    fun openDayFromChat(day: Long) {
        assistantDestination = null
        screenState.removeState("assistant-chat")
        openLedgerDay(day)
    }
    when (assistantDestination) {
        AssistantDestination.CHAT -> {
            screenState.SaveableStateProvider("assistant-chat") {
                AssistantChatScreen(
                    example = assistantExample,
                    onExampleConsumed = { assistantExample = null },
                    onExport = {
                        chatExport = it
                        assistantDestination = AssistantDestination.EXPORT
                    },
                    entries = viewModel.entries,
                    places = viewModel.places,
                    preferences = viewModel.preferences,
                    recognize = viewModel::recognizedTagUpdates,
                    onAppAction = { action ->
                        when (action.page) {
                            AssistantPage.REVIEW_TAGS -> viewModel.previewAssistantTags(action)
                            AssistantPage.DAILY -> action.start?.let {
                                openDayFromChat(it.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli())
                            }
                            AssistantPage.BUDGET -> assistantDestination = AssistantDestination.BUDGET
                            AssistantPage.TAGS -> assistantDestination = AssistantDestination.TAGS
                            AssistantPage.ANALYSIS -> assistantDestination = AssistantDestination.ANALYSIS
                        }
                    },
                    bookkeeper = viewModel.assistantBookkeeper,
                    problemUploadState = viewModel.problemUploadState,
                    onUploadProblems = viewModel::uploadProblems,
                    onDismissProblemUploadState = viewModel::dismissProblemUploadState,
                    onBack = {
                        assistantDestination = null
                        screenState.removeState("assistant-chat")
                    },
                    onConfigure = { assistantDestination = AssistantDestination.SETTINGS }
                )
                MoreFeatureDialogs(
                    viewModel.moreFeatureState, viewModel::confirmMoreFeatureAction,
                    viewModel::dismissMoreFeaturePreviewItem, viewModel::cancelMoreFeatureAction,
                    viewModel::dismissMoreFeatureState
                )
            }
            return
        }
        AssistantDestination.EXPORT -> {
            val request = chatExport
            if (request == null) {
                LaunchedEffect(Unit) { returnToChat() }
                return
            }
            fun closePreview() {
                chatExport = null
                returnToChat()
            }
            BackHandler { closePreview() }
            ExportBillScreen(
                entries = request.selection ?: viewModel.entries,
                showSpecificTime = viewModel.preferences.showSpecificTime,
                busy = viewModel.dataTransferState is DataTransferState.Working,
                dataTransferState = viewModel.dataTransferState,
                onBack = ::closePreview,
                onDismissMessage = viewModel::dismissDataTransferMessage,
                onExport = { snapshot, format -> viewModel.exportBill(context, snapshot, format) },
                initialRange = request.range, initialFormat = request.format,
                initialOptions = request.options,
                selectionOnly = request.selection != null
            )
            return
        }
        AssistantDestination.SETTINGS -> {
            AssistantSettingsScreen(
                onFillExample = { example ->
                    assistantExample = example
                    returnToChat()
                },
                onBack = ::returnToChat
            )
            return
        }
        AssistantDestination.BUDGET -> {
            BackHandler(onBack = ::returnToChat)
            BudgetManagementScreen(viewModel.entries, viewModel.preferences, ::returnToChat, viewModel::updatePreferences)
            return
        }
        AssistantDestination.TAGS -> {
            TagManagementFlow(viewModel.preferences, viewModel::updatePreferences, ::returnToChat)
            return
        }
        AssistantDestination.ANALYSIS -> {
            BackHandler(onBack = ::returnToChat)
            AnalysisScreen(viewModel.entries, viewModel.preferences, ::openDayFromChat, ::returnToChat)
            return
        }
        null -> Unit
    }

    // Only the capsule draws a surface. Scrolling pages can paint through the
    // rest of the dock area and opt into clearance at the end of their lists.
    var dockHeightPx by remember { mutableIntStateOf(0) }
    val dockHeight = if (dockHeightPx > 0) with(LocalDensity.current) { dockHeightPx.toDp() }
    else 75.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    screenState.SaveableStateProvider("root-tabs") {
      Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalLedgerDockHeight provides dockHeight) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 0,
            key = { RootTab.entries[it].name }
        ) { page ->
            when (RootTab.entries[page]) {
                RootTab.HOME -> {
                    TodayScreen(
                        entries = viewModel.entries,
                        places = viewModel.places,
                        preferences = viewModel.preferences,
                        onPreferencesChanged = viewModel::updatePreferences,
                        onSave = viewModel::saveEntry,
                        onAddPlace = viewModel::addPlaceFromEntry,
                        onDeleteEntries = viewModel::deleteEntries,
                        onRestoreEntries = viewModel::restoreEntries,
                        onOpenAssistantChat = { assistantDestination = AssistantDestination.CHAT },
                        onClipboardTargetDayChanged = { ledgerManagerClipboardDay = it },
                        requestedDay = requestedLedgerDay,
                        onRequestedDayHandled = { requestedLedgerDay = null },
                        isActive = pagerState.settledPage == RootTab.HOME.ordinal && !pagerState.isScrollInProgress
                    )
                }
                RootTab.PROFILE -> {
                    ProfileScreen(
                        entries = viewModel.entries,
                        places = viewModel.places,
                        preferences = viewModel.preferences,
                        updateState = viewModel.updateState,
                        dataTransferState = viewModel.dataTransferState,
                        billImportState = viewModel.billImportState,
                        sharedBillState = viewModel.sharedBillState,
                        sharedBillRecords = viewModel.sharedBillRecords,
                        recycleBinEntries = viewModel.recycleBinEntries,
                        onSaveEntry = { viewModel.saveEntry(it) },
                        onAddPlaceFromEntry = viewModel::addPlaceFromEntry,
                        onSavePlace = viewModel::savePlace,
                        onDeletePlace = viewModel::deletePlace,
                        onPreferencesChanged = viewModel::updatePreferences,
                        onCheckUpdates = { viewModel.checkForUpdates(showLatest = true) },
                        onBackup = { viewModel.backupData(context) },
                        onImportBackup = { viewModel.importData(context, it) },
                        onPrepareBillFile = { viewModel.prepareBillFile(context, it) },
                        onPrepareBillText = viewModel::prepareBillText,
                        onSetBillImportDate = viewModel::setBillImportDate,
                        onConfirmBillImport = viewModel::confirmBillImport,
                        onDismissBillImport = viewModel::dismissBillImport,
                        onExport = { snapshot, format -> viewModel.exportBill(context, snapshot, format) },
                        onShareBill = viewModel::shareBill,
                        onUpdateSharedBill = viewModel::updateSharedBill,
                        onExtendSharedBill = viewModel::extendSharedBill,
                        onDeleteSharedBill = viewModel::deleteSharedBill,
                        onReceiveSharedBill = viewModel::receiveSharedBill,
                        onDismissSharedMessage = viewModel::dismissSharedBillMessage,
                        onRestoreRecycleBinEntry = viewModel::restoreRecycleBinEntry,
                        onClearRecycleBin = viewModel::clearRecycleBin,
                        onDismissDataMessage = viewModel::dismissDataTransferMessage,
                        moreFeatureState = viewModel.moreFeatureState,
                        onPreviewMoreFeature = viewModel::previewMoreFeature,
                        onDismissMoreFeaturePreviewItem = viewModel::dismissMoreFeaturePreviewItem,
                        onConfirmMoreFeature = viewModel::confirmMoreFeatureAction,
                        onCancelMoreFeature = viewModel::cancelMoreFeatureAction,
                        onDismissMoreFeature = viewModel::dismissMoreFeatureState,
                        problemUploadState = viewModel.problemUploadState,
                        onUploadProblems = viewModel::uploadProblems,
                        onDismissProblemUploadState = viewModel::dismissProblemUploadState,
                        isActive = pagerState.settledPage == RootTab.PROFILE.ordinal && !pagerState.isScrollInProgress
                    )
                }
            }
        }
        }
        LedgerBottomBar(
            selectedTab = RootTab.entries[pagerState.targetPage],
            motionEnabled = navigationMotionEnabled,
            modifier = Modifier.align(Alignment.BottomCenter).onSizeChanged { dockHeightPx = it.height },
            onSelected = ::navigateRoot
        )
      }
    }

    val releaseHighlights = viewModel.releaseHighlights
    if (releaseHighlights != null) {
        GlassAlertDialog(
            onDismissRequest = viewModel::dismissReleaseHighlights,
            scrollText = true,
            titleSpacing = 10.dp,
            title = { Text("${BuildConfig.VERSION_NAME} 更新内容") },
            text = {
                val paragraph = MaterialTheme.typography.bodyLarge.copy(lineBreak = LineBreak.Simple)
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    releaseHighlights.forEach { Text(it, modifier = Modifier.fillMaxWidth(), style = paragraph) }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::dismissReleaseHighlights) { Text("知道啦") }
            }
        )
        return
    }

    viewModel.clipboardSuggestions.takeIf { it.isNotEmpty() }?.let { suggestions ->
        val clipboardTargetDay = ledgerManagerClipboardDay.takeIf { pagerState.targetPage == RootTab.HOME.ordinal }
        val clipboardTargetLabel = clipboardTargetDay?.let(::dayOfMonthLabel) ?: "今日"
        val hasMarkedDates = remember(suggestions) { suggestions.any { it.date != null } }
        val expenseCents = remember(suggestions) { suggestions.sumOf { it.amountCents } }
        GlassAlertDialog(
            onDismissRequest = viewModel::dismissClipboardSuggestion,
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    if (suggestions.size == 1) "发现一笔可能的消费"
                    else "发现 ${suggestions.size} 笔可能的消费"
                )
            },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { Text(formatRecognizedBillTotals(expenseCents, 0L)) }
                    viewModel.clipboardSaveError?.let { message ->
                        item { Text(message, color = MaterialTheme.colorScheme.error) }
                    }
                    items(suggestions) { suggestion ->
                        val date = if (hasMarkedDates) {
                            "${suggestion.date?.format(clipboardDateLabel) ?: clipboardTargetLabel} · "
                        } else ""
                        Text("• $date${suggestion.title}  ¥${formatMoney(suggestion.amountCents)}")
                    }
                    item {
                        Text(if (hasMarkedDates) "确认后按上方所示日期入账。" else "是否添加到${clipboardTargetLabel}账单？")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !viewModel.clipboardSaving,
                    onClick = {
                        val timestamp = clipboardTargetDay?.let(::timeOnDay)
                        viewModel.confirmClipboardSuggestion(timestamp ?: System.currentTimeMillis())
                    }
                ) { Text(if (viewModel.clipboardSaving) "正在添加…" else if (suggestions.size == 1) "确定" else "全部添加") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissClipboardSuggestion, enabled = !viewModel.clipboardSaving) { Text("取消") }
            }
        )
    }

    if (viewModel.clipboardSuggestions.isEmpty()) when (val state = viewModel.updateState) {
        is UpdateState.Available -> GlassAlertDialog(
            onDismissRequest = viewModel::dismissUpdateMessage,
            scrollText = true,
            title = { Text("发现新版本 ${state.info.versionName} 🎉") },
            text = { Text(state.info.notes + if (state.info.publishedAt.isNotBlank()) "\n\n发布于 ${state.info.publishedAt}" else "") },
            confirmButton = {
                TextButton(onClick = { openUpdateLink(state.info.apkUrl) }) { Text("去下载") }
            },
            dismissButton = { TextButton(onClick = viewModel::dismissUpdateMessage) { Text("稍后") } }
        )
        UpdateState.Latest -> UpdateMessageDialog("当前已是最新版本", "当前版本 ${BuildConfig.VERSION_NAME}", viewModel::dismissUpdateMessage)
        is UpdateState.Error -> UpdateMessageDialog(
            "暂时无法更新",
            "${state.message}。可以稍后重试，或在下载目录中选择正式版 APK 覆盖安装。",
            viewModel::dismissUpdateMessage,
            onOpenDownloads = { openUpdateLink(BAIDU_RELEASE_PAGE_URL) }
        )
        else -> Unit
    }
}

@Composable
private fun UpdateMessageDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onOpenDownloads: (() -> Unit)? = null
) {
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        scrollText = true,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onOpenDownloads ?: onDismiss) {
                Text(if (onOpenDownloads == null) "知道啦" else "打开下载目录")
            }
        },
        dismissButton = if (onOpenDownloads != null) {
            { TextButton(onClick = onDismiss) { Text("知道啦") } }
        } else null
    )
}
