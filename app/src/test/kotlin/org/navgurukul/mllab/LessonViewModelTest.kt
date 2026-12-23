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

    @Test fun stopWorksWhilePythonIsStillStarting() {
        // Stand-ins of the right size, so the lab counts as downloaded.
        val dir = File(RuntimeEnvironment.getApplication().noBackupFilesDir, "codelab/${JSONObject(File("src/main/assets/codelab.json").readText()).getString("version")}")
        dir.mkdirs()
        vm.lab.files.forEach { RandomAccessFile(File(dir, it.name), "rw").use { f -> f.setLength(it.size) } }
        val ready = LessonViewModel(RuntimeEnvironment.getApplication()).also { it.open(it.houses()) }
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
