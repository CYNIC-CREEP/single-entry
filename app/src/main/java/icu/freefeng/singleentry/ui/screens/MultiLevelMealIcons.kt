package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate

internal val illustratedMealKinds = setOf(
    "topped_rice", "claypot_rice", "fried_rice", "fried_noodles", "sushi",
    "noodle_soup", "mixed_noodles", "rice_noodles", "cold_flat_noodles", "snail_noodles",
    "hot_sour_noodles", "clam_noodles", "spaghetti",
    "dumpling", "pan_fried_dumplings", "wontons", "baozi",
    "pickled_fish", "hotpot", "grill", "fried_skewer", "grilled_sausage", "chicken",
    "burger", "pizza", "chicken_wrap", "cold_noodle", "lean_meatballs", "wrap", "rice"
)

internal fun DrawScope.drawIllustratedMeal(kind: String, ink: Color) {
    MealIconArt(this, ink).draw(kind)
}

/** Food and serving vessels share a 24-unit grid, with filled shapes behind their outlines. */
private class MealIconArt(private val scope: DrawScope, private val ink: Color) {
    private val unit = scope.size.minDimension / 24f
    private val origin = scope.center - Offset(12f * unit, 12f * unit)
    private val outline = categoryMarkerStroke(unit, 1.35f)
    private val cream = Color(0xFFFFEED1)
    private val rice = Color(0xFFFFF5DF)
    private val noodle = Color(0xFFF4C355)
    private val gold = Color(0xFFE6A04F)
    private val umber = Color(0xFF9A5C39)
    private val brown = Color(0xFF734434)
    private val coral = Color(0xFFE98668)
    private val pepper = Color(0xFFD55745)
    private val green = Color(0xFF87BB81)
    private val jade = Color(0xFF38775F)
    private val teal = Color(0xFFA0D0C7)
    private val blue = Color(0xFF87AFC6)
    private val clay = Color(0xFFBA7158)

    private fun point(x: Float, y: Float) = origin + Offset(x * unit, y * unit)
    private fun size(width: Float, height: Float) = Size(width * unit, height * unit)

    private fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Color = ink, width: Float = 1.35f) =
        scope.drawLine(color, point(x1, y1), point(x2, y2), width * unit, StrokeCap.Round)

    private fun tile(x: Float, y: Float, width: Float, height: Float, fill: Color, radius: Float) {
        scope.drawMarkerTile(fill, point(x, y), size(width, height), CornerRadius(radius * unit), ink, outline)
    }

    private fun dot(x: Float, y: Float, radius: Float, color: Color, edged: Boolean = false) {
        scope.drawMarkerDisc(color, radius * unit, point(x, y), ink, if (edged) outline else null)
    }

    private fun oval(x: Float, y: Float, width: Float, height: Float, color: Color, edged: Boolean = true) {
        scope.drawOval(color, point(x, y), size(width, height))
        if (edged) scope.drawOval(ink, point(x, y), size(width, height), style = outline)
    }

    private fun form(fill: Color, edged: Boolean = true, commands: Sketch.() -> Unit) {
        val shape = Sketch().apply(commands).path
        scope.drawPath(shape, fill)
        if (edged) scope.drawPath(shape, ink, style = outline)
    }

    private fun curve(color: Color, width: Float = 1.3f, commands: Sketch.() -> Unit) {
        scope.drawPath(Sketch().apply(commands).path, color, style = categoryMarkerStroke(unit, width))
    }

    private inner class Sketch {
        val path = Path()

        fun move(x: Float, y: Float) = point(x, y).let { path.moveTo(it.x, it.y) }
        fun to(x: Float, y: Float) = point(x, y).let { path.lineTo(it.x, it.y) }
        fun bend(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
            val first = point(x1, y1)
            val second = point(x2, y2)
            val end = point(x3, y3)
            path.cubicTo(first.x, first.y, second.x, second.y, end.x, end.y)
        }
        fun close() = path.close()
    }

    fun draw(kind: String) {
        when (kind) {
            "topped_rice" -> toppedRice()
            "claypot_rice" -> claypotRice()
            "fried_rice" -> friedRice()
            "fried_noodles" -> friedNoodles()
            "sushi" -> sushi()
            "noodle_soup" -> noodleSoup()
            "mixed_noodles" -> mixedNoodles()
            "rice_noodles" -> riceNoodles()
            "cold_flat_noodles" -> coldFlatNoodles()
            "snail_noodles" -> snailNoodles()
            "hot_sour_noodles" -> hotSourNoodles()
            "clam_noodles" -> clamNoodles()
            "spaghetti" -> spaghetti()
            "dumpling" -> dumpling()
            "pan_fried_dumplings" -> panFriedDumplings()
            "wontons" -> wontons()
            "baozi" -> steamedBaozi()
            "pickled_fish" -> pickledFish()
            "hotpot" -> hotpot()
            "grill" -> grill()
            "fried_skewer" -> friedSkewer()
            "grilled_sausage" -> grilledSausage()
            "chicken" -> friedChicken()
            "burger" -> burger()
            "pizza" -> pizza()
            "chicken_wrap" -> chickenWrap()
            "cold_noodle" -> griddledNoodleRoll()
            "lean_meatballs" -> leanMeatballs()
            "wrap" -> flatbreadWrap()
            "rice" -> riceBowl()
        }
    }

    private fun bowlRim(fill: Color) = oval(3.4f, 8.2f, 17.2f, 8.1f, fill)

    private fun bowlFront(fill: Color) {
        form(fill) {
            move(3.4f, 12.2f)
            bend(8f, 15.3f, 16.1f, 15.3f, 20.6f, 12.2f)
            bend(19.7f, 17.6f, 16.9f, 20.6f, 12f, 20.6f)
            bend(7.1f, 20.6f, 4.3f, 17.6f, 3.4f, 12.2f)
            close()
        }
    }

    private fun plate(fill: Color = teal) {
        oval(2.7f, 7.3f, 18.6f, 13.4f, fill)
        oval(5.2f, 9.2f, 13.6f, 8.8f, cream, edged = false)
    }

    private fun chopsticks() {
        line(10.7f, 11.6f, 20.4f, 3.8f, brown, 1.45f)
        line(13.7f, 12.5f, 22f, 6.5f, brown, 1.45f)
    }

    private fun noodles(color: Color, x: Float = 6f, y: Float = 11f, width: Float = 9f) {
        curve(color, 1.45f) {
            move(x, y)
            bend(x + 2f, y - 3f, x + 3.5f, y + 1.6f, x + 5.2f, y + .3f)
            bend(x + 6.8f, y - 1.2f, x + width - 1f, y - 2f, x + width, y)
        }
        curve(color, 1.15f) {
            move(x + 1f, y + 2f)
            bend(x + 3f, y + 1f, x + 3.8f, y + 3.5f, x + 6f, y + 2.3f)
            bend(x + 7f, y + 1.6f, x + width - 1f, y + 1.2f, x + width, y + 1.8f)
        }
    }

    private fun wok(fill: Color) {
        line(18.1f, 12f, 21.8f, 8.3f, ink, 2.5f)
        oval(2.8f, 8.9f, 16.7f, 8.7f, fill)
    }

    private fun wokFront() {
        form(blue) {
            move(2.8f, 13.2f)
            bend(6.7f, 16.1f, 15.9f, 16.3f, 19.5f, 13.2f)
            bend(18.8f, 17.7f, 15.9f, 20f, 11.2f, 20f)
            bend(6.4f, 20f, 3.6f, 17.8f, 2.8f, 13.2f)
            close()
        }
    }

    private fun toppedRice() {
        plate(blue)
        form(rice) {
            move(5.6f, 15.4f)
            bend(5f, 13.4f, 6.5f, 10.1f, 8.7f, 9.7f)
            bend(9f, 7.6f, 12f, 7f, 13.3f, 9.7f)
            bend(16.6f, 10.1f, 17.2f, 14.2f, 14.8f, 16.1f)
            bend(12.2f, 18.2f, 8f, 17.7f, 5.6f, 15.4f)
            close()
        }
        form(umber, edged = false) {
            move(13.4f, 9.9f)
            bend(14.8f, 9.6f, 15.3f, 10.6f, 15.6f, 11.7f)
            bend(18.5f, 10.9f, 20f, 14.1f, 17.3f, 15.9f)
            bend(13.6f, 17.8f, 11.2f, 16.9f, 12.2f, 15.2f)
            bend(13.4f, 13.8f, 10.7f, 11.9f, 13.4f, 9.9f)
            close()
        }
        dot(15.9f, 13.5f, 1f, green)
        line(8.5f, 13.6f, 9.7f, 12.5f, gold, 1.1f)
    }

    private fun claypotRice() {
        tile(2.5f, 11.1f, 4.6f, 3.5f, clay, 1.4f)
        tile(16.9f, 11.1f, 4.6f, 3.5f, clay, 1.4f)
        tile(5.4f, 9.3f, 13.2f, 10.4f, clay, 2.5f)
        tile(10.1f, 4.4f, 3.8f, 3.9f, gold, 1.1f)
        form(gold) {
            move(4.8f, 10.3f)
            bend(6f, 7.2f, 8.6f, 6.4f, 12f, 6.4f)
            bend(15.4f, 6.4f, 18f, 7.2f, 19.2f, 10.3f)
            close()
        }
        line(8.3f, 14.8f, 12.8f, 14.8f, cream, 1.35f)
    }

    private fun friedRice() {
        wok(umber)
        form(noodle) {
            move(4.9f, 12.8f)
            bend(5f, 10.6f, 7.1f, 10.1f, 8.2f, 10.4f)
            bend(9.1f, 8f, 12.1f, 8.1f, 13.2f, 9.8f)
            bend(15.8f, 9.3f, 17.8f, 11.2f, 17.6f, 13.8f)
            bend(13.8f, 16f, 7.4f, 15.6f, 4.9f, 12.8f)
            close()
        }
        dot(8.1f, 12.2f, 1f, jade)
        dot(14.4f, 12f, .95f, pepper)
        line(10.6f, 13.1f, 11.6f, 12.5f, rice, 1.2f)
        wokFront()
    }

    private fun friedNoodles() {
        wok(clay)
        noodles(cream, x = 4.9f, y = 11.7f, width = 11f)
        line(10.7f, 9.3f, 12.3f, 7.1f, jade, 1.45f)
        line(15.5f, 11.1f, 16.9f, 9.7f, green, 1.5f)
        wokFront()
    }

    private fun sushi() {
        tile(3.7f, 9.4f, 7.6f, 10.1f, jade, 2.5f)
        oval(3.5f, 7.4f, 8f, 6.5f, rice)
        dot(7.5f, 10.7f, 1.5f, coral)
        form(rice) {
            move(12.1f, 13.2f)
            bend(12.6f, 10f, 18.7f, 9.3f, 20.7f, 12.7f)
            to(20.1f, 17.4f)
            bend(18.3f, 20f, 13.8f, 19.6f, 12.4f, 17.7f)
            close()
        }
        form(coral) {
            move(11.1f, 12.4f)
            bend(11.9f, 10f, 17f, 8f, 20.9f, 10.2f)
            bend(22.8f, 11.5f, 21.3f, 13.8f, 19.4f, 13.9f)
            bend(16.5f, 14f, 13.6f, 15.6f, 11.1f, 12.4f)
            close()
        }
        line(15.8f, 10.7f, 17.7f, 12.8f, cream, 1.05f)
    }

    private fun noodleSoup() {
        bowlRim(umber)
        chopsticks()
        noodles(noodle, x = 7f, y = 11.6f, width = 9.9f)
        oval(5.7f, 8.4f, 5.3f, 4.4f, rice, edged = false)
        dot(8.3f, 10.3f, 1.25f, gold)
        bowlFront(coral)
    }

    private fun mixedNoodles() {
        plate(teal)
        noodles(umber, x = 5.7f, y = 12.3f, width = 11.8f)
        line(9.5f, 11.1f, 12.1f, 8.6f, jade, 1.68f)
        line(13.3f, 14.7f, 15f, 16.7f, jade, 1.5f)
        dot(7.2f, 15.8f, 1f, pepper)
        dot(17f, 11.6f, .8f, pepper)
    }

    private fun riceNoodles() {
        bowlRim(jade)
        noodles(rice, x = 5.6f, y = 11.1f, width = 12.7f)
        line(10.4f, 9.7f, 13.2f, 7.2f, green, 1.9f)
        line(12.3f, 10.5f, 15.6f, 9.1f, green, 1.7f)
        bowlFront(teal)
    }

    private fun coldFlatNoodles() {
        plate(blue)
        form(noodle) {
            move(6.1f, 12.1f)
            to(10.4f, 8.6f); to(16.5f, 10.9f); to(18.5f, 15.1f); to(13.5f, 16.9f)
            to(7.8f, 15f); close()
        }
        curve(cream, 1.3f) { move(9f, 12.3f); to(12.2f, 14.1f); to(15.8f, 12.5f) }
        line(6.2f, 9.9f, 10f, 9.4f, jade, 1.6f)
        dot(15.8f, 15.2f, .82f, pepper)
    }

    private fun snailNoodles() {
        bowlRim(coral)
        noodles(rice, x = 4.9f, y = 11.6f, width = 11.8f)
        dot(15.8f, 9.7f, 3.6f, umber, edged = true)
        curve(cream, 1.08f) {
            move(16.8f, 8.1f); bend(13.2f, 7.4f, 13.2f, 11.6f, 16.7f, 10.9f)
            bend(18.5f, 10.4f, 16.5f, 8.8f, 15.9f, 9.8f)
        }
        bowlFront(clay)
    }

    private fun hotSourNoodles() {
        bowlRim(umber)
        noodles(noodle, x = 6.1f, y = 11.9f, width = 11.9f)
        form(pepper) {
            move(15.8f, 5.2f)
            bend(17.7f, 10f, 14f, 12.7f, 8.7f, 11.4f)
            bend(11.8f, 10.2f, 10.7f, 6.6f, 13.3f, 5.6f)
            close()
        }
        line(15.6f, 5.4f, 17.7f, 3.5f, jade, 1.65f)
        bowlFront(gold)
    }

    private fun clamNoodles() {
        bowlRim(jade)
        noodles(cream, x = 6.7f, y = 12f, width = 10.7f)
        clam(7.9f, 11.2f, -15f)
        clam(15.6f, 10.8f, 12f)
        bowlFront(blue)
    }

    private fun clam(x: Float, y: Float, angle: Float) = scope.rotate(angle, point(x, y)) {
        form(cream) {
            move(x - 3.4f, y - .1f)
            bend(x - 3.8f, y - 3.8f, x + 3.5f, y - 3.9f, x + 3.4f, y - .1f)
            bend(x + 2.8f, y + 2.4f, x - 2.8f, y + 2.4f, x - 3.4f, y - .1f)
            close()
        }
        line(x - 1.5f, y - 1.7f, x - .6f, y + .55f, umber, 1f)
        line(x + 1.5f, y - 1.7f, x + .6f, y + .55f, umber, 1f)
    }

    private fun spaghetti() {
        plate(cream)
        oval(5.3f, 9.7f, 13.3f, 8.1f, noodle, edged = false)
        noodles(umber, x = 6.1f, y = 13f, width = 10.7f)
        dot(10.5f, 10.4f, 2.3f, pepper)
        line(10f, 9.6f, 11.3f, 8.3f, jade, 1.4f)
        line(16f, 10.4f, 20.7f, 4.8f, ink, 1.8f)
        line(14.2f, 9.8f, 16.8f, 7f, ink, 1.05f)
        line(16.6f, 11.8f, 19.3f, 9f, ink, 1.05f)
    }

    private fun dumpling() {
        form(cream) {
            move(4f, 14.1f)
            bend(5.5f, 11.7f, 6.7f, 10.5f, 7.7f, 8.4f)
            bend(8.7f, 6.4f, 10.2f, 8f, 11.3f, 6.8f)
            bend(12.7f, 5.4f, 14.1f, 7.3f, 15.3f, 7.9f)
            bend(17f, 8f, 17.8f, 11.8f, 20f, 13.6f)
            bend(20.8f, 16.8f, 16.9f, 19.1f, 12f, 19.2f)
            bend(8.1f, 19.2f, 3.8f, 17.1f, 4f, 14.1f)
            close()
        }
        curve(umber) {
            move(6.3f, 13.8f)
            bend(9.1f, 14.1f, 9.1f, 10.6f, 11.3f, 10.9f)
            bend(13.1f, 10.7f, 14.5f, 13.8f, 17.8f, 13.9f)
        }
        line(10.3f, 16.2f, 13.6f, 16.3f, gold, 1.3f)
    }

    private fun panFriedDumplings() {
        oval(2.8f, 11.4f, 18.4f, 8.8f, teal)
        for (x in listOf(6.3f, 12f, 17.7f)) {
            form(cream) {
                move(x - 2.6f, 14.2f)
                bend(x - 2.1f, 11f, x - 1.4f, 9f, x, 8.7f)
                bend(x + 1.4f, 9f, x + 2.1f, 11f, x + 2.6f, 14.2f)
                bend(x + 2.2f, 16.1f, x - 2.2f, 16.1f, x - 2.6f, 14.2f)
                close()
            }
            line(x - 1.7f, 14.4f, x + 1.7f, 14.4f, umber, 1.2f)
        }
    }

    private fun wontons() {
        bowlRim(gold)
        wontonPouch(6.2f, 8.3f)
        wontonPouch(12.4f, 6.4f)
        dot(17.9f, 12f, 1.05f, jade)
        bowlFront(blue)
    }

    private fun steamedBaozi() {
        form(rice) {
            move(3.5f, 14.1f)
            bend(3.5f, 11.4f, 5.6f, 9.9f, 8.2f, 8.9f)
            bend(10f, 8.3f, 10.3f, 6f, 12f, 6f)
            bend(13.5f, 6f, 14f, 8.2f, 15.8f, 8.9f)
            bend(18.4f, 9.9f, 20.5f, 11.4f, 20.5f, 14.1f)
            bend(20.5f, 17.8f, 17.2f, 19.3f, 12f, 19.3f)
            bend(6.8f, 19.3f, 3.5f, 17.8f, 3.5f, 14.1f)
            close()
        }
        val pleat = umber.copy(alpha = 0.82f)
        curve(pleat, 1.15f) {
            move(10.4f, 9.1f)
            bend(10f, 10.5f, 8.9f, 11.4f, 7.7f, 12.1f)
        }
        curve(pleat, 1.15f) {
            move(12.2f, 9.2f)
            bend(12.3f, 10.8f, 11.8f, 11.9f, 11.3f, 12.6f)
        }
        curve(pleat, 1.15f) {
            move(13.9f, 9.1f)
            bend(14.4f, 10.6f, 15.4f, 11.3f, 16.5f, 12.1f)
        }
        curve(gold.copy(alpha = 0.58f), 1.15f) {
            move(6.3f, 15.4f)
            bend(8.7f, 17.5f, 15.3f, 17.5f, 17.7f, 15.4f)
        }
    }

    private fun wontonPouch(x: Float, y: Float) {
        form(cream) {
            move(x, y + 1f); to(x + 2.4f, y + 1.8f); to(x + 4.4f, y)
            bend(x + 5.2f, y + 1.4f, x + 5.1f, y + 2.4f, x + 4.4f, y + 3.3f)
            bend(x + 6.2f, y + 5.4f, x + 1f, y + 6.6f, x + .8f, y + 3.9f)
            to(x, y + 1f); close()
        }
        line(x + 2.4f, y + 2.1f, x + 3.1f, y + 3.9f, umber, 1.05f)
    }

    private fun pickledFish() {
        plate(green)
        form(rice) {
            move(6.1f, 15.8f)
            bend(5.2f, 12.4f, 7.9f, 10f, 11.7f, 10.8f)
            bend(12f, 12.7f, 9.8f, 16.4f, 6.1f, 15.8f)
            close()
        }
        form(rice) {
            move(11.7f, 14.8f)
            bend(11f, 11.1f, 14.8f, 9.4f, 17.7f, 10.5f)
            bend(18.4f, 12.7f, 16f, 15.8f, 11.7f, 14.8f)
            close()
        }
        line(13.5f, 17.2f, 16.3f, 16.7f, jade, 1.65f)
        dot(9.5f, 9.6f, .85f, pepper)
    }

    private fun hotpot() {
        line(2.8f, 13.3f, 5.8f, 13.3f, ink, 2.5f)
        line(18.2f, 13.3f, 21.2f, 13.3f, ink, 2.5f)
        bowlRim(pepper)
        noodles(cream, x = 6.1f, y = 11.2f, width = 11.8f)
        for (x in listOf(9f, 14f)) {
            curve(umber, 1.2f) {
                move(x, 7f)
                bend(x - 1.5f, 5.5f, x + 1.6f, 4.8f, x + .1f, 3.4f)
            }
        }
        bowlFront(coral)
    }

    private fun grill() {
        line(8.5f, 16.2f, 6.8f, 21f)
        line(15.5f, 16.2f, 17.2f, 21f)
        for (x in listOf(8.2f, 12f, 15.8f)) {
            line(x, 6.7f, x, 12f, brown)
            dot(x, 8.2f, 1.5f, coral, edged = true)
        }
        form(coral) {
            move(4.2f, 11.5f); to(19.8f, 11.5f)
            bend(19.1f, 16.2f, 16.3f, 18f, 12f, 18f)
            bend(7.7f, 18f, 4.9f, 16.2f, 4.2f, 11.5f)
            close()
        }
        line(7.3f, 14.5f, 16.7f, 14.5f, cream, 1.25f)
    }

    private fun friedSkewer() = scope.rotate(38f, point(12f, 12f)) {
        line(12f, 2.9f, 12f, 21.8f, ink, 1.6f)
        tile(9.1f, 4f, 5.8f, 4.6f, gold, 1.5f)
        tile(8.8f, 9.1f, 6.4f, 4.7f, coral, 1.7f)
        tile(9.3f, 14.4f, 5.4f, 4.3f, gold, 1.5f)
        line(10.6f, 5.9f, 12.1f, 5.9f, cream, 1f)
        line(10.6f, 16.2f, 12.1f, 16.2f, cream, 1f)
    }

    private fun grilledSausage() = scope.rotate(40f, point(12f, 12f)) {
        line(12f, 14f, 12f, 21.5f, ink, 1.7f)
        tile(8.2f, 2.8f, 7.6f, 15.1f, coral, 3.5f)
        for (y in listOf(6.6f, 9.9f, 13.2f)) line(10.1f, y, 13.7f, y - .9f, brown, 1.2f)
    }

    private fun friedChicken() {
        form(rice) {
            move(13.5f, 13.4f); to(17.9f, 16.6f)
            bend(20.2f, 14.5f, 22f, 18f, 19.5f, 19f)
            bend(19.2f, 21.6f, 15.9f, 20.6f, 16.4f, 18.5f)
            to(12.2f, 15.8f); close()
        }
        form(gold) {
            move(4.1f, 10.6f)
            bend(2.7f, 7.3f, 5.2f, 4.4f, 8.6f, 4.7f)
            bend(11.7f, 3.4f, 15.2f, 5.8f, 15.4f, 9.1f)
            bend(17.6f, 11.6f, 15.6f, 15.7f, 12.8f, 16.2f)
            bend(8.9f, 17.8f, 4.3f, 15.1f, 4.1f, 10.6f)
            close()
        }
        line(7.6f, 8.2f, 9.3f, 7.4f, cream, 1.7f)
        dot(7.4f, 12.2f, .82f, umber)
        dot(11.7f, 12.3f, .9f, umber)
    }

    private fun burger() {
        tile(4.6f, 14.3f, 14.8f, 5.3f, gold, 2.1f)
        tile(4.1f, 12f, 15.8f, 3.8f, brown, 1.3f)
        form(green) {
            move(4.2f, 10.3f); to(19.8f, 10.3f); to(19.2f, 12.9f)
            to(16.1f, 12.1f); to(12.5f, 13.3f); to(9.1f, 12.3f); to(5f, 13.1f); close()
        }
        form(gold) {
            move(4.2f, 10.4f)
            bend(5f, 6.1f, 8f, 4.5f, 12f, 4.5f)
            bend(16f, 4.5f, 19f, 6.1f, 19.8f, 10.4f)
            close()
        }
        line(8.6f, 8.1f, 9.5f, 7.5f, cream, 1.08f)
        line(13.9f, 6.9f, 14.9f, 7.5f, cream, 1.08f)
    }

    private fun pizza() {
        form(noodle) {
            move(12.1f, 4.2f); to(20.7f, 17.8f)
            bend(17.1f, 21.4f, 7.2f, 21.1f, 3.5f, 17.8f)
            to(12.1f, 4.2f); close()
        }
        form(gold) {
            move(5.2f, 15.4f); bend(9f, 17.7f, 15.4f, 17.7f, 19.1f, 15.4f)
            to(20.7f, 17.8f); bend(17.1f, 21.4f, 7.2f, 21.1f, 3.5f, 17.8f); close()
        }
        dot(12.4f, 9.7f, 1.45f, pepper)
        dot(9.3f, 13.8f, 1.33f, pepper)
        line(14.5f, 13.2f, 16.1f, 14.3f, jade, 1.36f)
    }

    private fun chickenWrap() = scope.rotate(24f, point(12f, 12f)) {
        form(cream) {
            move(6.2f, 8.7f); bend(6.6f, 5.4f, 17.1f, 5.4f, 17.7f, 8.7f)
            to(15.4f, 19.4f); bend(13.2f, 21.3f, 10.9f, 21.3f, 8.6f, 19.4f)
            to(6.2f, 8.7f); close()
        }
        oval(6.2f, 5.8f, 11.5f, 5.5f, green)
        line(9.3f, 8.3f, 12.9f, 7.5f, umber, 1.9f)
        dot(14.5f, 8.8f, 1.1f, pepper)
        curve(gold) { move(8.5f, 12.5f); to(13.3f, 15.2f); to(15.8f, 13.5f) }
    }

    private fun griddledNoodleRoll() {
        plate(teal)
        scope.rotate(-17f, point(12f, 13f)) {
            tile(4.8f, 9.5f, 14.4f, 7f, gold, 2.5f)
            oval(15.2f, 9.9f, 4.7f, 6.2f, cream)
            curve(jade, 1.1f) {
                move(17.8f, 11.5f); bend(15.7f, 12f, 16.5f, 14.8f, 18.1f, 13.6f)
            }
            line(8.3f, 11.5f, 12.7f, 11.5f, umber, 1.1f)
            line(7.9f, 14.3f, 10.1f, 14.4f, umber, 1.1f)
        }
    }

    private fun leanMeatballs() {
        bowlRim(umber)
        dot(7.6f, 10.8f, 2.9f, coral, edged = true)
        dot(12.2f, 8.5f, 3.05f, cream, edged = true)
        dot(16.7f, 11.1f, 2.9f, coral, edged = true)
        line(11.2f, 9.7f, 13.4f, 10.5f, jade, 1.25f)
        bowlFront(teal)
    }

    private fun flatbreadWrap() = scope.rotate(-26f, point(12f, 12f)) {
        form(cream) {
            move(6.3f, 6.6f)
            bend(7.7f, 4.8f, 10.4f, 4.1f, 12.2f, 5.2f)
            bend(14.8f, 4.5f, 17.7f, 5.1f, 17.9f, 7.5f)
            to(16.9f, 17.7f)
            bend(16f, 20.6f, 11.6f, 21.7f, 8.4f, 19.5f)
            close()
        }
        curve(jade, 2.15f) {
            move(8.1f, 7.2f)
            bend(9.2f, 11.6f, 11.6f, 12.6f, 14.7f, 11f)
        }
        curve(umber, 1.8f) {
            move(10.7f, 6.7f)
            bend(11.5f, 9.4f, 13.6f, 10f, 15.3f, 8.9f)
        }
        curve(gold, 1.4f) {
            move(8f, 13.7f)
            bend(10.9f, 13.1f, 13.9f, 14.7f, 15f, 16.4f)
        }
    }

    private fun riceBowl() {
        form(rice) {
            move(4.3f, 12.1f)
            bend(5f, 10.3f, 6.5f, 9.3f, 8f, 9.6f)
            bend(8.2f, 7.4f, 10.8f, 6.9f, 12f, 8.1f)
            bend(14.2f, 6.9f, 16.6f, 8.3f, 16.6f, 9.7f)
            bend(18.5f, 9.6f, 19.6f, 11f, 19.7f, 12.1f)
            close()
        }
        line(8.4f, 10.2f, 9.6f, 9.8f, gold, 1.1f)
        line(13.1f, 10.2f, 14.3f, 9.8f, gold, 1.1f)
        bowlFront(teal)
    }
}
