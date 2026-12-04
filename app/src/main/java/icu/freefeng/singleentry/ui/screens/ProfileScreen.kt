package icu.freefeng.singleentry.ui.screens

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PinDrop
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import icu.freefeng.singleentry.ui.LedgerControlShape
import icu.freefeng.singleentry.ui.LedgerPanelCorner
import icu.freefeng.singleentry.ui.GlassAlertDialog
import icu.freefeng.singleentry.ui.DialogSectionSpacing
import icu.freefeng.singleentry.ui.GlassDialogWindowEffect
import icu.freefeng.singleentry.ui.glassDialogContainerColor
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import icu.freefeng.singleentry.DataTransferState
import icu.freefeng.singleentry.BillImportState
import icu.freefeng.singleentry.UpdateState
import icu.freefeng.singleentry.SharedBillState
import icu.freefeng.singleentry.MoreFeatureAction
import icu.freefeng.singleentry.MoreFeatureState
import icu.freefeng.singleentry.ProblemUploadState
import icu.freefeng.singleentry.R
import icu.freefeng.singleentry.data.AppPreferences
import icu.freefeng.singleentry.data.LedgerEntry
import icu.freefeng.singleentry.data.Place
import icu.freefeng.singleentry.data.ProblemIssueDraft
import icu.freefeng.singleentry.data.RecycleBinEntry
import icu.freefeng.singleentry.data.SharedBillRecord
import icu.freefeng.singleentry.ui.LocalLayoutScale
import icu.freefeng.singleentry.ui.ledgerPageGutter
import icu.freefeng.singleentry.ui.SubpageBackHandler
import icu.freefeng.singleentry.ui.SubpageTransitionHost
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.ui.subpageOrigin
import icu.freefeng.singleentry.ui.glassDialogFieldColors
import icu.freefeng.singleentry.ui.softCardShadow
import icu.freefeng.singleentry.ui.ledgerModuleShadow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class ProfilePage { HOME, PLACES, BUDGET, PERSONALIZATION, MORE, DATA, RECYCLE_BIN, ABOUT }

private val financeQuotes = listOf(
    "先照顾好今天的每一笔，明天就会更从容",
    "把钱花在真正在意的地方",
    "清楚地记录，是安心生活的开始",
    "收入有方向，支出有分寸",
    "不追求每笔完美，只让每笔都明白",
    "留一点余地，也给生活留一点轻松",
    "小钱认真记，大目标慢慢靠近",
    "会管理当下，也会拥有未来",
    "预算不是束缚，是给喜欢的事留位置",
    "今天比昨天更懂自己的钱"
)

@Composable
fun ProfileScreen(
    entries: List<LedgerEntry>,
    places: List<Place>,
    preferences: AppPreferences,
    updateState: UpdateState,
    dataTransferState: DataTransferState,
    billImportState: BillImportState,
    sharedBillState: SharedBillState,
    sharedBillRecords: List<SharedBillRecord>,
    recycleBinEntries: List<RecycleBinEntry>,
    onSaveEntry: (LedgerEntry) -> Unit,
    onAddPlaceFromEntry: (Place) -> Place,
    onSavePlace: (Place) -> Unit,
    onDeletePlace: (Place) -> Unit,
    onPreferencesChanged: (AppPreferences) -> Unit,
    onCheckUpdates: () -> Unit,
    onBackup: () -> Unit,
    onImportBackup: (Uri) -> Unit,
    onPrepareBillFile: (Uri) -> Unit,
    onPrepareBillText: (String) -> Unit,
    onSetBillImportDate: (Long) -> Unit,
    onConfirmBillImport: () -> Unit,
    onDismissBillImport: () -> Unit,
    onExportPdf: (String) -> Unit,
    onExportExcel: (String) -> Unit,
    onExportMarkdown: (String) -> Unit,
    onExportText: (String) -> Unit,
    onShareBill: (String, String, Long, Long, Int) -> Unit,
    onUpdateSharedBill: (SharedBillRecord, String, Long, Long) -> Unit,
    onExtendSharedBill: (SharedBillRecord, String, Int) -> Unit,
    onDeleteSharedBill: (SharedBillRecord, String) -> Unit,
    onReceiveSharedBill: (String, String) -> Unit,
    onDismissSharedMessage: () -> Unit,
    onRestoreRecycleBinEntry: (Long) -> Unit,
    onClearRecycleBin: () -> Unit,
    onClearEntries: () -> Unit,
    onDismissDataMessage: () -> Unit,
    moreFeatureState: MoreFeatureState,
    onPreviewMoreFeature: (MoreFeatureAction) -> Unit,
    onDismissMoreFeaturePreviewItem: (String) -> Unit,
    onConfirmMoreFeature: () -> Unit,
    onCancelMoreFeature: () -> Unit,
    onDismissMoreFeature: () -> Unit,
    problemUploadState: ProblemUploadState,
    onUploadProblems: (List<ProblemIssueDraft>) -> Unit,
    onDismissProblemUploadState: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = true
) {
    var page by rememberSaveable { mutableStateOf(ProfilePage.HOME) }
    val backHome = { page = ProfilePage.HOME }
    val goBack = {
        page = if (page == ProfilePage.RECYCLE_BIN) ProfilePage.DATA else ProfilePage.HOME
    }
    SubpageBackHandler(enabled = isActive && page != ProfilePage.HOME, onBack = goBack)
    SubpageTransitionHost(
        route = page,
        parentOf = { destination ->
            when (destination) {
                ProfilePage.HOME -> null
                ProfilePage.RECYCLE_BIN -> ProfilePage.DATA
                else -> ProfilePage.HOME
            }
        },
        modifier = modifier,
        isActive = isActive
    ) { current ->
        when (current) {
            ProfilePage.HOME -> ProfileHome(
                entries = entries,
                places = places,
                preferences = preferences,
                onPreferencesChanged = onPreferencesChanged,
                onOpenPlaces = { page = ProfilePage.PLACES },
                onOpenBudget = { page = ProfilePage.BUDGET },
                onOpenPersonalization = { page = ProfilePage.PERSONALIZATION },
                onOpenMore = { page = ProfilePage.MORE },
                onOpenData = { page = ProfilePage.DATA },
                onOpenAbout = { page = ProfilePage.ABOUT }
            )
            ProfilePage.PLACES -> PlaceManagerScreen(
                entries = entries,
                places = places,
                preferences = preferences,
                onBack = backHome,
                onSaveEntry = onSaveEntry,
                onAddPlaceFromEntry = onAddPlaceFromEntry,
                onSave = onSavePlace,
                onDelete = onDeletePlace
            )
            ProfilePage.BUDGET -> BudgetManagementScreen(entries, preferences, backHome, onPreferencesChanged)
            ProfilePage.PERSONALIZATION -> PersonalizationScreen(preferences, backHome, onPreferencesChanged)
            ProfilePage.MORE -> MoreFeaturesScreen(
                preferences = preferences,
                onPreferencesChanged = onPreferencesChanged,
                state = moreFeatureState,
                onBack = backHome,
                onPreview = onPreviewMoreFeature,
                onDismissPreviewItem = onDismissMoreFeaturePreviewItem,
                onConfirm = onConfirmMoreFeature,
                onCancel = onCancelMoreFeature,
                onDismissState = onDismissMoreFeature
            )
            ProfilePage.DATA -> SoftwareDataScreen(
                entries = entries,
                dataTransferState = dataTransferState,
                billImportState = billImportState,
                sharedBillState = sharedBillState,
                sharedBillRecords = sharedBillRecords,
                onBack = backHome,
                onBackup = onBackup,
                onImportBackup = onImportBackup,
                onPrepareBillFile = onPrepareBillFile,
                onPrepareBillText = onPrepareBillText,
                onSetBillImportDate = onSetBillImportDate,
                onConfirmBillImport = onConfirmBillImport,
                onDismissBillImport = onDismissBillImport,
                onExportPdf = onExportPdf,
                onExportExcel = onExportExcel,
                onExportMarkdown = onExportMarkdown,
                onExportText = onExportText,
                onShareBill = onShareBill,
                onUpdateSharedBill = onUpdateSharedBill,
                onExtendSharedBill = onExtendSharedBill,
                onDeleteSharedBill = onDeleteSharedBill,
                onReceiveSharedBill = onReceiveSharedBill,
                onDismissSharedMessage = onDismissSharedMessage,
                recycleBinCount = recycleBinEntries.size,
                onOpenRecycleBin = { page = ProfilePage.RECYCLE_BIN },
                recycleBinOrigin = Modifier.subpageOrigin(
                    ProfilePage.RECYCLE_BIN, MaterialTheme.colorScheme.surface, LedgerPanelCorner
                ),
                onClearEntries = onClearEntries,
                onDismissMessage = onDismissDataMessage
            )
            ProfilePage.RECYCLE_BIN -> RecycleBinScreen(
                entries = recycleBinEntries,
                onBack = { page = ProfilePage.DATA },
                onRestore = onRestoreRecycleBinEntry,
                onClear = onClearRecycleBin
            )
            ProfilePage.ABOUT -> AboutSingleEntryScreen(
                preferences = preferences,
                updateState = updateState,
                onBack = backHome,
                onPreferencesChanged = onPreferencesChanged,
                onCheckUpdates = onCheckUpdates,
                problemUploadState = problemUploadState,
                onUploadProblems = onUploadProblems,
                onDismissProblemUploadState = onDismissProblemUploadState
            )
        }
    }
}

@Composable
private fun ProfileHome(
    entries: List<LedgerEntry>,
    places: List<Place>,
    preferences: AppPreferences,
    onPreferencesChanged: (AppPreferences) -> Unit,
    onOpenPlaces: () -> Unit,
    onOpenBudget: () -> Unit,
    onOpenPersonalization: () -> Unit,
    onOpenMore: () -> Unit,
    onOpenData: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val scale = LocalLayoutScale.current
    val pageGutter = ledgerPageGutter()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var editProfile by remember { mutableStateOf(false) }
    var financeQuote by rememberSaveable { mutableStateOf(financeQuotes.random()) }
    DisposableEffect(lifecycleOwner) {
        // An observer added to a started owner immediately replays ON_START.
        // Keep the same quote when the parent is recomposed for a return.
        var wasStopped = !lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> wasStopped = true
                Lifecycle.Event.ON_START -> if (wasStopped) {
                    wasStopped = false
                    financeQuote = financeQuotes.filterNot { it == financeQuote }.random()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val avatarLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val storedUri = withContext(Dispatchers.IO) { storeProfileImage(context, uri) }
            storedUri?.let { onPreferencesChanged(preferences.copy(profileImageUri = it)) }
        }
    }
    icu.freefeng.singleentry.ui.ScrollEdgeLayout(Modifier.fillMaxSize().statusBarsPadding(), topBar = {
        Text(
            text = "我",
            modifier = Modifier.padding(
                start = pageGutter,
                top = 16.dp * scale,
                end = pageGutter,
                bottom = 10.dp * scale
            ),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold
        )
    }) { topInset ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().elasticVerticalOverscroll(maxTravel = 56.dp),
            contentPadding = PaddingValues(pageGutter, topInset + 2.dp * scale, pageGutter, 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp * scale)
        ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth().ledgerModuleShadow(MaterialTheme.shapes.large)
                    .clickable { editProfile = true },
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 16.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        ProfileAvatar(
                            imageUri = preferences.profileImageUri,
                            avatarIndex = preferences.profileAvatar,
                            modifier = Modifier.clickable {
                                avatarLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                        Column(
                            Modifier.weight(1f).padding(start = 12.dp).clickable { editProfile = true }
                        ) {
                            Text(preferences.profileName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            Text(
                                financeQuote,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.68f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 7.dp, top = 14.dp, end = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("累计笔数 ${entries.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.72f))
                        Text("常去地点 ${places.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.72f))
                    }
                }
            }
        }
        item { SectionTitle("账本") }
        item {
            SettingsCard {
                SettingsSubpageRow(ProfilePage.PLACES, Icons.Rounded.PinDrop, "常去地点", onClick = onOpenPlaces)
                SettingsDivider()
                SettingsSubpageRow(
                    ProfilePage.BUDGET,
                    Icons.Rounded.AccountBalanceWallet,
                    "每月预算",
                    onClick = onOpenBudget
                )
                SettingsDivider()
                SettingsSubpageRow(ProfilePage.PERSONALIZATION, Icons.Rounded.Style, "个性化", onClick = onOpenPersonalization)
            }
        }
        item { SectionTitle("应用") }
        item {
            SettingsCard {
                SettingsSubpageRow(ProfilePage.DATA, Icons.Rounded.CloudSync, "软件数据", onClick = onOpenData)
                SettingsDivider()
                SettingsSubpageRow(ProfilePage.MORE, Icons.Rounded.Star, "更多功能", onClick = onOpenMore)
            }
        }
        item { SectionTitle("关于") }
        item {
            SettingsCard {
                SettingsSubpageRow(ProfilePage.ABOUT, Icons.Rounded.Info, "关于 single entry", onClick = onOpenAbout)
            }
        }
        item {
            Text(
                "single entry · 让每一笔都有温度",
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outline,
                style = MaterialTheme.typography.bodySmall,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
        }
    }

    if (editProfile) {
        ProfileEditorDialog(
            preferences = preferences,
            onDismiss = { editProfile = false },
            onSave = { onPreferencesChanged(it); editProfile = false }
        )
    }

}

private val builtInAvatars = listOf(
    R.drawable.avatar_fox,
    R.drawable.avatar_cat,
    R.drawable.avatar_capybara,
    R.drawable.avatar_whale,
    R.drawable.avatar_red_panda,
    R.drawable.avatar_crane
)

@Composable
private fun ProfileAvatar(imageUri: String, avatarIndex: Int, modifier: Modifier = Modifier) {
    val bitmap by rememberProfileBitmap(imageUri)
    Surface(
        modifier = modifier.size(58.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        shadowElevation = 3.dp
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!,
                contentDescription = "头像",
                modifier = Modifier.fillMaxSize().clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        } else {
            Image(
                painter = painterResource(builtInAvatars.getOrElse(avatarIndex) { builtInAvatars.first() }),
                contentDescription = "内置头像",
                modifier = Modifier.fillMaxSize().clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        }
    }
}

private fun storeProfileImage(context: Context, sourceUri: Uri): String? = runCatching {
    val target = File(context.filesDir, "profile_avatar_${System.currentTimeMillis()}.img")
    val input = context.contentResolver.openInputStream(sourceUri) ?: return null
    input.use { source -> target.outputStream().use { destination -> source.copyTo(destination) } }
    context.filesDir.listFiles()
        ?.filter { it != target && it.name.startsWith("profile_avatar") }
        ?.forEach { it.delete() }
    Uri.fromFile(target).toString()
}.getOrNull()

@Composable
private fun rememberProfileBitmap(uriText: String): androidx.compose.runtime.State<ImageBitmap?> {
    val context = LocalContext.current
    return produceState<ImageBitmap?>(initialValue = null, key1 = uriText) {
        value = if (uriText.isBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(uriText)
                fun openStream() = if (uri.scheme == "file") {
                    uri.path?.let { File(it).inputStream() }
                } else {
                    context.contentResolver.openInputStream(uri)
                }
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                openStream()?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (bounds.outWidth / sample > 512 || bounds.outHeight / sample > 512) sample *= 2
                val options = BitmapFactory.Options().apply { inSampleSize = sample }
                openStream()?.use { BitmapFactory.decodeStream(it, null, options) }?.asImageBitmap()
            }.getOrNull()
        }
    }
}

@Composable
private fun ProfileEditorDialog(
    preferences: AppPreferences,
    onDismiss: () -> Unit,
    onSave: (AppPreferences) -> Unit
) {
    var name by remember(preferences.profileName) { mutableStateOf(preferences.profileName) }
    var avatar by remember(preferences.profileAvatar) { mutableStateOf(preferences.profileAvatar) }
    var clearPhoto by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    var appeared by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()

    fun finishDialog(action: () -> Unit) {
        if (closing) return
        closing = true
        // Release the text field and IME while the dialog still covers the
        // page. Otherwise the remaining inset update lands on the page after
        // the dialog is gone and looks like a small second bounce.
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        scope.launch {
            delay(170)
            action()
        }
    }

    Dialog(
        onDismissRequest = { finishDialog(onDismiss) },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        GlassDialogWindowEffect()
        LaunchedEffect(Unit) { appeared = true }
        val progress by animateFloatAsState(
            targetValue = if (appeared && !closing) 1f else 0f,
            animationSpec = tween(
                durationMillis = if (closing) 160 else 210,
                easing = FastOutSlowInEasing,
            ),
            label = "profile_editor_visibility",
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.13f * progress))
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .padding(horizontal = 22.dp)
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .graphicsLayer {
                        scaleX = 0.975f + 0.025f * progress
                        scaleY = 0.975f + 0.025f * progress
                        translationY = (1f - progress) * 10.dp.toPx()
                    },
                shape = MaterialTheme.shapes.extraLarge,
                color = glassDialogContainerColor(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.13f)),
                shadowElevation = 10.dp,
            ) {
                Column(
                    modifier = Modifier.graphicsLayer { alpha = progress }
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(DialogSectionSpacing),
                ) {
                    Text("编辑名片", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Column(
                        modifier = Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(DialogSectionSpacing),
                    ) {
                        Text(
                            "内置头像",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(Modifier.fillMaxWidth().selectableGroup()) {
                            builtInAvatars.forEachIndexed { index, drawable ->
                                val selected = avatar == index && (clearPhoto || preferences.profileImageUri.isBlank())
                                Box(
                                    modifier = Modifier.weight(1f)
                                        .height(48.dp)
                                        .selectable(
                                            selected = selected,
                                            enabled = !closing,
                                            role = Role.RadioButton,
                                            onClick = {
                                                avatar = index
                                                clearPhoto = true
                                            }
                                        )
                                        .padding(horizontal = 3.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Surface(
                                        modifier = Modifier.widthIn(max = 48.dp).aspectRatio(1f),
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            if (selected) 2.5.dp else 1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.16f),
                                        ),
                                        shadowElevation = if (selected) 2.dp else 0.dp,
                                    ) {
                                        Image(
                                            painter = painterResource(drawable),
                                            contentDescription = "内置头像 ${index + 1}",
                                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                                            contentScale = ContentScale.Crop,
                                        )
                                    }
                                }
                            }
                        }
                        OutlinedTextField(
                            colors = glassDialogFieldColors(),
                            value = name,
                            onValueChange = { if (it.length <= 16) name = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("昵称") },
                            singleLine = true,
                            shape = LedgerControlShape,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(enabled = !closing, onClick = { finishDialog(onDismiss) }) {
                            Text("取消")
                        }
                        val saveEnabled = name.isNotBlank() && !closing
                        val colors = MaterialTheme.colorScheme
                        Surface(
                            modifier = if (saveEnabled) Modifier.softCardShadow(LedgerControlShape) else Modifier,
                            shape = LedgerControlShape,
                            color = if (saveEnabled) colors.primaryContainer
                                else colors.surfaceVariant.copy(alpha = 0.55f),
                        ) {
                            TextButton(
                                enabled = saveEnabled,
                                shape = LedgerControlShape,
                                colors = ButtonDefaults.textButtonColors(contentColor = colors.onPrimaryContainer),
                                onClick = {
                                    finishDialog {
                                        onSave(
                                            preferences.copy(
                                                profileName = name.trim(),
                                                profileAvatar = avatar,
                                                profileImageUri = if (clearPhoto) "" else preferences.profileImageUri,
                                            )
                                        )
                                    }
                                },
                            ) { Text("保存") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, modifier = Modifier.padding(start = 4.dp, top = 3.dp), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().ledgerModuleShadow(MaterialTheme.shapes.large),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) { Column(content = content) }
}

@Composable
fun SettingsDivider() {
    androidx.compose.foundation.layout.Spacer(Modifier.height(3.dp))
}

@Composable
fun SettingsIcon(icon: ImageVector, danger: Boolean = false) {
    Surface(
        modifier = Modifier.size(42.dp),
        shape = MaterialTheme.shapes.small,
        color = if (danger) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.40f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                icon,
                null,
                modifier = Modifier.size(22.dp),
                tint = if (danger) MaterialTheme.colorScheme.error.copy(alpha = 0.58f)
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SettingsRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) =
    SettingsRowContent(icon, title, subtitle, Modifier, onClick)

@Composable
internal fun SettingsSubpageRow(
    destination: Any,
    icon: ImageVector,
    title: String,
    subtitle: String = "",
    radius: androidx.compose.ui.unit.Dp = 0.dp,
    onClick: () -> Unit
) = SettingsRowContent(
    icon, title, subtitle,
    Modifier.subpageOrigin(destination, MaterialTheme.colorScheme.surface, radius),
    onClick
)

@Composable
private fun SettingsRowContent(icon: ImageVector, title: String, subtitle: String, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 15.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIcon(icon)
        Column(Modifier.weight(1f).padding(horizontal = 11.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Icon(
            Icons.Rounded.ChevronRight,
            null,
            modifier = Modifier.size(21.dp),
            tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.48f)
        )
    }
}
