package org.navgurukul.mllab

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.toMutableStateList
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** The way in, on the home screen. */
@Composable
fun OwnModelCard(vm: LessonViewModel) {
    val begun = vm.own.all.values.count { it.examples.isNotEmpty() }
    Panel {
        Label("Khud ka AI", Ink.violet)
        Text("Apna model banao", style = MaterialTheme.typography.titleLarge)
        Text("Number, aakaar, akshar ya apni koi cheez: ungli se banao, phone ko sikhao, phir uska quiz lo.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
        if (begun > 0) Text(if (begun == 1) "1 model shuru kiya hai" else "$begun model shuru kiye hain", color = Ink.violet, style = MaterialTheme.typography.titleMedium)
        SideButton(if (begun == 0) "Phone ko sikhao" else "Apne model kholo", onClick = vm::showOwn)
    }
}

/** Every model the learner can teach, and the way to one of their own. */
@Composable
fun OwnModelsScreen(vm: LessonViewModel) = Column(Modifier.fillMaxSize().background(Ink.page).statusBarsPadding()) {
    TopBar("Apna model", { vm.back() })
    Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(14.dp)) {
        Panel(color = Ink.violet, raised = false) {
            Text("Ek model chuno. Use apni drawings se sikhao, phir 10 sawaalon ka quiz lo aur dekho woh kitna seekha.", color = Color.White, style = MaterialTheme.typography.bodyLarge)
        }
        Panel(padding = 14.dp) {
            Label("Taiyar model", Ink.violet)
            vm.own.ready.forEach { ModelRow(it) { vm.openOwn(it.id) } }
        }
        Panel(padding = 14.dp) {
            Label("Tumhare khud ke model", Ink.violet)
            if (vm.own.mine.isEmpty()) Text("Kuch bhi sikhao jo ungli se ban sake: billi aur kutta, apna naam, cricket ka bat aur ball.", style = MaterialTheme.typography.bodyLarge)
            vm.own.mine.forEach { ModelRow(it) { vm.openOwn(it.id) } }
            SideButton("Naya model banao", onClick = vm::newOwn)
        }
    }
}

@Composable
private fun ModelRow(project: Project, onClick: () -> Unit) =
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = onClick).padding(vertical = 8.dp, horizontal = 4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(project.name, style = MaterialTheme.typography.titleMedium)
            Text(if (project.upTo > 0) "1 se ${project.upTo} tak" else project.things.joinToString(", "), color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
            val status = when {
                project.results.isNotEmpty() -> "Quiz: pichhle ${project.results.length} mein ${project.results.count { it == '1' }} sahi"
                project.complete -> "Taiyar hai. Ab quiz lo"
                project.examples.isNotEmpty() -> "${project.taught} / ${project.labels.size * project.goal} sikhaya"
                else -> null
            }
            if (status != null) Text(status, color = Ink.violet, style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp))
        }
        Chevron()
    }

/** Name a model of your own and the things it should tell apart. */
@Composable
fun NewModelScreen(vm: LessonViewModel) {
    var name by rememberSaveable { mutableStateOf("") }
    val things = rememberSaveable(saver = listSaver({ it.toList() }, { it.toMutableStateList() })) { mutableStateListOf("", "", "") }
    val tidy = Project.tidy(things)
    Column(Modifier.fillMaxSize().background(Ink.page).statusBarsPadding()) {
        TopBar("Naya model", { vm.back() })
        Column(Modifier.fillMaxWidth().weight(1f).imePadding().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(14.dp)) {
            Panel {
                Text("Model kin cheezon mein fark kare?", style = MaterialTheme.typography.titleLarge)
                Text("Kam se kam 2 cheezein likho jo ungli se ban sakein. Jaise: billi, kutta, machhli.", style = MaterialTheme.typography.bodyLarge)
                things.forEachIndexed { i, thing ->
                    OutlinedTextField(thing, { things[i] = it.take(Project.LONGEST) }, Modifier.fillMaxWidth().testTag("thing-$i"), label = { Text("Cheez ${i + 1}") }, singleLine = true)
                }
                if (things.size < Project.MOST_THINGS) TextButton({ things += "" }, Modifier.fillMaxWidth()) { Text("Ek aur cheez jodo") }
            }
            Panel {
                Text("Model ka naam", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(name, { name = it.take(Project.LONGEST * 2) }, Modifier.fillMaxWidth().testTag("name"), label = { Text("Jaise: Mere jaanwar") }, singleLine = true)
            }
            if (tidy.size < 2 && things.count { it.isNotBlank() } >= 2) Text("Dono cheezon ke naam alag hone chahiye.", color = Ink.miss, style = MaterialTheme.typography.bodyLarge)
            MainButton("Model banao", tidy.size >= 2, Ink.violet) { vm.createOwn(name, things) }
        }
    }
}

/** Teach one model, give it a quiz, play with it, and look at the data behind it. */
@Composable
fun OwnModelScreen(vm: LessonViewModel, id: String) {
    val project = vm.own.find(id)
    // It was deleted on the data tab.
    if (project == null) return LaunchedEffect(Unit) { vm.back() }
    var tab by rememberSaveable { mutableIntStateOf(if (project.complete) 1 else 0) }
    Column(Modifier.fillMaxSize().background(Ink.page).statusBarsPadding()) {
        TopBar(project.name, { vm.back() })
        PillTabs(listOf("Sikhao", "Quiz", "Khelo", "Data"), tab) { tab = it }
        key(tab) {
            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(14.dp)) {
                when (tab) {
                    0 -> Teach(vm.own, project) { tab = 1 }
                    1 -> if (project.ready) QuizOf(vm, project) else NotReady(project) { tab = 0 }
                    2 -> if (project.ready) Play(vm, project) else NotReady(project) { tab = 0 }
                    else -> Data(vm.own, project)
                }
            }
        }
    }
}

@Composable
private fun NotReady(project: Project, onTeach: () -> Unit) = Panel {
    Text("Pehle model ko sikhao", style = MaterialTheme.typography.titleLarge)
    Text("Abhi uske paas kaafi namune nahi hain. Sikhao mein thode aur do.", style = MaterialTheme.typography.bodyLarge)
    MainButton("Sikhao", color = Ink.violet, onClick = onTeach)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Teach(own: OwnModels, project: Project, onQuiz: () -> Unit) {
    val strokes = remember { mutableStateListOf<List<Dab>>() }
    var chosen by remember { mutableStateOf<String?>(null) }
    // 0 for none; else how many digits were found in a number that did not fit.
    var problem by remember { mutableStateOf(false) }
    var found by remember { mutableIntStateOf(0) }
    // Stays the same until it is taught, however often the screen is drawn again.
    val turn = remember(project.examples.size, project.upTo) { project.next() }
    val asked = chosen?.takeIf { it in project.labels && !project.byDigit } ?: turn
    val left = remember(project.examples.size, project.upTo) { project.left() }

    if (project.complete) {
        Feedback("Model taiyar hai!", if (project.byDigit) "Ab woh 1 se ${project.upTo} tak ke number padhne ki koshish karega, woh bhi jo tumne kabhi nahi likhe. Quiz mein dekho kitna sahi." else "Tumne ${project.active.size} drawings se use sikhaya.", Ink.good, Ink.goodSoft, happy = true)
        MainButton("Ab quiz lo", onClick = onQuiz)
    }
    Panel {
        if (!project.complete) {
            Label(if (left == 1) "Bas 1 baar aur" else "Bas $left baar aur likhna hai")
            Progress(project.taught.toFloat() / (project.labels.size * project.goal), Ink.violet)
        }
        Text(if (project.upTo > 0) "$asked likho" else "Banao: $asked", style = MaterialTheme.typography.headlineSmall)
        if (project.examples.isEmpty()) Text("Jaise roz banate ho waise hi banao. Model tumhari hi likhai seekhega.", style = MaterialTheme.typography.bodyLarge)
        if (project.byDigit && asked.length > 1) Text("Ank alag-alag likho, beech mein thodi jagah chhodo.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
        DrawPad(strokes, wide = project.byDigit) { problem = false; strokes += it }
        if (problem) Text(when {
            !project.byDigit || asked.length == 1 -> "Bahut chhota hai. Thoda bada banao."
            found > asked.length -> "Ek ank ke tukde door-door lage. Har ank ko jod kar likho."
            else -> "${asked.length} ank alag-alag nahi dikhe. Beech mein jagah chhod kar dobara likho."
        }, color = Ink.miss, style = MaterialTheme.typography.bodyLarge)
        MainButton("Sikha do: yeh $asked hai", strokes.isNotEmpty(), Ink.violet) {
            val examples = project.examplesOf(asked, strokes)
            problem = examples == null
            found = splitDigits(strokes).size
            if (examples != null) {
                own.teach(project.id, examples)
                // Once the chosen one has enough, the others get their turn again.
                if (project.count(asked) + 1 == project.goal) chosen = null
            }
            strokes.clear()
        }
        TextButton({ strokes.clear() }, Modifier.fillMaxWidth(), enabled = strokes.isNotEmpty()) { Text("Mitao") }
    }
    // Below the board: on a small phone the board must be in reach without scrolling.
    if (project.upTo > 0) Panel(padding = 14.dp) {
        Text("Kahan tak ke number padhe?", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Project.RANGES.forEach { LabelChip("$it", null, it == project.upTo) { own.reach(project.id, it); chosen = null; strokes.clear() } }
        }
        if (project.byDigit) Text("${if (project.upTo >= 50) "Tumhe 1 se ${project.upTo} tak sab nahi likhna. " else ""}Har number inhi 10 ank se banta hai: 0 se 9. Model ank seekhega aur unhe jodkar poora number padhega, woh bhi jo tumne kabhi nahi likha.", style = MaterialTheme.typography.bodyLarge)
    }
    Panel(padding = 14.dp) {
        Text(if (project.byDigit) "Har ank ke kitne namune mile" else "Kya sikhana hai?", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            project.labels.forEach { label ->
                val note = "${project.count(label)} / ${project.goal}"
                if (project.byDigit) LabelChip(label, note, false, null) else LabelChip(label, note, label == asked) { chosen = label; strokes.clear() }
            }
        }
    }
}

/** Which drawings of the learner a reading came from. */
@Composable
private fun Why(reading: Reading) = Panel {
    Text("Yeh jawab kahan se aaya?", style = MaterialTheme.typography.titleLarge)
    Text("Model ne tumhari sabse milti-julti 3 drawings dhoondhi aur unka vote liya.", style = MaterialTheme.typography.bodyLarge)
    reading.parts.forEach { g ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            g.near.forEach { near -> Thumb(near.drawing, 60.dp, if (near.label == g.label) Ink.violet else Ink.line) }
            Column {
                Text(g.label, color = Ink.violet, style = MaterialTheme.typography.titleLarge)
                Text(if (g.votes == 1) "Teeno alag: sabse paas wali jeeti" else "3 mein se ${g.votes} vote", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Ten questions: the app asks, the learner draws, the model reads. The app does the marking. */
@Composable
private fun QuizOf(vm: LessonViewModel, project: Project) {
    val quiz = vm.quizOf(project)
    val questions = quiz.questions
    val index = quiz.index
    val score = quiz.score
    val strokes = quiz.strokes
    var problem by remember { mutableStateOf(false) }

    if (index >= questions.size) {
        val all = score == questions.size
        Feedback("$score / ${questions.size} sahi", when {
            all -> "Kamaal! Tumhara model pakka ho gaya."
            score >= 7 -> "Achha model hai. Jahan galti hui, wahan ke aur namune sikhao."
            else -> "Model ko aur namune chahiye. Sikhao mein jaakar thode aur do."
        }, if (all) Ink.good else Ink.brandDeep, if (all) Ink.goodSoft else Ink.brandSoft, happy = true)
        vm.newStreak?.let { NewStreakCard(it) }
        MainButton("Quiz dobara lo", color = Ink.violet) { vm.startOwnQuiz(project) }
        return
    }
    val asked = questions[index]
    val seen = quiz.reading
    // What this drawing would teach, or null if it cannot be split into the digits asked for.
    val lesson = remember(seen) { if (seen == null) null else project.examplesOf(asked, strokes) }
    Progress((index + if (seen != null) 1 else 0).toFloat() / questions.size, Ink.violet)
    Panel {
        Label("Sawaal ${index + 1} / ${questions.size}")
        Text(if (project.upTo > 0) "$asked likho" else "Banao: $asked", style = MaterialTheme.typography.headlineSmall)
        if (index == 0 && seen == null) Text("Tum banao, model padhega. Model ne yeh drawing pehle nahi dekhi, yahi asli imtihaan hai.", style = MaterialTheme.typography.bodyLarge)
        DrawPad(strokes, wide = project.byDigit, enabled = seen == null) { problem = false; strokes += it }
        if (problem) Text("Theek se nahi dikha. Thoda bada aur saaf banao.", color = Ink.miss, style = MaterialTheme.typography.bodyLarge)
        if (seen == null) {
            MainButton("Model se poochho", strokes.isNotEmpty(), Ink.violet) {
                val answer = project.read(strokes)
                problem = answer == null
                if (answer == null) strokes.clear()
                else {
                    quiz.reading = answer
                    val right = answer.text == asked
                    if (right) quiz.score++
                    vm.judgeGuess(project.id, right)
                }
            }
            TextButton({ strokes.clear() }, Modifier.fillMaxWidth(), enabled = strokes.isNotEmpty()) { Text("Mitao") }
        } else {
            val right = seen.text == asked
            Feedback(if (right) "Sahi! Model ne padha: ${seen.text}" else "Galat. Model ne padha: ${seen.text}", if (right) "" else "Tumne $asked banaya tha.", if (right) Ink.good else Ink.miss, if (right) Ink.goodSoft else Ink.missSoft)
            if (!right && !quiz.taught && lesson != null) SideButton("Yeh drawing model ko sikha do") { vm.own.teach(project.id, lesson); quiz.taught = true }
            if (!right && lesson == null) Text("Model ko ${asked.length} ank alag-alag nahi dikhe. Agli baar har ank jod kar aur beech mein jagah chhod kar likho.", style = MaterialTheme.typography.bodyLarge)
            if (quiz.taught) Text(if (project.byDigit && asked.length > 1) "Sikha diya. Iske ank ab model ke namunon mein hain." else "Sikha diya. Ab iske paas $asked ka ek aur namuna hai.", color = Ink.violet, style = MaterialTheme.typography.titleMedium)
            MainButton(if (index == questions.lastIndex) "Nateeja dekho" else "Agla sawaal", color = Ink.violet) {
                strokes.clear(); quiz.reading = null; quiz.taught = false; quiz.index++
                if (quiz.finished) vm.finishOwnQuiz()
            }
        }
    }
    if (seen != null) Why(seen)
}

/** Draw anything and see what the model makes of it. Nothing is marked here. */
@Composable
private fun Play(vm: LessonViewModel, project: Project) {
    val strokes = remember { mutableStateListOf<List<Dab>>() }
    var reading by remember { mutableStateOf<Reading?>(null) }
    val seen = reading
    Panel {
        // Both always take their room, so the board does not move under the finger between two strokes.
        Box(contentAlignment = Alignment.CenterStart) {
            Column(Modifier.shownIf(seen == null), Arrangement.spacedBy(4.dp)) {
                Text("Kuch bhi banao", style = MaterialTheme.typography.titleLarge)
                Text("Model turant batayega use kya dikha. Yahan marks nahi milte, bas khelo.", style = MaterialTheme.typography.bodyMedium)
            }
            Column(Modifier.shownIf(seen != null)) {
                Label("Model ko dikha", Ink.violet)
                Text(seen?.text.orEmpty(), color = Ink.violet, style = MaterialTheme.typography.headlineLarge, maxLines = 1)
            }
        }
        DrawPad(strokes, wide = project.byDigit) { strokes += it; reading = project.read(strokes) }
        TextButton({ strokes.clear(); reading = null }, Modifier.fillMaxWidth(), enabled = strokes.isNotEmpty()) { Text("Mitao") }
    }
    if (seen != null) Why(seen)
    Panel(color = Ink.violetSoft, raised = false) {
        Text("Ab yeh karke dekho", style = MaterialTheme.typography.titleLarge)
        listOf(
            "Kisi dost se banwao. Model ne sirf tumhari likhai dekhi hai, kya woh unki samajhta hai?",
            "Tedha ya ulta banao. Kitna tedha hone par model galti karta hai?",
            "Aisi cheez banao jo sikhayi hi nahi. Model phir bhi unhi mein se kuch bolega jo use aata hai.",
        ).forEachIndexed { i, text -> Text("${i + 1}. $text", style = MaterialTheme.typography.bodyLarge) }
        Text("Yeh model KNN hai: sabse milti-julti 3 drawings ka vote.", style = MaterialTheme.typography.bodyLarge)
        vm.catalog.tracks.flatMap { it.lessons }.firstOrNull { it.slug == "knn" }?.let { lesson -> SideButton("KNN ka lesson kholo") { vm.open(lesson) } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Data(own: OwnModels, project: Project) {
    var remove by remember { mutableStateOf<Example?>(null) }
    var forget by remember { mutableStateOf(false) }
    // After a smaller range was chosen, the other digits rest: they are kept, and not shown.
    val shown = project.active
    Panel {
        Text("Model ki nazar se", style = MaterialTheme.typography.titleLarge)
        Text("Phone ko tasveer nahi dikhti. Use dikhte hain ${Drawing.SIDE} x ${Drawing.SIDE} khaane, aur har khaane mein kitni syahi hai: 0 se 15 tak ka number.", style = MaterialTheme.typography.bodyLarge)
        if (shown.isEmpty()) Text("Abhi koi drawing nahi hai.", color = Ink.soft, style = MaterialTheme.typography.bodyLarge)
        else {
            Row(Modifier.fillMaxWidth(), Arrangement.Center) { Thumb(shown.last().drawing, 190.dp, Ink.line, grid = true) }
            Text("Tumhari sabse nayi drawing", Modifier.fillMaxWidth(), color = Ink.soft, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
        }
    }
    if (shown.isNotEmpty()) Panel {
        Text("Tumhara data", style = MaterialTheme.typography.titleLarge)
        Text("Koi drawing kharab ya galat naam ke neeche hai? Us par tap karke hata do. Kharab data se model bhi kharab banta hai.", style = MaterialTheme.typography.bodyLarge)
        project.labels.filter { project.count(it) > 0 }.forEach { label ->
            Text(label, color = Ink.violet, style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                project.examples.filter { it.label == label }.forEachIndexed { i, example ->
                    Box(Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { remove = example }.semantics { contentDescription = "$label, drawing ${i + 1}. Hatane ke liye tap karo" }) {
                        Thumb(example.drawing, 56.dp, Ink.line)
                    }
                }
            }
        }
    }
    if (project.examples.isNotEmpty() || project.mine) TextButton({ forget = true }, Modifier.fillMaxWidth()) { Text(if (project.mine) "Yeh model hata do" else "Sab mitakar naye sire se sikhao", color = Ink.miss) }
    remove?.let { Ask("Yeh drawing hata dein?", "Model ise bhool jaayega.", "Hata do", { remove = null }) { own.remove(project.id, it) } }
    if (forget) Ask(if (project.mine) "Yeh model hata dein?" else "Sab kuch mita dein?", "Iski ${project.examples.size} drawings aur score hat jaayenge. Yeh wapas nahi aayenge.", "Mita do", { forget = false }) { own.forget(project.id) }
}

@Composable
private fun Ask(title: String, text: String, yes: String, onClose: () -> Unit, onYes: () -> Unit) = AlertDialog(
    onDismissRequest = onClose,
    title = { Text(title) },
    text = { Text(text) },
    confirmButton = { Button({ onClose(); onYes() }) { Text(yes) } },
    dismissButton = { TextButton(onClose) { Text("Rehne do") } },
)

/** One thing a model knows. Only tells something when [onClick] is null. */
@Composable
private fun LabelChip(label: String, note: String?, on: Boolean, onClick: (() -> Unit)?) =
    Column(
        Modifier.clip(RoundedCornerShape(16.dp)).background(if (on) Ink.violet else Ink.violetSoft)
            .then(if (onClick == null) Modifier.semantics(mergeDescendants = true) {} else Modifier.selectable(on, role = Role.Button, onClick = onClick))
            .sizeIn(minWidth = 52.dp, minHeight = 48.dp).padding(horizontal = 12.dp, vertical = 6.dp),
        Arrangement.Center, Alignment.CenterHorizontally,
    ) {
        Text(label, color = if (on) Ink.card else Ink.text, style = MaterialTheme.typography.titleLarge)
        if (note != null) Text(note, color = if (on) Ink.card else Ink.soft, style = MaterialTheme.typography.bodyMedium)
    }

/** Keeps its room when hidden, and is then also hidden from a screen reader. */
private fun Modifier.shownIf(shown: Boolean) = if (shown) this else alpha(0f).clearAndSetSemantics {}

/** A board to write on with a finger, [wide] for a number of several digits. Reports each stroke when the finger lifts. A touch here never scrolls the page. */
@Composable
private fun DrawPad(strokes: List<List<Dab>>, wide: Boolean = false, enabled: Boolean = true, onStroke: (List<Dab>) -> Unit) {
    val now = remember { mutableStateListOf<Dab>() }
    val report by rememberUpdatedState(onStroke)
    Box(Modifier.fillMaxWidth(), Alignment.Center) {
        Canvas(
            Modifier.widthIn(max = if (wide) 400.dp else 260.dp).fillMaxWidth().aspectRatio(if (wide) 1.6f else 1f).clip(RoundedCornerShape(22.dp)).background(Ink.page).border(2.dp, Ink.line, RoundedCornerShape(22.dp))
                .testTag("pad").semantics { contentDescription = "Likhne ki jagah. Yahan ungli se banao" }
                .pointerInput(enabled) {
                    now.clear() // a line cut off when the board was switched off
                    if (enabled) awaitEachGesture {
                        // Both in board heights, so a wide board does not squeeze what is written on it.
                        fun dab(at: Offset) = Dab(at.x.coerceIn(0f, size.width.toFloat()) / size.height, (at.y / size.height).coerceIn(0f, 1f))
                        val down = awaitFirstDown()
                        down.consume()
                        now += dab(down.position)
                        drag(down.id) { it.consume(); now += dab(it.position) }
                        val stroke = now.toList()
                        now.clear()
                        report(stroke)
                    }
                },
        ) {
            val line = Stroke(size.height * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            (strokes + listOf(now.toList())).filter { it.isNotEmpty() }.forEach { stroke ->
                val path = Path().apply {
                    moveTo(stroke[0].x * size.height, stroke[0].y * size.height)
                    if (stroke.size == 1) lineTo(stroke[0].x * size.height + 0.1f, stroke[0].y * size.height)
                    stroke.drop(1).forEach { lineTo(it.x * size.height, it.y * size.height) }
                }
                drawPath(path, Ink.text, style = line)
            }
        }
        if (strokes.isEmpty() && now.isEmpty()) Text("Yahan ungli se likho", color = Ink.soft, style = MaterialTheme.typography.bodyLarge)
    }
}

/** A drawing as the model sees it, square by square. */
@Composable
private fun Thumb(drawing: Drawing, side: Dp, edge: Color, grid: Boolean = false) {
    // One small picture stretched large: hundreds of these must not slow a cheap phone down.
    val picture = remember(drawing) {
        val dots = IntArray(Drawing.SIDE * Drawing.SIDE) { Ink.violet.copy(alpha = drawing.ink(it / Drawing.SIDE, it % Drawing.SIDE) / 15f).toArgb() }
        Bitmap.createBitmap(dots, Drawing.SIDE, Drawing.SIDE, Bitmap.Config.ARGB_8888).asImageBitmap()
    }
    Canvas(Modifier.size(side).clip(RoundedCornerShape(12.dp)).background(Ink.card).border(2.dp, edge, RoundedCornerShape(12.dp))) {
        val cell = size.width / Drawing.SIDE
        drawImage(picture, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), filterQuality = FilterQuality.None)
        if (grid) for (i in 1 until Drawing.SIDE) {
            drawLine(Ink.line, Offset(i * cell, 0f), Offset(i * cell, size.height))
            drawLine(Ink.line, Offset(0f, i * cell), Offset(size.width, i * cell))
        }
    }
}
