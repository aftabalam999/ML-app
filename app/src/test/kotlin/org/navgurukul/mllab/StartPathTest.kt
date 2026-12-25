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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StartPathTest {
    private val app = RuntimeEnvironment.getApplication()
    private fun progress() = app.getSharedPreferences("progress", 0)
    private fun newcomer() = LessonViewModel(app)

    @Before fun clean() {
        listOf("progress", "cells", "own_model").forEach { app.getSharedPreferences(it, 0).edit().clear().commit() }
        app.getSharedPreferences("account", 0).edit().putString("name", "Asha").commit()
    }

    private fun answer(vm: LessonViewModel, right: Int) {
        vm.startCheck()
        assertEquals(4, vm.check!!.questions.size)
        repeat(4) { i ->
            val q = vm.check!!
            q.pick(if (i < right) q.question.right else q.question.options.last())
            vm.nextCheck()
        }
    }

    @Test fun someoneNewToCodeStartsWithTheVeryFirstLesson() {
        val vm = newcomer()
        assertEquals(Screen.Start, vm.screen)
        assertTrue(vm.atRoot)
        vm.choosePath("python")
        assertTrue(vm.pathShown)
        assertEquals("py-start", vm.suggested!!.slug)
        vm.open(vm.suggested!!)
        val again = newcomer()
        assertEquals("asked only once", Screen.Home, again.screen)
        assertEquals("py-start", again.suggested!!.slug)
    }

    @Test fun afterPythonComesMachineLearning() {
        val python = newcomer().catalog.tracks[0].lessons
        progress().edit().putString("path", "python").putStringSet("done", python.map { it.id.toString() }.toSet()).commit()
        assertEquals("ml-kya-hai", newcomer().suggested!!.slug)
    }

    @Test fun theCheckDecidesForThoseWhoKnowSome() {
        for ((right, first) in listOf(4 to "ml-kya-hai", 3 to "ml-kya-hai", 2 to "py-start", 0 to "py-start")) {
            clean()
            val vm = newcomer()
            answer(vm, right)
            assertTrue(vm.pathShown)
            assertEquals("$right right", first, vm.suggested!!.slug)
            assertTrue("it is no quiz: no streak, no score, nothing to revise", !vm.streak.doneToday && vm.quizBest.isEmpty() && vm.earned.isEmpty())
        }
    }

    @Test fun backLeavesTheCheckAndThenTheApp() {
        val vm = newcomer()
        vm.startCheck()
        assertFalse(vm.atRoot)
        assertTrue(vm.back())
        assertNull(vm.check)
        assertEquals(Screen.Start, vm.screen)
        assertTrue(vm.atRoot && !vm.back())
    }

    @Test fun skippingIsRememberedAndThePathCanBeChangedLater() {
        val vm = newcomer()
        vm.skipPath()
        assertEquals(Screen.Home, vm.screen)
        assertEquals("ml-kya-hai", vm.suggested!!.slug)
        assertEquals(Screen.Home, newcomer().screen)
        vm.open(vm.suggested!!)
        vm.back(); vm.back()
        vm.askPath()
        assertFalse("back goes home, not out of the app", vm.atRoot)
        vm.choosePath("python")
        assertEquals("the new path counts, not the lesson opened last", "py-start", vm.suggested!!.slug)
        assertTrue(vm.back())
        assertEquals(Screen.Home, vm.screen)
        vm.askPath()
        vm.back()
        assertEquals("a look changes nothing", "python", vm.path)
    }

    @Test fun theLastPythonLessonLeadsOnToMachineLearning() {
        val python = newcomer().catalog.tracks[0].lessons
        // Without the first lesson, which came later: whoever knew the rest is not sent back to it.
        progress().edit().putString("path", "python").putStringSet("done", python.drop(1).map { "${it.id}" }.toSet()).commit()
        val vm = newcomer()
        vm.open(python.last())
        assertNull(vm.next)
        assertTrue(vm.trackDone)
        assertEquals("ml-kya-hai", vm.suggested!!.slug)
    }

    @Test fun aBackupBringsTheChosenPath() {
        val old = newcomer()
        old.choosePath("python")
        val file = old.backup()
        clean()
        newcomer().let { it.skipPath(); assertTrue(it.restore(file)); assertEquals("python", it.path) }
        assertEquals("saved", "python", newcomer().path)
        clean()
        newcomer().let { it.choosePath("ml"); it.restore(file); assertEquals("this phone's choice stays", "ml", it.path) }
        clean()
        newcomer().let { it.restore(file.replace("\"path\": \"python\"", "\"path\": \"nowhere\"")); assertNull(it.path) }
        val before = org.json.JSONObject(file).apply { remove("path") }.toString()
        newcomer().let { it.choosePath("ml"); assertTrue(it.restore(before)); assertEquals("a file from before", "ml", it.path) }
    }

    @Test fun learnersFromBeforeKeepTheirPlace() {
        progress().edit().putInt("last", 3).putStringSet("done", setOf("1", "2", "3")).commit()
        val vm = newcomer()
        assertEquals("not sent back to the new first lesson", "py-functions", vm.suggested!!.slug)
        vm.askPath()
        assertFalse(vm.atRoot)
        assertTrue(vm.back())
        assertEquals(Screen.Home, vm.screen)
        vm.choosePath("python")
        assertEquals("py-functions", vm.suggested!!.slug)
        assertTrue("no beginner any more", vm.started)
        progress().edit().putInt("last", 6).putStringSet("done", (1..6).map { "$it" }.toSet()).commit()
        assertEquals("ml-kya-hai", newcomer().suggested!!.slug)
        progress().edit().putInt("last", 2).putStringSet("done", emptySet()).commit()
        newcomer().let { it.choosePath("python"); assertEquals("the lesson left unfinished", "py-lists-loops", it.suggested!!.slug) }
    }

    @Test fun whoeverHasBegunIsNotAsked() {
        progress().edit().putInt("last", 104).commit()
        assertEquals(Screen.Home, newcomer().screen)
        clean()
        progress().edit().putStringSet("done", setOf("101")).commit()
        assertEquals(Screen.Home, newcomer().screen)
    }
}
