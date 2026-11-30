package icu.freefeng.singleentry.ui.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import icu.freefeng.singleentry.data.HomeBudgetSummary
import icu.freefeng.singleentry.data.HomeOverviewSnapshot
import icu.freefeng.singleentry.ui.HomePageSettleSpec
import icu.freefeng.singleentry.ui.LedgerPanelCorner
import icu.freefeng.singleentry.ui.formatMoney
import icu.freefeng.singleentry.ui.formatSignedMoney
import icu.freefeng.singleentry.ui.softCardShadow
import icu.freefeng.singleentry.ui.subpageOrigin
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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


private val OverviewDisclosureEasing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
internal const val HomeAnalysisOrigin = "home-analysis"
private const val AnalysisCardPage = 0
private const val TodaySpendingPage = 1

@Composable
internal fun HomeSpendingCard(snapshot: HomeOverviewSnapshot, onOpenAnalysis: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val labels = listOf("今日", "本周", "本月", "年度")
    val pager = rememberPagerState(initialPage = TodaySpendingPage, pageCount = { labels.size + 1 })
    val scope = rememberCoroutineScope()
    var expanded by rememberSaveable { mutableStateOf(false) }
    val expenses = listOf(snapshot.todayExpenseCents, snapshot.weekExpenseCents, snapshot.monthExpenseCents, snapshot.yearExpenseCents)
    val incomes = listOf(snapshot.todayIncomeCents, snapshot.weekIncomeCents, snapshot.monthIncomeCents, snapshot.yearIncomeCents)
    val summaryColor = lerp(colors.surface, colors.primaryContainer, 0.56f)
    val cardShape = MaterialTheme.shapes.large
    HorizontalPager(
        state = pager,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 5.dp, vertical = 4.dp),
        pageSpacing = 12.dp,
        overscrollEffect = null,
        flingBehavior = PagerDefaults.flingBehavior(state = pager, snapAnimationSpec = HomePageSettleSpec)
    ) { page ->
        val isAnalysis = page == AnalysisCardPage
        val origin = if (isAnalysis) Modifier.subpageOrigin(
            HomeAnalysisOrigin, summaryColor, LedgerPanelCorner
        ) else Modifier
        Card(
            onClick = { if (isAnalysis) onOpenAnalysis() else expanded = !expanded },
            enabled = !isAnalysis || (pager.settledPage == AnalysisCardPage && !pager.isScrollInProgress),
            modifier = Modifier.fillMaxWidth().softCardShadow(cardShape, strength = 0.84f).then(origin)
                .semantics {
                    if (!isAnalysis) stateDescription = if (expanded) "已展开" else "已收起"
                    if (page == TodaySpendingPage) {
                        customActions = listOf(CustomAccessibilityAction("显示账单分析入口") {
                            scope.launch { pager.animateScrollToPage(AnalysisCardPage, animationSpec = HomePageSettleSpec) }
                            true
                        })
                    }
                },
            shape = cardShape,
            border = BorderStroke(1.dp, colors.outlineVariant),
            colors = CardDefaults.cardColors(
                containerColor = summaryColor,
                contentColor = colors.onPrimaryContainer,
                disabledContainerColor = summaryColor,
                disabledContentColor = colors.onPrimaryContainer
            )
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                if (isAnalysis) {
                    Box(
                        Modifier.fillMaxWidth().heightIn(min = 44.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text("看一看最近的账单分析", style = MaterialTheme.typography.titleSmall)
                    }
                } else {
                    val period = page - TodaySpendingPage
                    OverviewAmountRow(
                        label = "${labels[period]}支出",
                        value = "¥ ${formatMoney(expenses[period])}",
                        emphasize = true,
                        modifier = Modifier.heightIn(min = 44.dp)
                    )
                    AnimatedVisibility(
                        visible = expanded,
                        enter = expandVertically(tween(200, easing = OverviewDisclosureEasing), expandFrom = Alignment.Top) +
                            fadeIn(tween(175, easing = OverviewDisclosureEasing)),
                        exit = shrinkVertically(tween(200, easing = OverviewDisclosureEasing), shrinkTowards = Alignment.Top) +
                            fadeOut(tween(150, easing = OverviewDisclosureEasing))
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OverviewAmountRow("收入", "¥ ${formatMoney(incomes[period])}")
                            OverviewAmountRow("结余", formatSignedMoney(incomes[period] - expenses[period]))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun HomeMonthBooksIcon() {
    val colors = MaterialTheme.colorScheme
    val cover = lerp(colors.surface, colors.primaryContainer, 0.72f)
    val ink = lerp(colors.onSurface, colors.surface, 0.44f)
    Canvas(Modifier.size(24.dp).semantics { contentDescription = "翻开哪一页" }) {
        scale(size.width / 24f, size.height / 24f, pivot = Offset.Zero) {
            val topLeft = Offset(4f, 2.5f)
            val book = Size(16f, 19f)
            val corner = CornerRadius(2f)
            drawRoundRect(cover, topLeft, book, corner)
            drawRoundRect(ink, topLeft, book, corner, style = Stroke(width = 1.35f))
            drawLine(ink, Offset(8f, 3f), Offset(8f, 21f), strokeWidth = 1.2f)
            drawLine(ink, Offset(11f, 8f), Offset(17f, 8f), strokeWidth = 1.2f, cap = StrokeCap.Round)
            drawLine(ink, Offset(11f, 11.5f), Offset(15f, 11.5f), strokeWidth = 1.2f, cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun OverviewAmountRow(
    label: String,
    value: String,
    emphasize: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            Modifier.weight(1f),
            style = if (emphasize) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall
        )
        Text(
            value,
            Modifier.weight(2f),
            style = if (emphasize) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End
        )
    }
}

@Composable
internal fun HomeBudgetCard(summary: HomeBudgetSummary, onOpenBudget: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onOpenBudget,
        modifier = Modifier.fillMaxWidth().subpageOrigin(HomeBudgetOrigin, colors.secondaryContainer, LedgerPanelCorner),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = colors.secondaryContainer,
            contentColor = colors.onSecondaryContainer
        )
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("本月预算", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Text(
                    when {
                        !summary.isSet -> "去设置"
                        summary.isOverBudget -> "超出 ¥${formatMoney(-summary.remainingCents)}"
                        else -> "剩余 ¥${formatMoney(summary.remainingCents)}"
                    },
                    color = if (summary.isOverBudget) colors.error else colors.onSecondaryContainer,
                    fontWeight = FontWeight.Medium
                )
            }
            if (summary.isSet) {
                LinearProgressIndicator(
                    progress = { summary.progress },
                    modifier = Modifier.fillMaxWidth().height(5.dp),
                    color = if (summary.isOverBudget) colors.error else colors.secondary,
                    trackColor = colors.onSecondaryContainer.copy(alpha = 0.13f)
                )
            }
        }
    }
}
