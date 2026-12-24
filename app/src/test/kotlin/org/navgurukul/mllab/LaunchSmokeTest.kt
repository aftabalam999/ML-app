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

    @Test @Config(qualifiers = "+night") fun theClockStaysReadableInDarkMode() = rule.runOnUiThread {
        val window = rule.activity.window
        assertTrue("dark icons on the light page", androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars)
    }
}
