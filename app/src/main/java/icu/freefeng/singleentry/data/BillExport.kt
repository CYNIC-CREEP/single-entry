package icu.freefeng.singleentry.data

import android.content.Context
import java.io.OutputStream
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.concurrent.CancellationException

enum class BillExportFormat(val label: String, val extension: String, internal val mimeType: String) {
    PDF("PDF", "pdf", "application/pdf"),
    EXCEL("Excel", "xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    CSV("CSV", "csv", "text/csv"),
    MARKDOWN("MD", "md", "text/markdown"),
    TEXT("TXT", "txt", "text/plain")
}

enum class BillExportPeriod { MONTH, YEAR, CUSTOM }

enum class PdfStyle(val letter: String, val label: String) {
    CITRUS("A", "橘色月刊"),
    BLUE("B", "靛蓝对账单"),
    NOTEBOOK("C", "松绿手账")
}

data class BillExportOptions(
    val includeTime: Boolean = true,
    val includeTags: Boolean = true,
    val includePlaces: Boolean = true,
    val includeNotes: Boolean = true,
    val includeSummary: Boolean = true,
    val aiAnalysis: Boolean = false
) {
    companion object {
        val Analysis = BillExportOptions(false, false, false, false, false, false)
    }
}

data class BillExportRange(
    val start: LocalDate,
    val end: LocalDate,
    val period: BillExportPeriod = BillExportPeriod.CUSTOM
) {
    val label: String get() = when (period) {
        BillExportPeriod.MONTH -> "${start.year}年${start.monthValue}月"
        BillExportPeriod.YEAR -> "${start.year}年度"
        BillExportPeriod.CUSTOM -> if (start == end) start.toString() else "$start 至 $end"
    }
}

data class BillExportSnapshot(
    val range: BillExportRange,
    val entries: List<LedgerEntry>,
    val expenseCents: Long,
    val incomeCents: Long,
    val expenseCount: Int,
    val incomeCount: Int,
    val noteCount: Int,
    val zone: ZoneId = ZoneId.systemDefault(),
    val options: BillExportOptions = BillExportOptions(),
    val aiText: String? = null,
    val pdfStyle: PdfStyle = PdfStyle.NOTEBOOK
) {
    val transactionCount: Int get() = expenseCount + incomeCount
    val balanceCents: Long get() = incomeCents - expenseCents
    val calendarDays: Long = (ChronoUnit.DAYS.between(range.start, range.end) + 1).coerceAtLeast(0)
    val dailyExpenseCents: Long = if (calendarDays == 0L) 0L else BigDecimal.valueOf(expenseCents)
        .divide(BigDecimal.valueOf(calendarDays), 0, RoundingMode.HALF_UP).longValueExact()
    internal val byDay by lazy { entries.groupBy { dateOf(it) } }
    val activeDays: Int by lazy { byDay.count { (_, rows) -> rows.any { it.type != EntryType.NOTE } } }

    internal fun dateOf(entry: LedgerEntry): LocalDate = Instant.ofEpochMilli(entry.timestamp).atZone(zone).toLocalDate()
    fun fileName(format: BillExportFormat): String = range.label.replace(" 至 ", "至") + "账单." + format.extension

    internal fun fullMonthBudget(preferences: AppPreferences): Long? {
        val month = YearMonth.from(range.start)
        if (range.period != BillExportPeriod.MONTH || range.start != month.atDay(1) || range.end != month.atEndOfMonth()) return null
        return preferences.budgetForMonth(month).expenseBudget.toBudgetCents().takeIf { it > 0 }
    }
}

/** Freeze both dates and rows for the preview. Writers must never query a newer ledger or clock. */
internal fun billExportSnapshot(
    entries: List<LedgerEntry>,
    range: BillExportRange,
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault(),
    options: BillExportOptions = BillExportOptions()
): BillExportSnapshot {
    val effective = range.copy(end = minOf(today, range.end))
    val dates = effective.start..effective.end
    val selected = entries.asSequence()
        .filter { options.includeNotes || it.type != EntryType.NOTE }
        .filter { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() in dates }
        .map { it.forExport(options) }
        .sortedBy { it.timestamp }.toList()
    var expense = 0L
    var income = 0L
    var expenses = 0
    var incomes = 0
    var notes = 0
    for (entry in selected) when (entry.type) {
        EntryType.EXPENSE -> {
            expense += entry.amountCents
            expenses++
        }
        EntryType.INCOME -> {
            income += entry.amountCents
            incomes++
        }
        EntryType.NOTE -> notes++
    }
    return BillExportSnapshot(effective, selected, expense, income, expenses, incomes, notes, zone, options)
}

/** Excluded fields leave the snapshot before the preview, any analysis, and all file writers. */
private fun LedgerEntry.forExport(options: BillExportOptions): LedgerEntry {
    if (options.includeNotes && options.includeTags && options.includePlaces) return this
    return copy(
        note = if (options.includeNotes) note else "",
        category = if (options.includeTags) category else "",
        incomeSource = incomeSource.takeIf { options.includeTags },
        singleLevelCategory = singleLevelCategory.takeIf { options.includeTags },
        multiLevelCategory = multiLevelCategory.takeIf { options.includeTags },
        multiLevelCategories = if (options.includeTags) multiLevelCategories else emptyList(),
        placeId = placeId.takeIf { options.includePlaces },
        placeName = placeName.takeIf { options.includePlaces },
        routeOrigin = routeOrigin.takeIf { options.includePlaces },
        routeDestination = routeDestination.takeIf { options.includePlaces }
    )
}

/** CSV and configurable spreadsheets share the same columns, signed Excel is kept for existing users. */
internal enum class BillColumn(val header: String, val width: Int, val monetary: Boolean = false) {
    DATE("日期", 14), NAME("账单名", 28), INCOME("收入金额", 14, true), EXPENSE("支出金额", 14, true),
    TIME("时间", 10), TAGS("标签", 24), PLACE("地点", 24), NOTE("备注", 32),
    DATE_TIME("日期", 20), TYPE("类型", 10), PROJECT("项目", 28), SIGNED("金额（元）", 14, true)
}

internal class BillExportTable(private val snapshot: BillExportSnapshot, excel: Boolean = false) {
    private val options = snapshot.options
    val entries = if (options.includeNotes || snapshot.noteCount == 0) snapshot.entries
        else snapshot.entries.filterNot { it.type == EntryType.NOTE }
    val columns = if (excel && options.copy(aiAnalysis = false) == BillExportOptions()) {
        listOf(BillColumn.DATE_TIME, BillColumn.TYPE, BillColumn.PROJECT, BillColumn.SIGNED,
            BillColumn.TAGS, BillColumn.PLACE, BillColumn.NOTE)
    } else buildList {
        add(BillColumn.DATE)
        add(BillColumn.NAME)
        add(BillColumn.INCOME)
        add(BillColumn.EXPENSE)
        if (options.includeTime) add(BillColumn.TIME)
        if (options.includeTags) add(BillColumn.TAGS)
        if (options.includePlaces) add(BillColumn.PLACE)
        if (options.includeNotes) add(BillColumn.NOTE)
    }

    fun row(entry: LedgerEntry): List<String> {
        val local = Instant.ofEpochMilli(entry.timestamp).atZone(snapshot.zone)
        val amount = BigDecimal.valueOf(entry.amountCents, 2)
        return columns.map { column ->
            when (column) {
                BillColumn.DATE -> local.toLocalDate().toString()
                BillColumn.TIME -> local.format(exportClock)
                BillColumn.DATE_TIME -> "${local.toLocalDate()} ${local.format(exportClock)}"
                BillColumn.TYPE -> when (entry.type) {
                    EntryType.INCOME -> "收入"
                    EntryType.EXPENSE -> "支出"
                    EntryType.NOTE -> "备注"
                }
                BillColumn.PROJECT, BillColumn.NAME -> if (entry.type == EntryType.NOTE) "每日备注" else entry.title
                BillColumn.INCOME -> if (entry.type == EntryType.INCOME) amount.toPlainString() else ""
                BillColumn.EXPENSE -> if (entry.type == EntryType.EXPENSE) amount.toPlainString() else ""
                BillColumn.SIGNED -> when (entry.type) {
                    EntryType.INCOME -> amount.toPlainString()
                    EntryType.EXPENSE -> amount.negate().toPlainString()
                    EntryType.NOTE -> ""
                }
                BillColumn.TAGS -> if (entry.type == EntryType.NOTE) "" else markerLabelOf(entry).orEmpty()
                BillColumn.PLACE -> entry.exportLocation()
                BillColumn.NOTE -> entry.exportNote()
            }
        }
    }
}

internal val exportClock: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

internal fun LedgerEntry.exportLocation(): String {
    val route = listOfNotNull(routeOrigin, routeDestination).filter(String::isNotBlank).joinToString(" → ")
    return listOfNotNull(placeName, route).filter(String::isNotBlank).distinct().joinToString(" · ")
}

internal fun LedgerEntry.exportNote(): String = if (type != EntryType.NOTE) note else
    listOf(title, note).filter(String::isNotBlank).distinct().joinToString("\n")

internal fun writeBillExport(
    context: Context,
    snapshot: BillExportSnapshot,
    format: BillExportFormat,
    preferences: AppPreferences
): ExportedDocument {
    require(snapshot.transactionCount > 0 && snapshot.calendarDays > 0) { "所选范围没有可以导出的收支账目" }
    val fileName = snapshot.fileName(format)
    fun write(output: OutputStream) {
        when (format) {
            BillExportFormat.PDF -> PdfReportGenerator.writeReport(context, snapshot, preferences, output)
            BillExportFormat.EXCEL -> output.write(ExcelBillManager.buildWorkbook(snapshot))
            BillExportFormat.CSV -> CsvBillManager.write(snapshot, output)
            BillExportFormat.MARKDOWN -> output.write(MarkdownBillManager.buildContent(snapshot).toByteArray())
            BillExportFormat.TEXT -> output.write(TextBillManager.buildContent(snapshot).toByteArray())
        }
    }
    val staged = try {
        pruneBillCopies(context.cacheDir)
        stageBill(context.cacheDir, fileName, writer = ::write)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        error("未能生成完整的账单文件，请检查剩余空间后重试。")
    }
    var ready = false
    try {
        val reader = try {
            context.verifiedBillUri(staged)
        } catch (_: Exception) {
            error("无法核验账单只读副本，尚未写入下载目录，请重新导出。")
        }
        val document = try {
            publishBill(context, staged, reader, format)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: BillPublicationFailure) {
            throw failure
        } catch (_: SecurityException) {
            error("无法写入下载目录，请检查文件访问权限。")
        } catch (_: Exception) {
            error("账单未能完整保存到下载目录，请检查剩余空间后重试。")
        }
        ready = true
        return document
    } finally {
        if (!ready) staged.discard()
    }
}
