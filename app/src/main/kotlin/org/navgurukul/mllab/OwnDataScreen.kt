package org.navgurukul.mllab

import android.content.ClipData
import android.content.ClipboardManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

private val teal = Color(0xFF0F7F86)

/** The way in, on the home screen. */
@Composable
fun TablesCard(vm: LessonViewModel) = Panel {
    val count = vm.tables.all.size
    Label("Asli duniya", teal)
    Text("Apna data", style = MaterialTheme.typography.titleLarge)
    Text("Dukaan ki bikri, marks, kharcha: apne numbers likho, graph dekho, aur model se andaza lagwao.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
    if (count > 0) Text(if (count == 1) "1 table bani hai" else "$count tables bani hain", color = teal, style = MaterialTheme.typography.titleMedium)
    SideButton(if (count == 0) "Apni table banao" else "Meri tables kholo", onClick = vm::showTables)
}

@Composable
private fun Page(title: String, vm: LessonViewModel, content: @Composable () -> Unit) = Column(Modifier.fillMaxSize().background(Ink.page).statusBarsPadding()) {
    TopBar(title, { vm.back() })
    Column(Modifier.fillMaxWidth().weight(1f).imePadding().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(14.dp)) { content() }
}

@Composable
fun TablesScreen(vm: LessonViewModel) = Page("Apna data", vm) {
    Panel(color = teal, raised = false) {
        Text("Do cheezein jo saath badalti hain, unhe likho. Model ek dekhkar doosri ka andaza lagayega. Sab isi phone mein rehta hai.", color = Color.White, style = MaterialTheme.typography.bodyLarge)
    }
    if (vm.tables.full) Text("${OwnTable.MOST_TABLES} tables ho gayi. Nayi ke liye koi purani hatao.", color = Ink.miss, style = MaterialTheme.typography.bodyLarge)
    MainButton("Nayi table banao", !vm.tables.full, teal, vm::newTable)
    if (vm.tables.all.isNotEmpty()) Panel(padding = 14.dp) {
        Label("Meri tables", teal)
        vm.tables.list.forEach { TableRow(it, "${it.rows.size} rows", true) { vm.openTable(it.id) } }
    }
    Panel(padding = 14.dp) {
        Label("Namoona: pehle inhe aazmao", teal)
        Text("Yeh numbers banaye hue hain. Khologe toh tumhari copy banegi, use badal sakte ho.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
        OwnTable.SAMPLES.forEach { TableRow(it, "${it.xName} se ${it.yName}", !vm.tables.full || vm.tables.copyOf(it) != null) { vm.openSample(it) } }
    }
}

@Composable
private fun TableRow(table: OwnTable, about: String, enabled: Boolean, onClick: () -> Unit) =
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(enabled, role = Role.Button, onClick = onClick).alpha(if (enabled) 1f else 0.5f).heightIn(min = 56.dp).padding(8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(table.name, style = MaterialTheme.typography.titleMedium)
            Text(about, color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
        }
        Chevron()
    }

@Composable
fun NewTableScreen(vm: LessonViewModel) {
    var name by rememberSaveable { mutableStateOf("") }
    var x by rememberSaveable { mutableStateOf("") }
    var y by rememberSaveable { mutableStateOf("") }
    val ready = OwnTable.tidyName(x).isNotEmpty() && OwnTable.tidyName(y).isNotEmpty()
    Page("Nayi table", vm) {
        Panel {
            Text("Tumhe pehle se kya pata hoga?", style = MaterialTheme.typography.titleMedium)
            NameField(x, "Jaise: Taapmaan, ghante, tareekh", "x-name") { x = it }
            Text("Kiska andaza chahiye?", style = MaterialTheme.typography.titleMedium)
            NameField(y, "Jaise: Bikri, marks, kharcha", "y-name") { y = it }
            Text("Dono number hone chahiye.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
        }
        Panel {
            Text("Table ka naam", style = MaterialTheme.typography.titleMedium)
            NameField(name, "Jaise: Meri dukaan", "table-name") { name = it }
        }
        if (ready) Text("Model ${OwnTable.tidyName(x)} dekhkar ${OwnTable.tidyName(y)} ka andaza lagayega.", style = MaterialTheme.typography.bodyLarge)
        MainButton("Table banao", ready, teal) { vm.createTable(name, x, y) }
    }
}

@Composable
private fun NameField(value: String, label: String, tag: String, onChange: (String) -> Unit) =
    OutlinedTextField(value, { onChange(it.take(OwnTable.LONGEST)) }, Modifier.fillMaxWidth().testTag(tag), label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Next))

@Composable
fun TableScreen(vm: LessonViewModel, id: String) {
    // It was deleted here.
    val table = vm.tables.all[id] ?: return LaunchedEffect(Unit) { vm.back() }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    // Kept here, so that a look at the graph does not lose a half-typed row.
    val entry = rememberSaveable(saver = Typing.SAVER) { Typing() }
    val study = remember(table.rows) { Study.of(table) }
    Column(Modifier.fillMaxSize().background(Ink.page).statusBarsPadding()) {
        TopBar(table.name, { vm.back() })
        PillTabs(listOf("Data", "Graph", "Model", "Python"), tab) { tab = it }
        if (tab == 0) DataTab(vm, table, entry) { tab = it }
        else key(tab) {
            Column(Modifier.fillMaxWidth().weight(1f).imePadding().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(14.dp)) {
                when {
                    tab == 1 && table.rows.size >= 2 -> GraphTab(table) { tab = 2 }
                    study is Study.TooLittle -> Panel {
                        Text("Thoda aur data chahiye", style = MaterialTheme.typography.titleLarge)
                        Text(
                            if (tab == 1) "Graph ke liye kam se kam 2 rows likho."
                            else if (study.rows > 0) "Model ke liye kam se kam ${Study.FEWEST_ROWS} rows chahiye. Abhi ${study.rows} aur likho, sab alag."
                            else "${table.xName} ke kam se kam 3 alag numbers chahiye.",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        MainButton("Data likho", color = teal) { tab = 0 }
                    }
                    study is Study.AllSame -> Panel {
                        Text("Har row mein ${table.yName} ek jaisa hai", style = MaterialTheme.typography.titleLarge)
                        Text("Jo badalta hi nahi, uske liye model ki zaroorat nahi: jawab hamesha wahi rahega.", style = MaterialTheme.typography.bodyLarge)
                    }
                    study is Study.Learned && tab == 2 -> ModelTab(table, study)
                    else -> PythonTab(table)
                }
            }
        }
    }
}

/** The row being typed. [place] is that of the row being changed, or -1 for a new one. */
private class Typing(x: String = "", y: String = "", place: Int = -1) {
    var x by mutableStateOf(x)
    var y by mutableStateOf(y)
    var place by mutableIntStateOf(place)
    fun clear() { x = ""; y = ""; place = -1 }

    companion object {
        val SAVER = listSaver<Typing, Any>({ listOf(it.x, it.y, it.place) }, { Typing(it[0] as String, it[1] as String, it[2] as Int) })
    }
}

@Composable
private fun DataTab(vm: LessonViewModel, table: OwnTable, entry: Typing, go: (Int) -> Unit) {
    val full = table.rows.size >= OwnTable.MOST_ROWS
    var wrong by rememberSaveable { mutableStateOf(false) }
    var pasting by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    val first = remember { FocusRequester() }
    val second = remember { FocusRequester() }
    val list = rememberLazyListState()
    /** Goes up by one to bring the entry fields into view and put the cursor in the first. */
    var focus by remember { mutableIntStateOf(0) }
    LaunchedEffect(focus) {
        if (focus == 0) return@LaunchedEffect
        list.scrollToItem(0) // the fields do not exist while they are scrolled away
        withFrameNanos { }
        runCatching { first.requestFocus() }
    }
    fun save() {
        if (full && entry.place < 0) return // the keyboard's Done comes here too
        val a = OwnTable.number(entry.x)
        val b = OwnTable.number(entry.y)
        wrong = a == null || b == null
        if (a == null || b == null) return
        vm.tables.setRows(table.id, if (entry.place in table.rows.indices) table.rows.toMutableList().also { it[entry.place] = Entry(a, b) } else table.rows + Entry(a, b))
        entry.clear()
        focus++
    }
    if (pasting) return PastePage(table, { pasting = false }) { rows -> vm.tables.setRows(table.id, table.rows + rows); pasting = false }
    LazyColumn(Modifier.fillMaxSize().testTag("rows").imePadding().navigationBarsPadding(), list, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item("entry") {
            Panel {
                Text(if (entry.place >= 0) "Row ${entry.place + 1} badlo" else "Row ${table.rows.size + 1} likho", style = MaterialTheme.typography.titleMedium)
                NumberField(entry.x, table.xName, "x", ImeAction.Next, Modifier.focusRequester(first), { second.requestFocus() }) { entry.x = it; wrong = false }
                NumberField(entry.y, table.yName, "y", ImeAction.Done, Modifier.focusRequester(second), ::save) { entry.y = it; wrong = false }
                if (wrong) Text("Dono jagah sirf number likho, jaise 45, 12.5 ya 1,200.", color = Ink.miss, style = MaterialTheme.typography.bodyMedium)
                if (full && entry.place < 0) Text("${OwnTable.MOST_ROWS} rows ho gayi: is app ke liye itna kaafi hai.", color = Ink.miss, style = MaterialTheme.typography.bodyMedium)
                MainButton(if (entry.place >= 0) "Badal do" else "Row jodo", entry.x.isNotBlank() && entry.y.isNotBlank() && (entry.place >= 0 || !full), teal, ::save)
                if (entry.place >= 0) Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
                    TextButton({ vm.tables.setRows(table.id, table.rows.filterIndexed { i, _ -> i != entry.place }); entry.clear() }) { Text("Yeh row hatao", color = Ink.miss) }
                    TextButton({ entry.clear(); wrong = false }) { Text("Rehne do") }
                } else TextButton({ pasting = true }, Modifier.fillMaxWidth(), enabled = !full) { Text("Excel ya Sheets se paste karo") }
            }
        }
        if (table.rows.isNotEmpty()) {
            item("next") { SideButton(if (table.rows.size < Study.FEWEST_ROWS) "Graph dekho" else "Model banao") { go(if (table.rows.size < Study.FEWEST_ROWS) 1 else 2) } }
            item("head") {
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), Arrangement.spacedBy(12.dp)) {
                    listOf(table.xName, table.yName).forEach { Text(it, Modifier.weight(1f), color = teal, style = MaterialTheme.typography.titleMedium) }
                }
            }
            itemsIndexed(table.rows) { i, row ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (i == entry.place) Ink.brandSoft else Ink.card)
                        .clickable(onClickLabel = "Badlo", role = Role.Button) { entry.place = i; entry.x = plainNumber(row.x); entry.y = plainNumber(row.y); wrong = false; focus++ }
                        .heightIn(min = 48.dp).padding(horizontal = 14.dp),
                    Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
                ) { listOf(row.x, row.y).forEach { Text(plainNumber(it), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge) } }
            }
            item("hint") { Text("Kisi row ko badalne ya hatane ke liye us par tap karo.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium) }
        }
        item("delete") { TextButton({ deleting = true }, Modifier.fillMaxWidth()) { Text("Poori table hatao", color = Ink.miss) } }
    }
    if (deleting) AlertDialog(
        onDismissRequest = { deleting = false },
        title = { Text("Table hata dein?") },
        text = { Text("\"${table.name}\" ki ${table.rows.size} rows hamesha ke liye hat jaayengi.") },
        confirmButton = { Button({ deleting = false; vm.tables.forget(table.id) }) { Text("Hata do") } },
        dismissButton = { TextButton({ deleting = false }) { Text("Rehne do") } },
    )
}

@Composable
private fun NumberField(value: String, label: String, tag: String, action: ImeAction, modifier: Modifier, onDone: () -> Unit, onChange: (String) -> Unit) =
    OutlinedTextField(
        value, { onChange(it.take(20)) }, modifier.fillMaxWidth().testTag(tag), label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = action), keyboardActions = KeyboardActions { onDone() },
    )

/** In place of the table, not over it: in a dialog the keyboard would cover the button, which stays above it here. */
@Composable
private fun PastePage(table: OwnTable, onClose: () -> Unit, onAdd: (List<Entry>) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val found = remember(text) { Pasted.read(text) }
    val room = OwnTable.MOST_ROWS - table.rows.size
    BackHandler(onBack = onClose)
    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), Arrangement.spacedBy(14.dp)) {
        Panel {
            Text("Yahan paste karo", style = MaterialTheme.typography.titleLarge)
            Text("Do column copy karo: pehla ${table.xName}, doosra ${table.yName}.", style = MaterialTheme.typography.bodyLarge)
            // Far more than 200 lines need; a whole workbook would freeze the field.
            OutlinedTextField(text, { text = it.take(20_000) }, Modifier.fillMaxWidth().heightIn(min = 96.dp, max = 150.dp).testTag("paste"))
            if (text.isNotBlank()) Text(
                "${minOf(found.rows.size, room)} rows mili." + (if (found.skipped > 0) " ${found.skipped} line mein do saaf number nahi the, woh chhod di." else "") + (if (found.rows.size > room) " Baaki ke liye jagah nahi hai." else ""),
                color = if (found.rows.isEmpty()) Ink.miss else Ink.good, style = MaterialTheme.typography.bodyLarge,
            )
        }
        if (found.rows.isNotEmpty()) Panel {
            Text("Aise padha gaya. Sahi hai?", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { listOf(table.xName, table.yName).forEach { Text(it, Modifier.weight(1f), color = teal, style = MaterialTheme.typography.titleMedium) } }
            found.rows.take(3).forEach { e -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { listOf(e.x, e.y).forEach { Text(plainNumber(it), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge) } } }
            found.names?.let { (a, b) -> Text("Paste kiye columns ke naam: $a, $b.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium) }
        }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            TextButton(onClose) { Text("Rehne do") }
            Box(Modifier.weight(1f)) { MainButton("Jodo", found.rows.isNotEmpty(), teal) { onAdd(found.rows.take(room)) } }
        }
    }
}

private fun scatter(table: OwnTable, line: Line? = null, misses: String = "", mark: Pair<Double, Double>? = null) =
    Figure.Scatter(table.points, emptyList(), "", mark, table.xName, table.yName, line, misses)

@Composable
private fun GraphTab(table: OwnTable, onNext: () -> Unit) {
    Panel {
        Text("Har dot ek row hai", style = MaterialTheme.typography.titleLarge)
        FigureView(scatter(table), "${table.rows.size} dots: neeche ${table.xName}, upar ${table.yName}")
        Text("Dekho: daayein jaate hue dots upar ja rahe hain, neeche, ya bikhre hue hain? Pehle khud socho, phir model se poochho.", style = MaterialTheme.typography.bodyLarge)
    }
    MainButton("Model banao", color = teal, onClick = onNext)
}

/** A round step of x that the learner's data really covers, so that "1 zyada" is not a speck on an axis of thousands. */
internal fun roundStep(low: Double, high: Double) = 10.0.pow(floor(log10((high - low) / 2)))

@Composable
private fun ModelTab(table: OwnTable, study: Study.Learned) {
    var ask by rememberSaveable { mutableStateOf("") }
    val x = OwnTable.number(ask)
    val answer = x?.let(study::predict)
    val step = roundStep(study.low, study.high)
    val change = study.line.slope * step
    Panel {
        Text("Model ne yeh line seekhi", style = MaterialTheme.typography.titleLarge)
        FigureView(
            scatter(table, study.line, "miss", if (x != null && answer != null) x to answer.y else null),
            "${table.rows.size} dots aur unke beech se guzarti line. Laal lines batati hain ki line kitna chooki.",
        )
        Text(
            when {
                study.curved -> "Dots seedhe nahi chalte, ek mod lete hain. Seedhi line inke liye sahi nahi."
                study.verdict == Study.Verdict.NONE -> "Dots is line ke aas-paas nahi hain. Line bas beech se nikal gayi hai."
                else -> "${table.xName} mein ${shortNumber(step)} badhe, toh ${table.yName} lagbhag ${shortNumber(abs(change))} ${if (change >= 0) "zyada" else "kam"}."
            },
            style = MaterialTheme.typography.bodyLarge,
        )
    }
    Panel {
        Text("Bharosa karein?", style = MaterialTheme.typography.titleLarge)
        val (words, color, back) = when {
            study.odd != null -> table.rows[study.odd].let { Triple("Pehle Row ${study.odd + 1} jaancho: ${plainNumber(it.x)}, ${plainNumber(it.y)}. Yeh baaki sab se bahut alag hai. Likhne mein galti hui, ya us baar kuch khaas tha? Ek galat row poori line hila deti hai.", Ink.accent, Ink.accentSoft) }
            study.repeated -> Triple("Kai rows bilkul ek jaisi hain. Data do baar toh paste nahi ho gaya? Copy wali rows se model jhootha achha dikhta hai.", Ink.accent, Ink.accentSoft)
            study.curved -> Triple("Is line par nahi. Mod wale data ke liye tedhi line chahiye: Supervised Learning mein 'Polynomial regression' dekho.", Ink.miss, Ink.missSoft)
            study.verdict == Study.Verdict.GOOD -> Triple("Haan, kaam ka hai. ${table.xName} pata ho toh ${table.yName} ka andaza kaafi behtar hota hai.", Ink.good, Ink.goodSoft)
            study.verdict == Study.Verdict.SOME -> Triple("Thoda-bahut. ${table.xName} se kuch pata chalta hai, par sirf isse poora andaza nahi lagta.", Ink.brandDeep, Ink.brandSoft)
            study.few -> Triple("Abhi itne data se pata nahi chala. Aur rows jodo, phir dekho.", Ink.brandDeep, Ink.brandSoft)
            else -> Triple("Nahi. Is data mein ${table.xName} dekhkar ${table.yName} ka pata nahi chalta. Yeh bhi ek kaam ka jawab hai: koi aur cheez aazmao.", Ink.miss, Ink.missSoft)
        }
        Text(words, Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(back).padding(12.dp), color = color, style = MaterialTheme.typography.bodyLarge)
        FigureView(Figure.Bars(listOf("Model", "Sirf ausat bolna"), listOf(study.miss, study.guess), 0), "Ausat galti: model ${shortNumber(study.miss)}, sirf ausat bolne par ${shortNumber(study.guess)}")
        Text("Ausat galti: jitni chhoti, utna achha. Har row ko baari-baari chhupakar model se poocha gaya, taaki ratta na chale.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
        if (study.few) Text("Abhi sirf ${table.rows.size} rows hain. ${Study.FEW_ROWS} ya zyada alag rows hongi toh is jawab par zyada bharosa kar sakte ho.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
    }
    Panel {
        Text("Andaza lagwao", style = MaterialTheme.typography.titleLarge)
        NumberField(ask, table.xName, "ask", ImeAction.Done, Modifier, {}) { ask = it }
        if (answer != null) {
            Text("${table.yName}: lagbhag ${shortNumber(answer.y)}", Modifier.testTag("answer"), color = teal, style = MaterialTheme.typography.headlineSmall)
            Text("Ausatan ${shortNumber(study.miss)} ki galti hoti hai, kabhi do guni ya usse zyada bhi.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
            if (answer.far) Text("Dhyan do: tumhara data ${plainNumber(study.low)} se ${plainNumber(study.high)} tak hi hai. Uske bahar ka andaza bahut galat ho sakta hai.", color = Ink.miss, style = MaterialTheme.typography.bodyLarge)
            if (answer.impossible) Text("Jawab 0 se neeche aaya, par tumhare data mein aisa kabhi nahi hua. Seedhi line yahan kaam nahi karti.", color = Ink.miss, style = MaterialTheme.typography.bodyLarge)
            if (study.verdict == Study.Verdict.NONE || study.curved || study.odd != null || study.repeated) Text("Upar dekho: abhi is model par bharosa mat karo.", color = Ink.miss, style = MaterialTheme.typography.bodyLarge)
        } else if (ask.isNotBlank()) Text("Sirf number likho.", color = Ink.miss, style = MaterialTheme.typography.bodyMedium)
        Text("Yaad rakho: do cheezein saath badalti hain, iska matlab yeh nahi ki ek doosri ki wajah hai.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun PythonTab(table: OwnTable) {
    val context = LocalContext.current
    val code = remember(table) { pythonFor(table) }
    var copied by remember(code) { mutableStateOf(false) }
    Panel {
        Text("Yahi model Python mein", style = MaterialTheme.typography.titleLarge)
        Text("Tumhare numbers ke saath poora code. Copy karke Google Colab ya computer par chalao: jawab wahi aayega.", style = MaterialTheme.typography.bodyLarge)
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Ink.code).horizontalScroll(rememberScrollState()).padding(12.dp)) { CodeText(code) }
        MainButton(if (copied) "Copy ho gaya" else "Code copy karo", color = teal) {
            context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Python", code))
            copied = true
        }
    }
}
