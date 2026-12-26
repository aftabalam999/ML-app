package org.navgurukul.mllab

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Asks a newcomer how much Python they know, and starts them where it suits. */
@Composable
fun StartScreen(vm: LessonViewModel) {
    val check = vm.check
    Column(Modifier.fillMaxSize().background(Ink.page).statusBarsPadding()) {
        if (!vm.atRoot) TopBar(if (check != null && !vm.pathShown) "Chhota sa check" else "Tumhara raasta", { vm.back() })
        // Each question and page starts at its top.
        key(check, check?.index, vm.pathShown) {
            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(14.dp)) {
                when {
                    vm.pathShown -> YourPath(vm)
                    check != null -> QuestionView(check, null, check::pick, vm::nextCheck)
                    else -> Ask(vm)
                }
            }
        }
    }
}

@Composable
private fun Ask(vm: LessonViewModel) {
    Row(Modifier.fillMaxWidth(), Arrangement.Center) { Dotty(Modifier.width(130.dp).height(84.dp)) }
    Text("Tumhe Python kitna aata hai?", style = MaterialTheme.typography.headlineSmall)
    Text("Isse pata chalega ki kahan se shuru karna hai. Galat jawab jaisa kuch nahi hai.", color = Ink.soft, style = MaterialTheme.typography.bodyLarge)
    Choice("Bilkul nahi", "Pehli baar code dekh rahe ho? Bilkul shuru se chalenge.", Ink.accent) { vm.choosePath("python") }
    Choice("Thoda bahut", "4 chhote sawaal, phir app batayega kahan se shuru karna hai.", Ink.violet, vm::startCheck)
    Choice("Achha aata hai", "Seedha machine learning par chalte hain.", Ink.good) { vm.choosePath("ml") }
    TextButton(vm::skipPath, Modifier.fillMaxWidth()) { Text("Abhi nahi, pehle app dekhna hai") }
    Text("Purani progress ka backup hai? Woh bhi app ke andar, home par wapas la sakte ho.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun Choice(title: String, text: String, color: Color, onClick: () -> Unit) = Panel(onClick = onClick) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
            Text(title, color = color, style = MaterialTheme.typography.titleLarge)
            Text(text, style = MaterialTheme.typography.bodyLarge)
        }
        Chevron(color)
    }
}

/** What comes when, with the first lesson one tap away. */
@Composable
private fun YourPath(vm: LessonViewModel) {
    // Whoever chose Python with nothing left to do there goes on to machine learning.
    val python = vm.path == "python" && vm.suggested?.let(vm.catalog::trackOf)?.id == "python"
    val score = vm.check?.takeIf { it.finished }
    val result = if (score != null) "${score.score} / ${score.questions.size} sahi. " else ""
    if (python) Feedback("Python se shuru karte hain", result + "Pehle chhote-chhote lessons, bilkul aasaan se.", Ink.brandDeep, Ink.brandSoft, happy = true)
    else Feedback("Machine learning par chalo!", result + "Python kabhi bhi dohra sakte ho.", Ink.good, Ink.goodSoft, happy = true)
    Panel {
        Text("Tumhara raasta", style = MaterialTheme.typography.titleLarge)
        val first = vm.suggested?.let(vm.catalog::trackOf)
        val tracks = vm.catalog.tracks.dropWhile { python.not() && it.id == "python" }
        tracks.forEachIndexed { i, track ->
            Row(Modifier.padding(vertical = 4.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(if (track == first) Ink.brand else Ink.brandSoft), Alignment.Center) {
                    Text("${i + 1}", color = if (track == first) Color.White else Ink.brandDeep, style = MaterialTheme.typography.titleMedium)
                }
                Column {
                    Text(track.title, style = MaterialTheme.typography.titleMedium)
                    Text("${track.lessons.size} lessons" + if (track == first) ", yahan se shuru" else "", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
    vm.suggested?.let { lesson -> MainButton("Shuru karo: ${lesson.title}") { vm.open(lesson) } }
    SideButton("Pehle app dekho", onClick = vm::skipPath)
}
