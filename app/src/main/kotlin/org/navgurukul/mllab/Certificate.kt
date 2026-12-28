package org.navgurukul.mllab

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** What a certificate says. It is the app's word that the lessons were done on this phone, not an exam: it must never claim more. */
data class Certificate(val name: String, val track: String, val lessons: Int, val date: String) {
    companion object {
        const val LONGEST_NAME = 40
        fun tidyName(text: String) = text.replace(Regex("\\s+"), " ").trim().take(LONGEST_NAME).trim()
        fun date(millis: Long): String = SimpleDateFormat("d MMMM yyyy", Locale.ENGLISH).format(Date(millis))
    }
}

/** Draws it as a picture of 1600 by 1130 points, which prints well on A4. */
fun draw(context: Context, c: Certificate): Bitmap {
    val wide = 1600
    val high = 1130
    val picture = Bitmap.createBitmap(wide, high, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(picture)
    val bold = runCatching { ResourcesCompat.getFont(context, R.font.baloo2) }.getOrNull() ?: Typeface.DEFAULT_BOLD
    val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    canvas.drawColor(Ink.brand.toArgb())
    fill.color = android.graphics.Color.WHITE
    canvas.drawRoundRect(RectF(36f, 36f, wide - 36f, high - 36f), 40f, 40f, fill)
    fill.style = Paint.Style.STROKE
    fill.strokeWidth = 4f
    fill.color = Ink.brandSoft.toArgb()
    canvas.drawRoundRect(RectF(66f, 66f, wide - 66f, high - 66f), 26f, 26f, fill)
    /** One line in the middle, made smaller until it fits. */
    fun line(text: String, y: Float, size: Float, color: Int, face: Typeface = bold) {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color; typeface = face; textAlign = Paint.Align.CENTER }
        if (face == bold && Build.VERSION.SDK_INT >= 26) paint.fontVariationSettings = "'wght' 700" // one file holds all weights
        while (paint.measureText(text) > wide - 240 && paint.textSize > 34f) paint.textSize -= 2f
        canvas.drawText(TextUtils.ellipsize(text, paint, wide - 240f, TextUtils.TruncateAt.END).toString(), wide / 2f, y, paint)
    }
    val text = Ink.text.toArgb()
    val soft = Ink.soft.toArgb()
    val plain = Typeface.DEFAULT
    line("ML Lab", 200f, 64f, Ink.brand.toArgb())
    line("Certificate of Completion", 310f, 84f, text)
    line("This is to say that", 420f, 38f, soft, plain)
    line(c.name, 540f, 104f, Ink.brandDeep.toArgb())
    fill.style = Paint.Style.FILL
    fill.color = Ink.accent.toArgb()
    canvas.drawRoundRect(RectF(wide / 2f - 220, 580f, wide / 2f + 220, 588f), 4f, 4f, fill)
    line("completed all ${c.lessons} lessons and coding challenges of", 680f, 38f, soft, plain)
    line(c.track, 780f, 72f, text)
    line(c.date, 890f, 40f, text, plain)
    line("Self-paced learning in the ML Lab app. Not a supervised exam.", 990f, 30f, soft, plain)
    return picture
}

/** Puts the picture where only the app the learner picks may read it, and opens Android's list of apps to share with. */
private fun share(context: Context, uri: Uri) {
    val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = ClipData.newRawUri("", uri) // the list's own preview may read it too
    context.startActivity(Intent.createChooser(send, "Certificate share karo"))
}

fun save(context: Context, picture: Bitmap): Uri {
    val file = File(context.cacheDir, "certificates/ML-Lab-certificate.png").also { it.parentFile!!.mkdirs() }
    file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
    return FileProvider.getUriForFile(context, "${context.packageName}.files", file)
}

@Composable
fun CertificateScreen(vm: LessonViewModel, track: Track) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var problem by remember { mutableStateOf(false) }
    val made = vm.certificateName?.let { Certificate(it, track.title, track.lessons.size, Certificate.date(vm.finishedOn(track))) }
    var name by remember { mutableStateOf(vm.certificateName.orEmpty()) }
    Column(Modifier.fillMaxSize().background(Ink.page).statusBarsPadding()) {
        TopBar("Certificate", { vm.back() })
        Column(Modifier.fillMaxWidth().weight(1f).imePadding().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(14.dp)) {
            Text("${track.title} ke saare ${track.lessons.size} lessons poore!", style = MaterialTheme.typography.titleLarge)
            Panel {
                Text("Certificate par kya naam likhein?", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(name, { name = it.take(Certificate.LONGEST_NAME) }, Modifier.fillMaxWidth().testTag("certificate-name"), singleLine = true, label = { Text("Poora naam") }, keyboardOptions = KeyboardOptions(KeyboardCapitalization.Words))
                Text("Naam sirf isi phone mein rehta hai, jab tak tum khud share na karo.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
                if (Certificate.tidyName(name) != vm.certificateName) MainButton("Certificate banao", name.isNotBlank()) { vm.nameCertificate(name) }
            }
            if (made != null) {
                val picture = remember(made) { draw(context, made) }
                Image(picture.asImageBitmap(), "Certificate: ${made.name}, ${made.track}, ${made.date}", Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)))
                MainButton("Share ya save karo", color = Ink.good) {
                    scope.launch {
                        val uri = withContext(Dispatchers.IO) { runCatching { save(context, picture) }.getOrNull() }
                        problem = uri == null || runCatching { share(context, uri) }.isFailure
                    }
                }
                if (problem) Text("Share nahi ho paya. Phone mein thodi jagah khaali karke dobara dabao.", color = Ink.miss, style = MaterialTheme.typography.bodyLarge)
                Text("Yeh batata hai ki tumne app ke lessons poore kiye. Yeh kisi exam ka result nahi hai.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
