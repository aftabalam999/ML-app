package org.navgurukul.mllab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test fun aDrawingLooksTheSameWhereverAndHoweverBigItIs() {
        val small = listOf(listOf(Dab(0.1f, 0.1f), Dab(0.2f, 0.1f), Dab(0.2f, 0.3f)))
        val big = small.map { s -> s.map { Dab(it.x * 3 + 0.05f, it.y * 3) } }
        assertTrue(Drawing.of(small)!!.distance(Drawing.of(big)!!) <= 4) // rounding only
        assertEquals(256, Drawing.of(small)!!.hex.length)
        assertTrue("inky in the middle of a line, empty in the corner", Drawing.of(small)!!.hex.let { '0' in it && 'f' in it })
        assertNull("nothing", Drawing.of(emptyList()))
        assertNull("a dot", Drawing.of(listOf(listOf(Dab(0.5f, 0.5f)))))
    }

    @Test fun learnsFromFiveExamplesOfEachDigit() {
        val r = Random(4)
        for (known in listOf(listOf(1, 2, 3), OwnModel.ORDER)) {
            val examples = known.flatMap { d -> List(OwnModel.GOAL) { Example(d, draw(d, r)) } }
            val right = known.sumOf { d -> (1..40).count { guess(examples, draw(d, r))!!.digit == d } }
            val percent = 100 * right / (known.size * 40)
            println("own model: ${known.size} digits, $percent% of new drawings right")
            assertTrue("$percent%", percent >= 90)
        }
    }

    @Test fun theClosestWinsWhenAllThreeDiffer() {
        fun flat(c: Char) = Drawing(c.toString().repeat(256))
        val three = listOf(Example(3, flat('9')), Example(1, flat('5')), Example(2, flat('7')))
        val g = guess(three, flat('4'))!!
        assertEquals(1, g.digit)
        assertEquals(1, g.votes)
        assertEquals(listOf(1, 2, 3), g.near.map { it.digit })
        assertEquals("two votes beat one closer", 2, guess(three + Example(2, flat('6')), flat('4'))!!.digit)
        assertNull(guess(emptyList(), flat('4')))
    }

    @Test fun asksForDigitsInTurnAndRemembersEverything() {
        val r = Random(1)
        val own = OwnModel(prefs())
        assertFalse(own.canGuess || own.complete)
        val asked = List(15) { own.wanted.also { own.teach(it, draw(it, r)) } }
        assertEquals(listOf(1, 2, 3, 1, 2, 3), asked.take(6))
        assertTrue(own.canGuess && own.complete)
        assertEquals(4, own.nextDigit)
        own.addDigit()
        assertEquals(4, own.wanted)
        repeat(12) { own.judge(it != 11) }
        OwnModel(prefs()).let {
            assertEquals(own.examples, it.examples)
            assertEquals(listOf(1, 2, 3, 4), it.digits)
            assertEquals("1111111110", it.results)
            assertEquals(11, it.right)
        }
        own.remove(own.examples[0])
        assertEquals(14, OwnModel(prefs()).examples.size)
        own.forget()
        OwnModel(prefs()).let { assertTrue(it.examples.isEmpty() && it.results.isEmpty() && it.digits.size == 3); assertEquals(11, it.right) }
        repeat(20) { own.addDigit() }
        assertEquals(10, own.digits.size)
        assertNull(own.nextDigit)
    }

    @Test fun keepsOnlyTheNewestOfVeryMany() {
        val r = Random(2)
        val own = OwnModel(prefs())
        repeat(40) { own.teach(7, draw(7, r)) }
        assertEquals(30, own.count(7))
        val last = own.examples.last()
        own.teach(7, last.drawing)
        assertEquals("the same drawing twice counts once", 30, own.count(7))
    }

    @Test fun tenRightGuessesGiveABadgeAndTheBackupCarriesTheModel() {
        val r = Random(3)
        val vm = LessonViewModel(app)
        listOf(1, 2, 8).forEach { vm.own.teach(it, draw(it, r)) }
        repeat(9) { vm.judgeGuess(true) }
        vm.judgeGuess(false)
        assertTrue(vm.unlocked.isEmpty())
        vm.judgeGuess(true)
        assertEquals(listOf("own-model"), vm.unlocked.map { it.id })
        val file = vm.backup()
        clean()
        val other = LessonViewModel(app)
        other.own.teach(3, draw(3, r))
        assertTrue(other.restore(file) && other.restore(file))
        assertEquals(setOf(1, 2, 3, 8), other.own.examples.map { it.digit }.toSet())
        assertEquals(4, other.own.examples.size)
        assertTrue("8 can be taught on", 8 in other.own.digits)
        assertTrue("own-model" in other.earned)
        assertTrue("a damaged drawing is dropped", other.restore("""{"app":"ml-lab","drawings":["1:abc","x","12:${"0".repeat(256)}","4:${"z".repeat(256)}"],"guessed":-5}"""))
        assertEquals(4, other.own.examples.size)
        assertEquals(10, other.own.right)
    }
}
