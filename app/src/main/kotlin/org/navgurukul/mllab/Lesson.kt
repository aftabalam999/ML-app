package org.navgurukul.mllab

import org.json.JSONArray
import org.json.JSONObject

data class Cell(val id: String, val title: String, val text: String, val code: String, val watch: String? = null)

/** [answer] is written into the lesson file by tools/check_lessons.mjs, which runs the solution in real Python. */
data class Challenge(
    val cell: Cell, val answer: Double, val tolerance: Double,
    /** From a nudge to nearly the answer, opened one at a time. Code in them is between backticks. */
    val hints: List<String>,
    /** The last help: the lines of the solution that the starting code does not have. */
    val solution: String, val success: String,
)

fun newLines(code: String, solution: String): String =
    code.lines().toSet().let { old -> solution.lines().filter { it.isNotBlank() && it !in old } }.joinToString("\n")

/**
 * One lesson. [id] is a number that never changes and is never reused: saved code and progress are kept under it.
 * [points] is set only for lessons that use the house-price graph.
 */
data class Lesson(
    val id: Int, val slug: String, val title: String, val cards: List<Card>, val points: Points?,
    val quiz: List<Question>, val cells: List<Cell>, val challenge: Challenge, val pythonJson: String,
) {
    companion object {
        fun parse(slug: String, json: String): Lesson {
            val root = JSONObject(json)
            val data = root.optJSONObject("data") ?: JSONObject()
            val challenge = root.getJSONObject("challenge")
            return Lesson(
                id = root.getInt("id"),
                slug = slug,
                title = root.getString("title"),
                cards = root.optJSONArray("cards")?.let { a -> List(a.length()) { card(a.getJSONObject(it)) } }.orEmpty(),
                points = if (root.optString("visual") == "house") Points(data.getJSONArray("sizes").doubles(), data.getJSONArray("prices").doubles()) else null,
                quiz = root.optJSONArray("quiz")?.let { a ->
                    List(a.length()) { i ->
                        val q = a.getJSONObject(i)
                        Question(q.getString("text"), q.getJSONArray("options").let { o -> List(o.length()) { o.getString(it) } }, q.optString("why"))
                    }
                }.orEmpty(),
                cells = root.getJSONArray("cells").let { a -> List(a.length()) { cell(a.getJSONObject(it)) } },
                challenge = Challenge(
                    cell(challenge), challenge.getDouble("answer"), challenge.optDouble("tolerance", 0.5),
                    challenge.getJSONArray("hints").let { a -> List(a.length()) { a.getString(it) } },
                    newLines(challenge.getString("code"), challenge.getString("solution")), challenge.optString("success"),
                ),
                // Python gets only the data and files, not the solution.
                pythonJson = JSONObject().put("data", data).put("files", root.optJSONObject("files") ?: JSONObject()).toString(),
            )
        }

        private fun JSONArray.doubles() = List(length()) { getDouble(it) }
        private fun card(o: JSONObject) = Card(
            o.optString("title"), o.optString("text"),
            o.optJSONArray("points")?.let { a -> List(a.length()) { a.getString(it) } }.orEmpty(),
            o.optJSONObject("figure")?.let(Figure::parse), o.optString("caption"),
        )

        private fun cell(o: JSONObject) =
            Cell(o.getString("id"), o.getString("title"), o.getString("text"), o.getString("code"), o.optString("watch").ifEmpty { null })
    }
}

/**
 * Broken code to repair. It is kept as a lesson with only a challenge, so running, checking, hints and saved code work
 * as everywhere else. [wrong] bugs run and give a wrong answer; the others stop with an error.
 */
data class Bug(val lesson: Lesson, val wrong: Boolean) {
    companion object {
        fun parse(slug: String, json: String): Bug {
            val o = JSONObject(json)
            val cell = Cell("bug", o.getString("title"), o.getString("text"), o.getString("code"), o.getString("watch"))
            val challenge = Challenge(
                cell, o.getDouble("answer"), o.getDouble("tolerance"), o.getJSONArray("hints").let { a -> List(a.length()) { a.getString(it) } },
                // `fix` is for a repair that moves a line: the new lines alone would not show it.
                o.optString("fix").ifEmpty { newLines(o.getString("code"), o.getString("solution")) }, o.getString("why"),
            )
            return Bug(Lesson(o.getInt("id"), slug, o.getString("title"), emptyList(), null, emptyList(), emptyList(), challenge, "{\"data\":{}}"), o.getString("kind") == "wrong")
        }
    }
}

data class BugGroup(val title: String, val text: String, val bugs: List<Bug>)

data class Section(val title: String, val lessons: List<Lesson>)

data class Track(val id: String, val title: String, val text: String, val sections: List<Section>) {
    val lessons = sections.flatMap { it.lessons }
}

/** Everything the app teaches, in order. Read from assets/courses.json and assets/lessons/, and the bugs from assets/bugs.json and assets/bugs/. */
class Catalog(val tracks: List<Track>, val bugs: List<BugGroup> = emptyList(), val decks: List<Deck> = emptyList()) {
    val lessons = tracks.flatMap { it.lessons }
    /** Lessons and bugs: all that has an id, saved code and a challenge to solve. */
    val solvable = lessons + bugs.flatMap { g -> g.bugs.map { it.lesson } }
    fun trackOf(lesson: Lesson) = tracks.first { lesson in it.lessons }

    /**
     * How many of [lessons] are behind a learner who has [done] these. "Pehla code" came later than the rest of its track:
     * when it is the only one missing, a learner who can do the others does not need it.
     */
    fun finished(lessons: List<Lesson>, done: Set<Int>): Int {
        val missing = lessons.filter { it.id !in done }
        return lessons.size - if (missing.size == 1 && missing[0].slug == "py-start" && lessons.size > 1) 0 else missing.size
    }

    /** The next lesson of the same track, or null after the last one. */
    fun after(lesson: Lesson): Lesson? = trackOf(lesson).lessons.let { it.getOrNull(it.indexOf(lesson) + 1) }

    companion object {
        fun parse(json: String, read: (path: String) -> String): Catalog {
            val tracks = JSONObject(json).getJSONArray("tracks")
            val groups = JSONObject(read("bugs.json")).getJSONArray("groups")
            val bugs = List(groups.length()) { g ->
                val group = groups.getJSONObject(g)
                val slugs = group.getJSONArray("bugs")
                BugGroup(group.getString("title"), group.getString("text"), List(slugs.length()) { slugs.getString(it).let { slug -> Bug.parse(slug, read("bugs/$slug.json")) } })
            }
            val all = List(tracks.length()) { t ->
                val track = tracks.getJSONObject(t)
                val sections = track.getJSONArray("sections")
                Track(track.getString("id"), track.getString("title"), track.getString("text"), List(sections.length()) { s ->
                    val section = sections.getJSONObject(s)
                    val slugs = section.getJSONArray("lessons")
                    Section(section.getString("title"), List(slugs.length()) { slugs.getString(it).let { slug -> Lesson.parse(slug, read("lessons/$slug.json")) } })
                })
            }
            val lessons = all.flatMap { it.lessons }.associateBy { it.slug }
            val decks = JSONObject(json).optJSONArray("decks")
            return Catalog(all, bugs, List(decks?.length() ?: 0) { Deck.parse(read("decks/${decks!!.getString(it)}.json"), lessons) })
        }
    }
}
