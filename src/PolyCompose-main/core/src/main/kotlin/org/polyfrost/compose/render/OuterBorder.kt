package org.polyfrost.compose.render

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp

/**
 * Draws a [width] border of [color] around the outside of [shape], so unlike `border` it covers none of the content. It
 * draws past the bounds without taking layout space. Rounded corners grow by [width] so the border keeps its width there
 */
public fun Modifier.outerBorder(width: Dp, color: Color, shape: Shape = RectangleShape): Modifier = drawWithCache {
    val w = width.toPx()
    if (w <= 0f) return@drawWithCache onDrawBehind {}
    val half = w / 2f
    val centre = Size(size.width + w, size.height + w)
    val grown = if (shape is RoundedCornerShape) {
        RoundedCornerShape(
            CornerSize(shape.topStart.toPx(size, this) + half),
            CornerSize(shape.topEnd.toPx(size, this) + half),
            CornerSize(shape.bottomEnd.toPx(size, this) + half),
            CornerSize(shape.bottomStart.toPx(size, this) + half),
        )
    } else {
        shape
    }
    val outline = grown.createOutline(centre, layoutDirection, this)
    val stroke = Stroke(w)
    onDrawBehind { translate(-half, -half) { drawOutline(outline, color, style = stroke) } }
}
