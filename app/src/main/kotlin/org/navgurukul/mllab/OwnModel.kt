package org.navgurukul.mllab

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/** A point of a finger's path. The drawing board is 1 wide and 1 high. */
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

/** A drawing and the digit the learner says it is. */
data class Example(val digit: Int, val drawing: Drawing) {
    override fun toString() = "$digit:${drawing.hex}"

    companion object {
        fun parse(text: String): Example? {
            val digit = text.substringBefore(':', "").toIntOrNull()?.takeIf { it in 0..9 } ?: return null
            return Drawing.parse(text.substringAfter(':'))?.let { Example(digit, it) }
        }
    }
}

/** [near] are the examples that voted, the closest first; [votes] of them say [digit]. */
data class Guess(val digit: Int, val votes: Int, val near: List<Example>)

/** K nearest neighbours with K = 3, as in the KNN lesson. When all three differ, the closest one wins. */
fun guess(examples: List<Example>, drawing: Drawing): Guess? {
    val near = examples.map { it to it.drawing.distance(drawing) }.sortedBy { it.second }.take(3).map { it.first }
    val votes = near.groupingBy { it.digit }.eachCount()
    val digit = near.map { it.digit }.maxByOrNull { votes.getValue(it) } ?: return null // the first, so the closest, of equals
    return Guess(digit, votes.getValue(digit), near)
}

/** The learner's own digit model: their drawings, and how it does on new ones. All of it stays on the phone. */
class OwnModel(private val prefs: SharedPreferences) {
    var examples by mutableStateOf(prefs.getString("examples", "")!!.lines().mapNotNull(Example::parse))
        private set
    /** Digits being taught, in [ORDER]. A learner starts with a few and adds more when ready. */
    var digits by mutableStateOf(ORDER.take(max(START, prefs.getInt("digits", START))))
        private set
    /** Results on new drawings, the latest last: '1' right, '0' wrong. */
    var results by mutableStateOf(prefs.getString("results", "")!!)
        private set
    /** All right guesses ever, for the badge. */
    var right by mutableIntStateOf(prefs.getInt("right", 0))
        private set

    fun count(digit: Int) = examples.count { it.digit == digit }
    /** The digit with the fewest examples, so they come in turn and not five of the same in a row. */
    val wanted get() = digits.minBy(::count)
    val taught get() = digits.sumOf { count(it).coerceAtMost(GOAL) }
    val complete get() = digits.all { count(it) >= GOAL }
    /** It can only guess once it has something to choose between. */
    val canGuess get() = digits.count { count(it) >= 3 } >= 2
    /** The next digit to add, or null when all ten are being taught. */
    val nextDigit get() = ORDER.getOrNull(digits.size)

    fun teach(digit: Int, drawing: Drawing) = keep(examples + Example(digit, drawing))
    fun remove(example: Example) = keep(examples - example)
    fun addDigit() = widen(digits.size + 1)

    /** Notes whether a guess for a drawing it had not seen was right. */
    fun judge(wasRight: Boolean) {
        results = (results + if (wasRight) '1' else '0').takeLast(LAST)
        if (wasRight) right++
        prefs.edit().putString("results", results).putInt("right", right).apply()
    }

    /** The last wrong guess does not count: the drawing was no digit the model was ever taught. */
    fun excuse() {
        results = results.removeSuffix("0")
        prefs.edit().putString("results", results).apply()
    }

    /** Forgets the drawings and results. Right guesses still count for the badge. */
    fun forget() {
        examples = emptyList()
        digits = ORDER.take(START)
        results = ""
        prefs.edit().remove("examples").remove("digits").remove("results").apply()
    }

    /** Takes over the work of a backup that was already joined with this phone's. */
    fun restore(all: List<Example>, right: Int) {
        this.right = right
        prefs.edit().putInt("right", right).apply()
        keep(all)
        widen(ORDER.indexOfLast { count(it) > 0 } + 1)
    }

    private fun widen(to: Int) {
        digits = ORDER.take(max(digits.size, to))
        prefs.edit().putInt("digits", digits.size).apply()
    }

    private fun keep(all: List<Example>) {
        examples = limit(all)
        prefs.edit().putString("examples", examples.joinToString("\n")).apply()
    }

    companion object {
        /** Easy ones first, 0 last. */
        val ORDER = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 0)
        const val START = 3
        /** Examples asked for of each digit. */
        const val GOAL = 5
        /** Results shown and counted in the score. */
        const val LAST = 10
        private const val MOST = 30

        /** No drawing twice, and at most the newest [MOST] of each digit. */
        fun limit(all: List<Example>): List<Example> {
            val kept = all.distinct().groupBy { it.digit }.values.flatMap { it.takeLast(MOST) }.toSet()
            return all.distinct().filter { it in kept }
        }
    }
}
