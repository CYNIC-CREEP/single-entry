package icu.freefeng.singleentry.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import icu.freefeng.singleentry.ui.formatSignedMoney
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max

object PdfReportGenerator {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f
    private const val CONTENT_RIGHT = PAGE_WIDTH - MARGIN
    private val navy = Color.rgb(31, 48, 71)
    private val warm = Color.rgb(250, 247, 240)
    private val ink = Color.rgb(43, 47, 52)
    private val muted = Color.rgb(106, 111, 118)
    private val line = Color.rgb(224, 218, 207)
    private val green = Color.rgb(50, 137, 98)
    private val red = Color.rgb(193, 76, 67)
    private val blue = Color.rgb(57, 104, 164)
    private val softBlue = Color.rgb(238, 241, 245)
    private val softGold = Color.rgb(248, 238, 211)

    private data class DailyEntries(val key: String, val entries: List<LedgerEntry>) {
        val expense: Long = entries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents }
        val income: Long = entries.filter { it.type == EntryType.INCOME }.sumOf { it.amountCents }
        val balance: Long = income - expense
    }

    private data class ReportInsights(
        val restaurantBrandCounts: List<Pair<String, Int>>,
        val canteenCount: Int,
        val shoppingDays: Int,
        val feastEntries: List<LedgerEntry>,
        val teaBrandCounts: List<Pair<String, Int>>,
        val activeExpenseDays: Int,
        val highestExpenseDay: DailyEntries?,
        val highestIncomeDay: DailyEntries?,
        val topExpenseCategory: Pair<String, Long>?,
        val topIncomeSource: Pair<String, Long>?
    ) {
        val feastCount: Int get() = feastEntries.size
    }

    private val teaBrandAliases = linkedMapOf(
        "蜜雪冰城" to listOf("蜜雪冰城", "蜜雪"),
        "幸运咖" to listOf("幸运咖"),
        "古茗" to listOf("古茗"),
        "霸王茶姬" to listOf("霸王茶姬"),
        "喜茶" to listOf("喜茶"),
        "奈雪的茶" to listOf("奈雪"),
        "茶百道" to listOf("茶百道"),
        "沪上阿姨" to listOf("沪上阿姨"),
        "书亦烧仙草" to listOf("书亦"),
        "一点点" to listOf("一点点"),
        "CoCo" to listOf("coco", "都可"),
        "益禾堂" to listOf("益禾堂"),
        "甜啦啦" to listOf("甜啦啦"),
        "瑞幸" to listOf("瑞幸"),
        "星巴克" to listOf("星巴克"),
        "库迪" to listOf("库迪"),
        "茉莉奶白" to listOf("茉莉奶白"),
        "柠季" to listOf("柠季"),
        "林里" to listOf("林里", "linlee"),
        "卡旺卡" to listOf("卡旺卡"),
        "茉酸奶" to listOf("茉酸奶"),
        "蓝房子" to listOf("蓝房子")
    )

    fun writeReport(
        context: Context,
        entries: List<LedgerEntry>,
        preferences: AppPreferences,
        period: String
    ): ExportedDocument {
        val annual = period.matches(Regex("\\d{4}"))
        val reportEntries = entries.filter {
            if (annual) monthKey(it.timestamp).startsWith(period) else monthKey(it.timestamp) == period
        }.sortedBy { it.timestamp }
        if (reportEntries.isEmpty()) error(if (annual) "这个年度没有可以导出的账目" else "这个月没有可以导出的账目")

        val groups = reportEntries.groupBy(::dayKey).toSortedMap().map { (key, values) ->
            DailyEntries(key, values.sortedBy { it.timestamp })
        }
        val insights = buildInsights(reportEntries, groups)
        val document = PdfDocument()
        try {
            var pageNumber = 1
            var page = startPage(document, pageNumber)
            drawCover(page.canvas, period, annual, reportEntries, preferences, insights)
            drawFooter(page.canvas, pageNumber)
            document.finishPage(page)

            pageNumber++
            page = startPage(document, pageNumber)
            var canvas = page.canvas
            var y = drawDetailPageTitle(canvas, periodLabel(period), firstPage = true)
            y = drawDailyTableHeader(canvas, y)
            var pageRowStart = y
            groups.forEach { day ->
                var remaining = day.entries.filter { it.type != EntryType.NOTE } +
                    day.entries.filter { it.type == EntryType.NOTE }
                var continuation = false
                if (y + dailyRowHeight(remaining) > PAGE_HEIGHT - 76f && y > pageRowStart) {
                    drawFooter(canvas, pageNumber)
                    document.finishPage(page)
                    pageNumber++
                    page = startPage(document, pageNumber)
                    canvas = page.canvas
                    y = drawDetailPageTitle(canvas, periodLabel(period), firstPage = false)
                    y = drawDailyTableHeader(canvas, y)
                    pageRowStart = y
                }
                while (remaining.isNotEmpty()) {
                    val available = PAGE_HEIGHT - 76f - y
                    val chunk = takeEntriesForHeight(remaining, available)
                    val finalChunk = chunk.size == remaining.size
                    val rowHeight = dailyRowHeight(chunk)
                    y = drawDailyRow(canvas, day, chunk, continuation, finalChunk, y, rowHeight)
                    remaining = remaining.drop(chunk.size)
                    continuation = true
                    if (remaining.isNotEmpty()) {
                        drawFooter(canvas, pageNumber)
                        document.finishPage(page)
                        pageNumber++
                        page = startPage(document, pageNumber)
                        canvas = page.canvas
                        y = drawDetailPageTitle(canvas, periodLabel(period), firstPage = false)
                        y = drawDailyTableHeader(canvas, y)
                        pageRowStart = y
                    }
                }
            }
            drawFooter(canvas, pageNumber)
            document.finishPage(page)

            pageNumber++
            page = startPage(document, pageNumber)
            drawFinalSummary(page.canvas, period, annual, reportEntries, groups, insights, preferences)
            drawFooter(page.canvas, pageNumber)
            document.finishPage(page)

            val fileName = if (annual) "${period}年度账单.pdf" else "${periodLabel(period)}账单.pdf"
            return writeToDownloads(context, fileName) { output -> document.writeTo(output) }
        } finally {
            document.close()
        }
    }

    private fun startPage(document: PdfDocument, pageNumber: Int): PdfDocument.Page {
        val page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        drawPageBackground(page.canvas)
        return page
    }

    private fun drawCover(
        canvas: Canvas,
        period: String,
        annual: Boolean,
        entries: List<LedgerEntry>,
        preferences: AppPreferences,
        insights: ReportInsights
    ) {
        val expense = entries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents }
        val income = entries.filter { it.type == EntryType.INCOME }.sumOf { it.amountCents }
        val balance = income - expense
        val scopeName = if (annual) "本年度" else "本月"
        text(canvas, "single entry", MARGIN, 44f, 12f, muted, letterSpacing = 0.12f)
        text(canvas, "${periodLabel(period)}账单", MARGIN, 78f, 28f, navy, bold = true)
        text(canvas, "把每一笔认真生活，都收进这本小账本。", MARGIN, 101f, 10f, muted)

        roundRect(canvas, MARGIN, 120f, CONTENT_RIGHT, 208f, 14f, Color.WHITE)
        summaryFigure(canvas, "收入", income, MARGIN + 22f, 149f, green)
        summaryFigure(canvas, "支出", expense, MARGIN + 185f, 149f, red)
        summaryFigure(canvas, "结余", balance, MARGIN + 348f, 149f, blue, signed = true)

        val budgetCents = if (annual) 0L else (preferences.budgetForMonth(period).expenseBudget * 100).toLong()
        val observation = when {
            budgetCents > 0 && expense > budgetCents -> "$scopeName 支出超出预算 ${money(expense - budgetCents)} 元，可以优先检查非必要消费。"
            budgetCents > 0 && expense < budgetCents * 6 / 10 -> "$scopeName 支出低于预算很多，消费节奏比较克制。"
            income > expense -> "$scopeName 收入覆盖了全部支出，并留下 ${money(balance)} 元结余。"
            else -> "$scopeName 支出高于收入 ${money(expense - income)} 元，明细与分类可以帮助找到调整空间。"
        }
        roundRect(canvas, MARGIN, 224f, CONTENT_RIGHT, 268f, 12f, softBlue)
        text(canvas, "$scopeName 观察", MARGIN + 16f, 250f, 11f, navy, bold = true)
        drawWrappedText(canvas, observation, MARGIN + 94f, 249f, CONTENT_RIGHT - 16f, 9.5f, muted, 15f)

        val categories = expenseCategoryTotals(entries).take(5)
        var y = 294f
        text(canvas, "支出去向", MARGIN, y, 12f, navy, bold = true)
        y += 12f
        val maximum = categories.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
        categories.forEach { (category, cents) ->
            y += 22f
            text(canvas, category, MARGIN, y, 9f, ink)
            roundRect(canvas, MARGIN + 74f, y - 8f, CONTENT_RIGHT - 58f, y, 4f, Color.rgb(233, 228, 219))
            val width = CONTENT_RIGHT - MARGIN - 132f
            val barRight = MARGIN + 74f + width * cents / maximum.toFloat()
            roundRect(canvas, MARGIN + 74f, y - 8f, barRight, y, 4f, navy)
            text(canvas, "¥${money(cents)}", CONTENT_RIGHT, y, 8.5f, muted, alignRight = true)
        }

        val analysisTop = max(452f, y + 28f)
        text(canvas, "账本分析", MARGIN, analysisTop, 12f, navy, bold = true)
        val lines = listOfNotNull(
            restaurantSummary(insights, limit = 6),
            "有购物支出的日期 ${insights.shoppingDays} 天",
            feastSummary(insights, limit = 4),
            teaSummary(insights, limit = 6),
            highestDaySummary(insights)
        )
        val textWidth = CONTENT_RIGHT - MARGIN - 54f
        val totalLineCount = lines.sumOf { wrappedLineCount(it, 9.2f, textWidth) }
        val analysisBottom = minOf(PAGE_HEIGHT - 48f, analysisTop + 36f + totalLineCount * 15f + lines.size * 7f)
        roundRect(canvas, MARGIN, analysisTop + 13f, CONTENT_RIGHT, analysisBottom, 12f, Color.WHITE)
        var lineY = analysisTop + 39f
        lines.forEachIndexed { index, value ->
            circle(canvas, MARGIN + 18f, lineY - 3f, 3.2f, if (index == 3) red else blue)
            lineY = drawWrappedText(canvas, value, MARGIN + 31f, lineY, CONTENT_RIGHT - 16f, 9.2f, ink, 15f) + 7f
        }
    }

    private fun drawDetailPageTitle(canvas: Canvas, periodLabel: String, firstPage: Boolean): Float {
        if (firstPage) {
            text(canvas, "$periodLabel · 每日账单", MARGIN, 52f, 18f, navy, bold = true)
            return 76f
        }
        return 32f
    }

    private fun drawDailyTableHeader(canvas: Canvas, top: Float): Float {
        val x = tableColumns()
        roundRect(canvas, MARGIN, top, CONTENT_RIGHT, top + 30f, 7f, navy)
        drawCellText(canvas, "日期", x[0], x[1], top + 19f, 9f, Color.WHITE, true)
        drawCellText(canvas, "当日账单", x[1], x[2], top + 19f, 9f, Color.WHITE, true)
        drawCellText(canvas, "标签", x[2], x[3], top + 19f, 9f, Color.WHITE, true)
        drawCellText(canvas, "金额", x[3], x[4], top + 19f, 9f, Color.WHITE, true)
        drawCellText(canvas, "当日收支", x[4], x[5], top + 19f, 9f, Color.WHITE, true)
        return top + 30f
    }

    private fun dailyRowHeight(entries: List<LedgerEntry>): Float {
        val entryHeight = entries.sumOf { entry ->
            when (entry.type) {
                EntryType.NOTE -> dayNoteText(entry).takeIf(String::isNotBlank)?.let { note ->
                    14 + (noteLineCount("日备注：$note") - 1).coerceAtLeast(0) * 11
                } ?: 0
                else -> 17 + if (entry.note.isNotBlank()) {
                    13 + (noteLineCount("（${entry.note.trim()}）") - 1).coerceAtLeast(0) * 11
                } else {
                    0
                }
            }
        }
        return max(58f, 18f + entryHeight)
    }

    private fun noteLineCount(value: String): Int {
        val x = tableColumns()
        return wrappedLineCount(value, 7.1f, (x[2] - x[1] - 8f).coerceAtLeast(10f))
    }

    private fun dayNoteText(entry: LedgerEntry): String = listOf(entry.title, entry.note)
        .map(String::trim)
        .filter(String::isNotBlank)
        .distinct()
        .joinToString(" · ")

    private fun takeEntriesForHeight(entries: List<LedgerEntry>, available: Float): List<LedgerEntry> {
        val chunk = mutableListOf<LedgerEntry>()
        for (entry in entries) {
            val candidate = chunk + entry
            if (chunk.isNotEmpty() && dailyRowHeight(candidate) > available) break
            chunk += entry
        }
        return chunk.ifEmpty { listOf(entries.first()) }
    }

    private fun drawDailyRow(
        canvas: Canvas,
        day: DailyEntries,
        entries: List<LedgerEntry>,
        continuation: Boolean,
        showSummary: Boolean,
        top: Float,
        height: Float
    ): Float {
        val bottom = top + height
        val x = tableColumns()
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = line; strokeWidth = .75f }
        canvas.drawLine(MARGIN, bottom, CONTENT_RIGHT, bottom, borderPaint)
        for (index in 1 until x.lastIndex) canvas.drawLine(x[index], top, x[index], bottom, borderPaint)

        val centerBaseline = top + height / 2f + 3f
        drawCellText(canvas, if (continuation) "续" else dayLabel(day.key), x[0], x[1], centerBaseline, 8.6f, ink, true)
        var baseline = top + 16f
        entries.filter { it.type != EntryType.NOTE }.forEach { entry ->
            // The detail table deliberately shows one name only. A selected place (and its aliases)
            // is used for classification, but is not appended to the visible bill title.
            drawCellText(canvas, entry.title, x[1], x[2], baseline, 8.1f, ink, true)
            drawCellText(canvas, entryTag(entry), x[2], x[3], baseline, 7.7f, muted)
            val amount = when (entry.type) {
                EntryType.EXPENSE -> formatSignedMoney(-entry.amountCents)
                EntryType.INCOME -> formatSignedMoney(entry.amountCents)
                EntryType.NOTE -> "—"
            }
            drawCellText(
                canvas, amount, x[3], x[4], baseline, 8f,
                when (entry.type) { EntryType.EXPENSE -> red; EntryType.INCOME -> green; EntryType.NOTE -> muted },
                entry.type != EntryType.NOTE
            )
            if (entry.note.isNotBlank()) {
                baseline += 13f
                baseline = drawWrappedText(
                    canvas = canvas,
                    value = "（${entry.note.trim()}）",
                    x = x[1] + 4f,
                    y = baseline,
                    right = x[2] - 4f,
                    size = 7.1f,
                    color = muted,
                    lineHeight = 11f
                )
            }
            baseline += 17f
        }
        entries.filter { it.type == EntryType.NOTE }.forEach { entry ->
            val dayNote = dayNoteText(entry)
            if (dayNote.isNotBlank()) {
                baseline = drawWrappedText(
                    canvas = canvas,
                    value = "日备注：$dayNote",
                    x = x[1] + 4f,
                    y = baseline,
                    right = x[2] - 4f,
                    size = 7.1f,
                    color = muted,
                    lineHeight = 11f
                )
                baseline += 14f
            }
        }
        if (showSummary) {
            val summaryLines = listOf(
                "收入 ${money(day.income)}",
                "支出 ${money(day.expense)}",
                "结余 ${formatSignedMoney(day.balance)}"
            )
            val start = centerBaseline - 15f
            summaryLines.forEachIndexed { index, value ->
                drawCellText(canvas, value, x[4], x[5], start + index * 13f, 7.2f, if (index == 2) blue else muted, index == 2)
            }
        }
        return bottom
    }

    private fun drawFinalSummary(
        canvas: Canvas,
        period: String,
        annual: Boolean,
        entries: List<LedgerEntry>,
        groups: List<DailyEntries>,
        insights: ReportInsights,
        preferences: AppPreferences
    ) {
        val expense = entries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountCents }
        val income = entries.filter { it.type == EntryType.INCOME }.sumOf { it.amountCents }
        val balance = income - expense
        val calendarDays = daysInPeriod(period, annual)
        text(canvas, "${periodLabel(period)}分析与总结", MARGIN, 62f, 24f, navy, bold = true)
        text(canvas, "把流水还原成可以读懂的生活节奏。", MARGIN, 84f, 9.5f, muted)

        val cardWidth = (CONTENT_RIGHT - MARGIN - 12f) / 2f
        metricCard(canvas, MARGIN, 108f, MARGIN + cardWidth, 177f, "日均支出", expense / calendarDays.coerceAtLeast(1), red)
        metricCard(canvas, MARGIN + cardWidth + 12f, 108f, CONTENT_RIGHT, 177f, "记账天数", groups.size.toLong(), blue, moneyValue = false, suffix = "天")
        metricCard(canvas, MARGIN, 189f, MARGIN + cardWidth, 258f, "有消费的日期", insights.activeExpenseDays.toLong(), navy, moneyValue = false, suffix = "天")
        metricCard(canvas, MARGIN + cardWidth + 12f, 189f, CONTENT_RIGHT, 258f, "期末结余", balance, if (balance >= 0) green else red, signed = true)

        var y = 294f
        text(canvas, "支出分析", MARGIN, y, 13f, navy, bold = true)
        y += 23f
        val expenseLines = buildList {
            add("本期共支出 ¥${money(expense)}，平均每天 ¥${money(expense / calendarDays.coerceAtLeast(1))}。")
            insights.topExpenseCategory?.let { add("支出最多的是${it.first}，合计 ¥${money(it.second)}。") }
            insights.highestExpenseDay?.let { add("${dayLabel(it.key)}支出最多，消费了 ${money(it.expense)} 元。") }
            add("购物日 ${insights.shoppingDays} 天，大餐 ${insights.feastCount} 次。")
            teaSummary(insights, limit = 6)?.let { add("$it。") }
        }
        expenseLines.forEach { value -> y = drawBulletParagraph(canvas, value, y, red) }

        y += 8f
        text(canvas, "收入分析", MARGIN, y, 13f, navy, bold = true)
        y += 23f
        val incomeLines = buildList {
            add("本期共收入 ¥${money(income)}，收入与支出的差额为 ${formatSignedMoney(balance)}。")
            insights.topIncomeSource?.let { add("主要收入来源是${it.first}，合计 ¥${money(it.second)}。") }
            insights.highestIncomeDay?.let { add("${dayLabel(it.key)}收入最多，收入了 ${money(it.income)} 元。") }
            if (income == 0L) add("本期没有记录收入，结余变化全部来自支出。")
        }
        incomeLines.forEach { value -> y = drawBulletParagraph(canvas, value, y, green) }

        y += 10f
        val budgetCents = if (annual) 0L else (preferences.budgetForMonth(period).expenseBudget * 100).toLong()
        val conclusion = when {
            balance >= 0 && budgetCents > 0 && expense <= budgetCents -> "本期收支保持正结余，支出也在预算以内。可以继续维持当前节奏，并为结余设置更明确的储蓄用途。"
            balance >= 0 -> "本期收入覆盖支出，整体现金流健康。建议保留固定比例结余，避免下个周期被偶发大额消费抵消。"
            budgetCents > 0 && expense > budgetCents -> "本期既出现负结余，也超过预算。可以先查看支出最多的分类和最高支出日，从可延后的消费开始调整。"
            else -> "本期支出高于收入。明细已经指出主要支出去向，下一周期可以优先控制高频小额消费和非必要的大额消费。"
        }
        val conclusionLines = wrappedLineCount(conclusion, 10f, CONTENT_RIGHT - MARGIN - 32f)
        val conclusionBottom = minOf(y + 62f + (conclusionLines - 1).coerceAtLeast(0) * 17f, PAGE_HEIGHT - 58f)
        roundRect(canvas, MARGIN, y, CONTENT_RIGHT, conclusionBottom, 13f, softBlue)
        text(canvas, "本期总结", MARGIN + 16f, y + 25f, 12f, navy, bold = true)
        drawWrappedText(canvas, conclusion, MARGIN + 16f, y + 48f, CONTENT_RIGHT - 16f, 10f, ink, 17f)
    }

    private fun buildInsights(entries: List<LedgerEntry>, groups: List<DailyEntries>): ReportInsights {
        val expenses = entries.filter { it.type == EntryType.EXPENSE }
        fun contains(entry: LedgerEntry, word: String): Boolean = searchableText(entry).contains(word, ignoreCase = true)
        val shoppingDays = expenses.filter(::isShoppingExpense).map(::dayKey).distinct().size
        val feastEntries = expenses.filter { isDiningExpense(it) && it.amountCents > 7_000L }
        val teaEntries = expenses.filter(::isTeaDrinkExpense)
        val teaBrandCounts = teaEntries.mapNotNull(::teaBrandOf).groupingBy { it }.eachCount().toList()
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
        val restaurantBrandCounts = expenses.filter(::isDiningExpense).mapNotNull(::restaurantBrandOf)
            .groupingBy { it }.eachCount().toList()
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
        val expenseByDay = groups.filter { it.expense > 0 }
        val incomeByDay = groups.filter { it.income > 0 }
        val topCategory = expenseCategoryTotals(entries).firstOrNull()
        val topIncome = entries.filter { it.type == EntryType.INCOME }
            .groupBy { incomeSourceOf(it.incomeSource)?.label ?: "其他收入" }
            .mapValues { (_, values) -> values.sumOf { it.amountCents } }
            .toList().sortedByDescending { it.second }.firstOrNull()
        return ReportInsights(
            restaurantBrandCounts = restaurantBrandCounts,
            canteenCount = expenses.count { contains(it, "食堂") },
            shoppingDays = shoppingDays,
            feastEntries = feastEntries,
            teaBrandCounts = teaBrandCounts,
            activeExpenseDays = expenseByDay.size,
            highestExpenseDay = expenseByDay.maxByOrNull { it.expense },
            highestIncomeDay = incomeByDay.maxByOrNull { it.income },
            topExpenseCategory = topCategory,
            topIncomeSource = topIncome
        )
    }

    private fun feastSummary(insights: ReportInsights, limit: Int = Int.MAX_VALUE): String {
        if (insights.feastEntries.isEmpty()) return "大餐 0 次"
        val shown = insights.feastEntries.take(limit)
        val details = shown.joinToString("；") { entry ->
            "${dayLabel(dayKey(entry))}吃了${shortenForSummary(displayEntryName(entry), 18)}，花了 ${money(entry.amountCents)} 元"
        }
        val remaining = insights.feastCount - shown.size
        return "大餐 ${insights.feastCount} 次：$details" +
            if (remaining > 0) "；其余 $remaining 次见明细" else ""
    }

    private fun restaurantSummary(insights: ReportInsights, limit: Int = Int.MAX_VALUE): String {
        val shown = insights.restaurantBrandCounts.take(limit)
        val restaurants = shown.joinToString("、") { (brand, count) -> "${shortenForSummary(brand, 10)} $count 次" }
        val remaining = insights.restaurantBrandCounts.size - shown.size
        return buildString {
            append("餐厅")
            if (restaurants.isNotBlank()) append("：").append(restaurants) else append(" 0 次")
            if (remaining > 0) append("等 ").append(insights.restaurantBrandCounts.size).append(" 家")
            if (insights.canteenCount > 0) append(" · 食堂 ").append(insights.canteenCount).append(" 次")
        }
    }

    private fun teaSummary(insights: ReportInsights, limit: Int = Int.MAX_VALUE): String? {
        if (insights.teaBrandCounts.isEmpty()) return null
        val shown = insights.teaBrandCounts.take(limit)
        val brands = shown.joinToString("、") { (brand, count) -> "${shortenForSummary(brand, 10)} $count 次" }
        val remaining = insights.teaBrandCounts.size - shown.size
        return "茶饮店：$brands" + if (remaining > 0) "等 ${insights.teaBrandCounts.size} 家" else ""
    }

    private fun highestDaySummary(insights: ReportInsights): String {
        val expense = insights.highestExpenseDay?.let { "${dayLabel(it.key)}支出最多，消费了 ${money(it.expense)} 元" }
        val income = insights.highestIncomeDay?.let { "${dayLabel(it.key)}收入最多，收入了 ${money(it.income)} 元" }
        return listOfNotNull(expense, income).joinToString("；").ifBlank { "本期暂无收支高峰" }
    }

    private fun displayEntryName(entry: LedgerEntry): String = entry.title.trim()
        .takeIf { it.isNotBlank() }
        ?: entry.placeName.orEmpty().trim()

    private fun shortenForSummary(value: String, maxLength: Int): String = value.trim().let {
        if (it.length <= maxLength) it else it.take(maxLength - 1) + "…"
    }

    private fun isTeaDrinkExpense(entry: LedgerEntry): Boolean {
        val searchable = searchableText(entry)
        val labels = entryCategoryLabels(entry)
        return labels.any { it.contains("奶茶") || it.contains("果茶") || it.contains("柠檬茶") } ||
            searchable.contains("奶茶") || searchable.contains("果茶") || searchable.contains("柠檬茶") ||
            teaBrandAliases.values.flatten().any { searchable.contains(it, ignoreCase = true) }
    }

    private fun teaBrandOf(entry: LedgerEntry): String? {
        val searchable = searchableText(entry)
        teaBrandAliases.forEach { (brand, aliases) ->
            if (aliases.any { searchable.contains(it, ignoreCase = true) }) return brand
        }
        catalogPlaceName(searchable, PlaceKind.TEA_DRINK, excludeGenericTeaNames = true)?.let { return it }

        val placeName = entry.placeName.orEmpty().trim()
        if (placeName.isBlank() || isGenericTeaName(placeName)) return null
        return when (catalogPlaceKind(placeName)) {
            PlaceKind.TEA_DRINK -> canonicalPlaceName(placeName, PlaceKind.TEA_DRINK)
            PlaceKind.RESTAURANT, PlaceKind.SUPERMARKET, PlaceKind.BAKERY -> null
            PlaceKind.OTHER, null -> placeName.takeIf { isTeaDrinkExpense(entry) }
        }
    }

    private fun restaurantBrandOf(entry: LedgerEntry): String? {
        val placeName = entry.placeName.orEmpty().trim()
        if (placeName.isNotBlank()) {
            if (placeName.contains("食堂")) return null
            if (looksLikeNonRestaurant(placeName)) return null
            return when (catalogPlaceKind(placeName)) {
                PlaceKind.RESTAURANT -> canonicalPlaceName(placeName, PlaceKind.RESTAURANT)
                PlaceKind.TEA_DRINK, PlaceKind.SUPERMARKET, PlaceKind.BAKERY -> null
                PlaceKind.OTHER, null -> placeName.takeUnless { isTeaDrinkExpense(entry) }
            }
        }
        val searchable = searchableText(entry)
        if (searchable.contains("食堂")) return null
        if (looksLikeNonRestaurant(searchable)) return null
        if (catalogPlaceName(searchable, PlaceKind.SUPERMARKET) != null) return null
        if (catalogPlaceName(searchable, PlaceKind.TEA_DRINK) != null) return null
        if (catalogPlaceName(searchable, PlaceKind.BAKERY) != null) return null
        return catalogPlaceName(searchable, PlaceKind.RESTAURANT)
    }

    private val genericTeaNames = setOf(
        "奶茶", "果茶", "柠檬茶", "茶饮", "饮品", "咖啡", "奶茶店", "果茶店", "茶饮店", "咖啡店", "咖啡馆"
    )

    private val nonRestaurantPlaceHints = listOf(
        "超市", "便利店", "便利", "商场", "商城", "商厦", "百货", "卖场", "菜市场", "农贸市场",
        "生鲜超市", "水果店", "零食店", "量贩零食", "会员店"
    )

    private fun isGenericTeaName(value: String): Boolean {
        val key = normalizePlaceNameForComparison(value)
        return genericTeaNames.any { key == normalizePlaceNameForComparison(it) }
    }

    private fun looksLikeNonRestaurant(value: String): Boolean = nonRestaurantPlaceHints.any {
        value.contains(it, ignoreCase = true)
    }

    private fun catalogPlaceKind(value: String): PlaceKind? {
        val order = listOf(PlaceKind.SUPERMARKET, PlaceKind.TEA_DRINK, PlaceKind.BAKERY, PlaceKind.RESTAURANT)
        return order.firstOrNull { kind -> catalogPlaceName(value, kind) != null }
    }

    private fun catalogPlaceName(
        value: String,
        kind: PlaceKind,
        excludeGenericTeaNames: Boolean = false
    ): String? {
        val normalizedValue = normalizePlaceNameForComparison(value)
        if (normalizedValue.isBlank()) return null
        return PlaceCatalog.search("", kind).asSequence()
            .map { it.name.trim() }
            .filter(String::isNotBlank)
            .filterNot { excludeGenericTeaNames && isGenericTeaName(it) }
            .map { name -> name to normalizePlaceNameForComparison(name) }
            .filter { (_, normalizedName) ->
                normalizedName.isNotBlank() &&
                    (normalizedValue.contains(normalizedName) || normalizedName.contains(normalizedValue))
            }
            .maxByOrNull { (_, normalizedName) -> normalizedName.length }
            ?.first
            ?.let { canonicalPlaceName(it, kind) }
    }

    private fun expenseCategoryTotals(entries: List<LedgerEntry>): List<Pair<String, Long>> = entries
        .filter { it.type == EntryType.EXPENSE }
        .groupBy(::primaryExpenseGroupLabel)
        .mapValues { (_, values) -> values.sumOf { it.amountCents } }
        .toList().sortedByDescending { it.second }

    private fun primaryExpenseGroupLabel(entry: LedgerEntry): String {
        val groupId = entry.multiExpenseGroupIds().firstOrNull()
        return groupId?.let { multiExpenseGroupOf(it)?.label } ?: categoryOf(entry.category).label
    }

    private fun entryCategoryLabels(entry: LedgerEntry): List<String> = sequenceOf(entry.category, entry.multiLevelCategory)
        .filterNotNull().plus(entry.multiLevelCategories.asSequence()).distinct().map { categoryOf(it).label }.toList()

    private fun searchableText(entry: LedgerEntry): String = buildString {
        append(entry.title).append(' ')
        append(entry.placeName.orEmpty()).append(' ')
        append(entry.note).append(' ')
        append(entryCategoryLabels(entry).joinToString(" "))
    }

    private fun isDiningExpense(entry: LedgerEntry): Boolean = entry.isMultiLevelDiningExpense() ||
        entry.category in setOf("meal", "food", "snack", "drink", "grain", "cake", "bread", "fruit", "junk_food")

    private fun isShoppingExpense(entry: LedgerEntry): Boolean = entry.isMultiLevelShoppingExpense() ||
        entry.category in setOf(
            "shopping", "souvenir", "accessories", "household", "clothing", "mending", "hat", "shoes",
            "digital", "digital_accessory", "appliance", "furniture", "tools", "kitchenware", "tableware",
            "consumables", "stationery", "tissue", "daily", "skincare", "makeup", "study"
        )

    private fun entryTag(entry: LedgerEntry): String = when (entry.type) {
        EntryType.INCOME -> incomeSourceOf(entry.incomeSource)?.label ?: "收入"
        EntryType.EXPENSE -> entry.multiLevelCategories.firstOrNull()?.let { categoryOf(it).label }
            ?: categoryOf(entry.category).label
        EntryType.NOTE -> "备注"
    }

    private fun tableColumns(): FloatArray = floatArrayOf(MARGIN, 94f, 321f, 393f, 466f, CONTENT_RIGHT)

    private fun drawCellText(
        canvas: Canvas,
        value: String,
        left: Float,
        right: Float,
        baseline: Float,
        size: Float,
        color: Int,
        bold: Boolean = false
    ) {
        val paint = textPaint(size, color, bold, Paint.Align.CENTER)
        val clipped = ellipsize(value.replace('\n', ' '), paint, (right - left - 8f).coerceAtLeast(10f))
        canvas.drawText(clipped, (left + right) / 2f, baseline, paint)
    }

    private fun ellipsize(value: String, paint: Paint, width: Float): String {
        if (paint.measureText(value) <= width) return value
        val suffix = "…"
        var end = value.length
        while (end > 1 && paint.measureText(value.substring(0, end) + suffix) > width) end--
        return value.substring(0, end) + suffix
    }

    private fun metricCard(
        canvas: Canvas,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        label: String,
        value: Long,
        color: Int,
        moneyValue: Boolean = true,
        signed: Boolean = false,
        suffix: String = ""
    ) {
        roundRect(canvas, left, top, right, bottom, 12f, Color.WHITE)
        text(canvas, label, left + 15f, top + 23f, 9.5f, muted)
        val valueText = when {
            signed -> formatSignedMoney(value)
            moneyValue -> "¥${money(value)}"
            else -> "$value$suffix"
        }
        text(canvas, valueText, left + 15f, top + 51f, 17f, color, bold = true)
    }

    private fun drawBulletParagraph(canvas: Canvas, value: String, top: Float, color: Int): Float {
        circle(canvas, MARGIN + 4f, top - 3f, 2.7f, color)
        return drawWrappedText(canvas, value, MARGIN + 15f, top, CONTENT_RIGHT, 9.8f, ink, 16f) + 4f
    }

    private fun drawPageBackground(canvas: Canvas) = canvas.drawColor(warm)

    private fun drawFooter(canvas: Canvas, page: Int) {
        canvas.drawLine(MARGIN, PAGE_HEIGHT - 24f, CONTENT_RIGHT, PAGE_HEIGHT - 24f, Paint().apply { color = line; strokeWidth = .8f })
        text(canvas, "single entry · 让每一笔都有温度", MARGIN, PAGE_HEIGHT - 10f, 7.5f, muted)
        text(canvas, "第 $page 页", CONTENT_RIGHT, PAGE_HEIGHT - 10f, 7.5f, muted, alignRight = true)
    }

    private fun summaryFigure(canvas: Canvas, label: String, cents: Long, x: Float, y: Float, color: Int, signed: Boolean = false) {
        text(canvas, label, x, y, 9.5f, muted)
        text(canvas, if (signed) formatSignedMoney(cents) else "¥${money(cents)}", x, y + 27f, 17f, color, bold = true)
    }

    private fun roundRect(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float, radius: Float, color: Int) {
        canvas.drawRoundRect(RectF(left, top, right, bottom), radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    private fun circle(canvas: Canvas, x: Float, y: Float, radius: Float, color: Int) {
        canvas.drawCircle(x, y, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    private fun textPaint(size: Float, color: Int, bold: Boolean, align: Paint.Align): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
        textAlign = align
    }

    private fun text(
        canvas: Canvas,
        value: String,
        x: Float,
        y: Float,
        size: Float,
        color: Int,
        bold: Boolean = false,
        alignRight: Boolean = false,
        letterSpacing: Float = 0f
    ) {
        val paint = textPaint(size, color, bold, if (alignRight) Paint.Align.RIGHT else Paint.Align.LEFT).apply {
            this.letterSpacing = letterSpacing
        }
        canvas.drawText(value, x, y, paint)
    }

    private fun drawWrappedText(
        canvas: Canvas,
        value: String,
        x: Float,
        y: Float,
        right: Float,
        size: Float,
        color: Int,
        lineHeight: Float
    ): Float {
        val paint = textPaint(size, color, false, Paint.Align.LEFT)
        var current = ""
        var lineY = y
        value.forEach { char ->
            val next = current + char
            if (x + paint.measureText(next) > right && current.isNotEmpty()) {
                canvas.drawText(current, x, lineY, paint)
                lineY += lineHeight
                current = char.toString()
            } else current = next
        }
        if (current.isNotEmpty()) canvas.drawText(current, x, lineY, paint)
        return lineY + lineHeight
    }

    private fun wrappedLineCount(value: String, size: Float, width: Float): Int {
        val paint = textPaint(size, ink, false, Paint.Align.LEFT)
        var current = ""
        var lines = 1
        value.forEach { char ->
            val next = current + char
            if (paint.measureText(next) > width && current.isNotEmpty()) {
                lines++
                current = char.toString()
            } else {
                current = next
            }
        }
        return lines
    }

    private fun dayKey(entry: LedgerEntry): String = dayKey(entry.timestamp)
    private fun dayKey(timestamp: Long): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(timestamp))
    private fun monthKey(timestamp: Long): String = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(timestamp))

    private fun dayLabel(key: String): String {
        val values = key.split('-')
        return if (values.size == 3) "${values[1].toIntOrNull() ?: values[1]}月${values[2].toIntOrNull() ?: values[2]}日" else key
    }

    private fun periodLabel(key: String): String {
        val values = key.split('-')
        return when (values.size) {
            1 -> "${values[0]}年度"
            2 -> "${values[0]}年${values[1].toIntOrNull() ?: values[1]}月"
            else -> key
        }
    }

    private fun daysInPeriod(period: String, annual: Boolean): Long {
        val year = period.substringBefore('-').toIntOrNull() ?: return 1L
        if (annual) return if (java.util.GregorianCalendar().isLeapYear(year)) 366 else 365
        val month = period.substringAfter('-', "1").toIntOrNull() ?: 1
        return Calendar.getInstance().run {
            clear(); set(Calendar.YEAR, year); set(Calendar.MONTH, month - 1)
            getActualMaximum(Calendar.DAY_OF_MONTH).toLong()
        }
    }

    private fun money(cents: Long): String = String.format(Locale.CHINA, "%,.2f", cents / 100.0)

    private inline fun writeToDownloads(context: Context, fileName: String, writer: (java.io.OutputStream) -> Unit): ExportedDocument {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/single entry")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("无法在 Download 中创建报告")
            try {
                resolver.openOutputStream(uri, "w")?.use(writer) ?: error("无法写入 PDF")
                resolver.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
            } catch (error: Throwable) {
                resolver.delete(uri, null, null)
                throw error
            }
            ExportedDocument("Download/single entry/$fileName", uri, "application/pdf")
        } else {
            @Suppress("DEPRECATION")
            val directory = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "single entry")
            if (!directory.exists() && !directory.mkdirs()) error("无法创建 Download/single entry")
            val file = File(directory, fileName).apply { outputStream().use(writer) }
            ExportedDocument(
                file.absolutePath,
                FileProvider.getUriForFile(context, "${context.packageName}.files", file),
                "application/pdf"
            )
        }
    }
}
