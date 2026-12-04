package icu.freefeng.singleentry.ui.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser

/** Filled illustrations on the same 24-unit grid as the meal markers. */
internal fun DrawScope.drawIllustratedCategoryMarker(kind: String, ink: Color): Boolean {
    val illustration = illustratedMarkers[kind] ?: return false
    val extent = size.minDimension
    withTransform({
        translate((size.width - extent) / 2f, (size.height - extent) / 2f)
        scale(extent / 24f, extent / 24f, Offset.Zero)
    }) {
        for (layer in illustration) {
            if (layer.fill != Color.Transparent) drawPath(layer.path, layer.fill)
            if (layer.width > 0f) {
                val strokeColor = if (layer.outline) ink else DetailInk
                drawPath(layer.path, strokeColor, style = categoryMarkerStroke(1f, layer.width))
            }
        }
    }
    return true
}

internal class IllustratedMarkerLayer(
    commands: String,
    val fill: Color,
    val width: Float = 0f,
    val outline: Boolean = false,
) {
    val path by lazy {
        PathParser().parsePathString(commands).toPath()
    }
}

private val DetailInk = Color(0xFF4A3F44)
private val Ivory = Color(0xFFFFF2D6)
private val Honey = Color(0xFFF1BD69)
private val Tan = Color(0xFFD69B72)
private val Brown = Color(0xFF996249)
private val Rose = Color(0xFFECA0A3)
private val Apricot = Color(0xFFF3B793)
private val Lilac = Color(0xFFC2AEDC)
private val Violet = Color(0xFF9881BA)
private val Blue = Color(0xFF92B5D5)
private val Denim = Color(0xFF688EAE)
private val Mint = Color(0xFFABD2BC)
private val Green = Color(0xFF79AD98)

internal fun objectShape(fill: Color, commands: String) =
    IllustratedMarkerLayer(commands, fill, width = 1.4f, outline = true)

internal fun colorShape(fill: Color, commands: String) =
    IllustratedMarkerLayer(commands, fill)

internal fun detail(commands: String, width: Float = 1.05f) =
    IllustratedMarkerLayer(commands, Color.Transparent, width)

internal fun edge(commands: String, width: Float = 1.4f) =
    IllustratedMarkerLayer(commands, Color.Transparent, width, outline = true)

private val fashionIllustrations = mapOf(
    "fashion_group" to listOf(
        objectShape(Tan, "M9 8 H15 L16.4 10.2 H8 Z"),
        edge("M11.6 5 Q10.8 3 12.5 2.8 Q15 2.7 14.4 5 L12 7.3 L3.7 12 Q2 13.8 4.4 14.2 H19.6 Q22 13.8 20.3 12 L12 7.3"),
        objectShape(Rose, "M7.8 10 L12 11.2 L16.2 10 L18 11.3 L20.1 17.9 L17.3 18.8 L15.9 15.1 V21 H8.1 V15.1 L6.7 18.8 L3.9 17.9 L6 11.3 Z"),
        colorShape(Ivory, "M8.7 11.2 L11.9 12.1 L15.3 11.2 Q14.6 14.1 12 14.2 Q9.5 14.2 8.7 11.2 Z"),
        detail("M11.9 14.3 V20.2 M10.2 17.4 H13.7"),
    ),
    "fashion_coat" to listOf(
        objectShape(Rose, "M8 4 H16 L19 6 L21.8 17.5 L18.1 18.5 L16.7 13 V21 H7.3 V13 L5.9 18.5 L2.2 17.5 L5 6 Z"),
        colorShape(Apricot, "M8.5 4.8 L12 9.8 L15.5 4.8 L15.2 10.6 L12 12.7 L8.8 10.6 Z"),
        detail("M8.5 5 L12 10.1 L15.5 5 M12 10.1 V20.2 M4 15.6 L6.3 16.2 M17.7 16.2 L20 15.6 M8.5 15.8 H10.3 M13.8 15.8 H15.5"),
    ),
    "fashion_sweater" to listOf(
        objectShape(Mint, "M8.7 4.6 Q12 7 15.3 4.6 L18.9 6.4 L21.7 17.2 Q20.1 18.3 18.2 18.3 L16.9 13.5 L16.7 21 H7.3 L7.1 13.5 L5.8 18.3 Q3.9 18.3 2.3 17.2 L5.1 6.4 Z"),
        colorShape(Green, "M7.8 18.5 H16.2 V20.25 H7.8 Z M3.3 15.6 L6.1 16.3 L5.7 17.5 L3 17 Z M17.9 16.3 L20.7 15.6 L21 17 L18.3 17.5 Z"),
        detail("M9.4 6.8 Q12 9 14.6 6.8 M10 10.8 L11.1 12.1 L10 13.4 L11.1 14.7 L10 16 M14 10.8 L12.9 12.1 L14 13.4 L12.9 14.7 L14 16"),
    ),
    "fashion_blouse" to listOf(
        objectShape(Lilac, "M8.4 4.1 Q12 7.1 15.6 4.1 L18.8 6.2 Q20 10 21.8 16.4 L18.3 18.4 L16.2 12.3 Q16.2 16.6 18 20.2 Q12 22 6 20.2 Q7.8 16.6 7.8 12.3 L5.7 18.4 L2.2 16.4 Q4 10 5.2 6.2 Z"),
        colorShape(Ivory, "M8.7 4.8 Q12 7.1 15.3 4.8 L15 7.4 Q12 10 9 7.4 Z"),
        detail("M12 8.6 V19.4 M8.3 16.9 Q12 18.1 15.7 16.9 M3.2 15.2 L5.9 16.6 M18.1 16.6 L20.8 15.2"),
    ),
    "fashion_vest" to listOf(
        objectShape(Honey, "M7.7 4 L9.5 3.7 L12 8 L14.5 3.7 L16.3 4 Q15.3 10 18.4 11.4 L18.3 19.5 L14.8 21 L12 19.5 L9.2 21 L5.7 19.5 L5.6 11.4 Q8.7 10 7.7 4 Z"),
        colorShape(Tan, "M6.4 18.4 L9.2 19.8 L12 18.2 L14.8 19.8 L17.6 18.4 V19.3 L14.8 20.3 L12 18.9 L9.2 20.3 L6.4 19.3 Z"),
        detail("M12 8 V19 M7.8 14.6 H10 M14 14.6 H16.2"),
    ),
    "fashion_tshirt" to listOf(
        objectShape(Blue, "M8.7 4.9 Q12 8.1 15.3 4.9 L18.5 6.2 L21.3 10.3 L17.6 12.9 L16.4 11.6 L16.8 20.4 H7.2 L7.6 11.6 L6.4 12.9 L2.7 10.3 L5.5 6.2 Z"),
        colorShape(Ivory, "M9 5.9 Q12 8.1 15 5.9 Q14.4 9.1 12 9.3 Q9.6 9.1 9 5.9 Z"),
        colorShape(Denim, "M12.7 11.2 H15.2 V13.7 L13.95 14.4 L12.7 13.7 Z"),
    ),
    "fashion_shirt" to listOf(
        objectShape(Ivory, "M8.5 4.1 H15.5 L18.8 6.1 L21.5 17.2 L18.2 18.3 L16.2 12.7 V20.3 Q12 21.7 7.8 20.3 V12.7 L5.8 18.3 L2.5 17.2 L5.2 6.1 Z"),
        colorShape(Blue, "M8.5 4.9 H15.5 L16 6.3 L14.6 9.9 L12 7.7 L9.4 9.9 L8 6.3 Z"),
        detail("M12 7.7 V20.2 M8.4 5.7 L9.4 9.7 L12 7.7 L14.6 9.7 L15.6 5.7 M3.3 15.2 L6.1 16.1 M17.9 16.1 L20.7 15.2 M13.5 12.9 H15.2"),
    ),
    "fashion_hoodie" to listOf(
        objectShape(Violet, "M7.7 6.5 Q7.6 2.5 12 2.4 Q16.4 2.5 16.3 6.5 L19.1 8.1 L21.6 17.7 L18.2 19 L16.7 14 V21 H7.3 V14 L5.8 19 L2.4 17.7 L4.9 8.1 Z"),
        colorShape(Lilac, "M9 6.4 Q9 3.6 12 3.4 Q15 3.6 15 6.4 Q12 9 9 6.4 Z M9.1 16 L10.3 13.9 H13.7 L14.9 16 V18.1 H9.1 Z"),
        detail("M9 6.4 Q12 9 15 6.4 M10.4 8.5 V11.1 M13.6 8.5 V11.1 M9.1 16 L10.3 13.9 H13.7 L14.9 16"),
    ),
    "fashion_trench" to listOf(
        objectShape(Tan, "M8.1 3 H15.9 L19.2 5.5 L21.7 16.1 L18.4 17.5 L16.8 12.9 L18 21.3 Q12 22.7 6 21.3 L7.2 12.9 L5.6 17.5 L2.3 16.1 L4.8 5.5 Z"),
        colorShape(Ivory, "M8.7 3.9 L12 9.4 L15.3 3.9 L16.1 7.1 L13.1 12.3 L10.9 12.3 L7.9 7.1 Z"),
        detail("M8.7 4.9 L12 10 L15.3 4.9 M12 10 V21.2 M7.5 13.5 H16.5 M10.4 12.5 V14.5 H13.6 V12.5 M8 17.2 L9.8 16.5 M16 17.2 L14.2 16.5"),
    ),
    "fashion_down_coat" to listOf(
        objectShape(Blue, "M8.5 5 Q8.4 2.5 12 2.6 Q15.6 2.5 15.5 5 Q18.2 5.4 19.1 8.3 L21.5 18 Q20.6 19.6 17.8 19.8 L16.6 15.3 L16.9 21 Q12 22.1 7.1 21 L7.4 15.3 L6.2 19.8 Q3.4 19.6 2.5 18 L4.9 8.3 Q5.8 5.4 8.5 5 Z"),
        colorShape(Denim, "M9.3 3.8 H14.7 L14.6 6.4 Q12 7.8 9.4 6.4 Z"),
        detail("M9.2 5.1 Q12 7.8 14.8 5.1 M12 7.5 V21 M8.1 10.1 Q12 11.1 15.9 10.1 M7.8 13.8 Q12 14.8 16.2 13.8 M7.8 17.3 Q12 18.5 16.2 17.3 M4.3 12.4 L6.7 13.3 M3.5 15.6 L6.1 16.5 M17.3 13.3 L19.7 12.4 M17.9 16.5 L20.5 15.6"),
    ),
    "fashion_trousers" to listOf(
        objectShape(Denim, "M6.5 3.3 H17.5 L19.8 20.8 H13.3 L12 11.5 L10.7 20.8 H4.2 Z"),
        colorShape(Blue, "M7 4 H17 L17.3 6 H6.7 Z M5 18.6 H10.3 L10 20.1 H5 Z M13.7 18.6 H19 L19.1 20.1 H14 Z"),
        detail("M6.8 7.2 Q9 7.2 9.5 5.2 M17.2 7.2 Q15 7.2 14.5 5.2 M12 5.3 V9.7 M6.7 10.5 L5.8 17.7"),
    ),
    "fashion_skirt" to listOf(
        objectShape(Rose, "M8.2 4.4 H15.8 L21.1 18.9 Q12 22 2.9 18.9 Z"),
        colorShape(Apricot, "M8.6 5.1 H15.4 L16.3 7.4 H7.7 Z"),
        colorShape(Ivory, "M9.2 8.6 L8.4 18.7 L12 19.2 L12 8.5 Z"),
        detail("M7.9 7.7 H16.1 M9 9.2 L7 18.2 M14.8 9.2 L17 18.3"),
    ),
    "fashion_nightdress" to listOf(
        objectShape(Lilac, "M9 4.4 Q12 6.8 15 4.4 L17.6 6.5 L20.6 14.1 L17.8 15.6 L15.9 10.6 L16 13.7 L19.8 20.2 Q12 23 4.2 20.2 L8 13.7 L8.1 10.6 L6.2 15.6 L3.4 14.1 L6.4 6.5 Z"),
        colorShape(Ivory, "M9 5.3 Q12 6.8 15 5.3 Q14.7 8.9 12 9.1 Q9.3 8.9 9 5.3 Z M5.3 19.5 Q12 21.8 18.7 19.5 L19 20.1 Q12 22 5 20.1 Z"),
        detail("M8 13.7 Q12 14.6 16 13.7 M12 14.6 V16.3"),
    ),
    "fashion_pajamas" to listOf(
        objectShape(Lilac, "M14 10.8 H21.1 L22 21.3 H18.8 L17.5 15.4 L16.4 21.3 H13.2 Z"),
        detail("M14.6 12.4 H20.4"),
        objectShape(Mint, "M6.4 3.4 H11.3 L14.5 5.3 L16.7 13.6 L13.7 14.2 L12.4 9.8 V17.4 H5.2 V9.8 L4 14.2 L1.7 13.35 L3.3 5.3 Z"),
        colorShape(Ivory, "M6.8 4.1 H10.9 L10.5 6.9 L8.7 6 L7.1 7.2 Z"),
        detail("M8.7 6 V16.7 M9.9 9.8 H11.1 M9.9 12.7 H11.1"),
    ),
    "fashion_shoes" to listOf(
        objectShape(Blue, "M3 13.7 L5.9 13.5 L7.8 6.6 L11.5 6.2 Q12.5 11 16.7 12.3 L20.3 13.6 Q22.5 14.6 21.6 18.1 L3 18.1 Q2.1 16.2 3 13.7 Z"),
        objectShape(Ivory, "M3 17.1 Q11.8 18 21.6 16.9 L21.2 19.2 Q11 20.6 3.2 19.2 Z"),
        detail("M8 9.8 L12 9.1 M8.8 12.1 L13.3 11.4 M11.3 14.2 L14.7 13 M5 14.9 H7.2"),
    ),
    "fashion_slipper" to listOf(
        objectShape(Tan, "M4.4 15.1 Q6.6 12.2 10.3 9.3 Q14.8 5.6 19.1 6.9 Q22.5 8.2 20.8 12.1 Q18.3 16.3 12 19.1 Q6.6 21 3.8 18.8 Q2.8 17.7 4.4 15.1 Z"),
        colorShape(Ivory, "M4 16.7 Q8.3 16.9 12.2 14.4 L13.3 16.1 Q9.4 19 5.5 18.6 Q3.7 18.4 4 16.7 Z"),
        objectShape(Rose, "M7.9 11.4 Q9.5 8.7 12.2 8.2 Q16.5 9.6 17.4 14.7 Q15.6 16.3 13.4 16.9 Q11.8 13.3 7.9 11.4 Z"),
        colorShape(Apricot, "M10 10.9 Q11 9.8 12.2 9.2 Q15 10.4 16.4 13.6 L15.6 14.1 Q13.9 11.8 10 10.9 Z"),
    ),
    "fashion_socks" to listOf(
        objectShape(Mint, "M12 3.7 H19 L18.3 12 L21 15.9 Q22.4 18.9 19.7 19.7 Q16.8 20.2 14.5 17.6 L11 14.7 Z"),
        objectShape(Rose, "M5.4 5 H12.2 L11.6 12.7 L14.5 17 Q16 20.4 13.2 21.3 Q9.6 21.6 7.1 18.4 L3.7 15.5 Z"),
        detail("M5.3 7.6 H11.6 M12.8 6.3 H18.5 M10.1 17.5 Q10.9 15.8 12.6 15.4"),
    ),
    "fashion_underwear" to listOf(
        objectShape(Apricot, "M3 6.3 Q12 8.5 21 6.3 L20.1 11.6 Q16.5 12 15.2 18.7 Q12 20.2 8.8 18.7 Q7.5 12 3.9 11.6 Z"),
        colorShape(Ivory, "M3.9 7.3 Q12 9.2 20.1 7.3 L19.7 9.5 Q12 11.4 4.3 9.5 Z"),
        detail("M8.1 14.1 Q12 12.4 15.9 14.1"),
    ),
    "fashion_thermals" to listOf(
        objectShape(Apricot, "M7 3 H17 L18.2 16.6 L17.3 21.1 H13.6 L12 10.9 L10.4 21.1 H6.7 L5.8 16.6 Z"),
        colorShape(Tan, "M7 18.2 H10.2 L9.9 20.2 H7.3 Z M13.8 18.2 H17 L16.7 20.2 H14.1 Z"),
        detail("M7.5 5.6 H16.5 M7.8 8 L7.2 15.9 M16.2 8 L16.8 15.9 M6.8 18 H10.4 M13.6 18 H17.2"),
    ),
    "fashion_leggings" to listOf(
        objectShape(Violet, "M6.8 3.5 Q12 4.6 17.2 3.5 L17.7 7 Q17.3 12.9 15.6 21 H13.1 L12 10.2 L10.9 21 H8.4 Q6.7 12.9 6.3 7 Z"),
        colorShape(Lilac, "M7.4 4.3 Q12 5.4 16.6 4.3 L17 6.4 Q12 7.4 7 6.4 Z M8.5 11 L10 19.8 H8.9 Z M15.5 11 L14 19.8 H15.1 Z"),
        detail("M7 7 Q12 8 17 7"),
    ),
    "fashion_backpack" to listOf(
        edge("M9 5 Q9 2.6 12 2.6 Q15 2.6 15 5 M6 7 Q2 7 3 17 Q3.3 19.4 5.4 19.1 M18 7 Q22 7 21 17 Q20.7 19.4 18.6 19.1"),
        objectShape(Green, "M5.7 9 Q5.7 4.6 12 4.6 Q18.3 4.6 18.3 9 L19 18.7 Q19 21.5 15.8 21.5 H8.2 Q5 21.5 5 18.7 Z"),
        objectShape(Mint, "M7.6 13.4 Q7.6 12.1 9 12.1 H15 Q16.4 12.1 16.4 13.4 V18.8 H7.6 Z"),
        detail("M8.2 14.3 H15.8 M9 8.3 Q12 6.6 15 8.3"),
    ),
    "fashion_hat" to listOf(
        objectShape(Rose, "M3.1 13.5 Q3.3 8.1 7.4 5.2 Q12 2.7 16.4 6 Q19 8.6 19.5 12.6 L15 16.1 Q8.5 17.9 3.1 13.5 Z"),
        colorShape(Apricot, "M7.2 7.1 Q10.2 4.2 14 5.5 Q11.3 6.2 9.6 13.4 L6.9 13.2 Z"),
        objectShape(Tan, "M13.4 14.7 Q16 12.7 19.1 12.5 Q22.5 13 22 15.7 Q21 17.9 15.1 18.5 Q13.1 18.7 12.2 17 Q11.7 16 13.4 14.7 Z"),
        detail("M10.7 6.4 Q14 8 14.7 12"),
    ),
    "fashion_belt" to listOf(
        objectShape(Brown, "M4 10 Q3 6.3 8.4 5.3 H16.7 Q21.3 5.3 21.3 9.7 Q21.2 13.8 16.4 13.8 H8.2 L8.2 17.7 H4 V10 Z"),
        colorShape(Tan, "M6 10.1 Q6 7.5 9.5 7.5 H16 Q19.3 7.5 19.3 9.8 Q19.2 11.5 16.1 11.5 H6 Z"),
        objectShape(Honey, "M3.3 11 H10.9 V18.2 H3.3 Z"),
        colorShape(Brown, "M5 12.8 H9.3 V16.4 H5 Z"),
        detail("M6 14.6 H9 M12.6 9.4 H12.8 M15.4 9.4 H15.6"),
    ),
    "fashion_scarf" to listOf(
        objectShape(Rose, "M8 8 L13.6 7.2 L13 19.6 L8.6 20.8 Z"),
        objectShape(Apricot, "M12 8 L17.1 8.4 L19.2 18.5 L14.2 20.9 Z"),
        objectShape(Rose, "M5 7 Q5.7 3.1 12 3.1 Q18.4 3.1 19.1 7 Q19 11.2 12 11.5 Q4.9 11.3 5 7 Z"),
        detail("M7.2 6.8 Q12 8.6 16.8 6.8 M9.1 20.3 L9.2 22 M11 19.9 V21.6 M14.9 20.4 L15.5 22 M17 19.6 L17.6 21 M18.4 19 L19 20.3"),
    ),
    "fashion_glove" to listOf(
        objectShape(Lilac, "M8.4 20.8 L7.6 15.3 L4 10.7 Q3.1 9.3 4.4 8.4 Q5.6 7.7 7.8 9.7 L7.4 4.4 Q7.4 3 8.7 3 Q9.8 3 10.1 4.6 L10.7 8.5 L10.7 3.5 Q10.7 2.1 12 2.1 Q13.4 2.1 13.4 3.5 L13.7 8.4 L14.3 4 Q14.5 2.8 15.8 3 Q17 3.2 16.8 4.5 L16.7 8.9 L17.7 6 Q18.2 4.8 19.3 5.2 Q20.5 5.6 20.1 7 L18.8 13.4 Q18.3 16 16.6 17.2 L16.5 20.8 Z"),
        colorShape(Violet, "M8.3 17.1 H16.2 L15.9 20.1 H8.9 Z"),
        detail("M9 17.3 H16.3 M10.5 18.5 L10.8 20 M13.4 18.5 V20"),
    ),
    "fashion_cleanser" to listOf(
        objectShape(Mint, "M5.3 3.7 H18.7 L16.3 16.8 Q12 18 7.7 16.8 Z"),
        objectShape(Ivory, "M7.8 16.6 H16.2 V21 H7.8 Z"),
        colorShape(Green, "M12 7.7 Q8.7 11.4 9.7 13.2 Q10.9 15.2 13.1 14.2 Q15.8 13 12 7.7 Z"),
        detail("M6.8 5.8 H17.2 M10.5 19.5 H13.5"),
    ),
    "fashion_lotion" to listOf(
        objectShape(Blue, "M3.5 10 Q3.5 8.7 5 8.7 H9.2 Q10.6 8.7 10.6 10 V20.8 H3.5 Z"),
        objectShape(Denim, "M5 5.2 H9 V8.7 H5 Z"),
        objectShape(Mint, "M12 7.7 Q12 6.5 13.4 6.5 H18.7 Q20.1 6.5 20.1 7.7 V20.8 H12 Z"),
        edge("M16 6.5 V3.5 H20"),
        colorShape(Ivory, "M4.6 13.9 H9.4 V17.4 H4.6 Z M13.2 12 H18.9 V17.8 H13.2 Z"),
        detail("M14.6 14.5 H17.5"),
    ),
    "fashion_cream" to listOf(
        objectShape(Rose, "M4.5 11.2 H19.5 L19 17.8 Q18.7 20.1 16 20.1 H8 Q5.3 20.1 5 17.8 Z"),
        objectShape(Ivory, "M4.2 11.4 L4.9 7.1 Q5.2 5.8 7 5.8 H17 Q18.8 5.8 19.1 7.1 L19.8 11.4 Z"),
        colorShape(Apricot, "M10 14.1 H14 Q15 14.1 15 15.4 Q15 16.7 14 16.7 H10 Q9 16.7 9 15.4 Q9 14.1 10 14.1 Z"),
        detail("M6.6 8.9 H17.4"),
    ),
    "fashion_eyecream" to listOf(
        objectShape(Lilac, "M6.6 3.9 L20.5 8 L14.5 17.6 L8.2 15.8 Z"),
        objectShape(Violet, "M8.3 15.6 L14.6 17.5 L13.4 21.1 L7.2 19.3 Z"),
        colorShape(Ivory, "M9.2 10.5 Q12.5 7.7 16 11.9 Q12.9 14.8 9.2 10.5 Z"),
        detail("M9.2 10.5 Q12.5 7.7 16 11.9 Q12.9 14.8 9.2 10.5 M12.6 10.8 L12.4 11.7 M8.5 5.8 L18.6 8.8"),
    ),
    "fashion_serum" to listOf(
        objectShape(Tan, "M6.6 12 Q6.6 9.7 9.2 9.7 H14.8 Q17.4 9.7 17.4 12 V18.9 Q17.4 21 15.4 21 H8.6 Q6.6 21 6.6 18.9 Z"),
        objectShape(Ivory, "M9.2 6.9 H14.8 V10 H9.2 Z"),
        objectShape(Brown, "M9.9 6.9 V4.3 Q9.9 2.8 12 2.8 Q14.1 2.8 14.1 4.3 V6.9 Z"),
        colorShape(Ivory, "M8 13 H16 V17.9 H8 Z"),
        detail("M12 13.9 L10.8 15.7 Q11.5 17.2 13.2 16.1 Z"),
    ),
    "fashion_shaving_foam" to listOf(
        objectShape(Blue, "M8 10.2 Q8 8.6 10.2 8.6 H14.8 Q17 8.6 17 10.2 V20.7 H8 Z"),
        objectShape(Ivory, "M7.6 9.4 Q4.6 7.2 8 5.8 Q7.4 3.6 10.2 3.3 Q11.8 1.7 13.5 4 Q15.8 3.4 16.5 5.8 Q19.1 6.2 18 9.3 Z"),
        colorShape(Denim, "M8.8 13.4 H16.2 V17.6 H8.8 Z"),
        detail("M10.2 15.5 H14.8"),
    ),
    "fashion_foundation" to listOf(
        objectShape(Apricot, "M6.2 10.5 Q6.2 9 8 8.8 H16 Q17.8 9 17.8 10.5 V19 Q17.8 21 15.8 21 H8.2 Q6.2 21 6.2 19 Z"),
        objectShape(Brown, "M10.2 5.5 H13.8 V8.8 H10.2 Z"),
        edge("M12 5.5 V3.1 H16.7"),
        colorShape(Ivory, "M7.1 13.2 H16.9 V17 H7.1 Z"),
        detail("M9.7 15.2 H14.3"),
    ),
    "fashion_lipstick" to listOf(
        objectShape(Rose, "M9 10 V5.2 Q10.8 4.8 13.9 2.8 Q15 2.3 15 3.5 V10 Z"),
        objectShape(Honey, "M8.4 9.6 H15.6 V13.4 H8.4 Z"),
        objectShape(Brown, "M7.6 13.3 H16.4 V21 H7.6 Z"),
        colorShape(Apricot, "M9.3 14.2 H10.7 V20 H9.3 Z"),
    ),
    "fashion_perfume" to listOf(
        objectShape(Lilac, "M10 3.2 H14 V8.3 H10 Z"),
        objectShape(Rose, "M8.1 8.1 H15.9 L19.5 11.4 V17.5 L16.2 21 H7.8 L4.5 17.5 V11.4 Z"),
        colorShape(Ivory, "M12 10.8 L16 14.5 L12 18.3 L8 14.5 Z"),
        detail("M12 12.9 V16.2 M10.5 14.5 H13.5 M6.5 11.7 V16.6"),
    ),
    "fashion_eyeshadow" to listOf(
        objectShape(Lilac, "M4.2 10 L8.5 4 H19 L15.8 10 Z"),
        colorShape(Ivory, "M8.6 5.4 H16.3 L14.4 8.2 H6.7 Z"),
        objectShape(Violet, "M3.8 10 H20.2 Q21.3 10 21.3 11.6 V18.9 H2.7 V11.6 Q2.7 10 3.8 10 Z"),
        colorShape(Rose, "M5 12.5 H8.6 V16.2 H5 Z"),
        colorShape(Honey, "M10.2 12.5 H13.8 V16.2 H10.2 Z"),
        colorShape(Apricot, "M15.4 12.5 H19 V16.2 H15.4 Z"),
    ),
    "fashion_nail_polish" to listOf(
        objectShape(Violet, "M9.4 2.9 H14.6 L14.1 10 H9.9 Z"),
        objectShape(Rose, "M8.7 9.6 H15.3 Q17.3 10.1 17.3 12.4 V18.9 Q17.3 21.1 15.2 21.1 H8.8 Q6.7 21.1 6.7 18.9 V12.4 Q6.7 10.1 8.7 9.6 Z"),
        colorShape(Ivory, "M8.4 13.6 H15.6 V17.9 H8.4 Z"),
        detail("M11.2 4.6 V8.4 M10 15.8 H14"),
    ),
    "fashion_haircut" to listOf(
        objectShape(Mint, "M4.2 4 H7.2 V15.3 H5.2 V21 H3.6 V4 Z"),
        edge("M7.2 5.2 H9.5 M7.2 7.7 H9.5 M7.2 10.2 H9.5 M7.2 12.7 H9.5"),
        objectShape(Blue, "M13.4 13.5 L19.1 3.3 L20.7 4.4 L16.5 15 Z M14.8 13.6 L11.6 5 L13.1 4.2 L18 13.4 Z"),
        objectShape(Rose, "M13.6 14.9 A2.6 2.6 0 1 1 13.6 20.1 A2.6 2.6 0 1 1 13.6 14.9 Z M19.1 15.6 A2.6 2.6 0 1 1 19.1 20.8 A2.6 2.6 0 1 1 19.1 15.6 Z"),
    ),
    "fashion_manicure" to listOf(
        objectShape(Apricot, "M6.9 21 L4 15 L3 11.2 Q3.2 9.9 4.7 10.1 L7.2 13.4 L7.1 5.2 Q7.2 3.8 8.5 3.8 Q9.8 3.8 9.8 5.2 V8.7 L10.2 4 Q10.3 2.6 11.7 2.6 Q12.9 2.6 13 4 V8.5 L13.8 5 Q14.1 3.8 15.4 4 Q16.6 4.2 16.5 5.5 L16.1 9.8 L17.3 7.3 Q18 6.1 19.2 6.6 Q20.4 7.1 19.9 8.6 L18.4 13.2 Q18 18.4 15.7 21 Z"),
        colorShape(Rose, "M7.7 5 Q8.3 4.4 9.2 5 V6.8 H7.7 Z M10.7 3.9 Q11.5 3.3 12.4 3.9 V5.7 H10.7 Z M14.1 5.4 Q15.1 4.7 15.9 5.5 L15.7 7.2 L13.8 6.9 Z"),
        detail("M8.4 17.3 Q12 19.8 15.7 17.1"),
    ),
    "fashion_beauty" to listOf(
        objectShape(Apricot, "M5.6 7.9 Q5.6 3.8 11.8 3.8 Q18.1 3.8 18.1 7.9 V13.1 Q17.8 18.7 11.8 21 Q5.8 18.7 5.6 13.1 Z"),
        objectShape(Green, "M5.8 9.3 Q9.4 7.3 11.7 8.9 Q14 7.3 17.9 9.3 L17 14.4 Q16.5 16.6 14.1 18 Q12 19.1 9.3 18 Q6.4 16.8 6.5 14.4 Z"),
        detail("M8 11.9 Q9.1 10.9 10.2 11.9 M13.1 11.9 Q14.2 10.9 15.3 11.9 M10.2 15 Q12 15.8 13.4 15"),
    ),
    "fashion_hairdye" to listOf(
        objectShape(Rose, "M3.1 14 Q7.9 11.1 13 14 L12 19 Q8 21.6 4.3 19 Z"),
        objectShape(Apricot, "M3.1 14 Q4 11.3 8.1 11.3 Q12 11.3 13 14 Q8 16.6 3.1 14 Z"),
        objectShape(Violet, "M12 16.6 L17 6.6 L19 7.7 L14 17.7 Z"),
        objectShape(Honey, "M16.1 6.8 L17.8 3 L22 5.1 L20.2 8.8 Z"),
        detail("M18.2 4.6 L17.1 6.7 M20 5.6 L18.9 7.7"),
    ),
    "fashion_jewelry" to listOf(
        edge("M11.9 14.1 Q7.6 13.1 5.5 9.5 Q4.4 6.4 7.7 4.7 Q12 2.7 16.3 4.7 Q19.6 6.4 18.5 9.5 Q16.4 13.1 12.1 14.1", 1.65f),
        objectShape(Honey, "M10.8 13.2 Q12 12.7 13.2 13.2 V15.2 H10.8 Z"),
        objectShape(Violet, "M9.5 15 H14.5 L16.5 17.7 L12 21.4 L7.5 17.7 Z"),
        colorShape(Lilac, "M9.9 15.6 H14.1 L15.2 17.4 H8.8 Z"),
        detail("M8 17.6 H16 M11 17.8 L12 20.6 L13 17.8"),
    ),
    "fashion_costume" to listOf(
        objectShape(Violet, "M8.1 5.1 H15.9 L18.4 6.9 L21.6 17.1 L18.2 18.9 L15.8 13.6 L16.7 21 H7.3 L8.2 13.6 L5.8 18.9 L2.4 17.1 L5.6 6.9 Z"),
        objectShape(Rose, "M7.6 5.3 L9 2.8 L12 5.8 L15 2.8 L16.4 5.3 L15 8.2 L12 6.5 L9 8.2 Z"),
        colorShape(Honey, "M8.6 13.5 H15.4 L15.65 16 H8.35 Z"),
        detail("M10.4 14.7 H13.6 M12 8.6 V12.2 M12 16.4 V20.2 M4.2 15.4 L6.5 16.6 M17.5 16.6 L19.8 15.4"),
    ),
)

private val petIllustrations = mapOf(
    "pets_group" to listOf(
        objectShape(Tan, "M8.2 6 Q5.9 8.1 6.2 12.7 L5.4 15.2 Q5.8 20.7 12 21 Q18.2 20.7 18.6 15.2 L17.8 12.7 Q18.1 8.1 15.8 6 Q12 3.1 8.2 6 Z"),
        objectShape(Brown, "M8.6 5.5 Q3.5 3.7 2.8 9.2 Q2.1 13.3 4.1 16.2 Q6 16.8 6.8 14 Q8.2 10.3 8.6 5.5 Z M15.4 5.5 Q20.5 3.7 21.2 9.2 Q21.9 13.3 19.9 16.2 Q18 16.8 17.2 14 Q15.8 10.3 15.4 5.5 Z"),
        colorShape(Ivory, "M7.3 16 Q7.4 12.7 12 12.9 Q16.6 12.7 16.7 16 Q16.7 20.1 12 20.2 Q7.3 20.1 7.3 16 Z"),
        detail("M8.9 11.3 V12.2 M15.1 11.3 V12.2 M11 15 H13 M12 15 V17 Q10.9 18.4 9.5 17.2 M12 17 Q13.1 18.4 14.5 17.2", 1.3f),
    ),
    "pet_boarding" to listOf(
        edge("M9.6 6.9 V5 Q9.6 3.5 11.1 3.5 H13 Q14.4 3.5 14.4 5 V6.9"),
        objectShape(Mint, "M6.4 6.9 H17.6 Q20.1 7.2 20.5 9.7 L21.5 19.8 H2.5 L3.5 9.7 Q3.9 7.2 6.4 6.9 Z"),
        objectShape(Denim, "M9.5 10.1 H14.5 Q16.4 10.1 16.4 12 V18 H7.6 V12 Q7.6 10.1 9.5 10.1 Z"),
        colorShape(Ivory, "M9 17 V13.4 L10.5 14.3 Q12 13.6 13.5 14.3 L15 13.4 V17 Z"),
        detail("M9.3 11.5 H14.7 M5.2 12.2 H6 M18 12.2 H18.8 M3.2 18 H20.8"),
    ),
    "pet_cat_food" to listOf(
        objectShape(Rose, "M6.1 3.3 H17.2 L16.5 6.2 L18.7 18.6 Q18.9 20.9 17 21.1 H6.1 Q4.3 21 4.5 18.7 L6.8 6.2 Z"),
        colorShape(Apricot, "M6.7 15.9 H16.9 L17.5 19.9 H5.7 Z"),
        colorShape(Ivory, "M8.2 13.1 V8.6 L10.4 10.2 Q11.7 9.8 13 10.2 L15.2 8.6 V13.1 Q15 15.7 11.7 15.7 Q8.4 15.7 8.2 13.1 Z"),
        detail("M10.2 12.8 H10.35 M13.1 12.8 H13.25 M11.5 14.1 H11.9 M6.6 6.3 H16.7 M8.4 18.1 H8.8 M11.5 17.9 H11.9 M14.5 18.4 H14.9", 1.1f),
    ),
    "pet_dog_food" to listOf(
        objectShape(Blue, "M6.4 3.6 H16 L19.7 6.6 H7.7 Z"),
        objectShape(Denim, "M7.7 6.6 H19.7 V20.5 H7.7 Z"),
        objectShape(Ivory, "M4.1 5.7 H16 V20.5 H4.1 Z"),
        colorShape(Tan, "M7.9 10.2 Q11.4 8.6 13.4 12.3 V15.4 L12.3 16.9 H8.4 Q6.3 16.5 6.5 14.4 L7.4 13.6 Z"),
        colorShape(Brown, "M12.9 11.6 Q11.3 10.4 10.4 11.4 L11.6 15 Q13.2 15.2 13.4 13.2 Z"),
        detail("M8.4 12.3 H8.55 M6.8 14.1 H7.3 M7.4 18.3 H7.8 M10.2 18.6 H10.6 M13 18.2 H13.4", 1.1f),
    ),
    "pet_canned_food" to listOf(
        objectShape(Tan, "M4.1 9 Q12 6.7 19.9 9 V17.7 Q19.8 20.4 12 20.5 Q4.2 20.4 4.1 17.7 Z"),
        colorShape(Blue, "M4.9 12.2 Q12 14.2 19.1 12.2 V16.9 Q12 19 4.9 16.9 Z"),
        objectShape(Ivory, "M4.1 9 Q4.1 6.1 12 6.1 Q19.9 6.1 19.9 9 Q19.9 11.8 12 11.8 Q4.1 11.8 4.1 9 Z"),
        detail("M10 8.5 Q10 7.7 12 7.7 Q14 7.7 14 8.5 Q14 9.3 12 9.3 Q10 9.3 10 8.5 Z M9.4 15.2 L10.5 14.6 L12 15.3 L13.5 14.6 L14.6 15.2 L13.5 16 L12 15.3 L10.5 16 Z"),
    ),
    "pet_snacks" to listOf(
        objectShape(Honey, "M8.1 4.3 H15.9 L18.1 9.4 L18.9 19.7 Q12 22.1 5.1 19.7 L5.9 9.4 Z"),
        colorShape(Ivory, "M6.6 11 H17.4 L18 18.4 Q12 20 6 18.4 Z"),
        colorShape(Tan, "M7.7 14.8 L10.4 12.6 L12.1 14.5 L9.4 16.8 Z M12.2 16.3 L14.9 13.8 L16.5 15.6 L13.8 18.1 Z"),
        detail("M7.5 6.9 H16.5 M7.6 9 H16.4"),
    ),
    "pet_goat_milk" to listOf(
        objectShape(Mint, "M6.8 8.2 H17.2 Q18.8 8.2 18.8 10 V19.2 Q18.8 21 17.2 21 H6.8 Q5.2 21 5.2 19.2 V10 Q5.2 8.2 6.8 8.2 Z"),
        objectShape(Green, "M5.4 4.4 H18.6 V8.4 H5.4 Z"),
        colorShape(Ivory, "M8.4 12.2 L7.4 10.9 L8 14.5 Q8.4 17.8 12 18.8 Q15.6 17.8 16 14.5 L16.6 10.9 L15.6 12.2 Q12 10.5 8.4 12.2 Z"),
        detail("M8.4 12.2 L7.4 10.9 M15.6 12.2 L16.6 10.9 M10.1 14.5 H10.3 M13.7 14.5 H13.9 M11.6 16.8 H12.4"),
    ),
    "pet_litter" to listOf(
        objectShape(Blue, "M3.1 12.1 H20.9 L19.1 19.1 Q18.5 20.4 16.7 20.4 H7.3 Q5.5 20.4 4.9 19.1 Z"),
        objectShape(Tan, "M3.2 12 Q3.9 9.6 8 9.6 H16 Q20.1 9.6 20.8 12 Q19.8 15 12 15 Q4.2 15 3.2 12 Z"),
        edge("M12 12 L20.6 3.8", 2.2f),
        objectShape(Mint, "M8.2 11.6 L10.8 9.1 L14 11.9 L11.8 14.4 Q9.2 14.9 8.2 11.6 Z"),
        detail("M6.5 12.3 H6.7 M15.9 12.7 H16.1 M18.1 11.7 H18.3"),
    ),
    "pet_scratcher" to listOf(
        objectShape(Tan, "M3.1 15.3 L10.3 6.2 H18.1 L21 16.5 L17.7 19.1 H4.1 Z"),
        objectShape(Honey, "M3.1 15.3 L10.3 6.2 H18.1 L16.4 15.3 Z"),
        detail("M10.8 7.7 L5.8 14 M13 7.7 L8.4 14 M15.2 7.7 L11 14 M17 7.7 L13.5 14 M16.4 15.3 L17.7 19.1"),
    ),
    "pet_leash" to listOf(
        objectShape(Mint, "M4.3 7.5 Q5.2 3.9 9.4 4.1 Q12.1 4.2 12.5 6.7 Q12.9 9.6 8.6 12.1 L6.2 9.6 Q9.9 7.6 9.4 6.8 Q8.5 6.2 7.3 8.1 L5.1 11 Q2.9 12 2.9 9.7 Z"),
        edge("M8.4 11.5 Q11.9 10.3 12.7 13.6 Q13.4 16.6 15.3 16.6", 2.1f),
        objectShape(Honey, "M15.1 15 L17.3 15.2 L20.2 13.9 Q21.2 14.4 21.4 15.8 L19.6 18.4 L16.6 18.6 L15.3 17.6 Z"),
        detail("M18.5 16.2 L20.4 15.4"),
    ),
    "pet_bed" to listOf(
        objectShape(Rose, "M2.8 14.1 Q3.3 7.5 12 7.5 Q20.7 7.5 21.2 14.1 L20.8 17.5 Q19 20.4 12 20.6 Q5 20.4 3.2 17.5 Z"),
        objectShape(Apricot, "M4.2 14 Q4.7 10.3 12 10.1 Q19.3 10.3 19.8 14 Q19.1 17.2 12 17.4 Q4.9 17.2 4.2 14 Z"),
        colorShape(Ivory, "M7.3 13.7 Q12 11.3 16.7 13.7 Q12 16.1 7.3 13.7 Z"),
        detail("M7.4 17.4 L7.6 19.1 M16.6 17.4 L16.4 19.1"),
    ),
    "pet_training_pad" to listOf(
        objectShape(Blue, "M6 5 H20.5 V17.1 L17.2 20.4 H3.5 V8.2 Z"),
        colorShape(Ivory, "M6.6 7 H18.6 V16.4 L16.2 18.5 H5.3 V9 Z"),
        objectShape(Mint, "M17.2 20.4 V17.1 H20.5 Z"),
        colorShape(Denim, "M11.6 8.8 Q8.1 12.9 9.3 14.7 Q10.7 16.7 12.5 15.5 Q15.1 14 11.6 8.8 Z"),
        detail("M6.6 16.9 L7.7 16.1 M15.8 9.5 L17 8.6"),
    ),
    "pet_mouse_toy" to listOf(
        edge("M6.5 15.4 Q2.6 17 2.2 13.8 Q1.9 11.9 3.3 10.8"),
        objectShape(Lilac, "M6.2 15.3 Q5.3 11 8.3 8.4 Q12.4 5.8 16.2 10.5 L21.3 14.7 Q21.8 15.3 20.5 16 L14.5 17.6 Q8.7 19.3 6.2 15.3 Z"),
        objectShape(Rose, "M12.7 11.5 Q10.7 9.4 12 7.8 Q14.2 5.9 15.9 8.1 Q17.1 9.9 15.3 11.4 Z"),
        detail("M17.1 13.6 H17.3 M20.3 15 H20.5", 1.4f),
    ),
    "pet_chew" to listOf(
        objectShape(Honey, "M7.5 12.8 L12.8 7.5 Q11.7 5.4 13.4 4.3 Q15.4 2.9 17 5.5 Q19.4 4.2 20.5 6.2 Q21.6 8.4 19.5 9.8 Q18 10.7 16.6 9.7 L10 16.3 Q11.1 17.9 10.2 19.5 Q8.8 21.6 6.6 20.5 Q4.6 19.4 5.9 17 Q3.3 15.4 4.7 13.4 Q5.8 11.7 7.5 12.8 Z"),
        colorShape(Tan, "M8.5 13.2 L13.3 8.4 L15.8 10.1 L10.2 15.7 Z"),
        detail("M9.1 12.4 L11.7 15 M11.1 10.4 L13.7 13 M13.1 8.5 L15.6 11", 1.3f),
    ),
    "pet_wand" to listOf(
        edge("M3.2 20.1 L14.9 4.5", 2.15f),
        colorShape(Tan, "M4.3 20.3 L2.5 19 L6.4 13.8 L8.3 15.2 Z"),
        edge("M14.9 4.5 Q20.6 4.7 19.7 10.7", 1.15f),
        objectShape(Rose, "M19.7 10.7 Q22.9 13.7 19.9 17.9 Q18.7 20.1 16.5 21 Q16.1 17.7 17.4 14.3 Q18.2 12.5 19.7 10.7 Z"),
        detail("M19.7 12.8 Q19.1 16 17.5 18.5 M18.9 15.4 L20.7 14.7"),
    ),
    "pet_frisbee" to listOf(
        objectShape(Rose, "M2.9 13 Q3.7 8.7 12 7.9 Q20.1 7 21.3 11.1 L21.1 14.1 Q20.4 17.7 12.4 18.5 Q4.1 19.3 3 15.7 Z"),
        objectShape(Apricot, "M3.1 12.5 Q4.2 8.4 12 7.9 Q19.8 7.4 21.3 11.6 Q20.3 15.4 12.2 16.1 Q4.1 16.8 3.1 12.5 Z"),
        detail("M7.5 12.1 Q8.9 10.2 12.5 10.1 Q16.3 10 17 11.8 Q15.7 13.4 12.2 13.7 Q9 13.8 7.5 12.1 Z"),
    ),
    "pet_vaccine" to listOf(
        edge("M5.3 19.4 L8.2 16.5 M17.3 6.8 L20 4.1 M18.5 2.7 L21.5 5.7"),
        objectShape(Blue, "M7.9 14.4 L14.9 7.4 L18.2 10.7 L11.2 17.7 Z"),
        colorShape(Ivory, "M9.3 14.4 L13 10.7 L14.8 12.5 L11.2 16.1 Z"),
        detail("M11.1 12.7 L12.4 14 M13 10.9 L14.3 12.2 M16.9 5.5 L19.1 7.7"),
        colorShape(Rose, "M3.7 20.1 Q1.4 22.1 3.7 22.7 Q5.4 22.3 3.7 20.1 Z"),
    ),
    "pet_deworming" to listOf(
        objectShape(Mint, "M8.3 6.7 H15.7 L17.1 10.1 L15.1 19.1 Q12 20.5 8.9 19.1 L6.9 10.1 Z"),
        objectShape(Ivory, "M9.1 3.4 H14.9 L15.5 7 H8.5 Z"),
        colorShape(Green, "M8.2 11 H15.8 L14.9 15.8 Q12 17.1 9.1 15.8 Z"),
        detail("M9.9 14.4 L11.3 15.6 L14.2 12.7 M9.4 9.4 H14.6"),
    ),
    "pet_neuter" to listOf(
        objectShape(Lilac, "M9.3 7.4 L4.3 17.5 Q6.8 21 12 21 Q17.2 21 19.7 17.5 L14.7 7.4 Z"),
        objectShape(Ivory, "M8.5 8.2 Q8.5 5.6 12 5.6 Q15.5 5.6 15.5 8.2 Q15.5 10.8 12 10.8 Q8.5 10.8 8.5 8.2 Z"),
        detail("M7.3 16.5 Q12 18.8 16.7 16.5 M9.3 13.8 L10.2 14.5 M12 13.8 V14.9 M14.7 13.8 L13.8 14.5"),
    ),
    "pet_vet_visit" to listOf(
        edge("M4.2 4.1 V8.2 Q4.2 12.7 8.5 12.7 Q12.8 12.7 12.8 8.2 V4.1 M5.6 4.1 H3.2 M11.4 4.1 H13.8 M8.5 12.7 V16.3 Q8.5 20.9 12.2 20.9 Q16.1 20.9 16.1 16.3 V14.8", 1.7f),
        objectShape(Rose, "M16.1 14.8 Q11.4 12 13.3 9.7 Q14.7 8.3 16.1 10 Q17.5 8.3 18.9 9.7 Q20.8 12 16.1 14.8 Z"),
    ),
    "pet_checkup" to listOf(
        objectShape(Tan, "M5.2 5.2 H18.8 V21 H5.2 Z"),
        objectShape(Ivory, "M7 7.8 H17 V19.2 H7 Z"),
        objectShape(Blue, "M9 4.7 Q9 3 12 3 Q15 3 15 4.7 V6.7 H9 Z"),
        detail("M8.9 11.1 L9.8 12.1 L11.5 10.2 M13.1 11.2 H15.3 M8.9 15.7 L9.8 16.7 L11.5 14.8 M13.1 15.8 H15.3", 1.2f),
    ),
    "pet_bathing" to listOf(
        objectShape(Tan, "M7.4 12.7 Q6.4 8.2 8.3 6.9 L10.8 8 Q12.7 7.1 14.2 8 L16.6 6.8 Q18.7 9.5 17.1 13.2 Z"),
        objectShape(Blue, "M3.5 12.8 H20.5 L19.5 17.2 Q18.7 20.2 15.4 20.3 H8.6 Q5.3 20.2 4.5 17.2 Z"),
        objectShape(Ivory, "M3.3 12.9 Q2.3 10.3 5 10.2 Q5.3 8.3 7.1 9.7 Q8.9 9.8 9.3 12.9 Z M15.2 12.9 Q14.5 10.6 16.9 10.1 Q19.2 8.9 19.9 10.2 Q22.1 10.1 20.8 12.9 Z"),
        detail("M6.9 16.5 H17.1 M10.9 10.5 H11.1 M13.3 10.5 H13.5"),
    ),
    "pet_grooming" to listOf(
        objectShape(Rose, "M4.8 5.4 Q4.8 3.3 7.1 3.3 H10.2 Q12.5 3.3 12.5 5.4 V10.4 Q12.5 12.2 10.2 12.6 L10.3 20.9 H7.1 V12.6 Q4.8 12.2 4.8 10.4 Z"),
        detail("M6.8 5.7 V9.9 M8.7 5.7 V9.9 M10.5 5.7 V9.9"),
        edge("M16.1 12.3 L21 5.3 M18.2 12.3 L14.6 5"),
        objectShape(Blue, "M15.7 13.1 A2.1 2.1 0 1 1 15.7 17.3 A2.1 2.1 0 1 1 15.7 13.1 Z M19.4 14.7 A2.1 2.1 0 1 1 19.4 18.9 A2.1 2.1 0 1 1 19.4 14.7 Z"),
    ),
    "pet_special_fee" to listOf(
        objectShape(Ivory, "M5.5 3.3 L8.7 4.6 L12 3.3 L15.3 4.6 L18.5 3.3 V20.8 L15.3 19.5 L12 20.8 L8.7 19.5 L5.5 20.8 Z"),
        colorShape(Tan, "M9.5 11.8 Q12 9.3 14.5 11.8 Q15.4 14.2 12 13.9 Q8.6 14.2 9.5 11.8 Z M8.3 9.6 A1 1 0 1 1 8.3 11.6 A1 1 0 1 1 8.3 9.6 Z M11.1 7.9 A1 1 0 1 1 11.1 9.9 A1 1 0 1 1 11.1 7.9 Z M14.1 8.3 A1 1 0 1 1 14.1 10.3 A1 1 0 1 1 14.1 8.3 Z"),
        detail("M8.6 16.4 H15.4"),
    ),
)

// The separate category files call the drawing helpers during their initialization.
private val illustratedMarkers by lazy {
    fashionIllustrations + petIllustrations + freshIllustrations + drinkIllustrations + studyIllustrations + socialIllustrations +
        groceryIllustrations + homeIllustrations + applianceIllustrations + healthIllustrations +
        specificIllustrations + savorySnackIllustrations + sweetSnackIllustrations +
        digitalIllustrations + housingIllustrations + financeIllustrations + entertainmentIllustrations +
        refinementIllustrations + goodsAuditIllustrations + serviceIllustrations + coverageIllustrations + subscriptionIllustrations + miscIllustrations
}

internal val illustratedCategoryMarkerKinds: Set<String>
    get() = illustratedMarkers.keys
