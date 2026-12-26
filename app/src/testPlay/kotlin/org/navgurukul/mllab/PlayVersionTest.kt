package org.navgurukul.mllab

import android.app.Application
import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** What Google Play asks for, or forbids, and what we promise there. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class PlayVersionTest {
    @get:Rule(order = 0) val clean = NewLearner()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()
    private val app: Application = RuntimeEnvironment.getApplication()

    @Test fun itAsksForNothingButReminders() {
        val asked = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty()
            .filter { it.startsWith("android.permission.") }.toSet()
        assertEquals("no internet, no installing of apps", setOf("android.permission.POST_NOTIFICATIONS", "android.permission.RECEIVE_BOOT_COMPLETED"), asked)
    }

    @Test fun pythonIsInside() {
        val vm = LessonViewModel(app)
        assertEquals("nothing to download", LabState.Off, vm.labState)
        vm.lab.files.forEach { f ->
            val size = vm.lab.open(f.name)!!.use { input -> generateSequence(ByteArray(1 shl 16)) { it }.map { input.read(it) }.takeWhile { it >= 0 }.sumOf { it.toLong() } }
            assertEquals(f.name, f.size, size)
        }
        assertNull("only files on the list", vm.lab.open("../licences.txt"))
    }

    @Test fun noLoginAndNoUpdater() {
        rule.onNodeWithText("Tumhe Python kitna aata hai?").assertIsDisplayed()
        rule.onNodeWithText("Abhi nahi, pehle app dekhna hai").performScrollTo().performClick()
        rule.onNodeWithText("Naye versions Play Store se aate hain.").performScrollTo().assertIsDisplayed()
        for (gone in listOf("Logout", "Update check karo")) assertTrue(gone, rule.onAllNodesWithText(gone).fetchSemanticsNodes().isEmpty())
        rule.onNodeWithText("Privacy aur licences").performScrollTo().performClick()
        rule.onNodeWithText("Tumhara code, jawab,", substring = true).assertIsDisplayed()
        rule.onNodeWithText("Mozilla Public License", substring = true).performScrollTo().assertIsDisplayed()
    }
}
