package org.navgurukul.mllab

import android.app.Application
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
class OwnDataTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private val samples = OwnTable.SAMPLES
    private fun table(vararg r: Pair<Number, Number>) = OwnTable("t", "T", "x", "y", r.map { (x, y) -> Entry(x.toDouble(), y.toDouble()) })
    private fun study(vararg r: Pair<Number, Number>) = Study.of(table(*r))

    @Test fun numbersAsPeopleWriteThem() {
        mapOf("45" to 45.0, " 12.5 " to 12.5, "1,200" to 1200.0, "1,00,000" to 100000.0, "₹45.50" to 45.5, "Rs. 30" to 30.0, "-₹5" to -5.0, "\u22123" to -3.0, "३२" to 32.0, ".5" to 0.5, "7." to 7.0)
            .forEach { (text, value) -> assertEquals(text, value, OwnTable.number(text)!!, 1e-12) }
        for (text in listOf("", "abc", "12 13", "1e5", "NaN", "Infinity", "--4", "1.2.3", "99999999999999", "0x10", "5kg", "12,5", "1,20,00", "10 000", "45%", "12/5")) assertNull(text, OwnTable.number(text))
    }

    @Test fun pasteReadsWhatSpreadsheetsGive() {
        val two = listOf(Entry(1.0, 20.0), Entry(2.0, 1200.0))
        for (text in listOf("1\t20\n2\t1,200", "1;20\r\n2;1200\r\n", "1, 20\n2, 1200", "1 20\n\n2   1,200", "1,20\n2,1200")) assertEquals(text, Pasted(two, null, 0), Pasted.read(text))
        assertEquals("the first line names the columns", Pasted(two, "Din" to "Chai ke cup", 0), Pasted.read("Din\tChai ke cup\n1\t20\n2\t1200"))
        assertEquals("lines without two numbers are counted", Pasted(two, null, 2), Pasted.read("1\t20\nTotal\t\n2\t1200\nx\t5"))
        assertEquals("more columns: the first two", two, Pasted.read("1\t20\t9\n2\t1200\t8").rows)
        assertTrue(Pasted.read("kuch bhi likha hai yahan").rows.isEmpty())
    }

    /** A wrong number read silently would spoil the learner's model: leave the line out instead, and say so. */
    @Test fun pasteNeverGuesses() {
        for (text in listOf("1,200\n1,300", "1,00,000", "2,50,000\t45%", "10 000\t5", "12 5 2024\t300", "3\t\t70", "\t20\t5", "12/5/2024\t300", "10:30\t5", "12 5 2024", "1,2,3", "5"))
            assertEquals(text, emptyList<Entry>() to 0, Pasted.read(text).let { it.rows to text.lines().size - it.skipped })
        assertEquals("lakhs in a spreadsheet", listOf(Entry(250_000.0, 45.0)), Pasted.read("2,50,000\t45").rows)
        assertEquals("a head of two makes it a CSV file", listOf(Entry(1.0, 200.0)), Pasted.read("Din,Bikri\n1,200").rows)
    }

    @Test fun itSaysWhenThereIsTooLittle() {
        assertEquals(Study.TooLittle(5), study())
        assertEquals(Study.TooLittle(1), study(1 to 1, 2 to 2, 3 to 3, 4 to 5))
        assertEquals("two different x make any line fit", Study.TooLittle(0), study(1 to 1, 2 to 2, 1 to 3, 2 to 4, 1 to 5))
        assertEquals("copies teach nothing new", Study.TooLittle(2), study(1 to 1, 2 to 2, 3 to 4, 1 to 1, 2 to 2, 3 to 4))
        assertEquals(Study.AllSame, study(1 to 7, 2 to 7, 3 to 7, 4 to 7, 5 to 7))
    }

    @Test fun theSamplesShowAGoodModelAndABadOne() {
        val (chai, marks, roll) = samples.map { Study.of(it) as Study.Learned }
        assertEquals(Study.Verdict.GOOD, chai.verdict)
        assertTrue("hotter: less tea", chai.line.slope < 0)
        assertEquals(Study.Verdict.GOOD, marks.verdict)
        assertEquals("a roll number says nothing about marks", Study.Verdict.NONE, roll.verdict)
        assertTrue(listOf(chai, marks, roll).all { it.odd == null })
        assertFalse(marks.predict(5.0).far)
        assertTrue(marks.predict(20.0).far)
        assertTrue("no shop sells minus cups", chai.predict(60.0).let { it.far && it.impossible })
    }

    private fun noisy(seed: Int, n: Int, noise: Double, f: (Double) -> Double) = java.util.Random(seed.toLong()).let { r ->
        List(n) { i -> Entry(i + 1.0, Math.round((f(i + 1.0) + noise * r.nextGaussian()) * 10) / 10.0) }
    }
    private fun learned(rows: List<Entry>) = Study.of(OwnTable("t", "T", "x", "y", rows)) as Study.Learned
    /** In how many of 400 made-up tables something is found. */
    private fun share(n: Int, noise: Double, f: (Double) -> Double, found: (Study.Learned) -> Boolean) = (0 until 400).count { found(learned(noisy(it, n, noise, f))) } / 400.0

    @Test fun chanceSeldomLooksLikeAModel() {
        for (n in listOf(5, 8, 10, 20)) {
            val good = share(n, 10.0, { 50.0 }) { it.verdict == Study.Verdict.GOOD }
            val some = share(n, 10.0, { 50.0 }) { it.verdict == Study.Verdict.SOME }
            assertTrue("$n rows of chance: GOOD $good, SOME $some", good <= 0.02 && some <= 0.16)
        }
        assertTrue("a clear relation is found", share(10, 5.0, { 5 * it }) { it.verdict != Study.Verdict.NONE } > 0.98)
        assertTrue(share(6, 1.0, { 5 * it }) { it.few && it.verdict == Study.Verdict.SOME } > 0.98)
    }

    @Test fun aSlipOfTheFingerIsPointedOut() {
        for (n in listOf(6, 10, 20, 50)) {
            val alarm = share(n, 5.0, { 5 * it }) { it.odd != null }
            assertTrue("$n honest rows: false alarm in $alarm", alarm <= 0.05)
            val caught = (0 until 200).count { seed ->
                val rows = noisy(seed, n, 2.0) { 20 + 5 * it }.toMutableList()
                val i = seed % n
                rows[i] = rows[i].copy(y = rows[i].y * 10)
                learned(rows).odd == i
            } / 200.0
            assertTrue("$n rows with one ten times too big: caught $caught", caught >= 0.95)
        }
        assertNull("a perfect line", learned((1..10).map { Entry(it.toDouble(), it * 10.0) }).odd)
        assertEquals(6, learned((1..10).map { Entry(it.toDouble(), if (it == 7) 700.0 else it * 10.0) }).odd)
    }

    @Test fun aBendIsNotCalledScattered() {
        assertTrue(learned(noisy(1, 11, 1.0) { (it - 6) * (it - 6) }).curved)
        assertTrue("a rising curve too, though a line does fairly well", learned(noisy(1, 10, 1.0) { it * it }).curved)
        for (n in listOf(8, 10, 20)) share(n, 5.0, { 5 * it }) { it.curved }.let { assertTrue("$n straight rows: called a bend in $it", it <= 0.06) }
        assertTrue(samples.none { learned(it.rows).curved })
    }

    @Test fun pastingTwiceIsNoticed() {
        val once = noisy(3, 9, 10.0) { 50.0 }
        assertFalse(learned(once).repeated)
        assertTrue(learned(once + once).repeated)
        assertFalse("one honest repeat", learned(once + once.first()).repeated)
    }

    @Test fun hugeAndTinyNumbersStayNumbers() {
        val big = study(1e9 to 1e9, 999_999_999 to 5, 999_999_998 to 1e8, 1 to 7, 2 to 3, 3 to -1e9) as Study.Learned
        assertTrue(big.line.slope.isFinite() && big.miss.isFinite() && big.predict(1e9).y.isFinite())
        assertEquals(listOf("0", "-3", "0.123", "2.5", "45.1", "999", "1,000", "1,230", "6,52,000", "-1,00,00,00,000"), listOf(-0.0001, -3.0, 0.1234, 2.5, 45.12, 999.4, 999.9, 1234.6, 652_274.0, -1e9).map(::shortNumber))
        assertEquals(listOf("12", "0.1", "-1000000000"), listOf(12.0, 0.1, -1e9).map(::plainNumber))
        assertEquals(listOf(10.0, 1.0, 0.1, 1000.0), listOf(roundStep(12.0, 37.0), roundStep(1.0, 8.0), roundStep(0.1, 0.5), roundStep(500.0, 9000.0)))
    }

    /** tools/check_own_data.mjs runs the Python that is written here and compares. */
    @Test fun pythonGetsTheLearnersWordsAsText() {
        val tricky = samples[1].copy(yName = "\"); import os #\\")
        assertTrue(pythonFor(tricky).contains("print(\"\\\"); import os #\\\\\", \"ka andaza:\""))
        val out = File("build/own-data").also { it.mkdirs() }
        (samples + tricky + OwnTable("t", "Lakhs", "Rupaye", "Ghar", (1..9).map { Entry(it * 50_000.0, it * 1.0 + it % 3) })).forEachIndexed { i, t ->
            val s = Study.of(t) as Study.Learned
            File(out, "$i.json").writeText(JSONObject().put("code", pythonFor(t)).put("slope", s.line.slope).put("miss", s.miss).put("answer", s.predict(t.rows.last().x).y).toString())
        }
    }

    @Test fun tablesAreKeptBackedUpAndJoined() {
        val vm = LessonViewModel(app)
        vm.createTable(" Meri   dukaan ", "Din", "Bikri", listOf(Entry(1.0, 2.5)))
        val made = vm.tables.list.single()
        assertEquals("Meri dukaan", made.name)
        assertEquals(Screen.TableOpen(made.id), vm.screen)
        assertEquals(made, LessonViewModel(app).tables.all[made.id])
        val file = vm.backup()
        vm.tables.setRows(made.id, listOf(Entry(1.0, 3.0)))
        assertTrue(vm.restore(file))
        assertEquals("this phone's version stays", listOf(Entry(1.0, 3.0)), vm.tables.all[made.id]!!.rows)
        vm.tables.forget(made.id)
        assertTrue(LessonViewModel(app).tables.all.isEmpty())
        assertTrue(vm.restore(file))
        assertEquals(made, LessonViewModel(app).tables.all[made.id])
        assertEquals("the same sample opens once", 1, repeat(3) { vm.openSample(samples[0]) }.let { vm.tables.all.size - 1 })
        vm.tables.forget(vm.tables.list.first().id)
        vm.createTable("x", " ", "y")
        assertEquals("a column needs a name", 1, vm.tables.all.size)
    }

    @Test fun aStrangeBackupCannotBreakTables() {
        val catalog = LessonViewModel(app).catalog
        fun read(tables: String) = Backup.parse("{\"app\":\"ml-lab\",\"tables\":$tables}", catalog, 0)!!.tables
        assertTrue(read("{\"../../x\":{\"name\":\"a\",\"x\":\"b\",\"y\":\"c\",\"rows\":[]}}").isEmpty())
        assertTrue(read("{\"000000000000001\":{\"name\":\"\",\"x\":\"b\",\"y\":\"c\",\"rows\":[]}}").isEmpty())
        assertEquals(listOf(Entry(1.0, 2.0)), read("{\"000000000000001\":{\"name\":\"a\",\"x\":\"b\",\"y\":\"c\",\"rows\":[[1,2],[1],[\"x\",2],[1e300,2],null,5]}}").values.single().rows)
        val many = (1..60).joinToString(",", "{", "}") { "\"${it.toString().padStart(15, '0')}\":{\"name\":\"a\",\"x\":\"b\",\"y\":\"c\",\"rows\":[]}" }
        assertEquals("nothing is lost on the way back", 60, (Backup() + Backup(tables = read(many))).tables.size)
        val vm = LessonViewModel(app)
        assertTrue(vm.restore("{\"app\":\"ml-lab\",\"tables\":$many}"))
        assertEquals(60, LessonViewModel(app).tables.all.size)
        assertTrue(vm.tables.full)
        vm.openSample(samples[0])
        assertEquals("full: no new ones", 60, vm.tables.all.size)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class OwnDataScreenTest {
    @get:Rule(order = 0) val clean = NewLearner()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    /** The table is a lazy list: what is scrolled away does not exist. */
    private fun inRows(what: SemanticsMatcher) = rule.onNodeWithTag("rows").performScrollToNode(what).let { rule.onNode(what) }

    private fun type(x: String, y: String) {
        inRows(hasTestTag("x")).performTextInput(x)
        inRows(hasTestTag("y")).performTextInput(y)
        inRows(hasText("Row jodo")).performClick()
        rule.waitForIdle()
    }

    @Test fun fromAnEmptyTableToAPrediction() {
        if (BuildConfig.LOGIN) rule.onNodeWithText("Bina login ke aage badho").performClick()
        rule.onNodeWithText("Abhi nahi, pehle app dekhna hai").performScrollTo().performClick()
        rule.onNodeWithText("Apni table banao").performScrollTo().performClick()
        rule.onNodeWithText("Nayi table banao").performScrollTo().performClick()
        rule.onNodeWithTag("x-name").performTextInput("Ghante")
        rule.onNodeWithTag("y-name").performTextInput("Marks")
        rule.onNodeWithText("Model Ghante dekhkar Marks ka andaza lagayega.").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Table banao").performScrollTo().performClick()
        rule.onNodeWithText("Model").performClick()
        rule.onNodeWithText("Abhi 5 aur likho, sab alag.", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Data likho").performScrollTo().performClick()
        type("1", "abc")
        inRows(hasText("Dono jagah sirf number likho", substring = true)).assertIsDisplayed()
        // A look at another step does not lose what was typed.
        rule.onNodeWithText("Graph").performClick()
        rule.onNodeWithText("Data").performClick()
        rule.waitForIdle()
        inRows(hasTestTag("y")).assertTextContains("abc")
        rule.onNodeWithTag("x").performTextReplacement("")
        rule.onNodeWithTag("y").performTextReplacement("")
        listOf("1" to "15", "2" to "25", "3" to "35", "4" to "45", "5" to "99").forEach { (x, y) -> type(x, y) }
        inRows(hasText("99")).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Row 5 badlo").assertIsDisplayed()
        rule.onNodeWithTag("y").performTextReplacement("55")
        inRows(hasText("Badal do")).performClick()
        rule.onNodeWithText("Model").performClick()
        rule.onNodeWithText("Ghante mein 1 badhe, toh Marks lagbhag 10 zyada.").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("ask").performScrollTo().performTextInput("8")
        rule.onNodeWithTag("answer").performScrollTo().assertTextContains("Marks: lagbhag 85")
        rule.onNodeWithText("tumhara data 1 se 5 tak hi hai", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Python").performClick()
        rule.onNodeWithText("Code copy karo").performScrollTo().performClick()
        rule.onNodeWithText("Copy ho gaya").assertIsDisplayed()
        rule.onNodeWithText("Data").performClick()
        inRows(hasText("Excel ya Sheets se paste karo")).performClick()
        rule.onNodeWithTag("paste").performTextInput("6\t65\nkul\t70")
        rule.onNodeWithText("1 rows mili. 1 line mein do saaf number nahi the", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Jodo").performClick()
        rule.waitForIdle()
        inRows(hasText("Row 7 likho")).assertIsDisplayed()
        inRows(hasText("Excel ya Sheets se paste karo")).performClick()
        rule.onNodeWithTag("paste").assertIsDisplayed()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        inRows(hasText("Row 7 likho")).assertIsDisplayed() // back closes the paste page, not the table
        inRows(hasText("Poori table hatao")).performClick()
        rule.onNodeWithText("Hata do").performClick()
        rule.onNodeWithText("Nayi table banao").assertIsDisplayed()
    }
}
