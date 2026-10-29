package com.intolerance.tracker.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Balloon metaphor for gas severity: 1 = limp empty balloon, 2 = inflated balloon,
 * 3 = balloon bursting. Decorative: the level is always announced through the adjacent label.
 */
@Composable
fun GasLevelIcon(
    level: Int,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    val fill = tint.copy(alpha = 0.22f)
    Canvas(modifier = modifier.size(40.dp).clearAndSetSemantics {}) {
        val stroke = Stroke(width = size.width * 0.06f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (level.coerceIn(1, 3)) {
            1 -> drawDeflated(tint, fill, stroke)
            2 -> drawInflated(tint, fill, stroke)
            else -> drawBursting(tint, fill, stroke)
        }
    }
}

private fun DrawScope.drawKnotAndString(tint: Color, stroke: Stroke, knotY: Float, stringLength: Float) {
    val w = size.width
    val h = size.height
    val knot = Path().apply {
        moveTo(w * 0.5f, h * knotY)
        lineTo(w * 0.44f, h * (knotY + 0.07f))
        lineTo(w * 0.56f, h * (knotY + 0.07f))
        close()
    }
    drawPath(knot, tint)
    val string = Path().apply {
        moveTo(w * 0.5f, h * (knotY + 0.07f))
        cubicTo(
            w * 0.38f, h * (knotY + 0.07f + stringLength * 0.4f),
            w * 0.62f, h * (knotY + 0.07f + stringLength * 0.6f),
            w * 0.5f, h * (knotY + 0.07f + stringLength)
        )
    }
    drawPath(string, tint, style = stroke)
}

private fun DrawScope.drawDeflated(tint: Color, fill: Color, stroke: Stroke) {
    val w = size.width
    val h = size.height
    val body = Path().apply {
        moveTo(w * 0.5f, h * 0.55f)
        cubicTo(w * 0.2f, h * 0.5f, w * 0.14f, h * 0.72f, w * 0.34f, h * 0.76f)
        cubicTo(w * 0.44f, h * 0.78f, w * 0.56f, h * 0.78f, w * 0.66f, h * 0.76f)
        cubicTo(w * 0.86f, h * 0.72f, w * 0.8f, h * 0.5f, w * 0.5f, h * 0.55f)
        close()
    }
    drawPath(body, fill)
    drawPath(body, tint, style = stroke)
    drawKnotAndString(tint, stroke, knotY = 0.47f, stringLength = 0.0f)
}

private fun DrawScope.drawInflated(tint: Color, fill: Color, stroke: Stroke) {
    val w = size.width
    val h = size.height
    val topLeft = Offset(w * 0.2f, h * 0.06f)
    val bodySize = Size(w * 0.6f, h * 0.66f)
    drawOval(fill, topLeft, bodySize)
    drawOval(tint, topLeft, bodySize, style = stroke)
    drawArc(
        color = Color.White.copy(alpha = 0.7f),
        startAngle = 200f,
        sweepAngle = 55f,
        useCenter = false,
        topLeft = Offset(w * 0.3f, h * 0.15f),
        size = Size(w * 0.36f, h * 0.44f),
        style = stroke
    )
    drawKnotAndString(tint, stroke, knotY = 0.72f, stringLength = 0.2f)
}

private fun DrawScope.drawBursting(tint: Color, fill: Color, stroke: Stroke) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.5f
    val points = 10
    val burst = Path()
    for (i in 0 until points * 2) {
        val angle = PI * i / points - PI / 2
        val radius = if (i % 2 == 0) w * 0.46f else w * 0.24f
        val x = cx + (radius * cos(angle)).toFloat()
        val y = cy + (radius * sin(angle)).toFloat()
        if (i == 0) burst.moveTo(x, y) else burst.lineTo(x, y)
    }
    burst.close()
    drawPath(burst, fill)
    drawPath(burst, tint, style = stroke)
    drawCircle(tint, radius = w * 0.05f, center = Offset(cx, cy))
}
