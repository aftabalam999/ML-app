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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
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
    val own = vm.own
    Panel {
        Label("Khud ka AI", Ink.violet)
        Text("Apna model banao", style = MaterialTheme.typography.titleLarge)
        Text("Ungli se ank likho, phone ko sikhao, phir dekho woh tumhari likhai pehchanta hai ya nahi.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
        if (own.examples.isNotEmpty()) Text(
            if (own.results.isEmpty()) "${own.examples.size} drawings sikhayi" else "${own.examples.size} drawings sikhayi, pichhle ${own.results.length} mein ${own.results.count { it == '1' }} sahi",
            color = Ink.violet, style = MaterialTheme.typography.titleMedium,
        )
        SideButton(if (own.examples.isEmpty()) "Phone ko sikhao" else "Apna model kholo", onClick = vm::showOwn)
    }
}

/** Teach the phone your own handwriting, test it on new drawings, and look at the data behind it. */
@Composable
fun OwnModelScreen(vm: LessonViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(if (vm.own.complete) 1 else 0) }
    Column(Modifier.fillMaxSize().background(Ink.page).statusBarsPadding()) {
        TopBar("Apna model", { vm.back() })
        PillTabs(listOf("Sikhao", "Parkho", "Data"), tab) { tab = it }
        key(tab) {
            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(14.dp)) {
                when (tab) {
                    0 -> Teach(vm.own) { tab = 1 }
                    1 -> Try(vm) { tab = 0 }
                    else -> Data(vm.own)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Teach(own: OwnModel, onTry: () -> Unit) {
    val strokes = remember { mutableStateListOf<List<Dab>>() }
    var chosen by remember { mutableStateOf<Int?>(null) }
    var tooSmall by remember { mutableStateOf(false) }
    val digit = chosen?.takeIf { it in own.digits } ?: own.wanted
    if (own.complete) {
        Feedback("Model taiyar hai!", "Tumne ${own.examples.size} drawings se use sikhaya. Ab nayi drawing banakar parkho.", Ink.good, Ink.goodSoft, happy = true)
        MainButton("Ab parkho", onClick = onTry)
        own.nextDigit?.let { SideButton("Ank $it bhi sikhao") { own.addDigit(); chosen = null } }
    }
    Panel {
        if (!own.complete) {
            Label("${own.taught} / ${own.digits.size * OwnModel.GOAL} drawings")
            Progress(own.taught.toFloat() / (own.digits.size * OwnModel.GOAL), Ink.violet)
        }
        Text("Ank $digit likho", style = MaterialTheme.typography.headlineSmall)
        if (own.examples.isEmpty()) Text("Jaise roz likhte ho waise hi likho. Har ank ke ${OwnModel.GOAL} namune chahiye.", style = MaterialTheme.typography.bodyLarge)
        DrawPad(strokes) { tooSmall = false; strokes += it }
        if (tooSmall) Text("Bahut chhota hai. Thoda bada likho.", color = Ink.miss, style = MaterialTheme.typography.bodyLarge)
        MainButton("Sikha do: yeh $digit hai", strokes.isNotEmpty(), Ink.violet) {
            val drawing = Drawing.of(strokes)
            tooSmall = drawing == null
            if (drawing != null) own.teach(digit, drawing)
            // Once the chosen digit has enough, the others get their turn again.
            if (!own.complete && own.count(digit) >= OwnModel.GOAL) chosen = null
            strokes.clear()
        }
        TextButton({ strokes.clear() }, Modifier.fillMaxWidth(), enabled = strokes.isNotEmpty()) { Text("Mitao") }
    }
    Panel(padding = 14.dp) {
        Text("Kaun sa ank sikhana hai?", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            own.digits.forEach { DigitChip(it, "${own.count(it)} namune", it == digit) { chosen = it; strokes.clear() } }
        }
    }
}

/** What the learner said about the guess on screen. */
private enum class Said { NOTHING, WRONG, RIGHT, TAUGHT, UNKNOWN }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Try(vm: LessonViewModel, onTeach: () -> Unit) {
    val own = vm.own
    if (!own.canGuess) return Panel {
        Text("Pehle model ko sikhao", style = MaterialTheme.typography.titleLarge)
        Text("Abhi uske paas kaafi namune nahi hain. Kam se kam do ank ke 3-3 namune do.", style = MaterialTheme.typography.bodyLarge)
        MainButton("Sikhao", color = Ink.violet, onClick = onTeach)
    }
    val strokes = remember { mutableStateListOf<List<Dab>>() }
    var said by remember { mutableStateOf(Said.NOTHING) }
    // Worked out from the examples as they were: after "wrong" this drawing becomes one of them.
    var drawing by remember { mutableStateOf<Drawing?>(null) }
    var guess by remember { mutableStateOf<Guess?>(null) }
    val clear = { strokes.clear(); said = Said.NOTHING; drawing = null; guess = null }

    val g = guess
    val d = drawing
    Panel {
        // Both always take their room, so the board does not move under the finger between two strokes.
        Box(contentAlignment = Alignment.CenterStart) {
            Column(Modifier.shownIf(g == null), Arrangement.spacedBy(4.dp)) {
                Text("Koi nayi drawing banao", style = MaterialTheme.typography.titleLarge)
                Text("Inme se koi ank: ${own.digits.filter { own.count(it) > 0 }.joinToString(", ")}. Model ne yeh drawing pehle nahi dekhi, yahi asli imtihaan hai.", style = MaterialTheme.typography.bodyMedium)
            }
            Row(Modifier.shownIf(g != null), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                val digit = g?.digit ?: 0
                Text("$digit", color = Ink.violet, style = MaterialTheme.typography.headlineLarge.copy(fontSize = 60.sp, lineHeight = 68.sp))
                Column {
                    Label("Mera andaza", Ink.violet)
                    Text(when (g?.votes) { 3 -> "Yeh toh $digit hai!"; 2 -> "Lagta hai $digit hai"; else -> "Tukka: shayad $digit" }, style = MaterialTheme.typography.titleLarge)
                    Text("3 mein se ${g?.votes ?: 0} vote", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        DrawPad(strokes, enabled = said == Said.NOTHING) {
            strokes += it
            drawing = Drawing.of(strokes)
            guess = drawing?.let { d -> guess(own.examples, d) }
        }
        if (g != null && d != null) when (said) {
            Said.NOTHING -> {
                MainButton("Sahi pehchana", color = Ink.good) { vm.judgeGuess(true); said = Said.RIGHT }
                // Counted at once, so leaving here does not hide the mistake.
                SideButton("Galat hai") { vm.judgeGuess(false); said = Said.WRONG }
            }
            Said.WRONG -> {
                Text("Asal mein kya likha tha?", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    own.digits.filter { it != g.digit }.forEach { real ->
                        DigitChip(real, null, false) { own.teach(real, d); said = Said.TAUGHT }
                    }
                }
                SideButton("Kuch aur likha tha") { own.excuse(); said = Said.UNKNOWN }
            }
            Said.RIGHT -> Text("Sahi! Score mein jud gaya.", color = Ink.good, style = MaterialTheme.typography.titleMedium)
            Said.TAUGHT -> Text("Galti se bhi seekha: yeh drawing ab uske namunon mein hai. Par faisla 3 ke vote se hota hai, isliye waisi ek-do aur sikhao.", color = Ink.violet, style = MaterialTheme.typography.titleMedium)
            Said.UNKNOWN -> {
                Text("Model sirf wahi ank bol sakta hai jo use sikhaye gaye. Baaki har cheez ko bhi woh unhi mein se kuch samajh leta hai, chahe teeno vote mil jaayein.", color = Ink.violet, style = MaterialTheme.typography.titleMedium)
                TextButton({ vm.judgeGuess(false); said = Said.WRONG }, Modifier.fillMaxWidth()) { Text("Galti se dabaya? Wapas jao") }
            }
        } else if (strokes.isNotEmpty()) Text("Bahut chhota hai. Thoda bada likho.", color = Ink.miss, style = MaterialTheme.typography.bodyLarge)
        if (said == Said.NOTHING || said == Said.WRONG) TextButton(clear, Modifier.fillMaxWidth(), enabled = strokes.isNotEmpty()) { Text("Mitao") }
        else MainButton("Agli drawing", color = Ink.violet, onClick = clear)
    }
    if (g != null) Panel {
        Text("Yeh andaza kahan se aaya?", style = MaterialTheme.typography.titleLarge)
        Text("Tumhari in ${g.near.size} drawings se sabse zyada mila. ${if (g.votes == 1) "Teeno alag the, isliye sabse milti-julti wali jeeti." else "${g.votes} drawings ank ${g.digit} ki hain, isliye ${g.digit} jeeta."}", style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            g.near.forEach { near ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Thumb(near.drawing, 76.dp, if (near.digit == g.digit) Ink.violet else Ink.line)
                    Text("${near.digit}", color = if (near.digit == g.digit) Ink.violet else Ink.soft, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }

    if (own.results.isNotEmpty()) Panel {
        val good = own.results.count { it == '1' }
        Label("Nayi drawings par score")
        Text("Pichhle ${own.results.length} mein $good sahi", style = MaterialTheme.typography.titleLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            own.results.forEach { r ->
                Box(Modifier.size(22.dp).clip(CircleShape).background(if (r == '1') Ink.good else Ink.missSoft), Alignment.Center) {
                    if (r == '1') Tick(Ink.card, Modifier.size(12.dp)) else Text("x", color = Ink.miss, fontSize = 13.sp, lineHeight = 14.sp)
                }
            }
        }
        Text("Yeh test ka score hai: sirf un drawings par jo model ne seekhte waqt nahi dekhi thi.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
    }
    Panel(color = Ink.violetSoft, raised = false) {
        Text("Ab yeh karke dekho", style = MaterialTheme.typography.titleLarge)
        listOf(
            "Kisi dost se likhwao. Model ne sirf tumhari likhai dekhi hai, kya woh unki samajhta hai?",
            "Ank ko tedha likho. Kitna tedha hone par model galti karta hai?",
            "Aisa ank ya akshar likho jo sikhaya hi nahi. Model kya bolta hai?",
        ).forEachIndexed { i, text -> Text("${i + 1}. $text", style = MaterialTheme.typography.bodyLarge) }
        Text("Yeh model KNN hai: sabse milti-julti 3 drawings ka vote.", style = MaterialTheme.typography.bodyLarge)
        vm.catalog.tracks.flatMap { it.lessons }.firstOrNull { it.slug == "knn" }?.let { lesson -> SideButton("KNN ka lesson kholo") { vm.open(lesson) } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Data(own: OwnModel) {
    var remove by remember { mutableStateOf<Example?>(null) }
    var forget by remember { mutableStateOf(false) }
    Panel {
        Text("Model ki nazar se", style = MaterialTheme.typography.titleLarge)
        Text("Phone ko ank nahi dikhta. Use dikhte hain ${Drawing.SIDE} x ${Drawing.SIDE} khaane, aur har khaane mein kitni syahi hai: 0 se 15 tak ka number.", style = MaterialTheme.typography.bodyLarge)
        if (own.examples.isEmpty()) Text("Abhi koi drawing nahi hai.", color = Ink.soft, style = MaterialTheme.typography.bodyLarge)
        else {
            Row(Modifier.fillMaxWidth(), Arrangement.Center) { Thumb(own.examples.last().drawing, 190.dp, Ink.line, grid = true) }
            Text("Tumhari sabse nayi drawing", Modifier.fillMaxWidth(), color = Ink.soft, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
        }
    }
    if (own.examples.isEmpty()) return
    Panel {
        Text("Tumhara data", style = MaterialTheme.typography.titleLarge)
        Text("Koi drawing kharab ya galat ank ke neeche hai? Us par tap karke hata do. Kharab data se model bhi kharab banta hai.", style = MaterialTheme.typography.bodyLarge)
        OwnModel.ORDER.filter { own.count(it) > 0 }.forEach { digit ->
            Text("Ank $digit", color = Ink.violet, style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                own.examples.filter { it.digit == digit }.forEachIndexed { i, example ->
                    Box(Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { remove = example }.semantics { contentDescription = "Ank $digit, drawing ${i + 1}. Hatane ke liye tap karo" }) {
                        Thumb(example.drawing, 56.dp, Ink.line)
                    }
                }
            }
        }
    }
    TextButton({ forget = true }, Modifier.fillMaxWidth()) { Text("Sab mitakar naye sire se sikhao", color = Ink.miss) }
    remove?.let { Ask("Yeh drawing hata dein?", "Model ise bhool jaayega.", "Hata do", { remove = null }) { own.remove(it) } }
    if (forget) Ask("Sab kuch mita dein?", "Tumhari ${own.examples.size} drawings aur score hat jaayenge. Yeh wapas nahi aayenge.", "Mita do", { forget = false }) { own.forget() }
}

@Composable
private fun Ask(title: String, text: String, yes: String, onClose: () -> Unit, onYes: () -> Unit) = AlertDialog(
    onDismissRequest = onClose,
    title = { Text(title) },
    text = { Text(text) },
    confirmButton = { Button({ onClose(); onYes() }) { Text(yes) } },
    dismissButton = { TextButton(onClose) { Text("Rehne do") } },
)

@Composable
private fun DigitChip(digit: Int, note: String?, on: Boolean, onClick: () -> Unit) =
    Column(
        Modifier.clip(RoundedCornerShape(16.dp)).background(if (on) Ink.violet else Ink.violetSoft).selectable(on, role = Role.Button, onClick = onClick)
            .sizeIn(minWidth = 52.dp, minHeight = 48.dp).padding(horizontal = 12.dp, vertical = 6.dp),
        Arrangement.Center, Alignment.CenterHorizontally,
    ) {
        Text("$digit", color = if (on) Ink.card else Ink.text, style = MaterialTheme.typography.titleLarge)
        if (note != null) Text(note, color = if (on) Ink.card else Ink.soft, style = MaterialTheme.typography.bodyMedium)
    }

/** Keeps its room when hidden, and is then also hidden from a screen reader. */
private fun Modifier.shownIf(shown: Boolean) = if (shown) this else alpha(0f).clearAndSetSemantics {}

/** A board to write on with a finger. Reports each stroke when the finger lifts. A touch here never scrolls the page. */
@Composable
private fun DrawPad(strokes: List<List<Dab>>, enabled: Boolean = true, onStroke: (List<Dab>) -> Unit) {
    val now = remember { mutableStateListOf<Dab>() }
    val report by rememberUpdatedState(onStroke)
    Box(Modifier.fillMaxWidth(), Alignment.Center) {
        Canvas(
            Modifier.widthIn(max = 260.dp).fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(22.dp)).background(Ink.page).border(2.dp, Ink.line, RoundedCornerShape(22.dp))
                .testTag("pad").semantics { contentDescription = "Likhne ki jagah. Yahan ungli se ank likho" }
                .pointerInput(enabled) {
                    now.clear() // a line cut off when the board was switched off
                    if (enabled) awaitEachGesture {
                        fun dab(at: Offset) = Dab((at.x / size.width).coerceIn(0f, 1f), (at.y / size.height).coerceIn(0f, 1f))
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
            val line = Stroke(size.width * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            (strokes + listOf(now.toList())).filter { it.isNotEmpty() }.forEach { stroke ->
                val path = Path().apply {
                    moveTo(stroke[0].x * size.width, stroke[0].y * size.height)
                    if (stroke.size == 1) lineTo(stroke[0].x * size.width + 0.1f, stroke[0].y * size.height)
                    stroke.drop(1).forEach { lineTo(it.x * size.width, it.y * size.height) }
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
