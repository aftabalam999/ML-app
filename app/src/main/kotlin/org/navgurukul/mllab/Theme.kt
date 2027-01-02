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

// Laid out like NavGurukul's Ella app (pale page, raised white cards, pills, bright tiles) in ML Lab's own blue.
object Ink {
    val brand = Color(0xFF2F62E8)
    val brandSoft = Color(0xFFE1EAFF)
    val brandDeep = Color(0xFF1D3FA6)
    val accent = Color(0xFFD95F00)     // the second group in a picture, the Python track
    val accentSoft = Color(0xFFFFE8D5)
    val miss = Color(0xFFCF2E4B)
    val missSoft = Color(0xFFFFE3E8)
    val good = Color(0xFF3B7F0A)
    val goodSoft = Color(0xFFE3F4D3)
    val pink = Color(0xFFD6266F)
    val violet = Color(0xFF7C3FCB)
    val violetSoft = Color(0xFFEEE4FC)
    val text = Color(0xFF242428)
    val soft = Color(0xFF5E6370)
    val line = Color(0xFFDDE4F0)
    val edge = Color(0xFFCFD9EA)       // the raised edge under a card
    val page = Color(0xFFF0F6FF)
    val card = Color(0xFFFFFFFF)
    val code = Color(0xFF23242E)
    val codeText = Color(0xFFE7E9F5)
    val codeKeyword = Color(0xFFC4B5FD)
    val codeString = Color(0xFFA7E57A)
    val codeComment = Color(0xFF9AA3B5)
    val codeNumber = Color(0xFFFFB36B)

    /** Card backgrounds for reading, in turn. */
    val tints = listOf(Color(0xFFFFECDD), Color(0xFFE1EAFF), Color(0xFFE6F5D8), Color(0xFFFFE4EF), Color(0xFFEEE4FC))
    /** One colour per section of a track, in turn. White text on each is readable at heading size. */
    val sections = listOf(brand, good, violet, accent, pink, Color(0xFF0F7F86))
}

@OptIn(ExperimentalTextApi::class)
private fun baloo(weight: Int) = Font(R.font.baloo2, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))
/** Our own, because some phones (OnePlus) show their normal font for FontFamily.Monospace, and code then loses its columns. */
val CodeFont = FontFamily(Font(R.font.droid_sans_mono))
val Baloo = FontFamily(baloo(500), baloo(700), baloo(800))

private val colors = lightColorScheme(
    primary = Ink.brand, onPrimary = Color.White, primaryContainer = Ink.brandSoft, onPrimaryContainer = Ink.brandDeep,
    secondary = Ink.accent, onSecondary = Color.White, secondaryContainer = Ink.brandSoft, onSecondaryContainer = Ink.brandDeep,
    background = Ink.page, onBackground = Ink.text, surface = Ink.card, onSurface = Ink.text, surfaceVariant = Ink.brandSoft,
    onSurfaceVariant = Ink.soft, outline = Ink.line, outlineVariant = Ink.line, error = Ink.miss,
)

private val type = Typography().run {
    fun title(size: Int) = titleLarge.copy(fontFamily = Baloo, fontWeight = FontWeight.ExtraBold, fontSize = size.sp, lineHeight = (size * 1.25).sp, letterSpacing = 0.sp)
    copy(
        headlineLarge = title(34), headlineSmall = title(26), titleLarge = title(22), titleMedium = title(18),
        labelLarge = labelLarge.copy(fontFamily = Baloo, fontWeight = FontWeight.Bold, fontSize = 16.sp),
        // Small capitals above a title, as on a label.
        labelSmall = labelSmall.copy(fontFamily = CodeFont, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.2.sp),
        bodyLarge = bodyLarge.copy(fontSize = 16.sp, lineHeight = 25.sp, letterSpacing = 0.sp),
        bodyMedium = bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp),
    )
}

private val shapes = Shapes(small = RoundedCornerShape(10.dp), medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(26.dp))

@Composable
fun MlTheme(content: @Composable () -> Unit) = MaterialTheme(colors, shapes = shapes, typography = type) {
    CompositionLocalProvider(LocalContentColor provides Ink.text, content = content)
}
