package icu.freefeng.singleentry.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.ui.rememberRootMotionEnabled
import kotlinx.coroutines.delay

private const val RowEntranceMillis = 180

internal class LedgerRowArrival {
    var id: Long? by mutableStateOf(null)
        private set

    fun mark(savedId: Long) { id = savedId.takeIf { it > 0L } }

    fun finish(savedId: Long) {
        if (id == savedId) id = null
    }
}

@Composable
internal fun rememberLedgerRowArrival(): LedgerRowArrival {
    val arrival = remember { LedgerRowArrival() }
    val id = arrival.id
    LaunchedEffect(id) {
        if (id != null) {
            delay(RowEntranceMillis + 80L)
            arrival.finish(id)
        }
    }
    return arrival
}

@Composable
internal fun Modifier.ledgerRowEntrance(newlySaved: Boolean): Modifier {
    val animate = rememberRootMotionEnabled()
    val reveal = remember { Animatable(if (newlySaved && animate) 0f else 1f) }
    LaunchedEffect(newlySaved, animate) {
        if (newlySaved && animate) {
            reveal.snapTo(0f)
            reveal.animateTo(1f, tween(RowEntranceMillis, easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)))
        }
    }
    return graphicsLayer {
        val progress = if (animate) reveal.value else 1f
        alpha = 0.72f + 0.28f * progress
        translationY = (1f - progress) * 4.dp.toPx()
    }
}
