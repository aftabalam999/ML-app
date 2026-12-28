package org.navgurukul.mllab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import kotlin.math.sqrt

// More pictures to play with, for the lessons on trees, SVM, gradient descent and neural networks. Worked out in PlayModels.kt.

@Composable
private fun Note(text: String) = Text(text, color = Ink.soft, style = MaterialTheme.typography.bodyMedium)

/** Allow more questions and watch the tree cut the picture into smaller rooms. */
@Composable
fun TreePlayView(f: Figure.TreePlay) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
    val measurer = rememberTextMeasurer()
    var depth by rememberSaveable { mutableIntStateOf(1) }
    val tree = remember(f, depth) { f.points.growTree(f.group, depth) }
    val right = f.points.x.indices.count { tree.answer(f.points.x[it], f.points.y[it]) == f.group[it] }
    val words = "${tree.questions} sawaal, $right / ${f.group.size} sahi"
    val (x0, x1) = range(f.points.x)
    val (y0, y1) = range(f.points.y)
    Canvas(Modifier.fillMaxWidth().height(230.dp).semantics { contentDescription = "Graph, gehrai $depth. $words" }) {
        axes(measurer, f.xLabel, f.yLabel, x0, x1, y0, y1) { px, py ->
            fun room(node: TreeNode, left: Double, right: Double, bottom: Double, top: Double) {
                val low = node.low
                val high = node.high
                if (low == null || high == null) {
                    drawRect(group(node.answer).copy(alpha = 0.16f), Offset(px(left), py(top)), Size(px(right) - px(left), py(bottom) - py(top)))
                } else if (node.feature == 0) {
                    room(low, left, node.at, bottom, top); room(high, node.at, right, bottom, top)
                    drawLine(Ink.text, Offset(px(node.at), py(bottom)), Offset(px(node.at), py(top)), 2.dp.toPx())
                } else {
                    room(low, left, right, bottom, node.at); room(high, left, right, node.at, top)
                    drawLine(Ink.text, Offset(px(left), py(node.at)), Offset(px(right), py(node.at)), 2.dp.toPx())
                }
            }
            room(tree, x0, x1, y0, y1)
            f.points.x.forEachIndexed { i, x -> dot(if (f.group[i] == 1) 1 else 0, Offset(px(x), py(f.points.y[i])), 5.dp.toPx()) }
        }
    }
    Text(words, style = MaterialTheme.typography.titleMedium)
    Note("Neela: ${f.names[0]}, narangi: ${f.names[1]}. Har kaali line ek sawaal hai. Ek-do dots ke liye bana chhota kamra ratna ho sakta hai: yeh sab train data hai.")
    Knob("max_depth = $depth", "Ped ki gehrai", depth, 1..4) { depth = it }
}

/** Tilt the road between two groups until it is as wide as it can be. */
@Composable
fun RoadPlay(f: Figure.Road) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
    val measurer = rememberTextMeasurer()
    var choice by rememberSaveable { mutableIntStateOf(0) }
    val slope = f.slopes[choice.coerceIn(f.slopes.indices)]
    val (line, height) = f.points.road(f.group, slope)
    fun width(s: Double) = f.points.road(f.group, s).second / sqrt(1 + s * s)
    val best = remember(f) { f.slopes.maxOf(::width) }
    val done = width(slope) >= best - 1e-9
    val words = if (height <= 0) "Is jhukaav par sadak nahi banti: koi phal raste mein aa jaata hai." else if (done) "Sadak ki chaudai ${short(width(slope))}. Isse chaudi nahi banegi: yahi SVM chunta hai!" else "Sadak ki chaudai ${short(width(slope))}. Aur chaudi ban sakti hai?"
    val (x0, x1) = range(f.points.x)
    val (y0, y1) = range(f.points.y)
    Canvas(Modifier.fillMaxWidth().height(230.dp).semantics { contentDescription = "Graph. $words" }) {
        axes(measurer, f.xLabel, f.yLabel, x0, x1, y0, y1) { px, py ->
            clipRect(px(x0), py(y1), px(x1), py(y0)) {
                val half = height / 2
                if (height > 0) {
                    drawPath(Path().apply {
                        moveTo(px(x0), py(line.at(x0) + half)); lineTo(px(x1), py(line.at(x1) + half))
                        lineTo(px(x1), py(line.at(x1) - half)); lineTo(px(x0), py(line.at(x0) - half)); close()
                    }, if (done) Ink.goodSoft else Ink.brandSoft)
                }
                drawLine(if (height <= 0) Ink.miss else if (done) Ink.good else Ink.brandDeep, Offset(px(x0), py(line.at(x0))), Offset(px(x1), py(line.at(x1))), 3.dp.toPx())
            }
            f.points.x.forEachIndexed { i, x ->
                val at = Offset(px(x), py(f.points.y[i]))
                dot(f.group[i], at, 5.5.dp.toPx())
                // Those on the edge hold the road: the support vectors.
                if (height > 0 && kotlin.math.abs(kotlin.math.abs(f.points.y[i] - line.at(x)) - height / 2) < 1e-9) drawCircle(Ink.text, 9.dp.toPx(), at, style = Stroke(2.dp.toPx()))
            }
        }
    }
    Text(words, color = if (height <= 0) Ink.miss else if (done) Ink.good else Ink.text, style = MaterialTheme.typography.titleMedium)
    Note("Neela: ${f.names[0]}, narangi: ${f.names[1]}. Gol ghere wale phal sadak ko rok rahe hain.")
    Knob("Sadak ka jhukaav = ${short(slope)}", "Sadak ka jhukaav", choice, f.slopes.indices) { choice = it }
}

/** Pick a learning rate and go down the valley of the error, one step per press. */
@Composable
fun ValleyPlay(f: Figure.Valley) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
    val measurer = rememberTextMeasurer()
    var choice by rememberSaveable { mutableIntStateOf(0) }
    var steps by rememberSaveable { mutableIntStateOf(0) }
    val rate = f.rates[choice.coerceIn(f.rates.indices)]
    val best = f.points.bestLine()
    val way = f.points.slopeSteps(rate, steps)
    fun error(w: Double) = f.points.mse(Line(w, best.intercept))
    val now = error(way.last())
    val start = error(1.0)
    val bottom = error(best.slope)
    val lost = now > start * 1.5
    val there = now < bottom + (start - bottom) * 0.001
    val words = when {
        steps == 0 -> "Kadam 0: error ${errorText(now)}"
        lost -> "Kadam $steps: error ${errorText(now)}. Kadam itna bada ki ghaati ke paar kood gaye!"
        there -> "Kadam $steps: error ${errorText(now)}. Ghaati mein pahunch gaye!"
        else -> "Kadam $steps: error ${errorText(now)}"
    }
    val x0 = 0.0
    val x1 = best.slope * 2
    val y1 = error(x0) * 1.1
    Canvas(Modifier.fillMaxWidth().height(230.dp).semantics { contentDescription = "Graph. $words" }) {
        axes(measurer, "slope", "error", x0, x1, 0.0, y1) { px, py ->
            clipRect(px(x0), py(y1), px(x1), py(0.0)) {
                val curve = Path()
                for (i in 0..80) { val w = x0 + (x1 - x0) * i / 80; if (i == 0) curve.moveTo(px(w), py(error(w))) else curve.lineTo(px(w), py(error(w))) }
                drawPath(curve, Ink.brand, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                way.zipWithNext { a, b -> drawLine(Ink.accent, Offset(px(a), py(error(a))), Offset(px(b), py(error(b))), 1.5.dp.toPx()) }
                way.forEachIndexed { i, w -> drawCircle(if (i == way.lastIndex) Ink.accent else Ink.accent.copy(alpha = 0.45f), (if (i == way.lastIndex) 7 else 4).dp.toPx(), Offset(px(w), py(error(w)))) }
            }
        }
    }
    Text(words, color = if (lost) Ink.miss else if (there) Ink.good else Ink.text, style = MaterialTheme.typography.titleMedium)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        Button({ steps++ }, enabled = !lost && steps < 200) { Text("Ek kadam") }
        TextButton({ steps = 0 }) { Text("Shuru se") }
    }
    Knob("Learning rate = $rate", "Learning rate", choice, f.rates.indices) { if (it != choice) { choice = it; steps = 0 } }
}

/** Turn the two weights and the bias of one neuron until it tells the groups apart. */
@Composable
fun NeuronPlay(f: Figure.Neuron) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
    val measurer = rememberTextMeasurer()
    var w1 by rememberSaveable { mutableIntStateOf(0) }
    var w2 by rememberSaveable { mutableIntStateOf(0) }
    var b by rememberSaveable { mutableIntStateOf(0) }
    fun send(x: Double, y: Double) = neuron(x, y, w1.toDouble(), w2.toDouble(), b.toDouble())
    val right = f.points.x.indices.count { (send(f.points.x[it], f.points.y[it]) > 0.5) == (f.group[it] == 1) }
    val all = f.group.size
    val words = "$right / $all sahi"
    val (x0, x1) = range(f.points.x)
    val (y0, y1) = range(f.points.y)
    Canvas(Modifier.fillMaxWidth().height(230.dp).semantics { contentDescription = "Graph. $words" }) {
        axes(measurer, f.xLabel, f.yLabel, x0, x1, y0, y1) { px, py ->
            val n = 24
            val wide = (px(x1) - px(x0)) / n
            val high = (py(y0) - py(y1)) / n
            for (i in 0 until n) for (j in 0 until n) {
                val p = send(x0 + (x1 - x0) * (i + 0.5) / n, y0 + (y1 - y0) * (j + 0.5) / n)
                drawRect((if (p > 0.5) group(1) else group(0)).copy(alpha = (kotlin.math.abs(p - 0.5) * 0.6).toFloat()), Offset(px(x0) + i * wide, py(y0) - (j + 1) * high), Size(wide + 0.5f, high + 0.5f))
            }
            f.points.x.forEachIndexed { i, x -> dot(f.group[i], Offset(px(x), py(f.points.y[i])), 5.5.dp.toPx()) }
        }
    }
    Text(if (right == all) "$words. Neuron ne seekh liya, tumhare haathon se!" else words, color = if (right == all) Ink.good else Ink.text, style = MaterialTheme.typography.titleMedium)
    Note("Neela: ${f.names[0]}, narangi: ${f.names[1]}. Rang jitna gehra, neuron utna pakka. Training mein computer yahi knobs khud ghumata hai.")
    Knob("w1 (${f.xLabel}) = $w1", "Weight 1", w1, -3..3) { w1 = it }
    Knob("w2 (${f.yLabel}) = $w2", "Weight 2", w2, -3..3) { w2 = it }
    Knob("b (apni pasand) = $b", "Bias", b, -6..6) { b = it }
}
