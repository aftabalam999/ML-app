package org.navgurukul.mllab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val band = Brush.linearGradient(listOf(Ink.brandDeep, Ink.brand))

/** The app's mark: dots with the line a model draws through them. */
@Composable
private fun Mark(modifier: Modifier, dots: Color = Color.White, line: Color = Ink.accent) = Canvas(modifier) {
    val points = listOf(0.12f to 0.80f, 0.30f to 0.72f, 0.42f to 0.50f, 0.60f to 0.46f, 0.74f to 0.24f, 0.90f to 0.20f)
    drawLine(line, Offset(size.width * 0.05f, size.height * 0.88f), Offset(size.width * 0.96f, size.height * 0.12f), size.width * 0.05f, StrokeCap.Round)
    points.forEach { (x, y) -> drawCircle(dots, size.width * 0.055f, Offset(size.width * x, size.height * y)) }
}

@Composable
fun LoginScreen(vm: LessonViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var problem by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(Ink.page).verticalScroll(rememberScrollState())) {
        Column(Modifier.fillMaxWidth().background(band).statusBarsPadding().padding(horizontal = 24.dp, vertical = 36.dp), Arrangement.spacedBy(10.dp)) {
            Mark(Modifier.size(84.dp))
            Text("ML Lab", color = Color.White, style = MaterialTheme.typography.headlineLarge)
            Text("Machine learning seekho: dekho, code chalao, khud karke dekho.", color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodyLarge)
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(24.dp), Arrangement.spacedBy(14.dp)) {
            Button({
                busy = true
                problem = null
                scope.launch {
                    problem = vm.account.signIn(context)
                    busy = false
                    vm.enter()
                }
            }, Modifier.fillMaxWidth().height(52.dp), enabled = vm.account.canSignIn && !busy) { Text("Google account se login karo") }
            problem?.let { Text(it, color = Ink.miss, style = MaterialTheme.typography.bodyLarge) }
            if (!vm.account.canSignIn) Panel {
                Text("Is test build mein Google login abhi set nahi hua hai.", style = MaterialTheme.typography.bodyLarge)
                OutlinedButton({ vm.account.enterWithoutLogin(); vm.enter() }) { Text("Bina login ke aage badho") }
            }
            Text("Login sirf tumhara naam jaanne ke liye hai. Tumhara code aur jawab isi phone mein rehte hain.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun HomeScreen(vm: LessonViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().background(Ink.page).verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth().background(band).statusBarsPadding().padding(horizontal = 20.dp, vertical = 24.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                Text("Namaste, ${vm.account.name.orEmpty()}", color = Color.White, style = MaterialTheme.typography.headlineSmall)
                Text("Aaj kya seekhna hai?", color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodyLarge)
            }
            Mark(Modifier.size(56.dp))
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(14.dp)) {
            vm.update?.let { update ->
                val bytes = vm.updateBytes
                Panel {
                    Text("Naya version aa gaya hai: ${update.versionName}", style = MaterialTheme.typography.titleMedium, color = Ink.good)
                    if (update.notes.isNotEmpty()) Text(update.notes, style = MaterialTheme.typography.bodyLarge)
                    if (bytes != null) {
                        Text("Download ho raha hai: ${(bytes / 100_000) / 10.0} / ${(update.size / 100_000) / 10.0} MB", style = MaterialTheme.typography.bodyLarge)
                        LinearProgressIndicator({ bytes.toFloat() / update.size }, Modifier.fillMaxWidth())
                    } else {
                        if (vm.updateFailed) Text("Update nahi ho paya. Internet check karke dobara try karo.", color = Ink.miss, style = MaterialTheme.typography.bodyLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(vm::installUpdate) { Text("Update karo") }
                            TextButton(vm::skipUpdate) { Text("Baad mein") }
                        }
                        Text("Tumhara code aur progress waise hi rahenge.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            vm.catalog.tracks.forEach { track ->
                val done = track.lessons.count { it.id in vm.done }
                val python = track.id == "python"
                Panel(onClick = { vm.show(track) }) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(if (python) Ink.accentSoft else Ink.brandSoft), Alignment.Center) {
                            if (python) Text("py", color = Ink.accent, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            else Mark(Modifier.size(36.dp), dots = Ink.brand, line = Ink.accent)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(track.title, style = MaterialTheme.typography.titleLarge)
                            Text("${track.lessons.size} lessons", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
                        }
                        Chevron()
                    }
                    Text(track.text, style = MaterialTheme.typography.bodyLarge)
                    Progress(done.toFloat() / track.lessons.size)
                    Text("$done / ${track.lessons.size} lessons poore", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                TextButton({ scope.launch { vm.account.signOut(context); vm.leave() } }) { Text("Logout") }
                Text("Version ${BuildConfig.VERSION_NAME}", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun LessonsScreen(vm: LessonViewModel, track: Track) {
    val done = track.lessons.count { it.id in vm.done }
    Column(Modifier.fillMaxSize().background(Ink.page)) {
        TopBar(track.title, { vm.back() })
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(10.dp)) {
            Panel {
                Text("$done / ${track.lessons.size} lessons poore", style = MaterialTheme.typography.titleMedium)
                Progress(done.toFloat() / track.lessons.size)
            }
            var number = 0
            track.sections.forEach { section ->
                Text(section.title, Modifier.padding(top = 10.dp, start = 4.dp), style = MaterialTheme.typography.titleMedium, color = Ink.soft)
                section.lessons.forEach { lesson ->
                    number++
                    Panel(onClick = { vm.open(lesson) }, padding = 12.dp) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            NumberDot(number, lesson.id in vm.done)
                            Text(lesson.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            Chevron()
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
