package org.navgurukul.mllab

import java.util.Locale
import kotlin.math.sqrt

/** One decimal in 0-9 digits, like the code on screen, even on a phone set to Marathi or Bangla. */
fun Double.oneDecimal(): String = String.format(Locale.US, "%.1f", this)

/** An error for the screen. Learner code can draw any line, so it can be too big to show as a number. */
fun errorText(error: Double) = if (error < 100_000) error.oneDecimal() else "bahut bada"

/** The line y = slope * x + intercept. */
data class Line(val slope: Double, val intercept: Double) {
    fun at(x: Double) = slope * x + intercept
}

data class Points(val x: List<Double>, val y: List<Double>) {
    /** Mean squared error of [line] on these points. */
    fun mse(line: Line) = x.indices.sumOf { val d = y[it] - line.at(x[it]); d * d } / x.size

    /** The least-squares line, the same one scikit-learn's LinearRegression finds. */
    fun bestLine(): Line {
        val mx = x.average()
        val my = y.average()
        val slope = x.indices.sumOf { (x[it] - mx) * (y[it] - my) } / x.sumOf { (it - mx) * (it - mx) }
        return Line(slope, my - slope * mx)
    }

    /**
     * The least-squares curve a + b x + c x², as polynomial regression of degree 2 finds it.
     * Works on x scaled to mean 0 and spread 1, so big x values do not spoil the sums.
     */
    fun bestCurve(): (Double) -> Double {
        val mx = x.average()
        val spread = sqrt(x.sumOf { (it - mx) * (it - mx) } / x.size).takeIf { it > 0 } ?: 1.0
        val z = x.map { (it - mx) / spread }
        // Normal equations for [1, z, z²], solved by elimination.
        val m = Array(3) { r -> DoubleArray(4) { c -> if (c < 3) z.sumOf { Math.pow(it, (r + c).toDouble()) } else z.indices.sumOf { Math.pow(z[it], r.toDouble()) * y[it] } } }
        for (i in 0 until 3) {
            val pivot = (i until 3).maxByOrNull { kotlin.math.abs(m[it][i]) }!!
            m[i] = m[pivot].also { m[pivot] = m[i] }
            if (kotlin.math.abs(m[i][i]) < 1e-12) return bestLine().let { line -> { v: Double -> line.at(v) } }
            for (r in 0 until 3) if (r != i) {
                val f = m[r][i] / m[i][i]
                for (c in i until 4) m[r][c] -= f * m[i][c]
            }
        }
        val (a, b, c) = List(3) { m[it][3] / m[it][it] }
        return { v: Double -> ((v - mx) / spread).let { a + b * it + c * it * it } }
    }

    /**
     * One gradient descent step on the MSE. Works on x scaled to mean 0 and spread 1 (as real projects do),
     * because raw sizes in the thousands need an uselessly small learning rate.
     */
    fun descend(line: Line, rate: Double = 0.1): Line {
        val mx = x.average()
        val spread = sqrt(x.sumOf { (it - mx) * (it - mx) } / x.size)
        val w = line.slope * spread
        val b = line.at(mx)
        val z = x.map { (it - mx) / spread }
        val miss = z.indices.map { w * z[it] + b - y[it] }
        val newW = w - rate * 2 * z.indices.sumOf { miss[it] * z[it] } / x.size
        val newB = b - rate * 2 * miss.average()
        return Line(newW / spread, newB - newW / spread * mx)
    }
}
