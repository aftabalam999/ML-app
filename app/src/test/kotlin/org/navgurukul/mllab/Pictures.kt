package org.navgurukul.mllab

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.test.ext.junit.rules.ActivityScenarioRule
import java.io.File

/** Saves what is on the screen to app/build/screens/[folder], to look through. Needs GraphicsMode NATIVE. */
fun <A : ComponentActivity> AndroidComposeTestRule<ActivityScenarioRule<A>, A>.picture(folder: String, name: String) {
    waitForIdle()
    runOnUiThread {
        val view = (activity as Activity).window.decorView
        val picture = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(picture))
        File("build/screens/$folder").also { it.mkdirs() }.resolve("$name.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
