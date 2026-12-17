package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Single-color paths take the current foreground tint, including in night mode. */
internal object SettingsGlyphs {
    private fun glyph(name: String, path: String, filled: Boolean = false): ImageVector {
        val ink = SolidColor(Color.Black)
        return ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            addPath(
                pathData = PathParser().parsePathString(path).toNodes(),
                pathFillType = PathFillType.EvenOdd,
                fill = if (filled) ink else null,
                stroke = if (filled) null else ink,
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }.build()
    }

    val autoUpdate = glyph("AutoUpdate",
        "M3 10 A9 9 0 0 1 19.8 7.5 L20.5 9 M20.5 4 V9 H15.5 " +
            "M21 14 A9 9 0 0 1 4.2 16.5 L3.5 15 M3.5 20 V15 H8.5")
    val checkUpdate = glyph("CloudUpdate",
        "M6 17.5 A4.9 4.9 0 0 1 5.5 7.8 A7 7 0 0 1 18.9 9 A4.4 4.4 0 0 1 18 17.5 " +
            "M12 10.5 V21 M8.5 17.5 L12 21 L15.5 17.5")
    val contact = glyph("AuthorChat",
        "M8 3.5 H16 Q21.5 3.5 21.5 9 V13 Q21.5 18.5 16 18.5 H10 L5 21 V18 " +
            "Q2.5 16.7 2.5 13 V9 Q2.5 3.5 8 3.5 Z M7.5 11 H7.7 M12 11 H12.2 M16.5 11 H16.7")
    val feedback = glyph("WriteFeedback",
        "M12 4 H6 Q3 4 3 7 V18 Q3 21 6 21 H17 Q20 21 20 18 V12 " +
            "M9 12.5 L18.2 3.3 Q19.5 2 20.8 3.3 Q22.1 4.6 20.8 5.9 L11.6 15.1 L8 16 Z M16.4 5.1 L19 7.7")
    val font = glyph("FontSource",
        "M2 19 L7.5 5 L13 19 M4 14 H11 M21.5 19 V13.2 Q21.5 10 18.5 10 Q16.8 10 15.8 10.9 " +
            "M21.5 14 H18.5 Q15 14 15 16.5 Q15 19 18 19 Q20 19 21.5 17")
    val github = glyph("GitHub",
        "M12 1 A11 11 0 0 0 8.45 22.42 Q9.25 22.65 9.25 21.9 V20 " +
            "C5.9 20.65 5.6 18.4 4.8 17.65 C4 16.9 3.3 16.55 4.15 16.5 " +
            "C5.6 16.4 6.1 18.1 6.95 18.35 Q8.2 18.85 9.35 18.15 Q9.5 17.2 10.1 16.75 " +
            "C6 16.25 4.65 14.5 4.65 11.2 Q4.65 9.2 6.1 7.75 Q5.5 6.1 6.25 4.2 " +
            "Q7.65 4.15 9.65 5.6 Q12 5 14.35 5.6 Q16.35 4.15 17.75 4.2 " +
            "Q18.5 6.1 17.9 7.75 Q19.35 9.2 19.35 11.2 C19.35 14.5 18 16.25 13.9 16.75 " +
            "Q14.85 17.55 14.85 19.2 V21.9 Q14.85 22.65 15.65 22.38 A11 11 0 0 0 12 1 Z",
        filled = true)
}
