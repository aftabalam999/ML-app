package org.navgurukul.mllab

/** Places of the [k] dots nearest to [at], nearest first: what scikit-learn's KNeighborsClassifier uses on unscaled data. */
fun Points.nearest(k: Int, at: Pair<Double, Double>): List<Int> =
    x.indices.sortedBy { val dx = x[it] - at.first; val dy = y[it] - at.second; dx * dx + dy * dy }.take(k)

/** How a yes/no model did when everything scoring [threshold] or more is called "yes". */
data class Counts(val caught: Int, val missed: Int, val falseAlarm: Int, val rightlyLeft: Int) {
    /** Null when the model called nobody "yes": there is nothing to be right about. */
    val precision get() = if (caught + falseAlarm == 0) null else caught.toDouble() / (caught + falseAlarm)
    val recall get() = if (caught + missed == 0) null else caught.toDouble() / (caught + missed)

    companion object {
        fun of(scores: List<Double>, actual: List<Int>, threshold: Double): Counts {
            fun count(truth: Int, yes: Boolean) = scores.indices.count { actual[it] == truth && (scores[it] >= threshold) == yes }
            return Counts(count(1, true), count(1, false), count(0, true), count(0, false))
        }
    }
}
