package icu.freefeng.singleentry.ui.screens

import android.graphics.drawable.ColorDrawable
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import icu.freefeng.singleentry.OtherLedgerViewModel
import icu.freefeng.singleentry.data.OtherLedgerBook
import icu.freefeng.singleentry.data.OtherLedgerEntry
import icu.freefeng.singleentry.data.OtherLedgerEntryType
import icu.freefeng.singleentry.ui.GlassAlertDialog
import icu.freefeng.singleentry.ui.LedgerControlShape
import icu.freefeng.singleentry.ui.LedgerPanelCorner
import icu.freefeng.singleentry.ui.LocalLedgerDockHeight
import icu.freefeng.singleentry.ui.LocalPageBackgroundColor
import icu.freefeng.singleentry.ui.elasticVerticalOverscroll
import icu.freefeng.singleentry.ui.formatMoney
import icu.freefeng.singleentry.ui.formatSignedMoney
import icu.freefeng.singleentry.ui.glassDialogFieldColors
import icu.freefeng.singleentry.ui.ledgerPagePadding
import icu.freefeng.singleentry.ui.softCardShadow
import java.math.RoundingMode

/**
 * Full-window destination so OT feels like a separate notebook and covers the
 * app's main pager / bottom navigation without coupling to its navigation.
 */
@Composable
fun OtherLedgerDestination(onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        FullScreenOtherLedgerWindowEffect()
        Surface(
            modifier = Modifier.fillMaxSize(),
            // A separate window paints the same opaque background as the home canvas.
            color = otherLedgerPageColor()
        ) {
            CompositionLocalProvider(LocalLedgerDockHeight provides null) {
                OtherLedgerScreen(onBack = onDismiss)
            }
        }
    }
}

/**
 * `usePlatformDefaultWidth = false` only guarantees the dialog's width on a
 * few vendor Android builds. Without an explicit window size its height can
 * still wrap the notebook content, allowing Today's header, FAB and bottom bar
 * to leak through the supposedly full-screen destination.
 */
@Composable
private fun FullScreenOtherLedgerWindowEffect() {
    val view = LocalView.current
    val background = otherLedgerPageColor()
    val darkTheme = background.luminance() < 0.5f
    SideEffect {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        window.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT
        )
        window.setBackgroundDrawable(ColorDrawable(background.toArgb()))
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        window.attributes = window.attributes.apply { dimAmount = 0f }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
        }
    }
}

@Composable
private fun otherLedgerPageColor() = LocalPageBackgroundColor.current.copy(alpha = 1f)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun OtherLedgerScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OtherLedgerViewModel = viewModel()
) {
    val books = viewModel.books
    val selectedIndex = books.indexOfFirst { it.id == viewModel.selectedBookId }.coerceAtLeast(0)
    val pagerState = rememberPagerState(
        initialPage = selectedIndex,
        pageCount = { books.size + 1 }
    )
    var editingEntry by remember { mutableStateOf<OtherLedgerEntry?>(null) }
    val arrival = rememberLedgerRowArrival()
    var addingToBook by remember { mutableStateOf<Long?>(null) }
    var editingBook by remember { mutableStateOf<OtherLedgerBook?>(null) }
    var deletingBook by remember { mutableStateOf<OtherLedgerBook?>(null) }
    var creatorVisible by remember { mutableStateOf(false) }
    var edgeDragDistance by remember { mutableFloatStateOf(0f) }

    BackHandler {
        if (creatorVisible) creatorVisible = false else onBack()
    }

    LaunchedEffect(viewModel.selectedBookId, books) {
        val target = books.indexOfFirst { it.id == viewModel.selectedBookId }
        if (target >= 0 && target != pagerState.currentPage) pagerState.animateScrollToPage(target)
    }
    LaunchedEffect(pagerState.settledPage, books) {
        books.getOrNull(pagerState.settledPage)?.let { viewModel.selectBook(it.id) }
    }

    Box(modifier.fillMaxSize().background(otherLedgerPageColor())) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "返回")
                }
                Text(
                    "其他账单",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                if (pagerState.currentPage < books.size) {
                    val colors = MaterialTheme.colorScheme
                    Surface(
                        modifier = Modifier.softCardShadow(LedgerControlShape, strength = 0.65f),
                        shape = LedgerControlShape,
                        color = colors.surface,
                        contentColor = colors.onSurfaceVariant,
                    ) {
                        Text(
                            "${pagerState.currentPage + 1}/${books.size}",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1,
                key = { index -> books.getOrNull(index)?.id ?: "ot-create-page" }
            ) { page ->
                books.getOrNull(page)?.let { book ->
                        OtherLedgerPage(
                            newEntryId = arrival.id,
                            book = book,
                            entries = viewModel.entriesByBook[book.id].orEmpty(),
                            onEditBook = { editingBook = book },
                            onEditEntry = { editingEntry = it },
                            onAddEntry = { addingToBook = book.id },
                            onDeleteEntry = viewModel::deleteEntry,
                            onDeleteBook = { deletingBook = book }
                        )
                } ?: OtherLedgerCreatePage(onCreate = viewModel::createBook)
                }
        }

        // Only the thin left edge owns this gesture, leaving normal page
        // swipes intact. Pull it right to reveal the large, themed new-page +.
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(28.dp)
                .pointerInput(creatorVisible) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            creatorVisible = creatorVisible || edgeDragDistance > 52f
                            edgeDragDistance = 0f
                        },
                        onDragCancel = { edgeDragDistance = 0f }
                    ) { change, dragAmount ->
                        change.consume()
                        edgeDragDistance = (edgeDragDistance + dragAmount).coerceIn(0f, 180f)
                    }
                }
        )

        val railWidth by animateDpAsState(
            targetValue = if (creatorVisible || edgeDragDistance > 8f) 92.dp else 0.dp,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
            label = "ot_create_rail"
        )
        if (railWidth > 0.dp) {
            Surface(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(railWidth)
                    .height(158.dp),
                shape = RoundedCornerShape(topEnd = LedgerPanelCorner, bottomEnd = LedgerPanelCorner),
                color = MaterialTheme.colorScheme.primaryContainer,
                shadowElevation = 5.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    FloatingActionButton(
                        onClick = {
                            viewModel.createBook()
                            creatorVisible = false
                        },
                        modifier = Modifier.size(68.dp),
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.primary
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = "新建账单",
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }
        }
    }

    val entry = editingEntry
    val newBookId = addingToBook
    if (entry != null || newBookId != null) {
        val editorBookId = entry?.bookId ?: newBookId!!
        OtherEntryEditorSheet(
            initial = entry,
            bookId = editorBookId,
            bookTitle = books.firstOrNull { it.id == editorBookId }?.title ?: "账单",
            onDismiss = {
                editingEntry = null
                addingToBook = null
            },
            onSave = {
                val savedId = viewModel.saveEntry(it)
                if (entry == null) arrival.mark(savedId)
                editingEntry = null
                addingToBook = null
            },
            onDelete = entry?.let {
                {
                    viewModel.deleteEntry(it.id)
                    editingEntry = null
                }
            }
        )
    }

    editingBook?.let { book ->
        EditOtherBookDialog(
            book = book,
            onDismiss = { editingBook = null },
            onSave = { title, note ->
                viewModel.updateBook(book.id, title, note)
                editingBook = null
            }
        )
    }

    deletingBook?.let { book ->
        GlassAlertDialog(
            onDismissRequest = { deletingBook = null },
            // OtherLedgerDestination already owns a full-screen dialog whose
            // content does not fit the system decor. Keep the nested delete
            // dialog in the same coordinate space; otherwise its captured
            // frosted backdrop is offset by the status-bar inset and makes the
            // whole "其他账单" page appear to jump downward.
            properties = DialogProperties(decorFitsSystemWindows = false),
            shape = MaterialTheme.shapes.extraLarge,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            sectionSpacing = 8.dp,
            title = {
                Text(
                    "删除“${book.title}”？",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    "这一页和其中的所有记录都会被删除。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { deletingBook = null },
                    modifier = Modifier.height(40.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text("取消", fontWeight = FontWeight.SemiBold)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteBook(book.id)
                        deletingBook = null
                    },
                    modifier = Modifier.height(40.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("删除", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun OtherLedgerCreatePage(onCreate: () -> Long) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
    ) {
        val upwardOffset = (maxHeight * 0.08f).coerceIn(36.dp, 84.dp)
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = -upwardOffset)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FloatingActionButton(
                onClick = { onCreate() },
                modifier = Modifier.size(78.dp),
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                elevation = androidx.compose.material3.FloatingActionButtonDefaults.elevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 1.dp,
                    focusedElevation = 0.dp,
                    hoveredElevation = 0.dp
                )
            ) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = "新建账单",
                    modifier = Modifier.size(38.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.height(14.dp))
            Text("新建账单", fontWeight = FontWeight.ExtraBold)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OtherLedgerPage(
    newEntryId: Long?,
    book: OtherLedgerBook,
    entries: List<OtherLedgerEntry>,
    onEditBook: () -> Unit,
    onEditEntry: (OtherLedgerEntry) -> Unit,
    onAddEntry: () -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onDeleteBook: () -> Unit
) {
    val expense = entries.filter { it.type == OtherLedgerEntryType.EXPENSE }.sumOf { it.amountCents }
    val income = entries.filter { it.type == OtherLedgerEntryType.INCOME }.sumOf { it.amountCents }

    LedgerActionViewport(
        modifier = Modifier
            .fillMaxSize()
            .combinedClickable(onClick = {}, onLongClick = onDeleteBook),
        action = { LedgerRecordAction(onClick = onAddEntry) }
    ) { viewport, bottomClearance ->
        LazyColumn(
            modifier = viewport.elasticVerticalOverscroll(),
            contentPadding = ledgerPagePadding(top = 4.dp, bottom = bottomClearance + 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item(key = "summary-${book.id}") {
                OtSummaryCard(
                    book = book,
                    expense = expense,
                    income = income,
                    modifier = Modifier.padding(bottom = if (entries.isEmpty()) 0.dp else 4.dp),
                    onEdit = onEditBook
                )
            }
            if (entries.isEmpty()) {
                item(key = "empty-${book.id}") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 76.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Rounded.NoteAlt,
                            contentDescription = null,
                            modifier = Modifier.size(42.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.62f)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text("这页还是空的", fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                items(entries, key = { it.id }) { entry ->
                    OtEntryRow(
                        entry = entry,
                        modifier = Modifier.ledgerRowEntrance(entry.id == newEntryId),
                        onClick = { onEditEntry(entry) },
                        onDelete = { onDeleteEntry(entry.id) }
                    )
                }
            }
        }

    }
}

@Composable
private fun OtSummaryCard(
    book: OtherLedgerBook,
    expense: Long,
    income: Long,
    modifier: Modifier,
    onEdit: () -> Unit
) {
    val shape = RoundedCornerShape(LedgerPanelCorner + 4.dp)
    val colors = MaterialTheme.colorScheme
    LedgerTotalsCard(
        stateKey = book.id,
        expense = expense,
        income = income,
        modifier = modifier
            .softCardShadow(shape, strength = 0.72f)
            .border(1.dp, colors.outlineVariant.copy(alpha = 0.72f), shape),
        containerColor = colors.primaryContainer,
        shape = shape
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    book.title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "修改账本名称和备注")
                }
            }
            if (book.note.isNotBlank()) {
                Text(
                    book.note,
                    modifier = Modifier.padding(bottom = 6.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun OtEntryRow(entry: OtherLedgerEntry, modifier: Modifier = Modifier, onClick: () -> Unit, onDelete: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    SwipeRevealContainer(
        modifier = modifier,
        enabled = true,
        onDelete = onDelete,
        shadowShape = MaterialTheme.shapes.medium
    ) { foregroundModifier, handleModifier ->
        Card(
            modifier = foregroundModifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = onClick),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = colors.surface)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = handleModifier.size(36.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = colors.secondaryContainer.copy(alpha = 0.68f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (entry.type == OtherLedgerEntryType.NOTE) Icons.Rounded.NoteAlt else Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(Modifier.weight(1f).padding(horizontal = 11.dp)) {
                    Text(entry.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (entry.note.isNotBlank()) {
                        Text(
                            entry.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    if (entry.type != OtherLedgerEntryType.NOTE) {
                        val isExpense = entry.type == OtherLedgerEntryType.EXPENSE
                        Text(
                            formatSignedMoney(if (isExpense) -entry.amountCents else entry.amountCents),
                            color = if (isExpense) colors.onSurface else colors.secondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = colors.outline.copy(alpha = 0.62f),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OtherEntryEditorSheet(
    initial: OtherLedgerEntry?,
    bookId: Long,
    bookTitle: String,
    onDismiss: () -> Unit,
    onSave: (OtherLedgerEntry) -> Unit,
    onDelete: (() -> Unit)?
) {
    var type by remember(initial) { mutableStateOf(initial?.type ?: OtherLedgerEntryType.EXPENSE) }
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var amount by remember(initial) {
        mutableStateOf(initial?.takeIf { it.type != OtherLedgerEntryType.NOTE }?.amountCents?.let(::formatMoney).orEmpty())
    }
    var note by remember(initial) { mutableStateOf(initial?.note.orEmpty()) }
    val amountCents = amount.toAmountCents()
    val valid = title.isNotBlank() && (type == OtherLedgerEntryType.NOTE || amountCents > 0)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = LedgerPanelCorner, topEnd = LedgerPanelCorner)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .elasticVerticalOverscroll(maxTravel = 34.dp)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                if (initial == null) "添加到$bookTitle" else "修改这一笔",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OtherLedgerEntryType.entries.forEach { choice ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(LedgerControlShape)
                            .clickable { type = choice },
                        color = if (type == choice) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f)
                        }
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                when (choice) {
                                    OtherLedgerEntryType.EXPENSE -> "支出"
                                    OtherLedgerEntryType.INCOME -> "收入"
                                    OtherLedgerEntryType.NOTE -> "备注"
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
            OutlinedTextField(
                colors = glassDialogFieldColors(),
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(if (type == OtherLedgerEntryType.NOTE) "备注标题" else "项目") },
                singleLine = true,
                shape = LedgerControlShape
            )
            AnimatedVisibility(
                visible = type != OtherLedgerEntryType.NOTE,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                OutlinedTextField(
                    colors = glassDialogFieldColors(),
                    value = amount,
                    onValueChange = { value -> amount = value.filter { it.isDigit() || it == '.' }.take(16) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("金额") },
                    prefix = { Text("￥") },
                    singleLine = true,
                    shape = LedgerControlShape
                )
            }
            OutlinedTextField(
                colors = glassDialogFieldColors(),
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("补充说明（可不填）") },
                minLines = 1,
                maxLines = 2,
                shape = MaterialTheme.shapes.large
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                onDelete?.let {
                    TextButton(onClick = it) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("删除")
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("取消") }
                Button(
                    enabled = valid,
                    onClick = {
                        onSave(
                            OtherLedgerEntry(
                                id = initial?.id ?: 0L,
                                bookId = bookId,
                                title = title.trim(),
                                amountCents = if (type == OtherLedgerEntryType.NOTE) 0 else amountCents,
                                type = type,
                                note = note.trim(),
                                createdAt = initial?.createdAt ?: System.currentTimeMillis()
                            )
                        )
                    }
                ) { Text("保存") }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun EditOtherBookDialog(
    book: OtherLedgerBook,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var title by remember(book.id) { mutableStateOf(book.title) }
    var note by remember(book.id) { mutableStateOf(book.note) }
    val focusManager = LocalFocusManager.current
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("账本名片", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    colors = glassDialogFieldColors(),
                    value = title,
                    onValueChange = { title = it.take(28) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("账本名称") },
                    singleLine = true,
                    shape = LedgerControlShape
                )
                OutlinedTextField(
                    colors = glassDialogFieldColors(),
                    value = note,
                    onValueChange = { note = it.take(120) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("账本备注（可不填）") },
                    minLines = 2,
                    maxLines = 4,
                    shape = MaterialTheme.shapes.large
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isNotEmpty()) {
                        focusManager.clearFocus(force = true)
                        onSave(cleanTitle, note.trim())
                    }
                },
                modifier = Modifier.height(44.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                colors = ButtonDefaults.textButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    contentColor = MaterialTheme.colorScheme.primary,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                ),
                shape = LedgerControlShape
            ) {
                Text("保存", fontWeight = FontWeight.Bold)
            }
        }
    )
}

private fun String.toAmountCents(): Long = runCatching {
    trim().toBigDecimal()
        .setScale(2, RoundingMode.HALF_UP)
        .movePointRight(2)
        .longValueExact()
}.getOrDefault(0L)
