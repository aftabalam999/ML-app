package org.navgurukul.mllab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.exp

internal val small = TextStyle(fontSize = 11.sp, color = Ink.soft)

/** A number for a picture: no decimals when it has none, at most two otherwise, always 0-9. */
fun short(value: Double): String = when {
    value == Math.rint(value) && kotlin.math.abs(value) < 1e9 -> value.toLong().toString()
    kotlin.math.abs(value) >= 100 -> String.format(Locale.US, "%.0f", value)
    else -> String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
}

@Composable
fun FigureView(figure: Figure, description: String) {
    val modifier = Modifier.fillMaxWidth().semantics { contentDescription = description.ifEmpty { "Picture" } }
    when (figure) {
        is Figure.Scatter -> ScatterView(figure, modifier)
        is Figure.Bars -> BarsView(figure, modifier)
        is Figure.Flow -> FlowView(figure)
        is Figure.Split -> SplitView(figure)
        is Figure.Table -> TableView(figure)
        is Figure.Tree -> Box(Modifier.fillMaxWidth()) { NodeView(figure.root) }
        Figure.Sigmoid -> SigmoidView(modifier)
        is Figure.Story -> StoryView(figure)
        is Figure.Compare -> CompareView(figure)
        is Figure.Formula -> FormulaView(figure)
        is Figure.Boxes -> BoxesView(figure)
        is Figure.CodeNotes -> CodeNotesView(figure)
        is Figure.Lines -> LinesView(figure, modifier)
        is Figure.Network -> NetworkView(figure, modifier)
        is Figure.Crowd -> CrowdView(figure)
        is Figure.Trick -> TrickView(figure)
        is Figure.Knn -> KnnPlay(figure)
        is Figure.Degree -> DegreePlay(figure)
        is Figure.Threshold -> ThresholdPlay(figure)
        is Figure.KMeans -> KMeansPlay(figure)
        is Figure.Dbscan -> DbscanPlay(figure)
        is Figure.Dendrogram -> DendrogramPlay(figure)
        is Figure.Pca -> PcaPlay(figure)
        is Figure.TreePlay -> TreePlayView(figure)
        is Figure.Road -> RoadPlay(figure)
        is Figure.Valley -> ValleyPlay(figure)
        is Figure.Neuron -> NeuronPlay(figure)
        is Figure.Grid -> GridView(figure, Modifier.fillMaxWidth()) // describes itself, tile by tile
        is Figure.GridPlay -> GridPlayView(figure)
        is Figure.Bandit -> BanditPlay(figure)
        is Figure.Discount -> DiscountPlay(figure)
        is Figure.Pixels -> PixelsView(figure, modifier)
        is Figure.Heat -> HeatView(figure)
    }
}

internal fun group(i: Int) = when (i) { 0 -> Ink.brand; 1 -> Ink.accent; 2 -> Ink.good; 3 -> Ink.violet; 4 -> Ink.pink; else -> Ink.soft }

/** A dot of a group. Later groups have their own shape too, so colour is not the only sign; one in no group is a cross. */
internal fun DrawScope.dot(i: Int, at: Offset, r: Float) {
    val color = group(i)
    when (i) {
        2 -> drawRect(color, Offset(at.x - r * 0.9f, at.y - r * 0.9f), Size(r * 1.8f, r * 1.8f))
        3 -> drawPath(Path().apply { moveTo(at.x, at.y - r * 1.3f); lineTo(at.x + r * 1.3f, at.y); lineTo(at.x, at.y + r * 1.3f); lineTo(at.x - r * 1.3f, at.y); close() }, color)
        4 -> drawCircle(color, r * 0.8f, at, style = Stroke(r * 0.6f))
        -1 -> cross(at, r * 0.8f, color, r * 0.5f)
        else -> drawCircle(color, r, at)
    }
}

internal fun DrawScope.cross(at: Offset, r: Float, color: Color, width: Float) {
    drawLine(color, Offset(at.x - r, at.y - r), Offset(at.x + r, at.y + r), width, StrokeCap.Round)
    drawLine(color, Offset(at.x - r, at.y + r), Offset(at.x + r, at.y - r), width, StrokeCap.Round)
}

/** A number at the end of an axis, where there is little room: 12k, 2.5L, 3Cr. */
internal fun axisNumber(v: Double): String = kotlin.math.abs(v).let { a ->
    when {
        a >= 1e7 -> short(Math.round(v / 1e5) / 100.0) + "Cr"
        a >= 1e5 -> short(Math.round(v / 1e3) / 100.0) + "L"
        a >= 1e4 -> short(Math.round(v / 1e2) / 10.0) + "k"
        else -> short(v)
    }
}

/** Draws the frame and labels of a graph and returns nothing; [body] draws inside the plot area. */
internal fun DrawScope.axes(measurer: TextMeasurer, xLabel: String, yLabel: String, x0: Double, x1: Double, y0: Double, y1: Double, body: DrawScope.(px: (Double) -> Float, py: (Double) -> Float) -> Unit) {
    val ys = listOf(y0, y1).map { it to measurer.measure(axisNumber(it), small) }
    val xs = listOf(x0, x1).map { it to measurer.measure(axisNumber(it), small) }
    // KnnPlay counts on 38 dp, which is enough for all but long numbers.
    val left = maxOf(38.dp.toPx(), ys.maxOf { it.second.size.width } + 8.dp.toPx())
    val top = 20.dp.toPx()
    val right = size.width - 10.dp.toPx()
    val name = measurer.measure(xLabel, small, TextOverflow.Ellipsis, maxLines = 1, constraints = Constraints(maxWidth = (right - left).toInt().coerceAtLeast(1)))
    // A long name does not fit between the two numbers and gets a line of its own.
    val ownLine = xLabel.isNotEmpty() && name.size.width / 2 + xs.maxOf { it.second.size.width } + 6.dp.toPx() > (right - left) / 2
    val bottom = size.height - 22.dp.toPx() - (if (ownLine) name.size.height else 0)
    val px = { x: Double -> (left + (x - x0) / (x1 - x0) * (right - left)).toFloat() }
    val py = { y: Double -> (bottom - (y - y0) / (y1 - y0) * (bottom - top)).toFloat() }
    drawLine(Ink.line, Offset(left, bottom), Offset(right, bottom), 1.5.dp.toPx())
    drawLine(Ink.line, Offset(left, top), Offset(left, bottom), 1.5.dp.toPx())
    for ((y, t) in ys) {
        drawText(t, topLeft = Offset(left - t.size.width - 5.dp.toPx(), py(y) - t.size.height / 2))
    }
    for ((x, t) in xs) {
        drawText(t, topLeft = Offset((px(x) - t.size.width / 2).coerceIn(left, right - t.size.width), bottom + 4.dp.toPx()))
    }
    if (yLabel.isNotEmpty()) drawText(measurer, yLabel, Offset(left, 0f), small)
    if (xLabel.isNotEmpty()) drawText(name, topLeft = Offset((left + right - name.size.width) / 2, bottom + 4.dp.toPx() + (if (ownLine) name.size.height else 0)))
    clipRect(left, top - 8.dp.toPx(), right + 8.dp.toPx(), bottom) { body(px, py) }
}

private operator fun <T> List<T>.component6() = this[5]

/** A tidy range a little wider than the values. */
internal fun range(values: List<Double>): Pair<Double, Double> {
    val low = values.min()
    val high = values.max()
    val pad = ((high - low).takeIf { it > 0 } ?: 1.0) * 0.1
    // Whole numbers at the ends, unless the values lie so close together that this would squash them.
    return if (high - low < 5) low - pad to high + pad else Math.floor(low - pad) to Math.ceil(high + pad)
}

@Composable
private fun ScatterView(f: Figure.Scatter, modifier: Modifier) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
    val measurer = rememberTextMeasurer()
    val p = f.points
    val (x0, x1) = range(p.x + listOfNotNull(f.mark?.first))
    val (y0, y1) = range(p.y + listOfNotNull(f.mark?.second))
    val fit: ((Double) -> Double)? = if (f.line != null) { x -> f.line.at(x) } else when (f.fit) {
        "line" -> p.bestLine().let { line -> { x: Double -> line.at(x) } }
        "curve" -> p.bestFit(2)
        else -> null
    }
    Canvas(modifier.height(200.dp)) {
        axes(measurer, f.xLabel, f.yLabel, x0, x1, y0, y1) { px, py ->
            if (fit != null && f.band > 0) drawPath(
                Path().apply {
                    moveTo(px(x0), py(fit(x0) + f.band)); lineTo(px(x1), py(fit(x1) + f.band))
                    lineTo(px(x1), py(fit(x1) - f.band)); lineTo(px(x0), py(fit(x0) - f.band)); close()
                }, Ink.goodSoft,
            )
            f.cutX?.let { cut ->
                drawRect(Ink.brandSoft, Offset(px(x0), 0f), Size(px(cut) - px(x0), size.height))
                drawRect(Ink.accentSoft, Offset(px(cut), 0f), Size(size.width - px(cut), size.height))
                drawLine(Ink.good, Offset(px(cut), 0f), Offset(px(cut), size.height), 3.dp.toPx())
            }
            if (fit != null && f.misses.isNotEmpty()) p.x.forEachIndexed { i, x ->
                val dot = Offset(px(x), py(p.y[i]))
                val end = Offset(px(x), py(fit(x)))
                val side = kotlin.math.abs(end.y - dot.y)
                if (f.misses == "square") {
                    // Drawn to the side with room, so none is cut off.
                    val left = if (px(x) + side > size.width - 10.dp.toPx()) px(x) - side else px(x)
                    drawRect(Ink.miss.copy(alpha = 0.18f), Offset(left, minOf(dot.y, end.y)), Size(side, side))
                    drawRect(Ink.miss, Offset(left, minOf(dot.y, end.y)), Size(side, side), style = Stroke(1.dp.toPx()))
                } else drawLine(Ink.miss, dot, end, 2.5.dp.toPx())
            }
            if (fit != null) {
                val path = Path()
                for (i in 0..48) {
                    val x = x0 + (x1 - x0) * i / 48
                    if (i == 0) path.moveTo(px(x), py(fit(x))) else path.lineTo(px(x), py(fit(x)))
                }
                drawPath(path, Ink.good, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            }
            f.ovals.forEachIndexed { i, (cx, cy, ax, ay, bx, by) ->
                val path = Path()
                for (k in 0..48) {
                    val a = 2 * Math.PI * k / 48
                    val x = px(cx + ax * Math.cos(a) + bx * Math.sin(a))
                    val y = py(cy + ay * Math.cos(a) + by * Math.sin(a))
                    if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, group(i).copy(alpha = 0.12f))
                drawPath(path, group(i), style = Stroke(2.dp.toPx()))
            }
            p.x.forEachIndexed { i, x -> dot(f.group.getOrElse(i) { 0 }, Offset(px(x), py(p.y[i])), (if (p.x.size > 80) 4.dp else 5.5.dp).toPx()) }
            f.arrows.forEach { (xa, ya, xb, yb) ->
                val from = Offset(px(xa), py(ya))
                val to = Offset(px(xb), py(yb))
                val along = (to - from).let { it / it.getDistance().coerceAtLeast(1f) }
                val side = Offset(-along.y, along.x)
                val head = 9.dp.toPx()
                drawLine(Ink.miss, from, to - along * (head * 0.7f), 3.dp.toPx())
                drawPath(Path().apply { moveTo(to.x, to.y); (to - along * head + side * (head * 0.6f)).let { lineTo(it.x, it.y) }; (to - along * head - side * (head * 0.6f)).let { lineTo(it.x, it.y) }; close() }, Ink.miss)
            }
            f.centers.forEach { (x, y) -> cross(Offset(px(x), py(y)), 7.dp.toPx(), Ink.card, 7.dp.toPx()); cross(Offset(px(x), py(y)), 7.dp.toPx(), Ink.text, 3.5.dp.toPx()) }
            f.mark?.let { (x, y) ->
                // How to read an answer off the line: up from x, then across to y.
                if (fit != null) {
                    val dashes = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
                    drawLine(Ink.miss, Offset(px(x), py(y0)), Offset(px(x), py(y)), 1.5.dp.toPx(), pathEffect = dashes)
                    drawLine(Ink.miss, Offset(px(x0), py(y)), Offset(px(x), py(y)), 1.5.dp.toPx(), pathEffect = dashes)
                }
                drawCircle(Ink.miss, 9.dp.toPx(), Offset(px(x), py(y)), style = Stroke(2.5.dp.toPx()))
                val t = measurer.measure("?", TextStyle(fontSize = 12.sp, color = Ink.miss, fontWeight = FontWeight.Bold))
                drawText(t, topLeft = Offset(px(x) - t.size.width / 2, py(y) - t.size.height / 2))
            }
        }
    }
    if (f.names.isNotEmpty()) Legend(f.names.mapIndexed { i, name -> group(i) to name })
}

@Composable
internal fun BarsView(f: Figure.Bars, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    val top = maxOf(f.values.max(), 0.0).takeIf { it > 0 } ?: 1.0
    Canvas(modifier.height(170.dp)) {
        val base = size.height - 24.dp.toPx()
        val head = 20.dp.toPx()
        val slot = size.width / f.values.size
        val width = minOf(slot * 0.6f, 56.dp.toPx())
        drawLine(Ink.line, Offset(0f, base), Offset(size.width, base), 1.5.dp.toPx())
        f.values.forEachIndexed { i, value ->
            val height = (maxOf(value, 0.0) / top * (base - head)).toFloat().coerceAtLeast(2.dp.toPx())
            val x = slot * i + (slot - width) / 2
            drawRoundRect(if (i == f.highlight) Ink.good else Ink.brand, Offset(x, base - height), androidx.compose.ui.geometry.Size(width, height), androidx.compose.ui.geometry.CornerRadius(6.dp.toPx()))
            val number = measurer.measure(short(value), small.copy(color = Ink.text, fontWeight = FontWeight.Bold))
            drawText(number, topLeft = Offset(x + (width - number.size.width) / 2, base - height - number.size.height - 2.dp.toPx()))
            val label = measurer.measure(f.labels[i], small, maxLines = 1)
            drawText(label, topLeft = Offset((slot * i + (slot - label.size.width) / 2).coerceAtLeast(0f), base + 5.dp.toPx()))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowView(f: Figure.Flow) =
    FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Arrangement.spacedBy(8.dp)) {
        f.steps.forEachIndexed { i, step ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val last = i == f.steps.lastIndex
                Text(
                    step, Modifier.clip(RoundedCornerShape(12.dp)).background(if (last) Ink.goodSoft else Ink.brandSoft).padding(horizontal = 12.dp, vertical = 8.dp),
                    color = if (last) Ink.good else Ink.brandDeep, style = MaterialTheme.typography.labelLarge,
                )
                if (!last) Chevron(Ink.soft)
            }
        }
    }

@Composable
private fun SplitView(f: Figure.Split) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
    f.rows.forEach { row ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (row.label.isNotEmpty()) Text(row.label, Modifier.padding(end = 2.dp), color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
            Row(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)), Arrangement.spacedBy(2.dp)) {
                row.parts.forEach { part ->
                    val (back, front) = when (part.kind) {
                        "train" -> Ink.brand to Color.White
                        "test" -> Ink.accent to Color.White
                        else -> Ink.line to Ink.soft
                    }
                    Text(part.text, Modifier.weight(part.size.toFloat().coerceAtLeast(0.1f)).background(back).heightIn(min = 34.dp).padding(vertical = 7.dp, horizontal = 2.dp), color = front, textAlign = TextAlign.Center, maxLines = 1, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun TableView(f: Figure.Table) {
    val shape = RoundedCornerShape(12.dp)
    val all = listOf(f.headers) + f.rows
    // Room by the longest word, so no word breaks in the middle on a small phone, and a little more for long cells.
    val weights = f.headers.indices.map { c ->
        val cells = all.map { it.getOrElse(c) { "" } }
        cells.maxOf { cell -> cell.split(' ').maxOf { it.length } }.coerceAtLeast(3) + cells.maxOf { it.length }.coerceAtMost(24) * 0.25f
    }
    val fontSize = if (f.headers.size > 5) 12.sp else 14.sp
    Column(Modifier.fillMaxWidth().clip(shape).border(1.dp, Ink.line, shape)) {
        all.forEachIndexed { r, cells ->
            Row(
                // The marked column is painted on the row, so it is as tall as the tallest cell.
                Modifier.fillMaxWidth().background(if (r == 0) Ink.brandSoft else Ink.card).drawBehind {
                    if (f.mark in weights.indices) {
                        val unit = size.width / weights.sum()
                        drawRect(Ink.accentSoft, Offset(weights.take(f.mark).sum() * unit, 0f), Size(weights[f.mark] * unit, size.height))
                    }
                },
            ) {
                cells.forEachIndexed { c, cell ->
                    Text(
                        cell, Modifier.weight(weights.getOrElse(c) { 1f }).padding(vertical = 8.dp, horizontal = 3.dp),
                        textAlign = TextAlign.Center, color = if (r == 0) Ink.brandDeep else Ink.text,
                        style = if (r == 0) MaterialTheme.typography.labelLarge.copy(fontSize = fontSize, letterSpacing = 0.sp) else MaterialTheme.typography.bodyMedium.copy(fontSize = fontSize),
                    )
                }
            }
        }
    }
}

@Composable
private fun NodeView(node: Figure.Tree.Node) {
    val leaf = node.yes == null && node.no == null
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
        Text(
            node.text, Modifier.clip(RoundedCornerShape(12.dp)).background(if (leaf) Ink.goodSoft else Ink.brandSoft).padding(horizontal = 12.dp, vertical = 8.dp),
            color = if (leaf) Ink.good else Ink.brandDeep, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
        )
        if (!leaf) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
            listOf("Haan" to node.yes, "Nahi" to node.no).forEach { (label, child) ->
                Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
                    Text(label, color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
                    if (child != null) NodeView(child)
                }
            }
        }
    }
}

@Composable
private fun SigmoidView(modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier.height(180.dp)) {
        axes(measurer, "score", "probability", -6.0, 6.0, 0.0, 1.0) { px, py ->
            drawLine(Ink.accent, Offset(px(-6.0), py(0.5)), Offset(px(6.0), py(0.5)), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())))
            drawText(measurer, "0.5", Offset(px(-5.8), py(0.5) - 16.dp.toPx()), small.copy(color = Ink.accent))
            val path = Path()
            for (i in 0..60) {
                val x = -6.0 + 12.0 * i / 60
                val y = 1 / (1 + exp(-x))
                if (i == 0) path.moveTo(px(x), py(y)) else path.lineTo(px(x), py(y))
            }
            drawPath(path, Ink.brand, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

/** A lesson card: a title, a few lines, a picture with its caption, and points to remember. */
@Composable
fun CardView(card: Card, tint: Color) = Panel(color = if (card.figure is Figure.Trick) Ink.violetSoft else tint, raised = false) {
    if (card.figure is Figure.Trick) Label("Yaad rakhne ki trick", Ink.violet)
    if (card.title.isNotEmpty()) Text(card.title, style = MaterialTheme.typography.titleLarge)
    if (card.text.isNotEmpty()) Text(card.text, style = MaterialTheme.typography.bodyLarge)
    // Pictures sit on white, so their colours read the same on every card.
    card.figure?.let { Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Ink.card).padding(12.dp)) { FigureView(it, card.caption) } }
    if (card.caption.isNotEmpty()) Text(card.caption, color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
    card.points.forEach { point ->
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ink.card).padding(12.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Tick(Ink.good, Modifier.size(20.dp))
            Text(point, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        }
    }
}
