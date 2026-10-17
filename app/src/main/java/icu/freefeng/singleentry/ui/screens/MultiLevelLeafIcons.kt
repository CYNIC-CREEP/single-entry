package icu.freefeng.singleentry.ui.screens

import android.graphics.Paint as AndroidPaint
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import icu.freefeng.singleentry.data.MultiExpenseItem
import icu.freefeng.singleentry.data.allMultiExpenseItems
import kotlin.math.absoluteValue

private data class LeafIconSpec(val kind: String, val variant: Int, val mark: String)

/** Original compact drawings whose subject is selected from the leaf itself. */
@Composable
internal fun MultiLevelLeafIcon(item: MultiExpenseItem, modifier: Modifier = Modifier) {
    val spec = leafIconSpec(item)
    val accent = multiLeafAccent(item)
    val ink = Color(0xFF39444D)
    val pale = accent.copy(alpha = .16f)
    Canvas(modifier) {
        val u = size.minDimension / 24f
        val ox = (size.width - size.minDimension) / 2f
        val oy = (size.height - size.minDimension) / 2f
        fun p(x: Float, y: Float) = Offset(ox + x * u, oy + y * u)
        fun s(w: Float, h: Float) = Size(w * u, h * u)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Color = ink, width: Float = 1.35f) =
            drawLine(color, p(x1, y1), p(x2, y2), width * u, StrokeCap.Round)
        fun circle(x: Float, y: Float, r: Float, color: Color = accent, stroke: Boolean = false) =
            drawCircle(color, r * u, p(x, y), style = if (stroke) Stroke(1.25f * u) else Fill)
        fun rect(x: Float, y: Float, w: Float, h: Float, color: Color = pale, radius: Float = 1.5f, stroke: Boolean = false) =
            drawRoundRect(color, p(x, y), s(w, h), CornerRadius(radius * u), style = if (stroke) Stroke(1.25f * u) else Fill)
        fun arc(start: Float, sweep: Float, x: Float, y: Float, w: Float, h: Float, color: Color = ink, width: Float = 1.3f) =
            drawArc(color, start, sweep, false, p(x, y), s(w, h), style = Stroke(width * u, cap = StrokeCap.Round))
        fun text(value: String, x: Float, y: Float, textSize: Float = 4.8f) {
            val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.rgb(52, 62, 70)
                textAlign = AndroidPaint.Align.CENTER
                this.textSize = textSize * u
                typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            }
            drawContext.canvas.nativeCanvas.drawText(value, p(x,y).x, p(x,y).y, paint)
        }
        fun labelBadge(value: String) {
            rect(3.5f, 4.5f, 17f, 15f, accent.copy(alpha = .14f), 3f)
            rect(3.5f, 4.5f, 17f, 15f, accent, 3f, true)
            val size = when {
                value.length <= 2 -> 5.5f
                value.length == 3 -> 4.5f
                value.length == 4 -> 3.8f
                else -> 3.5f
            }
            text(value, 12f, 14.1f, size)
        }
        fun bowl(noodles: Boolean = false, wide: Boolean = false) {
            arc(0f, 180f, if (wide) 3f else 5f, 8f, if (wide) 18f else 14f, 11f, accent, 1.5f)
            line(if (wide) 4f else 6f, 13f, if (wide) 20f else 18f, 13f)
            if (noodles) {
                line(8f, 5f, 8.8f, 12f, accent); line(12f, 4f, 12f, 12f, accent); line(16f, 5f, 15.2f, 12f, accent)
            } else {
                arc(190f, 160f, 7f, 6f, 10f, 7f, ink)
            }
        }
        fun bottle(pump: Boolean = false) {
            rect(8f, 7f, 8f, 13f, pale, 2f, true)
            rect(10f, 4f, 4f, 4f, accent.copy(alpha=.42f), .8f, true)
            if (pump) { line(12f,4f,12f,2.5f); line(12f,2.5f,16f,2.5f) }
            line(10f,13f,14f,13f,accent)
        }
        fun ticket() {
            val path = Path().apply {
                moveTo(p(4f,7f).x,p(4f,7f).y); lineTo(p(20f,7f).x,p(20f,7f).y)
                lineTo(p(20f,10f).x,p(20f,10f).y); cubicTo(p(17f,10f).x,p(17f,10f).y,p(17f,14f).x,p(17f,14f).y,p(20f,14f).x,p(20f,14f).y)
                lineTo(p(20f,17f).x,p(20f,17f).y); lineTo(p(4f,17f).x,p(4f,17f).y)
                lineTo(p(4f,14f).x,p(4f,14f).y); cubicTo(p(7f,14f).x,p(7f,14f).y,p(7f,10f).x,p(7f,10f).y,p(4f,10f).x,p(4f,10f).y); close()
            }
            drawPath(path,pale); drawPath(path,ink,style=Stroke(1.25f*u)); line(12f,8.5f,12f,15.5f,accent)
        }
        fun genericBadge(body: String = spec.kind) {
            when (body) {
                "fruit" -> { circle(12f,13f,6f,pale,true); line(12f,7f,14f,4f,accent); arc(190f,130f,12f,3f,6f,5f,accent) }
                "meat" -> { circle(11f,12f,6f,pale,true); circle(12f,12f,2.1f,accent.copy(alpha=.45f)); line(16f,8f,20f,4f); circle(20f,4f,1.2f,pale,true) }
                "fish" -> { val q=Path().apply{moveTo(p(4f,12f).x,p(4f,12f).y);cubicTo(p(8f,5f).x,p(8f,5f).y,p(17f,7f).x,p(17f,7f).y,p(19f,12f).x,p(19f,12f).y);cubicTo(p(17f,17f).x,p(17f,17f).y,p(8f,19f).x,p(8f,19f).y,p(4f,12f).x,p(4f,12f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.2f*u));circle(15f,11f,.8f,accent);line(4f,12f,1.5f,8f);line(4f,12f,1.5f,16f) }
                "vegetable" -> { line(12f,8f,12f,20f,accent); arc(180f,180f,4f,4f,8f,8f,ink); arc(180f,180f,12f,4f,8f,8f,ink); arc(0f,180f,6f,10f,12f,9f,accent) }
                "bag" -> { rect(6f,5f,12f,15f,pale,2f,true); arc(180f,180f,9f,2f,6f,7f,accent); line(9f,12f,15f,12f) }
                "paper" -> { rect(6f,4f,12f,16f,Color(0xFFF8F9FA),1f,true); line(9f,8f,15f,8f,accent); line(9f,12f,15f,12f); line(9f,16f,13f,16f) }
                "jar" -> { rect(7f,7f,10f,13f,pale,2f,true); rect(6.5f,4f,11f,4f,accent.copy(alpha=.35f),1f,true); line(9f,13f,15f,13f) }
                "tool" -> { line(5f,19f,18f,6f,accent,2.3f); arc(80f,220f,13f,2f,8f,8f,ink,1.8f); circle(6f,18f,2f,pale,true) }
                "appliance" -> { rect(6f,3f,12f,18f,pale,2f,true); line(6f,10f,18f,10f,accent); circle(15f,7f,.8f,accent); line(9f,13f,9f,18f) }
                "furniture" -> { rect(5f,10f,14f,7f,pale,2f,true); line(7f,17f,6f,21f); line(17f,17f,18f,21f); rect(7f,6f,10f,6f,accent.copy(alpha=.22f),2f,true) }
                "shirt" -> { val q=Path().apply{moveTo(p(8f,5f).x,p(8f,5f).y);lineTo(p(3f,9f).x,p(3f,9f).y);lineTo(p(6f,13f).x,p(6f,13f).y);lineTo(p(8f,11f).x,p(8f,11f).y);lineTo(p(8f,20f).x,p(8f,20f).y);lineTo(p(16f,20f).x,p(16f,20f).y);lineTo(p(16f,11f).x,p(16f,11f).y);lineTo(p(18f,13f).x,p(18f,13f).y);lineTo(p(21f,9f).x,p(21f,9f).y);lineTo(p(16f,5f).x,p(16f,5f).y);cubicTo(p(15f,8f).x,p(15f,8f).y,p(9f,8f).x,p(9f,8f).y,p(8f,5f).x,p(8f,5f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.2f*u)) }
                "shoe" -> { val q=Path().apply{moveTo(p(4f,15f).x,p(4f,15f).y);lineTo(p(9f,15f).x,p(9f,15f).y);lineTo(p(12f,8f).x,p(12f,8f).y);cubicTo(p(15f,13f).x,p(15f,13f).y,p(19f,14f).x,p(19f,14f).y,p(21f,16f).x,p(21f,16f).y);lineTo(p(20f,19f).x,p(20f,19f).y);lineTo(p(5f,19f).x,p(5f,19f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.25f*u));line(10f,14f,15f,15f,accent) }
                "cosmetic" -> { rect(8f,8f,8f,12f,pale,1.5f,true); rect(10f,4f,4f,5f,accent.copy(alpha=.5f),.8f,true); line(9f,13f,15f,13f,accent) }
                "accessory" -> { circle(12f,13f,6f,pale,true); circle(12f,13f,3.5f,Color.Transparent,true); circle(12f,5f,1.6f,accent) }
                "vehicle" -> { rect(4f,9f,16f,7f,pale,2f,true); circle(8f,18f,1.6f,accent);circle(17f,18f,1.6f,accent);line(7f,9f,9f,5f);line(9f,5f,15f,5f);line(15f,5f,17f,9f) }
                "hotel" -> { rect(4f,6f,16f,13f,pale,1.5f,true); line(8f,6f,8f,19f,accent); line(12f,10f,17f,10f); line(12f,14f,17f,14f) }
                "device" -> { rect(7f,3f,10f,18f,pale,2f,true); line(9f,6f,15f,6f,accent);circle(12f,18f,.8f,accent) }
                "cable" -> { arc(20f,250f,4f,5f,16f,14f,accent,1.8f);rect(3f,5f,5f,4f,pale,1f,true);rect(16f,15f,5f,4f,pale,1f,true) }
                "printer" -> { rect(5f,8f,14f,9f,pale,2f,true);rect(8f,3f,8f,7f,Color(0xFFF8F9FA),1f,true);rect(8f,14f,8f,7f,accent.copy(alpha=.25f),1f,true) }
                "medical" -> { arc(180f,180f,5f,3f,8f,10f,accent,1.8f);line(5f,8f,5f,14f);line(13f,8f,13f,14f);arc(0f,180f,5f,10f,8f,8f);line(9f,18f,17f,18f);circle(19f,17f,2f,pale,true) }
                "medicine" -> { rect(4f,8f,16f,8f,pale,4f,true);line(12f,8f,12f,16f,accent);line(7f,10f,10f,13f) }
                "fitness" -> { line(7f,12f,17f,12f,accent,2f);line(5f,8f,5f,16f,ink,2f);line(19f,8f,19f,16f,ink,2f);line(8f,9f,8f,15f);line(16f,9f,16f,15f) }
                "house" -> { val q=Path().apply{moveTo(p(3f,11f).x,p(3f,11f).y);lineTo(p(12f,3f).x,p(12f,3f).y);lineTo(p(21f,11f).x,p(21f,11f).y)};drawPath(q,ink,style=Stroke(1.4f*u,cap=StrokeCap.Round));rect(6f,10f,12f,10f,pale,1f,true);rect(10f,14f,4f,6f,accent.copy(alpha=.5f),.5f) }
                "gift" -> { rect(5f,9f,14f,11f,pale,1.5f,true);rect(4f,7f,16f,4f,accent.copy(alpha=.3f),1f,true);line(12f,7f,12f,20f,accent);arc(180f,180f,6f,3f,6f,6f);arc(180f,180f,12f,3f,6f,6f) }
                "game" -> { rect(4f,8f,16f,9f,pale,4f,true);line(7f,12.5f,11f,12.5f);line(9f,10.5f,9f,14.5f);circle(15f,11f,1f,accent);circle(17.5f,14f,1f,accent) }
                "book" -> { rect(4f,5f,8f,15f,pale,1f,true);rect(12f,5f,8f,15f,accent.copy(alpha=.15f),1f,true);line(12f,6f,12f,20f,accent);line(6f,9f,10f,9f);line(14f,9f,18f,9f) }
                "pen" -> { line(5f,19f,17f,7f,accent,2.8f);val q=Path().apply{moveTo(p(17f,7f).x,p(17f,7f).y);lineTo(p(20f,4f).x,p(20f,4f).y);lineTo(p(21f,8f).x,p(21f,8f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.1f*u)) }
                "pet" -> { circle(12f,14f,4.2f,pale,true);circle(7f,8f,2f,accent.copy(alpha=.5f));circle(11f,6.5f,2f,accent.copy(alpha=.5f));circle(15f,6.8f,2f,accent.copy(alpha=.5f));circle(18f,9f,1.9f,accent.copy(alpha=.5f)) }
                "money" -> { circle(12f,12f,7f,pale,true);line(12f,6f,12f,18f,accent);arc(90f,180f,8.5f,7f,7f,5f);arc(270f,180f,8.5f,12f,7f,5f) }
                "cloud" -> { circle(9f,13f,4f,pale);circle(14f,10f,5f,pale);circle(18f,14f,3.5f,pale);line(6f,17f,20f,17f,accent);line(12f,8f,12f,16f);line(9f,11f,12f,8f);line(15f,11f,12f,8f) }
                else -> { circle(12f,12f,7f,pale,true);circle(9f,10f,1.2f,accent);circle(15f,10f,1.2f,accent);arc(0f,180f,8f,11f,8f,6f,ink) }
            }
        }

        when (spec.kind) {
            "cold_dish" -> {
                drawOval(pale, p(3f, 10f), s(18f, 10f))
                drawOval(ink, p(3f, 10f), s(18f, 10f), style = Stroke(1.3f * u))
                repeat(4) { i -> line(6f + i * 3f, 13f, 8f + i * 3f, 16f, Color(0xFF73A76A), 2f) }
                circle(8f, 11f, 1.1f, accent); circle(16f, 12f, 1.1f, accent)
            }
            "rice" -> { bowl(); circle(9f,9f,1f,accent); circle(13f,8f,1f,accent); line(16f,7f,18f,5f) }
            "pot" -> { rect(5f,7f,14f,12f,pale,2f,true);line(3f,11f,5f,11f);line(19f,11f,21f,11f);arc(180f,180f,8f,3f,8f,7f,accent);circle(12f,3f,.8f,accent) }
            "wok" -> { arc(0f,180f,3f,7f,15f,12f,accent,1.6f);line(17f,13f,22f,8f,ink,2f);circle(8f,11f,1f,accent);circle(12f,9f,1f,accent) }
            "sushi" -> { circle(8f,11f,4f,pale,true);circle(8f,11f,1.5f,accent);rect(13f,7f,6f,9f,accent.copy(alpha=.25f),1f,true);line(13f,10f,19f,10f) }
            "noodles" -> { bowl(true, spec.variant % 2 == 0); if (spec.variant % 3 == 0) circle(12f,8f,1.2f,accent) else line(6f,5f,18f,4f,accent) }
            "hotpot" -> { rect(4f,8f,16f,10f,pale,3f,true);line(2f,11f,4f,11f);line(20f,11f,22f,11f);line(12f,4f,12f,9f,accent);arc(180f,180f,8f,2f,8f,5f) }
            in mealExtensionIconKinds -> drawMealExtensionIcon(spec.kind, accent, ink)
            "oden" -> {
                rect(4f,12f,16f,8f,Color(0xFFFFE7A8).copy(alpha=.48f),2f,true)
                line(7f,4f,7f,15f,ink,1.2f); line(12f,3f,12f,15f,ink,1.2f); line(17f,4f,17f,15f,ink,1.2f)
                circle(7f,8f,2.3f,Color(0xFFE5A36D),true)
                val triangle = Path().apply { moveTo(p(9.5f,10f).x,p(9.5f,10f).y);lineTo(p(12f,5f).x,p(12f,5f).y);lineTo(p(14.5f,10f).x,p(14.5f,10f).y);close() }
                drawPath(triangle,Color(0xFFF2D47E));drawPath(triangle,ink,style=Stroke(1f*u))
                rect(14.5f,6f,5f,4f,Color(0xFFF7F0DC),1f,true)
                arc(180f,180f,7f,17f,10f,4f,accent,1.2f)
            }
            "chicken" -> {
                val meat = Path().apply {
                    moveTo(p(5f, 8f).x, p(5f, 8f).y)
                    cubicTo(p(8f, 3f).x, p(8f, 3f).y, p(16f, 5f).x, p(16f, 5f).y, p(16f, 11f).x, p(16f, 11f).y)
                    cubicTo(p(16f, 16f).x, p(16f, 16f).y, p(9f, 18f).x, p(9f, 18f).y, p(5f, 14f).x, p(5f, 14f).y)
                    close()
                }
                drawPath(meat, Color(0xFFE7A15B)); drawPath(meat, ink, style = Stroke(1.25f * u))
                line(15f,14f,19f,18f,Color(0xFFF8FAFC),2.8f)
                circle(20f,19f,1.6f,Color(0xFFF8FAFC),true); circle(18.8f,20.2f,1.5f,Color(0xFFF8FAFC),true)
            }
            "skewer" -> { line(4f,20f,20f,4f,ink,1.5f);repeat(4){i->rect(7f+i*2.8f,14f-i*2.8f,3.5f,3.5f,if(i%2==0)accent.copy(alpha=.5f) else pale,.7f,true)} }
            "grill" -> { line(4f,10f,20f,10f,accent,2f);line(6f,14f,18f,14f);line(7f,10f,9f,20f);line(17f,10f,15f,20f);repeat(3){i->line(8f+i*4f,5f,7f+i*4f,9f,accent)} }
            "burger" -> { arc(180f,180f,5f,4f,14f,10f,accent);rect(5f,10f,14f,3f,pale,1f,true);line(6f,15f,18f,15f,accent,2f);arc(0f,180f,5f,12f,14f,8f) }
            "pizza" -> { val q=Path().apply{moveTo(p(5f,20f).x,p(5f,20f).y);lineTo(p(12f,3f).x,p(12f,3f).y);lineTo(p(20f,20f).x,p(20f,20f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.3f*u));arc(0f,180f,5f,16f,15f,7f,accent);circle(11f,11f,1.2f,accent);circle(15f,16f,1f,accent) }
            "fries" -> {
                repeat(5) { i -> rect(5.5f + i * 2.8f, 3f + (i % 2), 2.1f, 10f, Color(0xFFF5BF45), .45f, true) }
                val carton = Path().apply {
                    moveTo(p(5f,10f).x,p(5f,10f).y); lineTo(p(19f,10f).x,p(19f,10f).y)
                    lineTo(p(17f,21f).x,p(17f,21f).y); lineTo(p(7f,21f).x,p(7f,21f).y); close()
                }
                drawPath(carton, Color(0xFFE85B56)); drawPath(carton, ink, style=Stroke(1.2f*u))
                arc(0f,180f,8f,11f,8f,6f,Color(0xFFFFD36A),1.3f)
            }
            "cold_noodle" -> { rect(4f,9f,16f,9f,Color(0xFFE4B46A).copy(alpha=.55f),2f,true);line(6f,13f,18f,13f,accent,2f);repeat(3){i->line(7f+i*5f,7f,9f+i*4f,10f,Color(0xFF68A96B),1.5f)} }
            "wrap" -> { val q=Path().apply{moveTo(p(5f,6f).x,p(5f,6f).y);lineTo(p(19f,6f).x,p(19f,6f).y);lineTo(p(15f,21f).x,p(15f,21f).y);lineTo(p(9f,21f).x,p(9f,21f).y);close()};drawPath(q,Color(0xFFE8C98D));drawPath(q,ink,style=Stroke(1.2f*u));line(8f,10f,16f,10f,Color(0xFF70A76D),2f);circle(10f,8f,1f,Color(0xFFE36A56));circle(14f,8f,1f,Color(0xFFF2C14E)) }
            "hand_pancake" -> { repeat(3){i->circle(12f,14f-i*2f,6.8f-i*.5f,if(i==0)Color(0xFFE7B968) else pale,true)};line(7f,10f,17f,14f,Color(0xFF65A66C),1.6f);line(8f,14f,16f,9f,Color(0xFFE26755),1.4f) }
            "egg_pancake" -> { circle(12f,13f,8f,Color(0xFFE9C371),true);circle(12f,12f,3f,Color(0xFFF5B83D),true);line(6f,17f,18f,17f,accent) }
            "cut_cake" -> { val q=Path().apply{moveTo(p(5f,18f).x,p(5f,18f).y);lineTo(p(12f,5f).x,p(12f,5f).y);lineTo(p(20f,18f).x,p(20f,18f).y);close()};drawPath(q,Color(0xFFE9C37D));drawPath(q,ink,style=Stroke(1.2f*u));repeat(4){i->circle(10f+(i%2)*5f,11f+(i/2)*4f,1f,if(i%2==0)Color(0xFFB66B49) else accent)} }
            "flatbread" -> { circle(12f,13f,8f,Color(0xFFE6B565),true);repeat(7){i->circle(8f+(i%4)*2.6f,9f+(i/4)*5f,.55f,Color(0xFF8E633F))};arc(20f,120f,7f,7f,10f,10f,accent,1.4f) }
            "dumpling" -> { arc(180f,180f,4f,5f,16f,15f,accent,1.8f);line(5f,13f,19f,13f);repeat(5){i->line(7f+i*2.5f,9f,6f+i*3f,13f,ink,1f)} }
            "baozi" -> {
                val bun = Path().apply {
                    moveTo(p(12f, 5f).x, p(12f, 5f).y)
                    cubicTo(p(9.8f, 5.5f).x, p(9.8f, 5.5f).y, p(5f, 8.2f).x, p(5f, 8.2f).y, p(4.7f, 13.5f).x, p(4.7f, 13.5f).y)
                    cubicTo(p(4.3f, 19f).x, p(4.3f, 19f).y, p(8f, 21f).x, p(8f, 21f).y, p(12f, 21f).x, p(12f, 21f).y)
                    cubicTo(p(16f, 21f).x, p(16f, 21f).y, p(19.7f, 19f).x, p(19.7f, 19f).y, p(19.3f, 13.5f).x, p(19.3f, 13.5f).y)
                    cubicTo(p(19f, 8.2f).x, p(19f, 8.2f).y, p(14.2f, 5.5f).x, p(14.2f, 5.5f).y, p(12f, 5f).x, p(12f, 5f).y)
                    close()
                }
                drawPath(bun, Color(0xFFFFF4DE)); drawPath(bun, ink, style = Stroke(1.25f * u))
                repeat(6) { i ->
                    val endX = 7.2f + i * 1.9f
                    line(12f, 6.2f, endX, 11.2f, if (i % 2 == 0) accent else Color(0xFFD9A45A), .9f)
                }
                circle(12f, 5.8f, 1.35f, Color(0xFFE7B66B), true)
                arc(12f, 156f, 7f, 14f, 10f, 5f, Color(0xFFE8CFA5), .9f)
            }
            "mantou" -> {
                val q=Path().apply{moveTo(p(5f,16f).x,p(5f,16f).y);cubicTo(p(5f,7f).x,p(5f,7f).y,p(8f,5f).x,p(8f,5f).y,p(12f,5f).x,p(12f,5f).y);cubicTo(p(18f,5f).x,p(18f,5f).y,p(20f,10f).x,p(20f,10f).y,p(19f,17f).x,p(19f,17f).y);cubicTo(p(15f,20f).x,p(15f,20f).y,p(9f,20f).x,p(9f,20f).y,p(5f,16f).x,p(5f,16f).y);close()}
                drawPath(q,Color(0xFFFFF7E8));drawPath(q,ink,style=Stroke(1.2f*u));arc(15f,150f,8f,8f,8f,7f,accent,1f);line(7f,18f,18f,18f,Color(0xFFE5CDAA),1f)
            }
            "xiaolongbao" -> {
                rect(3f,13f,18f,7f,Color(0xFFD7A963).copy(alpha=.38f),2f,true);line(4f,16f,20f,16f,Color(0xFFB9813F),1f)
                listOf(7f,12f,17f).forEachIndexed { index,x ->
                    circle(x,11f,3.2f,Color(0xFFFFF2D8),true)
                    repeat(3){i->line(x,7.8f,x-2f+i*2f,10f,if(index==1)accent else Color(0xFFD8A761),.7f)}
                }
                arc(180f,180f,4f,17f,16f,5f,Color(0xFFB9813F),1.3f)
            }
            "cup" -> { val q=Path().apply{moveTo(p(6f,6f).x,p(6f,6f).y);lineTo(p(18f,6f).x,p(18f,6f).y);lineTo(p(16f,20f).x,p(16f,20f).y);lineTo(p(8f,20f).x,p(8f,20f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.25f*u));line(14f,8f,18f,3f,accent);repeat(if(spec.variant%2==0)3 else 2){i->circle(10f+i*3f,14f+(i%2)*2f,.8f,accent)} }
            "mug" -> { rect(5f,7f,12f,11f,pale,2f,true);arc(270f,180f,14f,8f,7f,8f,accent);repeat(2){i->arc(180f,120f,8f+i*4f,2f,3f,6f,ink)} }
            "can" -> { rect(8f,3f,8f,18f,pale,2f,true);line(9f,6f,15f,6f);line(9f,18f,15f,18f);line(9f,14f,15f,8f,accent,2f) }
            "bottle" -> bottle()
            "coconut" -> { circle(12f,13f,7f,pale,true);line(12f,6f,15f,2f,accent);line(15f,2f,18f,2f);arc(180f,180f,8f,9f,8f,6f,ink) }
            "cake" -> { rect(5f,10f,14f,9f,pale,1f,true);line(5f,14f,19f,14f,accent);line(12f,10f,12f,5f);circle(12f,4f,1.3f,accent) }
            "bread" -> { arc(180f,180f,4f,4f,16f,12f,accent);rect(4f,10f,16f,9f,pale,3f,true);repeat(3){i->arc(190f,100f,7f+i*4f,8f,3f,5f,ink,1f)} }
            "cookie" -> { circle(12f,12f,7f,pale,true);repeat(5){i->circle(8f+(i%3)*4f,8f+(i/3)*6f,.8f,accent)} }
            "icecream" -> { val q=Path().apply{moveTo(p(7f,10f).x,p(7f,10f).y);lineTo(p(17f,10f).x,p(17f,10f).y);lineTo(p(12f,21f).x,p(12f,21f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.2f*u));circle(9f,8f,4f,accent.copy(alpha=.4f));circle(14f,7f,4f,accent.copy(alpha=.55f)) }
            "milk_carton" -> { val q=Path().apply{moveTo(p(7f,7f).x,p(7f,7f).y);lineTo(p(10f,3f).x,p(10f,3f).y);lineTo(p(17f,6f).x,p(17f,6f).y);lineTo(p(17f,21f).x,p(17f,21f).y);lineTo(p(7f,21f).x,p(7f,21f).y);close()};drawPath(q,Color(0xFFF8FAFC));drawPath(q,ink,style=Stroke(1.2f*u));line(10f,3f,10f,7f,accent);line(7f,8f,17f,8f,accent);circle(12f,14f,2f,accent.copy(alpha=.4f)) }
            "milk_case" -> { rect(3f,7f,18f,13f,Color(0xFFFFF7DB),1.5f,true);repeat(3){i->rect(5f+i*5f,4f,4f,12f,Color(0xFFF8FAFC),.8f,true)};line(4f,10f,20f,10f,accent,1.4f);rect(7f,12f,10f,6f,Color(0xFFFFE7A0),1f,true);text("牛奶",12f,16.6f,4.1f) }
            "yogurt" -> { arc(180f,180f,5f,4f,14f,7f,accent);val q=Path().apply{moveTo(p(6f,8f).x,p(6f,8f).y);lineTo(p(18f,8f).x,p(18f,8f).y);lineTo(p(16f,20f).x,p(16f,20f).y);lineTo(p(8f,20f).x,p(8f,20f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.2f*u));line(17f,7f,20f,3f,accent);circle(12f,14f,1.5f,accent.copy(alpha=.5f)) }
            "soy" -> { bottle();circle(6f,16f,2.2f,accent.copy(alpha=.45f));circle(4f,12.5f,1.8f,accent.copy(alpha=.32f));arc(180f,170f,3f,8f,6f,6f,ink,1f) }
            "drink_box" -> { rect(6f,5f,12f,16f,Color(0xFFF8FAFC),1f,true);line(6f,9f,18f,9f,accent);line(14f,6f,18f,2f,accent,1.8f);circle(12f,14f,2.5f,accent.copy(alpha=.35f)) }
            "chips" -> { val q=Path().apply{moveTo(p(6f,3f).x,p(6f,3f).y);lineTo(p(18f,3f).x,p(18f,3f).y);lineTo(p(17f,21f).x,p(17f,21f).y);lineTo(p(7f,21f).x,p(7f,21f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.2f*u));arc(20f,300f,8f,8f,8f,8f,accent,1.7f);line(7f,6f,17f,6f);line(8f,18f,16f,18f) }
            "chocolate" -> { rect(5f,4f,14f,17f,accent.copy(alpha=.34f),1.5f,true);repeat(3){c->repeat(4){r->rect(6f+c*4.3f,5f+r*3.8f,3.2f,2.8f,Color(0xFF8A5A43).copy(alpha=.42f),.5f,true)}} }
            "spicy_sticks" -> { rect(5f,5f,14f,16f,pale,2f,true);repeat(3){i->line(8f+i*4f,17f,7f+i*4f,8f,Color(0xFFE0523D),2.2f)};val flame=Path().apply{moveTo(p(17f,9f).x,p(17f,9f).y);cubicTo(p(21f,6f).x,p(21f,6f).y,p(17f,3f).x,p(17f,3f).y,p(19f,2f).x,p(19f,2f).y)};drawPath(flame,accent,style=Stroke(1.4f*u,cap=StrokeCap.Round)) }
            "candy" -> { rotate(-8f,p(12f,12f)){rect(7f,8f,10f,8f,Color(0xFFF29AC1),3.5f,true);val l=Path().apply{moveTo(p(7f,9f).x,p(7f,9f).y);lineTo(p(2f,6f).x,p(2f,6f).y);lineTo(p(3f,13f).x,p(3f,13f).y);lineTo(p(7f,15f).x,p(7f,15f).y);close()};drawPath(l,Color(0xFFFFC7DF));drawPath(l,ink,style=Stroke(1f*u));val r=Path().apply{moveTo(p(17f,9f).x,p(17f,9f).y);lineTo(p(22f,6f).x,p(22f,6f).y);lineTo(p(21f,14f).x,p(21f,14f).y);lineTo(p(17f,15f).x,p(17f,15f).y);close()};drawPath(r,Color(0xFFFFC7DF));drawPath(r,ink,style=Stroke(1f*u));circle(12f,12f,1.5f,Color(0xFFFFF1A8))} }
            "nuts" -> { circle(9f,10f,4f,pale,true);circle(14f,14f,4.5f,accent.copy(alpha=.25f),true);line(7f,8f,11f,12f);line(12f,11f,16f,16f);arc(190f,160f,5f,5f,8f,9f,accent,1f) }
            "noodle_cup" -> { val q=Path().apply{moveTo(p(5f,8f).x,p(5f,8f).y);lineTo(p(19f,8f).x,p(19f,8f).y);lineTo(p(17f,20f).x,p(17f,20f).y);lineTo(p(7f,20f).x,p(7f,20f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.2f*u));line(4f,8f,20f,8f,accent,1.8f);repeat(3){i->arc(170f,120f,7f+i*3.5f,2f,3f,7f,accent,1f)} }
            "dry_noodle" -> { rect(5f,4f,14f,16f,Color(0xFFF8FAFC),1.5f,true);repeat(4){i->arc(180f,180f,7f,7f+i*2.6f,10f,3f,if(i%2==0)accent else ink,1f)};line(6f,6f,18f,6f,accent) }
            "self_hotpot" -> { rect(4f,7f,16f,10f,pale,3f,true);line(2f,11f,4f,11f);line(20f,11f,22f,11f);line(6f,17f,18f,17f,accent,2f);repeat(3){i->arc(170f,130f,7f+i*4f,17f,3f,5f,Color(0xFFE05B44),1.2f)} }
            "food_can" -> { rect(7f,4f,10f,17f,pale,2f,true);arc(180f,180f,7f,2f,10f,5f,ink);arc(0f,180f,7f,18f,10f,5f,ink);line(9f,12f,15f,12f,accent) }
            "ham_sausage" -> { rotate(-18f,p(12f,12f)){repeat(2){i->rect(3f,7f+i*6f,18f,4.5f,Color(0xFFE88776),2.2f,true);line(3f,9f+i*6f,1f,7f+i*6f,Color(0xFFC5524E));line(21f,9f+i*6f,23f,11f+i*6f,Color(0xFFC5524E))}} }
            "luncheon_meat" -> { repeat(3){i->rect(5f+i*2f,5f+i*4f,14f,7f,Color(0xFFE58B7D),2f,true);circle(9f+i*2f,8f+i*4f,.7f,Color(0xFFF7C1B8));circle(15f+i*2f,9f+i*4f,.6f,Color(0xFFF7C1B8))} }
            "rice_balls" -> { bowl();repeat(4){i->circle(8f+(i%3)*4f,10f+(i/3)*3f,1.8f,Color(0xFFF8FAFC),true)} }
            "pancake" -> { repeat(3){i->arc(0f,180f,5f,7f+i*3.2f,14f,7f,if(i==0)accent else ink,1.4f)};circle(12f,7f,1.8f,accent.copy(alpha=.45f)) }
            "tissue_box" -> { rect(4f,9f,16f,10f,pale,2f,true);val q=Path().apply{moveTo(p(9f,10f).x,p(9f,10f).y);cubicTo(p(7f,4f).x,p(7f,4f).y,p(15f,3f).x,p(15f,3f).y,p(14f,10f).x,p(14f,10f).y);close()};drawPath(q,Color(0xFFF8FAFC));drawPath(q,accent,style=Stroke(1.1f*u));line(7f,14f,17f,14f) }
            "sanitary_pad" -> { rect(8f,3f,8f,18f,Color(0xFFF8FAFC),4f,true);rect(10f,7f,4f,10f,accent.copy(alpha=.25f),2f,true);line(8f,10f,5f,8f,accent);line(16f,14f,19f,16f,accent) }
            "wet_wipe" -> { rect(4f,7f,16f,12f,pale,3f,true);rect(8f,5f,8f,7f,Color(0xFFF8FAFC),1.5f,true);line(9f,9f,15f,9f,accent) }
            "trash_bag" -> { val q=Path().apply{moveTo(p(9f,5f).x,p(9f,5f).y);lineTo(p(15f,5f).x,p(15f,5f).y);lineTo(p(19f,19f).x,p(19f,19f).y);lineTo(p(5f,19f).x,p(5f,19f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.2f*u));line(9f,5f,7f,2f,accent);line(15f,5f,17f,2f,accent);line(7f,13f,17f,13f) }
            "cling_wrap" -> { circle(7f,12f,4f,pale,true);circle(7f,12f,1.5f,Color(0xFFF8FAFC),true);rect(7f,8f,13f,8f,accent.copy(alpha=.18f),1f,true);line(19f,8f,21f,6f,accent);line(19f,16f,21f,18f,accent) }
            "shaker" -> { rect(8f,7f,8f,13f,pale,2f,true);rect(7f,4f,10f,5f,Color(0xFFF8FAFC),2f,true);repeat(3){i->circle(9.5f+i*2.5f,6f,.45f,ink)} }
            "sauce_label_bottle", "oil_label_bottle" -> { rect(7f,6f,10f,15f,if(spec.kind=="oil_label_bottle")Color(0xFFFFD96A).copy(alpha=.34f) else Color(0xFF8A5238).copy(alpha=.22f),2.2f,true);rect(9f,2f,6f,5f,accent.copy(alpha=.42f),1f,true);rect(8.3f,10f,7.4f,7f,Color(0xFFFFFAEE),1f,true);text(spec.mark,12f,15.2f,5f) }
            "dairy_label_jar" -> { rect(5f,7f,14f,13f,Color(0xFFFFF1B8),3f,true);rect(4f,5f,16f,5f,accent.copy(alpha=.4f),2f,true);text(spec.mark,12f,16f,5.2f) }
            "peppercorn" -> { repeat(9){i->val x=6f+(i%3)*5.5f;val y=7f+(i/3)*5.3f;circle(x,y,1.5f,Color(0xFF8C5546));circle(x-.4f,y-.5f,.35f,Color(0xFF3F342F))};line(5f,20f,19f,4f,Color(0xFF6B8E55),1f) }
            "star_anise" -> { repeat(8){i->val a=i*Math.PI/4;val q=Path().apply{moveTo(p(12f,12f).x,p(12f,12f).y);lineTo(p(12f+(kotlin.math.cos(a)*9f).toFloat(),12f+(kotlin.math.sin(a)*9f).toFloat()).x,p(12f+(kotlin.math.cos(a)*9f).toFloat(),12f+(kotlin.math.sin(a)*9f).toFloat()).y);lineTo(p(12f+(kotlin.math.cos(a+.34)*4f).toFloat(),12f+(kotlin.math.sin(a+.34)*4f).toFloat()).x,p(12f+(kotlin.math.cos(a+.34)*4f).toFloat(),12f+(kotlin.math.sin(a+.34)*4f).toFloat()).y);close()};drawPath(q,Color(0xFF9A5A3D))};circle(12f,12f,2f,Color(0xFF6E3C2D)) }
            "bay_leaf" -> { val q=Path().apply{moveTo(p(5f,19f).x,p(5f,19f).y);cubicTo(p(4f,7f).x,p(4f,7f).y,p(13f,2f).x,p(13f,2f).y,p(20f,4f).x,p(20f,4f).y);cubicTo(p(21f,11f).x,p(21f,11f).y,p(15f,20f).x,p(15f,20f).y,p(5f,19f).x,p(5f,19f).y);close()};drawPath(q,Color(0xFF87A95A));drawPath(q,ink,style=Stroke(1f*u));line(6f,18f,18f,5f,Color(0xFF51713D),1.3f);repeat(4){i->line(9f+i*2f,14f-i*2f,7f+i*2f,10f-i*2f,Color(0xFF668448),.7f)} }
            "cinnamon" -> { rotate(-20f,p(12f,12f)){repeat(2){i->rect(4f,6f+i*7f,16f,5f,Color(0xFFB7784F),2.5f,true);circle(5.5f,8.5f+i*7f,1.3f,Color(0xFF6E4334),true);circle(18.5f,8.5f+i*7f,1.3f,Color(0xFF6E4334),true)}} }
            "apple" -> { val q=Path().apply{moveTo(p(12f,8f).x,p(12f,8f).y);cubicTo(p(8f,5f).x,p(8f,5f).y,p(4f,8f).x,p(4f,8f).y,p(5f,14f).x,p(5f,14f).y);cubicTo(p(6f,20f).x,p(6f,20f).y,p(10f,21f).x,p(10f,21f).y,p(12f,19f).x,p(12f,19f).y);cubicTo(p(14f,21f).x,p(14f,21f).y,p(18f,20f).x,p(18f,20f).y,p(19f,14f).x,p(19f,14f).y);cubicTo(p(20f,8f).x,p(20f,8f).y,p(16f,5f).x,p(16f,5f).y,p(12f,8f).x,p(12f,8f).y);close()};drawPath(q,Color(0xFFE86158).copy(alpha=.72f));drawPath(q,ink,style=Stroke(1.2f*u));line(12f,8f,13.5f,3.5f,ink,1.5f);val leaf=Path().apply{moveTo(p(13f,5f).x,p(13f,5f).y);cubicTo(p(16f,1f).x,p(16f,1f).y,p(20f,3f).x,p(20f,3f).y,p(14f,7f).x,p(14f,7f).y);close()};drawPath(leaf,Color(0xFF58A46F));drawPath(leaf,ink,style=Stroke(.8f*u)) }
            "banana" -> { arc(10f,150f,4f,5f,16f,14f,Color(0xFFE7B84B),3f);arc(5f,145f,6f,4f,14f,11f,ink,1f) }
            "watermelon" -> { arc(180f,180f,4f,4f,16f,16f,Color(0xFF52A46C),2.2f);line(4f,12f,20f,12f,Color(0xFFE36563),2f);repeat(3){i->circle(8f+i*4f,9f,.6f,ink)} }
            "grapes" -> { repeat(6){i->circle(9f+(i%3)*3f,9f+(i/3)*4f,2f,Color(0xFF8C65B7).copy(alpha=.6f),true)};line(12f,7f,14f,3f,Color(0xFF55A66B)) }
            "mango" -> { val q=Path().apply{moveTo(p(7f,19f).x,p(7f,19f).y);cubicTo(p(2f,9f).x,p(2f,9f).y,p(9f,2f).x,p(9f,2f).y,p(17f,6f).x,p(17f,6f).y);cubicTo(p(22f,13f).x,p(22f,13f).y,p(15f,21f).x,p(15f,21f).y,p(7f,19f).x,p(7f,19f).y);close()};drawPath(q,Color(0xFFE8A94C).copy(alpha=.55f));drawPath(q,ink,style=Stroke(1.1f*u));arc(180f,120f,12f,2f,7f,6f,Color(0xFF55A66B)) }
            "strawberry" -> { val q=Path().apply{moveTo(p(5f,8f).x,p(5f,8f).y);cubicTo(p(5f,18f).x,p(5f,18f).y,p(12f,22f).x,p(12f,22f).y,p(19f,8f).x,p(19f,8f).y);close()};drawPath(q,Color(0xFFE65D5D).copy(alpha=.6f));drawPath(q,ink,style=Stroke(1.1f*u));repeat(5){i->circle(8f+(i%3)*4f,11f+(i/3)*4f,.5f,Color(0xFFFFE58A))};arc(180f,180f,7f,3f,10f,7f,Color(0xFF55A66B),1.8f) }
            "shrimp" -> { val q=Path().apply{moveTo(p(19f,7f).x,p(19f,7f).y);cubicTo(p(12f,2f).x,p(12f,2f).y,p(5f,7f).x,p(5f,7f).y,p(7f,14f).x,p(7f,14f).y);cubicTo(p(9f,20f).x,p(9f,20f).y,p(17f,19f).x,p(17f,19f).y,p(17f,14f).x,p(17f,14f).y);cubicTo(p(17f,11f).x,p(17f,11f).y,p(13f,11f).x,p(13f,11f).y,p(12f,14f).x,p(12f,14f).y)};drawPath(q,Color(0xFFF08A77).copy(alpha=.58f),style=Stroke(3.2f*u,cap=StrokeCap.Round));drawPath(q,ink,style=Stroke(1f*u,cap=StrokeCap.Round));circle(17.5f,6.2f,.8f,ink);line(19f,7f,22f,4f,accent);line(19f,7f,23f,8f,accent);repeat(3){i->line(8f+i*3f,11f+i*1.3f,5f+i*2f,13f+i*2f,ink,.8f)} }
            "crab" -> { circle(12f,13f,5f,Color(0xFFE87562).copy(alpha=.55f),true);circle(9.5f,8f,1.1f,ink);circle(14.5f,8f,1.1f,ink);repeat(3){i->line(8f,12f+i*2f,3f,9f+i*4f,accent,1.5f);line(16f,12f+i*2f,21f,9f+i*4f,accent,1.5f)};arc(190f,230f,1f,4f,6f,7f,ink);arc(120f,230f,17f,4f,6f,7f,ink) }
            "shellfish" -> { val q=Path().apply{moveTo(p(4f,18f).x,p(4f,18f).y);cubicTo(p(3f,7f).x,p(3f,7f).y,p(10f,3f).x,p(10f,3f).y,p(12f,18f).x,p(12f,18f).y);cubicTo(p(14f,3f).x,p(14f,3f).y,p(21f,7f).x,p(21f,7f).y,p(20f,18f).x,p(20f,18f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.2f*u));repeat(4){i->line(12f,18f,6f+i*4f,7f+(i%2)*2f,accent,1f)} }
            "tofu" -> { val q=Path().apply{moveTo(p(5f,8f).x,p(5f,8f).y);lineTo(p(13f,4f).x,p(13f,4f).y);lineTo(p(20f,8f).x,p(20f,8f).y);lineTo(p(12f,12f).x,p(12f,12f).y);close()};drawPath(q,Color(0xFFFFF4D9));drawPath(q,ink,style=Stroke(1.1f*u));val front=Path().apply{moveTo(p(5f,8f).x,p(5f,8f).y);lineTo(p(12f,12f).x,p(12f,12f).y);lineTo(p(12f,20f).x,p(12f,20f).y);lineTo(p(5f,16f).x,p(5f,16f).y);close()};drawPath(front,accent.copy(alpha=.18f));drawPath(front,ink,style=Stroke(1.1f*u));val side=Path().apply{moveTo(p(12f,12f).x,p(12f,12f).y);lineTo(p(20f,8f).x,p(20f,8f).y);lineTo(p(20f,16f).x,p(20f,16f).y);lineTo(p(12f,20f).x,p(12f,20f).y);close()};drawPath(side,accent.copy(alpha=.28f));drawPath(side,ink,style=Stroke(1.1f*u));circle(10f,8f,.6f,accent) }
            "mushroom" -> { arc(180f,180f,4f,4f,16f,13f,accent,1.6f);val q=Path().apply{moveTo(p(9f,12f).x,p(9f,12f).y);cubicTo(p(9f,17f).x,p(9f,17f).y,p(7f,20f).x,p(7f,20f).y,p(12f,20f).x,p(12f,20f).y);cubicTo(p(17f,20f).x,p(17f,20f).y,p(15f,17f).x,p(15f,17f).y,p(15f,12f).x,p(15f,12f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.2f*u));repeat(3){i->circle(8f+i*4f,9f,.8f,accent.copy(alpha=.55f))} }
            "egg" -> { val q=Path().apply{moveTo(p(12f,3f).x,p(12f,3f).y);cubicTo(p(7f,3f).x,p(7f,3f).y,p(4f,12f).x,p(4f,12f).y,p(6f,17f).x,p(6f,17f).y);cubicTo(p(9f,23f).x,p(9f,23f).y,p(18f,21f).x,p(18f,21f).y,p(19f,15f).x,p(19f,15f).y);cubicTo(p(20f,9f).x,p(20f,9f).y,p(16f,3f).x,p(16f,3f).y,p(12f,3f).x,p(12f,3f).y);close()};drawPath(q,Color(0xFFFFFBED));drawPath(q,ink,style=Stroke(1.2f*u));circle(12f,14f,3.5f,Color(0xFFF4B63F)) }
            "toothpaste" -> { val q=Path().apply{moveTo(p(4f,8f).x,p(4f,8f).y);lineTo(p(17f,5f).x,p(17f,5f).y);lineTo(p(20f,17f).x,p(20f,17f).y);lineTo(p(7f,20f).x,p(7f,20f).y);close()};drawPath(q,Color(0xFFF8FAFC));drawPath(q,ink,style=Stroke(1.2f*u));rect(2f,7f,5f,5f,accent.copy(alpha=.45f),1f,true);val tooth=Path().apply{moveTo(p(11f,10f).x,p(11f,10f).y);cubicTo(p(8f,11f).x,p(8f,11f).y,p(10f,16f).x,p(10f,16f).y,p(12f,14f).x,p(12f,14f).y);cubicTo(p(14f,16f).x,p(14f,16f).y,p(17f,11f).x,p(17f,11f).y,p(14f,10f).x,p(14f,10f).y);close()};drawPath(tooth,accent.copy(alpha=.35f));drawPath(tooth,ink,style=Stroke(.8f*u)) }
            "toothbrush" -> { line(4f,18f,18f,6f,accent,2.3f);rect(16f,3f,5f,5f,pale,1f,true);repeat(3){i->line(17f+i*1.4f,4f,18f+i*1.2f,2f,ink,.8f)} }
            "square_soap" -> { rect(4f,7f,16f,12f,Color(0xFFE9D8B0),1.5f,true);rect(7f,10f,10f,6f,Color(0xFFFFF4D7),1f,true);line(8f,13f,16f,13f,accent,1f) }
            "rounded_soap" -> { rect(4f,8f,16f,10f,Color(0xFFF3B7C5).copy(alpha=.55f),5f,true);arc(180f,180f,8f,9f,8f,6f,Color(0xFFF8E7EF),1.3f);circle(18f,6f,1.6f,accent.copy(alpha=.3f),true);circle(20f,3.5f,.9f,accent.copy(alpha=.45f),true) }
            "knife" -> { val q=Path().apply{moveTo(p(3f,13f).x,p(3f,13f).y);lineTo(p(16f,5f).x,p(16f,5f).y);lineTo(p(18f,9f).x,p(18f,9f).y);lineTo(p(7f,15f).x,p(7f,15f).y);close()};drawPath(q,Color(0xFFE8EDF0));drawPath(q,ink,style=Stroke(1.1f*u));line(7f,15f,4f,20f,accent,3f) }
            "broom" -> { line(14f,3f,10f,15f,ink,2f);val q=Path().apply{moveTo(p(7f,13f).x,p(7f,13f).y);lineTo(p(13f,15f).x,p(13f,15f).y);lineTo(p(16f,21f).x,p(16f,21f).y);lineTo(p(4f,18f).x,p(4f,18f).y);close()};drawPath(q,accent.copy(alpha=.35f));drawPath(q,ink,style=Stroke(1.1f*u));repeat(3){i->line(7f+i*3f,15f,6f+i*4f,19f,accent,.8f)} }
            "storage" -> { rect(4f,7f,16f,13f,pale,2f,true);rect(3f,5f,18f,5f,accent.copy(alpha=.25f),1.2f,true);line(9f,13f,15f,13f,accent);line(12f,10f,12f,17f) }
            "hanger" -> { arc(190f,210f,9f,3f,7f,7f,accent);val q=Path().apply{moveTo(p(12f,9f).x,p(12f,9f).y);lineTo(p(3f,18f).x,p(3f,18f).y);lineTo(p(21f,18f).x,p(21f,18f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.3f*u)) }
            "scissors" -> { circle(7f,17f,3f,pale,true);circle(14f,17f,3f,pale,true);line(9f,15f,19f,4f,accent,1.8f);line(12f,15f,5f,5f,ink,1.8f) }
            "sewing" -> { circle(9f,13f,5f,pale,true);circle(9f,13f,2f,Color(0xFFF8FAFC),true);line(13f,9f,20f,3f,accent,1.2f);line(20f,3f,18f,13f,ink,1f);arc(40f,250f,13f,11f,8f,8f,accent,1f) }
            in applianceExtensionIconKinds -> drawApplianceExtensionIcon(spec.kind, accent, ink)
            "washer" -> { rect(5f,3f,14f,18f,pale,2f,true);circle(12f,13f,5f,Color(0xFFE6EEF5),true);circle(12f,13f,3f,accent.copy(alpha=.25f),true);circle(8f,6f,.8f,accent);line(11f,6f,16f,6f) }
            "television" -> { rect(3f,5f,18f,12f,Color(0xFFE7EDF5),2f,true);line(9f,21f,12f,17f);line(15f,21f,12f,17f);line(8f,21f,16f,21f,accent);line(7f,9f,17f,13f,accent,1f) }
            "aircon" -> { rect(3f,6f,18f,9f,pale,2f,true);line(5f,11f,19f,11f,accent);repeat(3){i->arc(180f,120f,6f+i*5f,13f,4f,7f,ink,1f)} }
            "rice_cooker" -> { rect(5f,8f,14f,11f,pale,4f,true);arc(180f,180f,7f,3f,10f,8f,accent);circle(12f,4f,.8f,accent);rect(9f,11f,6f,4f,Color(0xFFEAF0F3),1f,true) }
            "oven" -> { rect(4f,4f,16f,17f,pale,2f,true);circle(8f,7f,.8f,accent);circle(12f,7f,.8f,accent);circle(16f,7f,.8f,accent);rect(6f,10f,12f,8f,Color(0xFFE7EDF5),1f,true);line(8f,14f,16f,14f,accent) }
            "blender" -> { rect(8f,3f,8f,11f,Color(0xFFE8F2F2),1.5f,true);line(10f,6f,14f,11f,accent);rect(7f,14f,10f,7f,pale,2f,true);circle(12f,17f,.9f,accent) }
            "vacuum" -> { circle(10f,15f,5f,pale,true);circle(10f,15f,2f,accent.copy(alpha=.35f),true);arc(200f,130f,11f,4f,10f,14f,ink,1.8f);line(19f,6f,22f,3f,accent,2f);line(5f,19f,2f,21f,accent) }
            "humidifier" -> {
                rect(6f,7f,12f,13f,Color(0xFFE7F4F5),3f,true)
                rect(8f,4f,8f,5f,accent.copy(alpha=.22f),2f,true)
                val drop = Path().apply {
                    moveTo(p(12f,10f).x,p(12f,10f).y)
                    cubicTo(p(9f,13f).x,p(9f,13f).y,p(9.5f,16.5f).x,p(9.5f,16.5f).y,p(12f,16.5f).x,p(12f,16.5f).y)
                    cubicTo(p(14.5f,16.5f).x,p(14.5f,16.5f).y,p(15f,13f).x,p(15f,13f).y,p(12f,10f).x,p(12f,10f).y)
                    close()
                }
                drawPath(drop, accent.copy(alpha=.48f)); drawPath(drop, ink, style=Stroke(1f*u))
                repeat(2) { i -> arc(205f,105f,8f+i*4f,0f,4f,7f,accent,1.1f) }
            }
            "air_purifier" -> {
                rect(6f,3f,12f,18f,Color(0xFFF3F7F5),2f,true)
                repeat(4) { i -> line(8f,8f+i*2.2f,16f,8f+i*2.2f,accent,1f) }
                circle(12f,6f,1.1f,Color(0xFF79B890),true)
                arc(200f,110f,1f,7f,6f,9f,Color(0xFF79B890),1.3f)
                arc(20f,110f,17f,9f,6f,8f,Color(0xFF79B890),1.3f)
            }
            "other_furniture" -> {
                rect(4f,11f,16f,7f,accent.copy(alpha=.2f),2f,true)
                rect(6f,6f,12f,7f,Color(0xFFF5EFE9),2f,true)
                line(6f,18f,5f,21f); line(18f,18f,19f,21f)
                circle(9f,14f,.8f,accent); circle(12f,14f,.8f,accent); circle(15f,14f,.8f,accent)
            }
            "other_appliance" -> {
                rect(5f,4f,14f,16f,Color(0xFFF0F3F6),3f,true)
                circle(12f,11f,4.3f,accent.copy(alpha=.16f),true)
                line(8.5f,13f,15.5f,9f,accent,1.4f)
                line(8.5f,9f,15.5f,13f,accent,1.4f)
                circle(12f,11f,1.1f,accent)
                line(17f,3f,20f,1f,ink,1.4f); line(20f,1f,22f,3f,ink,1.4f)
            }
            "bed" -> { rect(3f,10f,18f,8f,pale,1.5f,true);rect(4f,7f,7f,5f,Color(0xFFF8FAFC),1.5f,true);line(3f,6f,3f,21f,ink,1.8f);line(21f,10f,21f,21f,ink,1.8f) }
            "sofa" -> { rect(4f,10f,16f,8f,pale,3f,true);rect(6f,6f,12f,8f,accent.copy(alpha=.18f),3f,true);rect(2f,11f,5f,8f,pale,2f,true);rect(17f,11f,5f,8f,pale,2f,true) }
            "lamp" -> { val q=Path().apply{moveTo(p(6f,10f).x,p(6f,10f).y);lineTo(p(12f,3f).x,p(12f,3f).y);lineTo(p(18f,10f).x,p(18f,10f).y);close()};drawPath(q,accent.copy(alpha=.3f));drawPath(q,ink,style=Stroke(1.2f*u));line(12f,10f,12f,19f);line(7f,20f,17f,20f,accent,2f) }
            "socket" -> { rect(5f,4f,14f,16f,pale,3f,true);circle(9f,10f,1.2f,ink);circle(15f,10f,1.2f,ink);line(12f,14f,12f,17f,accent,1.8f) }
            "shampoo" -> { rect(7f,7f,10f,14f,pale,3f,true);rect(9f,4f,6f,4f,accent.copy(alpha=.4f),1f,true);line(12f,4f,12f,2.5f);line(12f,2.5f,17f,2.5f);val wave=Path().apply{moveTo(p(9f,15f).x,p(9f,15f).y);cubicTo(p(11f,12f).x,p(11f,12f).y,p(13f,18f).x,p(13f,18f).y,p(15f,14f).x,p(15f,14f).y)};drawPath(wave,accent,style=Stroke(1.3f*u,cap=StrokeCap.Round)) }
            "shower_gel" -> { rect(7f,6f,10f,15f,pale,3f,true);rect(9f,3f,6f,4f,accent.copy(alpha=.35f),1f,true);circle(11f,13f,2f,accent.copy(alpha=.38f));circle(15f,16f,1.3f,accent.copy(alpha=.25f));arc(35f,190f,8f,9f,8f,9f,ink,1f) }
            "conditioner" -> { val q=Path().apply{moveTo(p(8f,4f).x,p(8f,4f).y);lineTo(p(16f,4f).x,p(16f,4f).y);lineTo(p(18f,20f).x,p(18f,20f).y);lineTo(p(6f,20f).x,p(6f,20f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.2f*u));rect(9f,2f,6f,4f,accent.copy(alpha=.42f),1f,true);val q2=Path().apply{moveTo(p(9f,14f).x,p(9f,14f).y);cubicTo(p(11f,10f).x,p(11f,10f).y,p(13f,18f).x,p(13f,18f).y,p(16f,12f).x,p(16f,12f).y)};drawPath(q2,accent,style=Stroke(1.5f*u,cap=StrokeCap.Round)) }
            "coat" -> { val q=Path().apply{moveTo(p(8f,4f).x,p(8f,4f).y);lineTo(p(3f,8f).x,p(3f,8f).y);lineTo(p(5f,18f).x,p(5f,18f).y);lineTo(p(8f,17f).x,p(8f,17f).y);lineTo(p(8f,21f).x,p(8f,21f).y);lineTo(p(16f,21f).x,p(16f,21f).y);lineTo(p(16f,17f).x,p(16f,17f).y);lineTo(p(19f,18f).x,p(19f,18f).y);lineTo(p(21f,8f).x,p(21f,8f).y);lineTo(p(16f,4f).x,p(16f,4f).y);cubicTo(p(15f,7f).x,p(15f,7f).y,p(9f,7f).x,p(9f,7f).y,p(8f,4f).x,p(8f,4f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.2f*u));line(12f,7f,12f,21f,accent);circle(13.5f,11f,.6f,ink);circle(13.5f,15f,.6f,ink) }
            "sweater" -> { val q=Path().apply{moveTo(p(8f,4f).x,p(8f,4f).y);lineTo(p(2f,8f).x,p(2f,8f).y);lineTo(p(5f,18f).x,p(5f,18f).y);lineTo(p(8f,17f).x,p(8f,17f).y);lineTo(p(8f,21f).x,p(8f,21f).y);lineTo(p(16f,21f).x,p(16f,21f).y);lineTo(p(16f,17f).x,p(16f,17f).y);lineTo(p(19f,18f).x,p(19f,18f).y);lineTo(p(22f,8f).x,p(22f,8f).y);lineTo(p(16f,4f).x,p(16f,4f).y);cubicTo(p(15f,8f).x,p(15f,8f).y,p(9f,8f).x,p(9f,8f).y,p(8f,4f).x,p(8f,4f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.2f*u));repeat(3){i->line(9f,12f+i*3f,15f,12f+i*3f,accent,1f)} }
            "water_fee" -> { val drop=Path().apply{moveTo(p(12f,3f).x,p(12f,3f).y);cubicTo(p(9f,8f).x,p(9f,8f).y,p(6f,11f).x,p(6f,11f).y,p(6f,15f).x,p(6f,15f).y);cubicTo(p(6f,22f).x,p(6f,22f).y,p(18f,22f).x,p(18f,22f).y,p(18f,15f).x,p(18f,15f).y);cubicTo(p(18f,11f).x,p(18f,11f).y,p(15f,8f).x,p(15f,8f).y,p(12f,3f).x,p(12f,3f).y);close()};drawPath(drop,accent.copy(alpha=.3f));drawPath(drop,ink,style=Stroke(1.2f*u));arc(20f,120f,9f,13f,6f,5f,Color(0xFFF8FAFC),1.3f) }
            "electric_fee" -> { val q=Path().apply{moveTo(p(13f,2f).x,p(13f,2f).y);lineTo(p(5f,13f).x,p(5f,13f).y);lineTo(p(11f,13f).x,p(11f,13f).y);lineTo(p(9f,22f).x,p(9f,22f).y);lineTo(p(19f,10f).x,p(19f,10f).y);lineTo(p(13f,10f).x,p(13f,10f).y);close()};drawPath(q,Color(0xFFF2B842));drawPath(q,ink,style=Stroke(1.1f*u)) }
            "gas_fee" -> { val q=Path().apply{moveTo(p(12f,2f).x,p(12f,2f).y);cubicTo(p(15f,7f).x,p(15f,7f).y,p(20f,10f).x,p(20f,10f).y,p(18f,16f).x,p(18f,16f).y);cubicTo(p(16f,22f).x,p(16f,22f).y,p(7f,21f).x,p(7f,21f).y,p(6f,16f).x,p(6f,16f).y);cubicTo(p(5f,11f).x,p(5f,11f).y,p(10f,8f).x,p(10f,8f).y,p(12f,2f).x,p(12f,2f).y);close()};drawPath(q,Color(0xFFF1874C).copy(alpha=.55f));drawPath(q,ink,style=Stroke(1.2f*u));val inner=Path().apply{moveTo(p(13f,9f).x,p(13f,9f).y);cubicTo(p(17f,15f).x,p(17f,15f).y,p(14f,19f).x,p(14f,19f).y,p(11f,18f).x,p(11f,18f).y);cubicTo(p(8f,16f).x,p(8f,16f).y,p(11f,13f).x,p(11f,13f).y,p(13f,9f).x,p(13f,9f).y);close()};drawPath(inner,Color(0xFFFFD66B)) }
            "pipe_repair" -> { line(4f,8f,12f,8f,accent,3f);line(12f,8f,12f,17f,accent,3f);line(12f,17f,20f,17f,accent,3f);circle(12f,8f,2f,pale,true);circle(12f,17f,2f,pale,true);line(5f,20f,19f,6f,ink,1.8f);arc(70f,230f,14f,2f,7f,7f,ink,1.6f) }
            "unclog" -> { rect(9f,5f,6f,10f,pale,1f,true);line(12f,2f,12f,7f,ink,2f);arc(180f,180f,5f,11f,14f,10f,accent,2f);line(6f,16f,18f,16f,ink,1.5f) }
            "unlock" -> { circle(8f,12f,4f,pale,true);circle(8f,12f,1.5f,Color(0xFFF8FAFC),true);line(11f,15f,19f,21f,accent,2.4f);line(16f,18f,19f,15f,ink,1.4f);line(18f,20f,21f,17f,ink,1.4f) }
            "access_card" -> { rect(4f,5f,16f,14f,pale,2f,true);rect(6f,7f,12f,3f,accent.copy(alpha=.45f),.5f);circle(9f,14f,2f,accent.copy(alpha=.35f));line(13f,13f,18f,13f);line(13f,16f,17f,16f);repeat(3){i->arc(290f,120f,19f+i*1.2f,7f-i*1.2f,3f+i*1.2f,6f+i*2.4f,accent,.8f)} }
            "carpet" -> { val q=Path().apply{moveTo(p(4f,6f).x,p(4f,6f).y);lineTo(p(16f,6f).x,p(16f,6f).y);cubicTo(p(22f,6f).x,p(22f,6f).y,p(22f,12f).x,p(22f,12f).y,p(17f,12f).x,p(17f,12f).y);lineTo(p(7f,12f).x,p(7f,12f).y);lineTo(p(7f,20f).x,p(7f,20f).y);lineTo(p(4f,20f).x,p(4f,20f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.2f*u));circle(17f,9f,2.5f,Color.Transparent,true);repeat(3){i->line(9f+i*3f,14f,9f+i*3f,19f,accent,1f)} }
            "pants" -> { val q=Path().apply{moveTo(p(7f,4f).x,p(7f,4f).y);lineTo(p(17f,4f).x,p(17f,4f).y);lineTo(p(18f,20f).x,p(18f,20f).y);lineTo(p(13f,20f).x,p(13f,20f).y);lineTo(p(12f,11f).x,p(12f,11f).y);lineTo(p(11f,20f).x,p(11f,20f).y);lineTo(p(6f,20f).x,p(6f,20f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.2f*u));line(7f,7f,17f,7f,accent) }
            "skirt" -> { rect(8f,4f,8f,4f,accent.copy(alpha=.35f),.8f,true);val q=Path().apply{moveTo(p(8f,8f).x,p(8f,8f).y);lineTo(p(16f,8f).x,p(16f,8f).y);lineTo(p(20f,20f).x,p(20f,20f).y);lineTo(p(4f,20f).x,p(4f,20f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.25f*u));line(10f,9f,8f,19f,accent);line(14f,9f,16f,19f,accent) }
            "underwear" -> { val q=Path().apply{moveTo(p(4f,6f).x,p(4f,6f).y);lineTo(p(20f,6f).x,p(20f,6f).y);lineTo(p(18f,17f).x,p(18f,17f).y);cubicTo(p(15f,15f).x,p(15f,15f).y,p(14f,20f).x,p(14f,20f).y,p(12f,20f).x,p(12f,20f).y);cubicTo(p(10f,20f).x,p(10f,20f).y,p(9f,15f).x,p(9f,15f).y,p(6f,17f).x,p(6f,17f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.25f*u));line(4f,9f,20f,9f,accent) }
            "socks" -> { val q=Path().apply{moveTo(p(8f,3f).x,p(8f,3f).y);lineTo(p(15f,3f).x,p(15f,3f).y);lineTo(p(15f,14f).x,p(15f,14f).y);cubicTo(p(15f,18f).x,p(15f,18f).y,p(20f,17f).x,p(20f,17f).y,p(20f,20f).x,p(20f,20f).y);cubicTo(p(12f,23f).x,p(12f,23f).y,p(8f,19f).x,p(8f,19f).y,p(8f,14f).x,p(8f,14f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.2f*u));line(8f,7f,15f,7f,accent) }
            "backpack" -> { rect(6f,7f,12f,14f,pale,3f,true);arc(180f,180f,8f,3f,8f,8f,accent);rect(8f,13f,8f,5f,accent.copy(alpha=.23f),1f,true);arc(90f,180f,3f,9f,7f,10f,ink,1f);arc(270f,180f,14f,9f,7f,10f,ink,1f) }
            "hat" -> { arc(180f,180f,6f,5f,12f,13f,accent,1.5f);line(4f,17f,20f,17f,ink,2f);line(8f,12f,16f,12f,accent) }
            "belt" -> { rect(3f,9f,18f,7f,pale,1f,true);rect(9f,8f,7f,9f,Color.Transparent,1f,true);line(16f,12.5f,20f,12.5f,accent,2f) }
            "scarf" -> { arc(160f,230f,7f,3f,10f,10f,accent,2.2f);line(10f,11f,8f,21f,ink,2f);line(14f,11f,17f,20f,ink,2f);line(6f,20f,10f,20f,accent);line(15f,19f,19f,19f,accent) }
            "glove" -> { val q=Path().apply{moveTo(p(7f,20f).x,p(7f,20f).y);lineTo(p(5f,11f).x,p(5f,11f).y);cubicTo(p(5f,8f).x,p(5f,8f).y,p(8f,9f).x,p(8f,9f).y,p(8f,11f).x,p(8f,11f).y);lineTo(p(8f,5f).x,p(8f,5f).y);cubicTo(p(8f,2f).x,p(8f,2f).y,p(11f,3f).x,p(11f,3f).y,p(11f,6f).x,p(11f,6f).y);lineTo(p(11f,4f).x,p(11f,4f).y);cubicTo(p(11f,2f).x,p(11f,2f).y,p(14f,3f).x,p(14f,3f).y,p(14f,5f).x,p(14f,5f).y);lineTo(p(14f,6f).x,p(14f,6f).y);cubicTo(p(14f,4f).x,p(14f,4f).y,p(17f,5f).x,p(17f,5f).y,p(17f,7f).x,p(17f,7f).y);lineTo(p(17f,15f).x,p(17f,15f).y);cubicTo(p(17f,20f).x,p(17f,20f).y,p(12f,21f).x,p(12f,21f).y,p(7f,20f).x,p(7f,20f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.1f*u));line(7f,17f,17f,17f,accent) }
            "lipstick" -> { rect(8f,11f,8f,10f,pale,1f,true);rect(9f,8f,6f,4f,accent.copy(alpha=.5f),.7f,true);val q=Path().apply{moveTo(p(10f,8f).x,p(10f,8f).y);lineTo(p(10f,3f).x,p(10f,3f).y);cubicTo(p(13f,2f).x,p(13f,2f).y,p(15f,4f).x,p(15f,4f).y,p(14f,8f).x,p(14f,8f).y);close()};drawPath(q,Color(0xFFE05A78));drawPath(q,ink,style=Stroke(1f*u)) }
            "perfume" -> { rect(6f,8f,12f,12f,pale,2f,true);rect(9f,4f,6f,5f,accent.copy(alpha=.35f),.8f,true);line(15f,5f,20f,5f);line(20f,5f,20f,8f,accent);circle(12f,14f,2f,accent.copy(alpha=.35f)) }
            "haircut" -> { circle(8f,16f,3f,pale,true);circle(15f,16f,3f,pale,true);line(10f,14f,20f,4f,accent,1.8f);line(13f,14f,5f,5f,ink,1.8f);circle(12f,13f,.8f,accent) }
            "notebook" -> { rect(6f,3f,13f,18f,Color(0xFFF8FAFC),1.3f,true);line(10f,4f,10f,20f,accent,1.6f);repeat(5){i->circle(7f,6f+i*3f,.7f,ink,true)};repeat(3){i->line(12f,8f+i*4f,17f,8f+i*4f,ink,1f)} }
            "folder" -> { val q=Path().apply{moveTo(p(3f,7f).x,p(3f,7f).y);lineTo(p(10f,7f).x,p(10f,7f).y);lineTo(p(12f,10f).x,p(12f,10f).y);lineTo(p(21f,10f).x,p(21f,10f).y);lineTo(p(19f,20f).x,p(19f,20f).y);lineTo(p(4f,20f).x,p(4f,20f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.25f*u));line(4f,11f,20f,11f,accent) }
            "file_bag" -> { rect(4f,6f,16f,14f,pale,2f,true);arc(180f,180f,9f,2f,6f,7f,accent);line(4f,11f,12f,16f);line(20f,11f,12f,16f);circle(12f,15f,1.2f,accent) }
            "archive_box" -> { rect(5f,6f,14f,15f,pale,1.5f,true);rect(4f,4f,16f,5f,accent.copy(alpha=.25f),1f,true);rect(9f,12f,6f,4f,Color(0xFFF8FAFC),.7f,true);line(10f,14f,14f,14f) }
            "clipboard" -> { rect(6f,5f,12f,16f,Color(0xFFF8FAFC),1f,true);rect(9f,3f,6f,5f,accent.copy(alpha=.4f),1f,true);repeat(3){i->line(9f,11f+i*3f,16f,11f+i*3f,ink,1f)} }
            "stapler" -> { val q=Path().apply{moveTo(p(4f,8f).x,p(4f,8f).y);lineTo(p(18f,5f).x,p(18f,5f).y);lineTo(p(20f,9f).x,p(20f,9f).y);lineTo(p(6f,12f).x,p(6f,12f).y);close()};drawPath(q,accent.copy(alpha=.35f));drawPath(q,ink,style=Stroke(1.2f*u));rect(4f,16f,17f,4f,pale,1f,true);line(7f,12f,7f,16f);line(16f,14f,19f,14f,accent) }
            "staples" -> { repeat(4){i->val x=4f+i*4.2f;line(x,18f,x,7f,if(i%2==0)accent else ink,1.4f);line(x,7f,x+3f,7f,if(i%2==0)accent else ink,1.4f);line(x+3f,7f,x+3f,18f,if(i%2==0)accent else ink,1.4f)} }
            "paperclip" -> { arc(215f,290f,7f,3f,10f,18f,accent,1.8f);arc(215f,290f,10f,6f,7f,13f,ink,1.3f) }
            "binder_clip" -> { val q=Path().apply{moveTo(p(6f,9f).x,p(6f,9f).y);lineTo(p(18f,9f).x,p(18f,9f).y);lineTo(p(16f,20f).x,p(16f,20f).y);lineTo(p(8f,20f).x,p(8f,20f).y);close()};drawPath(q,accent.copy(alpha=.35f));drawPath(q,ink,style=Stroke(1.2f*u));arc(180f,180f,4f,3f,8f,9f,ink);arc(180f,180f,12f,3f,8f,9f,ink) }
            "tape_roll" -> { circle(11f,12f,7f,pale,true);circle(11f,12f,3f,Color(0xFFF8FAFC),true);val q=Path().apply{moveTo(p(15f,7f).x,p(15f,7f).y);lineTo(p(21f,5f).x,p(21f,5f).y);lineTo(p(18f,15f).x,p(18f,15f).y);close()};drawPath(q,accent.copy(alpha=.35f));drawPath(q,ink,style=Stroke(1f*u)) }
            "glue" -> { rect(7f,8f,10f,13f,pale,2f,true);val q=Path().apply{moveTo(p(9f,8f).x,p(9f,8f).y);lineTo(p(10f,3f).x,p(10f,3f).y);lineTo(p(14f,3f).x,p(14f,3f).y);lineTo(p(15f,8f).x,p(15f,8f).y);close()};drawPath(q,accent.copy(alpha=.35f));drawPath(q,ink,style=Stroke(1.1f*u));line(9f,14f,15f,14f,accent) }
            "gpt" -> { repeat(6){i->val a=Math.toRadians(i*60.0);val x=12f+(kotlin.math.cos(a)*4f).toFloat();val y=12f+(kotlin.math.sin(a)*4f).toFloat();circle(x,y,3.2f,if(i%2==0)accent.copy(alpha=.26f) else pale,true)};circle(12f,12f,2.2f,Color(0xFFF8FAFC),true) }
            "api" -> { rect(3f,5f,18f,14f,Color(0xFFF8FAFC),2f,true);text("API",12f,14.5f,5.4f) }
            "member_card" -> { rect(3f,6f,18f,13f,pale,2f,true);line(3f,10f,21f,10f,accent,2f);circle(8f,15f,2f,accent.copy(alpha=.4f));line(12f,14f,18f,14f);line(12f,17f,16f,17f) }
            "video_player" -> { rect(3f,5f,18f,14f,pale,2f,true);val q=Path().apply{moveTo(p(10f,9f).x,p(10f,9f).y);lineTo(p(16f,12f).x,p(16f,12f).y);lineTo(p(10f,15f).x,p(10f,15f).y);close()};drawPath(q,accent);line(7f,21f,17f,21f,ink) }
            "music_stream" -> { circle(12f,12f,9f,accent.copy(alpha=.30f));repeat(3){i->arc(200f,105f,6f,7f+i*3f,12f,5f,Color(0xFFF8FAFC),1.4f)} }
            "web_reading" -> { rect(4f,5f,8f,15f,pale,1f,true);rect(12f,5f,8f,15f,accent.copy(alpha=.16f),1f,true);line(12f,6f,12f,20f,accent);repeat(3){i->line(6f,9f+i*3f,10f,9f+i*3f);line(14f,9f+i*3f,18f,9f+i*3f)} }
            "game_subscription" -> { rect(3f,8f,18f,10f,pale,4f,true);line(7f,13f,11f,13f);line(9f,11f,9f,15f);circle(15f,11f,1f,accent);circle(18f,14f,1f,accent);text("GAME",12f,6f,3.1f) }
            "cloud_drive" -> { circle(8f,14f,4f,pale);circle(13f,10f,5f,pale);circle(18f,14f,3.5f,pale);line(5f,18f,21f,18f,accent);line(13f,16f,13f,8f,accent);line(10f,11f,13f,8f,accent);line(16f,11f,13f,8f,accent) }
            "server" -> { repeat(3){i->rect(4f,4f+i*6f,16f,5f,if(i%2==0)pale else accent.copy(alpha=.16f),1f,true);circle(7f,6.5f+i*6f,.7f,accent);line(11f,6.5f+i*6f,18f,6.5f+i*6f)} }
            "app" -> { rect(3f,3f,18f,18f,pale,4f,true);repeat(2){r->repeat(2){c->rect(7f+c*6f,7f+r*6f,4f,4f,accent.copy(alpha=.45f),1f,true)}};text("APP",12f,23f,3f) }
            "software_buyout" -> { rect(3f,3f,18f,18f,Color.Transparent,2f,true);rect(8f,4f,9f,11f,accent.copy(alpha=.22f),2f,true);text("APP",12.5f,11.5f,3.6f);val hand=Path().apply{moveTo(p(4f,19f).x,p(4f,19f).y);lineTo(p(9f,14f).x,p(9f,14f).y);lineTo(p(12f,17f).x,p(12f,17f).y);lineTo(p(18f,14f).x,p(18f,14f).y);lineTo(p(21f,18f).x,p(21f,18f).y);lineTo(p(17f,22f).x,p(17f,22f).y);lineTo(p(8f,22f).x,p(8f,22f).y);close()};drawPath(hand,Color(0xFFF1C6A8));drawPath(hand,ink,style=Stroke(1f*u)) }
            "wrench_subscription" -> { line(6f,19f,18f,7f,accent,2.8f);arc(70f,230f,13f,2f,8f,8f,ink,1.9f);circle(6f,19f,2.4f,pale,true);text("TOOL",12f,23f,2.8f) }
            "note_app" -> { rect(5f,3f,14f,18f,Color(0xFFF8FAFC),1.5f,true);line(9f,4f,9f,20f,accent,1.8f);repeat(4){i->circle(6f,6f+i*4f,.8f,ink,true)};repeat(3){i->line(12f,8f+i*4f,17f,8f+i*4f)} }
            "subscription_other" -> { rect(3f,3f,18f,18f,Color.Transparent,2f,true);circle(12f,12f,5.5f,pale,true);arc(210f,230f,7f,7f,10f,10f,accent,1.4f);text("+",12f,14.2f,5.5f) }
            "seasoning_other" -> {
                rect(7f, 5f, 10f, 16f, Color(0xFFFFF8E8), 2.2f, true)
                rect(8f, 3f, 8f, 4f, accent.copy(alpha = .45f), 1f, true)
                val petal = Path().apply {
                    moveTo(p(12f, 15f).x, p(12f, 15f).y)
                    cubicTo(p(7f, 13f).x, p(7f, 13f).y, p(9f, 9f).x, p(9f, 9f).y, p(12f, 13f).x, p(12f, 13f).y)
                    cubicTo(p(15f, 9f).x, p(15f, 9f).y, p(17f, 13f).x, p(17f, 13f).y, p(12f, 15f).x, p(12f, 15f).y)
                    close()
                }
                drawPath(petal, Color(0xFFE98B6E))
                circle(12f, 15f, 1f, Color(0xFFF1C44E))
            }
            "label_badge" -> labelBadge(spec.mark)
            in everydaySemanticLeafKinds -> drawEverydaySemanticLeafIcon(spec.kind, accent, ink)
            in newSemanticLeafKinds -> drawNewSemanticLeafIcon(spec.kind, accent, ink)
            in studySemanticLeafKinds -> drawStudySemanticLeafIcon(spec.kind, accent, ink)
            "bottle_pump" -> bottle(true)
            "ticket" -> ticket()
            else -> genericBadge()
        }
    }
}

private val mealExtensionIconKinds = setOf(
    "malatang", "roast_duck", "roast_meat", "grilled_fish", "home_meal", "deli_plate",
)

private val applianceExtensionIconKinds = setOf(
    "dryer", "air_fryer", "mite_vacuum", "electric_fan", "battery", "wall_art",
    "shoe_cabinet", "bookshelf", "storage_shelf", "tv_cabinet", "power_strip",
    "wardrobe", "table", "light_fixture", "table_lamp", "water_heater", "mattress",
    "electric_pot", "pressure_cooker", "range_hood", "gas_stove",
)

private fun DrawScope.drawMealExtensionIcon(kind: String, accent: Color, ink: Color) {
    val u = size.minDimension / 24f
    val ox = (size.width - size.minDimension) / 2f
    val oy = (size.height - size.minDimension) / 2f
    fun p(x: Float, y: Float) = Offset(ox + x * u, oy + y * u)
    fun s(w: Float, h: Float) = Size(w * u, h * u)
    fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Color = ink, width: Float = 1.35f) =
        drawLine(color, p(x1, y1), p(x2, y2), width * u, StrokeCap.Round)
    fun circle(x: Float, y: Float, r: Float, color: Color = accent, stroke: Boolean = false) =
        drawCircle(color, r * u, p(x, y), style = if (stroke) Stroke(1.25f * u) else Fill)
    fun rect(x: Float, y: Float, w: Float, h: Float, color: Color, radius: Float = 1.5f, stroke: Boolean = false) =
        drawRoundRect(color, p(x, y), s(w, h), CornerRadius(radius * u), style = if (stroke) Stroke(1.25f * u) else Fill)
    fun arc(start: Float, sweep: Float, x: Float, y: Float, w: Float, h: Float, color: Color = ink, width: Float = 1.3f) =
        drawArc(color, start, sweep, false, p(x, y), s(w, h), style = Stroke(width * u, cap = StrokeCap.Round))

    when (kind) {
        "malatang" -> {
            arc(0f, 180f, 4f, 10f, 16f, 10f, accent, 1.6f)
            line(5f, 15f, 19f, 15f)
            listOf(7f, 11f, 15f, 18f).forEachIndexed { index, x ->
                line(x, 3f + index % 2, x - .5f, 13f, ink, 1f)
                circle(x, 7f + index % 3, 1.45f, if (index % 2 == 0) Color(0xFFE36A56) else Color(0xFFF0B64D), true)
            }
        }
        "roast_duck" -> {
            val body = Path().apply {
                moveTo(p(5f, 14f).x, p(5f, 14f).y)
                cubicTo(p(6f, 7f).x, p(6f, 7f).y, p(13f, 5f).x, p(13f, 5f).y, p(17f, 9f).x, p(17f, 9f).y)
                cubicTo(p(21f, 13f).x, p(21f, 13f).y, p(18f, 19f).x, p(18f, 19f).y, p(11f, 19f).x, p(11f, 19f).y)
                cubicTo(p(7f, 19f).x, p(7f, 19f).y, p(4f, 17f).x, p(4f, 17f).y, p(5f, 14f).x, p(5f, 14f).y)
                close()
            }
            drawPath(body, Color(0xFFD88C48)); drawPath(body, ink, style = Stroke(1.2f * u))
            arc(80f, 190f, 14f, 2f, 6f, 10f, Color(0xFFD88C48), 2.2f)
            circle(18.5f, 4.5f, .65f, ink); line(20f, 6f, 23f, 6f, Color(0xFFF0B44B), 1.8f)
            line(9f, 19f, 8f, 22f); line(15f, 19f, 16f, 22f)
        }
        "roast_meat" -> {
            rect(3f, 12f, 18f, 5f, Color(0xFF8B5B3D).copy(alpha = .25f), 1f, true)
            repeat(4) { i -> line(5f + i * 4.5f, 12f, 7f + i * 4.5f, 17f, ink, .8f) }
            listOf(7f, 12f, 17f).forEachIndexed { index, x ->
                rect(x - 2.4f, 6f + index % 2, 4.8f, 5f, if (index == 1) Color(0xFFC46C52) else Color(0xFFE89A70), 1.2f, true)
            }
            repeat(3) { i -> arc(185f, 100f, 7f + i * 4f, 1f, 3f, 5f, Color(0xFFE36A56), 1f) }
        }
        "grilled_fish" -> {
            val fish = Path().apply {
                moveTo(p(5f, 12f).x, p(5f, 12f).y)
                cubicTo(p(9f, 6f).x, p(9f, 6f).y, p(17f, 7f).x, p(17f, 7f).y, p(20f, 12f).x, p(20f, 12f).y)
                cubicTo(p(17f, 17f).x, p(17f, 17f).y, p(9f, 18f).x, p(9f, 18f).y, p(5f, 12f).x, p(5f, 12f).y)
                close()
            }
            drawPath(fish, Color(0xFFE4A96A)); drawPath(fish, ink, style = Stroke(1.2f * u))
            line(5f, 12f, 2f, 8f); line(5f, 12f, 2f, 16f); circle(16.5f, 11f, .7f, ink)
            repeat(3) { i -> line(8f + i * 3f, 9f, 10f + i * 3f, 15f, Color(0xFF996342), .9f) }
            line(4f, 20f, 21f, 20f, accent, 1.6f)
        }
        "home_meal" -> {
            arc(0f, 180f, 7f, 6f, 10f, 10f, accent, 1.5f); line(7f, 11f, 17f, 11f)
            circle(12f, 10f, 2.2f, Color(0xFFF3C94F), true)
            circle(5f, 17f, 3.2f, Color(0xFF78A96B).copy(alpha = .38f), true)
            circle(19f, 17f, 3.2f, Color(0xFFE98A6C).copy(alpha = .38f), true)
            line(3f, 21f, 21f, 21f, accent, 1.2f)
        }
        "deli_plate" -> {
            circle(12f, 13f, 8.5f, Color(0xFFF8F2E8), true)
            repeat(4) { i ->
                rotate(-18f + i * 12f, p(12f, 13f)) {
                    rect(6f + i * 2.2f, 8f, 4.5f, 9f, Color(0xFFB76C54).copy(alpha = .65f), 1.5f, true)
                }
            }
            circle(12f, 13f, 2.2f, Color(0xFF6FA66D).copy(alpha = .55f), true)
        }
    }
}

private fun DrawScope.drawApplianceExtensionIcon(kind: String, accent: Color, ink: Color) {
    val u = size.minDimension / 24f
    val ox = (size.width - size.minDimension) / 2f
    val oy = (size.height - size.minDimension) / 2f
    fun p(x: Float, y: Float) = Offset(ox + x * u, oy + y * u)
    fun s(w: Float, h: Float) = Size(w * u, h * u)
    fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Color = ink, width: Float = 1.35f) =
        drawLine(color, p(x1, y1), p(x2, y2), width * u, StrokeCap.Round)
    fun circle(x: Float, y: Float, r: Float, color: Color = accent, stroke: Boolean = false) =
        drawCircle(color, r * u, p(x, y), style = if (stroke) Stroke(1.25f * u) else Fill)
    fun rect(x: Float, y: Float, w: Float, h: Float, color: Color, radius: Float = 1.5f, stroke: Boolean = false) =
        drawRoundRect(color, p(x, y), s(w, h), CornerRadius(radius * u), style = if (stroke) Stroke(1.25f * u) else Fill)
    fun arc(start: Float, sweep: Float, x: Float, y: Float, w: Float, h: Float, color: Color = ink, width: Float = 1.3f) =
        drawArc(color, start, sweep, false, p(x, y), s(w, h), style = Stroke(width * u, cap = StrokeCap.Round))

    when (kind) {
        "dryer" -> {
            rect(5f, 3f, 14f, 18f, Color(0xFFF3EEE8), 2f, true); circle(12f, 13f, 5f, Color(0xFFFFF4E3), true)
            repeat(3) { i -> arc(190f, 125f, 8f + i * 2.3f, 8.5f, 5f, 8f, Color(0xFFE79055), 1f) }
            circle(8f, 6f, .8f, Color(0xFFE79055)); line(11f, 6f, 16f, 6f)
        }
        "air_fryer" -> {
            rect(6f, 3f, 12f, 18f, Color(0xFFF1F2F3), 4f, true); rect(8f, 9f, 8f, 8f, Color(0xFF2F3941).copy(alpha = .16f), 2f, true)
            line(9f, 12f, 15f, 12f, accent, 1.2f); line(10f, 17f, 10f, 20f, ink, 1.4f); line(14f, 17f, 14f, 20f, ink, 1.4f)
            circle(12f, 6f, 1.1f, Color(0xFFE58C54), true)
        }
        "mite_vacuum" -> {
            val body = Path().apply {
                moveTo(p(5f, 11f).x, p(5f, 11f).y); lineTo(p(15f, 7f).x, p(15f, 7f).y)
                lineTo(p(20f, 12f).x, p(20f, 12f).y); lineTo(p(10f, 17f).x, p(10f, 17f).y); close()
            }
            drawPath(body, Color(0xFFE7EEF2)); drawPath(body, ink, style = Stroke(1.2f * u))
            rect(4f, 15f, 10f, 4f, accent.copy(alpha = .28f), 1f, true); line(16f, 8f, 20f, 4f, accent, 2f)
            repeat(3) { i -> line(6f + i * 3f, 18f, 6f + i * 3f, 21f, ink, .8f) }
        }
        "electric_fan" -> {
            circle(12f, 9f, 7f, Color(0xFFEAF2F3), true); circle(12f, 9f, 1.5f, accent, true)
            repeat(4) { i ->
                rotate(i * 90f, p(12f, 9f)) {
                    val blade = Path().apply {
                        moveTo(p(12f, 8f).x, p(12f, 8f).y)
                        cubicTo(p(13f, 3f).x, p(13f, 3f).y, p(18f, 4f).x, p(18f, 4f).y, p(14f, 9f).x, p(14f, 9f).y)
                        close()
                    }
                    drawPath(blade, accent.copy(alpha = .4f))
                }
            }
            line(12f, 16f, 12f, 21f, ink, 1.6f); line(7f, 21f, 17f, 21f, accent, 2f)
        }
        "battery" -> {
            rect(5f, 6f, 14f, 14f, Color(0xFFEAF0F2), 2f, true)
            rect(7f, 3f, 4f, 4f, ink.copy(alpha = .25f), .7f, true); rect(13f, 3f, 4f, 4f, ink.copy(alpha = .25f), .7f, true)
            val bolt = Path().apply {
                moveTo(p(13f, 8f).x, p(13f, 8f).y); lineTo(p(9f, 14f).x, p(9f, 14f).y)
                lineTo(p(12f, 14f).x, p(12f, 14f).y); lineTo(p(10.5f, 19f).x, p(10.5f, 19f).y)
                lineTo(p(16f, 12f).x, p(16f, 12f).y); lineTo(p(13f, 12f).x, p(13f, 12f).y); close()
            }
            drawPath(bolt, Color(0xFFF0B73F)); drawPath(bolt, ink, style = Stroke(.8f * u))
        }
        "wall_art" -> {
            rect(3f, 4f, 18f, 16f, Color(0xFFFFF8EA), 1f, true); rect(5f, 6f, 14f, 12f, accent.copy(alpha = .15f), .5f, true)
            val mountains = Path().apply {
                moveTo(p(6f, 16f).x, p(6f, 16f).y); lineTo(p(10f, 10f).x, p(10f, 10f).y)
                lineTo(p(13f, 14f).x, p(13f, 14f).y); lineTo(p(16f, 9f).x, p(16f, 9f).y); lineTo(p(19f, 16f).x, p(19f, 16f).y)
            }
            drawPath(mountains, ink, style = Stroke(1.2f * u, cap = StrokeCap.Round)); circle(16f, 8f, 1.4f, Color(0xFFF1BE4B))
        }
        "wardrobe" -> {
            rect(4f, 2.5f, 16f, 19f, Color(0xFFEADBC7), 1.4f)
            rect(4f, 2.5f, 16f, 19f, ink, 1.4f, true)
            line(12f, 3.5f, 12f, 21f, accent, 1.2f)
            circle(10.2f, 12f, .7f, ink); circle(13.8f, 12f, .7f, ink)
            line(7f, 6f, 10f, 6f, accent, 1f); line(14f, 6f, 17f, 6f, accent, 1f)
            line(6f, 21.5f, 6f, 23f, ink, 1.3f); line(18f, 21.5f, 18f, 23f, ink, 1.3f)
        }
        "table" -> {
            rect(3f, 6f, 18f, 4.5f, Color(0xFFE8CDA7), .8f)
            rect(3f, 6f, 18f, 4.5f, ink, .8f, true)
            rect(7f, 10.5f, 10f, 4.5f, accent.copy(alpha = .2f), .5f, true)
            circle(12f, 12.8f, .55f, accent)
            line(5.5f, 10.5f, 4.5f, 22f, ink, 1.8f); line(18.5f, 10.5f, 19.5f, 22f, ink, 1.8f)
            line(8f, 10.5f, 8f, 19f, accent, 1f); line(16f, 10.5f, 16f, 19f, accent, 1f)
        }
        "light_fixture" -> {
            line(6f, 3f, 18f, 3f, ink, 1.8f); line(12f, 3f, 12f, 7f, ink, 1.3f)
            val bulb = Path().apply {
                moveTo(p(8f, 11f).x, p(8f, 11f).y)
                cubicTo(p(8f, 6f).x, p(8f, 6f).y, p(16f, 6f).x, p(16f, 6f).y, p(16f, 11f).x, p(16f, 11f).y)
                cubicTo(p(16f, 14f).x, p(16f, 14f).y, p(14f, 15f).x, p(14f, 15f).y, p(14f, 17f).x, p(14f, 17f).y)
                lineTo(p(10f, 17f).x, p(10f, 17f).y)
                cubicTo(p(10f, 15f).x, p(10f, 15f).y, p(8f, 14f).x, p(8f, 14f).y, p(8f, 11f).x, p(8f, 11f).y)
                close()
            }
            drawPath(bulb, Color(0xFFFFD86A).copy(alpha = .55f)); drawPath(bulb, ink, style = Stroke(1.2f * u))
            line(10f, 19f, 14f, 19f, ink, 1.4f); line(9.5f, 21f, 14.5f, 21f, accent, 1.4f)
            line(5f, 10f, 2f, 9f, accent, 1.2f); line(19f, 10f, 22f, 9f, accent, 1.2f)
        }
        "table_lamp" -> {
            val shade = Path().apply {
                moveTo(p(8f, 4f).x, p(8f, 4f).y); lineTo(p(16f, 4f).x, p(16f, 4f).y)
                lineTo(p(20f, 11f).x, p(20f, 11f).y); lineTo(p(4f, 11f).x, p(4f, 11f).y); close()
            }
            drawPath(shade, accent.copy(alpha = .32f)); drawPath(shade, ink, style = Stroke(1.25f * u))
            line(12f, 11f, 12f, 20f, ink, 1.7f); line(7f, 21f, 17f, 21f, accent, 2.2f)
            circle(12f, 8f, 1.4f, Color(0xFFFFD86A))
        }
        "water_heater" -> {
            rect(5f, 3f, 14f, 17f, Color(0xFFE8F2F4), 5f)
            rect(5f, 3f, 14f, 17f, ink, 5f, true)
            circle(12f, 10f, 2.7f, Color.Transparent, true); line(12f, 10f, 13.5f, 8.5f, accent, 1.1f)
            line(8f, 20f, 8f, 23f, accent, 1.4f); line(16f, 20f, 16f, 23f, accent, 1.4f)
            arc(205f, 130f, 17f, 13f, 5f, 8f, accent, 1.2f)
            circle(21f, 21f, 1.2f, Color(0xFF65AFC2))
        }
        "mattress" -> {
            val slab = Path().apply {
                moveTo(p(3f, 9f).x, p(3f, 9f).y); lineTo(p(18f, 6f).x, p(18f, 6f).y)
                cubicTo(p(21f, 6f).x, p(21f, 6f).y, p(22f, 8f).x, p(22f, 8f).y, p(20f, 10f).x, p(20f, 10f).y)
                lineTo(p(6f, 14f).x, p(6f, 14f).y); cubicTo(p(2f, 15f).x, p(2f, 15f).y, p(1f, 11f).x, p(1f, 11f).y, p(3f, 9f).x, p(3f, 9f).y); close()
            }
            drawPath(slab, Color(0xFFF4EDE1)); drawPath(slab, ink, style = Stroke(1.2f * u))
            line(3f, 14f, 3f, 19f, ink, 1.2f); line(6f, 14f, 6f, 19f, ink, 1.2f); line(20f, 10f, 20f, 15f, ink, 1.2f)
            line(3f, 19f, 17f, 16f, accent, 1.2f); line(17f, 16f, 20f, 15f, accent, 1.2f)
            circle(8f, 10.5f, .65f, accent); circle(14f, 9f, .65f, accent)
        }
        "electric_pot" -> {
            rect(5f, 9f, 14f, 9f, Color(0xFFE8F2F0), 3f)
            rect(5f, 9f, 14f, 9f, ink, 3f, true)
            line(3f, 12f, 5f, 12f, accent, 2f); line(19f, 12f, 21f, 12f, accent, 2f)
            arc(180f, 180f, 8f, 4f, 8f, 7f, ink, 1.2f); circle(12f, 4.5f, .9f, accent)
            rect(7f, 18f, 10f, 3f, Color(0xFF424B52).copy(alpha = .18f), .7f, true)
            arc(270f, 100f, 16f, 17f, 7f, 6f, accent, 1.1f)
        }
        "pressure_cooker" -> {
            rect(5f, 9f, 14f, 11f, Color(0xFFE5E8EA), 4f)
            rect(5f, 9f, 14f, 11f, ink, 4f, true)
            line(4f, 9f, 20f, 9f, ink, 1.8f); line(8f, 6.5f, 16f, 6.5f, accent, 1.8f)
            line(12f, 6.5f, 12f, 3f, ink, 1.3f); circle(12f, 3f, 1.1f, Color(0xFFE9785F))
            line(19f, 12f, 23f, 10f, accent, 2.4f); circle(12f, 15f, 1.1f, accent)
        }
        "range_hood" -> {
            rect(9f, 2f, 6f, 7f, Color(0xFFE8EAEC), .8f)
            rect(9f, 2f, 6f, 7f, ink, .8f, true)
            val hood = Path().apply {
                moveTo(p(7f, 8f).x, p(7f, 8f).y); lineTo(p(17f, 8f).x, p(17f, 8f).y)
                lineTo(p(21f, 16f).x, p(21f, 16f).y); lineTo(p(3f, 16f).x, p(3f, 16f).y); close()
            }
            drawPath(hood, Color(0xFFDCE2E4)); drawPath(hood, ink, style = Stroke(1.25f * u))
            line(6f, 18f, 18f, 18f, accent, 1.8f); circle(17.5f, 13f, .7f, accent)
            repeat(3) { i -> arc(30f, 125f, 6f + i * 4f, 18f, 3f, 5f, accent, .9f) }
        }
        "gas_stove" -> {
            rect(3f, 7f, 18f, 12f, Color(0xFFE7E9EA), 2f)
            rect(3f, 7f, 18f, 12f, ink, 2f, true)
            listOf(8f, 16f).forEach { x ->
                circle(x, 12f, 3.1f, Color.Transparent, true); circle(x, 12f, 1.4f, accent, true)
                repeat(4) { index -> rotate(index * 90f, p(x, 12f)) { line(x, 8.5f, x, 10f, ink, .9f) } }
            }
            circle(9.5f, 17f, .7f, accent); circle(14.5f, 17f, .7f, accent)
            val flame = Path().apply {
                moveTo(p(12f, 5.5f).x, p(12f, 5.5f).y)
                cubicTo(p(9.5f, 3f).x, p(9.5f, 3f).y, p(12f, 1f).x, p(12f, 1f).y, p(12f, 0f).x, p(12f, 0f).y)
                cubicTo(p(15f, 3f).x, p(15f, 3f).y, p(14f, 5.5f).x, p(14f, 5.5f).y, p(12f, 5.5f).x, p(12f, 5.5f).y); close()
            }
            drawPath(flame, Color(0xFFF19A4B))
        }
        "shoe_cabinet" -> {
            rect(5f, 3f, 14f, 18f, Color(0xFFF1E7D8), 1.5f, true); line(5f, 11f, 19f, 11f, accent)
            val shoe = Path().apply {
                moveTo(p(7f, 8f).x, p(7f, 8f).y); lineTo(p(11f, 8f).x, p(11f, 8f).y)
                cubicTo(p(13f, 10f).x, p(13f, 10f).y, p(16f, 9f).x, p(16f, 9f).y, p(17f, 10f).x, p(17f, 10f).y)
                lineTo(p(7f, 10f).x, p(7f, 10f).y); close()
            }
            drawPath(shoe, accent.copy(alpha = .42f)); drawPath(shoe, ink, style = Stroke(.8f * u)); circle(17f, 16f, .7f, accent)
        }
        "bookshelf" -> {
            rect(4f, 3f, 16f, 18f, Color(0xFFF1E6D6), .8f, true); line(4f, 10f, 20f, 10f); line(4f, 17f, 20f, 17f)
            listOf(Color(0xFF6AA6A5), Color(0xFFE78B78), Color(0xFFE1B94E)).forEachIndexed { i, color -> rect(6f + i * 3.5f, 5f, 2.6f, 5f, color.copy(alpha = .55f), .2f, true) }
            listOf(Color(0xFF8D7BB8), Color(0xFF6E9DC4)).forEachIndexed { i, color -> rect(10f + i * 3.5f, 12f, 2.6f, 5f, color.copy(alpha = .55f), .2f, true) }
        }
        "storage_shelf" -> {
            line(5f, 3f, 5f, 21f, ink, 1.5f); line(19f, 3f, 19f, 21f, ink, 1.5f)
            repeat(3) { i -> line(5f, 7f + i * 6f, 19f, 7f + i * 6f, accent, 1.2f) }
            rect(7f, 4f, 4f, 3f, Color(0xFFE8B46F).copy(alpha = .5f), .5f, true)
            rect(12f, 10f, 5f, 3f, Color(0xFF78A7A0).copy(alpha = .45f), .5f, true)
            circle(9f, 17f, 2f, Color(0xFFE38A75).copy(alpha = .45f), true)
        }
        "tv_cabinet" -> {
            rect(3f, 10f, 18f, 8f, Color(0xFFE9DDCC), 1f, true); line(12f, 10f, 12f, 18f, accent)
            circle(10f, 14f, .55f, ink); circle(14f, 14f, .55f, ink); line(5f, 18f, 5f, 21f); line(19f, 18f, 19f, 21f)
            rect(7f, 5f, 10f, 5f, Color(0xFFE8EEF1), .5f, true); line(12f, 10f, 12f, 8f)
        }
        "power_strip" -> {
            rect(2f, 8f, 17f, 8f, Color(0xFFF1F3F4), 2f, true)
            repeat(3) { i ->
                circle(6f + i * 5f, 12f, 1.5f, Color.Transparent, true)
                line(6f + i * 5f, 11.2f, 6f + i * 5f, 12.8f, ink, .8f)
            }
            line(19f, 12f, 22f, 12f, ink, 1.3f); arc(270f, 130f, 19f, 10f, 5f, 8f, accent, 1.2f)
        }
    }
}

private val detailedLeafKinds = setOf(
    "cold_dish","rice","pot","wok","sushi","noodles","hotpot","malatang","chicken","skewer","grill",
    "roast_duck","roast_meat","grilled_fish","home_meal","deli_plate",
    "burger","pizza","fries","dumpling","baozi","mantou","xiaolongbao","cup","mug","can","bottle","coconut",
    "cake","bread","cookie","icecream","milk_carton","milk_case","yogurt","soy","drink_box","chips","chocolate",
    "spicy_sticks","candy","nuts","noodle_cup","dry_noodle","self_hotpot","food_can","ham_sausage","luncheon_meat",
    "rice_balls","pancake","tissue_box","sanitary_pad","wet_wipe","trash_bag","cling_wrap","shaker",
    "sauce_label_bottle","oil_label_bottle","dairy_label_jar","peppercorn","star_anise","bay_leaf","cinnamon","apple","banana","watermelon","grapes","mango","strawberry","shrimp","crab","shellfish","tofu","mushroom","egg",
    "toothpaste","toothbrush","square_soap","rounded_soap","knife","broom","storage","hanger","scissors","sewing","shampoo","shower_gel","conditioner",
    "washer","dryer","television","aircon","rice_cooker","oven","air_fryer","blender","vacuum","mite_vacuum","electric_fan","humidifier","air_purifier","battery","wall_art",
    "shoe_cabinet","bookshelf","storage_shelf","tv_cabinet","power_strip","other_furniture","other_appliance","bed","sofa","lamp","socket",
    "coat","sweater","pants","skirt","underwear","socks","backpack","hat","belt","scarf","glove","lipstick","perfume","haircut",
    "notebook","folder","file_bag","archive_box","clipboard","stapler","staples","paperclip","binder_clip","tape_roll","glue",
    "gpt","api","member_card","video_player","music_stream","web_reading","game_subscription","cloud_drive","server",
    "app","software_buyout","subscription_other","water_fee","electric_fee","gas_fee","pipe_repair","unclog","unlock","access_card","carpet"
) + setOf(
    "cold_noodle","wrap","hand_pancake","egg_pancake","cut_cake","flatbread",
    "cat_food","dog_food","pet_treat","cat_litter","scratch_board","pet_leash","pet_bed","pet_toy","pet_bone","pet_wand","pet_disc","pet_syringe","pet_neuter","pet_bath","pet_boarding","receipt",
    "insurance","car_insurance","life_insurance","medical_insurance","accident_insurance","stock_chart","fund_chart","crypto_coin","wealth","currency_exchange","wallet",
    "digital_collectible","donation","charity","crowdfunding","fine","late_fee","compensation","reserve_fund","memo_expense","missed_entry",
    "movie_ticket","stage_ticket","concert","theater_masks","microphone","dice","escape_lock","script_book","arcade","internet_cafe","pc_game","chess","billiards","lottery_ticket","double_ball","lotto_balls","mobile_game","game_box","cartridge","anime","figurine","model_kit","building_blocks"
)

private fun leafIconSpec(item: MultiExpenseItem): LeafIconSpec {
    val label = item.label
    val kind = when (item.groupId) {
        "meals" -> when (label) {
            "凉菜" -> "cold_dish"
            "盖浇饭" -> "rice"; "煲仔饭" -> "pot"; "家常餐" -> "home_meal"; "炒饭", "炒面" -> "wok"; "寿司" -> "sushi"
            "汤面", "拌面", "米粉", "凉皮", "螺蛳粉", "酸辣粉", "花甲粉", "意面" -> "noodles"
            "麻辣烫" -> "malatang"; "火锅" -> "hotpot"; "炸鸡" -> "chicken"; "烤鸭" -> "roast_duck"
            "烤肉" -> "roast_meat"; "烤鱼", "酸菜鱼" -> "grilled_fish"; "炸串", "烤肠" -> "skewer"; "烧烤" -> "grill"
            "汉堡" -> "burger"; "披萨" -> "pizza"; "薯条" -> "fries"; "饺子", "馄饨" -> "dumpling"
            "包子" -> "baozi"; "馒头" -> "mantou"; "小笼包" -> "xiaolongbao"; "锅贴" -> "dumpling"
            "烤冷面" -> "cold_noodle"; "卷馍", "鸡肉卷" -> "wrap"; "手抓饼" -> "hand_pancake"
            "鸡蛋饼" -> "egg_pancake"; "切饼" -> "cut_cake"; "烧饼" -> "flatbread"; "关东煮" -> "oden"; "卤菜" -> "deli_plate"
            else -> "rice"
        }
        "drinks" -> when (label) {
            "奶茶", "果茶", "果汁", "柠檬茶", "其他饮品" -> "cup"; "咖啡" -> "mug"; "酸奶" -> "yogurt"
            "碳酸饮料", "功能饮料" -> "can"; "矿泉水", "气泡水" -> "bottle"; "椰子水" -> "coconut"
            "蛋糕", "马卡龙", "泡芙" -> "cake"; "面包" -> "bread"; "饼干" -> "cookie"; "冰淇淋" -> "icecream"
            else -> "cup"
        }
        else -> generalLeafKind(item.groupId, label)
    }
    val mark = when (label) {
        "酱油" -> "酱"; "陈醋" -> "醋"; "蚝油" -> "蚝"; "料酒" -> "料"
        "香油" -> "香"; "花生油" -> "花"; "菜籽油" -> "菜"; "玉米油" -> "玉"
        "其他油" -> "油"; "辣椒油" -> "辣"; "黄油" -> "黄"; "奶油" -> "奶"
        "牛奶" -> "牛奶"
        else -> label
    }
    return LeafIconSpec(kind, label.hashCode().absoluteValue, mark)
}

private fun generalLeafKind(group: String, label: String): String = when (group) {
    "fresh" -> when {
        label == "柠檬" -> "fresh_lemon"; label == "榴莲" -> "fresh_durian"; label == "番茄" -> "fresh_tomato"; label == "茄子" -> "fresh_eggplant"
        label == "卤菜" -> "fresh_deli"; label == "青菜" -> "fresh_greens"; label == "辣椒" -> "fresh_chili"
        label == "苹果" -> "apple"; label == "香蕉" -> "banana"; label == "西瓜" -> "watermelon"
        label == "葡萄" -> "grapes"; label == "提子" -> "fruit_green_grapes"; label == "菠萝" -> "fruit_pineapple"; label in setOf("菠萝蜜", "波罗蜜") -> "fruit_jackfruit"
        label == "芒果" -> "mango"; label == "草莓" -> "strawberry"
        label == "桃子" -> "fruit_peach"; label == "橘子" -> "fruit_orange"; label == "梨子" -> "fruit_pear"
        label == "哈密瓜" -> "fruit_melon"; label == "火龙果" -> "fruit_dragon"; label == "猕猴桃" -> "fruit_kiwi"
        label == "猪肉" -> "meat_pork"; label == "牛肉" -> "meat_beef"; label == "羊肉" -> "meat_lamb"
        label == "猪五花" -> "meat_belly"; label == "牛腩" -> "meat_brisket"; label == "羊排" -> "meat_chop"
        label == "鸡胸肉" -> "meat_chicken"; label == "鸭腿" -> "meat_duck"
        label == "鲜虾" -> "shrimp"; label == "螃蟹" -> "crab"; label == "贝类" -> "shellfish"
        label == "豆腐" -> "fresh_tofu"; label == "腐竹" -> "fresh_yuba"; label == "千张" -> "fresh_tofu_sheet"
        label == "香菇" -> "fresh_shiitake"; label == "蘑菇" -> "fresh_mushroom"; label == "金针菇" -> "fresh_enoki"; label == "鸡蛋" -> "egg"
        label == "白菜" -> "fresh_cabbage"; label == "生菜" -> "fresh_lettuce"; label == "油麦菜" -> "fresh_youcai"
        label == "空心菜" -> "fresh_water_spinach"; label == "芹菜" -> "fresh_celery"; label == "韭菜" -> "fresh_chive"
        label == "其他生鲜" -> "fresh_other"
        label.containsAny("猪","牛","羊","鸡胸","鸭腿") -> "meat"
        label.containsAny("鱼") -> "fish"
        else -> "vegetable"
    }
    "groceries" -> when {
        label == "芝士" -> "groceries_cheese"; label == "大米" -> "groceries_rice_bag"; label == "面条" -> "groceries_noodle_bundle"; label == "麦片" -> "groceries_oats"
        label == "芝麻" -> "groceries_sesame"; label == "白醋" -> "groceries_white_vinegar"; label == "抽纸盒" -> "groceries_tissue_box"
        label == "低筋粉" -> "groceries_flour"; label == "锅盖" -> "groceries_pot_lid"; label == "食品夹" -> "groceries_food_tongs"; label == "收纳架" -> "groceries_storage_rack"
        label == "啤酒" -> "groceries_beer"
        label == "饮料" -> "groceries_bottled_drink"
        label == "纯牛奶" -> "milk_carton"; label == "牛奶" -> "milk_case"; label == "酸奶" -> "yogurt"; label == "豆奶" -> "soy"; label == "乳饮料" -> "drink_box"
        label == "薯片" -> "chips"; label == "巧克力" -> "chocolate"; label == "辣条" -> "spicy_sticks"; label == "糖果" -> "candy"; label == "坚果" -> "nuts"
        label == "方便面" -> "noodle_cup"; label in setOf("米线","米粉") -> "dry_noodle"; label == "自热锅" -> "self_hotpot"; label == "罐头" -> "food_can"
        label == "火腿肠" -> "ham_sausage"; label == "午餐肉" -> "luncheon_meat"; label == "速冻水饺" -> "dumpling"; label == "冷冻披萨" -> "pizza"; label == "冰淇淋" -> "icecream"
        label == "汤圆" -> "rice_balls"; label == "手抓饼" -> "pancake"
        label == "纸巾" -> "tissue_box"; label == "卫生巾" -> "sanitary_pad"; label in setOf("洗脸巾","湿巾") -> "wet_wipe"; label == "垃圾袋" -> "trash_bag"
        label == "洗洁精" -> "bottle_pump"; label == "保鲜" -> "cling_wrap"
        label == "食盐" -> "shaker"; label in setOf("酱油","陈醋","蚝油","料酒") -> "sauce_label_bottle"
        label in setOf("香油","花生油","菜籽油","玉米油","其他油","辣椒油") -> "oil_label_bottle"
        label == "花椒" -> "peppercorn"; label == "八角" -> "star_anise"; label == "香叶" -> "bay_leaf"; label == "桂皮" -> "cinnamon"
        label in setOf("黄油","奶油") -> "dairy_label_jar"
        label == "其他调料" -> "seasoning_other"
        label in setOf("其他用品", "其他用", "其他百货") -> "groceries_other_use"
        label in setOf("白糖","红糖","黄糖","淀粉","酵母粉","泡打粉","低筋粉","可可粉","抹茶粉") -> "label_badge"
        label.containsAny("奶","饮料","水") -> "bottle"
        label.containsAny("纸","巾","袋","膜") -> "paper"
        label.containsAny("糖","粉","料","油") -> "jar"
        else -> "bag"
    }
    "home_daily" -> when {
        label == "餐盘" -> "home_plate"; label == "碟子" -> "home_dish"; label == "炉子" -> "home_stove"; label == "刮勺" -> "home_scraper"; label == "餐具" -> "home_cutlery"
        label == "洗发水" -> "shampoo"; label == "沐浴露" -> "shower_gel"; label == "护发素" -> "conditioner"
        label == "发膜" -> "home_hair_mask"; label == "柔顺剂" -> "home_softener"; label == "洗衣凝珠" -> "home_laundry_pods"
        label == "美工刀" -> "home_utility_knife"; label == "胶带" -> "home_tape"; label == "手套" -> "home_gloves"
        label == "贴纸" -> "home_sticker"
        label == "保护套" -> "home_condom"; label == "特殊用品" -> "home_special"
        label == "其他用品" -> "home_other"; label == "其他工具" -> "home_other_tool"
        label == "漱口水" -> "home_mouthwash"; label == "洗手液" -> "home_handsoap"; label == "洗面奶" -> "home_facewash"; label == "卸妆水" -> "home_makeup_remover"
        label == "洗衣液" -> "home_laundry_liquid"; label == "消毒液" -> "home_disinfectant"; label == "衣领净" -> "home_collar_cleaner"
        label == "卷纸" -> "home_roll_paper"; label in setOf("纸巾", "抽纸") -> "home_tissue"; label == "厨房纸" -> "home_kitchen_paper"; label == "湿巾" -> "home_wet_wipe"
        label == "拖把" -> "home_mop"; label == "扫帚" -> "home_broom"; label == "簸箕" -> "home_dustpan"; label == "抹布" -> "home_cloth"
        label == "钢丝球" -> "home_steel_wool"; label == "马桶刷" -> "home_toilet_brush"
        label == "收纳盒" -> "home_storage_box"; label == "收纳箱" -> "home_storage_bin"; label == "衣架" -> "home_hanger"
        label == "晾衣架" -> "home_drying_rack"; label == "挂钩" -> "home_hook"; label == "螺丝刀" -> "home_screwdriver"; label == "扳手" -> "home_wrench"
        label == "床单" -> "home_bedsheet"; label == "被套" -> "home_duvet_cover"; label == "坐垫" -> "home_cushion"
        label == "桶盆" -> "home_bucket_basin"; label == "伞" -> "home_umbrella"; label == "眼罩" -> "home_eye_mask"
        label == "砧板" -> "home_cutting_board"; label == "铲子" -> "home_spatula"; label == "汤勺" -> "home_ladle"; label == "漏勺" -> "home_skimmer"; label == "削皮刀" -> "home_peeler"
        label == "牙膏" -> "toothpaste"; label == "牙刷" -> "toothbrush"
        label == "肥皂" -> "square_soap"; label == "香皂" -> "rounded_soap"
        label.containsAny("菜刀","削皮刀") -> "knife"
        label.containsAny("拖把","扫帚","簸箕","马桶刷") -> "broom"
        label.containsAny("收纳盒","收纳箱") -> "storage"
        label.containsAny("衣架","晾衣架","挂钩") -> "hanger"
        label == "剪刀" -> "scissors"; label.containsAny("针线盒","纽扣") -> "sewing"
        label.containsAny("水","液","乳","膏","皂","洗面","卸妆") -> "bottle_pump"
        label.containsAny("纸","巾") -> "paper"
        label.containsAny("锅") -> "pot"; label.containsAny("杯") -> "mug"; label.containsAny("板","铲","勺") -> "jar"
        else -> "tool"
    }
    "appliances" -> when {
        label == "洗衣机" -> "washer"; label == "烘干机" -> "dryer"; label == "电视机" -> "television"; label == "空调" -> "aircon"; label == "热水器" -> "water_heater"
        label == "电饭煲" -> "rice_cooker"; label == "电煮锅" -> "electric_pot"; label == "高压锅" -> "pressure_cooker"
        label in setOf("微波炉","烤箱") -> "oven"; label == "油烟机" -> "range_hood"; label == "燃气灶" -> "gas_stove"; label == "空气炸锅" -> "air_fryer"; label.containsAny("豆浆机","破壁机") -> "blender"
        label == "吸尘器" || label == "扫地机" -> "vacuum"; label == "除螨仪" -> "mite_vacuum"; label == "电风扇" -> "electric_fan"
        label == "床" -> "bed"; label == "床垫" -> "mattress"; label == "衣柜" -> "wardrobe"; label == "桌子" -> "table"; label == "沙发" -> "sofa"; label == "画" -> "wall_art"
        label == "加湿器" -> "humidifier"; label == "空气净化" -> "air_purifier"
        label == "电瓶" -> "battery"
        label == "鞋柜" -> "shoe_cabinet"; label == "书架" -> "bookshelf"; label == "置物架" -> "storage_shelf"; label == "电视柜" -> "tv_cabinet"
        label == "其他家具" -> "other_furniture"; label == "其他家电" -> "other_appliance"
        label == "台灯" -> "table_lamp"; label in setOf("灯","灯泡") -> "light_fixture"; label == "插排" -> "power_strip"; label == "插座" -> "socket"
        label.containsAny("柜","桌","架") -> "furniture"; else -> "appliance"
    }
    "fashion" -> when {
        label == "外套" -> "fashion_coat"; label == "风衣" -> "fashion_trench"
        label == "毛衣" -> "fashion_sweater"; label == "卫衣" -> "fashion_hoodie"
        label == "T恤" -> "fashion_tshirt"; label == "衬衫" -> "fashion_shirt"
        label == "罩衫" -> "fashion_blouse"; label == "睡裙" -> "fashion_nightdress"; label == "马甲" -> "fashion_vest"
        label == "睡衣" -> "fashion_pajamas"; label == "羽绒服" -> "fashion_down_coat"; label == "鞋子" -> "fashion_shoes"
        label == "裤子" || label == "秋裤" || label == "打底裤" -> "pants"
        label == "裙子" -> "skirt"
        label == "内裤" -> "underwear"
        label == "袜子" -> "socks"
        label == "背包" -> "backpack"
        label == "帽子" -> "hat"
        label == "皮带" -> "belt"
        label == "围巾" -> "scarf"
        label == "手套" -> "glove"
        label == "口红" -> "lipstick"
        label == "香水" -> "perfume"
        label == "理发" -> "fashion_haircut"; label == "烫染" -> "fashion_hairdye"
        label == "美甲" -> "fashion_manicure"; label == "指甲油" -> "fashion_nail_polish"; label == "美容" -> "fashion_beauty"
        label == "洗面奶" -> "fashion_cleanser"; label == "水乳" -> "fashion_lotion"
        label == "面霜" -> "fashion_cream"; label == "眼霜" -> "fashion_eyecream"; label == "精华" -> "fashion_serum"
        label == "剃须泡沫" -> "fashion_shaving_foam"
        label == "粉底液" -> "fashion_foundation"; label == "眼影" -> "fashion_eyeshadow"; label == "特殊服饰" -> "fashion_costume"
        label == "球鞋" -> "fashion_sneaker"; label == "皮鞋" -> "fashion_leather_shoe"
        label == "凉鞋" -> "fashion_sandal"; label == "拖鞋" -> "fashion_slipper"
        label.containsAny("水乳","霜","精华","粉底","口红","香水","眼影","美容","美甲") -> "cosmetic"
        label.containsAny("包","帽","带","围巾","手套") -> "accessory"
        else -> "shirt"
    }
    "travel" -> when {
        label in setOf("高铁", "高铁票") -> "travel_highspeed"; label in setOf("火车", "火车票") -> "travel_train"; label in setOf("飞机", "飞机票") -> "travel_plane"
        label in setOf("客车", "客车票") -> "travel_coach"; label == "船票" -> "travel_ship"; label == "渡轮" -> "travel_ferry"
        label == "出租车" -> "travel_taxi"; label == "网约车" -> "travel_ride"; label == "租车费" -> "travel_rental"
        label == "公交" -> "travel_bus"; label == "地铁" -> "travel_metro"
        label == "公交卡" -> "travel_bus_card"; label == "地铁卡" -> "travel_metro_card"; label == "共享单车" -> "travel_bicycle"; label == "共享电车" -> "travel_scooter"
        label == "汽油费" -> "travel_fuel"; label == "充电费" -> "travel_charge"; label == "洗车费" -> "travel_carwash"; label == "停车费" -> "travel_parking"
        label == "过路费" -> "travel_toll"; label == "ETC" -> "travel_etc"; label == "年检费" -> "travel_inspection"; label == "修车费" -> "travel_repair"; label == "车保养" -> "travel_service"
        label == "酒店" -> "travel_hotel"; label == "民宿" -> "travel_homestay"; label == "青旅" -> "travel_hostel"
        label == "门票" -> "travel_ticket"; label == "缆车" -> "travel_cablecar"; label == "游乐园票" -> "travel_ferris"; label == "水上乐园" -> "travel_waterpark"
        label == "纪念品" -> "travel_souvenir"; label == "特产" -> "travel_local"; label == "免税品" -> "travel_dutyfree"; label == "旅游团费" -> "travel_group"
        label == "改签费" -> "travel_change_fee"; label in setOf("退票费", "退款手续费") -> "travel_refund_fee"
        else -> "travel_luggage"
    }
    "digital" -> when {
        label == "手机" -> "digital_phone"; label == "平板" -> "digital_tablet"; label == "电脑" -> "digital_laptop"
        label == "相机" -> "digital_camera"; label == "摄像机" -> "digital_camcorder"; label == "耳机" -> "digital_headphones"
        label == "充电器" -> "digital_charger"; label == "数据线" -> "digital_cable"; label == "充电宝" -> "digital_powerbank"; label == "无线充" -> "digital_wireless"
        label == "手机壳" -> "digital_phone_case"; label == "平板壳" -> "digital_tablet_case"
        label == "手机膜" -> "digital_phone_film"; label == "电脑膜" -> "digital_computer_film"; label == "散热背夹" -> "digital_fan"
        label == "键盘" -> "digital_keyboard"; label == "鼠标" -> "digital_mouse"; label == "鼠标垫" -> "digital_mousepad"; label == "显示器" -> "digital_monitor"
        label == "手机支架" -> "digital_phone_stand"; label == "平板支架" -> "digital_tablet_stand"; label == "电脑支架" -> "digital_computer_stand"
        label == "蓝牙音箱" -> "digital_speaker"; label == "麦克风" -> "digital_microphone"; label == "声卡" -> "digital_soundcard"
        label == "硬盘" -> "digital_drive"; label == "移动硬盘" -> "digital_external_drive"; label == "U盘" -> "digital_usb"; label == "TF卡" -> "digital_tf"; label == "读卡器" -> "digital_reader"; label == "U盘套" -> "digital_usbcase"
        label == "墨盒" -> "digital_ink"; label == "硒鼓" -> "digital_toner"
        label == "A4纸" -> "digital_a4_paper"; label == "相纸" -> "digital_photo_paper"; label == "标签纸" -> "digital_label_paper"; label == "打印头" -> "digital_printhead"
        label == "车充" -> "digital_carcharger"; label == "扩展坞" -> "digital_dock"; label == "话费" -> "digital_phonefee"; label == "流量" -> "digital_signal"
        label == "宽带" -> "digital_broadband"; label == "路由器" -> "digital_router"; label == "网线" -> "digital_network"
        label == "手表" -> "digital_watch"; label == "手环" -> "digital_band"; label == "表带" -> "digital_watch_strap"; label == "VR设备" -> "digital_vr"; label == "云台" -> "digital_gimbal"
        else -> "digital_accessory"
    }
    "health" -> when {
        label == "挂号" -> "health_registration"; label == "诊疗费" -> "health_doctor"; label == "体检" -> "health_checkup"; label == "疫苗" -> "health_vaccine"; label == "牙科" -> "health_tooth"
        label == "感冒药" -> "health_cold"; label == "胃药" -> "health_stomach"; label == "退烧药" -> "health_fever"; label == "止咳药" -> "health_cough"; label == "眼药水" -> "health_eye"
        label == "创可贴" -> "health_bandage"; label == "碘伏" -> "health_iodine"; label == "绷带" -> "health_roll"; label == "口罩" -> "health_mask"; label == "棉签" -> "health_swab"
        label == "保健品" -> "health_supplement"; label == "钙片" -> "health_bone"; label == "维生素" -> "health_vitamin"; label == "鱼油" -> "health_fishoil"; label == "蛋白粉" -> "health_protein"
        label == "推拿" -> "health_tuina"; label == "针灸" -> "health_acupuncture"; label == "拔罐" -> "health_cupping"; label == "理疗" -> "health_therapy"; label == "按摩" -> "health_massage"
        label == "健身卡" -> "health_gym"; label == "私教费" -> "health_trainer"; label == "瑜伽垫" -> "health_yoga"; label == "哑铃" -> "health_dumbbell"
        else -> "health_kit"
    }
    "housing" -> when (label) {
        "房租" -> "housing_rent"; "房贷" -> "housing_mortgage"
        "暖气费" -> "housing_heating"; "物业费" -> "housing_property"
        "垃圾清运" -> "housing_garbage"; "其他居住" -> "housing_other"
        "水费" -> "water_fee"; "电费" -> "electric_fee"; "燃气费" -> "gas_fee"
        "修水管" -> "pipe_repair"; "疏通" -> "unclog"; "开锁", "换锁" -> "unlock"
        "门禁卡" -> "access_card"; "地毯" -> "housing_carpet"; "灯具维修" -> "housing_light_repair"
        "窗帘" -> "housing_curtain"; "窗纱" -> "housing_screen"
        else -> "house"
    }
    "social" -> when (label) {
        "压岁钱" -> "social_red_packet"; "随礼" -> "social_gift_money"; "份子钱" -> "social_envelope"; "慰问金" -> "social_condolence"
        "请客吃饭" -> "social_host_meal"; "家庭聚餐" -> "social_family_meal"; "朋友聚餐" -> "social_friend_meal"; "团建" -> "social_team"
        "婚宴" -> "social_wedding"; "寿宴" -> "social_longevity"; "满月酒" -> "social_baby"; "升学宴" -> "social_graduation"
        "生日礼物" -> "social_birthday_gift"; "结婚礼物" -> "social_wedding_gift"; "伴手礼" -> "social_souvenir"; "鲜花" -> "social_flowers"
        "祝福红包" -> "social_blessing_packet"
        else -> "social_chat"
    }
    "entertainment" -> when (label) {
        "电影票" -> "movie_ticket"; "演出票" -> "stage_ticket"; "演唱会" -> "concert"; "话剧" -> "theater_masks"
        "KTV" -> "microphone"; "桌游" -> "dice"; "密室逃脱" -> "escape_lock"; "剧本杀" -> "script_book"
        "电玩城" -> "arcade"; "网吧" -> "internet_cafe"; "棋牌室" -> "chess"; "台球室" -> "billiards"
        "彩票" -> "lottery_ticket"; "双色球" -> "double_ball"; "大乐透" -> "lotto_balls"
        "手游" -> "mobile_game"; "端游" -> "pc_game"; "买断游戏" -> "game_box"; "卡带" -> "cartridge"
        "动漫周边" -> "anime"; "手办" -> "figurine"; "模型" -> "model_kit"; "拼装" -> "building_blocks"
        else -> "game"
    }
    "study" -> "study_${when (label) {
        "签字笔" -> "signature_pen"; "圆珠笔" -> "ball_pen"; "铅笔" -> "pencil"; "钢笔" -> "fountain_pen"
        "橡皮" -> "eraser"; "修正带" -> "correction_tape"; "尺子" -> "ruler"; "圆规" -> "compass"; "量角器" -> "protractor"
        "笔记本" -> "notebook"; "草稿本" -> "draft_book"; "活页本" -> "binder_book"; "单词本" -> "word_cards"; "手账本" -> "planner"
        "文件夹" -> "folder"; "文件袋" -> "file_bag"; "档案盒" -> "archive_box"; "票据夹" -> "clipboard"
        "标签纸" -> "label_strip"; "便利贴" -> "sticky_note"; "荧光笔" -> "highlighter"
        "订书机" -> "stapler"; "订书钉" -> "staples"; "回形针" -> "paperclip"; "长尾夹" -> "binder_clip"
        "透明胶" -> "clear_tape"; "双面胶" -> "double_tape"; "美纹纸" -> "masking_tape"; "胶水" -> "glue"
        "教科书" -> "textbook"; "课外书" -> "reading_book"; "小说" -> "novel"; "漫画" -> "comic"; "杂志" -> "magazine"
        "考研资料" -> "graduate_exam"; "考公资料" -> "civil_exam"; "教辅" -> "tutorial_books"; "试卷" -> "exam_paper"
        "网课" -> "online_class"; "培训班" -> "training_school"; "驾校" -> "driving_school"; "兴趣班" -> "hobby_class"
        "报名费" -> "registration_fee"; "资料费" -> "material_fee"; "指导费" -> "guidance_fee"; "打印复印" -> "printing"; "装订" -> "binding"
        else -> "stationery_box"
    }}"
    "pets" -> when (label) {
        "猫粮" -> "cat_food"; "狗粮" -> "dog_food"; "罐头" -> "food_can"; "零食" -> "pet_treat"
        "羊奶粉" -> "milk_carton"; "猫砂" -> "cat_litter"; "猫抓板" -> "scratch_board"; "狗绳" -> "pet_leash"
        "宠物窝" -> "pet_bed"; "尿垫" -> "sanitary_pad"; "宠物玩具" -> "pet_toy"; "咬胶" -> "pet_bone"
        "逗猫棒" -> "pet_wand"; "飞盘" -> "pet_disc"; "疫苗" -> "pet_syringe"; "驱虫" -> "medicine"
        "绝育" -> "pet_neuter"; "看病" -> "medical"; "体检" -> "clipboard"; "宠物洗澡" -> "pet_bath"
        "美容" -> "scissors"; "宠物" -> "pet_boarding"; else -> "receipt"
    }
    "finance" -> when (label) {
        "保险费" -> "insurance"; "车险" -> "car_insurance"; "寿险" -> "life_insurance"
        "医疗险" -> "medical_insurance"; "意外险" -> "accident_insurance"; "股票" -> "stock_chart"
        "基金" -> "fund_chart"; "虚拟货币" -> "crypto_coin"; "理财" -> "wealth"
        "银行手续费" -> "receipt"; "外币兑换" -> "currency_exchange"; else -> "wallet"
    }
    "subscriptions" -> when (label) {
        "GPT订阅" -> "gpt"
        "API调用" -> "api"
        "其他会员" -> "member_card"
        "视频会员" -> "video_player"
        "音乐会员" -> "music_stream"
        "网文订阅" -> "web_reading"
        "游戏月卡" -> "game_subscription"
        "云盘会员" -> "cloud_drive"
        "云服务器" -> "server"
        "软件订阅" -> "app"
        "软件买断" -> "software_buyout"
        else -> "subscription_other"
    }
    "misc" -> when (label) {
        "快递运费" -> "shipping_fee"
        "数字藏品" -> "digital_collectible"; "加密资产" -> "crypto_coin"; "捐款" -> "donation"
        "水滴筹" -> "crowdfunding"; "慈善" -> "charity"; "罚款" -> "fine"
        "滞纳金" -> "late_fee"; "赔偿" -> "compensation"; "备用金" -> "reserve_fund"
        "备忘支出" -> "memo_expense"; else -> "missed_entry"
    }
    else -> "misc"
}

private fun String.containsAny(vararg words: String): Boolean = words.any(::contains)

private fun multiLeafOrdinal(item: MultiExpenseItem): Int =
    allMultiExpenseItems.indexOfFirst { it.id == item.id }.coerceAtLeast(0)

/** A 9-bit permutation gives every shipped leaf its own exact RGB value. */
private fun multiLeafColorCode(item: MultiExpenseItem): Int {
    val code = (multiLeafOrdinal(item) * 301) and 0x1FF
    val red = 64 + (code and 0x1F) * 5
    val green = 64 + ((code shr 5) and 0x0F) * 10
    val blue = 104 + ((code xor (code shr 3)) and 0x0F) * 7
    return (red shl 16) or (green shl 8) or blue
}

private fun multiLeafAccent(item: MultiExpenseItem): Color {
    when (item.label) {
        "白糖" -> return Color(0xFFE4E2D8)
        "红糖" -> return Color(0xFFA8553D)
        "黄糖" -> return Color(0xFFD6A12C)
        "淀粉" -> return Color(0xFFBFC9D3)
        "酵母粉" -> return Color(0xFFD29A62)
        "泡打粉" -> return Color(0xFF9474C4)
        "低筋粉" -> return Color(0xFF73A8C8)
        "可可粉" -> return Color(0xFF87543C)
        "抹茶粉" -> return Color(0xFF75A45D)
        "其他用品", "其他用", "其他百货" -> return Color(0xFFFFC83D)
    }
    val rgb = multiLeafColorCode(item)
    return Color(
        red = ((rgb shr 16) and 0xFF) / 255f,
        green = ((rgb shr 8) and 0xFF) / 255f,
        blue = (rgb and 0xFF) / 255f,
        alpha = 1f
    )
}

internal fun multiLeafIconKindFor(item: MultiExpenseItem): String = leafIconSpec(item).kind

internal fun multiLeafVisualFingerprint(item: MultiExpenseItem): String =
    "${leafIconSpec(item).kind}:${multiLeafColorCode(item)}"
