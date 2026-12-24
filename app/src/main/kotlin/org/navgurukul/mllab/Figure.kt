package org.navgurukul.mllab

import org.json.JSONArray
import org.json.JSONObject

/** A picture inside a lesson card. The lesson file holds only its data; Figures.kt draws it. */
sealed interface Figure {
    /** Dots, coloured by [group] (0 or 1). [fit] is "line", "curve" (a square term too) or "": worked out from the dots. */
    data class Scatter(val points: Points, val group: List<Int>, val fit: String, val mark: Pair<Double, Double>?, val xLabel: String, val yLabel: String) : Figure
    data class Bars(val labels: List<String>, val values: List<Double>, val highlight: Int) : Figure
    data class Flow(val steps: List<String>) : Figure
    /** Rows of one bar cut into parts, such as train and test. A part's kind is "train", "test" or "rest". */
    data class Split(val rows: List<Row>) : Figure {
        data class Row(val label: String, val parts: List<Part>)
        data class Part(val size: Double, val kind: String, val text: String)
    }
    data class Table(val headers: List<String>, val rows: List<List<String>>, val mark: Int) : Figure
    data class Tree(val root: Node) : Figure {
        /** A question with a yes and a no branch, or an answer when both are null. */
        data class Node(val text: String, val yes: Node?, val no: Node?)
    }
    /** The S-shaped curve that turns a score into a probability. */
    data object Sigmoid : Figure

    // Pictures to play with (PlayGraphs.kt).
    /** Two groups of dots; the learner places a new one and picks K. [names] are the groups. */
    data class Knn(val points: Points, val group: List<Int>, val names: List<String>, val at: Pair<Double, Double>, val xLabel: String, val yLabel: String) : Figure
    /** Train and test dots; the learner picks the degree of the curve. */
    data class Degree(val train: Points, val test: Points) : Figure
    /** A model's scores and the truth (0 or 1); the learner moves the threshold. */
    data class Threshold(val scores: List<Double>, val actual: List<Int>) : Figure

    companion object {
        /** Null for a type this version of the app does not know, so newer lesson files do not break it. */
        fun parse(o: JSONObject): Figure? = when (o.optString("type")) {
            "scatter" -> Scatter(
                Points(o.getJSONArray("x").doubles(), o.getJSONArray("y").doubles()),
                o.optJSONArray("group")?.let { a -> List(a.length()) { a.getInt(it) } }.orEmpty(),
                o.optString("fit"), o.optJSONArray("mark")?.let { it.getDouble(0) to it.getDouble(1) }, o.optString("xLabel"), o.optString("yLabel"),
            ).takeIf { it.points.x.size == it.points.y.size && it.points.x.size >= 2 }
            "bars" -> Bars(o.getJSONArray("labels").strings(), o.getJSONArray("values").doubles(), o.optInt("highlight", -1)).takeIf { it.labels.size == it.values.size }
            "flow" -> Flow(o.getJSONArray("steps").strings())
            "split" -> Split(o.getJSONArray("rows").objects().map { r ->
                Split.Row(r.optString("label"), r.getJSONArray("parts").objects().map { Split.Part(it.getDouble("size"), it.optString("kind", "rest"), it.optString("text")) })
            })
            "table" -> Table(o.getJSONArray("headers").strings(), o.getJSONArray("rows").let { a -> List(a.length()) { a.getJSONArray(it).strings() } }, o.optInt("mark", -1))
            "tree" -> Tree(node(o.getJSONObject("root")))
            "sigmoid" -> Sigmoid
            "knn" -> Knn(
                Points(o.getJSONArray("x").doubles(), o.getJSONArray("y").doubles()), o.getJSONArray("group").doubles().map { it.toInt() }, o.getJSONArray("names").strings(),
                o.getJSONArray("mark").let { it.getDouble(0) to it.getDouble(1) }, o.optString("xLabel"), o.optString("yLabel"),
            )
            "degree" -> Degree(Points(o.getJSONArray("x").doubles(), o.getJSONArray("y").doubles()), Points(o.getJSONArray("testX").doubles(), o.getJSONArray("testY").doubles()))
            "threshold" -> Threshold(o.getJSONArray("scores").doubles(), o.getJSONArray("actual").doubles().map { it.toInt() })
            else -> null
        }

        private fun node(o: JSONObject): Tree.Node = Tree.Node(o.getString("text"), o.optJSONObject("yes")?.let(::node), o.optJSONObject("no")?.let(::node))
        private fun JSONArray.doubles() = List(length()) { getDouble(it) }
        private fun JSONArray.strings() = List(length()) { getString(it) }
        private fun JSONArray.objects() = List(length()) { getJSONObject(it) }
    }
}

/** One card of a lesson's Padho step. */
data class Card(val title: String, val text: String, val points: List<String>, val figure: Figure?, val caption: String)
