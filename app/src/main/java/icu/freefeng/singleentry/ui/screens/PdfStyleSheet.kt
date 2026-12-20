package icu.freefeng.singleentry.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.data.BillExportSnapshot
import icu.freefeng.singleentry.data.PdfStyle
import icu.freefeng.singleentry.data.pdfStylePreview
import icu.freefeng.singleentry.ui.LedgerControlShape
import icu.freefeng.singleentry.ui.glassDialogContainerColor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val AnalysisBolt by lazy {
    ImageVector.Builder("AnalysisBolt", 22.dp, 22.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(13.54f, 1.68f)
            curveTo(14.81f, 0.44f, 17f, 1.56f, 16.46f, 3.49f)
            lineTo(14.88f, 8.73f)
            curveTo(14.74f, 9.21f, 15.1f, 9.7f, 15.6f, 9.7f)
            lineTo(18.73f, 9.7f)
            curveTo(20.42f, 9.7f, 21.23f, 11.71f, 20.07f, 12.94f)
            lineTo(10.46f, 22.32f)
            curveTo(9.19f, 23.56f, 7f, 22.44f, 7.54f, 20.51f)
            lineTo(9.12f, 15.27f)
            curveTo(9.26f, 14.79f, 8.9f, 14.3f, 8.4f, 14.3f)
            lineTo(5.27f, 14.3f)
            curveTo(3.58f, 14.3f, 2.77f, 12.29f, 3.93f, 11.06f)
            close()
        }
    }.build()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PdfStyleSheet(
    snapshot: BillExportSnapshot,
    enabled: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (PdfStyle, Boolean) -> Unit
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current.applicationContext
    val previews = remember(snapshot) { mutableStateMapOf<PdfStyle, ImageBitmap?>() }
    var selected by remember(snapshot) { mutableStateOf(PdfStyle.NOTEBOOK) }
    var analyze by remember(snapshot) { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    val confirm by rememberUpdatedState(onConfirm)
    val dismiss by rememberUpdatedState(onDismiss)

    // Render the default first. Only one local preview is drawn at a time.
    LaunchedEffect(snapshot, context) {
        for (style in PdfStyle.entries.sortedByDescending { it == PdfStyle.NOTEBOOK }) {
            previews[style] = withContext(Dispatchers.Default) {
                try {
                    pdfStylePreview(context, snapshot, style, 336).asImageBitmap()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    fun close(choice: PdfStyle?) {
        if (closing) return
        val includeAnalysis = analyze
        closing = true
        scope.launch {
            try {
                sheet.hide()
                if (!sheet.isVisible) {
                    if (choice == null) dismiss() else confirm(choice, includeAnalysis)
                }
            } finally {
                closing = false
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp),
        containerColor = glassDialogContainerColor()
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
            Column(
                Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState())
                    .padding(bottom = 20.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("选择 PDF 风格", Modifier.weight(1f).semantics { heading() },
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    IconToggleButton(
                        checked = analyze,
                        enabled = enabled && !closing,
                        onCheckedChange = { checked ->
                            if (snapshot.options.includeSummary) {
                                analyze = checked
                            } else {
                                Toast.makeText(context, "请先在导出字段中开启「账单汇总」", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.size(48.dp).semantics {
                            stateDescription = if (analyze) "已开启" else "已关闭"
                        }
                    ) {
                        val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
                        val tint = if (analyze) {
                            if (dark) Color(0xFF80BAFF) else Color(0xFF1667D9)
                        } else if (dark) Color.White else Color.Black
                        Icon(AnalysisBolt, contentDescription = "AI 分析", tint = tint)
                    }
                }
                BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    val gap = 10.dp
                    val gapPx = with(LocalDensity.current) { gap.roundToPx() }
                    val width = (constraints.maxWidth - 2 * gapPx) / PdfStyle.entries.size
                    val measurer = rememberTextMeasurer()
                    val label = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    val compact = PdfStyle.entries.any {
                        measurer.measure("${it.letter} · ${it.label}", label, softWrap = false).size.width > width
                    }
                    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        PdfStyle.entries.forEach { style ->
                            PdfStyleChoice(
                                style, previews[style], loading = style !in previews, compact = compact,
                                selected = style == selected,
                                modifier = Modifier.weight(1f).selectable(
                                    selected = style == selected, enabled = !closing, role = Role.RadioButton
                                ) { selected = style }
                            )
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton(
                    onClick = { close(null) }, enabled = !closing,
                    shape = LedgerControlShape, modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                ) { Text("取消") }
                Button(
                    onClick = { close(selected) }, enabled = enabled && !closing,
                    shape = LedgerControlShape, modifier = Modifier.weight(1.8f).heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                ) { Text("确认导出") }
            }
        }
    }
}

@Composable
private fun PdfStyleChoice(
    style: PdfStyle, image: ImageBitmap?, loading: Boolean, compact: Boolean, selected: Boolean, modifier: Modifier
) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < 0.5f
    val accent = when (style) {
        PdfStyle.CITRUS -> if (dark) Color(0xFFFFB98B) else Color(0xFFAE411D)
        PdfStyle.BLUE -> if (dark) Color(0xFFB2C7FF) else Color(0xFF1B4DC8)
        PdfStyle.NOTEBOOK -> if (dark) Color(0xFF99D6B8) else Color(0xFF286049)
    }
    Column(
        modifier.padding(top = 4.dp, bottom = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.fillMaxWidth()) {
            Box(
                Modifier.fillMaxWidth().border(
                    if (selected) 2.dp else 1.dp, if (selected) accent else colors.outlineVariant,
                    RoundedCornerShape(13.dp)
                ).padding(5.dp).aspectRatio(595f / 842f).clip(RoundedCornerShape(8.dp))
                    .background(colors.surfaceContainerLow),
                contentAlignment = Alignment.Center
            ) {
                when {
                    image != null -> Image(
                        bitmap = image, contentDescription = null, modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit, filterQuality = FilterQuality.Medium
                    )
                    loading -> CircularProgressIndicator(Modifier.size(18.dp), color = accent, strokeWidth = 2.dp)
                    else -> Text("暂无预览", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }
            if (selected) {
                Box(
                    Modifier.align(Alignment.TopEnd).offset(x = 3.dp, y = (-4).dp)
                        .size(24.dp).background(colors.surface, CircleShape).padding(2.dp).background(accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp),
                        tint = if (dark) Color.Black else Color.White)
                }
            }
        }
        Text(
            if (compact) "${style.letter}\n${style.label}" else "${style.letter} · ${style.label}",
            color = if (selected) accent else colors.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
