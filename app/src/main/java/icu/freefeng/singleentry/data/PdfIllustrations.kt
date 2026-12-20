package icu.freefeng.singleentry.data

import android.graphics.Paint
import android.graphics.Path
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/** Original vector artwork, in page coordinates, shared by thumbnails and printed reports. */
private class Artwork(val sheet: PdfInk) {
    private val brush = Paint(Paint.ANTI_ALIAS_FLAG)

    fun path(color: Int, build: Path.() -> Unit) {
        brush.color = color
        sheet.canvas.drawPath(Path().apply { build(); close() }, brush)
    }

    fun leaf(x: Float, y: Float, dx: Float, dy: Float, width: Float, color: Int) {
        val length = hypot(dx, dy).coerceAtLeast(1f)
        val a = -dy * width / length
        val b = dx * width / length
        path(color) {
            moveTo(x, y)
            cubicTo(x + dx * .34f + a, y + dy * .34f + b, x + dx * .8f + a, y + dy * .8f + b, x + dx, y + dy)
            cubicTo(x + dx * .68f - a, y + dy * .68f - b, x + dx * .33f - a, y + dy * .33f - b, x, y)
        }
    }

    fun shadow(cx: Float, cy: Float, w: Float, h: Float, color: Int) {
        brush.color = color
        sheet.canvas.drawOval(cx - w, cy - h, cx + w, cy + h, brush)
    }
}

internal fun PdfInk.calendarSprig(x: Float, y: Float) {
    val art = Artwork(this)
    art.leaf(x, y + 6f, -12f, -10f, 4f, pdfColor("749D74"))
    art.leaf(x, y + 6f, 1f, -18f, 4f, pdfColor("9DBA7F"))
    art.leaf(x, y + 6f, 12f, -9f, 4f, pdfColor("608966"))
}

internal fun PdfInk.oranges() {
    val art = Artwork(this)
    art.shadow(453f, 201f, 103f, 8f, pdfColor("F4E5D3"))
    // A whole mandarin with two leaves.
    circle(417f, 143f, 60f, pdfColor("E96429"))
    circle(415f, 140f, 57f, pdfColor("FD9137"))
    for (index in 0 until 66) {
        val theta = 2.39996f * index
        val distance = sqrt(index / 67f) * 53f
        circle(415f + distance * cos(theta), 140f + distance * sin(theta), .54f + index % 3 * .18f,
            if (index % 3 == 0) pdfColor("E77A20") else pdfColor("FFD27E"))
    }
    art.leaf(408f, 92f, -58f, -16f, 19f, pdfColor("296553"))
    art.leaf(408f, 92f, 40f, -30f, 14f, pdfColor("558162"))
    line(409f, 94f, 402f, 76f, pdfColor("475939"), 2f)

    // A cut half, including the narrow gaps between the segments.
    val x = 492f
    val y = 162f
    circle(x, y, 46f, pdfColor("E76429"))
    circle(x, y, 44.6f, pdfColor("FF9F31"))
    circle(x, y, 41.2f, pdfColor("FFF0D2"))
    val segments = intArrayOf(pdfColor("FFB63A"), pdfColor("FA8A30"), pdfColor("FFA53A"))
    for (i in 0..9) {
        val a = Math.toRadians(i * 36.0 + 12).toFloat()
        art.path(segments[i % segments.size]) {
            moveTo(x + 3.9f * cos(a + .29f), y + 3.9f * sin(a + .29f))
            for (part in 0..12) {
                val theta = a + part * .048f
                lineTo(x + 37.8f * cos(theta), y + 37.8f * sin(theta))
            }
        }
        if (i % 2 == 0) {
            val dx = cos(a + .29f)
            val dy = sin(a + .29f)
            art.leaf(x + dx * 11f, y + dy * 11f, dx * 10f, dy * 10f, 1.7f, pdfColor("FFF0C5"))
        }
    }
}

internal fun PdfInk.stationeryShop() {
    val art = Artwork(this)
    val deep = pdfColor("264F42")
    val wood = pdfColor("407660")
    val green = pdfColor("4B7D5E")
    val gold = pdfColor("E2A141")
    val pale = pdfColor("FCEDCA")
    val glass = pdfColor("DBE8DF")
    val cream = pdfColor("FFFBEE")
    val white = pdfColor("FFFFFF")
    art.shadow(433f, 227f, 125f, 6f, pdfColor("DFE2CC"))
    circle(502f, 95f, 43f, pdfColor("F6DEA0"))
    box(358f, 84f, 162f, 142f, pdfColor("AAC5AE"), 2f)
    box(354f, 81f, 163f, 144f, deep)
    box(355.5f, 82.5f, 160f, 140f, cream)
    box(357f, 87f, 157f, 25f, wood)
    text("小  橘  商  店", 435.5f, 99f, 14f, cream, fonts.hand, Paint.Align.CENTER, 125f)
    box(355f, 195f, 161f, 29f, wood)
    box(367f, 141f, 74f, 53f, deep)
    box(369f, 142f, 70f, 50f, glass)
    line(403f, 143f, 403f, 193f, deep, 1.5f)
    for (xx in listOf(375f, 409f)) {
        line(xx, 163f, xx + 13f, 150f, white, 2f)
        line(xx + 4f, 166f, xx + 17f, 153f, white, .9f)
    }
    for (xx in listOf(384f, 422f)) {
        line(xx, 143f, xx, 155f, deep, .9f)
        circle(xx, 158f, 4f, pdfColor("EDB661"))
        art.path(green) {
            moveTo(xx - 7f, 158f); lineTo(xx - 3f, 153f)
            lineTo(xx + 3f, 153f); lineTo(xx + 7f, 158f)
        }
    }
    box(363f, 192f, 82f, 4f, deep)
    box(450f, 140f, 48f, 84f, deep)
    box(454f, 142f, 40f, 78f, wood)
    box(458f, 147f, 32f, 46f, glass)
    box(458f, 198f, 32f, 18f, pdfColor("648F71"))
    circle(487f, 191f, 1.8f, gold)
    line(475f, 151f, 464f, 164f, deep)
    line(475f, 151f, 485f, 164f, deep)
    box(462f, 163f, 25f, 11f, cream, 1f)
    text("营业中", 474.5f, 168.5f, 6f, deep, fonts.hand, Paint.Align.CENTER)

    for (i in 0..11) {
        val x = 344f + i * 15.2f
        val top = 354f + i * 13.5f
        val color = if (i % 2 == 0) gold else pale
        art.path(color) {
            moveTo(top, 111f); lineTo(top + 13.6f, 111f)
            lineTo(x + 15.25f, 134f); lineTo(x, 134f)
        }
        circle(x + 7.6f, 134f, 7.6f, color)
    }
    line(344f, 134f, 526f, 134f, pdfColor("A37A39"), .7f)
    line(354f, 111f, 516f, 111f, deep, 1.2f)

    for (x in listOf(372f, 384f, 397f)) {
        circle(x, 187f, 4.6f, pdfColor("DF713C"))
        art.leaf(x, 183f, 5f, -4f, 1.8f, wood)
    }
    box(368f, 188f, 34f, 4f, pdfColor("A16934"))
    // A sleeping cat on the windowsill.
    art.shadow(422f, 186f, 14f, 5.6f, pdfColor("C0743B"))
    val fur = pdfColor("DFA054")
    circle(426f, 179f, 7f, fur)
    art.path(fur) {
        moveTo(419f, 178f); lineTo(419f, 170f); lineTo(425f, 174f)
        lineTo(432f, 170f); lineTo(433f, 179f)
    }
    line(422f, 179f, 424f, 179f, deep, .7f)
    line(428f, 179f, 430f, 179f, deep, .7f)
    box(345f, 221f, 183f, 4f, deep)
    art.path(deep) { moveTo(371f, 204f); lineTo(392f, 204f); lineTo(398f, 231f); lineTo(377f, 231f) }
    line(371f, 204f, 365f, 230f, deep, 2f)
    text("招牌", 383f, 214f, 7f, pale, fonts.hand, Paint.Align.CENTER)
    line(380f, 222f, 389f, 222f, pale)
    for (x in listOf(334f, 531f)) {
        for (i in 0..5) {
            val angle = Math.toRadians(213.0 + 26 * i).toFloat()
            val r = 30f + (i % 3) * 7f
            art.leaf(x, 212f, r * cos(angle), r * sin(angle), 5f,
                when (i % 3) { 0 -> wood; 1 -> green; else -> pdfColor("719664") })
        }
        art.path(pdfColor("B96B3D")) {
            moveTo(x - 11f, 208f); lineTo(x + 11f, 208f)
            lineTo(x + 7f, 225f); lineTo(x - 7f, 225f)
        }
        box(x - 12f, 208f, 24f, 4f, pdfColor("E88851"))
    }
    for ((x, y) in listOf(318f to 96f, 541f to 141f, 348f to 63f, 544f to 72f)) {
        line(x - 3f, y, x + 3f, y, gold, 1.2f)
        line(x, y - 4f, x, y + 4f, gold, 1.2f)
    }
}
