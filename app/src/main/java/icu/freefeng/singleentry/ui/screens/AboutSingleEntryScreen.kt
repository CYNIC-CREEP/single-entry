package icu.freefeng.singleentry.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import icu.freefeng.singleentry.ui.SettingsScaffold as Scaffold
import icu.freefeng.singleentry.ui.plus
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.BuildConfig
import icu.freefeng.singleentry.R
import icu.freefeng.singleentry.UpdateState
import icu.freefeng.singleentry.ProblemUploadState
import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.ProblemIssueDraft
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.ui.ledgerPageGutter
import icu.freefeng.singleentry.ui.SubpageBackHandler
import icu.freefeng.singleentry.ui.SubpageTransitionHost
import icu.freefeng.singleentry.update.GITHUB_PROJECT_URL

private const val AUTHOR_QQ = "3207770874"
private enum class AboutPage { OVERVIEW, FONT_SOURCES }

private data class FontSource(val name: String, val url: String)

private val fontSources = listOf(
    FontSource("小赖手写", "https://github.com/lxgw/kose-font"),
    FontSource("霞鹜漫黑", "https://github.com/lxgw/LxgwMarkerGothic"),
    FontSource("书卷", "https://source.android.com/docs/core/fonts/custom-font-fallback"),
    FontSource("悠哉手写", "https://github.com/lxgw/yozai-font")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutSingleEntryScreen(
    preferences: AppPreferences,
    updateState: UpdateState,
    onBack: () -> Unit,
    onPreferencesChanged: (AppPreferences) -> Unit,
    onCheckUpdates: () -> Unit,
    problemUploadState: ProblemUploadState,
    onUploadProblems: (List<ProblemIssueDraft>) -> Unit,
    onDismissProblemUploadState: () -> Unit
) {
    var page by rememberSaveable { mutableStateOf(AboutPage.OVERVIEW) }
    val closeFontSources = { page = AboutPage.OVERVIEW }
    SubpageBackHandler(page == AboutPage.FONT_SOURCES, closeFontSources)
    SubpageTransitionHost(
        route = page,
        parentOf = { if (it == AboutPage.FONT_SOURCES) AboutPage.OVERVIEW else null }
    ) { destination ->
        when (destination) {
            AboutPage.OVERVIEW -> AboutOverview(
                preferences, updateState, onBack, onPreferencesChanged, onCheckUpdates,
                problemUploadState, onUploadProblems, onDismissProblemUploadState,
                onOpenFontSources = { page = AboutPage.FONT_SOURCES }
            )
            AboutPage.FONT_SOURCES -> FontSourcesScreen(onBack = closeFontSources)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AboutOverview(
    preferences: AppPreferences,
    updateState: UpdateState,
    onBack: () -> Unit,
    onPreferencesChanged: (AppPreferences) -> Unit,
    onCheckUpdates: () -> Unit,
    problemUploadState: ProblemUploadState,
    onUploadProblems: (List<ProblemIssueDraft>) -> Unit,
    onDismissProblemUploadState: () -> Unit,
    onOpenFontSources: () -> Unit,
) {
    val context = LocalContext.current
    val gutter = ledgerPageGutter()
    var showProblemDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { SettingsTopBar("关于 single entry", onBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .elasticVerticalOverscroll(),
            contentPadding = PaddingValues(start = gutter, end = gutter, bottom = 120.dp) + padding,
            verticalArrangement = Arrangement.spacedBy(SettingsGroupGap)
        ) {
            item {
                SettingsCard(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)) {
                    Row(
                        Modifier.fillMaxWidth().padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Image(
                            painterResource(R.drawable.about_bill_notebook_image),
                            contentDescription = null,
                            modifier = Modifier.size(76.dp)
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("single entry", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                            Text(
                                "把琐碎日常，慢慢记成生活。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            item {
                SettingsCard {
                    SettingsRowContent(
                        SettingsGlyphs.autoUpdate, "自动检测更新",
                        onClick = { onPreferencesChanged(preferences.copy(autoCheckUpdates = !preferences.autoCheckUpdates)) }
                    ) {
                        Switch(
                            checked = preferences.autoCheckUpdates,
                            onCheckedChange = { onPreferencesChanged(preferences.copy(autoCheckUpdates = it)) }
                        )
                    }
                    SettingsDivider()
                    SettingsRowContent(
                        SettingsGlyphs.checkUpdate, "检查新版本", "当前版本 ${BuildConfig.VERSION_NAME}",
                        enabled = updateState != UpdateState.Checking, onClick = onCheckUpdates
                    ) {
                        if (updateState == UpdateState.Checking) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            SettingsChevron()
                        }
                    }
                }
            }
            item {
                SettingsCard {
                    SettingsRow(SettingsGlyphs.feedback, "反馈问题") { showProblemDialog = true }
                    SettingsDivider()
                    SettingsRow(SettingsGlyphs.contact, "联系作者") { openAuthorQq(context) }
                }
            }
            item {
                SettingsCard {
                    SettingsSubpageRow(AboutPage.FONT_SOURCES, SettingsGlyphs.font, "字体来源", onClick = onOpenFontSources)
                }
            }
            item {
                SettingsCard {
                    SettingsRow(SettingsGlyphs.github, "GitHub") { openAboutLink(context, GITHUB_PROJECT_URL) }
                }
            }
        }
    }

    if (showProblemDialog) {
        ProblemFeedbackDialog(
            state = problemUploadState,
            onUpload = onUploadProblems,
            onDismissState = onDismissProblemUploadState,
            onDismiss = {
                onDismissProblemUploadState()
                showProblemDialog = false
            }
        )
    }
}

@Composable
private fun FontSourcesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val gutter = ledgerPageGutter()
    Scaffold(topBar = { SettingsTopBar("字体来源", onBack) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().elasticVerticalOverscroll(),
            contentPadding = PaddingValues(start = gutter, end = gutter, bottom = 120.dp) + padding
        ) {
            item {
                SettingsCard {
                    fontSources.forEachIndexed { index, source ->
                        if (index > 0) SettingsDivider()
                        SettingsRow(
                            icon = SettingsGlyphs.font,
                            title = source.name,
                            onClick = { openAboutLink(context, source.url) }
                        )
                    }
                }
            }
        }
    }
}

private fun openAboutLink(context: Context, url: String) {
    if (!tryStartActivity(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)))) {
        Toast.makeText(context, "暂时无法打开链接", Toast.LENGTH_SHORT).show()
    }
}

private fun openAuthorQq(context: Context) {
    // QQ 的不同发行版对资料卡/临时会话协议支持不一致，先复制号码，
    // 即使某个版本只唤起主界面，用户也能直接粘贴搜索。
    copyAuthorQq(context)
    val profileUri = Uri.parse(
        "mqqapi://card/show_pslcard?src_type=internal&version=1&uin=$AUTHOR_QQ" +
            "&card_type=person&source=qrcode"
    )
    val chatUri = Uri.parse(
        "mqqwpa://im/chat?chat_type=wpa&uin=$AUTHOR_QQ&version=1" +
            "&src_type=web&web_src=oicqzone.com"
    )
    val alternateChatUri = Uri.parse(
        "mqqapi://im/chat?chat_type=wpa&uin=$AUTHOR_QQ&version=1&src_type=web"
    )
    val legacyChatUri = Uri.parse(
        "tencent://message/?uin=$AUTHOR_QQ&Site=single%20entry&Menu=yes"
    )
    val qqPackages = listOf(
        "com.tencent.mobileqq",
        "com.tencent.tim",
        "com.tencent.qqlite"
    )
    val deepLinkUris = listOf(profileUri, chatUri, alternateChatUri, legacyChatUri)
    val deepLinkIntents = buildList {
        qqPackages.forEach { packageName ->
            deepLinkUris.forEach { uri ->
                add(Intent(Intent.ACTION_VIEW, uri).setPackage(packageName))
            }
        }
        deepLinkUris.forEach { uri ->
            add(Intent(Intent.ACTION_VIEW, uri))
        }
    }

    for (intent in deepLinkIntents) {
        if (tryStartActivity(context, intent)) {
            Toast.makeText(
                context,
                "正在打开 QQ，作者号码已复制",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
    }

    val launchIntents = buildList {
        qqPackages.forEach { packageName ->
            context.packageManager.getLaunchIntentForPackage(packageName)?.let(::add)
            add(
                Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setPackage(packageName)
            )
        }
    }
    for (intent in launchIntents) {
        if (tryStartActivity(context, intent)) {
            Toast.makeText(
                context,
                "已打开 QQ，作者号码已复制，请在 QQ 中搜索",
                Toast.LENGTH_LONG
            ).show()
            return
        }
    }

    Toast.makeText(
        context,
        "未检测到可用的 QQ，作者号码已复制",
        Toast.LENGTH_LONG
    ).show()
}

private fun tryStartActivity(context: Context, intent: Intent): Boolean {
    return runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

private fun copyAuthorQq(context: Context) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("single entry 作者 QQ", AUTHOR_QQ))
}
