package org.navgurukul.mllab

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelProvider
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
import org.robolectric.annotation.GraphicsMode
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class InterviewAndCertificateTest {
    private val app = RuntimeEnvironment.getApplication()
    private val vm = LessonViewModel(app)
    private val deck = vm.catalog.decks.first { it.id == "interview" }

    @Test fun anInterviewCoversManyTopicsAndPrefersWhatIsNotKnown() {
        repeat(20) { seed ->
            val cards = MockInterview.from(deck, { false }, Random(seed)).cards
            assertEquals(MockInterview.QUESTIONS, cards.toSet().size)
            assertEquals("each from another topic", MockInterview.QUESTIONS, cards.map { c -> deck.groups.first { c in it.cards } }.toSet().size)
        }
        val new = deck.groups.map { it.cards.last() }.toSet()
        assertTrue(MockInterview.from(deck, { it !in new }, Random(1)).cards.all { it in new })
        assertEquals("all known is no reason to stop", 10, MockInterview.from(deck, { true }).cards.size)
    }

    @Test fun marksTeachTheCardsAndCountForTheDay() {
        vm.showInterview()
        assertNull(vm.interview)
        vm.startInterview()
        val run = vm.interview!!
        vm.markInterview(Mark.WELL)
        assertEquals("not before the answer was seen", 0, run.index)
        repeat(10) { i -> run.show(); vm.markInterview(if (i < 3) Mark.WELL else if (i == 3) Mark.PARTLY else Mark.NOT) }
        assertTrue(run.finished)
        assertEquals(run.cards.take(3).map { it.id }.toSet(), vm.known)
        assertTrue("a whole interview is a day's work", vm.streak.doneToday)
        vm.showCard(run.of(Mark.PARTLY).single())
        assertEquals(Screen.Cards(deck), vm.screen)
        vm.back()
        assertEquals("back to the result", Screen.Interview, vm.screen)
        assertTrue(vm.interview!!.finished)
        vm.back()
        assertEquals(Screen.Home, vm.screen)
        vm.show(deck); vm.back()
        assertEquals("from home, back to home", Screen.Home, vm.screen)
        vm.showInterview()
        assertNull("a finished one makes room", vm.interview)
    }

    @Test fun aCertificateNeedsTheWholeTrack() {
        val track = vm.catalog.tracks.first { it.id == "data" }
        fun with(ids: List<Int>) = LessonViewModel(app.also { it.getSharedPreferences("progress", 0).edit().putStringSet("done", ids.map { id -> "$id" }.toSet()).commit() })
        with(track.lessons.dropLast(1).map { it.id }).let { it.showCertificate(track); assertTrue(!it.hasCertificate(track) && it.screen !is Screen.Certified) }
        val done = with(track.lessons.map { it.id })
        done.showCertificate(track)
        assertEquals(Screen.Certified(track), done.screen)
        done.clock = { 1_800_000_000_000 }
        val day = done.finishedOn(track)
        done.clock = { 1_900_000_000_000 }
        assertEquals("the day stays", day, done.finishedOn(track))
        done.nameCertificate("  Asha   Devi ")
        done.nameCertificate("   ")
        assertEquals("Asha Devi", LessonViewModel(app).certificateName)
        assertFalse("the name is not in the backup, as promised", "Asha" in done.backup())
        done.back()
        assertEquals(Screen.Lessons(track), done.screen)
    }

    @Test fun theCertificateIsAPictureThatCanBeShared() {
        for (name in listOf("Asha Devi", "आशा देवी", "Venkatanarasimharajuvaripeta Subramaniam")) {
            val picture = draw(app, Certificate(name, "Reinforcement Learning", 29, Certificate.date(1_800_000_000_000)))
            assertEquals(1600 to 1130, picture.width to picture.height)
            val uri = save(app, picture)
            assertEquals("${app.packageName}.files", uri.authority)
            java.io.File(app.cacheDir, "certificates/ML-Lab-certificate.png").copyTo(java.io.File("build/screens/certificate-${name.length}.png").also { it.parentFile!!.mkdirs() }, overwrite = true)
        }
        assertEquals("15 January 2027", Certificate.date(1_800_000_000_000))
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class InterviewAndCertificateScreenTest {
    @get:Rule(order = 0) val clean = NewLearner()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()
    private val vm get() = ViewModelProvider(rule.activity)[LessonViewModel::class.java]

    @Test fun aWholeInterview() {
        rule.onNodeWithText("Abhi nahi, pehle app dekhna hai").performScrollTo().performClick()
        rule.onNodeWithText("Mock interview").performScrollTo()
        rule.picture("interview", "home")
        rule.onNodeWithText("Mock interview").performClick()
        rule.picture("interview", "welcome")
        rule.onNodeWithText("Interview shuru karo").performScrollTo().performClick()
        repeat(10) { i ->
            if (i == 0) rule.picture("interview", "question")
            rule.onNodeWithText("Jawab dekho").performScrollTo().performClick()
            if (i == 0) rule.picture("interview", "answer")
            rule.onNodeWithText(if (i % 2 == 0) "Achha bola" else "Nahi aaya").performScrollTo().performClick()
        }
        rule.onNodeWithText("5 / 10 achhe bole").assertIsDisplayed()
        rule.picture("interview", "result")
        val weak = vm.interview!!.of(Mark.NOT).last()
        rule.onNodeWithText(weak.title).performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Phir se yaad karna hai").let { } // the card is not known, so it offers "Yaad hai"
        rule.onAllNodesWithText(weak.lines[0].second).onFirst().assertIsDisplayed()
        rule.picture("interview", "card")
    }

    @Test fun aCertificateWithAName() {
        val track = vm.catalog.tracks.first { it.id == "python" }
        rule.activity.getSharedPreferences("progress", 0).edit().putStringSet("done", track.lessons.map { "${it.id}" }.toSet()).putString("path", "ml").commit()
        rule.runOnUiThread { rule.activity.viewModelStore.clear() }
        rule.activityRule.scenario.recreate()
        rule.runOnUiThread { vm.show(track) }
        rule.onNodeWithText("Apna certificate lo").performScrollTo().performClick()
        rule.onNodeWithText("Certificate banao").performScrollTo().assertIsNotEnabled()
        rule.onNodeWithTag("certificate-name").performTextInput("Asha Devi")
        rule.onNodeWithText("Certificate banao").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Certificate: Asha Devi, Python", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Share ya save karo").performScrollTo().assertIsDisplayed()
        rule.picture("certificate", "screen")
    }
}
