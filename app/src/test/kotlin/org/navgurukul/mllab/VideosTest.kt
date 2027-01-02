package org.navgurukul.mllab

import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.VideoView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.view.children
import androidx.lifecycle.ViewModelProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayInputStream
import java.io.File
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class VideosTest {
    @get:Rule(order = 0) val clean = NewLearner()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()
    @get:Rule val tmp = TemporaryFolder()

    @Test fun everyExplanationHasItsVideo() {
        val videos = Videos(File("src/main/assets/videos.json").readText(), tmp.root)
        assertEquals(File("src/main/assets/details").list()!!.map { it.removeSuffix(".json") }.toSet(), videos.slugs)
        videos.slugs.map { videos[it]!! }.forEach { v ->
            assertTrue("$v", v.size in 1_000_000..30_000_000 && v.sha256.length == 64 && v.seconds in 120..300)
            assertTrue(videos.url(v).startsWith("https://"))
        }
    }

    @Test fun aVideoMadeAgainReplacesTheOldOneAndNoOther() {
        fun sha(b: ByteArray) = MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }
        fun videos(a: String, b: String) = Videos(
            """{"baseUrl":"u/","videos":{"a":{"size":${a.length},"sha256":"${sha(a.toByteArray())}","seconds":9},"b":{"size":${b.length},"sha256":"${sha(b.toByteArray())}","seconds":9}}}""", tmp.root, {},
        ) { url, _ -> CodeLab.Response(ByteArrayInputStream((if (url == "u/a.mp4") a else b).toByteArray()), false) }
        val old = videos("old a", "b")
        for (s in old.slugs) old.loader(old[s]!!).download({}, { true })
        assertEquals("old a", old.file(old["a"]!!)!!.readText())
        val new = videos("new and longer a", "b")
        assertNull("the old file is not taken for the new one", new.file(new["a"]!!))
        new.loader(new["a"]!!).download({}, { true })
        assertEquals("new and longer a", new.file(new["a"]!!)!!.readText())
        assertNull("no space is lost to the old one", old.file(old["a"]!!))
        assertNotNull(new.file(new["b"]!!))
        new.remove(new["b"]!!)
        assertNull(new.file(new["b"]!!))
        assertNotNull(new.file(new["a"]!!))
    }

    private fun downloaded(v: Videos.Video) =
        File(rule.activity.noBackupFilesDir, "videos/${v.slug}/codelab/${v.sha256.take(12)}/${v.slug}.mp4").run { parentFile!!.mkdirs(); java.io.RandomAccessFile(this, "rw").use { it.setLength(v.size) } }

    @Test fun fromTheLessonToTheVideoAndBack() {
        val vm = ViewModelProvider(rule.activity)[LessonViewModel::class.java]
        val lesson = vm.catalog.lessons.first { it.slug == "knn" }
        rule.runOnUiThread { vm.skipPath(); vm.open(lesson); vm.moveTo("DETAIL") }
        rule.onNodeWithText("Ella se samjho").assertIsDisplayed()
        rule.picture("video", "card")
        if (!BuildConfig.INTERNET) {
            rule.onNodeWithText("Browser mein video kholo").performClick()
            assertEquals(vm.videos.url(vm.video!!), shadowOf(rule.activity).nextStartedActivity.dataString)
            return
        }
        assertFalse(vm.videoHere)
        // A file of the right size in its place stands for a finished download.
        val v = vm.video!!
        downloaded(v)
        rule.runOnUiThread { vm.open(lesson); vm.moveTo("DETAIL") }
        rule.picture("video", "ready")
        rule.onNodeWithText("Video dekho").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Roko").assertIsDisplayed()
        assertTrue("the lesson is not behind it", rule.onAllNodesWithText("Ella se samjho").fetchSemanticsNodes().isEmpty())
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE, rule.activity.requestedOrientation)
        fun player(v: View = rule.activity.window.decorView): VideoView? = v as? VideoView ?: (v as? ViewGroup)?.children?.firstNotNullOfOrNull(::player)
        assertTrue("the screen stays on while it plays", player()!!.keepScreenOn)
        rule.activity.sendBroadcast(Intent(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
        shadowOf(Looper.getMainLooper()).idle()
        rule.onNodeWithContentDescription("Chalao").assertIsDisplayed()
        assertFalse("it stops when the headphones are pulled out", vm.videoPlaying)
        assertFalse("a paused video lets the phone sleep", player()!!.keepScreenOn)
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithText("Ella se samjho").assertIsDisplayed()
        assertEquals("back closes the video, not the lesson", Screen.LessonOpen, vm.screen)
        assertEquals("a phone lying flat is turned back upright", ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, rule.activity.requestedOrientation)
        rule.mainClock.advanceTimeBy(1_500)
        rule.waitForIdle()
        assertEquals("and may then turn freely", ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, rule.activity.requestedOrientation)
        rule.onNodeWithText("Phone se hatao (${mb(v.size)} MB)").performScrollTo().performClick()
        rule.onNodeWithText("Video download karo (${mb(v.size)} MB)").assertIsDisplayed()
        rule.runOnUiThread { vm.open(vm.catalog.lessons.first { it.slug == "rl-kya-hai" }) }
        assertNull("a lesson without an explanation has none", vm.video)
    }

    @Test @Config(qualifiers = "w640dp-h360dp-land-xhdpi")
    fun aPhoneHeldSidewaysStaysSideways() {
        val vm = ViewModelProvider(rule.activity)[LessonViewModel::class.java]
        if (!BuildConfig.INTERNET) return // that version opens videos in the browser
        rule.runOnUiThread { vm.skipPath(); vm.open(vm.catalog.lessons.first { it.slug == "knn" }) }
        downloaded(vm.video!!)
        rule.runOnUiThread { vm.watch() }
        rule.waitForIdle()
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE, rule.activity.requestedOrientation)
        rule.runOnUiThread { vm.closeVideo() }
        rule.waitForIdle()
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, rule.activity.requestedOrientation)
    }

    @Test fun codeLettersAreAllEquallyWide() {
        val paint = android.graphics.Paint().apply { textSize = 40f; typeface = androidx.core.content.res.ResourcesCompat.getFont(rule.activity, R.font.droid_sans_mono) }
        assertEquals(1, "iW0O.=_ ".map { paint.measureText(it.toString()) }.toSet().size)
    }
}
