package org.navgurukul.mllab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

// Pictures the learner plays with. The sums are done here with the same rules as scikit-learn, so no Python is needed.

/** Tap to place a new dot, slide to change K, and see which neighbours vote. */
@Composable
fun KnnPlay(f: Figure.Knn) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
    val measurer = rememberTextMeasurer()
    var k by rememberSaveable { mutableIntStateOf(3) }
    var x by rememberSaveable { mutableDoubleStateOf(f.at.first) }
    var y by rememberSaveable { mutableDoubleStateOf(f.at.second) }
    val (x0, x1) = range(f.points.x)
    val (y0, y1) = range(f.points.y)
    val near = f.points.nearest(k, x to y)
    val ones = near.count { f.group[it] == 1 }
    val winner = if (ones * 2 > k) 1 else 0
    val words = "$k padosi: ${k - ones} ${f.names[0]}, $ones ${f.names[1]}. Faisla: ${f.names[winner]}"
    Canvas(
        Modifier.fillMaxWidth().height(230.dp).semantics { contentDescription = "Graph. $words" }.pointerInput(f) {
            detectTapGestures { tap ->
                // The same edges as axes() uses.
                val left = 38.dp.toPx()
                val right = size.width - 10.dp.toPx()
                val top = 20.dp.toPx()
                val bottom = size.height - 22.dp.toPx()
                x = (x0 + (tap.x - left) / (right - left) * (x1 - x0)).coerceIn(x0, x1)
                y = (y0 + (bottom - tap.y) / (bottom - top) * (y1 - y0)).coerceIn(y0, y1)
            }
        },
    ) {
        axes(measurer, f.xLabel, f.yLabel, x0, x1, y0, y1) { px, py ->
            val at = Offset(px(x), py(y))
            near.forEach { drawLine(group(f.group[it]).copy(alpha = 0.6f), at, Offset(px(f.points.x[it]), py(f.points.y[it])), 2.dp.toPx()) }
            f.points.x.forEachIndexed { i, dot ->
                val place = Offset(px(dot), py(f.points.y[i]))
                drawCircle(group(f.group[i]), 6.dp.toPx(), place)
                if (i in near) drawCircle(Ink.text, 9.dp.toPx(), place, style = Stroke(2.dp.toPx()))
            }
            drawCircle(Ink.card, 10.dp.toPx(), at)
            drawCircle(group(winner), 10.dp.toPx(), at, style = Stroke(3.dp.toPx()))
            val t = measurer.measure("?", TextStyle(fontSize = 13.sp, color = group(winner), fontWeight = FontWeight.Bold))
            drawText(t, topLeft = Offset(at.x - t.size.width / 2, at.y - t.size.height / 2))
        }
    }
    Text(words, style = MaterialTheme.typography.titleMedium)
    Knob("K = $k", "K, kitne padosi", k / 2, 0..4) { k = it * 2 + 1 } // odd only, so a vote never ties
}

/** Slide the degree and watch the train and test errors part ways. */
@Composable
fun DegreePlay(f: Figure.Degree) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
    val measurer = rememberTextMeasurer()
    var degree by rememberSaveable { mutableIntStateOf(1) }
    val fit = remember(f, degree) { f.train.bestFit(degree) }
    val train = f.train.mse(fit)
    val test = f.test.mse(fit)
    val (x0, x1) = range(f.train.x + f.test.x)
    val (y0, y1) = range(f.train.y + f.test.y)
    val words = "Train error ${errorText(train)}, test error ${errorText(test)}"
    Canvas(Modifier.fillMaxWidth().height(220.dp).semantics { contentDescription = "Graph, degree $degree. $words" }) {
        axes(measurer, "", "", x0, x1, y0, y1) { px, py ->
            val path = Path()
            for (i in 0..120) {
                val x = x0 + (x1 - x0) * i / 120
                // Far outside the picture a steep curve would only cost drawing time.
                val y = py(fit(x)).coerceIn(-size.height, size.height * 2)
                if (i == 0) path.moveTo(px(x), y) else path.lineTo(px(x), y)
            }
            drawPath(path, Ink.good, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            f.train.x.forEachIndexed { i, x -> drawCircle(Ink.brand, 5.5.dp.toPx(), Offset(px(x), py(f.train.y[i]))) }
            // Test dots are rings, so colour is not the only sign.
            f.test.x.forEachIndexed { i, x -> drawCircle(Ink.accent, 5.dp.toPx(), Offset(px(x), py(f.test.y[i])), style = Stroke(2.5.dp.toPx())) }
        }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        Tile("Train error", errorText(train), Ink.brandDeep, Ink.brandSoft, Modifier.weight(1f))
        Tile("Test error", errorText(test), Color(0xFFA34700), Ink.accentSoft, Modifier.weight(1f))
    }
    Knob("Degree = $degree", "Degree", degree, 1..9) { degree = it }
}

/** Slide the threshold and see who is caught, who is missed, and what that does to precision and recall. */
@Composable
fun ThresholdPlay(f: Figure.Threshold) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
    var percent by rememberSaveable { mutableIntStateOf(50) }
    val threshold = percent / 100.0
    val c = Counts.of(f.scores, f.actual, threshold)
    val words = "${c.caught} beemar pakde, ${c.missed} chhoot gaye, ${c.falseAlarm} ${if (c.falseAlarm == 1) "jhootha" else "jhoothe"} alarm"
    Canvas(Modifier.fillMaxWidth().height(110.dp).semantics { contentDescription = "Har dot ek insaan. $words" }) {
        val side = 12.dp.toPx()
        fun px(score: Double) = (side + score * (size.width - side * 2)).toFloat()
        val rows = listOf(1 to size.height * 0.28f, 0 to size.height * 0.74f)
        drawRect(Ink.missSoft, Offset(px(threshold), 0f), androidx.compose.ui.geometry.Size(size.width - px(threshold), size.height))
        rows.forEach { (_, y) -> drawLine(Ink.line, Offset(0f, y), Offset(size.width, y), 1.5.dp.toPx()) }
        f.scores.forEachIndexed { i, score ->
            val at = Offset(px(score), rows.first { it.first == f.actual[i] }.second)
            if (f.actual[i] == 1) drawCircle(Ink.miss, 8.dp.toPx(), at) else drawCircle(Ink.brand, 7.dp.toPx(), at, style = Stroke(3.dp.toPx()))
        }
        drawLine(Ink.text, Offset(px(threshold), 0f), Offset(px(threshold), size.height), 2.5.dp.toPx())
    }
    Text("Upar: jo sach mein beemar hain. Neeche: jo theek hain. Laal hissa: model 'beemar' bolega.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
    Text(words, style = MaterialTheme.typography.titleMedium)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        Tile("Precision", c.precision?.let(::short) ?: "-", Ink.brandDeep, Ink.brandSoft, Modifier.weight(1f))
        Tile("Recall", c.recall?.let(::short) ?: "-", Ink.brandDeep, Ink.brandSoft, Modifier.weight(1f))
    }
    Knob("Had (threshold) = ${short(threshold)}", "Threshold", percent / 10, 1..9) { percent = it * 10 }
}

/** One press moves K-Means one half-step: first everyone picks the nearest centre, then the centres move to the middle. */
@Composable
fun KMeansPlay(f: Figure.KMeans) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
    val measurer = rememberTextMeasurer()
    var k by rememberSaveable { mutableIntStateOf(3) }
    var presses by rememberSaveable { mutableIntStateOf(0) }
    val p = f.points
    // Everything follows from k and the number of presses, so a turn of the phone keeps it.
    val (centers, groups, done) = remember(f, k, presses) {
        var c = List(k) { i -> p.x[i] to p.y[i] } // the first dots, close together: a poor start shows the most
        var g: List<Int>? = null
        var stopped = false
        repeat(presses) { i ->
            if (i % 2 == 0) { val new = p.join(c); if (new == g) stopped = true; g = new } else c = p.move(c, g!!)
        }
        Triple(c, g, stopped)
    }
    val words = when {
        presses == 0 -> "Shuruaat: $k centre (X) kahin bhi rakhe hain."
        done -> "Ab koi group nahi badalta. Kaam khatam!"
        presses % 2 == 1 -> "Har dot apne sabse paas wale centre se juda."
        else -> "Har centre apne group ke beech mein gaya."
    }
    val (x0, x1) = range(p.x)
    val (y0, y1) = range(p.y)
    Canvas(Modifier.fillMaxWidth().height(230.dp).semantics { contentDescription = "Graph. $words" }) {
        axes(measurer, f.xLabel, f.yLabel, x0, x1, y0, y1) { px, py ->
            p.x.forEachIndexed { i, x ->
                val at = Offset(px(x), py(p.y[i]))
                val g = groups?.get(i)
                if (g != null) drawLine(group(g).copy(alpha = 0.35f), at, Offset(px(centers[g].first), py(centers[g].second)), 1.5.dp.toPx())
                if (g == null) drawCircle(Ink.soft, 5.5.dp.toPx(), at) else dot(g, at, 5.5.dp.toPx())
            }
            centers.forEachIndexed { i, (x, y) ->
                cross(Offset(px(x), py(y)), 8.dp.toPx(), Ink.text, 7.dp.toPx())
                cross(Offset(px(x), py(y)), 8.dp.toPx(), group(i), 3.5.dp.toPx())
            }
        }
    }
    Text(words, style = MaterialTheme.typography.titleMedium)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        androidx.compose.material3.Button({ presses++ }, enabled = !done) { Text("Agla kadam") }
        androidx.compose.material3.TextButton({ presses = 0 }) { Text("Shuru se") }
    }
    Knob("K = $k", "K, kitne groups", k, 2..5) { if (it != k) { k = it; presses = 0 } }
}

/** Slide the reach and watch crowds appear, grow and run into each other. */
@Composable
fun DbscanPlay(f: Figure.Dbscan) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
    val measurer = rememberTextMeasurer()
    var choice by rememberSaveable { mutableIntStateOf(f.reach.size / 2) }
    val reach = f.reach[choice.coerceIn(f.reach.indices)]
    val groups = remember(f, reach) { f.points.dbscan(reach, f.minSamples) }
    val count = groups.filter { it >= 0 }.distinct().size
    val alone = groups.count { it < 0 }
    val words = "$count group, $alone akele"
    val (x0, x1) = range(f.points.x)
    val (y0, y1) = range(f.points.y)
    Canvas(Modifier.fillMaxWidth().height(230.dp).semantics { contentDescription = "Graph. $words" }) {
        axes(measurer, "", "", x0, x1, y0, y1) { px, py ->
            f.points.x.forEachIndexed { i, x ->
                val at = Offset(px(x), py(f.points.y[i]))
                val g = groups[i].let { if (it < 0) -1 else it % 5 }
                val rx = (px(x + reach) - px(x))
                val ry = (py(0.0) - py(reach))
                drawOval(group(g).copy(alpha = 0.10f), Offset(at.x - rx, at.y - ry), androidx.compose.ui.geometry.Size(rx * 2, ry * 2))
            }
            f.points.x.forEachIndexed { i, x -> dot(groups[i].let { if (it < 0) -1 else it % 5 }, Offset(px(x), py(f.points.y[i])), 4.5.dp.toPx()) }
        }
    }
    Text(words, style = MaterialTheme.typography.titleMedium)
    Text("Halka gol ghera har dot ka haath hai. X wale kisi bheed mein nahi.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
    Knob("eps (haath ki lambai) = ${short(reach)}", "eps", choice, f.reach.indices) { choice = it }
}

/** Slide the cut and see into how many groups the tree falls. */
@Composable
fun DendrogramPlay(f: Figure.Dendrogram) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
    val measurer = rememberTextMeasurer()
    var step by rememberSaveable { mutableIntStateOf(5) }
    val top = f.joins.maxOf { it.third } * 1.1
    val cut = top * step / 10
    val groups = remember(f, cut) { f.cut(cut) }
    // Leaves in the order that keeps branches from crossing.
    val order = remember(f) {
        val parts = f.leaves.indices.map { listOf(it) }.toMutableList<List<Int>>()
        f.joins.forEach { (a, b, _) -> parts += parts[a] + parts[b] }
        parts.last()
    }
    val words = groups.withIndex().groupBy({ it.value }, { f.leaves[it.index] }).values.joinToString("   ") { it.joinToString("") }
    Canvas(Modifier.fillMaxWidth().height(230.dp).semantics { contentDescription = "Ped. ${groups.distinct().size} group: $words" }) {
        val bottom = size.height - 24.dp.toPx()
        val slot = size.width / f.leaves.size
        fun py(h: Double) = (bottom - h / top * (bottom - 6.dp.toPx())).toFloat()
        val xs = FloatArray(f.leaves.size + f.joins.size)
        val hs = DoubleArray(xs.size)
        order.forEachIndexed { place, leaf -> xs[leaf] = slot * (place + 0.5f) }
        val first = IntArray(xs.size) { it }
        f.joins.forEachIndexed { i, (a, b, h) ->
            val me = f.leaves.size + i
            xs[me] = (xs[a] + xs[b]) / 2
            hs[me] = h
            first[me] = first[a]
            val color = if (h <= cut) group(groups[first[a]] % 5) else Ink.edge
            val w = 3.dp.toPx()
            for (part in listOf(a, b)) drawLine(color, Offset(xs[part], py(hs[part])), Offset(xs[part], py(h)), w, StrokeCap.Round)
            drawLine(color, Offset(xs[a], py(h)), Offset(xs[b], py(h)), w, StrokeCap.Round)
        }
        f.leaves.forEachIndexed { i, name ->
            val t = measurer.measure(name, small.copy(color = if (groups.count { it == groups[i] } == 1) Ink.soft else group(groups[i] % 5), fontWeight = FontWeight.Bold, fontSize = 14.sp))
            drawText(t, topLeft = Offset(xs[i] - t.size.width / 2, bottom + 3.dp.toPx()))
        }
        drawLine(Ink.miss, Offset(0f, py(cut)), Offset(size.width, py(cut)), 2.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx())))
    }
    Text("${groups.distinct().size} group:  $words", style = MaterialTheme.typography.titleMedium)
    Knob("Laal line (kaatne ki oonchai) = ${short(cut)}", "Kaatne ki oonchai", step, 0..10) { step = it }
}

/** Turn the line and look for the angle at which the shadows of the dots spread the most. */
@Composable
fun PcaPlay(f: Figure.Pca) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
    val measurer = rememberTextMeasurer()
    var turn by rememberSaveable { mutableIntStateOf(0) }
    val degrees = turn * 15.0
    val kept = f.points.kept(degrees)
    val best = remember(f) { (0..12).maxOf { f.points.kept(it * 15.0) } }
    val percent = (kept * 100).roundToInt()
    val words = "Bachi jaankari: $percent%"
    val p = f.points
    val mx = p.x.average()
    val my = p.y.average()
    // One scale for both directions: a right angle must look like one.
    val half = maxOf(p.x.max() - p.x.min(), p.y.max() - p.y.min()) * 0.62
    Canvas(Modifier.fillMaxWidth().height(280.dp).semantics { contentDescription = "Graph. $words" }) {
        val scale = (minOf(size.width, size.height) / 2 / half).toFloat()
        fun at(x: Double, y: Double) = Offset(size.width / 2 + ((x - mx) * scale).toFloat(), size.height / 2 - ((y - my) * scale).toFloat())
        val a = Math.toRadians(degrees)
        val c = Math.cos(a)
        val s = Math.sin(a)
        drawLine(Ink.good, at(mx - c * half, my - s * half), at(mx + c * half, my + s * half), 3.dp.toPx(), StrokeCap.Round)
        p.x.forEachIndexed { i, x ->
            val along = (x - mx) * c + (p.y[i] - my) * s
            val shadow = at(mx + along * c, my + along * s)
            drawLine(Ink.miss.copy(alpha = 0.5f), at(x, p.y[i]), shadow, 1.5.dp.toPx())
            drawCircle(Ink.brand, 5.5.dp.toPx(), at(x, p.y[i]))
            drawCircle(Ink.accent, 4.dp.toPx(), shadow)
        }
        drawText(measurer, f.yLabel, Offset(0f, 0f), small)
        measurer.measure(f.xLabel, small).let { drawText(it, topLeft = Offset(size.width - it.size.width, size.height - it.size.height)) }
    }
    Text(words, color = if (kept >= best - 1e-9) Ink.good else Ink.text, style = MaterialTheme.typography.titleMedium)
    Text(if (kept >= best - 1e-9) "Yeh sabse achha kona hai: parchhaiyan sabse zyada phaili hain." else "Neele dots asli hain, narangi unki parchhai. Line ghumao jab tak parchhaiyan sabse zyada na phailein.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
    Knob("Kona = ${turn * 15} degree", "Line ka kona", turn, 0..11) { turn = it }
}

@Composable
internal fun Tile(label: String, value: String, color: Color, background: Color, modifier: Modifier) =
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(background).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(label, color = color, style = MaterialTheme.typography.bodyMedium)
        Text(value, color = color, style = MaterialTheme.typography.titleLarge)
    }

/** A slider that stops at whole numbers. */
@Composable
internal fun Knob(text: String, name: String, value: Int, all: IntRange, onChange: (Int) -> Unit) = Column {
    Text(text, style = MaterialTheme.typography.labelLarge)
    Slider(value.toFloat(), { onChange(it.roundToInt()) }, Modifier.semantics { contentDescription = name; stateDescription = text }, valueRange = all.first.toFloat()..all.last.toFloat(), steps = all.last - all.first - 1)
}
