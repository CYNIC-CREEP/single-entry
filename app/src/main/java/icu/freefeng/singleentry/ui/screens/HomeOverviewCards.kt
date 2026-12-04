package icu.freefeng.singleentry.ui.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.snapTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import icu.freefeng.singleentry.data.HomeBudgetSummary
import icu.freefeng.singleentry.data.HomeOverviewSnapshot
import icu.freefeng.singleentry.ui.HomePageSettleSpec
import icu.freefeng.singleentry.ui.LedgerModuleShadowStrength
import icu.freefeng.singleentry.ui.LedgerPanelCorner
import icu.freefeng.singleentry.ui.formatMoney
import icu.freefeng.singleentry.ui.formatSignedMoney
import icu.freefeng.singleentry.ui.rememberRootMotionEnabled
import icu.freefeng.singleentry.ui.softCardShadow
import icu.freefeng.singleentry.ui.subpageOrigin
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt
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
internal val HomeCardSpacing = 8.dp
private val OverviewPagerTopInset = 4.dp
private val OverviewCardContentHeight = 44.dp
private const val HomeCarouselCycles = 256
private const val BudgetCardIndex = 0
private const val AnalysisCardIndex = 1
private const val BudgetCarouselSize = 2

internal enum class HomeSpendingPeriod(val label: String) {
    Today("今日"), Week("本周"), Month("本月"), Year("年度")
}

internal fun homeCarouselIndex(page: Int, itemCount: Int): Int = Math.floorMod(page, itemCount)

internal fun homeCarouselMiddle(itemCount: Int, index: Int): Int =
    (HomeCarouselCycles / 2) * itemCount + index

internal fun homeCarouselRecenter(page: Int, itemCount: Int): Int? =
    if (page < itemCount * 2 || page >= (HomeCarouselCycles - 2) * itemCount) {
        homeCarouselMiddle(itemCount, homeCarouselIndex(page, itemCount))
    } else {
        null
    }

internal fun homeBudgetRevealPixels(fullHeight: Int, dragOffset: Float, expanded: Boolean): Int =
    if (dragOffset.isFinite()) dragOffset.coerceIn(0f, fullHeight.toFloat()).roundToInt()
    else if (expanded) fullHeight else 0

internal data class HomeBudgetStackFrame(val budgetTop: Int, val layoutHeight: Int)

internal fun homeBudgetStackFrame(
    spendingHeight: Int,
    budgetHeight: Int,
    gap: Int,
    visibleHeight: Int,
): HomeBudgetStackFrame {
    val layoutHeight = spendingHeight + visibleHeight.coerceIn(0, budgetHeight + gap)
    return HomeBudgetStackFrame(budgetTop = layoutHeight - budgetHeight, layoutHeight = layoutHeight)
}

internal fun homeBudgetShadowOpacity(visibleHeight: Int, fullHeight: Int, gap: Int): Float =
    if (gap > 0) ((visibleHeight - (fullHeight - gap)).toFloat() / gap).coerceIn(0f, 1f) else 1f

internal fun homeCarouselSpacing(cardInset: Dp): Dp = cardInset + 5.dp

@Composable
private fun rememberHomeCarousel(itemCount: Int, initialIndex: Int): PagerState {
    val pager = rememberPagerState(
        initialPage = homeCarouselMiddle(itemCount, initialIndex),
        pageCount = { HomeCarouselCycles * itemCount }
    )
    LaunchedEffect(pager, itemCount) {
        snapshotFlow { pager.settledPage.takeUnless { pager.isScrollInProgress } }.collect { page ->
            if (page != null && !pager.isScrollInProgress) {
                homeCarouselRecenter(page, itemCount)?.let { pager.requestScrollToPage(it) }
            }
        }
    }
    return pager
}

private suspend fun PagerState.moveHomeCarousel(direction: Int, motionEnabled: Boolean) {
    val target = (settledPage + direction).coerceIn(0, pageCount - 1)
    if (motionEnabled) animateScrollToPage(target, animationSpec = HomePageSettleSpec)
    else scrollToPage(target)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun HomeOverviewCards(
    snapshot: HomeOverviewSnapshot,
    summary: HomeBudgetSummary,
    cardInset: Dp,
    onOpenBudget: () -> Unit,
    onOpenAnalysis: () -> Unit,
) {
    val spendingPager = rememberHomeCarousel(HomeSpendingPeriod.entries.size, HomeSpendingPeriod.Today.ordinal)
    val budgetPager = rememberHomeCarousel(BudgetCarouselSize, BudgetCardIndex)
    val budgetDrawer = rememberSaveable(saver = AnchoredDraggableState.Saver<Boolean>()) {
        AnchoredDraggableState(false)
    }
    val scope = rememberCoroutineScope()
    val gapPixels = with(LocalDensity.current) { HomeCardSpacing.roundToPx() }
    val spendingTopInset = with(LocalDensity.current) { OverviewPagerTopInset.roundToPx() }
    val motionEnabled = rememberRootMotionEnabled()
    val settleSpec = if (motionEnabled) HomePageSettleSpec else snap()
    val budgetFling = AnchoredDraggableDefaults.flingBehavior(
        state = budgetDrawer,
        animationSpec = settleSpec,
    )

    LaunchedEffect(budgetPager, budgetDrawer) {
        snapshotFlow { !budgetDrawer.settledValue && budgetDrawer.offset in 0f..0.5f }.collect { collapsed ->
            if (collapsed && homeCarouselIndex(budgetPager.currentPage, BudgetCarouselSize) != BudgetCardIndex) {
                // Reset while hidden so pulling down always starts with the budget.
                budgetPager.requestScrollToPage(homeCarouselMiddle(BudgetCarouselSize, BudgetCardIndex))
            }
        }
    }

    val canDragBudget by remember(spendingPager, budgetPager) {
        derivedStateOf {
            !spendingPager.isScrollInProgress && !budgetPager.isScrollInProgress
        }
    }

    val canOpenBudget by remember(spendingPager, budgetDrawer) {
        derivedStateOf {
            val expandedOffset = budgetDrawer.anchors.positionOf(true)
            !spendingPager.isScrollInProgress && budgetDrawer.settledValue &&
                !budgetDrawer.isAnimationRunning && budgetDrawer.offset >= expandedOffset - 0.5f
        }
    }

    val canSwipeSpending by remember(budgetDrawer) {
        derivedStateOf {
            val offset = budgetDrawer.offset
            val end = budgetDrawer.anchors.positionOf(true)
            // Keep the front card over the budget card while the two overlap.
            !budgetDrawer.isAnimationRunning && (offset.isNaN() || offset <= 0.5f || offset >= end - 0.5f)
        }
    }

    fun revealPixels(fullHeight: Int) = homeBudgetRevealPixels(
        fullHeight = fullHeight,
        dragOffset = budgetDrawer.offset,
        expanded = budgetDrawer.settledValue
    )

    fun toggleBudget() {
        scope.launch {
            val expanded = !budgetDrawer.settledValue
            if (motionEnabled) budgetDrawer.animateTo(expanded, animationSpec = settleSpec)
            else budgetDrawer.snapTo(expanded)
        }
    }

    Layout(
        // Both cards share the gesture area. The spending card paints over the tucked budget card.
        modifier = Modifier.fillMaxWidth().anchoredDraggable(
            state = budgetDrawer,
            orientation = Orientation.Vertical,
            enabled = canDragBudget,
            flingBehavior = budgetFling
        ),
        content = {
            HomeSpendingCard(
                snapshot = snapshot,
                pager = spendingPager,
                cardInset = cardInset,
                swipeEnabled = canSwipeSpending,
                budgetExpanded = budgetDrawer.settledValue,
                motionEnabled = motionEnabled,
                onToggleBudget = ::toggleBudget
            )
            HomeBudgetCarousel(
                summary = summary,
                pager = budgetPager,
                cardInset = cardInset,
                enabled = canOpenBudget,
                motionEnabled = motionEnabled,
                onOpenBudget = onOpenBudget,
                onOpenAnalysis = onOpenAnalysis,
                onCollapseBudget = ::toggleBudget,
                shadowOpacity = {
                    val fullHeight = budgetDrawer.anchors.positionOf(true)
                    if (fullHeight.isFinite()) {
                        val height = fullHeight.roundToInt()
                        homeBudgetShadowOpacity(revealPixels(height), height, gapPixels)
                    } else 1f
                },
                modifier = Modifier
                    .onSizeChanged { size ->
                        val revealDistance = size.height + gapPixels
                        budgetDrawer.updateAnchors(DraggableAnchors {
                            false at 0f
                            true at revealDistance.toFloat()
                        })
                    }
                    .then(if (canOpenBudget) Modifier else Modifier.clearAndSetSemantics { hideFromAccessibility() })
            )
        }
    ) { measurables, constraints ->
        val cardConstraints = constraints.copy(minHeight = 0)
        val spending = measurables[0].measure(cardConstraints)
        val budget = measurables[1].measure(cardConstraints)
        val frame = homeBudgetStackFrame(
            spendingHeight = spending.height,
            budgetHeight = budget.height,
            gap = gapPixels,
            visibleHeight = revealPixels(budget.height + gapPixels)
        )
        layout(maxOf(spending.width, budget.width), constraints.constrainHeight(frame.layoutHeight)) {
            if (frame.layoutHeight > spending.height) {
                val topTrim = spendingTopInset - frame.budgetTop
                if (topTrim > 0) {
                    // A tall budget page can extend above the front card with large text.
                    budget.placeRelativeWithLayer(0, frame.budgetTop) {
                        shape = GenericShape { size, _ ->
                            addRect(Rect(0f, topTrim.toFloat(), size.width, size.height + gapPixels))
                        }
                        clip = true
                    }
                } else {
                    budget.placeRelative(0, frame.budgetTop)
                }
            }
            spending.placeRelative(0, 0, zIndex = 1f)
        }
    }
}

@Composable
private fun HomeSpendingCard(
    snapshot: HomeOverviewSnapshot,
    pager: PagerState,
    cardInset: Dp,
    swipeEnabled: Boolean,
    budgetExpanded: Boolean,
    motionEnabled: Boolean,
    onToggleBudget: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var expanded by rememberSaveable { mutableStateOf(false) }
    val expenses = listOf(snapshot.todayExpenseCents, snapshot.weekExpenseCents, snapshot.monthExpenseCents, snapshot.yearExpenseCents)
    val incomes = listOf(snapshot.todayIncomeCents, snapshot.weekIncomeCents, snapshot.monthIncomeCents, snapshot.yearIncomeCents)
    HomeCardPager(state = pager, cardInset = cardInset, topInset = OverviewPagerTopInset, enabled = swipeEnabled) { page ->
        val index = homeCarouselIndex(page, HomeSpendingPeriod.entries.size)
        val period = HomeSpendingPeriod.entries[index]
        HomeOverviewCard(
            onClick = { expanded = !expanded },
            modifier = Modifier.semantics {
                stateDescription = if (expanded) "收支详情已展开" else "收支详情已收起"
                customActions = buildList {
                    if (swipeEnabled) {
                        add(CustomAccessibilityAction("查看上一周期") {
                            scope.launch { pager.moveHomeCarousel(-1, motionEnabled) }
                            true
                        })
                        add(CustomAccessibilityAction("查看下一周期") {
                            scope.launch { pager.moveHomeCarousel(1, motionEnabled) }
                            true
                        })
                    }
                    add(CustomAccessibilityAction(if (budgetExpanded) "合并本月预算" else "展开本月预算") {
                        onToggleBudget()
                        true
                    })
                }
            }
        ) {
            OverviewAmountRow(
                label = "${period.label}支出",
                value = "¥ ${formatMoney(expenses[index])}",
                modifier = Modifier.heightIn(min = OverviewCardContentHeight),
                labelStyle = MaterialTheme.typography.titleSmall,
                valueStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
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
                    OverviewAmountRow("收入", "¥ ${formatMoney(incomes[index])}")
                    OverviewAmountRow("结余", formatSignedMoney(incomes[index] - expenses[index]))
                }
            }
        }
    }
}

@Composable
private fun HomeBudgetCarousel(
    summary: HomeBudgetSummary,
    pager: PagerState,
    cardInset: Dp,
    enabled: Boolean,
    motionEnabled: Boolean,
    onOpenBudget: () -> Unit,
    onOpenAnalysis: () -> Unit,
    onCollapseBudget: () -> Unit,
    shadowOpacity: () -> Float,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    HomeCardPager(state = pager, cardInset = cardInset, enabled = enabled, modifier = modifier) { page ->
        val analysis = homeCarouselIndex(page, BudgetCarouselSize) == AnalysisCardIndex
        val active = enabled && !pager.isScrollInProgress && pager.settledPage == page
        HomeOverviewCard(
            onClick = if (analysis) onOpenAnalysis else onOpenBudget,
            enabled = active,
            shadowOpacity = shadowOpacity,
            originKey = if (active) {
                if (analysis) HomeAnalysisOrigin else HomeBudgetOrigin
            } else {
                null
            },
            modifier = Modifier.semantics {
                if (active) {
                    customActions = buildList {
                        add(CustomAccessibilityAction(if (analysis) "切换到本月预算" else "切换到最近的账单分析") {
                            scope.launch { pager.moveHomeCarousel(1, motionEnabled) }
                            true
                        })
                        add(CustomAccessibilityAction("合并本月预算") {
                            onCollapseBudget()
                            true
                        })
                    }
                }
            }
        ) {
            if (analysis) {
                Box(
                    Modifier.fillMaxWidth().heightIn(min = OverviewCardContentHeight),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text("看一看最近的账单分析", style = MaterialTheme.typography.titleSmall)
                }
            } else {
                HomeBudgetCardContent(summary)
            }
        }
    }
}

@Composable
private fun HomeCardPager(
    state: PagerState,
    cardInset: Dp,
    modifier: Modifier = Modifier,
    topInset: Dp = 0.dp,
    enabled: Boolean = true,
    content: @Composable (Int) -> Unit
) {
    HorizontalPager(
        state = state,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = cardInset,
            top = topInset,
            end = cardInset
        ),
        verticalAlignment = Alignment.Bottom,
        pageSpacing = homeCarouselSpacing(cardInset),
        overscrollEffect = null,
        userScrollEnabled = enabled,
        flingBehavior = PagerDefaults.flingBehavior(state = state, snapAnimationSpec = HomePageSettleSpec)
    ) { page -> content(page) }
}

@Composable
private fun HomeOverviewCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    originKey: String? = null,
    shadowOpacity: () -> Float = { 1f },
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val background = lerp(colors.surface, colors.primaryContainer, 0.56f)
    val shape = MaterialTheme.shapes.large
    val origin = if (originKey != null) Modifier.subpageOrigin(originKey, background, LedgerPanelCorner) else Modifier
    Card(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth()
            .softCardShadow(shape, strength = LedgerModuleShadowStrength, opacity = shadowOpacity)
            .then(origin),
        shape = shape,
        border = BorderStroke(1.dp, colors.outlineVariant),
        colors = CardDefaults.cardColors(
            containerColor = background,
            contentColor = colors.onPrimaryContainer,
            disabledContainerColor = background,
            disabledContentColor = colors.onPrimaryContainer
        )
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp),
            content = content
        )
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
    modifier: Modifier = Modifier,
    labelStyle: TextStyle = MaterialTheme.typography.bodySmall,
    valueStyle: TextStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
    valueColor: Color = Color.Unspecified
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            Modifier.weight(1f),
            style = labelStyle
        )
        Text(
            value,
            Modifier.weight(2f),
            style = valueStyle,
            color = valueColor,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun HomeBudgetCardContent(summary: HomeBudgetSummary) {
    val colors = MaterialTheme.colorScheme
    val amountStyle = MaterialTheme.typography.titleSmall
    Column(
        Modifier.fillMaxWidth().heightIn(min = OverviewCardContentHeight),
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
    ) {
        OverviewAmountRow(
            label = "本月预算",
            value = when {
                !summary.isSet -> "去设置"
                summary.isOverBudget -> "超出 ¥${formatMoney(-summary.remainingCents)}"
                else -> "剩余 ¥${formatMoney(summary.remainingCents)}"
            },
            labelStyle = amountStyle,
            valueStyle = amountStyle,
            valueColor = if (summary.isOverBudget) colors.error else Color.Unspecified
        )
        if (summary.isSet) {
            LinearProgressIndicator(
                progress = { summary.progress },
                modifier = Modifier.fillMaxWidth().height(4.dp),
                color = if (summary.isOverBudget) colors.error else colors.secondary,
                trackColor = colors.onPrimaryContainer.copy(alpha = 0.13f)
            )
        }
    }
}
