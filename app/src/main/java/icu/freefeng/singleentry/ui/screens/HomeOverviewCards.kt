package icu.freefeng.singleentry.ui.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.pager.PagerDefaults
import android.animation.ValueAnimator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import icu.freefeng.singleentry.data.HomeBudgetSummary
import icu.freefeng.singleentry.data.HomeOverviewSnapshot
import icu.freefeng.singleentry.ui.formatMoney
import icu.freefeng.singleentry.ui.formatSignedMoney
import icu.freefeng.singleentry.ui.HomePageSettleSpec
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

/** Refresh when resuming, at local midnight, and after time/zone changes. */
@Composable
internal fun rememberHomeReferenceTime(): Long {
    var referenceTime by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(context, lifecycleOwner) {
        fun refresh() { referenceTime = System.currentTimeMillis() }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) { refresh() }
        }
        ContextCompat.registerReceiver(
            context, receiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_DATE_CHANGED)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            context.unregisterReceiver(receiver)
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    LaunchedEffect(referenceTime) {
        val now = System.currentTimeMillis()
        val midnight = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate()
            .plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        delay((midnight - now).coerceAtLeast(1L))
        referenceTime = System.currentTimeMillis()
    }
    return referenceTime
}


@Composable
internal fun HomeSpendingCard(
    snapshot: HomeOverviewSnapshot,
    showIncome: Boolean,
    onOpenLedger: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val pager = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()
    val labels = listOf("今日", "本周", "本月", "年度")
    val expenses = listOf(snapshot.todayExpenseCents, snapshot.weekExpenseCents, snapshot.monthExpenseCents, snapshot.yearExpenseCents)
    val incomes = listOf(snapshot.todayIncomeCents, snapshot.weekIncomeCents, snapshot.monthIncomeCents, snapshot.yearIncomeCents)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            pageSpacing = 12.dp,
            overscrollEffect = null,
            flingBehavior = PagerDefaults.flingBehavior(state = pager, snapAnimationSpec = HomePageSettleSpec)
        ) { page ->
            Card(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(32.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface)
            ) {
                Column(Modifier.fillMaxSize().padding(26.dp)) {
                    Text(
                        "${labels[page]}支出",
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                        val amountText = "¥ ${formatMoney(expenses[page])}"
                        val amountStyle = MaterialTheme.typography.displaySmall
                        val amountScale = when {
                            amountText.length > 16 -> 0.7f
                            amountText.length > 12 -> 0.85f
                            else -> 1f
                        }
                        Text(
                            amountText,
                            style = amountStyle.copy(fontSize = amountStyle.fontSize * amountScale),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (showIncome) {
                        Text(
                            "收入 ¥${formatMoney(incomes[page])}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            "结余 ${formatSignedMoney(incomes[page] - expenses[page])}",
                            modifier = Modifier.padding(top = 4.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    if (page == 0) TextButton(onClick = onOpenLedger,
                        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp)) { Text("去看看花了什么") }
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val slot = maxWidth / 4
            val position = (pager.currentPage + pager.currentPageOffsetFraction).coerceIn(0f, 3f)
            Surface(Modifier.offset(x = slot * position).width(slot).height(48.dp),
                shape = RoundedCornerShape(24.dp), color = colors.surface) {}
            Row(Modifier.fillMaxWidth()) {
            labels.forEachIndexed { index, label ->
                TextButton(
                    onClick = { scope.launch {
                        if (ValueAnimator.areAnimatorsEnabled()) {
                            // Unlike animateScrollToPage's distant-page pre-jump, keep the full path visible.
                            val distance = (index - pager.currentPage - pager.currentPageOffsetFraction) *
                                (pager.layoutInfo.pageSize + pager.layoutInfo.pageSpacing)
                            pager.animateScrollBy(distance, animationSpec = HomePageSettleSpec)
                        } else pager.scrollToPage(index)
                    } },
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                        contentColor = if (pager.currentPage == index) colors.onSurface else colors.onSurfaceVariant
                    )
                ) { Text(label, fontWeight = if (pager.currentPage == index) FontWeight.Bold else FontWeight.Normal) }
            }
            }
        }
    }
}

@Composable
internal fun HomeBudgetCard(summary: HomeBudgetSummary, onOpenBudget: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenBudget).padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("本月预算", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        Text(
            when {
                !summary.isSet -> "去设置"
                summary.isOverBudget -> "超出 ¥${formatMoney(-summary.remainingCents)}"
                else -> "剩余 ¥${formatMoney(summary.remainingCents)}"
            },
            color = if (summary.isOverBudget) colors.error else colors.onSurface,
            fontWeight = FontWeight.Medium
        )
    }
}
