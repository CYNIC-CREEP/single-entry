package icu.freefeng.singleentry.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import icu.freefeng.singleentry.ui.LocalLedgerDockHeight
import icu.freefeng.singleentry.ui.softCardShadow

private val LedgerActionSize = 48.dp

// The measured dock includes the capsule's top padding, which keeps the action
// clear of the raised lens when the user presses or drags the capsule.
internal fun ledgerActionBottom(dock: Dp?, systemBottom: Dp): Dp =
    maxOf(dock ?: 0.dp, systemBottom + 23.dp)

internal fun ledgerScrollClearance(dock: Dp?, systemBottom: Dp, actionBottom: Dp?): Dp =
    maxOf(dock ?: systemBottom, actionBottom?.let { it + LedgerActionSize } ?: systemBottom)

/** A floating action only occupies its own bounds. Lists consume the clearance as scroll space. */
@Composable
internal fun LedgerActionViewport(
    modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null,
    content: @Composable (Modifier, Dp) -> Unit
) {
    Box(modifier.fillMaxSize()) {
        val navigationBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val dock = LocalLedgerDockHeight.current
        val actionBottom = ledgerActionBottom(dock, navigationBottom)
        val bottomClearance = ledgerScrollClearance(dock, navigationBottom, actionBottom.takeIf { action != null })
        content(Modifier.fillMaxSize(), bottomClearance)
        if (action != null) {
            Box(
                Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = actionBottom)
            ) { action() }
        }
    }
}

@Composable
internal fun LedgerRecordAction(onClick: () -> Unit, modifier: Modifier = Modifier) {
    LedgerTextAction(label = "记", description = "记一笔", onClick = onClick, modifier = modifier)
}

@Composable
internal fun LedgerTextAction(
    label: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LedgerFloatingAction(description, onClick, modifier) {
        Text(label, fontSize = 19.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
internal fun LedgerFloatingAction(
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier.size(LedgerActionSize)
            .softCardShadow(CircleShape, strength = 0.85f)
            .semantics { contentDescription = description },
        shape = CircleShape,
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        elevation = FloatingActionButtonDefaults.elevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            focusedElevation = 0.dp,
            hoveredElevation = 0.dp
        ),
        content = content
    )
}
