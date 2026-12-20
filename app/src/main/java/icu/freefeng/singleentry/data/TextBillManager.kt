package icu.freefeng.singleentry.data

import java.time.YearMonth

object TextBillManager {
    internal fun fileName(month: String): String = YearMonth.parse(month).let {
        "${it.year}年${it.monthValue}月账单.txt"
    }

    internal fun buildContent(snapshot: BillExportSnapshot): String = textBill(snapshot, markdown = false)
}
