package org.navgurukul.mllab

import org.json.JSONObject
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReviewAndBackupTest {
    private val app = RuntimeEnvironment.getApplication()
    private val dayMs = 86_400_000L
    private var now = 1_000 * dayMs + dayMs / 2

    @Before fun clean() = listOf("progress", "cells").forEach { app.getSharedPreferences(it, 0).edit().clear().commit() }
    private fun start() = LessonViewModel(app).also { it.clock = { now }; it.refreshDay() }
    private fun play(vm: LessonViewModel, right: Int) = repeat(4) { i ->
        vm.pick(if (i < right) vm.quiz.question.right else vm.quiz.question.options.last())
        vm.nextQuestion()
    }

    @Test fun waitGrowsWithEveryRightAnswer() {
        var review = Review.after(null, right = true, today = 100)
        assertEquals(Review(1, 103), review)
        assertEquals("again before it is due changes nothing", review, Review.after(review, true, 101))
        assertEquals("a wrong answer always counts", Review(0, 102), Review.after(review, false, 101))
        assertEquals("saved while the clock was a year ahead", Review(2, 107), Review.after(Review(1, 500), true, 100))
        assertTrue(Review(1, 500).isDue(100) && !Review(4, 135).isDue(100))
        repeat(9) { review = Review.after(review, true, review.due) }
        assertEquals(Review.WAIT.lastIndex, review.box)
        assertEquals(review, Review.parse(review.toString()))
        listOf("", "x:1", "9:4", "1", "1:2:3").forEach { assertNull(it, Review.parse(it)) }
    }

    @Test fun quizQuestionsComeBackForRevision() {
        val vm = start()
        vm.startRevision()
        assertTrue("nothing to revise yet", vm.screen != Screen.Revision)
        vm.open(vm.catalog.tracks[0].lessons[0])
        play(vm, 3)
        assertTrue(vm.due.isEmpty())
        now += dayMs
        vm.refreshDay()
        assertEquals("the wrong one, a day later", listOf("${vm.lesson.id}/3"), vm.due.map { it.key })
        now += 2 * dayMs
        val later = start()
        assertEquals("kept after a restart; the right ones after three days", 4, later.due.size)
        later.startRevision()
        assertEquals(Screen.Revision, later.screen)
        assertEquals("the longest waiting first", "${vm.lesson.id}/3", later.revisionItems.first().key)
        repeat(4) { later.pickRevision(later.revision.question.right); later.nextRevision() }
        assertTrue(later.revision.finished && later.due.isEmpty())
        assertTrue("revision counts for the day", later.streak.doneToday)
        assertTrue(later.back())
        assertEquals(Screen.Home, later.screen)
    }

    @Test fun yesterdaysMistakesAreNotLostBehindAPile() {
        val vm = start()
        vm.catalog.lessons.take(5).forEach { vm.open(it); play(vm, 4) }
        now += 9 * dayMs
        vm.refreshDay()
        vm.open(vm.catalog.lessons[6])
        play(vm, 2)
        now += dayMs
        vm.refreshDay()
        assertTrue("a pile is waiting", vm.due.size > 2 * Review.SITTING)
        vm.startRevision()
        assertEquals(Review.SITTING, vm.revisionItems.size)
        assertEquals("both mistakes, first", listOf(vm.lesson, vm.lesson), vm.revisionItems.take(2).map { it.lesson })
        assertTrue("and the longest waiting after them", vm.revisionItems.drop(2).none { it.lesson == vm.lesson })
    }

    @Test fun quizzesFromBeforeRevisionAreAskedToo() {
        app.getSharedPreferences("progress", 0).edit().putInt("quiz/1", 2).putInt("quiz/101", 4).putInt("quiz/102", 4).commit()
        val vm = LessonViewModel(app)
        assertEquals(12, vm.due.size)
        vm.startRevision()
        assertEquals(Review.SITTING, vm.revisionItems.size)
    }

    @Test fun backupMovesTheWorkToAnotherPhone() {
        val old = start()
        old.open(old.catalog.tracks[0].lessons[0])
        play(old, 4)
        old.saveCode(old.lesson.cells[0], "print('purana')")
        val file = old.backup()
        clean()

        val new = start()
        val other = new.catalog.tracks[0].lessons[1]
        new.open(other)
        play(new, 1)
        new.saveCode(other.cells[0], "print('naya')")
        assertTrue(new.restore(file))
        listOf(new, start()).forEach { vm ->
            assertEquals(mapOf(old.lesson.id to 4, other.id to 1), vm.quizBest.toMap())
            assertTrue("quiz-1" in vm.earned)
            assertEquals(1, vm.streak.current)
            vm.open(old.lesson)
            assertEquals("print('purana')", vm.code(old.lesson.cells[0]))
            vm.open(other)
            assertEquals("print('naya')", vm.code(other.cells[0]))
        }
        assertTrue("restoring twice changes nothing", new.restore(file) && new.quizBest.size == 2)
    }

    @Test fun theLaterAnswerWinsWhenABackupComesBack() {
        val old = Backup(review = mapOf("1/0" to Review(3, 110)))   // right on day 94
        val now = Backup(review = mapOf("1/0" to Review(0, 101)))   // wrong on day 100
        assertEquals(now.review, (now + old).review)
        assertEquals(now.review, (old + now).review)
    }

    @Test fun aBadBackupIsRefusedOrCleaned() {
        val vm = start()
        listOf("", "{", "[]", "{}", """{"app":"other"}""", "\u0000\u0001").forEach { assertFalse(it, vm.restore(it)) }
        val odd = JSONObject("""{"app":"ml-lab","done":[1,999,"x"],"days":[-5,1000,99999999],"badges":["quiz-1","fake"],"quiz":{"1":99,"2":3,"abc":1},"review":{"1/0":"0:999","1/77":"0:5","1/1":"junk"},"code":{"1/challenge":"ok","../x":"no"},"last":555}""")
        assertTrue(vm.restore(odd.toString()))
        assertEquals(setOf(1), vm.done)
        assertEquals(mapOf(2 to 3), vm.quizBest.toMap())
        assertEquals(1, vm.streak.current)
        assertTrue("fake" !in vm.earned && "first-lesson" in vm.earned)
        assertEquals("an unknown last lesson", -1, app.getSharedPreferences("progress", 0).getInt("last", -1))
        assertEquals(setOf("1/challenge"), app.getSharedPreferences("cells", 0).all.keys)
        vm.startRevision()
        assertTrue(vm.revisionItems.isNotEmpty())
    }
}
