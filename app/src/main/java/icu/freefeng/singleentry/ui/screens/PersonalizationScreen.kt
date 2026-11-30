package icu.freefeng.singleentry.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.rounded.DarkMode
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import icu.freefeng.singleentry.ui.LedgerControlShape
import icu.freefeng.singleentry.ui.SettingsScaffold as Scaffold
import icu.freefeng.singleentry.ui.plus
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.DownloadableFontManager
import icu.freefeng.singleentry.data.MAX_SIZE_PERCENT
import icu.freefeng.singleentry.data.MIN_SIZE_PERCENT
import icu.freefeng.singleentry.ui.DefaultLedgerFont
import icu.freefeng.singleentry.ui.GlassAlertDialog
import icu.freefeng.singleentry.ui.GRAPHITE_THEME_PALETTE
import icu.freefeng.singleentry.ui.LocalDarkTheme
import icu.freefeng.singleentry.ui.LocalThemeReveal
import icu.freefeng.singleentry.ui.SubpageBackHandler
import icu.freefeng.singleentry.ui.SubpageTransitionHost
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.ui.themePalettes
import icu.freefeng.singleentry.ui.themeContrast
import icu.freefeng.singleentry.ui.availableLedgerFontStyle
import icu.freefeng.singleentry.ui.availableThemePalette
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
    var downloadedFontStyles by remember(context) {
        mutableStateOf<Set<Int>>(
            DownloadableFontManager.fonts
                .filter { DownloadableFontManager.isDownloaded(context, it.styleIndex) }
                .mapTo(mutableSetOf()) { it.styleIndex }
        )
    }
    var downloadingFontStyle by remember { mutableIntStateOf(-1) }
    var pendingTransitionStyle by rememberSaveable {
        mutableIntStateOf(preferences.analysisTransitionStyle.coerceIn(0, 1))
    }
    var ledgerPreferencePage by rememberSaveable { mutableStateOf<LedgerPreferencePage?>(null) }
    SubpageBackHandler(enabled = ledgerPreferencePage != null) { ledgerPreferencePage = null }
    SubpageTransitionHost(
        route = ledgerPreferencePage ?: LedgerPreferencePage.HOME,
        parentOf = { if (it == LedgerPreferencePage.HOME) null else LedgerPreferencePage.HOME }
    ) { currentPreferencePage ->
        if (currentPreferencePage != LedgerPreferencePage.HOME) {
            LedgerPreferenceSectionScreen(
                page = currentPreferencePage,
                preferences = preferences,
                onBack = { ledgerPreferencePage = null },
                onChanged = onChanged,
                onRequestHideMarkers = { onChanged(preferences.copy(hideEntryMarkers = true)) }
            )
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                topBar = {
                    TopAppBar(
                        title = { Text("个性化", fontWeight = FontWeight.Bold) },
                        navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回") } },
                        actions = {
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
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 120.dp) + padding,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(66.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                            shadowElevation = 0.dp,
                            tonalElevation = 0.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) { Text("📒", style = MaterialTheme.typography.headlineMedium) }
                        }
                        Column(Modifier.weight(1f).padding(start = 15.dp)) {
                            Text("把小账本调成喜欢的样子", fontWeight = FontWeight.ExtraBold)
                            Text(
                                "${themePalettes.getValue(availableThemePalette(preferences.themePalette)).name} · ${if (darkTheme) "夜间" else "日间"}模式",
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Row(Modifier.padding(top = 9.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(Modifier.size(28.dp, 8.dp), CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)) {}
                                Surface(Modifier.size(18.dp, 8.dp), CircleShape, color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.66f)) {}
                                Surface(Modifier.size(12.dp, 8.dp), CircleShape, color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.60f)) {}
                            }
                        }
                    }
                }
            }
            item { SectionTitle("主题颜色") }
            item {
                val paletteOrder = remember {
                    themePalettes.keys.filter { it != GRAPHITE_THEME_PALETTE } + GRAPHITE_THEME_PALETTE
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
            }
            item {
                SettingsCard {
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .toggleable(
                                value = preferences.followSystemNightMode,
                                role = Role.Switch,
                                onValueChange = { onChanged(preferences.copy(followSystemNightMode = it)) }
                            )
                            .padding(horizontal = 15.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("跟随系统外观", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        Switch(checked = preferences.followSystemNightMode, onCheckedChange = null)
                    }
                }
            }
            item { SectionTitle("布局大小") }
            item {
                PreferenceSlider(
                    value = preferences.layoutSize,
                    onValueChanged = { onChanged(preferences.copy(layoutSize = it)) }
                )
            }
            item { SectionTitle("字体大小") }
            item {
                PreferenceSlider(
                    value = preferences.fontSize,
                    onValueChanged = { onChanged(preferences.copy(fontSize = it)) }
                )
            }
            item { SectionTitle("字体样式") }
            item {
                SettingsCard {
                    SettingsRow(
                        icon = Icons.Rounded.TextFields,
                        title = "字体样式",
                        subtitle = "",
                        onClick = {
                            downloadedFontStyles = DownloadableFontManager.fonts
                                .filter { DownloadableFontManager.isDownloaded(context, it.styleIndex) }
                                .mapTo(mutableSetOf()) { it.styleIndex }
                            val currentStyle = availableLedgerFontStyle(preferences.fontStyle)
                            pendingFontStyle = if (
                                currentStyle <= 1 || currentStyle in downloadedFontStyles
                            ) currentStyle else 0
                            fontDialogOpen = true
                        }
                    )
                }
            }
            item { SectionTitle("切换动画") }
            item {
                SettingsCard {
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
            item { SectionTitle("记账偏好") }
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
            title = {
                Column {
                    Text("选择字体样式", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "挑一款看账时更舒服的字",
                        modifier = Modifier.padding(top = 3.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    FontStyleOption(
                        title = "小赖手写",
                        description = "内置 · 默认字体",
                        preview = "single entry · 今天也要好好记账",
                        fontFamily = DefaultLedgerFont,
                        selected = pendingFontStyle == 0,
                        onClick = { pendingFontStyle = 0 }
                    )
                    FontStyleOption(
                        title = "书卷",
                        description = "温柔、有纸张感，适合慢慢翻阅",
                        preview = "single entry · 每一笔都有温度",
                        fontFamily = FontFamily.Serif,
                        selected = pendingFontStyle == 1,
                        onClick = { pendingFontStyle = 1 }
                    )
                    DownloadableFontManager.fonts.forEach { font ->
                        val downloaded = font.styleIndex in downloadedFontStyles
                        val downloading = downloadingFontStyle == font.styleIndex
                        val selected = pendingFontStyle == font.styleIndex
                        FontStyleOption(
                            title = font.name,
                            description = if (downloaded) {
                                "已下载到本机，可随时切换使用"
                            } else {
                                "按需下载，不会增加安装包体积"
                            },
                            preview = if (downloaded) {
                                "single entry · 每一笔都写得很可爱"
                            } else {
                                "下载后可预览完整手写效果"
                            },
                            fontFamily = DownloadableFontManager.fontFamily(context, font.styleIndex)
                                ?: DefaultLedgerFont,
                            selected = selected,
                            enabled = downloaded,
                            actionLabel = when {
                                downloading -> "下载中…"
                                downloaded && selected -> null
                                downloaded -> "已下载"
                                else -> "下载"
                            },
                            actionEnabled = !downloaded && !downloading,
                            onAction = if (!downloaded && !downloading) {
                                {
                                    downloadingFontStyle = font.styleIndex
                                    scope.launch {
                                        runCatching {
                                            DownloadableFontManager.download(context, font.styleIndex)
                                        }.onSuccess {
                                            downloadedFontStyles = downloadedFontStyles + font.styleIndex
                                            Toast.makeText(
                                                context,
                                                "${font.name}下载完成，轻触字体即可选择",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }.onFailure {
                                            Toast.makeText(
                                                context,
                                                "${font.name}下载失败，请检查网络后重试",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        downloadingFontStyle = -1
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
            title = {
                Column {
                    Text("选择切换动画", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "挑一种翻看分析时更顺手的过渡",
                        modifier = Modifier.padding(top = 3.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FontStyleOption(
                        title = "滑动淡出",
                        description = "卡片跟随手指左右滑动，排行内容依次展开",
                        preview = "支出关键词  →  收入关键词",
                        fontFamily = MaterialTheme.typography.bodyMedium.fontFamily ?: DefaultLedgerFont,
                        selected = pendingTransitionStyle == 0,
                        onClick = { pendingTransitionStyle = 0 }
                    )
                    FontStyleOption(
                        title = "淡入过渡",
                        description = "保留现在的轻柔淡入，内容上下依次出现",
                        preview = "轻轻隐去 · 再慢慢浮现",
                        fontFamily = MaterialTheme.typography.bodyMedium.fontFamily ?: DefaultLedgerFont,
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
    HOME("个性化"), INPUT("录入与识别"), DISPLAY("账单显示"), ANALYSIS("分析与标签")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LedgerPreferenceSectionScreen(
    page: LedgerPreferencePage,
    preferences: AppPreferences,
    onBack: () -> Unit,
    onChanged: (AppPreferences) -> Unit,
    onRequestHideMarkers: () -> Unit
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(page.title, fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().elasticVerticalOverscroll(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp) + padding,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SettingsCard {
                    when (page) {
                        LedgerPreferencePage.HOME -> Unit
                        LedgerPreferencePage.INPUT -> {
                            ToggleSetting(Icons.Rounded.TouchApp, "记账触感", "保存成功时轻轻震动", preferences.hapticsEnabled) {
                                onChanged(preferences.copy(hapticsEnabled = it))
                            }
                            SettingsDivider()
                            ToggleSetting(Icons.Rounded.History, "最近常记", "收进小账本时显示最近常用账目", preferences.showRecentFrequent) {
                                onChanged(preferences.copy(showRecentFrequent = it))
                            }
                            SettingsDivider()
                            ToggleSetting(Icons.Rounded.ContentPaste, "自动识别提示栏", "打开应用时识别剪贴板里的短账单", preferences.autoClipboardRecognition) {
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
                            ToggleSetting(Icons.AutoMirrored.Rounded.MergeType, "多标签", "可选择多个二级标签后统一保存", preferences.multiTagSelectionEnabled) {
                                onChanged(preferences.copy(multiTagSelectionEnabled = it))
                            }
                            SettingsDivider()
                            ToggleSetting(Icons.Rounded.CalendarMonth, "跳转每日账目", "允许从分析记录直达对应日期", preferences.jumpToDailyLedger) {
                                onChanged(preferences.copy(jumpToDailyLedger = it))
                            }
                            SettingsDivider()
                            ToggleSetting(Icons.AutoMirrored.Rounded.MergeType, "合并支出相似关键词", "合并 API、炒饭、面食等相似项目", preferences.mergeSimilarExpenseKeywords) {
                                onChanged(preferences.copy(mergeSimilarExpenseKeywords = it))
                            }
                        }
                    }
                }
            }
        }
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
    value: Float,
    onValueChanged: (Float) -> Unit
) {
    val safeValue = if (value.isFinite()) {
        value.coerceIn(MIN_SIZE_PERCENT, MAX_SIZE_PERCENT)
    } else {
        50f
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp
    ) {
        Column(Modifier.padding(horizontal = 15.dp, vertical = 11.dp)) {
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
                            shadowElevation = 2.dp
                        ) {}
                    },
                    track = { Box(Modifier.fillMaxWidth().height(9.dp)) }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("小", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "${safeValue.roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text("大", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun FontStyleOption(
    title: String,
    description: String,
    preview: String,
    fontFamily: FontFamily,
    selected: Boolean,
    enabled: Boolean = true,
    actionLabel: String? = null,
    actionEnabled: Boolean = true,
    onAction: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val optionShape = MaterialTheme.shapes.medium
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(optionShape)
            .clickable(enabled = enabled, onClick = onClick),
        shape = optionShape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Column(Modifier.padding(horizontal = 13.dp, vertical = 9.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontWeight = FontWeight.Bold, fontFamily = fontFamily)
                if (actionLabel != null) {
                    Surface(
                        modifier = Modifier.clickable(
                            enabled = actionEnabled && onAction != null,
                            onClick = { onAction?.invoke() }
                        ),
                        shape = LedgerControlShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
                    ) {
                        Text(
                            actionLabel,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary.copy(
                                alpha = if (actionEnabled) 0.82f else 0.58f
                            )
                        )
                    }
                } else if (selected) {
                    Text("已选择", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            Text(
                description,
                modifier = Modifier.padding(top = 2.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                preview,
                modifier = Modifier.padding(top = 5.dp),
                style = MaterialTheme.typography.bodySmall,
                fontFamily = fontFamily,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f)
            )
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
    onChecked: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.78f)
            .clickable(enabled = enabled) { onChecked(!checked) }
            .padding(horizontal = 15.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIcon(icon)
        Column(Modifier.weight(1f).padding(horizontal = 11.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, enabled = enabled, onCheckedChange = onChecked)
    }
}
