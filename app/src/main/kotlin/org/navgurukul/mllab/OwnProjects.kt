package org.navgurukul.mllab

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max
import kotlin.random.Random

/** What a model said about a drawing: [parts] has one guess, or one for each digit of a number. */
data class Reading(val text: String, val parts: List<Guess>)

/**
 * One model of the learner: what it should tell apart, their drawings, and how it does. [id] never changes, as their work
 * is kept under it. For the numbers model [upTo] is the largest number it should read; for all others it is 0.
 */
data class Project(
    val id: String, val name: String, val things: List<String>, val upTo: Int = 0,
    val examples: List<Example> = emptyList(),
    /** Results of quiz questions, the latest last: '1' right, '0' wrong. */
    val results: String = "",
) {
    val mine get() = id.startsWith(MINE)
    /** From 10 on, a number is read digit by digit, so ten digits are enough for all of them. */
    val byDigit get() = upTo > 9
    /** What has to be taught. */
    val labels: List<String> get() = when {
        byDigit -> (0..9).map { "$it" }
        upTo > 0 -> (1..upTo).map { "$it" }
        else -> things
    }
    /** Everything the quiz may ask for. */
    val askable: List<String> get() = if (upTo > 0) (1..upTo).map { "$it" } else things
    /** Examples asked for of each label: fewer when there are many, so that nobody gives up. */
    val goal get() = if (labels.size > 5) 3 else 5

    /** Examples of what is being taught now: after a smaller range was chosen, the others rest. */
    val active get() = examples.filter { it.label in labels }
    fun count(label: String) = examples.count { it.label == label }
    val taught get() = labels.sumOf { count(it).coerceAtMost(goal) }
    val complete get() = labels.all { count(it) >= goal }
    /** Enough to be tested. A little less than [complete], so deleting one bad drawing does not lock the quiz. */
    val ready get() = labels.all { count(it) >= (goal + 1) / 2 }

    /**
     * What to write next: the label with the fewest examples, or the number with the most digits still missing. So 15
     * numbers are enough to teach all of 1 to 50.
     */
    fun next(random: Random = Random.Default): String {
        if (!byDigit) return labels.minBy(::count)
        val missing = labels.associateWith { (goal - count(it)).coerceAtLeast(0) }
        fun gain(number: String) = number.groupingBy { "$it" }.eachCount().entries.sumOf { (digit, n) -> minOf(n, missing.getValue(digit)) }
        val best = askable.maxOf(::gain)
        // Among equals, the one whose digits are needed most.
        return askable.filter { gain(it) == best }.shuffled(random).maxBy { n -> n.sumOf { missing.getValue("$it") } }
    }

    /** How many more times the learner has to write something until [complete]. */
    fun left(): Int {
        var now = this
        var n = 0
        val random = Random(1)
        val blank = Drawing("0".repeat(Drawing.SIDE * Drawing.SIDE))
        while (!now.complete && n < 500) {
            val asked = now.next(random)
            now = now.copy(examples = now.examples + (if (byDigit) asked.map { "$it" } else listOf(asked)).map { Example(it, blank) })
            n++
        }
        return n
    }

    /** Ten questions, everything about equally often. */
    fun questions(random: Random = Random.Default): List<String> =
        generateSequence { askable.shuffled(random) }.flatten().take(QUESTIONS).toList()

    fun read(strokes: List<List<Dab>>): Reading? {
        val drawings = (if (byDigit) splitDigits(strokes) else listOf(strokes)).map { Drawing.of(it) ?: return null }
        val known = active
        val parts = drawings.map { guess(known, it) ?: return null }
        return if (parts.isEmpty()) null else Reading(parts.joinToString("") { it.label }, parts)
    }

    /** [strokes] as examples of [asked], or null if they do not fit it: too small, or not one shape for each digit. */
    fun examplesOf(asked: String, strokes: List<List<Dab>>): List<Example>? {
        val digits = if (byDigit) asked.map { "$it" } else listOf(asked)
        // A single digit is taken as it is; only a longer number has to be split.
        val parts = if (digits.size > 1) splitDigits(strokes) else listOf(strokes)
        if (parts.size != digits.size) return null
        return digits.zip(parts) { digit, part -> Example(digit, Drawing.of(part) ?: return null) }
    }

    fun toJson(): JSONObject = JSONObject()
        .put("name", name).put("things", JSONArray(things)).put("upTo", upTo).put("results", results)
        .put("examples", JSONArray(examples.map { JSONArray(listOf(it.label, it.drawing.hex)) }))

    companion object {
        const val NUMBERS = "numbers"
        const val MINE = "mine-"
        const val QUESTIONS = 10
        val RANGES = listOf(3, 5, 9, 20, 50, 99)
        const val MOST_THINGS = 8
        const val LONGEST = 16
        /** Results counted in the score on screen. */
        private const val KEEP = 10
        /** Examples kept of each label, the newest. */
        private const val MOST = 30

        /** The models everyone gets. */
        val READY = listOf(
            Project(NUMBERS, "Number", emptyList(), 3),
            Project("shapes", "Aakaar", listOf("gol", "teen kona", "chaukor", "taara")),
            Project("arrows", "Teer", listOf("upar", "neeche", "daayein", "baayein")),
            Project("signs", "Hisaab ke nishaan", listOf("+", "-", "x", "=")),
            Project("english", "English akshar", listOf("A", "B", "C", "D", "E")),
            Project("hindi", "Hindi akshar", listOf("\u0905", "\u0907", "\u0909", "\u0915", "\u092e")),
            Project("pictures", "Chitra", listOf("ghar", "phool", "machhli", "ped")),
        )

        /** Names of a new model's things as they will be kept: no empty ones, none twice. */
        fun tidy(names: List<String>) = names.map { it.trim().replace(Regex("\\s+"), " ").take(LONGEST).trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }.take(MOST_THINGS)

        fun limit(all: List<Example>): List<Example> {
            val kept = all.distinct().groupBy { it.label }.values.flatMap { it.takeLast(MOST) }.toSet()
            return all.distinct().filter { it in kept }
        }

        fun score(results: String) = results.filter { it == '0' || it == '1' }.takeLast(KEEP)

        /** Null if it is no model this version knows. It may come from a file, so whatever does not fit is dropped. */
        fun parse(id: String, o: JSONObject): Project? {
            val ready = READY.find { it.id == id }
            val base = ready ?: run {
                if (!id.startsWith(MINE)) return null
                val things = tidy(o.optJSONArray("things")?.let { a -> List(a.length()) { a.optString(it) } }.orEmpty())
                if (things.size < 2) return null
                Project(id, o.optString("name").trim().take(LONGEST * 2).ifEmpty { "Mera model" }, things)
            }
            val sized = if (id == NUMBERS) base.copy(upTo = o.optInt("upTo").takeIf { it in RANGES } ?: base.upTo) else base
            val known = if (id == NUMBERS) (0..9).map { "$it" } else sized.labels
            val examples = o.optJSONArray("examples")?.let { a ->
                List(a.length()) { a.optJSONArray(it) }.mapNotNull { e ->
                    Drawing.parse(e?.optString(1).orEmpty())?.let { d -> e!!.optString(0).takeIf { it in known }?.let { Example(it, d) } }
                }
            }.orEmpty()
            return sized.copy(examples = limit(examples), results = score(o.optString("results")))
        }
    }
}

/** One go at a model's quiz. Kept by the view model, so turning the phone or a look at another tab does not end it. */
class OwnQuiz(val id: String, val questions: List<String>) {
    var index by mutableIntStateOf(0)
    var score by mutableIntStateOf(0)
    /** The model's answer to the question on screen, once the learner has asked for it. */
    var reading by mutableStateOf<Reading?>(null)
    var taught by mutableStateOf(false)
    val strokes = androidx.compose.runtime.mutableStateListOf<List<Dab>>()
    val finished get() = index >= questions.size
}

/** All models of the learner. Everything stays on the phone. */
class OwnModels(private val prefs: SharedPreferences) {
    /** Those the learner has changed or made, by id. */
    private var saved by mutableStateOf(load())
    /** All right answers in quizzes ever, for the badge. */
    var right by mutableIntStateOf(prefs.getInt("right", 0))
        private set

    val ready get() = Project.READY.map { saved[it.id] ?: it }
    /** The learner's own, oldest first. */
    val mine get() = saved.values.filter { it.mine }.sortedBy { it.id }
    val all get() = saved.toMap()
    fun find(id: String) = saved[id] ?: Project.READY.find { it.id == id }

    private fun change(id: String, how: (Project) -> Project) = find(id)?.let { store(how(it)) }
    fun teach(id: String, more: List<Example>) = change(id) { it.copy(examples = Project.limit(it.examples + more)) }
    fun remove(id: String, example: Example) = change(id) { it.copy(examples = it.examples - example) }
    fun reach(id: String, upTo: Int) = change(id) { it.copy(upTo = upTo) }

    fun judge(id: String, wasRight: Boolean) {
        change(id) { it.copy(results = Project.score(it.results + if (wasRight) '1' else '0')) }
        if (wasRight) prefs.edit().putInt("right", ++right).apply()
    }

    /** Forgets a model's drawings and results. One of the learner's own goes away altogether. */
    fun forget(id: String) {
        saved = saved - id
        prefs.edit().remove(KEY + id).apply()
    }

    /** A new model of the learner's own, or null when there are not two different things to tell apart. */
    fun create(name: String, things: List<String>, now: Long): Project? {
        val tidy = Project.tidy(things)
        if (tidy.size < 2) return null
        val id = generateSequence(now) { it + 1 }.map { "${Project.MINE}$it" }.first { it !in saved }
        return Project(id, name.trim().take(Project.LONGEST * 2).ifEmpty { "Mera model" }, tidy).also(::store)
    }

    /** Takes over models that were already joined with this phone's. */
    fun restore(models: Map<String, Project>, right: Int) {
        models.values.forEach(::store)
        this.right = right
        prefs.edit().putInt("right", right).apply()
    }

    private fun store(project: Project) {
        saved = saved + (project.id to project)
        prefs.edit().putString(KEY + project.id, project.toJson().toString()).apply()
    }

    private fun load(): Map<String, Project> {
        val found = prefs.all.keys.filter { it.startsWith(KEY) }.mapNotNull { key ->
            runCatching { Project.parse(key.removePrefix(KEY), JSONObject(prefs.getString(key, "")!!)) }.getOrNull()
        }.associateBy { it.id }
        val old = prefs.getString("examples", null) ?: return found
        // Version 0.16 knew only digits.
        val digits = prefs.getInt("digits", 3)
        val moved = Project.READY.first().copy(
            // Never more than was taught: a digit without examples would lock the quiz.
            upTo = if (digits > 9) 50 else Project.RANGES.last { it <= digits.coerceAtLeast(3) },
            examples = Project.limit(old.lines().mapNotNull(::oldExample)), results = Project.score(prefs.getString("results", "")!!),
        )
        prefs.edit().putString(KEY + moved.id, moved.toJson().toString()).remove("examples").remove("digits").remove("results").apply()
        return found + (moved.id to moved)
    }

    companion object {
        private const val KEY = "model/"

        /** Joins the same models of two phones; [mine] decides what only one can. Nothing taught on either is lost. */
        fun join(mine: Map<String, Project>, other: Map<String, Project>) = (mine.keys + other.keys).associateWith { id ->
            val a = mine[id]
            val b = other[id]
            if (a == null || b == null) (a ?: b)!!
            else a.copy(upTo = max(a.upTo, b.upTo), examples = Project.limit(b.examples + a.examples), results = a.results.ifEmpty { b.results })
        }

        /** An example as version 0.16 wrote it: "3:0012...". */
        fun oldExample(text: String): Example? {
            val digit = text.substringBefore(':', "").takeIf { it.length == 1 && it[0] in '0'..'9' } ?: return null
            return Drawing.parse(text.substringAfter(':'))?.let { Example(digit, it) }
        }
    }
}
