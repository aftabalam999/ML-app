package org.navgurukul.mllab

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.RandomAccessFile

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NotebookTest {
    private val app = RuntimeEnvironment.getApplication()
    @Before fun clean() = listOf("progress", "cells", "notebooks").forEach { app.getSharedPreferences(it, 0).edit().clear().commit() }

    /** An open notebook with these cells, in an app that believes Python is there and has started. */
    private fun ready(vararg codes: String): LessonViewModel {
        val dir = File(app.noBackupFilesDir, "codelab/${JSONObject(File("src/main/assets/codelab.json").readText()).getString("version")}")
        dir.mkdirs()
        LessonViewModel(app).lab.files.forEach { RandomAccessFile(File(dir, it.name), "rw").use { f -> f.setLength(it.size) } }
        val vm = LessonViewModel(app)
        vm.newNotebook()
        repeat(codes.size - 1) { vm.addNotebookCell() }
        codes.forEachIndexed { i, code -> vm.saveCode(vm.lesson.cells[i], code) }
        return vm
    }
    private val LessonViewModel.cells get() = lesson.cells

    @Test fun codeIsKeptAndTheLearnersPlaceStays() {
        val vm = LessonViewModel(app)
        val lesson = vm.catalog.tracks[0].lessons[1]
        vm.open(lesson)
        vm.showNotebooks()
        vm.newNotebook()
        vm.saveCode(vm.cells[0], "a = 1")
        vm.addNotebookCell()
        vm.saveCode(vm.cells[1], "print(a)")
        vm.newNotebook()
        assertEquals("another notebook is empty", "", vm.code(vm.cells[0]))
        assertTrue(vm.back())
        assertEquals(Screen.Notes, vm.screen)
        assertTrue(vm.back())
        assertEquals(Screen.Home, vm.screen)
        assertEquals(lesson, vm.suggested)

        val again = LessonViewModel(app)
        assertEquals(listOf("Notebook 2", "Notebook 1"), again.notebooks.list.map { it.name })
        assertEquals(lesson, again.suggested)
        again.openNotebook(again.notebooks.list[1].id)
        assertEquals(listOf("a = 1", "print(a)"), again.cells.map(again::code))
        again.open(lesson)
        assertEquals("a lesson keeps its own code", lesson.cells[0].code, again.code(lesson.cells[0]))
    }

    @Test fun removingACellTakesOnlyThatOne() {
        val vm = ready("a", "b", "c")
        vm.removeNotebookCell(vm.cells[1])
        assertEquals(listOf("a", "c"), vm.cells.map(vm::code))
        assertEquals(listOf("Cell 1", "Cell 2"), vm.cells.map { it.title })
        vm.addNotebookCell()
        assertEquals("a new cell is empty and has a name of its own", "", vm.code(vm.cells[2]))
        assertEquals(3, vm.cells.map { it.id }.toSet().size)
        repeat(50) { vm.addNotebookCell() }
        assertEquals(Notebook.MOST_CELLS, vm.cells.size)
        vm.deleteNotebook(vm.notebooks.list[0].id)
        assertEquals(Screen.Notes, vm.screen)
        assertTrue(LessonViewModel(app).notebooks.all.isEmpty())
    }

    @Test fun cellsAboveRunFirstButNotEmptyOnes() {
        val vm = ready("a = 1", " ", "print(a)")
        vm.run(vm.cells[2]); vm.onReady(10)
        assertEquals(vm.cells[0].id, vm.runningCell)
        vm.onDone(1, 5, 30, emptyMap())
        assertEquals("the empty one is passed over", vm.cells[2].id, vm.runningCell)
        vm.onDone(2, 5, 30, emptyMap())
        assertNull(vm.runningCell)
        assertTrue("nothing here is marked", !vm.streak.doneToday && vm.done.isEmpty() && vm.challengeCorrect == null)
    }

    @Test fun aFailedCellDoesNotHoldUpTheOthers() {
        val vm = ready("print(x)", "print(1)")
        vm.run(vm.cells[1]); vm.onReady(10)
        vm.onError(1, "NameError", "name 'x' is not defined", 1)
        assertEquals("Cell 1 mein error hai.", vm.results[vm.cells[1].id]?.error)
        vm.run(vm.cells[1])
        assertEquals("the second Run goes on without it", vm.cells[1].id, vm.runningCell)
        vm.onDone(2, 5, 30, emptyMap())
        vm.saveCode(vm.cells[0], "x = 2")
        vm.run(vm.cells[1])
        assertEquals("changed, it gets another chance", vm.cells[0].id, vm.runningCell)
    }

    @Test fun anEndlessLoopDoesNotComeBackByItself() {
        val vm = ready("a = 1", "while True: pass", "print(a)")
        vm.run(vm.cells[1]); vm.onReady(10)
        vm.onDone(1, 5, 30, emptyMap())
        vm.onStopped(2, timedOut = false); vm.onReady(10)
        vm.run(vm.cells[2])
        assertEquals("Python is new, so the first cell runs again", vm.cells[0].id, vm.runningCell)
        vm.removeNotebookCell(vm.cells[1])
        assertEquals("not while something runs", 3, vm.cells.size)
        vm.onDone(3, 5, 30, emptyMap())
        assertEquals("but not the loop", vm.cells[2].id, vm.runningCell)
    }

    @Test fun theBackupCarriesNotebooks() {
        val old = ready("a = \"नमस्ते\"\nprint(a)", "")
        val id = old.notebooks.list[0].id
        old.notebooks.rename(id, "  Mera   khel ")
        val file = old.backup()
        clean()
        val new = LessonViewModel(app)
        assertTrue(new.restore(file))
        assertEquals(old.notebooks.all, LessonViewModel(app).notebooks.all)
        new.openNotebook(id)
        assertEquals("Mera khel", new.notebooks.all[id]!!.name)
        new.saveCode(new.cells[0], "naya")
        assertTrue(new.restore(file))
        assertEquals("this phone's code stays", "naya", new.notebooks.all[id]!!.cells[0].code)
    }

    @Test fun aStrangeBackupCannotBreakNotebooks() {
        val catalog = LessonViewModel(app).catalog
        fun read(notes: String) = Backup.parse("{\"app\":\"ml-lab\",\"notebooks\":$notes}", catalog, 0)!!.notebooks
        fun one(note: String) = read("{\"000000000000001\":$note}")
        assertTrue(read("{\"../x\":{\"name\":\"a\",\"cells\":[]}}").isEmpty())
        assertTrue(read("5").isEmpty() && one("5").isEmpty() && one("{\"name\":\"a\"}").isEmpty() && one("{\"name\":\" \",\"cells\":[\"1\"]}").isEmpty())
        assertEquals("never without a cell", listOf(""), one("{\"name\":\"a\",\"cells\":[]}").values.single().cells.map { it.code })
        assertEquals(listOf("ok"), one("{\"name\":\"a\",\"cells\":[5,null,\"ok\"]}").values.single().cells.map { it.code })
        assertEquals(Notebook.MOST_CELLS, one("{\"name\":\"a\",\"cells\":[${List(99) { "\"x\"" }.joinToString(",")}]}").values.single().cells.size)
    }

    @Test fun theFullestNotebooksFitInABackupThatCanBeReadBack() {
        val cells = List(Notebook.MOST_CELLS) { NoteCell(it, "x\"\n ".repeat(Notebook.LONGEST_CODE / 4)) }
        val all = (1..Notebook.MOST_NOTEBOOKS).associate { i -> i.toString().padStart(15, '0').let { it to Notebook(it, "n", cells) } }
        assertTrue(Backup(notebooks = all).toJson().toByteArray().size < Backup.MAX_BYTES)
        LessonViewModel(app).notebooks.restore(all)
        val vm = LessonViewModel(app)
        assertTrue(vm.notebooks.full)
        vm.newNotebook()
        assertEquals("full: no new ones", Notebook.MOST_NOTEBOOKS, vm.notebooks.all.size)
    }
}

/** Pictures go to app/build/screens/notebook, to look through. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class NotebookScreenTest {
    @get:Rule(order = 0) val clean = NewLearner()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    private fun picture(name: String) {
        rule.waitForIdle()
        rule.runOnUiThread {
            val view = rule.activity.window.decorView
            val picture = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(picture))
            File("build/screens/notebook").also { it.mkdirs() }.resolve("$name.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test fun writeRenameAndDelete() {
        rule.onNodeWithText("Abhi nahi, pehle app dekhna hai").performScrollTo().performClick()
        rule.onNodeWithText("Khaali notebook").performScrollTo()
        picture("home")
        rule.onNodeWithText("Khaali notebook").performClick()
        rule.onNodeWithText("Nayi notebook banao").performScrollTo().performClick()
        rule.onNodeWithText("Notebook 1").assertIsDisplayed()
        rule.onNodeWithText("Yahan Python likho").assertIsDisplayed()
        rule.onAllNodesWithText("Hatao").fetchSemanticsNodes().let { assertTrue("the only cell stays", it.isEmpty()) }
        picture("empty")
        fun cell(i: Int) = rule.activity.let { a -> androidx.lifecycle.ViewModelProvider(a)[LessonViewModel::class.java].lesson.cells[i].id }
        rule.onNodeWithTag("code-${cell(0)}").performTextInput("marks = [40, 55, 70]")
        rule.onNodeWithText("Naya cell jodo").performScrollTo().performClick()
        rule.onNodeWithTag("code-${cell(1)}").performScrollTo().performTextInput("print(sum(marks) / len(marks))")
        picture("two-cells")
        rule.onNodeWithTag("code-${cell(1)}").performTextReplacement("x".repeat(Notebook.LONGEST_CODE + 1))
        rule.onNodeWithText("Ek cell mein itna code nahi aata", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("code-${cell(1)}").assertTextContains("print(sum(marks) / len(marks))")

        rule.onNodeWithText("Naam badlo").performClick()
        rule.onNodeWithTag("notebook-name").performTextReplacement("")
        rule.onNodeWithText("Theek hai").assertIsNotEnabled()
        rule.onNodeWithTag("notebook-name").performTextInput("Marks ka hisaab")
        picture("rename")
        rule.onNodeWithText("Theek hai").performClick()
        rule.onNodeWithText("Marks ka hisaab").assertIsDisplayed()

        rule.onAllNodesWithText("Hatao")[1].performScrollTo().performClick()
        rule.onNodeWithText("Cell 2 hata dein?").assertIsDisplayed()
        rule.onNodeWithText("Hata do").performClick()
        rule.waitForIdle()
        assertTrue(rule.onAllNodesWithText("Cell 2").fetchSemanticsNodes().isEmpty())

        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithText("marks = [40, 55, 70]").performScrollTo().assertIsDisplayed()
        picture("list")
        rule.onNodeWithText("Marks ka hisaab").performClick()
        rule.onNodeWithText("Poori notebook hatao").performScrollTo().performClick()
        rule.onNodeWithText("Hata do").performClick()
        rule.onNodeWithText("Nayi notebook banao").assertIsDisplayed()
        assertTrue(rule.onAllNodesWithText("Marks ka hisaab").fetchSemanticsNodes().isEmpty())
    }
}
