package org.navgurukul.mllab

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

private enum class Step(val label: String) { SEE("Dekho"), UNDERSTAND("Samjho"), READ("Padho"), DETAIL("Detail"), QUIZ("Quiz"), RUN("Chalao"), DO("Karo") }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LessonScreen(vm: LessonViewModel) {
    val points = vm.lesson.points
    val detail = vm.detail
    val steps = listOfNotNull(Step.READ, Step.DETAIL.takeIf { detail != null }, Step.SEE.takeIf { points != null }, Step.UNDERSTAND.takeIf { points != null }, Step.QUIZ, Step.RUN, Step.DO)
    // Kept by the view model with its lesson: rememberSaveable would hand it to whatever lesson opens after Android closed the app.
    val step = steps.indexOfFirst { it.name == vm.step }.coerceAtLeast(0)
    fun go(to: Int) {
        vm.moveTo(steps[to].name)
        if (steps[to] == Step.UNDERSTAND) vm.openDescent()
    }
    LaunchedEffect(vm.lesson.id) { if (steps[step] == Step.UNDERSTAND) vm.openDescent() }
    val graph = points != null && steps[step] in listOf(Step.SEE, Step.UNDERSTAND, Step.RUN, Step.DO)
    val screen = LocalConfiguration.current
    // On a phone held sideways the graph goes beside the text; above it, it would leave no room.
    val beside = graph && screen.screenWidthDp > screen.screenHeightDp && screen.screenHeightDp < 480
    val typing = WindowInsets.isImeVisible
    // The bar and the graph make room for the keyboard. They come before the text, so it keeps its focus when they go.
    val bar = @Composable { TopBar(vm.lesson.title, { vm.back() }) { if (graph) Chip("Error ${errorText(vm.error)}", Ink.miss, Ink.missSoft) } }
    val chart = @Composable { modifier: Modifier ->
        if (points != null) Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp).raised(26.dp).clip(RoundedCornerShape(26.dp)).background(Ink.card).padding(horizontal = 12.dp, vertical = 8.dp)) {
            HouseChart(points, vm.line, if (steps[step] == Step.SEE) { l -> vm.line = l } else null, modifier.fillMaxWidth())
        }
    }
    Row(Modifier.fillMaxSize().background(Ink.page).safeDrawingPadding()) {
      if (beside && !typing) Column(Modifier.weight(1f).fillMaxHeight()) { bar(); chart(Modifier.fillMaxHeight()) }
      Column(Modifier.weight(1f).fillMaxHeight()) {
        if (!beside && !typing) {
            bar()
            if (graph) chart(Modifier.height(200.dp))
        }
        PillTabs(steps.map { it.label }, step, ::go)
        // Each step has a place of its own: a new one opens at its top, one seen before where it was left.
        val scroll = vm.place(steps[step].name)
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(scroll).padding(16.dp), Arrangement.spacedBy(14.dp)) {
            when (steps[step]) {
                Step.SEE -> Panel { See(vm) }
                Step.UNDERSTAND -> Panel { Understand(vm) }
                Step.READ -> {
                    // A dozen pictures at once would hold up a slow phone: the first few come now, the rest one per frame.
                    val cards = vm.lesson.cards
                    var ready by remember(vm.lesson.id) { mutableIntStateOf(if (scroll.value > 0) cards.size else 3) }
                    LaunchedEffect(vm.lesson.id) { while (ready < cards.size) withFrameNanos { ready++ } }
                    cards.take(ready).forEachIndexed { i, card -> CardView(card, Ink.tints[i % Ink.tints.size]) }
                    MainButton(if (detail != null) "Ab detail mein samjho" else if (points != null) "Ab graph ke saath khelo" else "Ab chhota quiz") { go(step + 1) }
                    if (detail != null) SideButton("Seedha quiz par jao") { go(steps.indexOf(Step.QUIZ)) }
                }
                Step.DETAIL -> {
                    val parts = detail?.parts.orEmpty()
                    var ready by remember(vm.lesson.id) { mutableIntStateOf(if (scroll.value > 0) parts.size else 2) }
                    LaunchedEffect(vm.lesson.id) { while (ready < parts.size) withFrameNanos { ready++ } }
                    VideoCard(vm)
                    parts.take(ready).forEachIndexed { i, part -> SelectionContainer { DetailPart(part, i + 1) } }
                    MainButton(if (points != null) "Ab graph ke saath khelo" else "Ab chhota quiz") { go(step + 1) }
                }
                Step.QUIZ -> QuizStep(vm) { go(step + 1) }
                Step.RUN -> {
                    Download(vm)
                    vm.lesson.cells.forEach { CodeCell(vm, it) }
                    MainButton("Ab khud karo", color = Ink.text) { go(steps.indexOf(Step.DO)) }
                    Report(vm)
                }
                Step.DO -> {
                    val challenge = vm.lesson.challenge
                    Download(vm)
                    CodeCell(vm, challenge.cell)
                    when (vm.challengeCorrect) {
                        true -> {
                            Feedback("Sahi!", challenge.success, Ink.good, Ink.goodSoft, happy = true)
                            vm.newStreak?.let { NewStreakCard(it) }
                            val next = vm.next
                            if (next != null) MainButton("Agla lesson: ${next.title}") { vm.open(next) }
                            else if (!vm.trackDone) MainButton("Baaki lessons dekho") { vm.show(vm.catalog.trackOf(vm.lesson)) }
                            else {
                                Text("${vm.catalog.trackOf(vm.lesson).title} poora hua!", style = MaterialTheme.typography.titleLarge)
                                val track = vm.catalog.trackOf(vm.lesson)
                                SideButton("Apna certificate lo") { vm.showCertificate(track) }
                                val onwards = vm.suggested
                                if (onwards != null) MainButton("Ab ${vm.catalog.trackOf(onwards).title}") { vm.open(onwards) } else MainButton("Home par jao") { vm.back(); vm.back() }
                            }
                        }
                        false -> Feedback("Abhi nahi.", if (vm.helpOpen > challenge.hints.size) "Apna code neeche wale jawab se milao." else "Code ek baar phir dekho. Atak gaye ho toh neeche se hint kholo.", Ink.miss, Ink.missSoft)
                        null -> {}
                    }
                    if (vm.challengeCorrect != true) Help(vm)
                }
            }
        }
      }
    }
    DownloadAsk(vm)
}

@Composable
private fun See(vm: LessonViewModel) {
    Body("Har dot ek ghar hai. Line ke dono sire kheencho aur use dots ke paas laao. Laal lines dikhati hain ki andaza kitna galat hai.")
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Understand(vm: LessonViewModel) {
    Body("Computer line ko ek jhatke mein nahi dhoondta. Har step mein woh dekhta hai ki error kis taraf ghatega, aur line ko thoda us taraf le jaata hai. Ise gradient descent kehte hain.")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button({ vm.descend(1) }) { Text("Next") }
        OutlinedButton({ vm.descend(10) }) { Text("10 steps") }
        TextButton(vm::restartDescent) { Text("Shuru se") }
    }
    val before = vm.errorBefore
    Text(if (before == null) "Step 0: line abhi andaze se rakhi hai." else "Step ${vm.steps}: error ${errorText(before)} se ${errorText(vm.error)} hua.", style = MaterialTheme.typography.titleMedium)
    if (vm.steps > 0 && vm.error < vm.bestError * 1.01) Text("Ab error aur nahi ghat raha. Model seekh chuka hai!", color = Ink.good, style = MaterialTheme.typography.titleMedium)
    Body("Dhyan do: shuru mein line tez badalti hai, phir dheere. Jaise-jaise error ghatta hai, steps chhote hote jaate hain.")
}

/** Help for the challenge, one tap at a time, so the learner takes only as much as they need. */
@Composable
fun Help(vm: LessonViewModel) {
    val challenge = vm.lesson.challenge
    val hints = challenge.hints
    Panel {
        Text("Madad chahiye?", style = MaterialTheme.typography.titleLarge)
        if (vm.helpOpen == 0) Body("Pehle khud koshish karo. Hints ek-ek karke khulenge.")
        hints.take(vm.helpOpen).forEachIndexed { i, hint ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ink.brandSoft).padding(14.dp), Arrangement.spacedBy(4.dp)) {
                Label("Hint ${i + 1} / ${hints.size}", Ink.brandDeep)
                Text(withCode(hint), style = MaterialTheme.typography.bodyLarge)
            }
        }
        if (vm.helpOpen > hints.size) {
            Label("Poora jawab")
            Body("Shuru wale code mein yeh badalna tha. Khud type karo, phir Run karo:")
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Ink.code).horizontalScroll(rememberScrollState()).padding(12.dp)) { CodeText(challenge.solution) }
        } else OutlinedButton(vm::openHelp, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(if (vm.helpOpen < hints.size) "Hint ${vm.helpOpen + 1} dekho" else "Poora jawab dekho", color = Ink.brand)
        }
    }
}

/** Shows what is between backticks as code. */
internal fun withCode(text: String) = buildAnnotatedString {
    text.split('`').forEachIndexed { i, part ->
        if (i % 2 == 0) append(part) else withStyle(SpanStyle(Ink.brandDeep, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)) { append(part) }
    }
}

/** Asks before the one-time Python download, wherever code can be run. */
@Composable
fun DownloadAsk(vm: LessonViewModel) {
    if (vm.askDownload) AlertDialog(
        onDismissRequest = vm::cancelAsk,
        title = { Text(if (vm.lab.isReady) "Pandas download karein?" else "Python download karein?") },
        text = { Text("${mb(vm.lab.totalBytes - vm.lab.downloadedBytes)} MB, sirf ek baar. Uske baad code bina internet ke bhi chalega.") },
        confirmButton = { Button(vm::startDownload) { Text("Download") } },
        dismissButton = { TextButton(vm::cancelAsk) { Text("Baad mein") } },
    )
}

@Composable
fun Download(vm: LessonViewModel) {
    val state = vm.labState
    if (state is LabState.Downloading) {
        Text("${if (vm.lab.isReady) "Pandas" else "Python"} download ho raha hai: ${mb(state.bytes)} / ${mb(vm.lab.totalBytes)} MB", style = MaterialTheme.typography.titleMedium)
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
private fun QuizStep(vm: LessonViewModel, onNext: () -> Unit) {
    val quiz = vm.quiz
    if (quiz.finished) {
        val all = quiz.score == quiz.questions.size
        Feedback("${quiz.score} / ${quiz.questions.size} sahi", if (all) "Sab sahi! Ab code chalane ka time hai." else "Achhi koshish. Cards dobara dekh kar phir khel sakte ho.", if (all) Ink.good else Ink.brandDeep, if (all) Ink.goodSoft else Ink.brandSoft, happy = true)
        vm.newStreak?.let { NewStreakCard(it) }
        MainButton("Ab code chalao", onClick = onNext)
        TextButton(vm::restartQuiz, Modifier.fillMaxWidth()) { Text("Quiz dobara khelo") }
        return
    }
    QuestionView(quiz, null, vm::pick, vm::nextQuestion)
}

/** The open question of [quiz], and after a tap the right answer and why. [from] names its lesson. */
@Composable
fun QuestionView(quiz: QuizRun, from: String?, onPick: (String) -> Unit, onNext: () -> Unit) {
    val picked = quiz.picked
    Progress((quiz.index + if (picked != null) 1 else 0).toFloat() / quiz.questions.size, Ink.brand)
    Panel {
        Label("Sawaal ${quiz.index + 1} / ${quiz.questions.size}")
        if (from != null) Text(from, color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
        Text(quiz.question.text, style = MaterialTheme.typography.titleMedium)
        quiz.options.forEach { option ->
            val right = option == quiz.question.right
            val (back, front) = when {
                picked == null -> Ink.brandSoft to Ink.text
                right -> Ink.goodSoft to Ink.good
                option == picked -> Ink.missSoft to Ink.miss
                else -> Ink.page to Ink.soft
            }
            // Colour is not the only sign: the result is also written on the option.
            Row(
                Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(18.dp)).background(back).clickable(picked == null, role = Role.Button) { onPick(option) }.padding(horizontal = 16.dp, vertical = 12.dp),
                Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
            ) {
                Text(option, Modifier.weight(1f), color = front, style = MaterialTheme.typography.bodyLarge)
                if (picked != null && right) Tick(Ink.good, Modifier.size(18.dp).semantics { contentDescription = "Sahi jawab" })
                if (option == picked && !right) Text("Galat", color = Ink.miss, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
    if (picked != null) {
        val right = picked == quiz.question.right
        Feedback(if (right) "Sahi!" else "Yeh nahi.", quiz.question.why, if (right) Ink.good else Ink.miss, if (right) Ink.goodSoft else Ink.missSoft)
        MainButton(if (quiz.index == quiz.questions.lastIndex) "Nateeja dekho" else "Agla sawaal", onClick = onNext)
    }
}

/** The result of a challenge, in its own coloured box. Dotty shows up for a right answer. */
@Composable
fun Feedback(title: String, text: String, color: Color, background: Color, happy: Boolean = false) =
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(background)) {
        if (happy) Dotty(Modifier.align(Alignment.BottomEnd).width(120.dp).height(84.dp).offset(x = 10.dp), happy = true)
        Column(Modifier.padding(start = 18.dp, top = 18.dp, bottom = 18.dp, end = if (happy) 124.dp else 18.dp), Arrangement.spacedBy(4.dp)) {
            Text(title, color = color, style = MaterialTheme.typography.titleLarge)
            if (text.isNotEmpty()) Text(text, style = MaterialTheme.typography.bodyLarge)
        }
    }

@Composable
private fun Body(text: String) = Text(text, style = MaterialTheme.typography.bodyLarge)
