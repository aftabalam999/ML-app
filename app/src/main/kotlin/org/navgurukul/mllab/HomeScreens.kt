package org.navgurukul.mllab

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
private fun Page(content: @Composable () -> Unit) =
    Column(
        Modifier.fillMaxSize().background(Ink.page).statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        Arrangement.spacedBy(14.dp),
    ) { content() }

@Composable
private fun Card(onClick: () -> Unit, content: @Composable () -> Unit) =
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).clickable(onClick = onClick).heightIn(min = 56.dp).padding(16.dp),
        Arrangement.spacedBy(6.dp),
    ) { content() }

@Composable
fun LoginScreen(vm: LessonViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var problem by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    Page {
        Text("ML Lab", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(top = 48.dp))
        Text("Machine learning seekho: dekho, code chalao, khud karke dekho.", style = MaterialTheme.typography.bodyLarge)
        Button({
            busy = true
            problem = null
            scope.launch {
                problem = vm.account.signIn(context)
                busy = false
                vm.enter()
            }
        }, enabled = vm.account.canSignIn && !busy) { Text("Google account se login karo") }
        problem?.let { Text(it, color = Ink.miss, style = MaterialTheme.typography.bodyLarge) }
        if (!vm.account.canSignIn) {
            Text("Is test build mein Google login abhi set nahi hua hai.", style = MaterialTheme.typography.bodyLarge)
            OutlinedButton({ vm.account.enterWithoutLogin(); vm.enter() }) { Text("Bina login ke aage badho") }
        }
        Text("Login sirf tumhara naam jaanne ke liye hai. Tumhara code aur jawab isi phone mein rehte hain.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun HomeScreen(vm: LessonViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Page {
        Text("Namaste, ${vm.account.name.orEmpty()}", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 24.dp))
        vm.update?.let { update ->
            val bytes = vm.updateBytes
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).padding(16.dp), Arrangement.spacedBy(8.dp)) {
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
        Text("Aaj kya seekhna hai?", style = MaterialTheme.typography.titleLarge)
        vm.catalog.tracks.forEach { track ->
            Card({ vm.show(track) }) {
                Text(track.title, style = MaterialTheme.typography.titleLarge, color = Ink.brand)
                Text(track.text, style = MaterialTheme.typography.bodyLarge)
                Text("${track.lessons.count { it.id in vm.done }} / ${track.lessons.size} lessons poore", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
            }
        }
        TextButton({ scope.launch { vm.account.signOut(context); vm.leave() } }) { Text("Logout") }
        Text("Version ${BuildConfig.VERSION_NAME}", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun LessonsScreen(vm: LessonViewModel, track: Track) {
    Page {
        TextButton({ vm.back() }) { Text("‹ Wapas") }
        Text(track.title, style = MaterialTheme.typography.headlineSmall)
        var number = 0
        track.sections.forEach { section ->
            Text(section.title, style = MaterialTheme.typography.titleMedium, color = Ink.soft, modifier = Modifier.padding(top = 8.dp))
            section.lessons.forEach { lesson ->
                number++
                Card({ vm.open(lesson) }) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("$number. ${lesson.title}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        if (lesson.id in vm.done) Text("Ho gaya", color = Ink.good, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
