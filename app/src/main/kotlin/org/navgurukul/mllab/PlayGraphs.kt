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

@Composable
private fun Tile(label: String, value: String, color: Color, background: Color, modifier: Modifier) =
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(background).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(label, color = color, style = MaterialTheme.typography.bodyMedium)
        Text(value, color = color, style = MaterialTheme.typography.titleLarge)
    }

/** A slider that stops at whole numbers. */
@Composable
private fun Knob(text: String, name: String, value: Int, all: IntRange, onChange: (Int) -> Unit) = Column {
    Text(text, style = MaterialTheme.typography.labelLarge)
    Slider(value.toFloat(), { onChange(it.roundToInt()) }, Modifier.semantics { contentDescription = name; stateDescription = text }, valueRange = all.first.toFloat()..all.last.toFloat(), steps = all.last - all.first - 1)
}
