package org.navgurukul.mllab

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Stand-in colours until the Ella theme (word-power-android ui/Theme.kt) can be copied in.
object Ink {
    val brand = Color(0xFF1F5FBF)
    val miss = Color(0xFFC2410C)
    val good = Color(0xFF16703C)
    val text = Color(0xFF1B2430)
    val soft = Color(0xFF566273)
    val line = Color(0xFFD5DCE6)
    val page = Color(0xFFF6F8FB)
    val code = Color(0xFFEEF2F8)
}

@OptIn(ExperimentalTextApi::class)
private fun baloo(weight: Int) = Font(R.font.baloo2, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))
private val Baloo = FontFamily(baloo(500), baloo(700))

private val colors = lightColorScheme(
    primary = Ink.brand, onPrimary = Color.White, background = Ink.page, onBackground = Ink.text,
    surface = Color.White, onSurface = Ink.text, onSurfaceVariant = Ink.soft, outline = Ink.line, error = Ink.miss, secondaryContainer = Ink.line,
)

private val type = Typography().run {
    copy(
        titleLarge = titleLarge.copy(fontFamily = Baloo, fontWeight = FontWeight.Bold),
        titleMedium = titleMedium.copy(fontFamily = Baloo, fontWeight = FontWeight.Bold, fontSize = 18.sp),
        labelLarge = labelLarge.copy(fontFamily = Baloo, fontWeight = FontWeight.Bold, fontSize = 16.sp),
        bodyLarge = bodyLarge.copy(lineHeight = 24.sp, letterSpacing = 0.sp),
    )
}

@Composable
fun MlTheme(content: @Composable () -> Unit) = MaterialTheme(colors, typography = type) {
    CompositionLocalProvider(LocalContentColor provides Ink.text, content = content)
}
