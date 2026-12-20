package icu.freefeng.singleentry.data

import java.text.BreakIterator
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val pdfClock = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

/** The renderer consumes these exact lines. Row measurement must never re-wrap their text. */
internal enum class PdfLineKind(val height: Int) { ITEM(22), PLACE(16), NOTE(16), DAY_NOTE(18) }

internal data class PdfLine(
    val kind: PdfLineKind,
    val title: String,
    val tag: String = "",
    val time: String = "",
    val cents: Long? = null
)

internal enum class PdfField { TITLE, TAG, PLACE, NOTE }

/** The width callback returns a UTF-16 count, just like Paint.breakText on Android. */
internal fun pdfWrap(value: String, fit: (String, Int) -> Int): List<String> = buildList {
    for (line in value.replace("\r\n", "\n").replace('\r', '\n').split('\n')) {
        if (line.isEmpty()) {
            add("")
            continue
        }
        var start = 0
        var boundaries: BreakIterator? = null
        while (start < line.length) {
            var end = start + fit(line, start).coerceIn(0, line.length - start)
            if (end < line.length) {
                val chars = boundaries ?: BreakIterator.getCharacterInstance(Locale.CHINA).also {
                    it.setText(line)
                    boundaries = it
                }
                if (!chars.isBoundary(end)) end = chars.preceding(end)
                if (end <= start) end = chars.following(start)
            }
            add(line.substring(start, end))
            start = end
        }
    }
}

internal fun pdfEntryLines(
    entry: LedgerEntry, options: BillExportOptions, zone: ZoneId,
    wrap: (String, PdfField) -> List<String>
): List<PdfLine> = buildList {
    if (entry.type == EntryType.NOTE) {
        if (options.includeNotes) {
            val content = listOf(entry.title, entry.note).map(String::trim).filter(String::isNotEmpty)
                .distinct().joinToString("\n")
            if (content.isNotEmpty()) wrap(content, PdfField.NOTE).forEach {
                add(PdfLine(PdfLineKind.DAY_NOTE, it))
            }
        }
        return@buildList
    }
    val names = wrap(entry.title.trim(), PdfField.TITLE)
    val tags = if (!options.includeTags) emptyList() else {
        val label = when (entry.type) {
            EntryType.INCOME -> incomeSourceOf(entry.incomeSource)?.label ?: "收入"
            else -> entry.withMultiExpenseTags().multiLevelCategories.joinToString("、") { categoryOf(it).label }
        }
        wrap(label, PdfField.TAG)
    }
    val amount = if (entry.type == EntryType.INCOME) entry.amountCents else -entry.amountCents
    val clock = if (options.includeTime) pdfClock.format(Instant.ofEpochMilli(entry.timestamp).atZone(zone)) else ""
    repeat(maxOf(names.size, tags.size, 1)) { index ->
        add(PdfLine(PdfLineKind.ITEM, names.getOrNull(index).orEmpty(), tags.getOrNull(index).orEmpty(),
            time = if (index == 0) clock else "", cents = amount.takeIf { index == 0 }))
    }
    if (options.includePlaces) {
        val place = entry.placeName?.trim()?.takeIf { it.isNotEmpty() && it != entry.title.trim() }
        val route = listOfNotNull(entry.routeOrigin, entry.routeDestination).map(String::trim)
            .filter(String::isNotEmpty).joinToString(" → ")
        val context = listOfNotNull(place, route.takeIf(String::isNotEmpty)).joinToString(" · ")
        if (context.isNotEmpty()) wrap(context, PdfField.PLACE).forEach { add(PdfLine(PdfLineKind.PLACE, it)) }
    }
    if (options.includeNotes && entry.note.isNotBlank()) {
        wrap(entry.note.trim(), PdfField.NOTE).forEach { add(PdfLine(PdfLineKind.NOTE, it)) }
    }
}

internal const val PDF_SUMMARY_LINE = 14

internal data class PdfDaySlice(
    val lines: List<PdfLine>, val continuation: Boolean, val summaryLines: Int
) {
    private val contentHeight = lines.sumOf { it.kind.height }
    // Every transaction already contains two identical half-line margins. Extra day padding
    // would put a larger gap above the first amount than above a following note band.
    val height = maxOf(contentHeight, summaryLines * PDF_SUMMARY_LINE, if (continuation) 28 else 18)
    val inset = (height - contentHeight) / 2f
}

/** Keep a normal day intact. Split oversized days between bills, and only split an individual
 * bill when it exceeds a whole page. Reserve room for totals before the final slice is placed. */
internal fun pdfDaySlices(
    entries: List<List<PdfLine>>, summaryLines: Int, pageHeight: Int
): List<PdfDaySlice> {
    require(pageHeight >= maxOf(28, summaryLines * PDF_SUMMARY_LINE))
    val pages = mutableListOf<PdfDaySlice>()
    var lines = mutableListOf<PdfLine>()
    var used = 0
    fun finish(summary: Int) {
        if (lines.isNotEmpty()) pages += PdfDaySlice(lines, pages.isNotEmpty(), summary)
        lines = mutableListOf()
        used = 0
    }
    for ((index, entry) in entries.withIndex()) {
        val height = entry.sumOf { it.kind.height }
        // Avoid stranding the final payment or daily note on a page by itself.
        val pair = if (index == entries.lastIndex - 1) height + entries.last().sumOf { it.kind.height } else height
        val needed = if (pair <= pageHeight) pair else height
        if (used + needed > pageHeight) finish(0)
        for (line in entry) {
            if (used + line.kind.height > pageHeight) finish(0)
            lines += line
            used += line.kind.height
        }
    }
    finish(summaryLines)
    return pages
}

/** Align the actual painted glyphs, including amounts whose fonts have asymmetric ascenders. */
internal fun pdfBaseline(center: Float, inkTop: Int, inkBottom: Int): Float = center - (inkTop + inkBottom) / 2f

/** Keep figures and closing punctuation together without changing the fixed ledger row layout. */
internal fun pdfAnalysisLines(text: String, fit: (String, Int) -> Int): List<String> {
    val breaks = BreakIterator.getLineInstance(Locale.CHINA).apply { setText(text) }
    return pdfWrap(text) { line, start ->
        val count = fit(line, start).coerceIn(0, line.length - start)
        val remaining = line.length - start - count
        if (remaining == 0) return@pdfWrap count
        // If only a few characters would spill, leave a phrase for the final line.
        val target = if (remaining < count / 4) count - count / 4 else count
        val end = breaks.preceding(start + target + 1)
        if (end > start) end - start else count
    }
}

internal fun pdfAnalysisText(snapshot: BillExportSnapshot): String {
    val options = snapshot.options
    if (!options.includeSummary || !options.aiAnalysis) return ""
    return snapshot.aiText?.replace("**", "")?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
}

internal fun pdfHabitSummary(snapshot: BillExportSnapshot): String? {
    if (!snapshot.options.includeSummary || !snapshot.options.includeTags) return null
    val expenses = snapshot.entries.filter { it.type == EntryType.EXPENSE && it.amountCents > 0L }
    val shopping = expenses.filter { it.withMultiExpenseTags().isMultiLevelShoppingExpense() }
        .mapTo(mutableSetOf(), snapshot::dateOf).size
    val meals = expenses.count { it.amountCents > 7_000 && it.withMultiExpenseTags().isMultiLevelDiningExpense() }
    return listOfNotNull(
        "有购物支出的日子共 ${shopping} 天".takeIf { shopping > 0 },
        "大餐 ${meals} 次（单笔餐饮超过 70 元）".takeIf { meals > 0 }
    ).joinToString("，").takeIf(String::isNotEmpty)
}
