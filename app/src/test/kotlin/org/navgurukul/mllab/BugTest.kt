package org.navgurukul.mllab

import org.junit.Assert.assertEquals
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
class BugTest {
    private val app = RuntimeEnvironment.getApplication()
    private fun prefs() = app.getSharedPreferences("progress", 0)
    @Before fun clean() = listOf("progress", "cells", "own_model").forEach { app.getSharedPreferences(it, 0).edit().clear().commit() }

    @Test fun everyBugIsALessonWithOnlyAChallenge() {
        val catalog = LessonViewModel(app).catalog
        val bugs = catalog.bugs.flatMap { it.bugs }
        assertEquals(15, bugs.size)
        assertEquals("no id twice, none shared with a lesson", catalog.solvable.size, catalog.solvable.map { it.id }.toSet().size)
        assertTrue("both kinds", bugs.any { it.wrong } && bugs.any { !it.wrong })
        bugs.forEach { bug ->
            val c = bug.lesson.challenge
            assertTrue(bug.lesson.slug, c.hints.size == 2 && c.solution.isNotBlank() && c.success.isNotBlank() && c.cell.watch == "answer")
            assertTrue("the last help is short: ${bug.lesson.slug}", c.solution.lines().size <= 3)
        }
    }

    @Test fun aBugDoesNotMoveTheLearnersPlaceInTheLessons() {
        val vm = LessonViewModel(app)
        val python = vm.catalog.tracks[0].lessons[1]
        vm.open(python)
        val first = vm.catalog.bugs[0].bugs[0]
        vm.showBugs()
        vm.openBug(first)
        assertEquals(Screen.BugOpen, vm.screen)
        assertEquals(first.lesson, vm.lesson)
        assertEquals(python, vm.suggested)
        assertEquals(python, LessonViewModel(app).suggested)
        vm.saveCode(first.lesson.challenge.cell, "mera fix")
        assertEquals(vm.catalog.bugs[0].bugs[1], vm.nextBug)
        assertTrue(vm.back())
        assertEquals(Screen.Bugs, vm.screen)
        assertTrue(vm.back())
        assertEquals(Screen.Home, vm.screen)
        vm.openBug(first)
        assertEquals("mera fix", vm.code(first.lesson.challenge.cell))
    }

    @Test fun fixedBugsCountForTheirOwnBadgesOnly() {
        val all = LessonViewModel(app).catalog.bugs.flatMap { it.bugs }
        prefs().edit().putStringSet("done", all.take(5).map { it.lesson.id.toString() }.toSet()).commit()
        val vm = LessonViewModel(app)
        assertEquals(5, vm.bugsFixed)
        assertEquals("a bug is not a lesson", setOf("bug-5"), vm.earned)
        assertTrue("a bug is not a lesson", vm.work.done.isEmpty())
        assertEquals(all[5], vm.nextBug.also { vm.openBug(all[4]) }.let { vm.nextBug })
        prefs().edit().putStringSet("done", all.map { it.lesson.id.toString() }.toSet()).commit()
        val done = LessonViewModel(app)
        assertTrue("bug-all" in done.earned)
        done.openBug(all.last())
        assertNull(done.nextBug)
        assertEquals("ml-kya-hai", done.suggested!!.slug)
    }

    @Test fun theBackupCarriesFixedBugs() {
        val all = LessonViewModel(app).catalog.bugs.flatMap { it.bugs }
        prefs().edit().putStringSet("done", setOf(all[0].lesson.id.toString(), all[9].lesson.id.toString())).commit()
        val old = LessonViewModel(app)
        old.openBug(all[2])
        old.saveCode(all[2].lesson.challenge.cell, "adha fix")
        val file = old.backup()
        clean()
        val new = LessonViewModel(app)
        assertTrue(new.restore(file))
        assertEquals(2, new.bugsFixed)
        new.openBug(all[2])
        assertEquals("adha fix", new.code(all[2].lesson.challenge.cell))
    }
}
