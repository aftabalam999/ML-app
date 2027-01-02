package org.navgurukul.mllab

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private val FILES = File("src/main/assets/details").listFiles()!!.sortedBy { it.name }

/** An explanation with its films. */
internal fun read(file: File): Detail = Detail.parse(file.readText(), File("src/main/assets/films/${file.name}").takeIf { it.exists() }?.let { Film.parseAll(it.readText()) }.orEmpty())

/** Draws every long explanation at the width of a small phone into app/build/screens/details, to look through. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h12000dp-mdpi")
class DetailTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun everyExplanationDraws() {
        var detail by mutableStateOf(read(FILES.first()))
        rule.setContent { MlTheme { Column(Modifier.background(Ink.page).padding(16.dp), Arrangement.spacedBy(14.dp)) { detail.parts.forEachIndexed { i, part -> DetailPart(part, i + 1) } } } }
        FILES.forEach { file ->
            assertTrue("${file.name} belongs to a lesson", File("src/main/assets/lessons/${file.name}").exists())
            val next = read(file)
            assertTrue(file.name, next.parts.size in 5..10 && next.parts.all { it.title.isNotBlank() && it.blocks.isNotEmpty() })
            rule.runOnUiThread { detail = next }
            rule.picture("details", file.nameWithoutExtension)
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class DetailScreenTest {
    @get:Rule(order = 0) val clean = NewLearner()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    @Test fun fromPicturesToWordsToQuiz() {
        val vm = ViewModelProvider(rule.activity)[LessonViewModel::class.java]
        val lesson = vm.catalog.lessons.first { it.slug == "knn" }
        rule.runOnUiThread { vm.skipPath(); vm.open(lesson) }
        assertNotNull(vm.detail)
        rule.picture("detail", "padho")
        rule.onNodeWithText("Ab detail mein samjho").performScrollTo().performClick()
        rule.onNodeWithText(vm.detail!!.parts[0].title).assertIsDisplayed()
        rule.picture("detail", "detail")
        rule.onNodeWithText("Ab chhota quiz").performScrollTo().performClick()
        rule.onNodeWithText("SAWAAL 1 / 4").assertIsDisplayed()
        // The lesson with a graph has the most steps.
        rule.runOnUiThread { vm.open(vm.catalog.lessons.first { it.slug == "linear-regression" }) }
        rule.picture("detail", "seven-steps")
        for (step in listOf("Padho", "Detail", "Dekho", "Samjho", "Quiz", "Chalao", "Karo")) rule.onNodeWithText(step).assertIsDisplayed()
        rule.runOnUiThread { vm.open(vm.catalog.lessons.first { it.slug == "rl-kya-hai" }) }
        assertNull("a lesson without one has no such step", vm.detail)
        rule.waitForIdle()
        assertEquals(4, lesson.quiz.size)
    }
}
