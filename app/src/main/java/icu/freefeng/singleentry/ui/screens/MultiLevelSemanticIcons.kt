package icu.freefeng.singleentry.ui.screens

import android.graphics.Paint as AndroidPaint
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas

internal val newSemanticLeafKinds = setOf(
    "cat_food","dog_food","pet_treat","cat_litter","scratch_board","pet_leash","pet_bed","pet_toy","pet_bone","pet_wand","pet_disc","pet_syringe","pet_neuter","pet_bath","pet_boarding","receipt",
    "insurance","car_insurance","life_insurance","medical_insurance","accident_insurance","stock_chart","fund_chart","crypto_coin","wealth","currency_exchange","wallet",
    "digital_collectible","donation","charity","crowdfunding","fine","late_fee","compensation","reserve_fund","memo_expense","missed_entry","shipping_fee",
    "movie_ticket","stage_ticket","concert","theater_masks","microphone","dice","escape_lock","script_book","arcade","internet_cafe","pc_game","chess","billiards","lottery_ticket","double_ball","lotto_balls","mobile_game","game_box","cartridge","anime","figurine","model_kit","building_blocks"
)

internal fun DrawScope.drawNewSemanticLeafIcon(kind: String, accent: Color, ink: Color) {
    val pale = accent.copy(alpha = .16f)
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
        drawContext.canvas.nativeCanvas.drawText(value, p(x, y).x, p(x, y).y, paint)
    }
    fun bowl() {
        arc(0f, 180f, 5f, 8f, 14f, 11f, accent, 1.5f)
        line(6f, 13f, 18f, 13f)
        arc(190f, 160f, 7f, 6f, 10f, 7f, ink)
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

    when (kind) {
            "cat_food", "dog_food" -> { bowl(); text(if(kind=="cat_food") "CAT" else "DOG",12f,12f,3.2f);if(kind=="cat_food"){line(7f,7f,5f,4f);line(17f,7f,19f,4f)}else{arc(200f,140f,4f,3f,6f,7f,accent);arc(200f,140f,14f,3f,6f,7f,accent)} }
            "pet_treat" -> { rect(5f,5f,14f,16f,pale,2f,true);circle(12f,13f,3f,accent.copy(alpha=.38f));repeat(4){i->circle(8f+i*2.6f,8f+(i%2)*2f,.7f,accent)} }
            "cat_litter" -> { val q=Path().apply{moveTo(p(4f,9f).x,p(4f,9f).y);lineTo(p(20f,9f).x,p(20f,9f).y);lineTo(p(18f,19f).x,p(18f,19f).y);lineTo(p(6f,19f).x,p(6f,19f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.2f*u));repeat(5){i->circle(8f+(i%3)*4f,13f+(i/3)*3f,.8f,accent)} }
            "scratch_board" -> { rect(8f,4f,8f,15f,Color(0xFFC89B6E).copy(alpha=.45f),1f,true);line(6f,20f,18f,20f,accent,2f);repeat(4){i->line(9f,7f+i*3f,15f,6f+i*3f,ink,.8f)} }
            "pet_leash" -> { arc(15f,310f,5f,4f,13f,13f,accent,1.9f);line(16f,16f,21f,21f,ink,2f);rect(18f,18f,4f,4f,pale,1f,true) }
            "pet_bed" -> { rect(4f,11f,16f,8f,pale,4f,true);arc(180f,180f,6f,6f,12f,10f,accent,1.6f);circle(12f,14f,2f,accent.copy(alpha=.3f)) }
            "pet_toy" -> { circle(10f,13f,6f,pale,true);repeat(3){i->arc(i*120f,70f,5f,8f,10f,10f,accent,1.4f)};line(15f,8f,20f,4f,accent) }
            "pet_bone" -> { line(7f,17f,17f,7f,Color(0xFFE6D7B6),4f);circle(6f,18f,2.3f,Color(0xFFE6D7B6),true);circle(8f,20f,2f,Color(0xFFE6D7B6),true);circle(16f,6f,2f,Color(0xFFE6D7B6),true);circle(18f,8f,2.3f,Color(0xFFE6D7B6),true) }
            "pet_wand" -> { line(5f,20f,16f,6f,accent,1.8f);arc(280f,220f,14f,4f,7f,8f,ink,1.2f);repeat(3){i->line(18f,9f,20f+i%2,13f+i*2f,accent)} }
            "pet_disc" -> { arc(180f,180f,4f,7f,16f,12f,accent,2f);arc(0f,180f,4f,10f,16f,9f,ink,1.2f);line(7f,12f,17f,12f) }
            "pet_syringe" -> { line(5f,19f,18f,6f,accent,2.8f);rect(10f,8f,7f,4f,Color(0xFFF8FAFC),.6f,true);line(16f,5f,20f,9f);line(4f,17f,7f,20f) }
            "pet_neuter" -> { circle(9f,11f,5f,pale,true);circle(15f,15f,5f,pale,true);line(6f,18f,18f,6f,Color(0xFFE05F67),2f) }
            "pet_bath" -> { rect(4f,12f,16f,7f,pale,3f,true);circle(7f,9f,2f,accent.copy(alpha=.3f),true);circle(12f,6f,2.5f,accent.copy(alpha=.25f),true);circle(17f,9f,1.7f,accent.copy(alpha=.4f),true) }
            "pet_boarding" -> { rect(5f,10f,14f,10f,pale,1f,true);line(3f,11f,12f,3f);line(12f,3f,21f,11f);rect(10f,14f,4f,6f,accent.copy(alpha=.35f),1f);circle(8f,14f,1.2f,accent);circle(16f,14f,1.2f,accent) }
            "receipt" -> { rect(6f,3f,12f,18f,Color(0xFFF8FAFC),1f,true);repeat(4){i->line(9f,7f+i*3f,15f,7f+i*3f,if(i==3)accent else ink,1f)} }
            "insurance", "medical_insurance", "accident_insurance" -> { val q=Path().apply{moveTo(p(12f,3f).x,p(12f,3f).y);lineTo(p(20f,7f).x,p(20f,7f).y);lineTo(p(18f,16f).x,p(18f,16f).y);lineTo(p(12f,21f).x,p(12f,21f).y);lineTo(p(6f,16f).x,p(6f,16f).y);lineTo(p(4f,7f).x,p(4f,7f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.2f*u));text(if(kind=="medical_insurance") "+" else if(kind=="accident_insurance") "!" else "✓",12f,15f,7f) }
            "car_insurance" -> { rect(4f,10f,16f,7f,pale,2f,true);line(7f,10f,10f,6f);line(10f,6f,16f,6f);line(16f,6f,19f,10f);circle(8f,18f,1.5f,accent);circle(17f,18f,1.5f,accent);circle(19f,5f,3f,accent.copy(alpha=.28f),true);text("✓",19f,6.5f,3.2f) }
            "life_insurance" -> { val q=Path().apply{moveTo(p(12f,20f).x,p(12f,20f).y);cubicTo(p(2f,14f).x,p(2f,14f).y,p(4f,5f).x,p(4f,5f).y,p(10f,7f).x,p(10f,7f).y);cubicTo(p(12f,3f).x,p(12f,3f).y,p(20f,5f).x,p(20f,5f).y,p(20f,11f).x,p(20f,11f).y);cubicTo(p(20f,15f).x,p(20f,15f).y,p(15f,18f).x,p(15f,18f).y,p(12f,20f).x,p(12f,20f).y);close()};drawPath(q,accent.copy(alpha=.34f));drawPath(q,ink,style=Stroke(1.2f*u));line(7f,12f,10f,12f);line(10f,12f,12f,9f,accent);line(12f,9f,14f,15f,accent);line(14f,15f,18f,15f) }
            "stock_chart" -> { line(4f,20f,4f,4f);line(4f,20f,21f,20f);val q=Path().apply{moveTo(p(6f,16f).x,p(6f,16f).y);lineTo(p(10f,12f).x,p(10f,12f).y);lineTo(p(13f,14f).x,p(13f,14f).y);lineTo(p(19f,6f).x,p(19f,6f).y)};drawPath(q,accent,style=Stroke(2f*u,cap=StrokeCap.Round));line(16f,6f,19f,6f);line(19f,6f,19f,9f) }
            "fund_chart" -> { circle(12f,12f,8f,pale,true);val q=Path().apply{moveTo(p(12f,12f).x,p(12f,12f).y);lineTo(p(12f,4f).x,p(12f,4f).y);arcTo(androidx.compose.ui.geometry.Rect(p(4f,4f),p(20f,20f)),-90f,110f,false);close()};drawPath(q,accent.copy(alpha=.55f));line(12f,12f,18f,17f) }
            "crypto_coin" -> { circle(12f,12f,8f,Color(0xFFF0C55A),true);text("₿",12f,15f,7f);line(9f,4f,9f,20f,accent,.8f) }
            "wealth" -> { val q=Path().apply{moveTo(p(8f,5f).x,p(8f,5f).y);lineTo(p(16f,5f).x,p(16f,5f).y);lineTo(p(14f,9f).x,p(14f,9f).y);cubicTo(p(22f,15f).x,p(22f,15f).y,p(18f,21f).x,p(18f,21f).y,p(12f,21f).x,p(12f,21f).y);cubicTo(p(6f,21f).x,p(6f,21f).y,p(2f,15f).x,p(2f,15f).y,p(10f,9f).x,p(10f,9f).y);close()};drawPath(q,pale);drawPath(q,ink,style=Stroke(1.2f*u));text("¥",12f,17f,6f) }
            "currency_exchange" -> { circle(8f,9f,4f,pale,true);text("$",8f,11f,4f);circle(16f,16f,4f,accent.copy(alpha=.25f),true);text("¥",16f,18f,4f);line(8f,15f,13f,10f,accent,1.6f);line(11f,10f,13f,10f);line(13f,10f,13f,12f) }
            "wallet" -> { rect(3f,7f,18f,12f,pale,2f,true);rect(13f,10f,9f,6f,accent.copy(alpha=.35f),1f,true);circle(16f,13f,.8f,ink);line(5f,5f,17f,5f,accent,1.4f) }
            "digital_collectible" -> { rect(4f,4f,16f,16f,pale,1f,true);val q=Path().apply{moveTo(p(7f,16f).x,p(7f,16f).y);lineTo(p(11f,10f).x,p(11f,10f).y);lineTo(p(14f,14f).x,p(14f,14f).y);lineTo(p(17f,9f).x,p(17f,9f).y);lineTo(p(19f,16f).x,p(19f,16f).y);close()};drawPath(q,accent.copy(alpha=.4f));circle(8f,8f,1.5f,Color(0xFFF0C55A)) }
            "donation", "charity" -> { val q=Path().apply{moveTo(p(12f,18f).x,p(12f,18f).y);cubicTo(p(4f,14f).x,p(4f,14f).y,p(5f,7f).x,p(5f,7f).y,p(10f,8f).x,p(10f,8f).y);cubicTo(p(12f,5f).x,p(12f,5f).y,p(19f,6f).x,p(19f,6f).y,p(19f,11f).x,p(19f,11f).y);cubicTo(p(19f,14f).x,p(19f,14f).y,p(15f,17f).x,p(15f,17f).y,p(12f,18f).x,p(12f,18f).y);close()};drawPath(q,accent.copy(alpha=.42f));drawPath(q,ink,style=Stroke(1.1f*u));if(kind=="charity") line(4f,21f,20f,21f,accent,2f) }
            "crowdfunding" -> { val q=Path().apply{moveTo(p(12f,3f).x,p(12f,3f).y);cubicTo(p(7f,10f).x,p(7f,10f).y,p(5f,13f).x,p(5f,13f).y,p(5f,16f).x,p(5f,16f).y);cubicTo(p(5f,22f).x,p(5f,22f).y,p(19f,22f).x,p(19f,22f).y,p(19f,16f).x,p(19f,16f).y);cubicTo(p(19f,12f).x,p(19f,12f).y,p(15f,7f).x,p(15f,7f).y,p(12f,3f).x,p(12f,3f).y);close()};drawPath(q,pale);drawPath(q,accent,style=Stroke(1.4f*u));text("+",12f,18f,6f) }
            "fine" -> { rect(5f,4f,14f,17f,Color(0xFFF8FAFC),1f,true);text("!",12f,12f,7f);line(8f,17f,16f,17f,Color(0xFFE05F67),2f) }
            "late_fee" -> { circle(12f,12f,8f,pale,true);line(12f,12f,12f,7f,accent,1.7f);line(12f,12f,17f,15f,ink,1.7f);circle(12f,12f,1f,accent);text("¥",19f,20f,3.5f) }
            "compensation" -> { line(4f,10f,10f,14f,accent,3f);line(20f,10f,14f,14f,ink,3f);circle(12f,14f,3f,pale,true);line(8f,18f,16f,18f,accent,2f) }
            "reserve_fund" -> { rect(4f,7f,16f,13f,pale,2f,true);circle(12f,13f,4f,Color.Transparent,true);line(12f,10f,12f,16f,accent);line(9f,13f,15f,13f,accent);rect(8f,3f,8f,5f,accent.copy(alpha=.3f),1f,true) }
            "memo_expense" -> { rect(5f,3f,14f,18f,Color(0xFFF8FAFC),1f,true);line(8f,8f,16f,8f,accent);line(8f,12f,16f,12f);line(8f,16f,13f,16f);circle(18f,19f,3f,accent.copy(alpha=.35f),true);text("¥",18f,20.5f,3f) }
            "missed_entry" -> { rect(5f,4f,14f,16f,pale,1f,true);line(8f,9f,16f,9f);line(8f,13f,14f,13f);circle(18f,18f,3f,accent.copy(alpha=.35f),true);text("+",18f,20f,5f) }
            "shipping_fee" -> {
                val box = Path().apply {
                    moveTo(p(4f,9f).x,p(4f,9f).y);lineTo(p(12f,5f).x,p(12f,5f).y)
                    lineTo(p(20f,9f).x,p(20f,9f).y);lineTo(p(20f,19f).x,p(20f,19f).y)
                    lineTo(p(12f,22f).x,p(12f,22f).y);lineTo(p(4f,19f).x,p(4f,19f).y);close()
                }
                drawPath(box,Color(0xFFE6B56D).copy(alpha=.5f));drawPath(box,ink,style=Stroke(1.25f*u,cap=StrokeCap.Round))
                line(4f,9f,12f,13f,accent,1.3f);line(20f,9f,12f,13f,accent,1.3f);line(12f,13f,12f,22f,ink,1f)
                line(9f,6.5f,17f,10.5f,Color(0xFFFFF3D6),2.2f)
                circle(18.5f,5.5f,4f,Color(0xFFF8FAFC),true);text("¥",18.5f,7.2f,4.5f)
                repeat(3){i->line(1f,12f+i*3f,4f,12f+i*3f,accent,1.1f)}
            }
            "movie_ticket" -> { ticket();text("▶",12f,14.5f,4.5f) }
            "stage_ticket" -> { ticket();arc(180f,180f,8f,8f,8f,8f,accent,1.4f);line(8f,13f,16f,13f) }
            "concert" -> { circle(9f,17f,3f,pale,true);line(11f,15f,16f,5f,accent,2f);line(16f,5f,20f,5f);line(19f,5f,19f,14f,accent,2f);circle(18f,16f,3f,pale,true) }
            "theater_masks" -> { circle(8f,11f,5f,pale,true);circle(16f,13f,5f,accent.copy(alpha=.22f),true);arc(0f,180f,5f,10f,6f,4f,ink);arc(180f,180f,13f,13f,6f,4f,ink);circle(6f,9f,.7f,accent);circle(10f,9f,.7f,accent) }
            "microphone" -> { circle(12f,7f,4f,pale,true);rect(9f,4f,6f,10f,accent.copy(alpha=.3f),3f,true);arc(0f,180f,6f,7f,12f,11f,ink,1.4f);line(12f,18f,12f,22f);line(8f,22f,16f,22f) }
            "dice" -> { rect(4f,5f,15f,15f,pale,3f,true);repeat(3){i->circle(8f+i*3.8f,9f+i*3.2f,1f,accent)};circle(15f,8f,1f,accent);circle(8f,17f,1f,accent) }
            "escape_lock" -> { rect(5f,10f,14f,10f,pale,2f,true);arc(180f,180f,8f,3f,8f,12f,accent,1.8f);circle(12f,14f,1.5f,ink);line(12f,15f,12f,18f);line(18f,7f,22f,3f,Color(0xFFE05F67),2f) }
            "script_book" -> { rect(4f,5f,8f,15f,pale,1f,true);rect(12f,5f,8f,15f,accent.copy(alpha=.15f),1f,true);line(12f,6f,12f,20f,accent);text("剧",8f,14f,5f);text("本",16f,14f,5f) }
            "arcade" -> { rect(6f,3f,12f,18f,pale,2f,true);rect(8f,6f,8f,6f,Color(0xFF8BC4D9).copy(alpha=.45f),1f,true);line(9f,16f,12f,16f);line(10.5f,14.5f,10.5f,17.5f);circle(15f,16f,1f,accent) }
            "internet_cafe" -> { rect(3f,4f,18f,13f,pale,1.5f,true);line(12f,17f,12f,21f);line(8f,21f,16f,21f,accent,2f);text("@",12f,13f,6f) }
            "pc_game" -> { rect(3f,4f,18f,13f,pale,1.5f,true);line(12f,17f,12f,21f);line(8f,21f,16f,21f,accent,2f);text("PC",12f,13f,5.2f) }
            "chess" -> { circle(8f,8f,3f,accent.copy(alpha=.35f),true);rect(6f,11f,4f,7f,pale,1f,true);line(4f,19f,12f,19f);rect(14f,8f,5f,10f,accent.copy(alpha=.22f),1f,true);line(13f,19f,20f,19f);text("帅",16.5f,15f,3.5f) }
            "billiards" -> { circle(12f,12f,8f,Color(0xFFF8FAFC),true);circle(12f,12f,4f,accent.copy(alpha=.45f),true);text("8",12f,14f,4.5f);line(18f,18f,22f,22f,Color(0xFF8A6545),2f) }
            "lottery_ticket" -> { ticket();text("彩",12f,14.5f,4.5f) }
            "double_ball" -> { circle(9f,12f,5f,Color(0xFFE36568),true);circle(16f,12f,5f,Color(0xFF5F8DCE),true);text("2",12.5f,14f,4f) }
            "lotto_balls" -> { repeat(5){i->circle(5.5f+i*3.2f,10f+(i%2)*5f,2.3f,if(i%2==0)accent.copy(alpha=.45f) else pale,true)} }
            "mobile_game" -> { rect(7f,2f,10f,20f,pale,2f,true);line(9f,5f,15f,5f,accent);circle(12f,18f,.8f,accent);line(9f,12f,12f,12f);line(10.5f,10.5f,10.5f,13.5f);circle(14f,11f,.8f,accent) }
            "game_box" -> { rect(4f,5f,16f,15f,pale,2f,true);rect(7f,8f,10f,7f,accent.copy(alpha=.25f),1f,true);text("GAME",12f,13.5f,3.2f);circle(18f,18f,2f,accent,true) }
            "cartridge" -> { rect(5f,4f,14f,16f,pale,2f,true);rect(7f,7f,10f,7f,accent.copy(alpha=.28f),1f,true);repeat(5){i->line(7f+i*2.5f,18f,7f+i*2.5f,21f,Color(0xFFBF8A38),1.4f)} }
            "anime" -> { circle(12f,12f,8f,pale,true);line(5f,7f,8f,3f,accent);line(19f,7f,16f,3f,accent);circle(9f,11f,1.5f,ink);circle(15f,11f,1.5f,ink);arc(0f,180f,9f,14f,6f,4f,accent) }
            "figurine" -> { circle(12f,6f,3f,pale,true);rect(8f,9f,8f,8f,accent.copy(alpha=.25f),2f,true);line(8f,11f,4f,15f);line(16f,11f,20f,15f);line(10f,17f,8f,22f);line(14f,17f,16f,22f) }
            "model_kit" -> { rect(4f,7f,6f,6f,pale,1f,true);rect(14f,5f,6f,8f,accent.copy(alpha=.24f),1f,true);rect(8f,15f,8f,6f,Color(0xFFF8FAFC),1f,true);line(10f,10f,14f,9f,accent);line(12f,13f,12f,15f,accent) }
            "building_blocks" -> { rect(4f,13f,8f,7f,Color(0xFFE56A68).copy(alpha=.42f),1f,true);rect(12f,10f,8f,10f,Color(0xFF6FA6D8).copy(alpha=.42f),1f,true);rect(7f,5f,9f,7f,Color(0xFFF2C55E).copy(alpha=.48f),1f,true);repeat(3){i->circle(9f+i*3f,5f,.7f,ink)} }
        else -> Unit
    }
}
