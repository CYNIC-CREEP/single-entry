package icu.freefeng.singleentry.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import icu.freefeng.singleentry.ui.LedgerControlShape
import icu.freefeng.singleentry.ui.SettingsScaffold as Scaffold
import icu.freefeng.singleentry.ui.plus
import icu.freefeng.singleentry.ui.ledgerPagePadding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.data.EntryType
import icu.freefeng.singleentry.data.RecycleBinEntry
import icu.freefeng.singleentry.ui.GlassAlertDialog
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.ui.compactDayLabel
import icu.freefeng.singleentry.ui.formatSignedMoney
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun RecycleBinScreen(
    entries: List<RecycleBinEntry>,
    onBack: () -> Unit,
    onRestore: (Long) -> Unit,
    onClear: () -> Unit
) {
    var showClearConfirm by remember { mutableStateOf(false) }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SettingsTopBar("回收站", onBack) {
                IconButton(enabled = entries.isNotEmpty(), onClick = { showClearConfirm = true }) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "清空回收站")
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().elasticVerticalOverscroll(),
            contentPadding = ledgerPagePadding(bottom = 120.dp) + padding,
            verticalArrangement = Arrangement.spacedBy(SettingsGroupGap)
        ) {
            item {
                SettingsCard {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIcon(Icons.Rounded.RestoreFromTrash)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                if (entries.isEmpty()) "回收站是空的" else "向左滑动账目可恢复",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                "删除的账目会保留 24 小时，过期后自动清理。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            items(entries, key = { it.recycleId }) { item ->
                RecycleBinRow(item = item, onRestore = { onRestore(item.recycleId) })
            }
        }
    }
    if (showClearConfirm) {
        GlassAlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("清空回收站？") },
            text = { Text("这里的 ${entries.size} 笔账目会被永久删除，无法再恢复。") },
            confirmButton = {
                TextButton(onClick = { showClearConfirm = false; onClear() }) {
                    Text("确认清空", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("取消") } }
        )
    }
}

@Composable
private fun RecycleBinRow(item: RecycleBinEntry, onRestore: () -> Unit) {
    val entry = item.entry
    val signed = if (entry.type == EntryType.EXPENSE) -entry.amountCents else entry.amountCents
    val hoursLeft = ceil(
        ((item.deletedAt + 24L * 60L * 60L * 1000L - System.currentTimeMillis()).coerceAtLeast(0L)) /
            (60f * 60f * 1000f)
    ).toInt()
    SwipeRestoreContainer(onRestore = onRestore) { foregroundModifier ->
        SettingsCard(modifier = foregroundModifier) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CuteMarkerIcon(cuteMarkerKey(entry), Modifier.size(24.dp))
                Column(Modifier.weight(1f).padding(start = 14.dp, end = 8.dp)) {
                    Text(entry.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(
                        "${compactDayLabel(entry.timestamp)} · 约 $hoursLeft 小时后清理",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (entry.type != EntryType.NOTE) {
                    Text(formatSignedMoney(signed), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SwipeRestoreContainer(
    onRestore: () -> Unit,
    content: @Composable (Modifier) -> Unit
) {
    val density = LocalDensity.current
    val revealWidthPx = with(density) { 82.dp.toPx() }
    var offsetPx by remember { mutableFloatStateOf(0f) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    fun settle(target: Float) {
        settleJob?.cancel()
        settleJob = scope.launch {
            Animatable(offsetPx).animateTo(
                targetValue = target,
                animationSpec = tween(190, easing = FastOutSlowInEasing)
            ) { offsetPx = value }
        }
    }
    val dragState = rememberDraggableState { delta ->
        offsetPx = (offsetPx + delta).coerceIn(-revealWidthPx, 0f)
    }
    Box(Modifier.fillMaxWidth()) {
        Box(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
            androidx.compose.material3.Surface(
                modifier = Modifier.padding(3.dp).fillMaxHeight().width(76.dp).clickable {
                    settle(0f)
                    onRestore()
                },
                shape = LedgerControlShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(
                    alpha = if (offsetPx < -0.5f) 1f else 0f
                )
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "恢复",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        content(
            Modifier
                .offset { IntOffset(offsetPx.roundToInt(), 0) }
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    onDragStarted = { settleJob?.cancel() },
                    onDragStopped = {
                        settle(if (offsetPx <= -revealWidthPx * 0.36f) -revealWidthPx else 0f)
                    }
                )
        )
    }
}
