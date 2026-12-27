package org.navgurukul.mllab

import org.json.JSONArray
import org.json.JSONObject

/** So many different cards marked as known make a day's work, as one quiz does. */
const val CARDS_A_DAY = 5
/** Before a card's id, where its next look is kept among the quiz questions' (Review.kt). */
const val CARD_KEY = "card/"

/** A question or an error to look up and remember. [id] never changes: what the learner knows is kept under it. */
data class DeckCard(
    val id: Int, val title: String, val icon: String, val lines: List<Pair<String, String>>, val code: String?,
    /** The lesson that teaches it, if there is one. */
    val lesson: Lesson?,
) {
    private val words = (title + " " + lines.joinToString(" ") { it.second }).lowercase()

    /** True if every word of [query] is somewhere on the card. */
    fun matches(query: String) = query.lowercase().split(' ').all { it in words }
}

data class DeckGroup(val title: String, val cards: List<DeckCard>)

data class Deck(val id: String, val title: String, val text: String, val groups: List<DeckGroup>) {
    val cards = groups.flatMap { it.cards }

    companion object {
        fun parse(json: String, lessons: Map<String, Lesson>): Deck {
            val o = JSONObject(json)
            return Deck(o.getString("id"), o.getString("title"), o.getString("text"), o.getJSONArray("groups").objects().map { g ->
                DeckGroup(g.getString("title"), g.getJSONArray("cards").objects().map { c ->
                    DeckCard(
                        c.getInt("id"), c.getString("title"), c.getString("icon"),
                        c.getJSONArray("lines").let { a -> List(a.length()) { a.getJSONArray(it).let { l -> l.getString(0) to l.getString(1) } } },
                        c.optString("code").ifEmpty { null },
                        c.optString("lesson").ifEmpty { null }?.let { lessons.getValue(it) },
                    )
                })
            })
        }

        private fun JSONArray.objects() = List(length()) { getJSONObject(it) }
    }
}
