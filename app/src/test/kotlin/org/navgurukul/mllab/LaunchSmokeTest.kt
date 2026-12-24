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
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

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
        // No Google client id in a test build, so the login screen offers a way in.
        rule.onNodeWithText("Google account se login karo").assertIsDisplayed()
        shot("0-login")
        rule.onNodeWithText("Bina login ke aage badho").performClick()
        rule.onNodeWithText("Aaj kya seekhna hai?").assertIsDisplayed()
        rule.onNodeWithText("0 din ki streak").assertIsDisplayed()
        shot("0-home")
        // A test build has no update address, so the button says there is nothing newer.
        rule.onNodeWithText("Update check karo").performScrollTo().performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Tumhare paas sabse naya version hai.").fetchSemanticsNodes().isNotEmpty() }
        assertEquals("badges are hidden until the first one", 0, rule.onAllNodesWithText("Tumhare badges").fetchSemanticsNodes().size)
        rule.onNodeWithText("Python").performClick()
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
        rule.onNodeWithText("Step 1: ", substring = true).assertIsDisplayed()
        rule.onNodeWithText("10 steps").performClick()
        shot("2-samjho")
        rule.onNodeWithText("Chalao").performClick()
        shot("3-chalao")
        rule.onNodeWithTag("code-train").performScrollTo().performClick()
        rule.onNodeWithTag("code-train").performTextInput("# mera code\n")
        shot("4-code")
        rule.onAllNodesWithText("Run").onFirst().performScrollTo().performClick()
        rule.onNodeWithText("Python download karein?").assertIsDisplayed()
        rule.onNodeWithText("Baad mein").performClick()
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

    @Test fun thePhoneLearnsToReadDigits() {
        // Another test may already have been let in.
        rule.onAllNodesWithText("Bina login ke aage badho").let { if (it.fetchSemanticsNodes().isNotEmpty()) it.onFirst().performClick() }
        rule.onNodeWithText("Apna model banao").performScrollTo()
        shot("own-0-home")
        rule.onNodeWithText("Phone ko sikhao").performScrollTo().performClick()
        rule.onNodeWithText("Parkho").performClick()
        rule.onNodeWithText("Pehle model ko sikhao").assertIsDisplayed()
        rule.onAllNodesWithText("Sikhao").onFirst().performClick()
        rule.onNodeWithText("Ank 1 likho").assertIsDisplayed()
        repeat(5) { i ->
            val x = 4 + i * 0.4
            draw("$x,3 5.6,1 5.6,9")
            if (i == 0) shot("own-1-sikhao")
            rule.onNodeWithText("Sikha do: yeh 1 hai").performScrollTo().performClick()
            draw("3,3 4,1 6,1 7,${3 + i * 0.2} 6,5 3,9 7,9")
            rule.onNodeWithText("Sikha do: yeh 2 hai").performScrollTo().performClick()
            draw("3,2 5,1 7,${3 + i * 0.2} 5,5 7,7 5,9 3,8")
            rule.onNodeWithText("Sikha do: yeh 3 hai").performScrollTo().performClick()
        }
        rule.onNodeWithText("Model taiyar hai!").performScrollTo().assertIsDisplayed()
        shot("own-2-taiyar")
        rule.onNodeWithText("Ab parkho").performClick()
        draw("3.2,2.8 4.4,1.2 6,1 7,3.3 6,5.2 3,8.7 7,9")
        rule.onNodeWithText("Yeh toh 2 hai!").performScrollTo().assertIsDisplayed()
        shot("own-3-parkho")
        rule.onNodeWithText("Sahi pehchana").performScrollTo().performClick()
        rule.onNodeWithText("Pichhle 1 mein 1 sahi").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Agli drawing").performScrollTo().performClick()
        draw("3,3 5,1 5,9")
        rule.onNodeWithText("Galat hai").performScrollTo().performClick()
        rule.onNodeWithText("Asal mein kya likha tha?").assertIsDisplayed()
        shot("own-4-galat")
        rule.onAllNodesWithText("3").let { it[it.fetchSemanticsNodes().size - 1] }.performScrollTo().performClick()
        rule.onNodeWithText("Galti se bhi seekha", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Pichhle 2 mein 1 sahi").performScrollTo().assertIsDisplayed()
        // A letter it was never taught is not its mistake.
        rule.onNodeWithText("Agli drawing").performScrollTo().performClick()
        draw("2,8 5,1 8,8", "3,5 7,5")
        rule.onNodeWithText("Galat hai").performScrollTo().performClick()
        rule.onNodeWithText("Pichhle 3 mein 1 sahi").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Kuch aur likha tha").performScrollTo().performClick()
        rule.onNodeWithText("Pichhle 2 mein 1 sahi").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Data").performClick()
        rule.onNodeWithText("Model ki nazar se").assertIsDisplayed()
        shot("own-5-data")
        rule.onNodeWithText("Ank 3").performScrollTo()
        shot("own-6-data")
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithText("16 drawings sikhayi", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test @Config(qualifiers = "+night") fun theClockStaysReadableInDarkMode() = rule.runOnUiThread {
        val window = rule.activity.window
        assertTrue("dark icons on the light page", androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars)
    }
}
