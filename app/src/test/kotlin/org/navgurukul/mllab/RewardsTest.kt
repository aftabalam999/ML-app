package org.navgurukul.mllab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RewardsTest {
    private val app = RuntimeEnvironment.getApplication()
    private fun prefs() = app.getSharedPreferences("progress", 0)
    private val dayMs = 86_400_000L

    @Test fun aDayTurnsAtLocalMidnight() {
        val india = TimeZone.getTimeZone("Asia/Kolkata")
        val midnight = 20_000 * dayMs - (5 * 60 + 30) * 60_000L
        assertEquals(20_000, dayOf(midnight, india))
        assertEquals(19_999, dayOf(midnight - 1, india))
    }

    @Test fun streakCountsDaysInARow() {
        assertEquals(0, Streak(emptySet(), 100).current)
        assertEquals(0, Streak(emptySet(), 100).best)
        assertEquals(3, Streak(setOf(98, 99, 100), 100).current)
        assertEquals("still alive until today is over", 2, Streak(setOf(98, 99), 100).current)
        assertEquals("a missed day ends it", 0, Streak(setOf(97, 98), 100).current)
        assertEquals(1, Streak(setOf(97, 98, 100), 100).current)
        assertEquals(4, Streak(setOf(1, 2, 3, 4, 98, 99, 100), 100).best)
        assertEquals(listOf(94 to false, 95 to false, 96 to false, 97 to false, 98 to true, 99 to false, 100 to true), Streak(setOf(98, 100), 100).week)
    }

    private fun solveQuiz(vm: LessonViewModel) {
        vm.restartQuiz()
        repeat(vm.quiz.questions.size) { vm.quiz.pick(vm.quiz.question.right); vm.nextQuestion() }
    }

    @Test fun finishingAQuizKeepsTheStreakAndGivesBadgesOnce() {
        prefs().edit().clear().commit()
        val vm = LessonViewModel(app)
        var now = 1_000 * dayMs + dayMs / 2
        vm.clock = { now }
        vm.refreshDay()
        vm.open(vm.catalog.tracks[0].lessons[0])
        assertEquals("opening a lesson is not enough", 0, vm.streak.current)

        solveQuiz(vm)
        assertEquals(1, vm.reward!!.streak)
        assertEquals(listOf("quiz-1"), vm.reward!!.badges.map { it.id })
        solveQuiz(vm)
        assertNull("nothing new the second time that day", vm.reward)

        repeat(2) { now += dayMs; solveQuiz(vm) }
        assertEquals(3, vm.streak.current)
        assertEquals(listOf("streak-3"), vm.reward!!.badges.map { it.id })

        now += 3 * dayMs
        vm.refreshDay()
        assertEquals(0, vm.streak.current)
        assertTrue("a badge is never taken back", "streak-3" in vm.earned)
        assertEquals("kept after a restart", vm.earned, LessonViewModel(app).earned)
    }

    @Test fun theNextBadgeIsTheClosestOne() {
        val badges = LessonViewModel(app).badges
        assertEquals("first-lesson", nextBadge(badges, emptySet(), Work(emptySet(), 0, 0))!!.id)
        assertEquals("streak-3", nextBadge(badges, setOf("first-lesson", "quiz-1"), Work(setOf(1), 1, 2))!!.id)
        assertNull(nextBadge(badges, badges.map { it.id }.toSet(), Work(emptySet(), 0, 0)))
    }

    @Test fun earlierWorkCountsAndSectionsGiveBadges() {
        val catalog = Catalog.parse(File("src/main/assets/courses.json").readText()) { File("src/main/assets/$it").readText() }
        val badges = badgesFor(catalog)
        assertEquals(badges.size, badges.map { it.id }.toSet().size)
        assertTrue(badges.all { it.goal > 0 })
        val python = catalog.tracks[0].lessons.map { it.id.toString() }.toSet()
        prefs().edit().clear().putStringSet("done", python).commit()
        val vm = LessonViewModel(app)
        assertEquals(setOf("first-lesson", "track-python"), vm.earned)
        assertNull("not announced: it was not earned just now", vm.reward)
        val everything = Work(catalog.tracks.flatMap { it.lessons }.map { it.id }.toSet(), 31, 30)
        assertTrue(badges.all { it.isEarned(everything) })
    }
}
