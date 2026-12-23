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
