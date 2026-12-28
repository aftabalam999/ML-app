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

/** A decision tree on two numbers. [feature] 0 asks about x, 1 about y; at or below [at] goes to [low]. A leaf has no question. */
data class TreeNode(val answer: Int, val feature: Int = -1, val at: Double = 0.0, val low: TreeNode? = null, val high: TreeNode? = null) {
    fun answer(x: Double, y: Double): Int = if (low == null || high == null) answer else (if ((if (feature == 0) x else y) <= at) low else high).answer(x, y)
    val questions: Int get() = if (low == null || high == null) 0 else 1 + low.questions + high.questions
}

/** The tree scikit-learn's DecisionTreeClassifier(max_depth = [depth]) grows: each time the question that leaves both sides least mixed (Gini). */
fun Points.growTree(group: List<Int>, depth: Int, rows: List<Int> = x.indices.toList()): TreeNode {
    val ones = rows.count { group[it] == 1 }
    val leaf = TreeNode(if (ones * 2 > rows.size) 1 else 0)
    if (depth == 0 || ones == 0 || ones == rows.size) return leaf
    fun mixed(part: List<Int>) = part.count { group[it] == 1 }.toDouble().let { 2 * it * (part.size - it) / part.size }
    var best: Pair<Double, Pair<Int, Double>>? = null
    for (feature in 0..1) {
        val values = if (feature == 0) x else y
        rows.map { values[it] }.distinct().sorted().zipWithNext { a, b -> (a + b) / 2 }.forEach { at ->
            val (low, high) = rows.partition { values[it] <= at }
            val score = mixed(low) + mixed(high)
            if (best.let { it == null || score < it.first - 1e-9 }) best = score to (feature to at)
        }
    }
    val (feature, at) = best?.second ?: return leaf
    val (low, high) = rows.partition { (if (feature == 0) x else y)[it] <= at }
    return TreeNode(leaf.answer, feature, at, growTree(group, depth - 1, low), growTree(group, depth - 1, high))
}

/** The widest road of this [slope] with group 0 below and group 1 above: its middle line, and its height. Zero or less: no such road. */
fun Points.road(group: List<Int>, slope: Double): Pair<Line, Double> {
    fun rest(g: Int) = x.indices.filter { group[it] == g }.map { y[it] - slope * x[it] }
    val below = rest(0).max()
    val above = rest(1).min()
    return Line(slope, (below + above) / 2) to above - below
}

/** Slopes tried by gradient descent on the mean squared error, from 1, with the intercept already right. */
fun Points.slopeSteps(rate: Double, steps: Int): List<Double> {
    val b = bestLine().intercept
    return generateSequence(1.0) { w -> w - rate * 2 * x.indices.sumOf { (w * x[it] + b - y[it]) * x[it] } / x.size }.take(steps + 1).toList()
}

/** What one neuron sends on: from 0 to 1. */
fun neuron(x1: Double, x2: Double, w1: Double, w2: Double, b: Double) = 1 / (1 + Math.exp(-(w1 * x1 + w2 * x2 + b)))
