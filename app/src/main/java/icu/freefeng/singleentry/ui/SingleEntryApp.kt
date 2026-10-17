package icu.freefeng.singleentry.ui

import android.content.ClipboardManager
import android.content.Context
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import icu.freefeng.singleentry.LedgerViewModel
import icu.freefeng.singleentry.UpdateState
import icu.freefeng.singleentry.ui.screens.ProfileScreen
import icu.freefeng.singleentry.ui.screens.AnalysisScreen
import icu.freefeng.singleentry.ui.screens.TodayScreen
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

@Composable
fun SingleEntryApp(viewModel: LedgerViewModel) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    var ledgerManagerClipboardDay by remember { mutableStateOf<Long?>(null) }
    var requestedLedgerDay by remember { mutableStateOf<Long?>(null) }
    BackHandler(enabled = pagerState.currentPage != 0) { scope.launch { pagerState.animateScrollToPage(0) } }

    LaunchedEffect(Unit) {
        // Keep the first interactive frame free for navigation. Update checks are
        // already performed on IO, but starting them after the entrance frame also
        // avoids competing state changes during cold start.
        delay(1_200)
        if (viewModel.preferences.autoCheckUpdates) viewModel.checkForUpdates()
    }

    DisposableEffect(lifecycleOwner, context, view, viewModel.preferences.autoClipboardRecognition) {
        var lastInspectedText: String? = null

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
                    if (text == lastInspectedText) return@runCatching
                    lastInspectedText = text
                    viewModel.considerClipboardText(text)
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

    // Keep the navigation capsule as a true overlay. Reserving Scaffold's
    // bottom-bar slot painted an opaque rectangular strip around the ellipse on
    // a few vendor ROMs. The page now continues underneath and every pixel
    // outside the capsule remains transparent.
    Box(Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            // Analysis performs several ledger aggregations. Precomposing it on the
            // first frame used to hold the main thread and made every bottom item
            // appear unresponsive during a cold start.
            beyondViewportPageCount = 0,
            key = { it }
        ) { page ->
            when (page) {
                0 -> {
                    TodayScreen(
                        entries = viewModel.entries,
                        places = viewModel.places,
                        preferences = viewModel.preferences,
                        onPreferencesChanged = viewModel::updatePreferences,
                        onSave = viewModel::saveEntry,
                        onAddPlace = viewModel::addPlaceFromEntry,
                        onDeleteEntries = viewModel::deleteEntries,
                        onRestoreEntries = viewModel::restoreEntries,
                        onClipboardTargetDayChanged = { ledgerManagerClipboardDay = it },
                        requestedDay = requestedLedgerDay,
                        onRequestedDayHandled = { requestedLedgerDay = null },
                        isActive = pagerState.settledPage == 0 && !pagerState.isScrollInProgress
                    )
                }
                1 -> {
                    AnalysisScreen(
                        entries = viewModel.entries,
                        preferences = viewModel.preferences,
                        onNavigateLedgerDay = { timestamp ->
                            requestedLedgerDay = timestamp
                            scope.launch { pagerState.scrollToPage(0) }
                        }
                    )
                }
                else -> {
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
                        onSaveEntry = viewModel::saveEntry,
                        onAddPlaceFromEntry = viewModel::addPlaceFromEntry,
                        onSavePlace = viewModel::savePlace,
                        onDeletePlace = viewModel::deletePlace,
                        onPreferencesChanged = viewModel::updatePreferences,
                        onNavigateLedgerDay = { timestamp ->
                            requestedLedgerDay = timestamp
                            scope.launch { pagerState.scrollToPage(0) }
                        },
                        onCheckUpdates = { viewModel.checkForUpdates(showLatest = true) },
                        onBackup = { viewModel.backupData(context) },
                        onImportBackup = { viewModel.importData(context, it) },
                        onPrepareBillFile = { viewModel.prepareBillFile(context, it) },
                        onPrepareBillText = viewModel::prepareBillText,
                        onSetBillImportDate = viewModel::setBillImportDate,
                        onConfirmBillImport = viewModel::confirmBillImport,
                        onDismissBillImport = viewModel::dismissBillImport,
                        onExportPdf = { viewModel.exportPdf(context, it) },
                        onExportExcel = { viewModel.exportExcel(context, it) },
                        onExportMarkdown = { viewModel.exportMarkdown(context, it) },
                        onExportText = { viewModel.exportText(context, it) },
                        onShareBill = viewModel::shareBill,
                        onUpdateSharedBill = viewModel::updateSharedBill,
                        onExtendSharedBill = viewModel::extendSharedBill,
                        onDeleteSharedBill = viewModel::deleteSharedBill,
                        onReceiveSharedBill = viewModel::receiveSharedBill,
                        onDismissSharedMessage = viewModel::dismissSharedBillMessage,
                        onRestoreRecycleBinEntry = viewModel::restoreRecycleBinEntry,
                        onClearRecycleBin = viewModel::clearRecycleBin,
                        onClearEntries = viewModel::clearEntries,
                        onDismissDataMessage = viewModel::dismissDataTransferMessage,
                        moreFeatureState = viewModel.moreFeatureState,
                        onPreviewMoreFeature = viewModel::previewMoreFeature,
                        onDismissMoreFeaturePreviewItem = viewModel::dismissMoreFeaturePreviewItem,
                        onConfirmMoreFeature = viewModel::confirmMoreFeatureAction,
                        onCancelMoreFeature = viewModel::cancelMoreFeatureAction,
                        onDismissMoreFeature = viewModel::dismissMoreFeatureState,
                        problemUploadState = viewModel.problemUploadState,
                        onUploadProblems = viewModel::uploadProblems,
                        onDismissProblemUploadState = viewModel::dismissProblemUploadState
                    )
                }
            }
        }
        CompactBottomBar(
            pagerState = pagerState,
            modifier = Modifier.align(Alignment.BottomCenter),
            onSelected = { page ->
                if (page != pagerState.currentPage) {
                    scope.launch {
                        pagerState.animateScrollToPage(
                            page = page,
                            animationSpec = tween(
                                durationMillis = 240,
                                easing = FastOutSlowInEasing
                            )
                        )
                    }
                }
            }
        )
    }

    viewModel.clipboardSuggestions.takeIf { it.isNotEmpty() }?.let { suggestions ->
        val clipboardTargetDay = ledgerManagerClipboardDay.takeIf { pagerState.currentPage == 0 }
        val clipboardTargetLabel = clipboardTargetDay?.let(::dayOfMonthLabel) ?: "今日"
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
                Text(
                    suggestions.joinToString(
                        separator = "\n",
                        postfix = "\n\n是否添加到${clipboardTargetLabel}账单？"
                    ) { "• ${it.title}  ¥${formatMoney(it.amountCents)}" }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val timestamp = clipboardTargetDay?.let(::timeOnDay)
                    viewModel.confirmClipboardSuggestion(timestamp ?: System.currentTimeMillis())
                }) { Text(if (suggestions.size == 1) "确定" else "全部添加") }
            },
            dismissButton = { TextButton(onClick = viewModel::dismissClipboardSuggestion) { Text("取消") } }
        )
    }

    if (viewModel.clipboardSuggestions.isEmpty()) when (val state = viewModel.updateState) {
        is UpdateState.Available -> GlassAlertDialog(
            onDismissRequest = viewModel::dismissUpdateMessage,
            title = { Text("发现新版本 ${state.info.versionName} 🎉") },
            text = { Text(state.info.notes + if (state.info.publishedAt.isNotBlank()) "\n\n发布于 ${state.info.publishedAt}" else "") },
            confirmButton = {
                TextButton(onClick = {
                    uriHandler.openUri(state.info.apkUrl)
                    viewModel.dismissUpdateMessage()
                }) { Text("去下载") }
            },
            dismissButton = { TextButton(onClick = viewModel::dismissUpdateMessage) { Text("稍后") } }
        )
        UpdateState.Latest -> SimpleMessageDialog("已经是最新版", "当前版本很新鲜，不用更新啦。", viewModel::dismissUpdateMessage)
        is UpdateState.Error -> SimpleMessageDialog("检查失败", "${state.message}\n请检查网络后再试。", viewModel::dismissUpdateMessage)
        else -> Unit
    }
}

@Composable
private fun CompactBottomBar(
    pagerState: PagerState,
    modifier: Modifier = Modifier,
    onSelected: (Int) -> Unit
) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val selectedFill = bottomBarSelectedFill(MaterialTheme.colorScheme)
    val shadowInk = if (dark) Color.Black else Color(0xFF514A3E)
    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 18.dp, top = 3.dp, end = 18.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().height(58.dp).drawBehind {
                // Layered capsule shadow avoids the oversized native shadow on some vendor ROMs.
                for (step in 10 downTo 1) {
                    val spread = step * 0.55.dp.toPx()
                    drawRoundRect(
                        color = shadowInk.copy(alpha = (if (dark) 0.024f else 0.014f) * (11 - step) / 10f),
                        topLeft = Offset(-spread, 3.dp.toPx() - spread),
                        size = Size(size.width + spread * 2, size.height + spread * 2),
                        cornerRadius = CornerRadius(size.height / 2 + spread)
                    )
                }
            },
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(29.dp),
            // The soft capsule shadow defines the boundary without a hard outline.
            shadowElevation = 0.dp,
            tonalElevation = 0.dp
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize().padding(5.dp)
            ) {
                val slotWidth = maxWidth / 3
                val position = (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 2f)
                val indicatorOffset = slotWidth * position
                Surface(
                    modifier = Modifier.offset(x = indicatorOffset).width(slotWidth).height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = selectedFill,
                    shadowElevation = 0.dp
                ) {}
                Row(Modifier.fillMaxSize()) {
                    BottomItem(Icons.Rounded.Home, "首页", pagerState.currentPage == 0, Modifier.weight(1f)) { onSelected(0) }
                    BottomItem(Icons.Rounded.Insights, "分析", pagerState.currentPage == 1, Modifier.weight(1f)) { onSelected(1) }
                    BottomItem(Icons.Rounded.Person, "我", pagerState.currentPage == 2, Modifier.weight(1f)) { onSelected(2) }
                }
            }
        }
    }
}

@Composable
private fun BottomItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bounce by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 650f),
        label = "bottom_item_bounce"
    )
    Box(modifier = modifier.fillMaxSize().clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(
                icon,
                null,
                Modifier.size(20.dp).graphicsLayer { scaleX = bounce; scaleY = bounce },
                tint = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f)
            )
            Text(
                label,
                modifier = Modifier.padding(top = 2.dp),
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

internal fun bottomBarSelectedFill(colors: androidx.compose.material3.ColorScheme): Color =
    androidx.compose.ui.graphics.lerp(colors.surface, colors.primaryContainer, 0.78f)

@Composable
private fun SimpleMessageDialog(title: String, message: String, onDismiss: () -> Unit) {
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("知道啦") } }
    )
}
