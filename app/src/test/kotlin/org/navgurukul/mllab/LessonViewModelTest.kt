package org.navgurukul.mllab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LessonViewModelTest {
    private val vm = LessonViewModel(RuntimeEnvironment.getApplication()).also { it.open(it.houses()) }
    private fun LessonViewModel.houses() = catalog.tracks.flatMap { it.lessons }.first { it.slug == "linear-regression" }

    @Test fun backGoesOneScreenUp() {
        assertEquals(Screen.LessonOpen, vm.screen)
        assertTrue(vm.back())
        assertEquals("ml", (vm.screen as Screen.Lessons).track.id)
        assertTrue(vm.back())
        assertEquals(Screen.Home, vm.screen)
        assertTrue(!vm.back())
    }

    @Test fun homeSuggestsWhereToGoOn() {
        val fresh = LessonViewModel(RuntimeEnvironment.getApplication().also { it.getSharedPreferences("progress", 0).edit().clear().commit() })
        assertTrue(!fresh.started)
        assertEquals("ml-kya-hai", fresh.suggested!!.slug)
        val python = fresh.catalog.tracks[0].lessons
        fresh.open(python[1])
        assertEquals(python[1], fresh.suggested)
        val ml = fresh.catalog.tracks[1].lessons
        RuntimeEnvironment.getApplication().getSharedPreferences("progress", 0).edit().putInt("last", ml.last().id).putStringSet("done", ml.map { it.id.toString() }.toSet()).commit()
        assertEquals("after supervised comes data science", "pd-shuru", LessonViewModel(RuntimeEnvironment.getApplication()).suggested!!.slug)
        RuntimeEnvironment.getApplication().getSharedPreferences("progress", 0).edit().clear().putInt("last", python[1].id).commit()
        assertEquals("kept after a restart", python[1], LessonViewModel(RuntimeEnvironment.getApplication()).suggested)
    }

    @Test fun solvingTheChallengeIsRememberedAndEachLessonKeepsItsOwnCode() {
        val other = vm.catalog.tracks[0].lessons[0]
        vm.saveCode(vm.lesson.cells[0], "mera code")
        vm.open(other)
        assertEquals(other.cells[0].code, vm.code(other.cells[0]))
        assertTrue(vm.results.isEmpty() && vm.challengeCorrect == null)
        vm.open(vm.houses())
        assertEquals("mera code", vm.code(vm.lesson.cells[0]))
        vm.resetCode(vm.lesson.cells[0])
        assertEquals(vm.catalog.tracks[1].lessons[3], vm.next)
    }

    @Test fun aTrackIsDoneOnlyWhenEveryLessonIs() {
        val track = vm.catalog.tracks[0]
        fun withDone(ids: List<Int>) = LessonViewModel(RuntimeEnvironment.getApplication().also { it.getSharedPreferences("progress", 0).edit().putStringSet("done", ids.map { id -> id.toString() }.toSet()).commit() }).also { it.open(track.lessons.last()) }
        assertTrue("the last lesson alone is not the track", !withDone(listOf(track.lessons.last().id)).trackDone)
        assertTrue(withDone(track.lessons.map { it.id }).trackDone)
    }

    @Test fun eachStepKeepsItsPlaceUntilAnotherLessonOpens() {
        val padho = vm.place("READ")
        assertTrue(padho !== vm.place("RUN"))
        assertTrue(padho === vm.place("READ"))
        vm.open(vm.catalog.tracks[0].lessons[0])
        assertTrue(padho !== vm.place("READ"))
    }

    @Test fun helpOpensOneStepAtATimeAndClosesWithTheLesson() {
        assertEquals(0, vm.helpOpen)
        repeat(5) { vm.openHelp() }
        assertEquals("two hints, then the solution", 3, vm.helpOpen)
        vm.open(vm.catalog.tracks[0].lessons[0])
        assertEquals(0, vm.helpOpen)
    }

    @Test fun descentContinuesFromItsOwnLine() {
        vm.restartDescent()
        vm.descend(10)
        val left = vm.line
        vm.line = Line(-0.02, 90.0) // dragged on Dekho, or drawn by Python
        vm.openDescent()
        assertEquals(left, vm.line)
        assertEquals(10, vm.steps)
        val error = vm.error
        vm.descend(1)
        assertEquals(error, vm.errorBefore!!, 1e-9)
        assertTrue(vm.error < error)
        vm.restartDescent()
        assertNull(vm.errorBefore)
    }

    @Test fun pythonClosedWhileIdleIsNotAnError() {
        vm.onBroken("render process gone", outOfMemory = true)
        assertTrue(vm.results.isEmpty())
        assertEquals(LabState.Off, vm.labState)
    }

    /** A view model that believes Python is downloaded. */
    private fun readyToRun(): LessonViewModel {
        // Stand-ins of the right size, so the lab counts as downloaded.
        val dir = File(RuntimeEnvironment.getApplication().noBackupFilesDir, "codelab/${JSONObject(File("src/main/assets/codelab.json").readText()).getString("version")}")
        dir.mkdirs()
        vm.lab.files.forEach { RandomAccessFile(File(dir, it.name), "rw").use { f -> f.setLength(it.size) } }
        return LessonViewModel(RuntimeEnvironment.getApplication()).also { it.open(it.houses()) }
    }

    @Test fun aLaterCellFirstRunsTheEarlierOnesItNeeds() {
        val vm = readyToRun()
        val (first, second) = vm.catalog.tracks[1].lessons.first { it.slug == "knn" }.also(vm::open).cells
        vm.run(second)
        vm.onReady(10)
        assertEquals("the skipped cell goes first", first.id, vm.runningCell)
        vm.onDone(1, 5, 30, emptyMap())
        assertEquals(second.id, vm.runningCell)
        vm.onDone(2, 5, 30, emptyMap())
        assertNull(vm.runningCell)
        vm.run(second)
        assertEquals("not again while Python remembers it", second.id, vm.runningCell)
        vm.onDone(3, 5, 30, emptyMap())

        // Stop starts a new Python, which has forgotten everything.
        vm.run(second)
        vm.onStopped(4, timedOut = false)
        vm.onReady(10)
        vm.run(second)
        assertEquals(first.id, vm.runningCell)
        vm.onError(5, "NameError", "name 'x' is not defined", 1)
        assertNull("the later cell must not run after an error", vm.runningCell)
        assertEquals("Cell 1 mein error hai.", vm.results[second.id]?.error)

        // The challenge stands on its own.
        vm.run(vm.lesson.challenge.cell)
        assertEquals("challenge", vm.runningCell)
    }

    @Test fun pandasIsAskedForOnlyWhenTheCodeNeedsIt() {
        if (BuildConfig.PYTHON_INSIDE) return // the Play version never downloads
        val vm = readyToRun()
        vm.lab.files.filter { it.extra }.forEach { File(RuntimeEnvironment.getApplication().noBackupFilesDir, "codelab/${JSONObject(File("src/main/assets/codelab.json").readText()).getString("version")}/${it.name}").delete() }
        vm.open(vm.catalog.lessons.first { it.slug == "knn" })
        vm.run(vm.lesson.cells[0])
        assertTrue("old lessons go on without it", !vm.askDownload && vm.runningCell != null)
        vm.onReady(10); vm.onDone(1, 5, 30, emptyMap())
        vm.open(vm.catalog.lessons.first { it.slug == "pd-shuru" })
        vm.run(vm.lesson.cells[0])
        assertTrue(vm.askDownload)
        assertNull(vm.runningCell)
        vm.cancelAsk()
        vm.saveCode(vm.lesson.cells[0], "# import pandas\nprint('import pandas')")
        vm.run(vm.lesson.cells[0])
        assertTrue("a comment needs nothing", !vm.askDownload && vm.runningCell != null)
        // After Stop, Python is starting again. Code that needs pandas waits for that, and is then asked for it, not run without it.
        vm.onStopped(2, false)
        assertEquals(LabState.Starting, vm.labState)
        vm.saveCode(vm.lesson.cells[0], "import pandas as pd")
        vm.run(vm.lesson.cells[0])
        vm.onReady(10)
        assertTrue(vm.askDownload)
        assertNull(vm.runningCell)
    }

    @Test fun cellsDoNotReadWhatTheChallengeLeftBehind() {
        val vm = readyToRun()
        val lesson = vm.catalog.tracks[1].lessons.first { it.slug == "knn" }.also(vm::open)
        vm.run(lesson.cells[0]); vm.onReady(10); vm.onDone(1, 5, 30, emptyMap())
        vm.run(lesson.challenge.cell)
        vm.onDone(2, 5, 30, emptyMap())
        vm.run(lesson.cells[1])
        assertEquals("cell 1 makes its own model again first", lesson.cells[0].id, vm.runningCell)
    }

    @Test fun anUnfinishedLessonOpensWhereItWasLeft() {
        assertNull(vm.step)
        vm.moveTo("DO")
        val again = LessonViewModel(RuntimeEnvironment.getApplication()).also { it.open(it.houses()) }
        assertEquals("DO", again.step)
        again.open(again.catalog.tracks[0].lessons[0])
        assertNull("another lesson has its own step", again.step)
    }

    @Test fun quizKeepsTheBestScore() {
        fun play(vm: LessonViewModel, right: Int) {
            vm.restartQuiz()
            repeat(4) { i ->
                val q = vm.quiz.question
                vm.quiz.pick(if (i < right) q.right else q.options.last())
                vm.quiz.pick(q.right) // a second tap changes nothing
                vm.nextQuestion()
            }
            assertTrue(vm.quiz.finished)
            assertEquals(right, vm.quiz.score)
        }
        play(vm, 3)
        play(vm, 1)
        assertEquals(3, vm.quizBest[vm.lesson.id])
        assertEquals("kept after a restart", 3, LessonViewModel(RuntimeEnvironment.getApplication()).quizBest[vm.lesson.id])
        vm.restartQuiz()
        vm.nextQuestion()
        assertEquals("no going on without an answer", 0, vm.quiz.index)
    }

    @Test fun stopWorksWhilePythonIsStillStarting() {
        val ready = readyToRun()
        val cell = ready.lesson.cells.first()
        ready.run(cell)
        assertEquals(LabState.Starting, ready.labState)
        assertEquals(cell.id, ready.runningCell)
        ready.stop()
        assertEquals(LabState.Off, ready.labState)
        assertNull(ready.runningCell)
        assertEquals("Rok diya.", ready.results[cell.id]?.error)
    }

    @Test fun numbersStayReadableInEveryPhoneLanguage() {
        val before = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("mr-IN-u-nu-deva"))
            assertEquals("95.6", 95.6.oneDecimal())
            assertEquals("95.6", errorText(95.6))
            assertEquals("bahut bada", errorText(7.4e8))
            assertEquals("bahut bada", errorText(Double.POSITIVE_INFINITY))
            assertEquals("bahut bada", errorText(Double.NaN))
        } finally {
            Locale.setDefault(before)
        }
    }
}
