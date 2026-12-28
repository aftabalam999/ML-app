package org.navgurukul.mllab

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sqrt

// "Apna data" with several columns to look at, or with yes or no as the answer. One column and a number stay with the line in OwnData.kt.

/** Solves a * x = b for a small table with a clear answer (Gauss, biggest pivot first). */
private fun solve(a: Array<DoubleArray>, b: DoubleArray): DoubleArray {
    val n = b.size
    val m = Array(n) { i -> a[i] + b[i] }
    for (c in 0 until n) {
        val top = (c until n).maxBy { abs(m[it][c]) }
        m[c] = m[top].also { m[top] = m[c] }
        for (r in 0 until n) if (r != c) {
            val by = m[r][c] / m[c][c]
            for (k in c..n) m[r][k] -= by * m[c][k]
        }
    }
    return DoubleArray(n) { m[it][n] / m[it][it] }
}

private fun chance(z: Double) = 1 / (1 + exp(-z))

/**
 * What was learned: [base] + the sum of [weights] times each column, brought to mean 0 and spread 1 first, so that rupees and
 * days can be compared. For yes or no that sum goes through the S-curve. The same as scikit-learn's StandardScaler with
 * Ridge(alpha=1) or LogisticRegression(): both keep weights small, which holds columns that say the same thing in check.
 */
class WideModel private constructor(private val yesNo: Boolean, private val means: List<Double>, private val spreads: List<Double>, val base: Double, val weights: List<Double>) {
    private fun sum(x: List<Double>) = base + weights.indices.sumOf { weights[it] * (x[it] - means[it]) / spreads[it] }
    /** The number, or for yes or no the chance of yes. */
    fun at(x: List<Double>) = if (yesNo) chance(sum(x)) else sum(x)

    companion object {
        fun learn(rows: List<Entry>, yesNo: Boolean): WideModel {
            val n = rows.size
            val p = rows[0].xs.size
            val means = List(p) { c -> rows.sumOf { it.xs[c] } / n }
            val spreads = List(p) { c -> sqrt(rows.sumOf { (it.xs[c] - means[c]) * (it.xs[c] - means[c]) } / n).takeIf { it > 1e-12 * max(1.0, abs(means[c])) } ?: 1.0 }
            val z = rows.map { r -> DoubleArray(p) { (r.xs[it] - means[it]) / spreads[it] } }
            if (!yesNo) {
                val mean = rows.sumOf { it.y } / n
                val a = Array(p) { i -> DoubleArray(p) { j -> z.sumOf { it[i] * it[j] } + if (i == j) 1.0 else 0.0 } }
                val w = solve(a, DoubleArray(p) { i -> z.indices.sumOf { z[it][i] * (rows[it].y - mean) } })
                return WideModel(false, means, spreads, mean, w.toList())
            }
            // Newton's steps on the log loss plus half the squared weights. Place 0 is the base, which is not held back.
            var w = DoubleArray(p + 1)
            fun loss(v: DoubleArray) = z.indices.sumOf { i ->
                val s = v[0] + (0 until p).sumOf { v[it + 1] * z[i][it] }
                val away = if (rows[i].y > 0.5) -s else s
                if (away > 0) away + Math.log1p(exp(-away)) else Math.log1p(exp(away))
            } + (1..p).sumOf { v[it] * v[it] } / 2
            for (round in 1..60) {
                val chances = z.map { r -> chance(w[0] + (0 until p).sumOf { w[it + 1] * r[it] }) }
                fun x(i: Int, c: Int) = if (c == 0) 1.0 else z[i][c - 1]
                val slope = DoubleArray(p + 1) { c -> z.indices.sumOf { (chances[it] - rows[it].y) * x(it, c) } + if (c > 0) w[c] else 0.0 }
                val bend = Array(p + 1) { a -> DoubleArray(p + 1) { b -> z.indices.sumOf { chances[it] * (1 - chances[it]) * x(it, a) * x(it, b) } + if (a == b) (if (a > 0) 1.0 else 1e-9) else 0.0 } }
                val step = solve(bend, slope)
                // A whole step can overshoot far from the answer: halve it until it helps.
                val now = loss(w)
                var size = 1.0
                var next = w
                while (size > 1e-6) {
                    val tried = DoubleArray(p + 1) { w[it] - size * step[it] }
                    if (loss(tried) <= now) { next = tried; break }
                    size /= 2
                }
                val moved = next.indices.maxOf { abs(next[it] - w[it]) }
                w = next
                if (moved < 1e-10) break
            }
            return WideModel(true, means, spreads, w[0], w.drop(1))
        }
    }
}

/** What a wide table can teach. */
sealed interface WideStudy {
    /** [rows] more different rows are needed. */
    data class TooLittle(val rows: Int) : WideStudy
    /** Too few rows of one answer: [more] more of yes ([yes]) or of no are needed. */
    data class OneSided(val yes: Boolean, val more: Int) : WideStudy
    /** Every number to predict is the same. */
    data object AllSame : WideStudy

    /**
     * [miss] is judged on rows the model did not see, each left out once. For a number it is the average miss, and [guess]
     * the same for always saying the average. For yes or no they count wrong answers out of all rows, and [guess] is for always
     * giving the commoner answer. [strongest] is the place of the column that weighs most. [still]: columns that never change.
     */
    data class Learned(
        val model: WideModel, val miss: Double, val guess: Double, val verdict: Study.Verdict, val few: Boolean, val strongest: Int,
        val still: List<Int>, val repeated: Boolean, private val ranges: List<Pair<Double, Double>>, private val floor: Boolean,
    ) : WideStudy {
        /** Places of columns whose value lies outside the learner's data. */
        fun outside(x: List<Double>) = x.indices.filter { x[it] < ranges[it].first || x[it] > ranges[it].second }
        fun range(column: Int) = ranges[column]
        fun impossible(answer: Double) = floor && answer < 0
    }

    companion object {
        const val FEWEST_EACH = 4
        fun needed(columns: Int) = max(8, 4 * columns)

        fun of(table: OwnTable): WideStudy {
            val rows = table.rows
            val columns = table.xNames.size
            val different = rows.toSet().size
            if (different < needed(columns)) return TooLittle(needed(columns) - different)
            if (table.yesNo) {
                for (yes in listOf(true, false)) rows.count { (it.y > 0.5) == yes }.let { if (it < FEWEST_EACH) return OneSided(yes, FEWEST_EACH - it) }
            } else if (rows.all { it.y == rows[0].y }) return AllSame
            val model = WideModel.learn(rows, table.yesNo)
            val said = rows.indices.map { i -> WideModel.learn(rows.filterIndexed { k, _ -> k != i }, table.yesNo).at(rows[i].xs) }
            val miss: Double
            val guess: Double
            val verdict: Study.Verdict
            if (table.yesNo) {
                val rare = rows.count { it.y > 0.5 }.let { minOf(it, rows.size - it) }.toDouble()
                miss = rows.indices.count { (said[it] > 0.5) != (rows[it].y > 0.5) }.toDouble()
                guess = rare
                // Counts jump about when there are few: the gain must be big against their usual swing too.
                val gain = (rare - miss) / sqrt(rare)
                verdict = if (miss <= rare * 0.5 && gain >= 1.9) Study.Verdict.GOOD else if (miss <= rare * 0.75 && gain >= 1.2) Study.Verdict.SOME else Study.Verdict.NONE
            } else {
                miss = rows.indices.map { abs(said[it] - rows[it].y) }.average()
                guess = rows.indices.map { i -> abs((rows.sumOf { it.y } - rows[i].y) / (rows.size - 1) - rows[i].y) }.average()
                verdict = if (miss <= guess * 0.6) Study.Verdict.GOOD else if (miss <= guess * 0.85) Study.Verdict.SOME else Study.Verdict.NONE
            }
            val ranges = List(columns) { c -> rows.minOf { it.xs[c] } to rows.maxOf { it.xs[c] } }
            return Learned(
                model, miss, guess, verdict, few = different < needed(columns) + 8, strongest = model.weights.indices.maxBy { abs(model.weights[it]) },
                still = ranges.indices.filter { ranges[it].first == ranges[it].second }, repeated = (rows.size - different) * 3 >= rows.size, ranges, floor = !table.yesNo && rows.all { it.y >= 0 },
            )
        }
    }
}

/** Rows of pasted text with [columns] numbers and then the answer; the others are counted in [skipped], never guessed at. */
data class PastedWide(val rows: List<Entry>, val skipped: Int) {
    companion object {
        /** Yes or no as people write it. */
        fun truth(text: String): Double? = when (text.trim().lowercase()) {
            "haan", "han", "ha", "yes", "y", "1", "true", "हाँ", "हां" -> 1.0
            "nahi", "nahin", "na", "no", "n", "0", "false", "नहीं", "नही" -> 0.0
            else -> null
        }

        fun read(text: String, columns: Int, yesNo: Boolean): PastedWide {
            fun row(cells: List<String>): Entry? {
                if (cells.size < columns + 1) return null
                val x = cells.take(columns).map { OwnTable.number(it) ?: return null }
                val y = (if (yesNo) truth(cells[columns]) else OwnTable.number(cells[columns])) ?: return null
                return Entry(x[0], y, x.drop(1))
            }
            fun read(line: String): Entry? {
                // A spreadsheet's tabs keep the place of empty cells too. Otherwise only what makes exactly the right number of cells.
                listOf('\t', ';').firstOrNull { it in line }?.let { by -> return row(line.split(by)) }
                return listOf(",\\s+", "\\s+", ",").firstNotNullOfOrNull { by -> line.trim().split(Regex(by)).takeIf { it.size == columns + 1 }?.let(::row) }
            }
            val lines = text.lines().filter { it.isNotBlank() }
            val head = lines.firstOrNull()?.let { l -> read(l) == null && l.none(Char::isDigit) } == true
            val body = if (head) lines.drop(1) else lines
            val rows = body.mapNotNull(::read)
            return PastedWide(rows, body.size - rows.size)
        }
    }
}

/** Made-up wide tables to try and to change. */
val WIDE_SAMPLES = listOf(
    OwnTable(
        "sample-grahak", "Grahak wapas aayega?", "Kitne din pehle aaya tha", "Wapas aaya",
        listOf(
            listOf(3, 12, 1), listOf(5, 9, 1), listOf(40, 2, 0), listOf(8, 7, 1), listOf(60, 1, 0), listOf(12, 10, 1), listOf(25, 3, 0), listOf(30, 8, 1), listOf(50, 4, 0), listOf(7, 2, 1),
            listOf(35, 1, 0), listOf(18, 6, 1), listOf(45, 6, 0), listOf(22, 2, 0), listOf(10, 4, 1), listOf(55, 3, 0), listOf(15, 1, 0), listOf(28, 5, 1), listOf(38, 9, 0), listOf(4, 3, 1),
        ).map { (d, k, y) -> Entry(d.toDouble(), y.toDouble(), listOf(k.toDouble())) },
        listOf("Ab tak kitni baar aaya"), yesNo = true,
    ),
    OwnTable(
        "sample-kiraya", "Kamre ka kiraya", "Size (sq ft)", "Kiraya",
        listOf(
            listOf(200, 2, 6500), listOf(250, 5, 6200), listOf(300, 1, 9800), listOf(350, 8, 6900), listOf(400, 3, 10600), listOf(280, 6, 6100), listOf(500, 4, 12100), listOf(450, 10, 8300),
            listOf(220, 1, 7900), listOf(600, 6, 13200), listOf(320, 3, 8700), listOf(380, 7, 8000), listOf(550, 2, 14600), listOf(260, 9, 4600), listOf(480, 5, 11000),
        ).map { (s, d, k) -> Entry(s.toDouble(), k.toDouble(), listOf(d.toDouble())) },
        listOf("Station se door (km)"),
    ),
)

/** The same wide model in Python. The learner's words are put in as Python texts, never as code. */
fun widePythonFor(table: OwnTable): String {
    fun text(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
    val rows = table.rows.joinToString(",\n     ") { r -> r.xs.joinToString(", ", "[", "]", transform = ::plainNumber) }
    val answers = table.rows.chunked(10).joinToString(",\n     ") { part -> part.joinToString(", ") { plainNumber(it.y) } }
    val last = table.rows.last().xs.joinToString(", ", transform = ::plainNumber)
    val model = if (table.yesNo) "LogisticRegression" else "Ridge"
    return """
        |from sklearn.linear_model import $model
        |from sklearn.model_selection import LeaveOneOut, cross_val_${if (table.yesNo) "predict" else "score"}
        |from sklearn.pipeline import make_pipeline
        |from sklearn.preprocessing import StandardScaler
        |
        |columns = [${table.xNames.joinToString(", ", transform = ::text)}]
        |X = [$rows]
        |y = [$answers]${if (table.yesNo) "  # 1 = haan, 0 = nahi" else ""}
        |
        |model = make_pipeline(StandardScaler(), $model())
        |model.fit(X, y)
        |wazan = model[-1].coef_.ravel()
        |for column, w in zip(columns, wazan):
        |    print(column, round(float(w), 3))
        |
    """.trimMargin() + if (table.yesNo) """
        |bola = cross_val_predict(model, X, y, cv=LeaveOneOut())
        |galti = sum(a != b for a, b in zip(bola, y))
        |print("Galat jawab:", galti, "/", len(y))
        |
        |naya = [$last]
        |andaza = model.predict_proba([naya])[0][1]
        |print(${text(table.yName)}, "haan ki sambhavna:", round(float(andaza), 3))
    """.trimMargin() else """
        |galti = -cross_val_score(model, X, y, cv=LeaveOneOut(), scoring="neg_mean_absolute_error").mean()
        |print("Ausat galti:", round(float(galti), 3))
        |
        |naya = [$last]
        |andaza = model.predict([naya])[0]
        |print(${text(table.yName)}, "ka andaza:", round(float(andaza), 3))
    """.trimMargin()
}
