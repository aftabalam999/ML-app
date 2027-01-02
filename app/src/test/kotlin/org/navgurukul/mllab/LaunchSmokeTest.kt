package org.navgurukul.mllab

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Opens the real first screen and walks the four steps. Pictures go to app/build/screens. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class LaunchSmokeTest {
    @get:Rule(order = 0) val clean = NewLearner()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    private fun shot(name: String) {
        val file = File("build/screens/$name.png").also { it.parentFile!!.mkdirs() }
        rule.waitForIdle()
        // captureToImage() waits for a real frame, which Robolectric never sends; draw the window ourselves.
        rule.runOnUiThread {
            val view = rule.activity.window.decorView
            val picture = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(picture))
            file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test fun everyStepOpens() {
        // Without a Google client id there is no login page: straight in.
        // A newcomer is asked where to start.
        rule.onNodeWithText("Tumhe Python kitna aata hai?").assertIsDisplayed()
        shot("start-1-ask")
        rule.onNodeWithText("Thoda bahut").performScrollTo().performClick()
        rule.onNodeWithText("Sawaal 1 / 4", ignoreCase = true).assertIsDisplayed()
        shot("start-2-check")
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithText("Bilkul nahi").performScrollTo().performClick()
        rule.onNodeWithText("Shuru karo: Pehla code").performScrollTo().assertIsDisplayed()
        shot("start-3-path")
        rule.onNodeWithText("Pehle app dekho").performScrollTo().performClick()
        rule.onNodeWithText("Pehle Python, phir machine learning.").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Aaj kya seekhna hai?").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("0 din ki streak").assertIsDisplayed()
        shot("0-home")
        // A test build has no update address, so the button says there is nothing newer.
        if (BuildConfig.SELF_UPDATE) {
            rule.onNodeWithText("Update check karo").performScrollTo().performClick()
            rule.waitUntil(5_000) { rule.onAllNodesWithText("Tumhare paas sabse naya version hai.").fetchSemanticsNodes().isNotEmpty() }
        }
        assertEquals("badges are hidden until the first one", 0, rule.onAllNodesWithText("Tumhare badges").fetchSemanticsNodes().size)
        // The suggestion above names the track too; the tile comes last.
        rule.onAllNodesWithText("Python").let { it[it.fetchSemanticsNodes().size - 1] }.performScrollTo().performClick()
        rule.onNodeWithText("Variables aur print").performClick()
        rule.onNodeWithText("Variable: value ka naam").assertIsDisplayed()
        rule.onNodeWithText("Ab chhota quiz").performScrollTo().performClick()
        rule.onNodeWithText("price naam mein 45 rakh do").performClick()
        rule.onNodeWithText("Sahi!").assertIsDisplayed()
        shot("0-quiz")
        rule.onNodeWithText("Agla sawaal").performScrollTo().performClick()
        rule.onNodeWithText("3 ** 2 ka jawab kya hai?").assertIsDisplayed()
        listOf("9", "house_price", "20").forEachIndexed { i, right ->
            rule.onNodeWithText(right).performClick()
            rule.onNodeWithText(if (i == 2) "Nateeja dekho" else "Agla sawaal").performScrollTo().performClick()
        }
        rule.onNodeWithText("Naya badge unlock hua!").assertIsDisplayed()
        rule.onNodeWithText("Full marks").assertIsDisplayed()
        rule.onNodeWithText("Badhiya!").performClick()
        rule.onNodeWithText("Streak shuru!").assertIsDisplayed()
        shot("0-padho")
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithText("Tumhare badges").performClick()
        rule.onNodeWithText("Full marks").assertIsDisplayed()
        assertEquals("locked badges are not listed", 0, rule.onAllNodesWithText("ML Lab champion").fetchSemanticsNodes().size)
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithText("Supervised Learning").performScrollTo().performClick()
        shot("0-lessons")
        // The list keeps its place while a lesson is open: the last lesson is still in view on the way back.
        rule.onNodeWithText("Project 2: pass hoga ya nahi?").performScrollTo().performClick()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithText("Project 2: pass hoga ya nahi?").assertIsDisplayed()
        rule.onNodeWithText("Linear regression").performScrollTo().performClick()
        rule.onNodeWithText("Linear regression").assertIsDisplayed()
        shot("0-cards")
        rule.onNodeWithText("Dekho").performClick()
        rule.onNodeWithText("Error 95.6").assertIsDisplayed()
        shot("1-dekho")
        rule.onNodeWithText("Samjho").performClick()
        rule.onNodeWithText("Next").performClick()
        rule.onNodeWithText("Step 1: ", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("10 steps").performClick()
        shot("2-samjho")
        rule.onNodeWithText("Chalao").performClick()
        shot("3-chalao")
        rule.onNodeWithTag("code-train").performScrollTo().performClick()
        rule.onNodeWithTag("code-train").performTextInput("# mera code\n")
        shot("4-code")
        rule.onAllNodesWithText("Run").onFirst().performScrollTo().performClick()
        if (!BuildConfig.PYTHON_INSIDE) {
            rule.onNodeWithText("Python download karein?").assertIsDisplayed()
            rule.onNodeWithText("Baad mein").performClick()
        }
        rule.onNodeWithText("Karo").performClick()
        rule.onNodeWithText("Ab tumhari baari").assertIsDisplayed()
        shot("5-khud-karo")
    }

    /** Draws lines through points on a board from 0 to 10. */
    private fun draw(vararg lines: String) = lines.forEach { line ->
        rule.onNodeWithTag("pad").performScrollTo().performTouchInput {
            val p = line.split(' ').map { it.split(',').let { (x, y) -> Offset(width * x.toFloat() / 10, height * y.toFloat() / 10) } }
            down(p[0])
            p.drop(1).forEach { moveTo(it) }
            up()
        }
    }

    @Test fun theSameDrawingAgainIsToldSo() {
        letIn()
        val vm = androidx.lifecycle.ViewModelProvider(rule.activity)[LessonViewModel::class.java]
        rule.runOnUiThread { vm.createOwn("Lines", listOf("khadi", "leti")) }
        fun told() = rule.onAllNodesWithText("Bilkul aisi drawing", substring = true).fetchSemanticsNodes().isNotEmpty()
        fun count() = vm.own.mine.single().examples.size
        fun teach(thing: String, line: String) { draw(line); rule.onNodeWithText("Sikha do: yeh $thing hai").performScrollTo().performClick(); rule.waitForIdle() }
        teach("khadi", "5,1 5,9")
        teach("leti", "1,5 9,5")
        assertEquals(2, count())
        assertTrue(!told())
        teach("khadi", "4,1 4,9") // elsewhere on the board, but the same to the model
        assertEquals(2, count())
        assertTrue("the learner is told why the count stands still", told())
        shot("own-9-same")
        draw("3,1 6,9")
        assertTrue("gone with the next line", !told())
        rule.onNodeWithText("Sikha do: yeh khadi hai").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(3, count())
        assertTrue(!told())
    }

    private fun letIn() = listOf("Abhi nahi, pehle app dekhna hai").forEach { text ->
        rule.onAllNodesWithText(text).let { if (it.fetchSemanticsNodes().isNotEmpty()) it.onFirst().performScrollTo().performClick() }
        rule.waitForIdle()
    }

    /** A digit, a little different each time [n]: the same drawing twice would count once. */
    private fun shape(digit: String, n: Int): String {
        val d = n % 5 * 0.2
        return mapOf("1" to "${4 + d},3 5.6,1 5.6,9", "2" to "3,3 4,1 6,1 7,${3 + d} 6,5 3,9 7,9", "3" to "3,2 5,1 7,${3 + d} 5,5 7,7 5,9 3,8").getValue(digit)
    }
    /** The number the screen asks for, as in "2 likho". */
    private fun asked(): String {
        rule.waitForIdle()
        val all = rule.onAllNodes(androidx.compose.ui.test.hasText(" likho", substring = true)).fetchSemanticsNodes()
        return all.flatMap { it.config[androidx.compose.ui.semantics.SemanticsProperties.Text] }.map { it.text }.first { it.matches(Regex("\\d+ likho")) }.substringBefore(' ')
    }

    @Test fun thePhoneLearnsToReadDigits() {
        // Another test may already have been let in.
        letIn()
        rule.onNodeWithText("Apna model").performScrollTo()
        shot("own-0-home")
        rule.onNodeWithText("Apna model").performScrollTo().performClick()
        rule.onNodeWithText("Hindi akshar").assertIsDisplayed()
        shot("own-1-list")
        rule.onNodeWithText("Number").performClick()
        rule.onNodeWithText("Quiz").performClick()
        rule.onNodeWithText("Pehle model ko sikhao").assertIsDisplayed()
        rule.onAllNodesWithText("Sikhao").onFirst().performClick()
        repeat(15) { i ->
            val digit = asked()
            draw(shape(digit, i / 3))
            if (i == 0) shot("own-2-sikhao")
            rule.onNodeWithText("Sikha do: yeh $digit hai").performScrollTo().performClick()
        }
        rule.onNodeWithText("Model taiyar hai!").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Ab quiz lo").performClick()
        repeat(10) { i ->
            val digit = asked()
            draw(shape(digit, i + 7))
            rule.onNodeWithText("Model se poochho").performScrollTo().performClick()
            rule.onNodeWithText("Sahi! Model ne padha: $digit").performScrollTo().assertIsDisplayed()
            if (i == 0) shot("own-3-quiz")
            rule.onNodeWithText(if (i == 9) "Nateeja dekho" else "Agla sawaal").performScrollTo().performClick()
        }
        rule.onNodeWithText("Naya badge unlock hua!").assertIsDisplayed()
        rule.onNodeWithText("Badhiya!").performClick()
        rule.onNodeWithText("10 / 10 sahi").performScrollTo().assertIsDisplayed()
        shot("own-4-result")
        rule.onNodeWithText("Khelo").performClick()
        draw("3.2,2.8 4.4,1.2 6,1 7,3.3 6,5.2 3,8.7 7,9")
        rule.onNodeWithText("Yeh jawab kahan se aaya?").performScrollTo().assertIsDisplayed()
        shot("own-5-khelo")
        rule.onNodeWithText("Data").performClick()
        rule.onNodeWithText("Model ki nazar se").assertIsDisplayed()
        // Up to 50: numbers of two digits on a wide board, and far fewer of them than fifty.
        rule.onAllNodesWithText("Sikhao").onFirst().performClick()
        rule.onNodeWithText("50").performScrollTo().performClick()
        rule.onNodeWithText("Tumhe 1 se 50 tak sab nahi likhna.", substring = true).performScrollTo().assertIsDisplayed()
        val number = asked()
        assertEquals("a number that teaches two digits at once", 2, number.length)
        draw("1,3 2,1 2,9")
        rule.onNodeWithText("Sikha do: yeh $number hai").performScrollTo().performClick()
        rule.onNodeWithText("2 ank alag-alag nahi dikhe.", substring = true).performScrollTo().assertIsDisplayed()
        draw("1,3 2,1 2,9", "6,3 7,1 8,3 7,5 6,9 8,9")
        shot("own-6-fifty")
        rule.onNodeWithText("Sikha do: yeh $number hai").performScrollTo().performClick()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithText("1 se 50 tak").assertIsDisplayed()
        // A model of the learner's own.
        rule.onNodeWithText("Naya model banao").performScrollTo().performClick()
        rule.onNodeWithTag("thing-0").performTextInput("billi")
        rule.onNodeWithTag("thing-1").performTextInput("kutta")
        rule.onNodeWithTag("name").performScrollTo().performTextInput("Mere jaanwar")
        shot("own-7-new")
        rule.onNodeWithText("Model banao").performScrollTo().performClick()
        rule.onNodeWithText("Mere jaanwar").assertIsDisplayed()
        val first = listOf("billi", "kutta").first { rule.onAllNodesWithText("Banao: $it").fetchSemanticsNodes().isNotEmpty() }
        draw("2,8 5,2 8,8 2,8")
        rule.onNodeWithText("Sikha do: yeh $first hai").performScrollTo().performClick()
        shot("own-8-mine")
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithText("billi, kutta").performScrollTo().assertIsDisplayed()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithText("2 model shuru").performScrollTo().assertIsDisplayed()
    }

    @Test fun repairingABugStartsFromItsBrokenCode() {
        letIn()
        rule.onNodeWithText("Bug pakdo").performScrollTo()
        shot("bug-0-home")
        rule.onNodeWithText("Bug pakdo").performClick()
        rule.onNodeWithText("ML KI GALTIYAN").performScrollTo().assertIsDisplayed()
        shot("bug-1-list")
        rule.onNodeWithText("Bill ka total").performScrollTo().performClick()
        rule.onNodeWithText("Chalta hai, jawab galat").assertIsDisplayed()
        rule.onNodeWithText("Pehle Run dabakar dekho", substring = true).performScrollTo().assertIsDisplayed()
        shot("bug-2-open")
        rule.onNodeWithText("Hint 1 dekho").performScrollTo().performClick()
        rule.onNodeWithText("Hint 2 dekho").performScrollTo().performClick()
        rule.onNodeWithText("Poora jawab dekho").performScrollTo().performClick()
        rule.onNodeWithText("POORA JAWAB").performScrollTo().assertIsDisplayed()
        shot("bug-3-help")
        rule.onAllNodesWithText("Run").onFirst().performScrollTo().performClick()
        if (!BuildConfig.PYTHON_INSIDE) {
            rule.onNodeWithText("Python download karein?").assertIsDisplayed()
            rule.onNodeWithText("Baad mein").performClick()
        }
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithText("0 / 15").assertIsDisplayed()
    }

    @Test @Config(qualifiers = "+night") fun theClockStaysReadableInDarkMode() = rule.runOnUiThread {
        val window = rule.activity.window
        assertTrue("dark icons on the light page", androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars)
    }
}
