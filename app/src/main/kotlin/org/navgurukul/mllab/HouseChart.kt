package org.navgurukul.mllab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val X0 = 400.0
private const val X1 = 2200.0
private const val Y1 = 100.0

/** House sizes against prices, the learner's line, and each house's miss. Dragging either end tilts the line. */
@Composable
fun HouseChart(points: Points, line: Line, onDrag: ((Line) -> Unit)?, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val now by rememberUpdatedState(line)
    val drag by rememberUpdatedState(onDrag)
    val drags = if (onDrag == null) Modifier else Modifier.pointerInput(Unit) {
        var left = true
        detectDragGestures(onDragStart = { left = it.x < size.width / 2 }) { change, by ->
            change.consume()
            val dy = -by.y / (size.height - 40.dp.toPx()) * Y1
            val y0 = (now.at(X0) + if (left) dy else 0f.toDouble()).coerceIn(-20.0, 120.0)
            val y1 = (now.at(X1) + if (left) 0f.toDouble() else dy).coerceIn(-20.0, 120.0)
            val slope = (y1 - y0) / (X1 - X0)
            drag?.invoke(Line(slope, y0 - slope * X0))
        }
    }
    Canvas(modifier.then(drags).semantics {
        contentDescription = "Ghar ka size aur keemat ka graph. Line ka error ${"%.1f".format(points.mse(line))}"
    }) {
        val left = 34.dp.toPx()
        val top = 18.dp.toPx()
        val right = size.width - 12.dp.toPx()
        val bottom = size.height - 22.dp.toPx()
        fun px(x: Double) = (left + (x - X0) / (X1 - X0) * (right - left)).toFloat()
        fun py(y: Double) = (bottom - y / Y1 * (bottom - top)).toFloat()
        val small = TextStyle(fontSize = 11.sp, color = Ink.soft)

        for (y in 0..100 step 25) {
            drawLine(Ink.line, Offset(left, py(y.toDouble())), Offset(right, py(y.toDouble())), 1.dp.toPx())
            val t = measurer.measure("$y", small)
            drawText(t, topLeft = Offset(left - t.size.width - 6.dp.toPx(), py(y.toDouble()) - t.size.height / 2))
        }
        for (x in listOf(500, 1000, 1500, 2000)) {
            val t = measurer.measure("$x", small)
            drawText(t, topLeft = Offset(px(x.toDouble()) - t.size.width / 2, bottom + 4.dp.toPx()))
        }
        drawText(measurer, "keemat (lakh ₹)", Offset(left, 0f), small)
        val unit = measurer.measure("size (sq ft)", small)
        drawText(unit, topLeft = Offset(right - unit.size.width, bottom - unit.size.height - 2.dp.toPx()))

        clipRect(left, top, right, bottom) {
            points.x.forEachIndexed { i, x ->
                drawLine(Ink.miss, Offset(px(x), py(points.y[i])), Offset(px(x), py(line.at(x))), 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())))
            }
            drawLine(Ink.brand, Offset(px(X0), py(line.at(X0))), Offset(px(X1), py(line.at(X1))), 3.dp.toPx())
            points.x.forEachIndexed { i, x -> drawCircle(Ink.text, 5.dp.toPx(), Offset(px(x), py(points.y[i]))) }
        }
        if (onDrag != null) for (x in listOf(X0, X1)) {
            val at = Offset(px(x), py(line.at(x)).coerceIn(top, bottom))
            drawCircle(Ink.brand, 9.dp.toPx(), at)
            drawCircle(androidx.compose.ui.graphics.Color.White, 4.dp.toPx(), at)
        }
    }
}
