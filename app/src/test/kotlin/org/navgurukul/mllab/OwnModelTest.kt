package org.navgurukul.mllab

import org.junit.Assert.assertEquals
import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OwnModelTest {
    private val app = RuntimeEnvironment.getApplication()
    private fun prefs() = app.getSharedPreferences("own_model", 0)
    @Before fun clean() = listOf("own_model", "progress", "cells").forEach { app.getSharedPreferences(it, 0).edit().clear().commit() }

    /** Rough shapes of the ten digits on a board from 0 to 10. */
    private val shapes = mapOf(
        1 to listOf("4,3 5,1 5,9"), 2 to listOf("3,3 4,1 6,1 7,3 6,5 3,9 7,9"), 3 to listOf("3,2 5,1 7,3 5,5 7,7 5,9 3,8"),
        4 to listOf("5,1 3,6 8,6", "6,3 6,9"), 5 to listOf("7,1 3,1 3,5 6,4 7,6 6,9 3,8"), 6 to listOf("6,1 4,4 3,7 5,9 7,7 5,5 3,7"),
        7 to listOf("3,1 7,1 5,5 4,9"), 8 to listOf("7,2 5,1 3,3 7,7 5,9 3,7 7,3 7,2"), 9 to listOf("7,3 5,1 3,3 5,5 7,3 6,9"), 0 to listOf("5,1 3,3 3,7 5,9 7,7 7,3 5,1"),
    )

    /** One go at a digit by an unsteady hand: turned, stretched, moved, resized, and every corner a little off. */
    private fun write(digit: Int, r: Random): List<List<Dab>> {
        val turn = r.nextDouble(-0.2, 0.2)
        val wide = r.nextDouble(0.8, 1.2)
        val size = r.nextDouble(0.04, 0.08)
        val (left, top) = r.nextDouble(0.0, 0.2) to r.nextDouble(0.0, 0.2)
        return shapes.getValue(digit).map { line ->
            line.split(' ').map { p ->
                val (x, y) = p.split(',').map { it.toDouble() - 5 + r.nextDouble(-0.5, 0.5) }
                Dab((left + size * (5 + wide * (x * cos(turn) - y * sin(turn)))).toFloat(), (top + size * (5 + x * sin(turn) + y * cos(turn))).toFloat())
            }
        }
    }
    private fun draw(digit: Int, r: Random) = Drawing.of(write(digit, r))!!

    /** A number written digit by digit, left to right, with a gap of changing width. */
    private fun writeNumber(number: String, r: Random): List<List<Dab>> {
        var x = r.nextDouble(0.0, 0.15)
        return number.flatMap { c ->
            val strokes = write(c.digitToInt(), r)
            val left = strokes.flatten().minOf { it.x }
            val width = strokes.flatten().maxOf { it.x } - left
            val moved = strokes.map { s -> s.map { Dab((it.x - left + x).toFloat(), it.y) } }
            x += width + r.nextDouble(0.06, 0.2)
            moved
        }
    }

    @Test fun aDrawingLooksTheSameWhereverAndHoweverBigItIs() {
        val small = listOf(listOf(Dab(0.1f, 0.1f), Dab(0.2f, 0.1f), Dab(0.2f, 0.3f)))
        val big = small.map { s -> s.map { Dab(it.x * 3 + 0.05f, it.y * 3) } }
        assertTrue(Drawing.of(small)!!.distance(Drawing.of(big)!!) <= 4) // rounding only
        assertEquals(256, Drawing.of(small)!!.hex.length)
        assertTrue("inky in the middle of a line, empty in the corner", Drawing.of(small)!!.hex.let { '0' in it && 'f' in it })
        assertNull("nothing", Drawing.of(emptyList()))
        assertNull("a dot", Drawing.of(listOf(listOf(Dab(0.5f, 0.5f)))))
    }

    @Test fun learnsFromAFewExamplesOfEach() {
        val r = Random(4)
        for (known in listOf(listOf(1, 2, 3), (0..9).toList())) {
            val each = if (known.size > 5) 3 else 5
            val examples = known.flatMap { d -> List(each) { Example("$d", draw(d, r)) } }
            val right = known.sumOf { d -> (1..40).count { guess(examples, draw(d, r))!!.label == "$d" } }
            val percent = 100 * right / (known.size * 40)
            println("own model: ${known.size} digits, $each each: $percent% of new drawings right")
            assertTrue("$percent%", percent >= 88)
        }
    }

    @Test fun theClosestWinsWhenAllThreeDiffer() {
        fun flat(c: Char) = Drawing(c.toString().repeat(256))
        val three = listOf(Example("c", flat('9')), Example("a", flat('5')), Example("b", flat('7')))
        val g = guess(three, flat('4'))!!
        assertEquals("a", g.label)
        assertEquals(1, g.votes)
        assertEquals(listOf("a", "b", "c"), g.near.map { it.label })
        assertEquals("two votes beat one closer", "b", guess(three + Example("b", flat('6')), flat('4'))!!.label)
        assertNull(guess(emptyList(), flat('4')))
    }

    @Test fun aNumberIsSplitIntoItsDigits() {
        val r = Random(5)
        for (number in listOf("47", "11", "40", "14", "71", "99", "7", "4")) repeat(20) {
            assertEquals(number, number.length, splitDigits(writeNumber(number, r)).size)
        }
        val four = splitDigits(writeNumber("45", Random(1)))
        assertEquals("both strokes of the 4 stay together", 2, four[0].size)
        assertEquals("a stray dot is no digit", 1, splitDigits(write(7, r) + listOf(listOf(Dab(0.9f, 0.5f)))).size)
        assertTrue(splitDigits(emptyList()).isEmpty())
    }

    @Test fun fewNumbersTeachAllOfThem() {
        val r = Random(6)
        for (upTo in listOf(20, 50, 99)) {
            var model = Project.READY.first().copy(upTo = upTo)
            assertEquals((0..9).map { "$it" }, model.labels)
            val planned = model.left()
            var written = 0
            while (!model.complete) {
                val asked = model.next(r)
                assertTrue("$asked is within 1..$upTo", asked.toInt() in 1..upTo)
                model = model.copy(examples = model.examples + model.examplesOf(asked, writeNumber(asked, r))!!)
                written++
            }
            // Up to 20, the digits 3 to 9 only ever come one at a time.
            assertTrue("$upTo: $written numbers, planned $planned", written <= (if (upTo == 20) 25 else 18) && written in planned - 2..planned + 2)
            val asked = (1..upTo).map { "$it" }
            val right = asked.sumOf { n -> (1..4).count { model.read(writeNumber(n, r))?.text == n } }
            val percent = 100 * right / (asked.size * 4)
            println("own model: 1 to $upTo after writing $written numbers: $percent% of all numbers read right")
            assertTrue("$percent%", percent >= 80)
        }
    }

    @Test fun refusesWhatDoesNotFitTheQuestion() {
        val r = Random(7)
        val model = Project.READY.first().copy(upTo = 50)
        assertNull("one digit for a number of two", model.examplesOf("27", write(2, r)))
        assertNull("three for two", model.examplesOf("27", writeNumber("271", r)))
        assertNull(model.examplesOf("27", emptyList()))
        assertEquals(listOf("2", "7"), model.examplesOf("27", writeNumber("27", r))!!.map { it.label })
        assertEquals("a 4 alone is taken whole, however its strokes lie", listOf("4"), model.examplesOf("4", listOf(listOf(Dab(0.1f, 0.1f), Dab(0.1f, 0.5f)), listOf(Dab(0.5f, 0.1f), Dab(0.5f, 0.9f))))!!.map { it.label })
        assertNull("nothing taught yet", model.read(writeNumber("27", r)))
    }

    @Test fun asksInTurnAndRemembersEverything() {
        val r = Random(1)
        val own = OwnModels(prefs())
        val shapes = own.find("shapes")!!
        assertFalse(shapes.ready || shapes.complete)
        assertEquals(20, shapes.left())
        repeat(20) { own.find("shapes")!!.let { own.teach("shapes", listOf(Example(it.next(), draw(it.examples.size % 10, r)))) } }
        assertTrue(own.find("shapes")!!.complete)
        assertEquals("every thing equally often", setOf(5), shapes.things.map { own.find("shapes")!!.count(it) }.toSet())
        own.reach(Project.NUMBERS, 50)
        repeat(12) { own.judge("shapes", it != 11) }
        OwnModels(prefs()).let {
            assertEquals(own.find("shapes"), it.find("shapes"))
            assertEquals("1111111110", it.find("shapes")!!.results)
            assertEquals(50, it.find(Project.NUMBERS)!!.upTo)
            assertEquals(11, it.right)
        }
        own.remove("shapes", own.find("shapes")!!.examples[0])
        assertTrue("one short is still enough for a quiz", own.find("shapes")!!.let { it.ready && !it.complete })
        own.forget("shapes")
        OwnModels(prefs()).let { assertTrue(it.find("shapes")!!.examples.isEmpty()); assertEquals(11, it.right) }
        assertEquals(Project.QUESTIONS, shapes.questions(r).size)
        assertTrue(shapes.questions(r).groupingBy { it }.eachCount().values.all { it in 2..3 })
    }

    @Test fun aSmallerRangeLetsTheOtherDigitsRest() {
        val r = Random(8)
        var model = Project.READY.first().copy(upTo = 9)
        model = model.copy(examples = (1..9).flatMap { d -> List(3) { Example("$d", draw(d, r)) } })
        assertTrue(model.complete)
        val small = model.copy(upTo = 3)
        assertTrue("fewer things, so more examples of each are asked for", small.ready && !small.complete && small.active.size == 9)
        assertTrue("a 7 can only be read as 1, 2 or 3", small.read(write(7, r))!!.text in listOf("1", "2", "3"))
        assertFalse("0 is still missing", model.copy(upTo = 20).complete)
    }

    @Test fun theLearnerMakesModelsOfTheirOwn() {
        val own = OwnModels(prefs())
        assertNull(own.create("x", listOf("billi", " Billi "), 5))
        assertNull(own.create("x", listOf("", "  "), 5))
        val pets = own.create("  ", listOf(" billi ", "kutta", "", "ek bahut hi lamba naam jo kat jaayega"), 5)!!
        assertEquals("Mera model", pets.name)
        assertEquals(listOf("billi", "kutta", "ek bahut hi lamb"), pets.things)
        val second = own.create("Do", listOf("a", "b"), 5)!!
        assertTrue(pets.id != second.id && pets.mine)
        assertEquals(listOf(pets.id, second.id), OwnModels(prefs()).mine.map { it.id })
        assertEquals(Project.MOST_THINGS, own.create("many", List(20) { "t$it" }, 9)!!.things.size)
        own.forget(pets.id)
        assertNull(OwnModels(prefs()).find(pets.id))
    }

    @Test fun keepsOnlyTheNewestOfVeryMany() {
        val r = Random(2)
        val own = OwnModels(prefs())
        repeat(40) { own.teach("shapes", listOf(Example("gol", draw(7, r)))) }
        assertEquals(30, own.find("shapes")!!.count("gol"))
        own.teach("shapes", listOf(own.find("shapes")!!.examples.last()))
        assertEquals("the same drawing twice counts once", 30, own.find("shapes")!!.count("gol"))
    }

    @Test fun workFromVersion16IsKept() {
        val r = Random(9)
        val old = listOf(1, 2, 3, 4).flatMap { d -> List(2) { "$d:${draw(d, r).hex}" } }
        prefs().edit().putString("examples", old.joinToString("\n")).putInt("digits", 4).putString("results", "1101").putInt("right", 7).commit()
        listOf(OwnModels(prefs()), OwnModels(prefs())).forEach { own ->
            val numbers = own.find(Project.NUMBERS)!!
            assertEquals("never more than was taught", 3, numbers.upTo)
            assertEquals(8, numbers.examples.size)
            assertEquals("1101", numbers.results)
            assertEquals(7, own.right)
        }
        clean()
        val vm = LessonViewModel(app)
        assertTrue(vm.restore("""{"app":"ml-lab","drawings":${old.joinToString(",", "[", "]") { "\"$it\"" }},"guessed":3}"""))
        assertEquals(8, vm.own.find(Project.NUMBERS)!!.examples.size)
        assertEquals(3, vm.own.find(Project.NUMBERS)!!.upTo)
        assertTrue("version 0.16 can read a new file", JSONObject(vm.backup()).getJSONArray("drawings").length() == 8)
        val quiz = vm.quizOf(vm.own.find(Project.NUMBERS)!!)
        quiz.index = 4
        assertEquals("a quiz under way is kept", 4, vm.quizOf(vm.own.find(Project.NUMBERS)!!).index)
        assertEquals(0, vm.startOwnQuiz(vm.own.find(Project.NUMBERS)!!).index)
    }

    @Test fun tenRightAnswersGiveABadgeAndTheBackupCarriesTheModels() {
        val r = Random(3)
        val vm = LessonViewModel(app)
        vm.own.reach(Project.NUMBERS, 20)
        vm.own.teach(Project.NUMBERS, listOf(1, 2, 8).map { Example("$it", draw(it, r)) })
        val pets = vm.own.create("Jaanwar", listOf("billi", "kutta"), 1)!!
        vm.own.teach(pets.id, listOf(Example("billi", draw(0, r))))
        repeat(9) { vm.judgeGuess(pets.id, true) }
        vm.judgeGuess(pets.id, false)
        assertTrue(vm.unlocked.isEmpty())
        vm.judgeGuess(Project.NUMBERS, true)
        assertEquals(listOf("own-model"), vm.unlocked.map { it.id })
        vm.finishOwnQuiz()
        assertEquals("a quiz of one's own model counts for the day", 1, vm.streak.current)
        val file = vm.backup()
        clean()
        val other = LessonViewModel(app)
        other.own.teach(Project.NUMBERS, listOf(Example("3", draw(3, r))))
        assertTrue(other.restore(file) && other.restore(file))
        val numbers = other.own.find(Project.NUMBERS)!!
        assertEquals(setOf("1", "2", "3", "8"), numbers.examples.map { it.label }.toSet())
        assertEquals(4, numbers.examples.size)
        assertEquals(20, numbers.upTo)
        assertEquals(listOf("billi", "kutta"), other.own.find(pets.id)!!.things)
        assertEquals(1, other.own.find(pets.id)!!.examples.size)
        assertTrue("own-model" in other.earned)
        val zeros = "0".repeat(256)
        val odd = JSONObject().put("app", "ml-lab").put("guessed", -5).put("models", JSONObject()
            .put("numbers", JSONObject().put("upTo", 7777).put("results", "10x1").put("examples", org.json.JSONArray("""[["3","abc"],["12","$zeros"],["3","${"z".repeat(256)}"],"x",["9","$zeros"]]""")))
            .put("mine-9", JSONObject().put("things", org.json.JSONArray("""["sirf ek"]""")))
            .put("unknown", JSONObject()).put("mine-8", "junk"))
        assertTrue("a damaged file is cleaned", other.restore(odd.toString()))
        assertEquals(5, other.own.find(Project.NUMBERS)!!.examples.size)
        assertEquals(20, other.own.find(Project.NUMBERS)!!.upTo)
        assertNull(other.own.find("mine-9"))
        assertEquals(10, other.own.right)
        assertNotNull(LessonViewModel(app).own.find(pets.id))
    }
}
