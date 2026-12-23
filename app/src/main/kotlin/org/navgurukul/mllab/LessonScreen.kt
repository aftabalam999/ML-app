package org.navgurukul.mllab

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp

private enum class Step(val label: String) { SEE("Dekho"), UNDERSTAND("Samjho"), READ("Padho"), RUN("Chalao"), DO("Karo") }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LessonScreen(vm: LessonViewModel) {
    val points = vm.lesson.points
    val steps = if (points != null) listOf(Step.SEE, Step.UNDERSTAND, Step.RUN, Step.DO) else listOf(Step.READ, Step.RUN, Step.DO)
    var step by rememberSaveable(vm.lesson.id) { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().background(Ink.page).statusBarsPadding().navigationBarsPadding().imePadding()) {
        // The graph stays in view on every step, so the learner sees code move it. It makes room for the keyboard.
        if (!WindowInsets.isImeVisible) {
            Column(Modifier.background(Color.White).padding(horizontal = 16.dp)) {
                TextButton({ vm.back() }) { Text("‹ Lessons") }
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), Arrangement.SpaceBetween) {
                    Text(vm.lesson.title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    if (points != null) Text("Error ${errorText(vm.error)}", style = MaterialTheme.typography.titleLarge, color = Ink.miss)
                }
                if (points != null) HouseChart(points, vm.line, if (steps[step] == Step.SEE) { l -> vm.line = l } else null, Modifier.fillMaxWidth().height(230.dp))
            }
        }
        PrimaryTabRow(step, containerColor = Color.White) {
            steps.forEachIndexed { i, it ->
                Tab(step == i, {
                    step = i
                    if (it == Step.UNDERSTAND) vm.openDescent()
                }, text = { Text(it.label, maxLines = 1) }, unselectedContentColor = Ink.soft)
            }
        }
        // Each step starts at its top: a new step must not open half scrolled.
        val scroll = remember(vm.lesson.id, step) { ScrollState(0) }
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(scroll).padding(16.dp), Arrangement.spacedBy(14.dp)) {
            when (steps[step]) {
                Step.SEE -> See(vm)
                Step.UNDERSTAND -> Understand(vm)
                Step.READ -> {
                    vm.lesson.intro.forEach { Body(it) }
                    Button({ step = steps.indexOf(Step.RUN) }) { Text("Ab code chalao") }
                }
                Step.RUN -> {
                    Download(vm)
                    vm.lesson.cells.forEach { CodeCell(vm, it) }
                    OutlinedButton({ step = steps.indexOf(Step.DO) }) { Text("Ab khud karo") }
                    Report(vm)
                }
                Step.DO -> {
                    val challenge = vm.lesson.challenge
                    Download(vm)
                    CodeCell(vm, challenge.cell)
                    when (vm.challengeCorrect) {
                        true -> {
                            Text("Sahi! ${challenge.success}".trim(), color = Ink.good, style = MaterialTheme.typography.titleMedium)
                            val next = vm.next
                            if (next != null) Button({ vm.open(next) }) { Text("Agla lesson: ${next.title}") }
                            else Button({ vm.back() }) { Text("Yeh track poora hua!") }
                        }
                        false -> Text("Abhi nahi. ${challenge.hint}".trim(), color = Ink.miss, style = MaterialTheme.typography.titleMedium)
                        null -> {}
                    }
                }
            }
        }
    }
    if (vm.askDownload) AlertDialog(
        onDismissRequest = vm::cancelAsk,
        title = { Text("Python download karein?") },
        text = { Text("${mb(vm.lab.totalBytes - vm.lab.downloadedBytes)} MB, sirf ek baar. Uske baad code bina internet ke bhi chalega.") },
        confirmButton = { Button(vm::startDownload) { Text("Download") } },
        dismissButton = { TextButton(vm::cancelAsk) { Text("Baad mein") } },
    )
}

@Composable
private fun See(vm: LessonViewModel) {
    Body("Har dot ek ghar hai. Line ke dono sire kheencho aur use dots ke paas laao. Orange lines dikhati hain ki andaza kitna galat hai.")
    val close = vm.error <= vm.bestError * 1.5
    Text(
        if (close) "Bahut badhiya! Isse behtar line mushkil hai." else "Error jitna chhota, line utni achhi. 5 se neeche la sakte ho?",
        style = MaterialTheme.typography.titleMedium, color = if (close) Ink.good else Ink.text,
    )
    Text("Slope: har 100 sq ft par keemat ${(vm.line.slope * 100).oneDecimal()} lakh badhti hai")
    // Turn the line around the middle of the graph, so the slider only tilts it.
    val pivot = 1300.0
    Slider(vm.line.slope.toFloat(), { vm.line = Line(it.toDouble(), vm.line.at(pivot) - it * pivot) }, Modifier.semantics { contentDescription = "Slope" }, valueRange = -0.03f..0.08f)
    Text("Intercept: line ${vm.line.intercept.oneDecimal()} se shuru hoti hai")
    Slider(vm.line.intercept.toFloat(), { vm.line = vm.line.copy(intercept = it.toDouble()) }, Modifier.semantics { contentDescription = "Intercept" }, valueRange = -60f..100f)
}

@Composable
private fun Understand(vm: LessonViewModel) {
    Body("Computer line ko ek jhatke mein nahi dhoondta. Har step mein woh dekhta hai ki error kis taraf ghatega, aur line ko thoda us taraf le jaata hai. Ise gradient descent kehte hain.")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button({ vm.descend(1) }) { Text("Next") }
        OutlinedButton({ vm.descend(10) }) { Text("10 steps") }
        TextButton(vm::restartDescent) { Text("Shuru se") }
    }
    val before = vm.errorBefore
    Text(if (before == null) "Step 0: line abhi andaze se rakhi hai." else "Step ${vm.steps}: error ${errorText(before)} se ${errorText(vm.error)} hua.", style = MaterialTheme.typography.titleMedium)
    if (vm.steps > 0 && vm.error < vm.bestError * 1.01) Text("Ab error aur nahi ghat raha. Model seekh chuka hai!", color = Ink.good, style = MaterialTheme.typography.titleMedium)
    Body("Dhyan do: shuru mein line tez badalti hai, phir dheere. Jaise-jaise error ghatta hai, steps chhote hote jaate hain.")
}

@Composable
private fun Download(vm: LessonViewModel) {
    val state = vm.labState
    if (state is LabState.Downloading) {
        Text("Python download ho raha hai: ${mb(state.bytes)} / ${mb(vm.lab.totalBytes)} MB", style = MaterialTheme.typography.titleMedium)
        LinearProgressIndicator({ state.bytes.toFloat() / vm.lab.totalBytes }, Modifier.fillMaxWidth())
        TextButton(vm::pauseDownload) { Text("Roko") }
    }
    vm.problem?.let {
        Text(it, color = Ink.miss, style = MaterialTheme.typography.bodyLarge)
    }
    if (state is LabState.NotDownloaded && state.bytes > 0) {
        Text("Python: ${mb(state.bytes)} / ${mb(vm.lab.totalBytes)} MB ho chuka hai.", style = MaterialTheme.typography.titleMedium)
        Button(vm::startDownload) { Text("Aage download karo") }
    } else if (state is LabState.NotDownloaded && vm.problem != null) Button(vm::startDownload) { Text("Dobara try karo") }
}

@Composable
private fun Report(vm: LessonViewModel) {
    var open by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    TextButton({ open = !open }) { Text(if (open) "Phone report chhupao" else "Phone report dikhao") }
    if (open) {
        SelectionContainer { Text(vm.report(), style = MaterialTheme.typography.bodyMedium) }
        OutlinedButton({ clipboard.setText(AnnotatedString(vm.report())) }) { Text("Copy report") }
    }
}

@Composable
private fun Body(text: String) = Text(text, style = MaterialTheme.typography.bodyLarge)
