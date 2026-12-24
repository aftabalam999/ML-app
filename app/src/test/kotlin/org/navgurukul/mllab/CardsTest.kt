package org.navgurukul.mllab

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Draws the cards of every lesson at the width of a small phone. Pictures go to app/build/screens/cards, to look through. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h9000dp-mdpi")
class CardsTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun everyLessonDraws() {
        val lessons = Catalog.parse(File("src/main/assets/courses.json").readText()) { File("src/main/assets/$it").readText() }.tracks.flatMap { it.lessons }
        var lesson by mutableStateOf(lessons.first())
        rule.setContent {
            MlTheme {
                Column(Modifier.background(Ink.page).padding(16.dp), Arrangement.spacedBy(14.dp)) {
                    lesson.cards.forEachIndexed { i, card -> CardView(card, Ink.tints[i % Ink.tints.size]) }
                }
            }
        }
        val folder = File("build/screens/cards").also { it.mkdirs() }
        lessons.forEach { next ->
            rule.runOnUiThread { lesson = next }
            rule.waitForIdle()
            rule.runOnUiThread {
                val view = rule.activity.window.decorView
                val picture = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                view.draw(Canvas(picture))
                File(folder, "${next.id}-${next.slug}.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
    }
}
