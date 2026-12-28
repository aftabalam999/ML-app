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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

private val teal = Color(0xFF0F7F86)

@Composable
private fun Page(title: String, vm: LessonViewModel, content: @Composable () -> Unit) = Column(Modifier.fillMaxSize().background(Ink.page).statusBarsPadding()) {
    TopBar(title, { vm.back() })
    Column(Modifier.fillMaxWidth().weight(1f).imePadding().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(14.dp)) { content() }
}

@Composable
fun TablesScreen(vm: LessonViewModel) = Page("Apna data", vm) {
    Panel(color = teal, raised = false) {
        Text("Jo pata hai aur jo jaanna hai, dono likho. Model seekhkar andaza lagayega: koi number, ya haan-nahi. Sab isi phone mein rehta hai.", color = Color.White, style = MaterialTheme.typography.bodyLarge)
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
        (OwnTable.SAMPLES + WIDE_SAMPLES).forEach { TableRow(it, if (it.simple) "${it.xName} se ${it.yName}" else "${it.xNames.size} columns se ${if (it.yesNo) "haan ya nahi" else it.yName}", !vm.tables.full || vm.tables.copyOf(it) != null) { vm.openSample(it) } }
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
    var more by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var yesNo by rememberSaveable { mutableStateOf(false) }
    val known = listOf(x) + more
    val ready = (known + y).all { OwnTable.tidyName(it).isNotEmpty() }
    Page("Nayi table", vm) {
        Panel {
            Text("Tumhe pehle se kya pata hoga?", style = MaterialTheme.typography.titleMedium)
            NameField(x, "Jaise: Taapmaan, ghante, tareekh", "x-name") { x = it }
            more.forEachIndexed { i, one -> NameField(one, "Aur kya pata hoga?", "x-name-${i + 2}") { new -> more = more.toMutableList().also { it[i] = new } } }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                if (known.size < OwnTable.MOST_COLUMNS) TextButton({ more = more + "" }) { Text("Aur ek column jodo") }
                if (more.isNotEmpty()) TextButton({ more = more.dropLast(1) }) { Text("Aakhri hatao", color = Ink.miss) }
            }
            Text("Kiska andaza chahiye?", style = MaterialTheme.typography.titleMedium)
            NameField(y, "Jaise: Bikri, marks, kharcha", "y-name") { y = it }
            Text("Jawab kaisa hoga?", style = MaterialTheme.typography.titleMedium)
            Choices(listOf("Number", "Haan ya nahi"), if (yesNo) 1 else 0) { yesNo = it == 1 }
            Text(if (yesNo) "Jo pehle se pata hai woh number ho. Jawab har row mein haan ya nahi." else "Sab columns number hone chahiye.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
        }
        Panel {
            Text("Table ka naam", style = MaterialTheme.typography.titleMedium)
            NameField(name, "Jaise: Meri dukaan", "table-name") { name = it }
        }
        if (ready) Text("Model ${known.joinToString(" aur ", transform = OwnTable::tidyName)} dekhkar ${OwnTable.tidyName(y)} ka andaza lagayega.", style = MaterialTheme.typography.bodyLarge)
        MainButton("Table banao", ready, teal) { vm.createTable(name, x, y, more = more, yesNo = yesNo) }
    }
}

@Composable
private fun NameField(value: String, label: String, tag: String, onChange: (String) -> Unit) =
    OutlinedTextField(value, { onChange(it.take(OwnTable.LONGEST)) }, Modifier.fillMaxWidth().testTag(tag), label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Next))

/** A row of choices, one of them taken. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Choices(names: List<String>, chosen: Int, onPick: (Int) -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
    names.forEachIndexed { i, name ->
        Text(
            name, Modifier.clip(CircleShape).background(if (i == chosen) teal else Ink.brandSoft).selectable(i == chosen, role = Role.RadioButton) { onPick(i) }.padding(horizontal = 18.dp, vertical = 12.dp),
            color = if (i == chosen) Color.White else Ink.text, style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
fun TableScreen(vm: LessonViewModel, id: String) {
    // It was deleted here.
    val table = vm.tables.all[id] ?: return LaunchedEffect(Unit) { vm.back() }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    // Kept here, so that a look at the graph does not lose a half-typed row.
    val entry = rememberSaveable(saver = Typing.SAVER) { Typing(List(table.xNames.size) { "" }) }
    val study = remember(table.rows) { if (table.simple) Study.of(table) else null }
    val wide = remember(table.rows) { if (table.simple) null else WideStudy.of(table) }
    Column(Modifier.fillMaxSize().background(Ink.page).statusBarsPadding()) {
        TopBar(table.name, { vm.back() })
        PillTabs(listOf("Data", "Graph", "Model", "Python"), tab) { tab = it }
        if (tab == 0) DataTab(vm, table, entry) { tab = it }
        else key(tab) {
            Column(Modifier.fillMaxWidth().weight(1f).imePadding().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(14.dp)) {
                when {
                    tab == 1 && table.rows.size >= 2 && wide != null -> WideGraphTab(table) { tab = 2 }
                    wide != null -> WideTab(table, wide, tab) { tab = 0 }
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
private class Typing(xs: List<String>, y: String = "", place: Int = -1) {
    var xs by mutableStateOf(xs)
    /** For yes or no it holds "1", "0" or nothing. */
    var y by mutableStateOf(y)
    var place by mutableIntStateOf(place)
    fun clear() { xs = xs.map { "" }; y = ""; place = -1 }

    companion object {
        val SAVER = listSaver<Typing, Any>({ listOf(it.place, it.y) + it.xs }, { saved -> Typing(saved.drop(2).map { it as String }, saved[1] as String, saved[0] as Int) })
    }
}

@Composable
private fun DataTab(vm: LessonViewModel, table: OwnTable, entry: Typing, go: (Int) -> Unit) {
    val full = table.rows.size >= OwnTable.MOST_ROWS
    var wrong by rememberSaveable { mutableStateOf(false) }
    var pasting by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    val first = remember { FocusRequester() }
    val later = remember { List(table.xNames.size) { FocusRequester() } } // the second field and on, then the answer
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
        val a = entry.xs.mapNotNull(OwnTable::number)
        val b = OwnTable.number(entry.y)
        wrong = a.size < entry.xs.size || b == null
        if (wrong || b == null) return
        val row = Entry(a[0], b, a.drop(1))
        vm.tables.setRows(table.id, if (entry.place in table.rows.indices) table.rows.toMutableList().also { it[entry.place] = row } else table.rows + row)
        entry.clear()
        focus++
    }
    if (pasting) return PastePage(table, { pasting = false }) { rows -> vm.tables.setRows(table.id, table.rows + rows); pasting = false }
    LazyColumn(Modifier.fillMaxSize().testTag("rows").imePadding().navigationBarsPadding(), list, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item("entry") {
            Panel {
                Text(if (entry.place >= 0) "Row ${entry.place + 1} badlo" else "Row ${table.rows.size + 1} likho", style = MaterialTheme.typography.titleMedium)
                table.xNames.forEachIndexed { i, name ->
                    val last = table.yesNo && i == table.xNames.lastIndex
                    NumberField(entry.xs[i], name, if (i == 0) "x" else "x${i + 1}", if (last) ImeAction.Done else ImeAction.Next, Modifier.focusRequester(if (i == 0) first else later[i - 1]), { if (!last) later[i].requestFocus() }) { new ->
                        entry.xs = entry.xs.toMutableList().also { it[i] = new }
                        wrong = false
                    }
                }
                if (table.yesNo) {
                    Text(table.yName, style = MaterialTheme.typography.titleMedium)
                    Choices(listOf("Haan", "Nahi"), when (entry.y) { "1" -> 0; "0" -> 1; else -> -1 }) { entry.y = if (it == 0) "1" else "0"; wrong = false }
                } else NumberField(entry.y, table.yName, "y", ImeAction.Done, Modifier.focusRequester(later.last()), ::save) { entry.y = it; wrong = false }
                if (wrong) Text(if (table.simple) "Dono jagah sirf number likho, jaise 45, 12.5 ya 1,200." else "Har jagah sirf number likho, jaise 45, 12.5 ya 1,200.", color = Ink.miss, style = MaterialTheme.typography.bodyMedium)
                if (full && entry.place < 0) Text("${OwnTable.MOST_ROWS} rows ho gayi: is app ke liye itna kaafi hai.", color = Ink.miss, style = MaterialTheme.typography.bodyMedium)
                MainButton(if (entry.place >= 0) "Badal do" else "Row jodo", entry.xs.all { it.isNotBlank() } && entry.y.isNotBlank() && (entry.place >= 0 || !full), teal, ::save)
                if (entry.place >= 0) Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
                    TextButton({ vm.tables.setRows(table.id, table.rows.filterIndexed { i, _ -> i != entry.place }); entry.clear() }) { Text("Yeh row hatao", color = Ink.miss) }
                    TextButton({ entry.clear(); wrong = false }) { Text("Rehne do") }
                } else TextButton({ pasting = true }, Modifier.fillMaxWidth(), enabled = !full) { Text("Excel ya Sheets se paste karo") }
            }
        }
        if (table.rows.isNotEmpty()) {
            item("next") {
                val soon = table.rows.size < if (table.simple) Study.FEWEST_ROWS else WideStudy.needed(table.xNames.size)
                SideButton(if (soon) "Graph dekho" else "Model banao") { go(if (soon) 1 else 2) }
            }
            item("head") {
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), Arrangement.spacedBy(12.dp)) {
                    (table.xNames + table.yName).forEach { Text(it, Modifier.weight(1f), color = teal, style = if (table.simple) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge, maxLines = 3, overflow = TextOverflow.Ellipsis) }
                }
            }
            itemsIndexed(table.rows) { i, row ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (i == entry.place) Ink.brandSoft else Ink.card)
                        .clickable(onClickLabel = "Badlo", role = Role.Button) { entry.place = i; entry.xs = row.xs.map(::plainNumber); entry.y = plainNumber(row.y); wrong = false; focus++ }
                        .heightIn(min = 48.dp).padding(horizontal = 14.dp),
                    Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
                ) { cells(table, row).forEach { Text(it, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge) } }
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
    val found = remember(text) { if (table.simple) Pasted.read(text) else PastedWide.read(text, table.xNames.size, table.yesNo).let { Pasted(it.rows, null, it.skipped) } }
    val room = OwnTable.MOST_ROWS - table.rows.size
    BackHandler(onBack = onClose)
    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), Arrangement.spacedBy(14.dp)) {
        Panel {
            Text("Yahan paste karo", style = MaterialTheme.typography.titleLarge)
            Text(if (table.simple) "Do column copy karo: pehla ${table.xName}, doosra ${table.yName}." else "${table.xNames.size + 1} columns isi order mein copy karo: ${(table.xNames + table.yName).joinToString(", ")}.${if (table.yesNo) " Aakhri column mein haan ya nahi." else ""}", style = MaterialTheme.typography.bodyLarge)
            // Far more than 200 lines need; a whole workbook would freeze the field.
            OutlinedTextField(text, { text = it.take(20_000) }, Modifier.fillMaxWidth().heightIn(min = 96.dp, max = 150.dp).testTag("paste"))
            if (text.isNotBlank()) Text(
                "${minOf(found.rows.size, room)} rows mili." + (if (found.skipped > 0) " ${found.skipped} line mein ${if (table.simple) "do saaf number" else "poore columns"} nahi the, woh chhod di." else "") + (if (found.rows.size > room) " Baaki ke liye jagah nahi hai." else ""),
                color = if (found.rows.isEmpty()) Ink.miss else Ink.good, style = MaterialTheme.typography.bodyLarge,
            )
        }
        if (found.rows.isNotEmpty()) Panel {
            Text("Aise padha gaya. Sahi hai?", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { (table.xNames + table.yName).forEach { Text(it, Modifier.weight(1f), color = teal, style = if (table.simple) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge) } }
            found.rows.take(3).forEach { e -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { cells(table, e).forEach { Text(it, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge) } } }
            found.names?.let { (a, b) -> Text("Paste kiye columns ke naam: $a, $b.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium) }
        }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            TextButton(onClose) { Text("Rehne do") }
            Box(Modifier.weight(1f)) { MainButton("Jodo", found.rows.isNotEmpty(), teal) { onAdd(found.rows.take(room)) } }
        }
    }
}

/** A row as the learner reads it. */
private fun cells(table: OwnTable, row: Entry) = row.xs.map(::plainNumber) + if (table.yesNo) (if (row.y > 0.5) "Haan" else "Nahi") else plainNumber(row.y)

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
    val code = remember(table) { if (table.simple) pythonFor(table) else widePythonFor(table) }
    var copied by remember(code) { mutableStateOf(false) }
    Panel {
        Text("Yahi model Python mein", style = MaterialTheme.typography.titleLarge)
        Text("Tumhare numbers ke saath poora code. Copy karke Google Colab ya computer par chalao: jawab ${if (table.simple) "wahi" else "lagbhag wahi"} aayega.", style = MaterialTheme.typography.bodyLarge)
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Ink.code).horizontalScroll(rememberScrollState()).padding(12.dp)) { CodeText(code) }
        MainButton(if (copied) "Copy ho gaya" else "Code copy karo", color = teal) {
            context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Python", code))
            copied = true
        }
    }
}

/** One picture for each column known beforehand, as only two directions fit on a screen. */
@Composable
private fun WideGraphTab(table: OwnTable, onNext: () -> Unit) {
    var column by rememberSaveable { mutableIntStateOf(0) }
    val name = table.xNames[column.coerceIn(table.xNames.indices)]
    val x = table.rows.map { it.xs[column] }
    if (table.more.isNotEmpty()) Choices(table.xNames, column) { column = it }
    Panel {
        Text(if (table.yesNo) "Haan aur nahi alag dikhte hain?" else "Har dot ek row hai", style = MaterialTheme.typography.titleLarge)
        FigureView(
            Figure.Scatter(Points(x, table.rows.map { it.y }), if (table.yesNo) table.rows.map { if (it.y > 0.5) 1 else 0 } else emptyList(), "", null, name, if (table.yesNo) "0 nahi, 1 haan" else table.yName),
            "${table.rows.size} dots: neeche $name, upar ${table.yName}",
        )
        if (table.yesNo) {
            val (yes, no) = table.rows.partition { it.y > 0.5 }
            if (yes.isNotEmpty() && no.isNotEmpty()) Text("$name ka ausat: haan walon mein ${shortNumber(yes.map { it.xs[column] }.average())}, nahi walon mein ${shortNumber(no.map { it.xs[column] }.average())}.", style = MaterialTheme.typography.bodyLarge)
        }
        Text("Pehle khud socho: kya $name dekhkar ${table.yName} ka andaza lagega? Phir model se poochho.", style = MaterialTheme.typography.bodyLarge)
    }
    MainButton("Model banao", color = teal, onClick = onNext)
}

@Composable
private fun WideTab(table: OwnTable, study: WideStudy, tab: Int, toData: () -> Unit) {
    when (study) {
        is WideStudy.TooLittle, is WideStudy.OneSided -> Panel {
            Text("Thoda aur data chahiye", style = MaterialTheme.typography.titleLarge)
            Text(
                if (tab == 1) "Graph ke liye kam se kam 2 rows likho."
                else if (study is WideStudy.TooLittle) "${table.xNames.size} column${if (table.more.isEmpty()) "" else "s"} ke liye kam se kam ${WideStudy.needed(table.xNames.size)} rows chahiye. Abhi ${study.rows} aur likho, sab alag."
                else (study as WideStudy.OneSided).let { "Model ko dono tarah ke jawab dekhne hain. \"${if (it.yes) "Haan" else "Nahi"}\" wali ${it.more} rows aur likho." },
                style = MaterialTheme.typography.bodyLarge,
            )
            MainButton("Data likho", color = teal, onClick = toData)
        }
        WideStudy.AllSame -> Panel {
            Text("Har row mein ${table.yName} ek jaisa hai", style = MaterialTheme.typography.titleLarge)
            Text("Jo badalta hi nahi, uske liye model ki zaroorat nahi: jawab hamesha wahi rahega.", style = MaterialTheme.typography.bodyLarge)
        }
        is WideStudy.Learned -> if (tab == 3) PythonTab(table) else WideModelTab(table, study)
    }
}

@Composable
private fun WideModelTab(table: OwnTable, study: WideStudy.Learned) {
    val useful = study.verdict != Study.Verdict.NONE && !study.repeated
    Panel {
        Text("Bharosa karein?", style = MaterialTheme.typography.titleLarge)
        val (words, color, back) = when {
            study.repeated -> Triple("Kai rows bilkul ek jaisi hain. Data do baar toh paste nahi ho gaya? Copy wali rows se model jhootha achha dikhta hai.", Ink.accent, Ink.accentSoft)
            study.verdict == Study.Verdict.GOOD -> Triple("Haan, kaam ka hai. Sirf ${if (table.yesNo) "ek hi jawab" else "ausat"} bolne se kaafi behtar andaza lagta hai.", Ink.good, Ink.goodSoft)
            study.verdict == Study.Verdict.SOME -> Triple("Thoda-bahut. In columns se kuch pata chalta hai, par poora nahi.", Ink.brandDeep, Ink.brandSoft)
            study.few -> Triple("Abhi itne data se pata nahi chala. Aur rows jodo, phir dekho.", Ink.brandDeep, Ink.brandSoft)
            else -> Triple("Nahi. In columns se ${table.yName} ka pata nahi chalta. Yeh bhi ek kaam ka jawab hai: koi aur cheez aazmao.", Ink.miss, Ink.missSoft)
        }
        Text(words, Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(back).padding(12.dp), color = color, style = MaterialTheme.typography.bodyLarge)
        if (table.yesNo) FigureView(Figure.Bars(listOf("Model", "Hamesha ek jawab"), listOf(study.miss, study.guess), 0), "Galat jawab, ${table.rows.size} mein se: model ${plainNumber(study.miss)}, hamesha ek hi jawab bolne par ${plainNumber(study.guess)}")
        else FigureView(Figure.Bars(listOf("Model", "Sirf ausat bolna"), listOf(study.miss, study.guess), 0), "Ausat galti: model ${shortNumber(study.miss)}, sirf ausat bolne par ${shortNumber(study.guess)}")
        Text(
            (if (table.yesNo) "Galat jawab ${table.rows.size} mein se: model ${plainNumber(study.miss)}, hamesha ek hi jawab bolne par ${plainNumber(study.guess)}." else "Ausat galti: model ${shortNumber(study.miss)}, sirf ausat bolne par ${shortNumber(study.guess)}.") +
                " Har row ko baari-baari chhupakar poocha gaya, taaki ratta na chale.",
            color = Ink.soft, style = MaterialTheme.typography.bodyMedium,
        )
        if (study.few) Text("Abhi sirf ${table.rows.size} rows hain. Jitni zyada alag rows, utna pakka yeh jawab.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
    }
    if (useful) Panel {
        Text("Model kis par dhyan deta hai?", style = MaterialTheme.typography.titleLarge)
        table.xNames.forEachIndexed { i, name ->
            val w = study.model.weights[i]
            val part = (abs(w) / study.model.weights.maxOf(::abs).coerceAtLeast(1e-12)).toFloat()
            Text(
                if (i in study.still) "$name: har row mein ek jaisa, isse kuch nahi seekha" else if (part < 0.1f) "$name: bahut kam asar" else "$name zyada ho: ${if (table.yesNo) "haan ${if (w > 0) "zyada" else "kam"} sambhav" else "${table.yName} ${if (w > 0) "zyada" else "kam"}"}",
                style = MaterialTheme.typography.bodyLarge,
            )
            Progress(part, if (w >= 0) teal else Ink.accent)
        }
        Text("Lambi patti: model us column ko zyada sunta hai. Iska matlab yeh nahi ki wahi asli wajah hai.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
    }
    Panel {
        var asks by rememberSaveable { mutableStateOf(table.xNames.map { "" }) }
        Text("Andaza lagwao", style = MaterialTheme.typography.titleLarge)
        table.xNames.forEachIndexed { i, name -> NumberField(asks[i], name, if (i == 0) "ask" else "ask${i + 1}", if (i == table.xNames.lastIndex) ImeAction.Done else ImeAction.Next, Modifier, {}) { new -> asks = asks.toMutableList().also { it[i] = new } } }
        val x = asks.mapNotNull(OwnTable::number)
        if (x.size == asks.size) {
            val answer = study.model.at(x)
            if (table.yesNo) {
                // Never "0%" or "100%": so few rows cannot make anyone that sure.
                val percent = (answer * 100).roundToInt().coerceIn(1, 99)
                Text("${table.yName}: ${if (answer > 0.5) "shayad haan" else "shayad nahi"}", Modifier.testTag("answer"), color = teal, style = MaterialTheme.typography.headlineSmall)
                Text("Haan ki sambhavna lagbhag $percent%.${if (percent in 35..65) " Yani model ko khud pakka nahi pata." else ""}", style = MaterialTheme.typography.bodyLarge)
            } else {
                Text("${table.yName}: lagbhag ${shortNumber(answer)}", Modifier.testTag("answer"), color = teal, style = MaterialTheme.typography.headlineSmall)
                Text("Ausatan ${shortNumber(study.miss)} ki galti hoti hai, kabhi do guni ya usse zyada bhi.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
            }
            study.outside(x).forEach { i -> study.range(i).let { (low, high) -> Text("Dhyan do: ${table.xNames[i]} tumhare data mein ${plainNumber(low)} se ${plainNumber(high)} tak hi hai. Uske bahar ka andaza bahut galat ho sakta hai.", color = Ink.miss, style = MaterialTheme.typography.bodyLarge) } }
            if (study.impossible(answer)) Text("Jawab 0 se neeche aaya, par tumhare data mein aisa kabhi nahi hua. Yeh model yahan kaam nahi karta.", color = Ink.miss, style = MaterialTheme.typography.bodyLarge)
            if (!useful) Text("Upar dekho: abhi is model par bharosa mat karo.", color = Ink.miss, style = MaterialTheme.typography.bodyLarge)
        } else if (asks.any { it.isNotBlank() && OwnTable.number(it) == null }) Text("Sirf number likho.", color = Ink.miss, style = MaterialTheme.typography.bodyMedium)
        if (table.yesNo) Text("Yeh app sirf seekhne ke liye hai. Kisi insaan ke baare mein bada faisla, jaise udhaar ya naukri, itne chhote model par mat chhodo.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
    }
}
