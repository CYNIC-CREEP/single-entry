package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate

/** Object-first drawings for study labels. None of these rely on a Chinese label stamp. */
internal val studySemanticLeafKinds = setOf(
    "study_signature_pen", "study_ball_pen", "study_pencil", "study_fountain_pen",
    "study_eraser", "study_correction_tape", "study_ruler", "study_compass", "study_protractor",
    "study_notebook", "study_draft_book", "study_binder_book", "study_word_cards", "study_planner",
    "study_folder", "study_file_bag", "study_archive_box", "study_clipboard",
    "study_label_strip", "study_sticky_note", "study_highlighter",
    "study_stapler", "study_staples", "study_paperclip", "study_binder_clip",
    "study_clear_tape", "study_double_tape", "study_masking_tape", "study_glue",
    "study_textbook", "study_reading_book", "study_novel", "study_comic", "study_magazine",
    "study_graduate_exam", "study_civil_exam", "study_tutorial_books", "study_exam_paper",
    "study_online_class", "study_training_school", "study_driving_school", "study_hobby_class",
    "study_registration_fee", "study_material_fee", "study_guidance_fee", "study_printing", "study_binding",
    "study_stationery_box"
)

internal fun DrawScope.drawStudySemanticLeafIcon(kind: String, accent: Color, ink: Color) {
    StudyIconPainter(this, accent, ink).draw(kind.removePrefix("study_"))
}

private class StudyIconPainter(
    private val scope: DrawScope,
    private val accent: Color,
    private val ink: Color
) {
    private val pale = accent.copy(alpha = .18f)
    private val u = scope.size.minDimension / 24f
    private val ox = (scope.size.width - scope.size.minDimension) / 2f
    private val oy = (scope.size.height - scope.size.minDimension) / 2f
    private fun p(x: Float, y: Float) = Offset(ox + x * u, oy + y * u)
    private fun s(w: Float, h: Float) = Size(w * u, h * u)
    private fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Color = ink, width: Float = 1.35f) =
        scope.drawLine(color, p(x1, y1), p(x2, y2), width * u, StrokeCap.Round)
    private fun circle(x: Float, y: Float, r: Float, color: Color = accent, stroke: Boolean = false) =
        scope.drawCircle(color, r * u, p(x, y), style = if (stroke) Stroke(1.25f * u) else Fill)
    private fun rect(x: Float, y: Float, w: Float, h: Float, color: Color = pale, radius: Float = 1.3f, stroke: Boolean = false) =
        scope.drawRoundRect(color, p(x, y), s(w, h), CornerRadius(radius * u), style = if (stroke) Stroke(1.25f * u) else Fill)
    private fun arc(start: Float, sweep: Float, x: Float, y: Float, w: Float, h: Float, color: Color = ink, width: Float = 1.3f) =
        scope.drawArc(color, start, sweep, false, p(x, y), s(w, h), style = Stroke(width * u, cap = StrokeCap.Round))
    private fun path(fill: Color = pale, block: Path.() -> Unit) {
        val value = Path().apply(block)
        scope.drawPath(value, fill)
        scope.drawPath(value, ink, style = Stroke(1.15f * u, cap = StrokeCap.Round))
    }

    fun draw(kind: String) = when (kind) {
        "signature_pen", "ball_pen", "pencil", "fountain_pen" -> pen(kind)
        "eraser" -> { scope.rotate(-18f,p(12f,12f)){rect(4f,7f,16f,10f,pale,2f,true);rect(4f,7f,6f,10f,accent.copy(alpha=.45f),2f);line(10f,7f,10f,17f)} }
        "correction_tape" -> { path { moveTo(p(4f,15f).x,p(4f,15f).y);cubicTo(p(4f,4f).x,p(4f,4f).y,p(18f,2f).x,p(18f,2f).y,p(20f,11f).x,p(20f,11f).y);cubicTo(p(21f,18f).x,p(21f,18f).y,p(10f,22f).x,p(10f,22f).y,p(4f,15f).x,p(4f,15f).y);close() };circle(13f,11f,4f,Color(0xFFF8FAFC),true);circle(13f,11f,1.5f,accent);line(5f,17f,11f,17f,accent,2f) }
        "ruler" -> { scope.rotate(-25f,p(12f,12f)){rect(2f,9f,20f,6f,pale,1f,true);repeat(8){i->line(4f+i*2.3f,9f,4f+i*2.3f,if(i%2==0)13f else 11.5f,accent,.8f)}} }
        "compass" -> { circle(12f,4f,2f,pale,true);line(11f,6f,6f,21f,ink,1.8f);line(13f,6f,18f,21f,accent,1.8f);line(6f,21f,5f,23f);line(18f,21f,20f,22f);arc(205f,130f,7f,12f,10f,9f,accent,1.1f) }
        "protractor" -> { arc(180f,180f,3f,4f,18f,18f,ink,1.7f);line(3f,13f,21f,13f,accent,1.7f);circle(12f,13f,2f,Color.Transparent,true);repeat(7){i->val a=Math.toRadians(180.0+i*30);line(12f+(kotlin.math.cos(a)*7f).toFloat(),13f+(kotlin.math.sin(a)*7f).toFloat(),12f+(kotlin.math.cos(a)*9f).toFloat(),13f+(kotlin.math.sin(a)*9f).toFloat(),ink,.7f)} }
        "notebook", "draft_book", "binder_book", "word_cards", "planner" -> notebook(kind)
        "folder", "file_bag", "archive_box", "clipboard" -> file(kind)
        "label_strip" -> { rect(3f,9f,18f,7f,Color(0xFFF8FAFC),1f,true);circle(6f,12.5f,1.3f,accent.copy(alpha=.45f));line(9f,11f,19f,11f,accent,1f);line(9f,14f,16f,14f,ink,.9f) }
        "sticky_note" -> { rect(5f,4f,14f,16f,Color(0xFFFFE995).copy(alpha=.75f),1f,true);path(Color(0xFFFFF3C3)){moveTo(p(14f,20f).x,p(14f,20f).y);lineTo(p(19f,15f).x,p(19f,15f).y);lineTo(p(19f,20f).x,p(19f,20f).y);close()};line(8f,9f,16f,9f);line(8f,13f,14f,13f) }
        "highlighter" -> { scope.rotate(-35f,p(12f,12f)){rect(3f,9f,15f,7f,accent.copy(alpha=.45f),1f,true);path(Color(0xFFE9EDF0)){moveTo(p(18f,9f).x,p(18f,9f).y);lineTo(p(22f,11f).x,p(22f,11f).y);lineTo(p(18f,16f).x,p(18f,16f).y);close()};line(5f,10f,5f,15f,ink,1f)};line(5f,21f,18f,21f,accent,2.5f) }
        "stapler", "staples", "paperclip", "binder_clip" -> fastener(kind)
        "clear_tape", "double_tape", "masking_tape" -> tape(kind)
        "glue" -> { rect(7f,8f,10f,13f,pale,2f,true);path(accent.copy(alpha=.35f)){moveTo(p(9f,8f).x,p(9f,8f).y);lineTo(p(10f,3f).x,p(10f,3f).y);lineTo(p(14f,3f).x,p(14f,3f).y);lineTo(p(15f,8f).x,p(15f,8f).y);close()};line(9f,14f,15f,14f,accent) }
        "textbook", "reading_book", "novel", "comic", "magazine" -> book(kind)
        "graduate_exam", "civil_exam", "tutorial_books", "exam_paper" -> exam(kind)
        "online_class", "training_school", "driving_school", "hobby_class" -> classIcon(kind)
        "registration_fee", "material_fee", "guidance_fee", "printing", "binding" -> service(kind)
        else -> { rect(4f,7f,16f,12f,pale,3f,true);rect(6f,4f,12f,5f,accent.copy(alpha=.3f),1f,true);line(8f,12f,16f,12f);line(8f,16f,14f,16f) }
    }

    private fun pen(kind: String) = scope.rotate(-35f,p(12f,12f)) {
        when (kind) {
            "pencil" -> { rect(3f,9f,15f,6f,Color(0xFFF2C65C),.8f,true);rect(3f,9f,4f,6f,Color(0xFFE99AA7),.8f);path(Color(0xFFE5C08C)){moveTo(p(18f,9f).x,p(18f,9f).y);lineTo(p(23f,12f).x,p(23f,12f).y);lineTo(p(18f,15f).x,p(18f,15f).y);close()};circle(22f,12f,.7f,ink) }
            "fountain_pen" -> { rect(4f,9f,13f,6f,pale,1f,true);path(Color(0xFFE8C36A)){moveTo(p(17f,8f).x,p(17f,8f).y);lineTo(p(23f,12f).x,p(23f,12f).y);lineTo(p(17f,16f).x,p(17f,16f).y);close()};line(18f,12f,22f,12f,ink,.9f);circle(19f,12f,.7f,accent) }
            "ball_pen" -> { rect(4f,9f,15f,6f,pale,1f,true);line(6f,9f,6f,6f,accent,1.4f);line(6f,6f,10f,6f);path(accent.copy(alpha=.45f)){moveTo(p(19f,9f).x,p(19f,9f).y);lineTo(p(23f,12f).x,p(23f,12f).y);lineTo(p(19f,15f).x,p(19f,15f).y);close()} }
            else -> { rect(4f,9f,15f,6f,pale,1f,true);path(accent.copy(alpha=.45f)){moveTo(p(19f,9f).x,p(19f,9f).y);lineTo(p(23f,12f).x,p(23f,12f).y);lineTo(p(19f,15f).x,p(19f,15f).y);close()};line(2f,18f,8f,18f,accent,1f);arc(180f,180f,8f,14f,8f,5f,accent,1f) }
        }
    }

    private fun notebook(kind: String) = when (kind) {
        "draft_book" -> { rect(5f,4f,14f,17f,Color(0xFFF8FAFC),1f,true);repeat(4){i->line(8f,8f+i*3f,16f,7f+i*3f,if(i%2==0)accent else ink,.9f)};path(accent.copy(alpha=.3f)){moveTo(p(15f,3f).x,p(15f,3f).y);lineTo(p(19f,7f).x,p(19f,7f).y);lineTo(p(19f,3f).x,p(19f,3f).y);close()} }
        "binder_book" -> { rect(6f,3f,13f,18f,pale,1f,true);repeat(5){i->circle(6f,6f+i*3f,1f,Color(0xFFF8FAFC),true)};repeat(3){i->line(10f,8f+i*4f,16f,8f+i*4f)} }
        "word_cards" -> { repeat(3){i->rect(4f+i*2f,6f+i*2f,14f,10f,if(i==2)pale else Color(0xFFF8FAFC),1f,true)};circle(7f,9f,1.3f,accent);line(10f,11f,17f,11f);line(10f,14f,15f,14f) }
        "planner" -> { rect(5f,5f,14f,16f,pale,1f,true);rect(5f,5f,14f,5f,accent.copy(alpha=.4f),1f,true);repeat(3){r->repeat(3){c->rect(8f+c*3f,12f+r*2.5f,2f,1.5f,Color(0xFFF8FAFC),.3f,true)}};line(9f,3f,9f,7f);line(15f,3f,15f,7f) }
        else -> { rect(6f,3f,13f,18f,Color(0xFFF8FAFC),1f,true);line(10f,4f,10f,20f,accent,1.6f);repeat(5){i->circle(7f,6f+i*3f,.7f,ink,true)};repeat(3){i->line(12f,8f+i*4f,17f,8f+i*4f)} }
    }

    private fun file(kind: String) = when (kind) {
        "folder" -> { path {moveTo(p(3f,7f).x,p(3f,7f).y);lineTo(p(10f,7f).x,p(10f,7f).y);lineTo(p(12f,10f).x,p(12f,10f).y);lineTo(p(21f,10f).x,p(21f,10f).y);lineTo(p(19f,20f).x,p(19f,20f).y);lineTo(p(4f,20f).x,p(4f,20f).y);close()};line(4f,11f,20f,11f,accent) }
        "file_bag" -> { rect(4f,6f,16f,14f,pale,2f,true);arc(180f,180f,9f,2f,6f,7f,accent);line(4f,11f,12f,16f);line(20f,11f,12f,16f);circle(12f,15f,1.2f,accent) }
        "archive_box" -> { rect(5f,6f,14f,15f,pale,1f,true);rect(4f,4f,16f,5f,accent.copy(alpha=.3f),1f,true);rect(9f,12f,6f,4f,Color(0xFFF8FAFC),.7f,true);line(10f,14f,14f,14f) }
        else -> { rect(6f,5f,12f,16f,Color(0xFFF8FAFC),1f,true);rect(9f,3f,6f,5f,accent.copy(alpha=.4f),1f,true);repeat(3){i->line(9f,11f+i*3f,16f,11f+i*3f)} }
    }

    private fun fastener(kind: String) = when (kind) {
        "stapler" -> { path(accent.copy(alpha=.35f)){moveTo(p(4f,8f).x,p(4f,8f).y);lineTo(p(18f,5f).x,p(18f,5f).y);lineTo(p(20f,9f).x,p(20f,9f).y);lineTo(p(6f,12f).x,p(6f,12f).y);close()};rect(4f,16f,17f,4f,pale,1f,true);line(7f,12f,7f,16f) }
        "staples" -> { repeat(4){i->val x=4f+i*4.2f;line(x,18f,x,7f,if(i%2==0)accent else ink,1.3f);line(x,7f,x+3f,7f,if(i%2==0)accent else ink,1.3f);line(x+3f,7f,x+3f,18f,if(i%2==0)accent else ink,1.3f)} }
        "paperclip" -> { arc(215f,290f,7f,3f,10f,18f,accent,1.8f);arc(215f,290f,10f,6f,7f,13f,ink,1.3f) }
        else -> { path(accent.copy(alpha=.35f)){moveTo(p(6f,9f).x,p(6f,9f).y);lineTo(p(18f,9f).x,p(18f,9f).y);lineTo(p(16f,20f).x,p(16f,20f).y);lineTo(p(8f,20f).x,p(8f,20f).y);close()};arc(180f,180f,4f,3f,8f,9f);arc(180f,180f,12f,3f,8f,9f) }
    }

    private fun tape(kind: String) {
        val ring = if (kind == "masking_tape") Color(0xFFF1CB75) else pale
        circle(11f,12f,7f,ring,true);circle(11f,12f,3f,Color(0xFFF8FAFC),true)
        when (kind) {
            "clear_tape" -> path(accent.copy(alpha=.25f)){moveTo(p(15f,7f).x,p(15f,7f).y);lineTo(p(22f,5f).x,p(22f,5f).y);lineTo(p(18f,16f).x,p(18f,16f).y);close()}
            "double_tape" -> { circle(11f,12f,5f,Color.Transparent,true);line(5f,18f,19f,18f,accent,2f) }
            else -> repeat(4){i->line(7f+i*3f,6f,5f+i*3f,18f,accent.copy(alpha=.6f),.8f)}
        }
    }

    private fun book(kind: String) = when (kind) {
        "textbook" -> { rect(5f,5f,14f,16f,pale,1f,true);line(8f,5f,8f,21f,accent,1.8f);rect(11f,9f,5f,4f,Color(0xFFF8FAFC),.5f,true);line(11f,16f,16f,16f) }
        "reading_book" -> { path(Color(0xFFF8FAFC)){moveTo(p(3f,6f).x,p(3f,6f).y);cubicTo(p(8f,4f).x,p(8f,4f).y,p(12f,8f).x,p(12f,8f).y,p(12f,21f).x,p(12f,21f).y);cubicTo(p(8f,18f).x,p(8f,18f).y,p(3f,18f).x,p(3f,18f).y,p(3f,6f).x,p(3f,6f).y);close()};path(pale){moveTo(p(21f,6f).x,p(21f,6f).y);cubicTo(p(16f,4f).x,p(16f,4f).y,p(12f,8f).x,p(12f,8f).y,p(12f,21f).x,p(12f,21f).y);cubicTo(p(16f,18f).x,p(16f,18f).y,p(21f,18f).x,p(21f,18f).y,p(21f,6f).x,p(21f,6f).y);close()} }
        "novel" -> { rect(6f,3f,13f,18f,pale,1f,true);path(accent.copy(alpha=.35f)){moveTo(p(9f,16f).x,p(9f,16f).y);lineTo(p(13f,9f).x,p(13f,9f).y);lineTo(p(17f,16f).x,p(17f,16f).y);close()};circle(10f,8f,1.5f,Color(0xFFF2C35B)) }
        "comic" -> { rect(5f,4f,14f,17f,Color(0xFFF8FAFC),1f,true);rect(7f,7f,5f,5f,pale,.5f,true);rect(13f,7f,4f,8f,accent.copy(alpha=.3f),.5f,true);rect(7f,13f,5f,5f,accent.copy(alpha=.2f),.5f,true);circle(10f,9f,1f,ink) }
        else -> { rect(5f,4f,14f,17f,pale,1f,true);rect(7f,7f,10f,5f,accent.copy(alpha=.35f),.6f,true);repeat(3){i->line(8f,15f+i*2f,16f,15f+i*2f,ink,.8f)};circle(17f,6f,1.2f,Color(0xFFF2C35B)) }
    }

    private fun exam(kind: String) = when (kind) {
        "tutorial_books" -> {
            // Two solid, clearly separated teaching-aid books.
            scope.rotate(-7f, p(12f, 12f)) {
                rect(4f,12f,17f,8f,Color(0xFFF8FAFC),1.2f,true)
                rect(4f,12f,4f,8f,accent.copy(alpha=.55f),1f)
                line(9f,15f,18f,15f,ink,1f);line(9f,18f,16f,18f,ink,.8f)
                rect(3f,4f,17f,8f,pale,1.2f,true)
                rect(3f,4f,4f,8f,accent.copy(alpha=.75f),1f)
                line(8f,7f,17f,7f,ink,1f);line(8f,10f,15f,10f,ink,.8f)
            }
        }
        "exam_paper" -> {
            // A single unfolded test sheet: folded corner, answer boxes and red check.
            path(Color(0xFFF8FAFC)){moveTo(p(4f,3f).x,p(4f,3f).y);lineTo(p(16f,3f).x,p(16f,3f).y);lineTo(p(21f,8f).x,p(21f,8f).y);lineTo(p(21f,22f).x,p(21f,22f).y);lineTo(p(4f,22f).x,p(4f,22f).y);close()}
            path(pale){moveTo(p(16f,3f).x,p(16f,3f).y);lineTo(p(16f,8f).x,p(16f,8f).y);lineTo(p(21f,8f).x,p(21f,8f).y);close()}
            repeat(3){i->rect(7f,9f+i*4f,2.4f,2.4f,Color.Transparent,.3f,true);line(11f,10.2f+i*4f,18f,10.2f+i*4f,ink,.9f)}
            line(6.8f,17f,8f,18.5f,Color(0xFFE26060),1.4f);line(8f,18.5f,10f,15.5f,Color(0xFFE26060),1.4f)
        }
        "graduate_exam" -> { rect(5f,8f,14f,13f,Color(0xFFF8FAFC),1f,true);repeat(3){i->line(8f,12f+i*3f,16f,12f+i*3f)};path(accent.copy(alpha=.45f)){moveTo(p(4f,6f).x,p(4f,6f).y);lineTo(p(12f,2f).x,p(12f,2f).y);lineTo(p(20f,6f).x,p(20f,6f).y);lineTo(p(12f,10f).x,p(12f,10f).y);close()} }
        else -> { rect(6f,8f,12f,13f,Color(0xFFF8FAFC),1f,true);repeat(3){i->line(9f,12f+i*3f,15f,12f+i*3f)};path(accent.copy(alpha=.35f)){moveTo(p(4f,8f).x,p(4f,8f).y);lineTo(p(12f,2f).x,p(12f,2f).y);lineTo(p(20f,8f).x,p(20f,8f).y);close()};line(7f,8f,7f,5f);line(17f,8f,17f,5f) }
    }

    private fun classIcon(kind: String) = when (kind) {
        "online_class" -> { rect(3f,4f,18f,13f,pale,1f,true);path(accent){moveTo(p(10f,8f).x,p(10f,8f).y);lineTo(p(16f,11f).x,p(16f,11f).y);lineTo(p(10f,14f).x,p(10f,14f).y);close()};line(12f,17f,12f,21f);line(7f,21f,17f,21f,accent,2f) }
        "training_school" -> { path {moveTo(p(3f,10f).x,p(3f,10f).y);lineTo(p(12f,3f).x,p(12f,3f).y);lineTo(p(21f,10f).x,p(21f,10f).y);close()};rect(5f,10f,14f,11f,pale,1f,true);repeat(3){i->rect(7f+i*5f,13f,3f,4f,accent.copy(alpha=.35f),.4f,true)};line(4f,21f,20f,21f,ink,1.7f) }
        "driving_school" -> { rect(3f,12f,18f,7f,pale,2f,true);line(6f,12f,9f,7f);line(9f,7f,16f,7f);line(16f,7f,19f,12f);circle(7f,19f,2f,ink);circle(17f,19f,2f,ink);rect(10f,3f,5f,4f,accent.copy(alpha=.4f),.5f,true) }
        else -> { circle(8f,9f,4f,Color(0xFFF2C45E),true);repeat(6){i->val a=i*Math.PI/3;line(8f,9f,8f+(kotlin.math.cos(a)*7f).toFloat(),9f+(kotlin.math.sin(a)*7f).toFloat(),accent,1.2f)};circle(17f,15f,4f,pale,true);line(17f,11f,17f,19f);line(13f,15f,21f,15f) }
    }

    private fun service(kind: String) = when (kind) {
        "registration_fee" -> { rect(5f,4f,14f,17f,Color(0xFFF8FAFC),1f,true);rect(9f,2f,6f,5f,accent.copy(alpha=.35f),1f,true);circle(12f,14f,5f,pale,true);line(12f,10f,12f,18f,accent,1.5f);arc(90f,180f,9f,10f,6f,4f);arc(270f,180f,9f,14f,6f,4f) }
        "material_fee" -> { rect(4f,5f,12f,16f,Color(0xFFF8FAFC),1f,true);repeat(3){i->line(7f,9f+i*3f,13f,9f+i*3f)};circle(18f,17f,4f,pale,true);line(18f,14f,18f,20f,accent);arc(90f,180f,16f,14f,4f,3f);arc(270f,180f,16f,17f,4f,3f) }
        "guidance_fee" -> { circle(8f,7f,3f,pale,true);arc(180f,180f,3f,12f,10f,9f,accent,1.5f);line(12f,11f,20f,5f,ink,1.7f);circle(20f,5f,1.5f,accent);circle(19f,18f,4f,pale,true);line(19f,15f,19f,21f,accent);arc(90f,180f,17f,15f,4f,3f);arc(270f,180f,17f,18f,4f,3f) }
        "printing" -> { rect(4f,8f,16f,9f,pale,2f,true);rect(7f,3f,10f,7f,Color(0xFFF8FAFC),1f,true);rect(7f,14f,10f,7f,accent.copy(alpha=.25f),1f,true);repeat(3){i->line(9f,16f+i*2f,15f,16f+i*2f)};circle(17f,11f,1f,accent) }
        else -> { repeat(2){i->rect(5f+i*2f,5f+i*2f,13f,15f,if(i==1)pale else Color(0xFFF8FAFC),1f,true)};repeat(5){i->circle(6f,8f+i*2.6f,.7f,accent,true)};line(10f,10f,16f,10f);line(10f,14f,16f,14f) }
    }
}
