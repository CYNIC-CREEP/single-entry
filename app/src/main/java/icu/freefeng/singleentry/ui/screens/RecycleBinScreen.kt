package icu.freefeng.singleentry.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import icu.freefeng.singleentry.ui.ledgerModuleShadow
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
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
            TopAppBar(
                title = { Text("回收站", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回")
                    }
                },
                actions = {
                    TextButton(
                        enabled = entries.isNotEmpty(),
                        onClick = { showClearConfirm = true }
                    ) {
                        Text(
                            "一键清空",
                            color = if (entries.isNotEmpty()) MaterialTheme.colorScheme.primary.copy(alpha = 0.58f)
                            else MaterialTheme.colorScheme.outline
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().elasticVerticalOverscroll(),
            contentPadding = ledgerPagePadding(top = 4.dp, bottom = 120.dp) + padding,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    "删除的账目会在这里保留 24 小时，过期后自动清理。",
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (entries.isEmpty()) {
                item {
                    val shape = MaterialTheme.shapes.large
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .ledgerModuleShadow(shape),
                        shape = shape,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically)
                        ) {
                            Text("回收站是空的", fontWeight = FontWeight.Bold)
                            Text("误删的账目会暂时出现在这里", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                items(entries, key = { it.recycleId }) { item ->
                    RecycleBinRow(item = item, onRestore = { onRestore(item.recycleId) })
                }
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
        val shape = MaterialTheme.shapes.medium
        Card(
            modifier = foregroundModifier.fillMaxWidth().ledgerModuleShadow(shape, strength = 0.68f),
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CuteMarkerIcon(cuteMarkerKey(entry), Modifier.size(24.dp))
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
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
