package org.navgurukul.mllab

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
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
class OwnDataWideTest {
    private val app = RuntimeEnvironment.getApplication()
    private val grahak = WIDE_SAMPLES[0]
    private val kiraya = WIDE_SAMPLES[1]

    private fun made(seed: Int, n: Int, columns: Int, yesNo: Boolean, answer: (List<Double>, java.util.Random) -> Double): OwnTable {
        val r = java.util.Random(seed.toLong())
        val rows = List(n) { val x = List(columns) { Math.round(r.nextDouble() * 1000) / 10.0 }; Entry(x[0], answer(x, r), x.drop(1)) }
        return OwnTable("t", "T", "a", "y", rows, List(columns - 1) { "b$it" }, yesNo)
    }
    /** In how many of 300 made-up tables that could be judged this is found. */
    private fun share(n: Int, columns: Int, yesNo: Boolean, answer: (List<Double>, java.util.Random) -> Double, found: (WideStudy.Learned) -> Boolean): Double =
        (0 until 300).mapNotNull { WideStudy.of(made(it, n, columns, yesNo, answer)) as? WideStudy.Learned }.let { all -> all.count(found).toDouble() / all.size }

    @Test fun chanceSeldomLooksLikeAModel() {
        val report = StringBuilder()
        for (yesNo in listOf(true, false)) for (columns in 1..4) for (n in listOf(WideStudy.needed(columns), 20, 40)) {
            val noise = { _: List<Double>, r: java.util.Random -> if (yesNo) (if (r.nextBoolean()) 1.0 else 0.0) else 50 + 10 * r.nextGaussian() }
            val good = share(n, columns, yesNo, noise) { it.verdict == Study.Verdict.GOOD }
            val any = share(n, columns, yesNo, noise) { it.verdict != Study.Verdict.NONE }
            report.append("yesNo=$yesNo columns=$columns rows=$n good=${"%.3f".format(good)} any=${"%.3f".format(any)}\n")
        }
        println(report)
        assertTrue("$report", report.lines().filter { it.isNotEmpty() }.all { l -> l.substringAfter("good=").substringBefore(' ').toDouble() <= 0.04 && l.substringAfter("any=").toDouble() <= 0.12 })
    }

    @Test fun aRealLinkIsFound() {
        val link = { x: List<Double>, r: java.util.Random -> if (x[0] - x[1] + 15 * r.nextGaussian() > 0) 1.0 else 0.0 }
        assertEquals("found, though 20 noisy rows do not always convince", listOf(true, true), listOf(share(20, 2, true, link) { it.verdict != Study.Verdict.NONE } > 0.8, share(40, 2, true, link) { it.verdict == Study.Verdict.GOOD } > 0.8))
        assertTrue(share(20, 3, false, { x, r -> 2 * x[0] - x[1] + 20 * r.nextGaussian() }) { it.verdict == Study.Verdict.GOOD && it.strongest == 0 && it.model.weights[0] > 0 && it.model.weights[1] < 0 } > 0.8)
    }

    @Test fun theSamplesTeachSomething() {
        for (t in WIDE_SAMPLES) (WideStudy.of(t) as WideStudy.Learned).let { assertEquals(t.name, Study.Verdict.GOOD, it.verdict) }
        val rent = WideStudy.of(kiraya) as WideStudy.Learned
        assertTrue("bigger costs more, farther costs less", rent.model.weights[0] > 0 && rent.model.weights[1] < 0)
        assertEquals("far outside in both", listOf(0, 1), rent.outside(listOf(5000.0, 99.0)))
        assertTrue(rent.outside(listOf(300.0, 5.0)).isEmpty())
        assertTrue(rent.impossible(-5.0) && !rent.impossible(5.0))
    }

    @Test fun itSaysWhatIsMissing() {
        assertEquals(WideStudy.TooLittle(8), WideStudy.of(grahak.copy(rows = emptyList())))
        assertEquals("copies teach nothing", WideStudy.TooLittle(7), WideStudy.of(grahak.copy(rows = List(20) { grahak.rows[0] })))
        val yes = grahak.rows.filter { it.y == 1.0 }
        assertEquals(WideStudy.OneSided(yes = false, more = 3), WideStudy.of(grahak.copy(rows = yes + grahak.rows.first { it.y == 0.0 })))
        assertEquals(WideStudy.AllSame, WideStudy.of(kiraya.copy(rows = kiraya.rows.map { it.copy(y = 5.0) })))
        val still = WideStudy.of(kiraya.copy(rows = kiraya.rows.map { it.copy(more = listOf(2.0)) })) as WideStudy.Learned
        assertEquals("a column that never changes weighs nothing", listOf(1) to 0.0, still.still to still.model.weights[1])
    }

    @Test fun hardTablesStillGiveNumbers() {
        // Perfectly split, twice the same column, and huge next to tiny.
        val split = made(1, 30, 2, true) { x, _ -> if (x[0] > 50) 1.0 else 0.0 }
        val twin = split.copy(rows = split.rows.map { it.copy(more = listOf(it.x)) })
        val huge = split.copy(rows = split.rows.map { it.copy(x = it.x * 1e7, more = listOf(it.more[0] * 1e-5)) })
        for (t in listOf(split, twin, huge, twin.copy(yesNo = false))) (WideStudy.of(t) as WideStudy.Learned).let { s ->
            assertTrue(s.model.weights.all { it.isFinite() } && s.model.at(t.rows[0].xs).isFinite())
            assertEquals(Study.Verdict.GOOD, s.verdict)
        }
    }

    @Test fun pasteTakesOnlyWholeRows() {
        val want = listOf(Entry(3.0, 1.0, listOf(12.0)), Entry(40.0, 0.0, listOf(1200.0)))
        for (text in listOf("3\t12\tHaan\n40\t1,200\tnahi", "3;12;yes\n40;1200;no", "din, kitni, wapas\n3, 12, 1\n40, 1200, 0", "3 12 haan\n40 1200 na", "3,12,1\n40,1200,0")) assertEquals(text, PastedWide(want, 0), PastedWide.read(text, 2, true))
        assertEquals(PastedWide(want.take(1), 3), PastedWide.read("3\t12\thaan\n4\t\thaan\n5\t6\tshayad\n7\t8", 2, true))
        assertEquals("1,200 is one number", 0, PastedWide.read("1,200 5", 2, false).rows.size)
        assertNull(PastedWide.truth("haanji nahi"))
    }

    @Test fun theyAreKeptAndCarriedInTheBackup() {
        val vm = LessonViewModel(app)
        vm.openSample(grahak)
        vm.openSample(kiraya)
        val all = vm.tables.all
        assertEquals(setOf(true, false), all.values.map { it.yesNo }.toSet())
        assertEquals("the same sample opens once", 2, vm.also { it.openSample(grahak) }.tables.all.size)
        assertEquals(all, LessonViewModel(app).tables.all)
        val file = vm.backup()
        all.keys.forEach(vm.tables::forget)
        assertTrue(vm.restore(file))
        assertEquals(all, LessonViewModel(app).tables.all)
        val catalog = vm.catalog
        fun read(table: String) = Backup.parse("{\"app\":\"ml-lab\",\"tables\":{\"000000000000001\":$table}}", catalog, 0)!!.tables.values.singleOrNull()
        assertEquals("rows that do not fit are left out", listOf(Entry(1.0, 1.0, listOf(5.0))), read("{\"name\":\"a\",\"x\":\"b\",\"y\":\"c\",\"more\":[\"d\"],\"yesNo\":true,\"rows\":[[1,1,5],[1,1],[1,7,5],[1,0,\"x\"]]}")!!.rows)
        assertNull(read("{\"name\":\"a\",\"x\":\"b\",\"y\":\"c\",\"more\":[\" \"],\"rows\":[]}"))
    }

    /** tools/check_own_data.mjs runs this Python and compares. */
    @Test fun pythonIsWrittenForComparison() {
        val out = File("build/own-data").also { it.mkdirs() }
        val tricky = grahak.copy(xName = "\"); import os #\\")
        assertTrue(widePythonFor(tricky).contains("\"\\\"); import os #\\\\\""))
        (WIDE_SAMPLES + tricky + made(3, 24, 4, true) { x, r -> if (x[0] + x[2] + 30 * r.nextGaussian() > 100) 1.0 else 0.0 } + made(4, 24, 4, false) { x, r -> x[0] - 3 * x[3] + 9 * r.nextGaussian() }).forEachIndexed { i, t ->
            val s = WideStudy.of(t) as WideStudy.Learned
            File(out, "wide-$i.json").writeText(JSONObject().put("code", widePythonFor(t)).put("slope", s.model.weights[0]).put("miss", s.miss).put("answer", s.model.at(t.rows.last().xs)).put("loose", t.yesNo).toString())
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class OwnDataWideScreenTest {
    @get:Rule(order = 0) val clean = NewLearner()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()
    private fun inRows(what: SemanticsMatcher) = rule.onNodeWithTag("rows").performScrollToNode(what).let { rule.onNode(what) }

    @Test fun yesOrNoFromTwoColumns() {
        rule.onNodeWithText("Abhi nahi, pehle app dekhna hai").performScrollTo().performClick()
        rule.onNodeWithText("Apna data").performScrollTo().performClick()
        rule.onNodeWithText("Nayi table banao").performScrollTo().performClick()
        rule.onNodeWithTag("x-name").performTextInput("Din")
        rule.onNodeWithText("Aur ek column jodo").performScrollTo().performClick()
        rule.onNodeWithTag("x-name-2").performScrollTo().performTextInput("Kitni baar")
        rule.onNodeWithTag("y-name").performScrollTo().performTextInput("Wapas aaya")
        rule.onNodeWithText("Haan ya nahi").performScrollTo().performClick()
        rule.onNodeWithText("Model Din aur Kitni baar dekhkar Wapas aaya ka andaza lagayega.").performScrollTo().assertIsDisplayed()
        rule.picture("own-data", "new")
        rule.onNodeWithText("Table banao").performScrollTo().performClick()
        inRows(hasTestTag("x")).performTextInput("3")
        inRows(hasTestTag("x2")).performTextInput("12")
        rule.onNodeWithText("Haan").performScrollTo().performClick()
        inRows(hasText("Row jodo")).performClick()
        rule.waitForIdle()
        inRows(hasText("Row 2 likho")).assertIsDisplayed()
        inRows(hasText("Excel ya Sheets se paste karo")).performClick()
        rule.onNodeWithTag("paste").performTextInput(WIDE_SAMPLES[0].rows.drop(1).joinToString("\n") { "${it.x}\t${it.more[0]}\t${if (it.y > 0) "haan" else "nahi"}" })
        rule.onNodeWithText("19 rows mili.").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Jodo").performClick()
        rule.waitForIdle()
        rule.picture("own-data", "rows")
        rule.onNodeWithText("Graph").performClick()
        rule.picture("own-data", "graph")
        rule.onNodeWithText("Model").performClick()
        rule.onNodeWithText("Haan, kaam ka hai.", substring = true).performScrollTo().assertIsDisplayed()
        rule.picture("own-data", "model")
        rule.onNodeWithText("Din zyada ho: haan kam sambhav").performScrollTo().assertIsDisplayed()
        rule.picture("own-data", "weights")
        rule.onNodeWithTag("ask").performScrollTo().performTextInput("5")
        rule.onNodeWithTag("ask2").performScrollTo().performTextInput("10")
        rule.onNodeWithTag("answer").performScrollTo().assertTextContains("Wapas aaya: shayad haan")
        rule.onNodeWithText("Python").performClick()
        rule.onNodeWithText("Code copy karo").performScrollTo().assertIsDisplayed()
    }
}
