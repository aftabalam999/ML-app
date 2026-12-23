package org.navgurukul.mllab

import org.json.JSONArray
import org.json.JSONObject

data class Cell(val id: String, val title: String, val text: String, val code: String, val watch: String? = null)

data class Lesson(val title: String, val points: Points, val cells: List<Cell>, val challenge: Cell, val predictFor: Double, val json: String) {
    /** Worked out from the data, never typed. */
    val challengeAnswer get() = points.bestLine().at(predictFor)

    companion object {
        fun parse(json: String): Lesson {
            val root = JSONObject(json)
            val data = root.getJSONObject("data")
            val challenge = root.getJSONObject("challenge")
            return Lesson(
                title = root.getString("title"),
                points = Points(data.getJSONArray("sizes").doubles(), data.getJSONArray("prices").doubles()),
                cells = root.getJSONArray("cells").let { a -> List(a.length()) { cell(a.getJSONObject(it)) } },
                challenge = cell(challenge),
                predictFor = challenge.getDouble("predictFor"),
                json = json,
            )
        }

        private fun JSONArray.doubles() = List(length()) { getDouble(it) }
        private fun cell(o: JSONObject) =
            Cell(o.getString("id"), o.getString("title"), o.getString("text"), o.getString("code"), o.optString("watch").ifEmpty { null })
    }
}
