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

/** Which centre each dot is nearest to. */
fun Points.join(centers: List<Pair<Double, Double>>): List<Int> =
    x.indices.map { i -> centers.indices.minByOrNull { c -> val dx = x[i] - centers[c].first; val dy = y[i] - centers[c].second; dx * dx + dy * dy } ?: 0 }

/** Each centre moves to the middle of its dots; one without dots stays. */
fun Points.move(centers: List<Pair<Double, Double>>, groups: List<Int>): List<Pair<Double, Double>> = centers.mapIndexed { c, old ->
    val mine = x.indices.filter { groups[it] == c }
    if (mine.isEmpty()) old else mine.map { x[it] }.average() to mine.map { y[it] }.average()
}

/** Group of each dot by DBSCAN, -1 for the ones in no crowd. Same rules and order as scikit-learn: a dot counts as its own neighbour. */
fun Points.dbscan(reach: Double, minSamples: Int): List<Int> {
    val near = x.indices.map { i -> x.indices.filter { j -> val dx = x[i] - x[j]; val dy = y[i] - y[j]; dx * dx + dy * dy <= reach * reach } }
    val label = IntArray(x.size) { -1 }
    var next = 0
    for (start in x.indices) {
        if (label[start] != -1 || near[start].size < minSamples) continue
        val open = ArrayDeque(listOf(start))
        label[start] = next
        while (open.isNotEmpty()) {
            val i = open.removeLast()
            if (near[i].size < minSamples) continue // on the edge of a crowd: joins it, but does not spread it
            for (j in near[i]) if (label[j] == -1) { label[j] = next; open += j }
        }
        next++
    }
    return label.toList()
}

/** Group of each leaf when only the joins up to [height] are made. Groups are numbered by their first leaf. */
fun Figure.Dendrogram.cut(height: Double): List<Int> {
    val parts = leaves.indices.map { listOf(it) }.toMutableList<List<Int>>()
    val group = IntArray(leaves.size) { it }
    joins.forEach { (a, b, h) ->
        parts += parts[a] + parts[b]
        if (h <= height) { val to = minOf(group[parts[a][0]], group[parts[b][0]]); parts.last().forEach { group[it] = to } }
    }
    val order = group.distinct()
    return group.map { order.indexOf(it) }
}

/** Share of the spread (0 to 1) that is left when all dots fall onto a line at [degrees]. */
fun Points.kept(degrees: Double): Double {
    val a = Math.toRadians(degrees)
    val mx = x.average()
    val my = y.average()
    val along = x.indices.sumOf { val d = (x[it] - mx) * Math.cos(a) + (y[it] - my) * Math.sin(a); d * d }
    return along / x.indices.sumOf { (x[it] - mx) * (x[it] - mx) + (y[it] - my) * (y[it] - my) }
}
