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

    /** Mean squared error of any model on these points. */
    fun mse(model: (Double) -> Double) = x.indices.sumOf { val d = y[it] - model(x[it]); d * d } / x.size

    /**
     * The least-squares polynomial, as PolynomialFeatures(degree) with LinearRegression finds it. Built from polynomials
     * that do not overlap on these points (Forsythe's method), so high degrees stay exact.
     */
    fun bestFit(degree: Int): (Double) -> Double {
        val mx = x.average()
        val spread = sqrt(x.sumOf { (it - mx) * (it - mx) } / x.size).takeIf { it > 0 } ?: 1.0
        val z = x.map { (it - mx) / spread }
        val a = mutableListOf<Double>()
        val b = mutableListOf<Double>()
        val weight = mutableListOf<Double>()
        var before = List(z.size) { 0.0 }
        var now = List(z.size) { 1.0 }
        var normBefore = 1.0
        for (j in 0..degree) {
            val norm = now.sumOf { it * it }
            if (norm < 1e-9) break // fewer different x than the degree needs
            weight += now.indices.sumOf { now[it] * y[it] } / norm
            a += now.indices.sumOf { z[it] * now[it] * now[it] } / norm
            b += if (j == 0) 0.0 else norm / normBefore
            val next = z.indices.map { (z[it] - a[j]) * now[it] - b[j] * before[it] }
            before = now
            now = next
            normBefore = norm
        }
        return { v ->
            val u = (v - mx) / spread
            var p0 = 0.0
            var p1 = 1.0
            var sum = 0.0
            weight.indices.forEach { j ->
                sum += weight[j] * p1
                val p2 = (u - a[j]) * p1 - b[j] * p0
                p0 = p1
                p1 = p2
            }
            sum
        }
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
