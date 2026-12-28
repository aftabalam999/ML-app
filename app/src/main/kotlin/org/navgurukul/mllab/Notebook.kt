package org.navgurukul.mllab

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/** [key] tells the cells of one notebook apart while it is open; it is not saved. */
data class NoteCell(val key: Int, val code: String)

/** A page of the learner's own Python: cells to write, run and keep. Nothing in it is checked or marked. */
data class Notebook(val id: String, val name: String, val cells: List<NoteCell>) {
    val blank get() = cells.all { it.code.isBlank() }

    /** The name of a cell in the app: no two notebooks share one. */
    fun cellId(cell: NoteCell) = "$id/${cell.key}"

    /**
     * Kept as a lesson with only cells, so running, Stop and errors work as everywhere else. No cell has the
     * challenge's id, so nothing here counts as solved.
     */
    fun asLesson() = Lesson(
        LESSON_ID, id, name, emptyList(), null, emptyList(), cells.mapIndexed { i, c -> Cell(cellId(c), "Cell ${i + 1}", "", c.code) },
        Challenge(Cell("none", "", "", ""), 0.0, 0.0, emptyList(), "", ""), "{\"data\":{}}",
    )

    fun toJson(): JSONObject = JSONObject().put("name", name).put("cells", JSONArray(cells.map { it.code }))

    companion object {
        /** No lesson or bug has it. */
        const val LESSON_ID = -1
        const val MOST_NOTEBOOKS = 20
        const val MOST_CELLS = 20
        /** Characters in one cell, some 300 lines. With the other limits a backup stays small enough to read back. */
        const val LONGEST_CODE = 10_000
        const val LONGEST_NAME = 30

        fun tidyName(text: String) = text.replace(Regex("\\s+"), " ").trim().take(LONGEST_NAME).trim()

        fun parse(id: String, o: JSONObject): Notebook? {
            val name = tidyName(o.optString("name")).ifEmpty { return null }
            val cells = o.optJSONArray("cells") ?: return null
            val codes = List(minOf(cells.length(), MOST_CELLS)) { cells.opt(it) as? String }.filterNotNull().ifEmpty { listOf("") }
            return Notebook(id, name, codes.mapIndexed { i, code -> NoteCell(i, code.take(LONGEST_CODE)) })
        }
    }
}

/** The learner's notebooks, kept on the phone. */
class Notebooks(private val prefs: SharedPreferences) {
    var all by mutableStateOf(prefs.all.keys.filter { it.startsWith(KEY) }.mapNotNull { key ->
        runCatching { Notebook.parse(key.removePrefix(KEY), JSONObject(prefs.getString(key, "")!!)) }.getOrNull()
    }.associateBy { it.id })
        private set

    /** Newest first. */
    val list get() = all.values.sortedByDescending { it.id }
    val full get() = all.size >= Notebook.MOST_NOTEBOOKS

    /** A new notebook with one empty cell, or null when there are too many. */
    fun create(now: Long): Notebook? {
        if (full) return null
        // Ids sort by age.
        val id = generateSequence(now) { it + 1 }.map { it.toString().padStart(15, '0') }.first { it !in all }
        val names = all.values.map { it.name }.toSet()
        val name = generateSequence(1) { it + 1 }.map { "Notebook $it" }.first { it !in names }
        return Notebook(id, name, listOf(NoteCell(0, ""))).also(::store)
    }

    fun rename(id: String, name: String) = change(id) { it.copy(name = Notebook.tidyName(name).ifEmpty { it.name }) }

    fun addCell(id: String) = change(id) {
        if (it.cells.size >= Notebook.MOST_CELLS) it else it.copy(cells = it.cells + NoteCell((it.cells.maxOfOrNull { c -> c.key } ?: -1) + 1, ""))
    }

    fun removeCell(id: String, cellId: String) = change(id) { note -> note.copy(cells = note.cells.filter { note.cellId(it) != cellId }) }

    fun code(id: String, cellId: String) = all[id]?.let { note -> note.cells.find { note.cellId(it) == cellId }?.code }

    fun setCode(id: String, cellId: String, code: String) =
        change(id) { note -> note.copy(cells = note.cells.map { if (note.cellId(it) == cellId) it.copy(code = code) else it }) }

    fun forget(id: String) {
        all = all - id
        prefs.edit().remove(KEY + id).apply()
    }

    fun restore(notebooks: Map<String, Notebook>) = notebooks.values.forEach(::store)

    private fun change(id: String, how: (Notebook) -> Notebook) { all[id]?.let { store(how(it)) } }

    private fun store(note: Notebook) {
        all = all + (note.id to note)
        prefs.edit().putString(KEY + note.id, note.toJson().toString()).apply()
    }

    private companion object { const val KEY = "notebook/" }
}
