package org.navgurukul.mllab

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.hypot

/**
 * A moving picture of how something works: a few frames, each with a line of words. What has the same id in two frames
 * glides from one place to the other. Lessons keep them in assets/films/, written by tools/make_films.py.
 * A film is [WIDTH] wide; all its numbers are in that measure.
 */
data class Film(val title: String, val height: Float, val frames: List<Frame>) {
    data class Frame(val say: String, val shapes: List<Shape>)

    /**
     * [kind]: box (x, y is its top left, w by h), dot (x, y its middle, w its radius), line and arrow (from x, y to w, h), curve ([path]: x, y, x, y ...),
     * text, cross and icon (x, y the middle, w the size).
     */
    data class Shape(
        val id: String, val kind: String, val x: Float, val y: Float, val w: Float, val h: Float,
        val fill: Color, val edge: Color, val ink: Color, val text: String, val size: Float, val thick: Float, val alpha: Float,
        val dashed: Boolean, val align: String, val path: List<Float>,
    ) {
        /** This shape on its way to [to]: 0 is here, 1 is there. */
        fun toward(to: Shape, t: Float): Shape {
            fun mix(a: Float, b: Float) = a + (b - a) * t
            return to.copy(
                x = mix(x, to.x), y = mix(y, to.y), w = mix(w, to.w), h = mix(h, to.h), fill = lerp(fill, to.fill, t), edge = lerp(edge, to.edge, t), ink = lerp(ink, to.ink, t),
                text = if (t < 0.5f) text else to.text, size = mix(size, to.size), thick = mix(thick, to.thick), alpha = mix(alpha, to.alpha),
                path = if (path.size == to.path.size) path.indices.map { mix(path[it], to.path[it]) } else if (t < 0.5f) path else to.path,
            )
        }
    }

    /** What to draw between frame [from] and frame [to]. */
    fun between(from: Int, to: Int, t: Float): List<Shape> {
        if (from == to || t >= 1f) return frames[to].shapes
        val old = frames[from].shapes.associateBy { it.id }
        val new = frames[to].shapes
        val staying = new.mapTo(HashSet()) { it.id }
        return frames[from].shapes.filter { it.id !in staying }.map { it.copy(alpha = it.alpha * (1 - t)) } +
            new.map { s -> old[s.id]?.takeIf { it.kind == s.kind }?.toward(s, t) ?: s.copy(alpha = s.alpha * t) }
    }

    companion object {
        const val WIDTH = 320f
        val COLORS: Map<String, Color> = Ink.run {
            mapOf(
                "brand" to brand, "brandSoft" to brandSoft, "brandDeep" to brandDeep, "accent" to accent, "accentSoft" to accentSoft, "miss" to miss, "missSoft" to missSoft,
                "good" to good, "goodSoft" to goodSoft, "pink" to pink, "violet" to violet, "violetSoft" to violetSoft, "text" to text, "soft" to soft, "line" to line,
                "edge" to edge, "page" to page, "white" to card, "none" to Color.Transparent,
            )
        }

        /** All films of a lesson, by name. */
        fun parseAll(json: String): Map<String, Film> = JSONObject(json).let { o -> o.keys().asSequence().associateWith { parse(o.getJSONObject(it)) } }

        private fun parse(o: JSONObject) = Film(o.getString("title"), o.getDouble("height").toFloat(), o.getJSONArray("frames").objects().map { f ->
            Frame(f.getString("say"), f.getJSONArray("shapes").objects().map(::shape))
        })

        private fun shape(o: JSONObject): Shape {
            fun number(name: String, or: Float = 0f) = o.optDouble(name, or.toDouble()).toFloat()
            fun color(name: String, or: String) = COLORS.getValue(o.optString(name, or))
            return Shape(
                o.getString("id"), o.getString("kind"), number("x"), number("y"), number("w"), number("h"), color("fill", "none"), color("edge", "none"), color("ink", "text"),
                o.optString("text"), number("size", 13f), number("thick", 2f), number("alpha", 1f), o.optBoolean("dashed"), o.optString("align", "center"),
                o.optJSONArray("path")?.let { a -> List(a.length()) { a.getDouble(it).toFloat() } }.orEmpty(),
            )
        }

        private fun JSONArray.objects() = List(length()) { getJSONObject(it) }
    }
}

/** How long a line of words stays before a playing film goes on: time to read it at ease, and to look. */
internal fun stayMs(say: String) = 1_600L + say.split(' ').size * 330L

/** Shows a film: by itself after "Play", or frame by frame. */
@Composable
fun FilmView(film: Film) = DisableSelection {
    var step by rememberSaveable(film) { mutableIntStateOf(0) }
    var playing by remember(film) { mutableStateOf(false) }
    var from by remember(film) { mutableIntStateOf(step) }
    val last = film.frames.lastIndex
    val now = step.coerceIn(0, last)
    // A new one for each move, at its start from the first picture on.
    val move = remember(film, now) { Animatable(if (from == now) 1f else 0f) }
    fun go(to: Int) { from = now; step = to }
    LaunchedEffect(film, now) {
        if (from != now) {
            move.animateTo(1f, tween(900))
            from = now
        }
    }
    LaunchedEffect(film, now, playing) {
        if (!playing) return@LaunchedEffect
        if (now == last) playing = false
        else {
            delay(stayMs(film.frames[now].say))
            go(now + 1)
        }
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ink.page).padding(12.dp), Arrangement.spacedBy(8.dp)) {
        Label("Chalta hua chitra", Ink.brand)
        Text(film.title, style = MaterialTheme.typography.titleMedium)
        Stage(film, from.coerceIn(0, last), now) { move.value }
        Progress((now + 1f) / (last + 1), Ink.brand)
        // All lines take their place unseen, so that the page does not jump from a short one to a long one.
        Box {
            film.frames.forEachIndexed { i, frame ->
                Text(withCode(frame.say), if (i == now) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier.alpha(0f).clearAndSetSemantics {}, style = MaterialTheme.typography.bodyLarge)
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            OutlinedButton({ playing = false; go(now - 1) }, Modifier.weight(1f).heightIn(min = 48.dp), enabled = now > 0, contentPadding = TIGHT) { Text("Peechhe", maxLines = 1) }
            Button({ if (playing) playing = false else { if (now == last) go(0); playing = true } }, Modifier.weight(1f).heightIn(min = 48.dp), contentPadding = TIGHT) {
                Text(if (playing) "Pause" else if (now == last) "Phir se" else "Play", maxLines = 1)
            }
            OutlinedButton({ playing = false; go(now + 1) }, Modifier.weight(1f).heightIn(min = 48.dp), enabled = now < last, contentPadding = TIGHT) { Text("Aage", maxLines = 1) }
        }
    }
}

/** The picture alone, [done] of the way from frame [from] to frame [to]. */
@Composable
internal fun Stage(film: Film, from: Int, to: Int, done: () -> Float) {
    val measurer = rememberTextMeasurer(64)
    val painters = remember(film) { film.frames.flatMap { f -> f.shapes.filter { it.kind == "icon" }.map { it.text } }.distinct().filter { it in PICTURES } }.associateWith { rememberVectorPainter(PICTURES.getValue(it)) }
    Canvas(Modifier.fillMaxWidth().aspectRatio(Film.WIDTH / film.height).clip(RoundedCornerShape(12.dp)).background(Ink.card).semantics { contentDescription = "Chitra ${to + 1}. ${film.frames[to].say}" }) {
        film.between(from, to, done()).forEach { shape(it, size.width / Film.WIDTH, measurer, painters) }
    }
}

private val TIGHT = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp)

/** Draws one shape; [u] is how many pixels one film unit takes. */
private fun DrawScope.shape(s: Film.Shape, u: Float, measurer: TextMeasurer, painters: Map<String, Painter>) {
    val a = s.alpha.coerceIn(0f, 1f)
    if (a == 0f) return
    fun Color.faded() = copy(alpha = alpha * a)
    val at = Offset(s.x * u, s.y * u)
    val thick = s.thick * u
    val dash = if (s.dashed) PathEffect.dashPathEffect(floatArrayOf(5 * u, 4 * u)) else null
    when (s.kind) {
        "box" -> {
            val size = Size(s.w.coerceAtLeast(0f) * u, s.h.coerceAtLeast(0f) * u)
            val round = CornerRadius(minOf(6 * u, size.width / 4, size.height / 4)) // a small square stays a square
            drawRoundRect(s.fill.faded(), at, size, round)
            if (s.edge.alpha > 0) drawRoundRect(s.edge.faded(), at, size, round, Stroke(thick, pathEffect = dash))
            words(s, at + Offset(size.width / 2, size.height / 2), a, u, measurer)
        }
        "dot" -> {
            drawCircle(s.fill.faded(), s.w.coerceAtLeast(0f) * u, at)
            if (s.edge.alpha > 0) drawCircle(s.edge.faded(), s.w.coerceAtLeast(0f) * u, at, style = Stroke(thick, pathEffect = dash))
            words(s, at, a, u, measurer)
        }
        "line", "arrow" -> {
            val end = Offset(s.w * u, s.h * u)
            drawLine(s.edge.faded(), at, end, thick, StrokeCap.Round, dash)
            val long = hypot(end.x - at.x, end.y - at.y)
            if (s.kind == "arrow" && long > 1f) {
                val along = (end - at) / long
                val side = Offset(-along.y, along.x)
                val head = (4 * u + thick * 1.5f).coerceAtMost(long)
                for (k in listOf(-0.6f, 0.6f)) drawLine(s.edge.faded(), end, end - along * head + side * head * k, thick, StrokeCap.Round)
            }
        }
        "curve" -> if (s.path.size >= 4) {
            val path = Path().apply { for (i in 0 until s.path.size / 2) if (i == 0) moveTo(s.path[0] * u, s.path[1] * u) else lineTo(s.path[2 * i] * u, s.path[2 * i + 1] * u) }
            if (s.fill.alpha > 0) drawPath(path, s.fill.faded())
            if (s.edge.alpha > 0) drawPath(path, s.edge.faded(), style = Stroke(thick, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dash))
        }
        "cross" -> {
            val r = s.w / 2 * u
            drawLine(s.edge.faded(), at - Offset(r, r), at + Offset(r, r), thick, StrokeCap.Round)
            drawLine(s.edge.faded(), at + Offset(-r, r), at + Offset(r, -r), thick, StrokeCap.Round)
        }
        "icon" -> painters[s.text]?.let { p -> translate(at.x - s.w / 2 * u, at.y - s.w / 2 * u) { with(p) { draw(Size(s.w * u, s.w * u), a, ColorFilter.tint(s.ink)) } } }
        "text" -> words(s, at, a, u, measurer)
    }
}

/** The words of a shape around [at]. Their size follows the picture, not the phone's text size: the line below the picture does that. */
private fun DrawScope.words(s: Film.Shape, at: Offset, alpha: Float, u: Float, measurer: TextMeasurer) {
    if (s.text.isEmpty()) return
    val style = TextStyle(s.ink, (s.size * u).toSp(), FontWeight.Bold, textAlign = TextAlign.Center, lineHeight = (s.size * 1.2f * u).toSp())
    val t = measurer.measure(s.text, style)
    val x = when (s.align) { "left" -> at.x; "right" -> at.x - t.size.width; else -> at.x - t.size.width / 2 }
    drawText(t, s.ink, Offset(x, at.y - t.size.height / 2), alpha)
}
