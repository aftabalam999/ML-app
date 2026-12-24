package org.navgurukul.mllab

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/** A point of a finger's path. The drawing board is 1 high, and as wide as it looks: 1 or more. */
data class Dab(val x: Float, val y: Float)

/** What the model sees of a drawing: [SIDE] x [SIDE] squares, each with its ink from 0 to 15, written as one hex digit. */
@JvmInline
value class Drawing(val hex: String) {
    fun ink(row: Int, column: Int) = hex[row * SIDE + column].digitToInt(16)

    /** 0 for the same drawing; grows with every square that has other ink. */
    fun distance(other: Drawing): Int = hex.indices.sumOf { i -> (hex[i].digitToInt(16) - other.hex[i].digitToInt(16)).let { it * it } }

    companion object {
        const val SIDE = 16
        /** The longer side of every drawing is made this long, so big and small writing look alike. */
        private const val SPAN = 11f
        /** Ink fades from a line's middle to this many squares away. Two hands never draw a line in quite the same place. */
        private const val SOFT = 2.4f

        fun parse(hex: String): Drawing? = Drawing(hex).takeIf { hex.length == SIDE * SIDE && hex.all { c -> c in '0'..'9' || c in 'a'..'f' } }

        /** Null for a dot or nothing: too little to learn from. */
        fun of(strokes: List<List<Dab>>): Drawing? {
            val dabs = strokes.flatten()
            if (dabs.isEmpty()) return null
            val left = dabs.minOf { it.x }
            val top = dabs.minOf { it.y }
            val width = dabs.maxOf { it.x } - left
            val height = dabs.maxOf { it.y } - top
            val size = max(width, height)
            if (size < 0.08f) return null
            val scale = SPAN / size
            fun place(d: Dab) = Dab(SIDE / 2f + (d.x - left - width / 2) * scale, SIDE / 2f + (d.y - top - height / 2) * scale)
            val lines = strokes.filter { it.isNotEmpty() }.flatMap { stroke -> stroke.map(::place).let { p -> if (p.size == 1) listOf(p[0] to p[0]) else p.zipWithNext() } }
            return Drawing(buildString {
                for (row in 0 until SIDE) for (column in 0 until SIDE) {
                    val near = lines.minOf { (a, b) -> away(column + 0.5f, row + 0.5f, a, b) }
                    append(((SOFT - near) / (SOFT - 0.6f) * 15).roundToInt().coerceIn(0, 15).toString(16))
                }
            })
        }

        /** Distance of (x, y) from the line between [a] and [b]. */
        private fun away(x: Float, y: Float, a: Dab, b: Dab): Float {
            val dx = b.x - a.x
            val dy = b.y - a.y
            val long = dx * dx + dy * dy
            val t = if (long == 0f) 0f else (((x - a.x) * dx + (y - a.y) * dy) / long).coerceIn(0f, 1f)
            return hypot(x - a.x - t * dx, y - a.y - t * dy)
        }
    }
}

/** A drawing and what the learner says it is. */
data class Example(val label: String, val drawing: Drawing)

/** [near] are the examples that voted, the closest first; [votes] of them say [label]. */
data class Guess(val label: String, val votes: Int, val near: List<Example>)

/** K nearest neighbours with K = 3, as in the KNN lesson. When all three differ, the closest one wins. */
fun guess(examples: List<Example>, drawing: Drawing): Guess? {
    val near = examples.map { it to it.drawing.distance(drawing) }.sortedBy { it.second }.take(3).map { it.first }
    val votes = near.groupingBy { it.label }.eachCount()
    val label = near.map { it.label }.maxByOrNull { votes.getValue(it) } ?: return null // the first, so the closest, of equals
    return Guess(label, votes.getValue(label), near)
}

/**
 * The digits of a written number, left to right, each with its own strokes. Strokes above one another belong together,
 * like the two of a 4; strokes side by side do not.
 */
fun splitDigits(strokes: List<List<Dab>>): List<List<List<Dab>>> {
    class Part(var from: Float, var to: Float, val strokes: MutableList<List<Dab>>)
    fun big(s: List<Dab>) = max(s.maxOf { it.x } - s.minOf { it.x }, s.maxOf { it.y } - s.minOf { it.y }) >= 0.08f // what Drawing.of takes for a drawing
    val drawn = strokes.filter { it.isNotEmpty() }
    val parts = mutableListOf<Part>()
    // A stray dot is no digit.
    for (stroke in drawn.filter(::big).ifEmpty { drawn }.sortedBy { s -> s.minOf { it.x } }) {
        val from = stroke.minOf { it.x }
        val to = stroke.maxOf { it.x }
        val last = parts.lastOrNull()
        val together = if (last == null) false else {
            val narrow = minOf(to - from, last.to - last.from)
            val shared = minOf(to, last.to) - max(from, last.from)
            // An upright line has next to no width: it belongs to what it stands in.
            if (narrow < 0.04f) shared >= 0f else shared > narrow * 0.4f
        }
        if (last != null && together) {
            last.to = max(last.to, to)
            last.strokes += stroke
        } else parts += Part(from, to, mutableListOf(stroke))
    }
    return parts.map { it.strokes }
}
