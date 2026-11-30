package icu.freefeng.singleentry.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring

internal val HomePageSettleSpec = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMedium
)
