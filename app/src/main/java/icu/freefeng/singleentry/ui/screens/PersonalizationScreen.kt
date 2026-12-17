package icu.freefeng.singleentry.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import icu.freefeng.singleentry.ui.LedgerControlShape
import icu.freefeng.singleentry.ui.SettingsScaffold as Scaffold
import icu.freefeng.singleentry.ui.plus
import icu.freefeng.singleentry.ui.ledgerPagePadding
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.withClipboardUnlimited
import icu.freefeng.singleentry.data.CloudUnavailableException
import icu.freefeng.singleentry.data.DownloadableFontManager
import icu.freefeng.singleentry.data.MAX_SIZE_PERCENT
import icu.freefeng.singleentry.data.MIN_SIZE_PERCENT
import icu.freefeng.singleentry.data.isClipboardSeparator
import icu.freefeng.singleentry.data.normalizeClipboardSeparators
import icu.freefeng.singleentry.ui.DefaultLedgerFont
import icu.freefeng.singleentry.ui.MARKER_GOTHIC_STYLE
import icu.freefeng.singleentry.ui.MarkerGothicFont
import icu.freefeng.singleentry.ui.GlassAlertDialog
import icu.freefeng.singleentry.ui.GRAPHITE_THEME_PALETTE
import icu.freefeng.singleentry.ui.LocalDarkTheme
import icu.freefeng.singleentry.ui.LocalThemeReveal
import icu.freefeng.singleentry.ui.SubpageBackHandler
import icu.freefeng.singleentry.ui.SubpageTransitionHost
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.ui.glassDialogFieldColors
import icu.freefeng.singleentry.ui.subpageOrigin
import icu.freefeng.singleentry.ui.themePalettes
import icu.freefeng.singleentry.ui.themeContrast
import icu.freefeng.singleentry.ui.availableLedgerFontStyle
import icu.freefeng.singleentry.ui.availableThemePalette
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalizationScreen(
    preferences: AppPreferences,
    onBack: () -> Unit,
    onChanged: (AppPreferences) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val darkTheme = LocalDarkTheme.current
    val reveal = LocalThemeReveal.current
    val latestPreferences by rememberUpdatedState(preferences)
    var fontDialogOpen by rememberSaveable { mutableStateOf(false) }
    var transitionDialogOpen by rememberSaveable { mutableStateOf(false) }
    var showHideMarkersConfirm by rememberSaveable { mutableStateOf(false) }
    var pendingFontStyle by rememberSaveable { mutableIntStateOf(availableLedgerFontStyle(preferences.fontStyle)) }
    var downloadingFontStyle by remember { mutableIntStateOf(-1) }
    var pendingTransitionStyle by rememberSaveable {
        mutableIntStateOf(preferences.analysisTransitionStyle.coerceIn(0, 1))
    }
    var ledgerPreferencePage by rememberSaveable { mutableStateOf<LedgerPreferencePage?>(null) }
    val backFromLedgerPreference = {
        ledgerPreferencePage = if (ledgerPreferencePage == LedgerPreferencePage.CLIPBOARD) {
            LedgerPreferencePage.INPUT
        } else null
    }
    SubpageBackHandler(enabled = ledgerPreferencePage != null, onBack = backFromLedgerPreference)
    SubpageTransitionHost(
        route = ledgerPreferencePage ?: LedgerPreferencePage.HOME,
        parentOf = {
            when (it) {
                LedgerPreferencePage.HOME -> null
                LedgerPreferencePage.CLIPBOARD -> LedgerPreferencePage.INPUT
                else -> LedgerPreferencePage.HOME
            }
        }
    ) { currentPreferencePage ->
        if (currentPreferencePage != LedgerPreferencePage.HOME) {
            LedgerPreferenceSectionScreen(
                page = currentPreferencePage,
                preferences = preferences,
                onBack = backFromLedgerPreference,
                onChanged = onChanged,
                onRequestHideMarkers = { onChanged(preferences.copy(hideEntryMarkers = true)) },
                onOpenClipboardSettings = { ledgerPreferencePage = LedgerPreferencePage.CLIPBOARD }
            )
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                topBar = {
                    SettingsTopBar("个性化", onBack) {
                        var centerInWindow by remember { mutableStateOf<Offset?>(null) }
                        IconButton(
                            onClick = {
                                val change = {
                                    onChanged(
                                        latestPreferences.copy(
                                            nightMode = !darkTheme,
                                            followSystemNightMode = false
                                        )
                                    )
                                }
                                if (reveal == null) change() else reveal.switchFrom(centerInWindow, change)
                            },
                            modifier = Modifier
                                .onGloballyPositioned { coordinates ->
                                    centerInWindow = coordinates.positionInWindow() +
                                        Offset(coordinates.size.width / 2f, coordinates.size.height / 2f)
                                }
                                .semantics {
                                    stateDescription = if (darkTheme) "夜间模式" else "日间模式"
                                }
                        ) {
                            Icon(
                                imageVector = if (darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = if (darkTheme) "切换日间模式" else "切换夜间模式"
                            )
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
                        val paletteOrder = remember {
                            themePalettes.keys.filter { it != GRAPHITE_THEME_PALETTE } + GRAPHITE_THEME_PALETTE
                        }
                        SettingsCard {
                            Row(
                                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("主题颜色", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Text(
                                    themePalettes.getValue(availableThemePalette(preferences.themePalette)).name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                paletteOrder.forEach { index ->
                                    val palette = themePalettes.getValue(index)
                                    ThemeColorDot(
                                        name = palette.name,
                                        color = palette.primary,
                                        selected = availableThemePalette(preferences.themePalette) == index,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onChanged(preferences.copy(themePalette = index)) }
                                    )
                                }
                            }
                            SettingsDivider()
                            SettingsRowContent(
                                Icons.Rounded.BrightnessAuto, "跟随系统外观",
                                onClick = { onChanged(preferences.copy(followSystemNightMode = !preferences.followSystemNightMode)) }
                            ) {
                                Switch(
                                    checked = preferences.followSystemNightMode,
                                    onCheckedChange = { onChanged(preferences.copy(followSystemNightMode = it)) }
                                )
                            }
                        }
                    }
                    item {
                        SettingsCard {
                            PreferenceSlider("布局大小", preferences.layoutSize) { onChanged(preferences.copy(layoutSize = it)) }
                            SettingsDivider()
                            PreferenceSlider("字体大小", preferences.fontSize) { onChanged(preferences.copy(fontSize = it)) }
                        }
                    }
                    item {
                        SettingsCard {
                            SettingsRow(
                                icon = Icons.Rounded.TextFields,
                                title = "字体样式",
                                subtitle = "",
                                onClick = {
                                    val currentStyle = availableLedgerFontStyle(preferences.fontStyle)
                                    pendingFontStyle = if (
                                        DownloadableFontManager.spec(currentStyle) != null &&
                                        DownloadableFontManager.fontFamily(context, currentStyle) == null
                                    ) 0 else currentStyle
                                    fontDialogOpen = true
                                }
                            )
                            SettingsDivider()
                            SettingsRow(
                                icon = Icons.Rounded.SwapHoriz,
                                title = "切换动画",
                                subtitle = "",
                                onClick = {
                                    pendingTransitionStyle = preferences.analysisTransitionStyle.coerceIn(0, 1)
                                    transitionDialogOpen = true
                                }
                            )
                        }
                    }
                    item {
                        SettingsCard {
                            SettingsSubpageRow(
                                destination = LedgerPreferencePage.INPUT,
                                icon = Icons.Rounded.TouchApp,
                                title = "录入与识别",
                                onClick = { ledgerPreferencePage = LedgerPreferencePage.INPUT }
                            )
                            SettingsDivider()
                            SettingsSubpageRow(
                                destination = LedgerPreferencePage.DISPLAY,
                                icon = Icons.Rounded.Visibility,
                                title = "账单显示",
                                onClick = { ledgerPreferencePage = LedgerPreferencePage.DISPLAY }
                            )
                            SettingsDivider()
                            SettingsSubpageRow(
                                destination = LedgerPreferencePage.ANALYSIS,
                                icon = Icons.Rounded.CalendarMonth,
                                title = "分析与标签",
                                onClick = { ledgerPreferencePage = LedgerPreferencePage.ANALYSIS }
                            )
                        }
                    }
                }
            }
        }
    }

    if (ledgerPreferencePage == null && fontDialogOpen) {
        GlassAlertDialog(
            onDismissRequest = { fontDialogOpen = false },
            scrollText = true,
            title = { Text("选择字体样式") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    StyleOption(
                        title = "小赖手写",
                        subtitle = "这是小赖手写呀～",
                        fontFamily = DefaultLedgerFont,
                        selected = pendingFontStyle == 0,
                        onClick = { pendingFontStyle = 0 }
                    )
                    StyleOption(
                        title = "霞鹜漫黑",
                        subtitle = "用漫黑记下今天的好心情。",
                        fontFamily = MarkerGothicFont,
                        selected = pendingFontStyle == MARKER_GOTHIC_STYLE,
                        onClick = { pendingFontStyle = MARKER_GOTHIC_STYLE }
                    )
                    StyleOption(
                        title = "书卷",
                        subtitle = "来试试书卷字体怎么样？",
                        fontFamily = FontFamily.Serif,
                        selected = pendingFontStyle == 1,
                        onClick = { pendingFontStyle = 1 }
                    )
                    DownloadableFontManager.fonts.forEach { font ->
                        val family = DownloadableFontManager.fontFamily(context, font.styleIndex)
                        val downloading = downloadingFontStyle == font.styleIndex
                        StyleOption(
                            title = font.name,
                            subtitle = if (family != null) "悠哉悠哉，慢慢记一笔。" else null,
                            fontFamily = family,
                            selected = family != null && pendingFontStyle == font.styleIndex,
                            actionLabel = when {
                                family != null -> null
                                downloading -> "下载中…"
                                else -> "下载"
                            },
                            onAction = if (family == null && !downloading) {
                                {
                                    downloadingFontStyle = font.styleIndex
                                    scope.launch {
                                        val message = try {
                                            DownloadableFontManager.download(context, font.styleIndex)
                                            "${font.name}下载完成，轻触字体即可选择"
                                        } catch (cancelled: CancellationException) {
                                            throw cancelled
                                        } catch (_: CloudUnavailableException) {
                                            "当前暂不支持下载，请稍后重试。"
                                        } catch (_: Exception) {
                                            "无法保存字体，请检查设备存储空间后重试。"
                                        } finally {
                                            downloadingFontStyle = -1
                                        }
                                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            } else null,
                            onClick = { pendingFontStyle = font.styleIndex }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onChanged(preferences.copy(fontStyle = pendingFontStyle))
                    fontDialogOpen = false
                }) { Text("选好了") }
            },
            dismissButton = {
                TextButton(onClick = { fontDialogOpen = false }) { Text("取消") }
            }
        )
    }
    if (ledgerPreferencePage == null && transitionDialogOpen) {
        GlassAlertDialog(
            onDismissRequest = { transitionDialogOpen = false },
            scrollText = true,
            title = { Text("选择切换动画") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StyleOption(
                        title = "滑动淡出",
                        subtitle = "卡片跟随手指左右滑动，排行依次展开",
                        selected = pendingTransitionStyle == 0,
                        onClick = { pendingTransitionStyle = 0 }
                    )
                    StyleOption(
                        title = "淡入过渡",
                        subtitle = "内容轻柔淡入，并上下依次出现",
                        selected = pendingTransitionStyle == 1,
                        onClick = { pendingTransitionStyle = 1 }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onChanged(preferences.copy(analysisTransitionStyle = pendingTransitionStyle))
                    transitionDialogOpen = false
                }) { Text("选好了") }
            },
            dismissButton = {
                TextButton(onClick = { transitionDialogOpen = false }) { Text("取消") }
            }
        )
    }
    if (ledgerPreferencePage == null && showHideMarkersConfirm) {
        GlassAlertDialog(
            onDismissRequest = { showHideMarkersConfirm = false },
            title = { Text("开启关闭标记？", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "开启后会隐藏账单左侧图标、标记文字和右侧箭头，列表会更紧凑。由于右滑删除只从图标区域触发，开启后请在每日账目中长按多选删除，或先关闭此选项。"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onChanged(preferences.copy(hideEntryMarkers = true))
                    showHideMarkersConfirm = false
                }) { Text("继续开启") }
            },
            dismissButton = {
                TextButton(onClick = { showHideMarkersConfirm = false }) { Text("取消") }
            }
        )
    }
}

private enum class LedgerPreferencePage(val title: String) {
    HOME("个性化"), INPUT("录入与识别"), DISPLAY("账单显示"), ANALYSIS("分析与标签"),
    CLIPBOARD("自动识别提示栏")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LedgerPreferenceSectionScreen(
    page: LedgerPreferencePage,
    preferences: AppPreferences,
    onBack: () -> Unit,
    onChanged: (AppPreferences) -> Unit,
    onRequestHideMarkers: () -> Unit,
    onOpenClipboardSettings: () -> Unit
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        topBar = {
            SettingsTopBar(page.title, onBack)
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().elasticVerticalOverscroll(),
            contentPadding = ledgerPagePadding(bottom = 12.dp) + padding,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SettingsCard {
                    when (page) {
                        LedgerPreferencePage.HOME -> Unit
                        LedgerPreferencePage.INPUT -> {
                            ToggleSetting(Icons.Rounded.History, "最近常记", "收进小账本时显示最近常用账目", preferences.showRecentFrequent) {
                                onChanged(preferences.copy(showRecentFrequent = it))
                            }
                            SettingsDivider()
                            val recognitionEnabled = preferences.autoClipboardRecognition
                            ToggleSetting(
                                Icons.Rounded.ContentPaste,
                                "自动识别提示栏",
                                if (recognitionEnabled) "轻触设置笔数、日期和分隔符" else "打开应用时识别剪贴板里的账单",
                                recognitionEnabled,
                                modifier = if (recognitionEnabled) Modifier.subpageOrigin(
                                    LedgerPreferencePage.CLIPBOARD, MaterialTheme.colorScheme.surface
                                ) else Modifier,
                                onOpenOptions = onOpenClipboardSettings.takeIf { recognitionEnabled }
                            ) {
                                onChanged(preferences.copy(autoClipboardRecognition = it))
                            }
                            SettingsDivider()
                            ToggleSetting(Icons.Rounded.Schedule, "显示具体时间", "在今日与每日账目中显示记录时间", preferences.showSpecificTime) {
                                onChanged(preferences.copy(showSpecificTime = it, customEntryTimeEnabled = if (it) preferences.customEntryTimeEnabled else false))
                            }
                            if (preferences.showSpecificTime) {
                                SettingsDivider()
                                ToggleSetting(Icons.Rounded.EditCalendar, "自定义时间", "记账时可修改账单发生时间", preferences.customEntryTimeEnabled) {
                                    onChanged(preferences.copy(customEntryTimeEnabled = it))
                                }
                            }
                        }
                        LedgerPreferencePage.DISPLAY -> {
                            ToggleSetting(Icons.AutoMirrored.Rounded.MergeType, "合并同类统计", "同一一级标签下的多笔账单合并显示", preferences.mergeSimilarStatistics) {
                                onChanged(preferences.copy(mergeSimilarStatistics = it))
                            }
                            SettingsDivider()
                            ToggleSetting(Icons.Rounded.VisibilityOff, "关闭标记", "隐藏账单图标和标记文字，使用紧凑列表", preferences.hideEntryMarkers) {
                                if (it) onRequestHideMarkers() else onChanged(preferences.copy(hideEntryMarkers = false))
                            }
                        }
                        LedgerPreferencePage.ANALYSIS -> {
                            ToggleSetting(Icons.Rounded.CalendarMonth, "最近分析", "把本月分析替换为最近30天的账单分析", preferences.recent30DaysAnalysisEnabled) {
                                onChanged(preferences.copy(recent30DaysAnalysisEnabled = it))
                            }
                            SettingsDivider()
                            ToggleSetting(Icons.AutoMirrored.Rounded.MergeType, "多标签", "自动保存匹配的二级标签，关闭后随机选一个", preferences.multiTagSelectionEnabled) {
                                onChanged(preferences.copy(multiTagSelectionEnabled = it))
                            }
                        }
                        LedgerPreferencePage.CLIPBOARD -> ClipboardRecognitionOptions(preferences, onChanged)
                    }
                }
            }
        }
    }
}

private enum class ClipboardRecognitionOption { LIMIT, SEPARATORS }

@Composable
private fun ClipboardRecognitionOptions(preferences: AppPreferences, onChanged: (AppPreferences) -> Unit) {
    var editing by rememberSaveable { mutableStateOf<ClipboardRecognitionOption?>(null) }
    ToggleSetting(
        Icons.Rounded.EditCalendar,
        "识别标注日期",
        "把写有日期的账单记到对应日期",
        preferences.clipboardUseEntryDates
    ) { onChanged(preferences.copy(clipboardUseEntryDates = it)) }
    SettingsDivider()
    ToggleSetting(
        Icons.Rounded.ContentPaste,
        "不限笔数",
        "识别剪贴板中的全部账单",
        preferences.clipboardEntryLimit == null
    ) { onChanged(preferences.withClipboardUnlimited(it)) }
    val currentLimit = preferences.clipboardEntryLimit
    if (currentLimit != null) {
        SettingsDivider()
        SettingsRow(
            Icons.Rounded.TextFields,
            "账单笔数上限",
            "最多 $currentLimit 笔，超过时不提示"
        ) { editing = ClipboardRecognitionOption.LIMIT }
    }
    SettingsDivider()
    SettingsRow(
        Icons.AutoMirrored.Rounded.MergeType, "账单分隔符",
        listOf("换行").plus(preferences.clipboardSeparators.map(Char::toString)).joinToString("、")
    ) { editing = ClipboardRecognitionOption.SEPARATORS }

    when (editing) {
        ClipboardRecognitionOption.LIMIT -> if (currentLimit != null) {
            var draft by rememberSaveable(currentLimit) { mutableStateOf(currentLimit.toString()) }
            val limit = draft.toIntOrNull()?.takeIf { it > 0 }
            GlassAlertDialog(
                onDismissRequest = { editing = null },
                title = { Text("账单笔数上限") },
                text = {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it.filter { digit -> digit in '0'..'9' }.take(10) },
                        label = { Text("最多识别笔数") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = LedgerControlShape,
                        colors = glassDialogFieldColors(),
                        isError = draft.isNotEmpty() && limit == null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                },
                confirmButton = {
                    TextButton(
                        enabled = limit != null,
                        onClick = {
                            if (limit != null) {
                                onChanged(preferences.copy(clipboardEntryLimit = limit, clipboardLastFiniteLimit = limit))
                            }
                            editing = null
                        }
                    ) { Text("保存") }
                },
                dismissButton = { TextButton(onClick = { editing = null }) { Text("取消") } }
            )
        }
        ClipboardRecognitionOption.SEPARATORS -> {
            var draft by rememberSaveable { mutableStateOf(preferences.clipboardSeparators) }
            val valid = draft.all { it.isWhitespace() || isClipboardSeparator(it) }
            GlassAlertDialog(
                onDismissRequest = { editing = null },
                title = { Text("账单分隔符") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("换行始终分隔账单。可填写 +、；、| 等符号，留空则只按换行分隔。")
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            label = { Text("额外分隔符") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = LedgerControlShape,
                            colors = glassDialogFieldColors(),
                            isError = !valid,
                            supportingText = if (valid) null else {
                                { Text("请使用符号，保留小数点和日期分隔符。") }
                            }
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = valid,
                        onClick = {
                            onChanged(preferences.copy(clipboardSeparators = normalizeClipboardSeparators(draft)))
                            editing = null
                        }
                    ) { Text("保存") }
                },
                dismissButton = { TextButton(onClick = { editing = null }) { Text("取消") } }
            )
        }
        null -> Unit
    }
}

@Composable
private fun ThemeColorDot(
    name: String,
    color: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .semantics {
                contentDescription = name
                stateDescription = if (selected) "已选择" else "未选择"
            }
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.size(if (selected) 36.dp else 32.dp),
            shape = CircleShape,
            color = color,
            border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.onBackground)
            else if (color == Color.White) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp
        ) {
            if (selected) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.padding(8.dp),
                    tint = if (themeContrast(color, Color.White) >= themeContrast(color, Color.Black)) {
                        Color.White
                    } else Color.Black
                )
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun PreferenceSlider(
    label: String,
    value: Float,
    onValueChanged: (Float) -> Unit
) {
    val safeValue = if (value.isFinite()) {
        value.coerceIn(MIN_SIZE_PERCENT, MAX_SIZE_PERCENT)
    } else {
        50f
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text("${safeValue.roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box(Modifier.fillMaxWidth().height(42.dp)) {
            val inactive = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
            val active = MaterialTheme.colorScheme.primary.copy(alpha = 0.58f)
            Canvas(Modifier.matchParentSize().padding(horizontal = 10.dp)) {
                val trackHeight = 9.dp.toPx()
                val left = 0f
                val right = size.width
                val top = (size.height - trackHeight) / 2f
                val fraction = (safeValue / MAX_SIZE_PERCENT).coerceIn(0f, 1f)
                drawRoundRect(
                    color = inactive,
                    topLeft = Offset(left, top),
                    size = Size(right - left, trackHeight),
                    cornerRadius = CornerRadius(trackHeight / 2f)
                )
                drawRoundRect(
                    color = active,
                    topLeft = Offset(left, top),
                    size = Size((right - left) * fraction, trackHeight),
                    cornerRadius = CornerRadius(trackHeight / 2f)
                )
            }
            Slider(
                value = safeValue,
                onValueChange = { onValueChanged(it.coerceIn(MIN_SIZE_PERCENT, MAX_SIZE_PERCENT)) },
                valueRange = MIN_SIZE_PERCENT..MAX_SIZE_PERCENT,
                steps = 0,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = Color.Transparent,
                    inactiveTrackColor = Color.Transparent,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent
                ),
                thumb = {
                    Surface(
                        modifier = Modifier.size(width = 9.dp, height = 25.dp),
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surface.copy(alpha = 0.82f)),
                        shadowElevation = 0.dp
                    ) {}
                },
                track = { Box(Modifier.fillMaxWidth().height(9.dp)) }
            )
        }
    }
}

@Composable
private fun StyleOption(
    title: String,
    subtitle: String?,
    selected: Boolean,
    fontFamily: FontFamily? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val shape = MaterialTheme.shapes.medium
    val selection = if (actionLabel == null) {
        Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
    } else Modifier
    Surface(
        modifier = Modifier.fillMaxWidth().clip(shape).then(selection),
        shape = shape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier.heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontWeight = FontWeight.Bold, fontFamily = fontFamily)
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = fontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (actionLabel != null) {
                TextButton(enabled = onAction != null, onClick = { onAction?.invoke() }) {
                    Text(actionLabel)
                }
            } else if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun ToggleSetting(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onOpenOptions: (() -> Unit)? = null,
    onChecked: (Boolean) -> Unit
) {
    SettingsRowContent(
        icon, title, subtitle, modifier, enabled = enabled,
        onClick = { onOpenOptions?.invoke() ?: onChecked(!checked) }
    ) {
        Switch(checked = checked, enabled = enabled, onCheckedChange = onChecked)
    }
}
