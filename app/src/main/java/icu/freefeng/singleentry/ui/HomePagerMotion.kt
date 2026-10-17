package icu.freefeng.singleentry.ui

import android.animation.ValueAnimator
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.pager.PagerState

internal val HomePageSettleSpec = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)

internal suspend fun PagerState.switchHomePage(page: Int) {
    if (ValueAnimator.areAnimatorsEnabled()) animateScrollToPage(page, animationSpec = HomePageSettleSpec)
    else scrollToPage(page)
}
