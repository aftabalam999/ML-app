package org.navgurukul.mllab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Lesson words shown as pictures. Text here is real text, so screen readers read it; the icons only decorate it.

/** Strong and pale colour of the i-th thing in a picture. */
private fun pair(i: Int) = listOf(
    Ink.brandDeep to Ink.brandSoft, Color(0xFFA34700) to Ink.accentSoft, Ink.good to Ink.goodSoft, Ink.violet to Ink.violetSoft, Color(0xFFB01E5B) to Color(0xFFFFE4EF),
).let { it[i % it.size] }

/** A size in sp at which the longest word of a narrow title stays in one piece. */
private fun fitting(text: String, size: Int) = text.split(' ').maxOf { it.length }.let { if (it > 12) size * 0.72f else if (it > 9) size * 0.84f else size.toFloat() }.sp

/** Two panels side by side leave too little room once the phone's text is large. */
@Composable
private fun columns() = if (LocalDensity.current.fontScale > 1.3f) 1 else 2

@Composable
private fun Picture(name: String, color: Color, size: Dp) = PICTURES[name]?.let { Icon(it, null, Modifier.size(size), tint = color) } ?: Unit

@Composable
fun StoryView(f: Figure.Story) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
    val across = columns()
    f.panels.withIndex().chunked(across).forEach { row ->
        Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(10.dp)) {
            // A last panel on its own takes the whole row.
            row.forEach { (i, panel) -> StoryPanel(panel, i, f.numbered, Modifier.weight(1f).fillMaxHeight()) }
        }
    }
}

@Composable
private fun StoryPanel(panel: Figure.Story.Panel, i: Int, numbered: Boolean, modifier: Modifier) {
    val (color, back) = pair(i)
    Box(modifier.clip(RoundedCornerShape(18.dp)).background(back)) {
        Column(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 14.dp, top = if (numbered) 28.dp else 14.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                val size = when (panel.icons.size) { 1 -> 54.dp; 2 -> 42.dp; else -> if (panel.join.isEmpty()) 30.dp else 22.dp }
                panel.icons.forEachIndexed { n, name ->
                    if (n > 0) when (panel.join) {
                        "arrow" -> Chevron(color)
                        "plus" -> Icon(Icons.Rounded.Add, null, Modifier.size(18.dp), tint = color)
                        "not" -> Icon(Icons.Rounded.Close, null, Modifier.size(20.dp), tint = Ink.miss)
                    }
                    Picture(name, color, size)
                }
            }
            Text(panel.text, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium))
        }
        if (numbered) Badge("${i + 1}", color, Modifier.align(Alignment.TopStart).padding(6.dp))
    }
}

@Composable
private fun Badge(text: String, color: Color, modifier: Modifier = Modifier) =
    Box(modifier.heightIn(min = 24.dp).widthIn(min = 24.dp).clip(CircleShape).background(color).padding(horizontal = 6.dp), Alignment.Center) {
        Text(text, color = Color.White, style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, lineHeight = 16.sp))
    }

@Composable
fun CompareView(f: Figure.Compare) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
    f.sides.withIndex().chunked(columns()).forEach { row ->
        Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(10.dp)) {
            row.forEach { (i, side) ->
                val (color, back) = when (side.good) { 1 -> Ink.good to Ink.goodSoft; -1 -> Ink.miss to Ink.missSoft; else -> pair(i) }
                Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(back).padding(12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Picture(side.icon, color, 44.dp)
                        if (side.good != 0 && side.icon != "yes" && side.icon != "no") Icon(if (side.good > 0) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel, if (side.good > 0) "Sahi" else "Galat", Modifier.size(22.dp), tint = color)
                    }
                    Text(side.title, color = color, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium.copy(fontSize = fitting(side.title, 18)))
                    side.lines.forEach { Text(it, Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Ink.card).padding(8.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FormulaView(f: Figure.Formula) =
    FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(10.dp)) {
        var n = 0
        var sign = ""
        f.parts.forEach { (text, label) ->
            // A sign goes with the block after it, so none is left hanging at the end of a line.
            if (label.isEmpty()) { sign = text; return@forEach }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (sign.isNotEmpty()) Text(sign, Modifier.padding(top = 9.dp), style = MaterialTheme.typography.titleLarge)
                sign = ""
                val (color, back) = pair(n++)
                Column(Modifier.widthIn(max = 150.dp), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
                    Text(text, Modifier.clip(RoundedCornerShape(12.dp)).background(back).padding(horizontal = 12.dp, vertical = 8.dp), color = color, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge)
                    Text(label, color = color, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

@Composable
fun BoxesView(f: Figure.Boxes) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp)) {
    f.rows.forEachIndexed { r, row ->
        val (color, back) = pair(r)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (row.name.isNotEmpty()) Row(Modifier.clip(RoundedCornerShape(10.dp)).background(color).padding(horizontal = 10.dp, vertical = 4.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                Picture("label", Color.White, 16.dp)
                Text(row.name, color = Color.White, style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace))
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(5.dp)) {
                row.cells.forEachIndexed { i, cell ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        row.tops.getOrNull(i)?.let { Text(it, color = Ink.soft, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)) }
                        val on = i == row.mark
                        Box(
                            Modifier.heightIn(min = 48.dp).widthIn(min = 46.dp).clip(RoundedCornerShape(12.dp)).background(if (on) Ink.goodSoft else back)
                                .border(2.dp, if (on) Ink.good else color, RoundedCornerShape(12.dp)).padding(horizontal = 8.dp, vertical = 8.dp),
                            Alignment.Center,
                        ) { Text(cell, style = MaterialTheme.typography.titleMedium) }
                    }
                }
            }
        }
    }
}

@Composable
fun CodeNotesView(f: Figure.CodeNotes) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
    f.rows.forEachIndexed { i, (code, note) ->
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Ink.brandSoft)) {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Ink.code).horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 10.dp)) { CodeText(code) }
            Row(Modifier.padding(10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Badge("${i + 1}", Ink.brandDeep)
                Text(note, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, lineHeight = 20.sp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Legend(items: List<Pair<Color, String>>) =
    FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally)) {
        items.forEach { (color, name) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(color))
                Text(name, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }

private val curveColors = listOf(Ink.brand, Ink.accent, Ink.good, Ink.violet)

@Composable
fun LinesView(f: Figure.Lines, modifier: Modifier) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
    val measurer = rememberTextMeasurer()
    val (x0, x1) = f.x.first() to f.x.last()
    val (low, high) = range(f.curves.flatMap { it.second } + f.dots?.y.orEmpty())
    val y0 = f.low ?: low
    val y1 = f.high ?: high
    Canvas(modifier.height(200.dp)) {
        axes(measurer, f.xLabel, f.yLabel, x0, x1, y0, y1) { px, py ->
            f.dots?.let { d -> d.x.forEachIndexed { i, x -> drawCircle(Ink.soft.copy(alpha = 0.55f), 4.dp.toPx(), Offset(px(x), py(d.y[i]))) } }
            f.curves.forEachIndexed { c, (_, y) ->
                val path = Path()
                f.x.forEachIndexed { i, x -> if (i == 0) path.moveTo(px(x), py(y[i])) else path.lineTo(px(x), py(y[i])) }
                drawPath(path, curveColors[c % curveColors.size], style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            }
            f.marks.zipWithNext { (xa, ya), (xb, yb) -> drawLine(Ink.miss, Offset(px(xa), py(ya)), Offset(px(xb), py(yb)), 1.5.dp.toPx()) }
            f.marks.forEachIndexed { i, (x, y) ->
                drawCircle(Ink.miss, 9.dp.toPx(), Offset(px(x), py(y)))
                val t = measurer.measure("${i + 1}", small.copy(color = Color.White, fontWeight = FontWeight.Bold))
                drawText(t, topLeft = Offset(px(x) - t.size.width / 2, py(y) - t.size.height / 2))
            }
        }
    }
    if (f.curves.any { it.first.isNotEmpty() }) Legend(f.curves.mapIndexed { i, (name, _) -> curveColors[i % curveColors.size] to name })
}

@Composable
fun NetworkView(f: Figure.Network, modifier: Modifier) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
    Canvas(modifier.height(210.dp)) {
        fun at(layer: Int, i: Int): Offset {
            val step = size.height / f.layers.max()
            return Offset(size.width * (layer + 0.5f) / f.layers.size, size.height / 2 + (i - (f.layers[layer] - 1) / 2f) * step)
        }
        for (l in 0 until f.layers.lastIndex) for (a in 0 until f.layers[l]) for (b in 0 until f.layers[l + 1]) drawLine(Ink.edge, at(l, a), at(l + 1, b), 1.5.dp.toPx())
        f.layers.forEachIndexed { l, count ->
            for (i in 0 until count) {
                drawCircle(Ink.card, 11.dp.toPx(), at(l, i))
                drawCircle(pair(l).first, 9.dp.toPx(), at(l, i))
            }
        }
    }
    Row(Modifier.fillMaxWidth()) { f.names.forEachIndexed { i, name -> Text(name, Modifier.weight(1f), color = pair(i).first, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp)) } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrowdView(f: Figure.Crowd) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
    FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(1.dp, Alignment.CenterHorizontally)) {
        f.groups.forEachIndexed { g, (count, _) -> repeat(count) { Picture(f.icon, curveColors[g % curveColors.size], if (f.groups.sumOf { it.first } > 40) 22.dp else 32.dp) } }
    }
    Legend(f.groups.mapIndexed { i, (count, name) -> curveColors[i % curveColors.size] to "$count $name" })
}

/** Dotty says the line to remember; under it, what each piece stands for. */
@Composable
fun TrickView(f: Figure.Trick) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Picture(f.icon, Ink.violet, 40.dp)
            Dotty(Modifier.width(74.dp).height(52.dp), happy = true)
        }
        Text("“${f.say}”", Modifier.weight(1f).clip(RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)).background(Ink.violet).padding(14.dp), color = Color.White, style = MaterialTheme.typography.titleMedium)
    }
    f.parts.forEachIndexed { i, (key, meaning) ->
        val (color, back) = pair(i)
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(RoundedCornerShape(14.dp)).background(back), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Box(Modifier.width(108.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.5f)).fillMaxHeight().background(color).padding(8.dp), Alignment.Center) {
                Text(key, color = Color.White, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge.copy(fontSize = fitting(key, 16)))
            }
            Text(meaning, Modifier.weight(1f).padding(vertical = 10.dp).padding(end = 10.dp), style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, lineHeight = 20.sp))
        }
    }
}

@Composable
fun PixelsView(f: Figure.Pixels, modifier: Modifier) {
    // Rows of at most five photos, all the same size.
    val across = minOf(f.photos.size, 5)
    Column(modifier, Arrangement.spacedBy(10.dp)) {
        f.photos.chunked(across).forEach { row ->
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                row.forEach { (name, rows) ->
                    Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
                        Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
                            val cell = size.width / rows.first().size
                            rows.forEachIndexed { r, line -> line.forEachIndexed { c, v ->
                                // A hair wider than the cell, so no gaps show between them.
                                drawRect(Color(0xFF16171F).copy(alpha = (v / f.top).toFloat().coerceIn(0f, 1f)), Offset(c * cell, r * cell), androidx.compose.ui.geometry.Size(cell + 0.6f, cell + 0.6f))
                            } }
                            drawRect(Ink.edge, style = Stroke(1.dp.toPx()))
                        }
                        if (name.isNotEmpty()) Text(name, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 17.sp))
                    }
                }
                repeat(across - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun HeatView(f: Figure.Heat) {
    val top = f.rows.maxOf { row -> row.second.maxOf { kotlin.math.abs(it) } }.takeIf { it > 0 } ?: 1.0
    val many = f.headers.size > 5
    val cellText = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 17.sp)
    val head = cellText.copy(fontWeight = FontWeight.Bold, fontSize = if (many) 11.sp else 13.sp)
    val scale = LocalDensity.current.fontScale
    // Columns fill the card, but never get narrower than their longest word: then the table scrolls sideways instead.
    fun room(texts: List<String>, letter: Float) = (texts.flatMap { it.split(' ') }.maxOf { it.length } * letter * scale + 6).dp
    val first = (f.rows.maxOf { it.first.length } * 6f * scale + 4).dp // on one line
    val least = room(f.headers + f.rows.flatMap { row -> row.second.map(::short) }, if (many) 5.3f else 7.4f)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gaps = 3.dp * f.headers.size
        val column = maxOf(least, minOf((maxWidth - 2.dp - first - gaps) / f.headers.size, 90.dp))
        Column(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(3.dp)) {
            // The cells below name their column themselves.
            Row(Modifier.height(IntrinsicSize.Min).clearAndSetSemantics {}, Arrangement.spacedBy(3.dp)) {
                Box(Modifier.width(first))
                f.headers.forEach { Text(it, Modifier.width(column), color = Ink.brandDeep, textAlign = TextAlign.Center, style = head) }
            }
            f.rows.forEach { (name, values) ->
                Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(3.dp), Alignment.CenterVertically) {
                    Text(name, Modifier.width(first).clearAndSetSemantics {}, style = cellText.copy(fontWeight = FontWeight.Medium))
                    values.forEachIndexed { c, v ->
                        val part = (kotlin.math.abs(v) / top).toFloat()
                        val back = if (v < 0) Ink.accent else Ink.brand
                        Box(
                            Modifier.width(column).fillMaxHeight().heightIn(min = 34.dp).clip(RoundedCornerShape(8.dp)).background(Ink.page).background(back.copy(alpha = 0.08f + 0.92f * part)).padding(2.dp)
                                .clearAndSetSemantics { contentDescription = "$name, ${f.headers.getOrElse(c) { "" }}: ${short(v)}" },
                            Alignment.Center,
                        ) { Text(short(v), color = if (part > 0.6f) Color.White else Ink.text, textAlign = TextAlign.Center, style = cellText) }
                    }
                }
            }
        }
    }
}
