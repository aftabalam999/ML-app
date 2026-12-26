package org.navgurukul.mllab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(vm: LessonViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var problem by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    // Blue to the bottom edge on any phone. It scrolls when a small phone or large text makes it taller than the screen.
    Column(Modifier.fillMaxSize().background(Ink.brand).verticalScroll(rememberScrollState())) {
        Column(Modifier.fillMaxWidth().background(Ink.page).statusBarsPadding().padding(start = 24.dp, end = 24.dp, top = 40.dp), Arrangement.spacedBy(8.dp)) {
            Text("ML Lab", style = MaterialTheme.typography.headlineLarge)
            Text("Machine learning seekho: dekho, code chalao, khud karke dekho.", color = Ink.soft, style = MaterialTheme.typography.bodyLarge)
        }
        Dotty(Modifier.fillMaxWidth().background(Ink.page).height(220.dp).padding(top = 12.dp))
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(24.dp), Arrangement.spacedBy(14.dp)) {
            MainButton("Google account se login karo", vm.account.canSignIn && !busy, Ink.text) {
                busy = true
                problem = null
                scope.launch {
                    problem = vm.account.signIn(context)
                    busy = false
                    vm.enter()
                }
            }
            problem?.let { Text(it, Modifier.clip(RoundedCornerShape(16.dp)).background(Ink.missSoft).padding(12.dp), color = Ink.miss, style = MaterialTheme.typography.bodyLarge) }
            if (!vm.account.canSignIn) {
                Text("Is test build mein Google login abhi set nahi hua hai.", color = Color.White, style = MaterialTheme.typography.bodyLarge)
                MainButton("Bina login ke aage badho", color = Ink.text) { vm.account.enterWithoutLogin(); vm.enter() }
            }
            Text("Login sirf tumhara naam jaanne ke liye hai. Tumhara code aur jawab isi phone mein rehte hain.", color = Color.White, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun HomeScreen(vm: LessonViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().background(Ink.page).statusBarsPadding().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Namaste, ${vm.account.name.orEmpty()}!", style = MaterialTheme.typography.headlineSmall)
                Text("Aaj kya seekhna hai?", color = Ink.soft, style = MaterialTheme.typography.bodyLarge)
            }
            // Dotty looks over the streak, glad once today's work is done.
            Dotty(Modifier.width(118.dp).height(72.dp).offset(y = 16.dp), happy = vm.streak.doneToday)
        }
        StreakCard(vm.streak)
        // Badges stay a surprise: nothing here until the first one is earned.
        if (vm.earned.isNotEmpty()) BadgeRow(vm)
        ReminderOffer(vm)
        vm.suggested?.let { lesson ->
            Panel {
                Label(if (vm.started) "Yahan se aage" else "Pehla lesson")
                Text(lesson.title, style = MaterialTheme.typography.titleLarge)
                Text(vm.catalog.trackOf(lesson).title, color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
                if (vm.path == "python" && vm.catalog.trackOf(lesson).id == "python") Text("Pehle Python, phir machine learning.", style = MaterialTheme.typography.bodyLarge)
                MainButton(if (vm.started) "Aage badho" else "Shuru karo") { vm.open(lesson) }
                TextButton(vm::askPath, Modifier.fillMaxWidth()) { Text("Raasta badlo") }
            }
        } ?: Panel {
            Text("Badhai ho! Saare lessons poore ho gaye.", style = MaterialTheme.typography.titleLarge)
        }
        RevisionCard(vm)
        OwnModelCard(vm)
        TablesCard(vm)
        BugCard(vm)
        Text("Kya padhna hai?", style = MaterialTheme.typography.titleMedium)
        vm.catalog.tracks.chunked(if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f) 1 else 2).forEach { pair ->
            Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) { pair.forEach { TrackTile(vm, it, Modifier.weight(1f)) } }
        }
        vm.catalog.decks.forEach { DeckPanel(vm, it) }
        ReminderPanel(vm)
        BackupPanel(vm)
        UpdatePanel(vm)
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            About()
            if (BuildConfig.LOGIN) TextButton({ scope.launch { vm.account.signOut(context); vm.leave() } }) { Text("Logout") }
        }
    }
}

private class Tile(val color: Color, val edge: Color, val mascot: Color)

@Composable
private fun TrackTile(vm: LessonViewModel, track: Track, modifier: Modifier) {
    val look = when (track.id) {
        "python" -> Tile(Ink.accent, Color(0xFFB04C00), Color(0xFFFFC38F))
        "ml" -> Tile(Ink.good, Color(0xFF2C6106), Color(0xFFB5E08A))
        "unsupervised" -> Tile(Ink.violet, Color(0xFF5B2A9C), Color(0xFFD9BEFA))
        "pytorch" -> Tile(Ink.pink, Color(0xFF8E1549), Color(0xFFFFB3D1))
        "aiengineer" -> Tile(Ink.brand, Ink.brandDeep, Color(0xFFB9CDFF))
        "software" -> Tile(Color(0xFF4B5563), Color(0xFF2B323C), Color(0xFFCBD3DF))
        else -> Tile(Color(0xFF0F7F86), Color(0xFF0A5A5F), Color(0xFF9ADFE3))
    }
    Box(modifier.fillMaxHeight().heightIn(min = 200.dp).raised(26.dp, look.edge).clip(RoundedCornerShape(26.dp)).background(look.color).clickable { vm.show(track) }) {
        Dotty(Modifier.align(Alignment.BottomEnd).width(128.dp).height(96.dp).offset(x = 14.dp), look.mascot, happy = track.id != "ml")
        Column(Modifier.padding(start = 16.dp, end = 12.dp, top = 16.dp, bottom = 100.dp), Arrangement.spacedBy(8.dp)) {
            // "Reinforcement" has to fit half a small phone in one piece.
            Text(track.title, color = Color.White, style = MaterialTheme.typography.titleLarge.copy(fontSize = if (track.title.split(' ').any { it.length > 11 }) 18.sp else 22.sp))
            Chip("${track.lessons.count { it.id in vm.done }} / ${track.lessons.size} lessons")
        }
    }
}

/** The app's version and the one button that looks for a newer one and installs it. */
@Composable
private fun UpdatePanel(vm: LessonViewModel) = Panel(padding = 16.dp) {
    val found = vm.updateCheck
    val bytes = vm.updateBytes
    val newer = (found as? Updater.Result.Newer)?.update
    Text("App ka version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium)
    if (newer != null) {
        Text("Naya version aa gaya hai: ${newer.versionName}", color = Ink.good, style = MaterialTheme.typography.titleMedium)
        if (newer.notes.isNotEmpty()) Text(newer.notes, style = MaterialTheme.typography.bodyLarge)
    }
    if (!BuildConfig.SELF_UPDATE) return@Panel Text("Naye versions Play Store se aate hain.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
    if (bytes != null && newer != null) {
        Text("Download ho raha hai: ${(bytes / 100_000) / 10.0} / ${(newer.size / 100_000) / 10.0} MB", style = MaterialTheme.typography.bodyMedium)
        LinearProgressIndicator({ bytes.toFloat() / newer.size }, Modifier.fillMaxWidth())
    }
    if (!vm.updating) {
        val failed = vm.updateFailed || found == Updater.Result.Unreachable
        val message = when {
            vm.updateFailed -> "Update nahi ho paya. Internet check karke dobara dabao."
            found == Updater.Result.Unreachable -> "Check nahi ho paya. Internet check karke dobara dabao."
            found == Updater.Result.UpToDate -> "Tumhare paas sabse naya version hai."
            newer != null -> "Phone pooche toh Update dabao. Tumhara code aur progress waise hi rahenge."
            else -> null
        }
        if (message != null) Text(message, color = if (failed) Ink.miss else Ink.soft, style = MaterialTheme.typography.bodyMedium)
    }
    OutlinedButton(vm::checkForUpdate, Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = !vm.updating, colors = ButtonDefaults.outlinedButtonColors(contentColor = Ink.brand)) {
        Text(if (vm.updating && newer == null) "Dekh raha hai..." else if (newer != null) "Update karo" else "Update check karo")
    }
}

@Composable
fun LessonsScreen(vm: LessonViewModel, track: Track) {
    val here = track.lessons.firstOrNull(vm::isOpen)
    Column(Modifier.fillMaxSize().background(Ink.page).statusBarsPadding()) {
        TopBar(track.title, { vm.back() }) { Chip("${track.lessons.count { it.id in vm.done }} / ${track.lessons.size}") }
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(16.dp)) {
            Panel(color = Ink.brand, raised = false) {
                Text(track.text, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                Progress(track.lessons.count { it.id in vm.done }.toFloat() / track.lessons.size, Color.White, Ink.brandDeep)
            }
            var number = 0
            track.sections.forEachIndexed { s, section ->
                val color = Ink.sections[s % Ink.sections.size]
                Panel(padding = 14.dp) {
                    Label(section.title, color)
                    section.lessons.forEachIndexed { i, lesson ->
                        number++
                        LessonRow(number, lesson, color, lesson.id in vm.done, vm.quizBest[lesson.id], lesson == here, last = i == section.lessons.lastIndex) { vm.open(lesson) }
                    }
                }
            }
        }
    }
}

/** One stop on the path through a section: a numbered circle joined to the next one. Every lesson can be opened. */
@Composable
private fun LessonRow(number: Int, lesson: Lesson, color: Color, done: Boolean, quiz: Int?, here: Boolean, last: Boolean, onClick: () -> Unit) =
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
        Column(Modifier.width(52.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(52.dp)) {
                val filled = done || here
                Box(
                    Modifier.size(52.dp).clip(CircleShape).background(if (here) color.copy(alpha = 0.2f) else Color.Transparent).padding(4.dp)
                        .clip(CircleShape).background(if (filled) color else Ink.card).border(2.dp, if (filled) color else Ink.line, CircleShape),
                    Alignment.Center,
                ) { Text("$number", color = if (filled) Color.White else Ink.soft, style = MaterialTheme.typography.titleMedium) }
                if (done) Box(Modifier.align(Alignment.BottomEnd).size(20.dp).clip(CircleShape).background(Ink.card), Alignment.Center) { Tick(Ink.good, Modifier.size(12.dp)) }
            }
            if (!last) Canvas(Modifier.width(4.dp).weight(1f).heightIn(min = 14.dp)) {
                drawLine(if (done) color else Ink.edge, Offset(size.width / 2, 3.dp.toPx()), Offset(size.width / 2, size.height - 3.dp.toPx()), size.width, StrokeCap.Round,
                    pathEffect = if (done) null else PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 7.dp.toPx())))
            }
        }
        Row(Modifier.weight(1f).heightIn(min = 52.dp).padding(bottom = if (last) 0.dp else 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(lesson.title, style = MaterialTheme.typography.titleMedium)
                if (done) Text("Ho gaya", color = Ink.good, style = MaterialTheme.typography.labelLarge.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize))
                else if (here) Text("Tum yahan ho", color = color, style = MaterialTheme.typography.labelLarge.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize))
                if (quiz != null) Text("Quiz: $quiz / ${lesson.quiz.size}", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
            }
            Chevron()
        }
    }
