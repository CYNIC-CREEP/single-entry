package icu.freefeng.singleentry.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.sqrt

internal fun triangleIconVertices(size: Size): List<Offset> {
    val center = Offset(size.width / 2f, size.height / 2f)
    val halfSide = size.minDimension * 0.34f
    val halfHeight = halfSide * sqrt(3f) / 2f
    return listOf(
        center + Offset(0f, -halfHeight),
        center + Offset(halfSide, halfHeight),
        center + Offset(-halfSide, halfHeight),
    )
}

@Composable
internal fun RoundedTriangleIcon(modifier: Modifier, color: Color, filled: Boolean) {
    Canvas(modifier) {
        val corners = triangleIconVertices(size)
        val curveFraction = 0.26f
        val path = Path().apply {
            corners.forEachIndexed { index, corner ->
                val previous = corners[(index + corners.lastIndex) % corners.size]
                val next = corners[(index + 1) % corners.size]
                val start = lerp(corner, previous, curveFraction)
                val end = lerp(corner, next, curveFraction)
                if (index == 0) moveTo(start.x, start.y) else lineTo(start.x, start.y)
                quadraticTo(corner.x, corner.y, end.x, end.y)
            }
            close()
        }
        if (filled) drawPath(path, color)
        else drawPath(path, color, style = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Round))
    }
}
