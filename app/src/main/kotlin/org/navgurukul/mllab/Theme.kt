package org.navgurukul.mllab

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Our own look until the Ella theme (word-power-android ui/Theme.kt) can be copied in: warm paper, indigo and amber.
object Ink {
    val brand = Color(0xFF4338CA)      // indigo: buttons, links, the first group in a picture
    val brandSoft = Color(0xFFE8E6FB)
    val brandDeep = Color(0xFF2E2A8C)
    val accent = Color(0xFFD97706)     // amber: the second group in a picture, the Python track
    val accentSoft = Color(0xFFFDF0D9)
    val miss = Color(0xFFC2410C)
    val missSoft = Color(0xFFFCE8DF)
    val good = Color(0xFF15803D)
    val goodSoft = Color(0xFFDDF3E4)
    val text = Color(0xFF1F2333)
    val soft = Color(0xFF5B6072)
    val line = Color(0xFFE6DFD2)
    val page = Color(0xFFFAF6EE)
    val card = Color(0xFFFFFFFF)
    // The code editor is dark, like the editors learners will meet later.
    val code = Color(0xFF1E2235)
    val codeText = Color(0xFFE7E9F5)
    val codeKeyword = Color(0xFFC4B5FD)
    val codeString = Color(0xFF86EFAC)
    val codeComment = Color(0xFF94A3B8)
    val codeNumber = Color(0xFFFDBA74)
}

@OptIn(ExperimentalTextApi::class)
private fun baloo(weight: Int) = Font(R.font.baloo2, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))
val Baloo = FontFamily(baloo(500), baloo(700))

private val colors = lightColorScheme(
    primary = Ink.brand, onPrimary = Color.White, primaryContainer = Ink.brandSoft, onPrimaryContainer = Ink.brandDeep,
    secondary = Ink.accent, onSecondary = Color.White, secondaryContainer = Ink.brandSoft, onSecondaryContainer = Ink.brandDeep,
    background = Ink.page, onBackground = Ink.text, surface = Ink.card, onSurface = Ink.text, surfaceVariant = Ink.brandSoft,
    onSurfaceVariant = Ink.soft, outline = Ink.line, outlineVariant = Ink.line, error = Ink.miss,
)

private val type = Typography().run {
    fun title(size: Int) = titleLarge.copy(fontFamily = Baloo, fontWeight = FontWeight.Bold, fontSize = size.sp, lineHeight = (size * 1.25).sp, letterSpacing = 0.sp)
    copy(
        headlineLarge = title(34), headlineSmall = title(26), titleLarge = title(22), titleMedium = title(18),
        labelLarge = labelLarge.copy(fontFamily = Baloo, fontWeight = FontWeight.Bold, fontSize = 16.sp),
        bodyLarge = bodyLarge.copy(fontSize = 16.sp, lineHeight = 25.sp, letterSpacing = 0.sp),
        bodyMedium = bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp),
    )
}

private val shapes = Shapes(small = RoundedCornerShape(10.dp), medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(22.dp))

@Composable
fun MlTheme(content: @Composable () -> Unit) = MaterialTheme(colors, shapes = shapes, typography = type) {
    CompositionLocalProvider(LocalContentColor provides Ink.text, content = content)
}
