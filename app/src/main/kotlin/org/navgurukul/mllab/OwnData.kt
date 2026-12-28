package org.navgurukul.mllab

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

/** One line of a learner's table: what is known and what goes with it. */
data class Entry(val x: Double, val y: Double, /** The values of the table's further columns. */ val more: List<Double> = emptyList()) {
    val xs get() = listOf(x) + more
}

/** A small table of the learner's own: [xName] is what they know beforehand, [yName] what they want to predict. */
data class OwnTable(
    val id: String, val name: String, val xName: String, val yName: String, val rows: List<Entry> = emptyList(),
    /** Further columns known beforehand (OwnDataWide.kt). */
    val more: List<String> = emptyList(),
    /** The answer is yes (1) or no (0), not a number. */
    val yesNo: Boolean = false,
) {
    val xNames get() = listOf(xName) + more
    /** One column and a number: a line says it all. */
    val simple get() = more.isEmpty() && !yesNo
    val points get() = Points(rows.map { it.x }, rows.map { it.y })

    fun toJson(): JSONObject = JSONObject().put("name", name).put("x", xName).put("y", yName)
        .put("rows", JSONArray(rows.map { JSONArray(listOf(it.x, it.y) + it.more) }))
        .apply { if (more.isNotEmpty()) put("more", JSONArray(more)); if (yesNo) put("yesNo", true) }

    companion object {
        const val MOST_ROWS = 200
        const val MOST_TABLES = 30
        /** Columns to look at. More would need more rows than anyone types. */
        const val MOST_COLUMNS = 4
        const val LONGEST = 24
        /** Beyond this a graph label or a sum of squares means nothing to anyone. */
        private const val BIGGEST = 1e9

        fun tidyName(text: String) = text.replace(Regex("\\s+"), " ").trim().take(LONGEST).trim()

        /** 1,200 and 1,00,000, but not 12,5: there the comma may mean anything. */
        val GROUPED = Regex("[+-]?\\d{1,3}(,\\d{2,3})*,\\d{3}(\\.\\d*)?")

        /** A number as people write it: "1,200", "₹45.50", "३२". Null if it is not one, or could be two. */
        fun number(text: String): Double? {
            val plain = buildString { for (c in text.trim()) append(if (c.isDigit()) Character.getNumericValue(c).toString() else if (c == '\u2212') "-" else c.toString()) }
                .replace(Regex("^(-?)\\s*(₹|Rs\\.?|rs\\.?)\\s*"), "$1").trim()
                .let { if (it.matches(GROUPED)) it.replace(",", "") else it }
            if (!plain.matches(Regex("[+-]?(\\d+\\.?\\d*|\\.\\d+)"))) return null
            return plain.toDouble().takeIf { abs(it) <= BIGGEST }
        }

        fun parse(id: String, o: JSONObject): OwnTable? {
            val names = listOf("name", "x", "y").map { tidyName(o.optString(it)) }
            val rows = o.optJSONArray("rows") ?: return null
            if (names.any { it.isEmpty() }) return null
            val more = o.optJSONArray("more")?.let { a -> List(minOf(a.length(), MOST_COLUMNS - 1)) { tidyName(a.optString(it)) } }.orEmpty()
            if (more.any { it.isEmpty() }) return null
            val yesNo = o.optBoolean("yesNo")
            return OwnTable(id, names[0], names[1], names[2], List(minOf(rows.length(), MOST_ROWS)) { rows.optJSONArray(it) }.mapNotNull { r ->
                val x = r?.optDouble(0) ?: Double.NaN
                val y = r?.optDouble(1) ?: Double.NaN
                val rest = more.indices.map { r?.optDouble(it + 2) ?: Double.NaN }
                if ((rest + x + y).all { abs(it) <= BIGGEST } && (!yesNo || y == 0.0 || y == 1.0)) Entry(x, y, rest) else null // NaN fails too
            }, more, yesNo)
        }

        /** Made-up tables to try and to change. */
        val SAMPLES = listOf(
            OwnTable("sample-chai", "Chai ki dukaan", "Taapmaan", "Chai ke cup", rows(12 to 96, 15 to 88, 18 to 85, 20 to 74, 23 to 70, 25 to 61, 28 to 57, 31 to 49, 34 to 38, 37 to 35)),
            OwnTable("sample-marks", "Padhai aur marks", "Padhai ke ghante", "Marks", rows(1 to 35, 2 to 41, 2 to 48, 3 to 50, 4 to 58, 5 to 57, 6 to 69, 7 to 74, 8 to 78)),
            OwnTable("sample-roll", "Roll number aur marks", "Roll number", "Marks", rows(1 to 62, 2 to 45, 3 to 78, 4 to 51, 5 to 70, 6 to 48, 7 to 66, 8 to 74, 9 to 43, 10 to 64)),
        )

        private fun rows(vararg r: Pair<Int, Int>) = r.map { (x, y) -> Entry(x.toDouble(), y.toDouble()) }
    }
}

/**
 * What was found in pasted text. [names] are the heads of the columns, if the first line had them; [skipped] lines did
 * not hold two clear numbers. A wrong number read silently is worse than a line left out.
 */
data class Pasted(val rows: List<Entry>, val names: Pair<String, String>?, val skipped: Int) {
    companion object {
        /** The cells of a line. A spreadsheet puts tabs between them, also around empty ones, so those keep their place. */
        private fun cells(line: String): List<String> = listOf('\t', ';').firstOrNull { it in line }?.let { by -> line.split(by).map { it.trim() } }
            // Typed by hand or from a CSV file: only when it makes exactly two.
            ?: listOf(",\\s+", "\\s+", ",").map { by -> line.trim().split(Regex(by)).map { it.trim() } }.let { ways ->
                ways.firstOrNull { it.size == 2 && it.all { c -> OwnTable.number(c) != null } } ?: ways.firstOrNull { it.size == 2 }
            }.orEmpty()

        private fun row(line: String): Entry? {
            val c = cells(line)
            return Entry(OwnTable.number(c.getOrElse(0) { "" }) ?: return null, OwnTable.number(c.getOrElse(1) { "" }) ?: return null)
        }

        /** Two columns copied from a spreadsheet or typed by hand. */
        fun read(text: String): Pasted {
            val lines = text.lines().filter { it.isNotBlank() }
            val head = lines.firstOrNull()?.let(::cells)?.takeIf { c -> c.size >= 2 && c.take(2).all { it.isNotEmpty() && OwnTable.number(it) == null } }
            val body = if (head != null) lines.drop(1) else lines
            // One column of 1,200 and 1,300, not two of 1 and 200.
            if (head == null && body.isNotEmpty() && body.all { it.trim().matches(OwnTable.GROUPED) }) return Pasted(emptyList(), null, body.size)
            val rows = body.mapNotNull(::row)
            return Pasted(rows, head?.let { OwnTable.tidyName(it[0]) to OwnTable.tidyName(it[1]) }, body.size - rows.size)
        }
    }
}

/** What a table can teach. */
sealed interface Study {
    /** Too little to learn from. [rows] more different rows are needed, or, when 0, more different values of x. */
    data class TooLittle(val rows: Int) : Study
    /** Every y is the same: there is nothing to predict. */
    data object AllSame : Study

    /**
     * The line, and how far off it is on rows it did not see: each row is left out once, and the line is fitted to the
     * rest. [guess] is the same for always saying the average. [few]: too few rows to be sure either way.
     * [odd] is the place of a row that does not fit the others, [curved] is true when a bend fits much better than a line,
     * and [repeated] when many rows are copies, which makes the check too kind.
     */
    data class Learned(
        val line: Line, val miss: Double, val guess: Double, val low: Double, val high: Double, val verdict: Verdict,
        val few: Boolean, val odd: Int?, val curved: Boolean, val repeated: Boolean, val floor: Boolean,
    ) : Study {
        fun predict(x: Double) = Prediction(line.at(x), far = x < low || x > high, impossible = floor && line.at(x) < 0)
    }

    enum class Verdict { GOOD, SOME, NONE }

    /** [far]: x lies outside the learner's data. [impossible]: below zero, though no row is. */
    data class Prediction(val y: Double, val far: Boolean, val impossible: Boolean)

    companion object {
        const val FEWEST_ROWS = 5
        const val FEW_ROWS = 10
        private const val FEWEST_X = 3

        fun of(table: OwnTable): Study {
            val rows = table.rows
            val different = rows.toSet().size
            if (different < FEWEST_ROWS) return TooLittle(FEWEST_ROWS - different)
            if (rows.map { it.x }.toSet().size < FEWEST_X) return TooLittle(0)
            if (rows.all { it.y == rows[0].y }) return AllSame
            val misses = unseen(rows) { p -> p.bestLine().let { line -> { x -> line.at(x) } } }
            val miss = misses.map(::abs).average()
            val guess = unseen(rows) { p -> p.y.average().let { mean -> { _ -> mean } } }.map(::abs).average()
            // Limits tried on thousands of made-up tables: with these, pure chance passes for SOME in about 1 of 10 tables
            // of five rows and 1 of 30 of twenty, and for GOOD hardly ever.
            val verdict = when {
                miss <= guess * 0.6 && different >= 8 -> Verdict.GOOD
                miss <= guess * (if (different < FEW_ROWS) 0.8 else 0.9) -> Verdict.SOME
                else -> Verdict.NONE
            }
            val odd = oddOne(rows, misses)
            val curved = odd == null && different >= 8 && rows.map { it.x }.toSet().size >= 4 &&
                unseen(rows) { p -> p.bestFit(2) }.map(::abs).average() <= 0.7 * miss
            return Learned(
                table.points.bestLine(), miss, guess, rows.minOf { it.x }, rows.maxOf { it.x }, verdict,
                few = different < FEW_ROWS, odd, curved, repeated = (rows.size - different) * 3 >= rows.size, floor = rows.all { it.y >= 0 },
            )
        }

        /** How far each row is from what a model says that was made without it. */
        private fun unseen(rows: List<Entry>, make: (Points) -> (Double) -> Double) = rows.indices.map { i ->
            val others = rows.filterIndexed { k, _ -> k != i }
            rows[i].y - make(Points(others.map { it.x }, others.map { it.y }))(rows[i].x)
        }

        /**
         * The row that misses the line by far more than the others do, if there is one: usually a slip of the finger.
         * It measures the miss in the usual size of the others' misses (an outside studentized residual), and asks for more
         * when there are few rows, as chance alone then gives big ones.
         */
        private fun oddOne(rows: List<Entry>, misses: List<Double>): Int? {
            val n = rows.size
            if (n < 6) return null
            val mean = rows.map { it.x }.average()
            val spread = rows.sumOf { (it.x - mean) * (it.x - mean) }
            val pull = rows.map { 1.0 / n + (it.x - mean) * (it.x - mean) / spread }
            val rest = rows.indices.map { misses[it] * (1 - pull[it]) } // its miss from the line made with it
            val all = rest.sumOf { it * it }
            val height = rows.maxOf { it.y } - rows.minOf { it.y }
            fun size(i: Int): Double {
                val free = 1 - pull[i]
                if (free < 1e-9) return 0.0
                val usual = sqrt((all - rest[i] * rest[i] / free).coerceAtLeast(0.0) / (n - 3))
                return abs(rest[i]) / (usual * sqrt(free)).coerceAtLeast(height * 1e-9)
            }
            val worst = rows.indices.maxBy(::size)
            return worst.takeIf { size(it) > 3.5 + 15.0 / (n - 3) && abs(misses[it]) > 0.15 * height }
        }
    }
}

/** An estimate for the screen, with no more digits than it deserves: 0.123, 2.5, 45.1, 6,52,000. Commas as in India, digits the same on every phone. */
fun shortNumber(v: Double): String {
    if (abs(v) >= 999.5) {
        val unit = 10.0.pow(floor(log10(abs(v))) - 2)
        val digits = String.format(Locale.US, "%.0f", Math.round(abs(v) / unit) * unit)
        return (if (v < 0) "-" else "") + digits.dropLast(3).reversed().chunked(2).joinToString(",").reversed() + "," + digits.takeLast(3)
    }
    val places = when { abs(v) >= 100 -> 0; abs(v) >= 10 -> 1; abs(v) >= 1 -> 2; else -> 3 }
    val text = String.format(Locale.US, "%.${places}f", v)
    return (if ('.' in text) text.trimEnd('0').trimEnd('.') else text).let { if (it == "-0") "0" else it }
}

/** Exactly what was typed: 12 rather than 12.0. */
fun plainNumber(v: Double): String = if (v == Math.rint(v)) String.format(Locale.US, "%.0f", v) else java.math.BigDecimal.valueOf(v).stripTrailingZeros().toPlainString()

/** The same model in Python, to run in Colab or on a computer. The learner's words are put in as Python texts, never as code. */
fun pythonFor(table: OwnTable): String {
    fun text(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
    fun list(v: List<Double>) = v.chunked(10).joinToString(",\n     ") { part -> part.joinToString(", ", transform = ::plainNumber) }
    return """
        |from sklearn.linear_model import LinearRegression
        |from sklearn.model_selection import LeaveOneOut, cross_val_score
        |
        |x = [${list(table.rows.map { it.x })}]
        |y = [${list(table.rows.map { it.y })}]
        |X = [[value] for value in x]
        |
        |model = LinearRegression().fit(X, y)
        |print("Ek badhne par:", f"{model.coef_[0]:.6g}")
        |
        |galti = -cross_val_score(model, X, y, cv=LeaveOneOut(), scoring="neg_mean_absolute_error")
        |print("Ausat galti:", f"{galti.mean():.6g}")
        |
        |naya = ${plainNumber(table.rows.last().x)}
        |print(${text(table.yName)}, "ka andaza:", f"{model.predict([[naya]])[0]:.6g}")
    """.trimMargin()
}

/** The learner's tables, kept on the phone. */
class OwnTables(private val prefs: SharedPreferences) {
    var all by mutableStateOf(prefs.all.keys.filter { it.startsWith(KEY) }.mapNotNull { key ->
        runCatching { OwnTable.parse(key.removePrefix(KEY), JSONObject(prefs.getString(key, "")!!)) }.getOrNull()
    }.associateBy { it.id })
        private set

    /** Newest first. */
    val list get() = all.values.sortedByDescending { it.id }
    val full get() = all.size >= OwnTable.MOST_TABLES

    /** A new table, or null when a name is missing or there are too many. */
    fun create(name: String, x: String, y: String, rows: List<Entry>, now: Long, more: List<String> = emptyList(), yesNo: Boolean = false): OwnTable? {
        val names = (listOf(x, y) + more.take(OwnTable.MOST_COLUMNS - 1)).map(OwnTable::tidyName)
        if (full || names.any { it.isEmpty() }) return null
        // Ids sort by age.
        val id = generateSequence(now) { it + 1 }.map { it.toString().padStart(15, '0') }.first { it !in all }
        return OwnTable(id, OwnTable.tidyName(name).ifEmpty { "Meri table" }, names[0], names[1], rows.take(OwnTable.MOST_ROWS), names.drop(2), yesNo).also(::store)
    }

    /** A copy of a sample to work with, or the untouched copy that is already there. */
    fun copyOf(sample: OwnTable) = all.values.find { it.copy(id = sample.id) == sample }

    fun setRows(id: String, rows: List<Entry>) { all[id]?.let { store(it.copy(rows = rows.take(OwnTable.MOST_ROWS))) } }

    fun forget(id: String) {
        all = all - id
        prefs.edit().remove(KEY + id).apply()
    }

    fun restore(tables: Map<String, OwnTable>) = tables.values.forEach(::store)

    private fun store(table: OwnTable) {
        all = all + (table.id to table)
        prefs.edit().putString(KEY + table.id, table.toJson().toString()).apply()
    }

    private companion object { const val KEY = "table/" }
}
