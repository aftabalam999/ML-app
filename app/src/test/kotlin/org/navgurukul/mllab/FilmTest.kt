package org.navgurukul.mllab

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private fun films(slug: String) = Film.parseAll(File("src/main/assets/films/$slug.json").readText())

/** Draws every frame of every film into app/build/screens/films, to look through: as the app draws them, on a small phone. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w900dp-h1300dp-mdpi")
class FilmPicturesTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun everyFrameDraws() {
        val all = File("src/main/assets/films").listFiles()!!.sortedBy { it.name }.flatMap { f -> films(f.nameWithoutExtension).map { (name, film) -> "${f.nameWithoutExtension}-$name" to film } }
        var film by mutableStateOf(all[0].second)
        rule.setContent {
            MlTheme {
                Column(Modifier.background(Ink.page).padding(8.dp), Arrangement.spacedBy(8.dp)) {
                    film.frames.indices.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { i -> Column(Modifier.width(288.dp)) { Stage(film, i, i) { 1f }; Text("${i + 1}. ${film.frames[i].say}", fontSize = 12.sp, lineHeight = 15.sp) } } }
                    }
                }
            }
        }
        all.forEach { (name, next) ->
            assertTrue(name, next.frames.size in 3..10 && next.frames.all { f -> f.say.isNotBlank() && f.shapes.map { it.id }.toSet().size == f.shapes.size })
            // An icon the app does not know would leave a hole.
            assertTrue(name, next.frames.all { f -> f.shapes.all { it.kind != "icon" || it.text in PICTURES } })
            rule.runOnUiThread { film = next }
            rule.picture("films", name)
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class FilmTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val film = films("kmeans").getValue("umar")
    private val last = film.frames.lastIndex

    private fun shown(i: Int) = rule.onNodeWithText(film.frames[i].say).assertExists()

    @Test fun framesOneByOne() {
        rule.setContent { MlTheme { FilmView(film) } }
        shown(0)
        rule.onNodeWithText("Peechhe").assertIsNotEnabled()
        repeat(last) { rule.onNodeWithText("Aage").performClick(); shown(it + 1) }
        rule.onNodeWithText("Aage").assertIsNotEnabled()
        rule.onNodeWithText("Peechhe").assertIsEnabled().performClick()
        shown(last - 1)
    }

    @Test fun playsToTheEndAndAgain() {
        rule.mainClock.autoAdvance = false
        rule.setContent { MlTheme { FilmView(film) } }
        rule.onNodeWithText("Play").performClick()
        rule.mainClock.advanceTimeBy(300)
        rule.onNodeWithText("Pause").assertExists()
        rule.mainClock.advanceTimeBy(stayMs(film.frames[0].say) + 200)
        shown(1)
        rule.onNodeWithText("Pause").performClick()
        rule.mainClock.advanceTimeBy(60_000)
        shown(1) // stopped means stopped
        rule.onNodeWithText("Play").performClick()
        rule.mainClock.advanceTimeBy(film.frames.sumOf { stayMs(it.say) } + 5_000)
        shown(last)
        rule.onNodeWithText("Phir se").performClick()
        rule.mainClock.advanceTimeBy(500)
        shown(0)
        rule.onNodeWithText("Pause").assertExists()
    }

    @Test fun aNewFilmStartsAtItsBeginning() {
        val other = films("kmeans").getValue("outlier")
        var now by mutableStateOf(film)
        rule.setContent { MlTheme { FilmView(now) } }
        repeat(last) { rule.onNodeWithText("Aage").performClick() }
        rule.runOnUiThread { now = other }
        rule.onNodeWithText(other.frames[0].say).assertExists()
    }

    @Test fun whatStaysGlidesAndTheRestFades() {
        val half = film.between(2, 3, 0.5f).associateBy { it.id } // the second centre goes from 25 to 50
        val (a, b) = listOf(2, 3).map { i -> film.frames[i].shapes.first { it.id == "c1" } }
        assertTrue(a.x != b.x)
        assertEquals((a.x + b.x) / 2, half.getValue("c1").x, 0.01f)
        assertEquals("new: fades in", 0.5f, half.getValue("i").alpha, 0.01f)
        assertEquals(film.frames[3].shapes, film.between(2, 3, 1f))
        assertEquals(film.frames[2].shapes.map { it.x }, film.between(2, 3, 0f).filter { it.alpha > 0 }.map { it.x })
    }
}
