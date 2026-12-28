package org.navgurukul.mllab

import org.json.JSONArray
import org.json.JSONObject

/** All of a learner's work in one file they keep themselves, so a new phone or a reinstall does not lose it. */
data class Backup(
    val done: Set<Int> = emptySet(), val days: Set<Int> = emptySet(), val badges: Set<String> = emptySet(),
    val quiz: Map<Int, Int> = emptyMap(), val review: Map<String, Review> = emptyMap(), val code: Map<String, String> = emptyMap(), val last: Int = -1,
    /** The learner's own models (OwnProjects.kt) by id, and their right answers. */
    val models: Map<String, Project> = emptyMap(), val guessed: Int = 0,
    /** Where the learner chose to start: a track id, or [LATER]. */
    val path: String? = null,
    /** Ids of the cards the learner knows (Deck.kt). */
    val known: Set<Int> = emptySet(),
    /** The learner's own tables (OwnData.kt) by id. */
    val tables: Map<String, OwnTable> = emptyMap(),
    /** The learner's own notebooks (Notebook.kt) by id. */
    val notebooks: Map<String, Notebook> = emptyMap(),
) {
    fun toJson(): String = JSONObject()
        .put("app", APP).put("format", 1)
        .put("done", JSONArray(done.sorted())).put("days", JSONArray(days.sorted())).put("badges", JSONArray(badges.sorted()))
        .put("quiz", JSONObject(quiz.mapKeys { it.key.toString() })).put("review", JSONObject(review.mapValues { it.value.toString() }))
        .put("code", JSONObject(code)).put("last", last)
        .put("models", JSONObject(models.mapValues { it.value.toJson() }))
        // Version 0.16 reads only this: the digits of the numbers model.
        .put("drawings", JSONArray(models[Project.NUMBERS]?.examples.orEmpty().map { "${it.label}:${it.drawing.hex}" })).put("guessed", guessed)
        .put("known", JSONArray(known.sorted()))
        .put("tables", JSONObject(tables.mapValues { it.value.toJson() }))
        .put("notebooks", JSONObject(notebooks.mapValues { it.value.toJson() }))
        .put("path", path).toString(1) // a null is left out

    /** This phone's work together with [other]'s: nothing done on either is lost. Where both have code, this phone's stays; of two records of a question, the later answer counts. */
    operator fun plus(other: Backup) = Backup(
        done + other.done, days + other.days, badges + other.badges,
        (quiz.keys + other.quiz.keys).associateWith { maxOf(quiz[it] ?: 0, other.quiz[it] ?: 0) },
        (review.keys + other.review.keys).associateWith { key -> listOfNotNull(review[key], other.review[key]).maxBy { it.answered } },
        other.code + code, if (last >= 0) last else other.last,
        OwnModels.join(models, other.models), maxOf(guessed, other.guessed),
        path?.takeIf { it != LATER } ?: other.path ?: path,
        known + other.known,
        other.tables + tables, // all of them, even if more than can be made: nothing may be lost
        other.notebooks + notebooks,
    )

    companion object {
        private fun models(o: JSONObject): Map<String, Project> {
            val all = o.optJSONObject("models")
            val now = all?.let { m -> m.keys().asSequence().mapNotNull { id -> m.optJSONObject(id)?.let { Project.parse(id, it) } }.associateBy { it.id } }.orEmpty()
            if (all != null) return now
            // A file saved by version 0.16, which knew only digits.
            val digits = o.optJSONArray("drawings")?.let { a -> List(a.length()) { a.optString(it) } }.orEmpty().mapNotNull(OwnModels::oldExample)
            if (digits.isEmpty()) return now
            val most = digits.maxOf { if (it.label == "0") 50 else it.label.toInt() }
            return mapOf(Project.NUMBERS to Project.READY.first().copy(upTo = Project.RANGES.last { it <= most.coerceAtLeast(3) }, examples = Project.limit(digits)))
        }

        /** What the learner made, each under the id the app gave it. */
        private fun <T : Any> own(o: JSONObject, name: String, parse: (String, JSONObject) -> T?): List<T> =
            o.optJSONObject(name)?.let { all -> all.keys().asSequence().filter { it.matches(Regex("\\d{15}")) }.mapNotNull { id -> all.optJSONObject(id)?.let { parse(id, it) } }.toList() }.orEmpty()

        const val LATER = "later"
        private const val APP = "ml-lab"
        const val MAX_BYTES = 10_000_000

        /**
         * Null if [json] is not a backup of this app. The file may come from anywhere, so whatever does not fit this
         * version's lessons is dropped: it must never leave the app with progress it cannot show.
         */
        fun parse(json: String, catalog: Catalog, today: Int): Backup? = runCatching {
            val o = JSONObject(json)
            if (o.getString("app") != APP) return null
            val lessons = catalog.solvable.associateBy { it.id }
            fun ints(name: String) = o.optJSONArray(name)?.let { a -> List(a.length()) { a.optInt(it, -1) } }.orEmpty().toSet()
            fun texts(name: String) = o.optJSONObject(name)?.let { m -> m.keys().asSequence().associateWith { m.optString(it) } }.orEmpty()
            val known = badgesFor(catalog).map { it.id }.toSet()
            val reviewKeys = lessons.values.flatMap { l -> l.quiz.indices.map { "${l.id}/$it" } }.toSet() + catalog.decks.flatMap { d -> d.cards.map { "$CARD_KEY${it.id}" } }
            val codeKeys = lessons.values.flatMap { l -> (l.cells + l.challenge.cell).map { "${l.id}/${it.id}" } }.toSet()
            Backup(
                ints("done").filter { it in lessons }.toSet(),
                ints("days").filter { it in 0..today }.toSet(),
                o.optJSONArray("badges")?.let { a -> List(a.length()) { a.optString(it) } }.orEmpty().filter { it in known }.toSet(),
                texts("quiz").mapNotNull { (id, score) ->
                    val lesson = lessons[id.toIntOrNull()] ?: return@mapNotNull null
                    score.toIntOrNull()?.takeIf { it in 0..lesson.quiz.size }?.let { lesson.id to it }
                }.toMap(),
                texts("review").filterKeys { it in reviewKeys }.mapNotNull { (key, value) ->
                    Review.parse(value)?.takeIf { it.due in 0..today + Review.WAIT.last() }?.let { key to it }
                }.toMap(),
                texts("code").filterKeys { it in codeKeys },
                o.optInt("last", -1).takeIf { it in lessons } ?: -1,
                models(o),
                o.optInt("guessed").coerceAtLeast(0),
                o.optString("path").takeIf { it in listOf("python", "ml", LATER) },
                catalog.decks.flatMap { d -> d.cards.map { it.id } }.toSet().let { all -> ints("known").filter { it in all }.toSet() },
                own(o, "tables", OwnTable::parse).associateBy { it.id },
                own(o, "notebooks", Notebook::parse).associateBy { it.id },
            )
        }.getOrNull()
    }
}
