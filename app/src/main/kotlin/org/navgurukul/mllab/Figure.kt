package org.navgurukul.mllab

import org.json.JSONArray
import org.json.JSONObject

/** A picture inside a lesson card. The lesson file holds only its data; Figures.kt draws it. */
sealed interface Figure {
    /** Dots, coloured by [group] (0 to 4, or -1 for "in no group"). [fit] is "line", "curve" (a square term too) or "": worked out from the dots. */
    data class Scatter(
        val points: Points, val group: List<Int>, val fit: String, val mark: Pair<Double, Double>?, val xLabel: String, val yLabel: String,
        /** A line given by the lesson instead of the best one. */
        val line: Line? = null,
        /** Also draw each dot's distance from the line: "" (no), "miss" or "square". */
        val misses: String = "",
        /** Half the height of a coloured road along the line, or 0. */
        val band: Double = 0.0,
        /** An upright line that cuts the picture in two, as a tree's question does. */
        val cutX: Double? = null,
        /** Names of group 0 and 1, shown under the picture. */
        val names: List<String> = emptyList(),
        /** Middles of groups, drawn as crosses. */
        val centers: List<Pair<Double, Double>> = emptyList(),
        /** Tilted ovals: middle x, y and the ends of two axes from the middle (dx, dy, dx, dy). */
        val ovals: List<List<Double>> = emptyList(),
        /** From x, y to x, y. */
        val arrows: List<List<Double>> = emptyList(),
    ) : Figure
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

    // Words shown as pictures (Visuals.kt). An icon is a name from Icons.kt.
    /** A small comic: numbered panels, each with one to three icons and a few words. */
    data class Story(val panels: List<Panel>, val numbered: Boolean) : Figure {
        /** [join] goes between the icons: "arrow", "plus", "not" or "". */
        data class Panel(val icons: List<String>, val join: String, val text: String)
    }
    /** Two things side by side. [good]: 1 for a tick, -1 for a cross, 0 for neither. */
    data class Compare(val sides: List<Side>) : Figure {
        data class Side(val title: String, val icon: String, val good: Int, val lines: List<String>)
    }
    /** A formula in coloured blocks, each with its meaning below. A part without a label is a sign such as + or =. */
    data class Formula(val parts: List<Pair<String, String>>) : Figure
    /** Values in boxes behind a name tag, as Python keeps them. */
    data class Boxes(val rows: List<Row>) : Figure {
        data class Row(val name: String, val cells: List<String>, val tops: List<String>, val mark: Int)
    }
    /** Code line by line, each with what it does. */
    data class CodeNotes(val rows: List<Pair<String, String>>) : Figure
    /** Curves over the same x, with optional dots and marked places on them. */
    data class Lines(val x: List<Double>, val curves: List<Pair<String, List<Double>>>, val dots: Points?, val marks: List<Pair<Double, Double>>, val xLabel: String, val yLabel: String, val low: Double?, val high: Double?) : Figure
    /** Layers of neurons, joined. */
    data class Network(val layers: List<Int>, val names: List<String>) : Figure
    /** A crowd: so many icons of each kind. */
    data class Crowd(val icon: String, val groups: List<Pair<Int, String>>) : Figure
    /** How to remember the lesson: one line to say aloud, and what each piece of it stands for. */
    data class Trick(val icon: String, val say: String, val parts: List<Pair<String, String>>) : Figure

    /** Small grey photos side by side, such as handwritten digits. Values run from 0 to [top]. */
    data class Pixels(val photos: List<Pair<String, List<List<Double>>>>, val top: Double) : Figure
    /** A table whose cells are darker for bigger numbers. */
    data class Heat(val headers: List<String>, val rows: List<Pair<String, List<Double>>>) : Figure

    /**
     * The little world of reinforcement learning, drawn as tiles. [map] rows hold S start, G treasure, X pit, # wall and . floor.
     * On a tile: a number from [values], an arrow (^ v < >) from [arrows], a dot if it is on the [path], the [robot].
     */
    data class Grid(val map: List<String>, val values: List<List<Double?>>, val arrows: List<String>, val path: List<Pair<Int, Int>>, val robot: Pair<Int, Int>?) : Figure

    // Pictures to play with (PlayGraphs.kt, PlayWorlds.kt).
    /** The same world learning in front of the learner: "value" spreads values, "q" plays games. */
    data class GridPlay(val map: List<String>, val mode: String) : Figure
    /** Slot machines with hidden [chances]; the learner decides which to play. */
    data class Bandit(val chances: List<Double>) : Figure
    /** What a prize of [prize] is worth now, by how many steps away it is; the learner changes gamma. */
    data class Discount(val prize: Double) : Figure
    /** K-Means one step at a time. */
    data class KMeans(val points: Points, val xLabel: String, val yLabel: String) : Figure
    /** DBSCAN; the learner changes how far each dot reaches. [reach] lists the choices. */
    data class Dbscan(val points: Points, val reach: List<Double>, val minSamples: Int) : Figure
    /** A tree of joins; the learner cuts it at some height. [joins]: the two parts (leaves first, then earlier joins) and the height. */
    data class Dendrogram(val leaves: List<String>, val joins: List<Triple<Int, Int, Double>>) : Figure
    /** The learner turns the line onto which all dots fall, looking for the widest spread. */
    data class Pca(val points: Points, val xLabel: String, val yLabel: String) : Figure
    /** Two groups of dots; the learner places a new one and picks K. [names] are the groups. */
    data class Knn(val points: Points, val group: List<Int>, val names: List<String>, val at: Pair<Double, Double>, val xLabel: String, val yLabel: String) : Figure
    /** Two groups of dots; the learner picks how many questions deep the tree may go. */
    data class TreePlay(val points: Points, val group: List<Int>, val names: List<String>, val xLabel: String, val yLabel: String) : Figure
    /** Two groups, 0 below and 1 above; the learner tilts the road between them. [slopes] lists the choices. */
    data class Road(val points: Points, val group: List<Int>, val names: List<String>, val slopes: List<Double>, val xLabel: String, val yLabel: String) : Figure
    /** The valley of the error over the slope of a line through these points; the learner picks the learning rate and takes steps. */
    data class Valley(val points: Points, val rates: List<Double>) : Figure
    /** One neuron with two inputs; the learner turns its weights to tell the two groups apart. */
    data class Neuron(val points: Points, val group: List<Int>, val names: List<String>, val xLabel: String, val yLabel: String) : Figure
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
                o.optJSONArray("line")?.let { Line(it.getDouble(0), it.getDouble(1)) }, o.optString("misses"), o.optDouble("band", 0.0),
                o.optDouble("cutX").takeIf { it.isFinite() }, o.optJSONArray("names")?.strings().orEmpty(),
                o.optJSONArray("centers")?.rows().orEmpty().map { it[0] to it[1] }, o.optJSONArray("ovals")?.rows().orEmpty(), o.optJSONArray("arrows")?.rows().orEmpty(),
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
            "story" -> Story(o.getJSONArray("panels").objects().map { Story.Panel(it.getJSONArray("icons").strings(), it.optString("join"), it.getString("text")) }, o.optBoolean("numbered"))
            "compare" -> Compare(o.getJSONArray("sides").objects().map { Compare.Side(it.getString("title"), it.getString("icon"), it.optInt("good"), it.getJSONArray("lines").strings()) })
            "formula" -> Formula(o.getJSONArray("parts").pairs())
            "boxes" -> Boxes(o.getJSONArray("rows").objects().map { Boxes.Row(it.optString("name"), it.getJSONArray("cells").strings(), it.optJSONArray("tops")?.strings().orEmpty(), it.optInt("mark", -1)) })
            "code" -> CodeNotes(o.getJSONArray("rows").pairs())
            "lines" -> Lines(
                o.getJSONArray("x").doubles(), o.getJSONArray("curves").objects().map { it.optString("name") to it.getJSONArray("y").doubles() },
                o.optJSONArray("dotX")?.let { Points(it.doubles(), o.getJSONArray("dotY").doubles()) },
                o.optJSONArray("marks")?.let { a -> List(a.length()) { a.getJSONArray(it).let { m -> m.getDouble(0) to m.getDouble(1) } } }.orEmpty(),
                o.optString("xLabel"), o.optString("yLabel"), o.optDouble("low").takeIf { it.isFinite() }, o.optDouble("high").takeIf { it.isFinite() },
            )
            "network" -> Network(o.getJSONArray("layers").doubles().map { it.toInt() }, o.getJSONArray("names").strings())
            "crowd" -> Crowd(o.getString("icon"), o.getJSONArray("groups").pairs().map { (count, name) -> count.toInt() to name })
            "trick" -> Trick(o.getString("icon"), o.getString("say"), o.getJSONArray("parts").pairs())
            "degree" -> Degree(Points(o.getJSONArray("x").doubles(), o.getJSONArray("y").doubles()), Points(o.getJSONArray("testX").doubles(), o.getJSONArray("testY").doubles()))
            "grid" -> Grid(
                o.getJSONArray("map").strings(),
                o.optJSONArray("values")?.let { a -> List(a.length()) { r -> a.getJSONArray(r).let { row -> List(row.length()) { c -> row.optDouble(c).takeIf { it.isFinite() } } } } }.orEmpty(),
                o.optJSONArray("arrows")?.strings().orEmpty(), o.optJSONArray("path")?.rows().orEmpty().map { it[0].toInt() to it[1].toInt() },
                o.optJSONArray("robot")?.let { it.getInt(0) to it.getInt(1) },
            )
            "gridplay" -> GridPlay(o.getJSONArray("map").strings(), o.getString("mode"))
            "bandit" -> Bandit(o.getJSONArray("chances").doubles())
            "discount" -> Discount(o.getDouble("prize"))
            "pixels" -> Pixels(o.getJSONArray("photos").objects().map { it.optString("name") to it.getJSONArray("rows").rows() }, o.getDouble("top"))
            "heat" -> Heat(o.getJSONArray("headers").strings(), o.getJSONArray("rows").objects().map { it.getString("name") to it.getJSONArray("values").doubles() })
            "kmeans" -> KMeans(Points(o.getJSONArray("x").doubles(), o.getJSONArray("y").doubles()), o.optString("xLabel"), o.optString("yLabel"))
            "dbscan" -> Dbscan(Points(o.getJSONArray("x").doubles(), o.getJSONArray("y").doubles()), o.getJSONArray("reach").doubles(), o.getInt("minSamples"))
            "dendrogram" -> Dendrogram(o.getJSONArray("leaves").strings(), o.getJSONArray("joins").rows().map { Triple(it[0].toInt(), it[1].toInt(), it[2]) })
            "pca" -> Pca(Points(o.getJSONArray("x").doubles(), o.getJSONArray("y").doubles()), o.optString("xLabel"), o.optString("yLabel"))
            "treeplay" -> TreePlay(points(o), groups(o), o.getJSONArray("names").strings(), o.optString("xLabel"), o.optString("yLabel"))
            "road" -> Road(points(o), groups(o), o.getJSONArray("names").strings(), o.getJSONArray("slopes").doubles(), o.optString("xLabel"), o.optString("yLabel"))
            "valley" -> Valley(points(o), o.getJSONArray("rates").doubles())
            "neuron" -> Neuron(points(o), groups(o), o.getJSONArray("names").strings(), o.optString("xLabel"), o.optString("yLabel"))
            "threshold" -> Threshold(o.getJSONArray("scores").doubles(), o.getJSONArray("actual").doubles().map { it.toInt() })
            else -> null
        }

        private fun node(o: JSONObject): Tree.Node = Tree.Node(o.getString("text"), o.optJSONObject("yes")?.let(::node), o.optJSONObject("no")?.let(::node))
        private fun points(o: JSONObject) = Points(o.getJSONArray("x").doubles(), o.getJSONArray("y").doubles())
        private fun groups(o: JSONObject) = o.getJSONArray("group").doubles().map { it.toInt() }
        private fun JSONArray.doubles() = List(length()) { getDouble(it) }
        private fun JSONArray.rows() = List(length()) { getJSONArray(it).doubles() }
        private fun JSONArray.pairs() = List(length()) { getJSONArray(it).let { p -> p.getString(0) to p.getString(1) } }
        private fun JSONArray.strings() = List(length()) { getString(it) }
        private fun JSONArray.objects() = List(length()) { getJSONObject(it) }
    }
}

/** One card of a lesson's Padho step. */
data class Card(val title: String, val text: String, val points: List<String>, val figure: Figure?, val caption: String)
