package org.navgurukul.mllab

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

/** On the home screen only while some questions are waiting. */
@Composable
fun RevisionCard(vm: LessonViewModel) {
    val waiting = vm.due.size
    if (waiting == 0) return
    Panel {
        Label("Revision", Ink.violet)
        Text(if (waiting == 1) "1 purana sawaal taiyar hai" else "${minOf(waiting, Review.SITTING)} purane sawaal taiyar hain", style = MaterialTheme.typography.titleLarge)
        Text("Kuch din baad dobara jawab dene se cheezein lambe samay tak yaad rehti hain.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
        SideButton("Revision karo", onClick = vm::startRevision)
    }
}

@Composable
fun RevisionScreen(vm: LessonViewModel) {
    val run = vm.revision
    Column(Modifier.fillMaxSize().background(Ink.page).statusBarsPadding()) {
        TopBar("Revision", { vm.back() })
        // Every question starts at its top.
        key(run, run.index) {
            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(14.dp)) {
                if (!run.finished) QuestionView(run, vm.revisionItems[run.index].lesson.title, vm::pickRevision, vm::nextRevision)
                else {
                    val all = run.score == run.questions.size
                    Feedback("${run.score} / ${run.questions.size} yaad the", if (all) "Kamaal! Yeh sawaal ab kai din baad aayenge." else "Jo galat hue woh kal phir aayenge.", if (all) Ink.good else Ink.brandDeep, if (all) Ink.goodSoft else Ink.brandSoft, happy = true)
                    vm.newStreak?.let { NewStreakCard(it) }
                    if (vm.due.isNotEmpty()) SideButton("Aur revision karo", onClick = vm::startRevision)
                    MainButton("Home par jao") { vm.back() }
                }
            }
        }
    }
}

/** Saves the learner's work to a file of their choice, and brings it back. Android's own file picker needs no permission. */
@Composable
fun BackupPanel(vm: LessonViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Text and whether it is good news.
    var message by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val text = vm.backup()
            val saved = withContext(Dispatchers.IO) { runCatching { write(context, uri, text) }.isSuccess }
            message = if (saved) "Save ho gaya. File ko Drive ya kisi safe jagah rakho." to true else "File save nahi ho payi. Doosri jagah chuno." to false
        }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val text = withContext(Dispatchers.IO) { runCatching { read(context, uri) }.getOrNull() }
            message = if (text != null && vm.restore(text)) "Progress wapas aa gayi." to true else "Yeh ML Lab ki backup file nahi hai." to false
        }
    }
    // A few phones come without a file picker.
    fun tryTo(start: () -> Unit) { if (runCatching(start).isFailure) message = "Is phone mein file chunne wala app nahi mila." to false }
    Panel(padding = 16.dp) {
        Text("Progress ka backup", style = MaterialTheme.typography.titleMedium)
        Text("App hatane ya phone badalne par progress chali jaati hai. File mein save kar lo, phir kabhi bhi wapas laao.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
        SideButton("File mein save karo") { tryTo { save.launch("ML-Lab-backup.json") } }
        SideButton("File se wapas laao") { tryTo { open.launch(arrayOf("*/*")) } } // file apps often label .json as something else
        message?.let { (text, good) -> Text(text, color = if (good) Ink.good else Ink.miss, style = MaterialTheme.typography.bodyMedium) }
    }
}

private fun write(context: Context, uri: Uri, text: String) =
    // "wt" empties a longer old file first.
    (context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("no stream")).use { it.write(text.toByteArray()) }

private fun read(context: Context, uri: Uri): String =
    (context.contentResolver.openInputStream(uri) ?: throw IOException("no stream")).use { input ->
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            out.write(buffer, 0, n)
            if (out.size() > Backup.MAX_BYTES) throw IOException("too big for a backup")
        }
        out.toByteArray().decodeToString()
    }

/** A second choice next to a screen's main button. */
@Composable
fun SideButton(text: String, onClick: () -> Unit) =
    OutlinedButton(onClick, Modifier.fillMaxWidth().heightIn(min = 48.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = Ink.brand)) { Text(text) }
