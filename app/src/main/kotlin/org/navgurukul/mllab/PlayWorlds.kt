package org.navgurukul.mllab

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

// The pictures of the reinforcement learning lessons.

private fun Double.tile() = String.format(java.util.Locale.US, "%.1f", this).let { if (it == "-0.0") "0.0" else it }

/** The world as tiles. Green is good, red is bad, and every number and arrow is also written. */
@Composable
fun GridView(f: Figure.Grid, modifier: Modifier) {
    val columns = f.map.first().length
    // Numbers belong to their tile, not to the phone's text size.
    val scale = LocalDensity.current.fontScale
    val number = (if (columns > 5) 11 else 14) / scale
    val words = f.map.indices.joinToString(". ") { r ->
        "Line ${r + 1}: " + f.map[r].indices.joinToString(", ") { c ->
            when (f.map[r][c]) { '#' -> "deewar"; 'G' -> "khazana"; 'X' -> "gaddha"; else ->
                listOfNotNull(if (f.map[r][c] == 'S') "shuruaat" else null, if (f.robot == r to c) "robot" else null, f.values.getOrNull(r)?.getOrNull(c)?.tile(), when (f.arrows.getOrNull(r)?.getOrNull(c)) { '^' -> "upar"; 'v' -> "neeche"; '<' -> "baayein"; '>' -> "daayein"; else -> null }, if (r to c in f.path) "raasta" else null).joinToString(" ").ifEmpty { "khaali" }
            }
        }
    }
    Column(modifier.widthIn(max = 420.dp).clearAndSetSemantics { contentDescription = "Naksha. $words" }, Arrangement.spacedBy(4.dp)) {
        f.map.forEachIndexed { r, line ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                line.forEachIndexed { c, kind ->
                    val value = f.values.getOrNull(r)?.getOrNull(c)
                    val arrow = f.arrows.getOrNull(r)?.getOrNull(c)?.let { Maze.ARROWS.indexOf(it) } ?: -1
                    val back = when {
                        kind == '#' -> Ink.text
                        kind == 'G' -> Ink.good
                        kind == 'X' -> Ink.miss
                        value != null && value > 0 -> Ink.good.copy(alpha = (0.10 + value / 10 * 0.45).toFloat().coerceAtMost(0.6f))
                        value != null && value < 0 -> Ink.miss.copy(alpha = (0.08 - value / 10 * 0.35).toFloat().coerceAtMost(0.45f))
                        else -> Ink.brandSoft
                    }
                    Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(10.dp)).background(Ink.card).background(back).then(if (kind == 'S') Modifier.border(2.dp, Ink.brand, RoundedCornerShape(10.dp)) else Modifier), Alignment.Center) {
                        val icon = if (columns > 5) 20.dp else 28.dp
                        when {
                            kind == 'G' -> Icon(PICTURES.getValue("trophy"), null, Modifier.size(icon), tint = Color.White)
                            kind == 'X' -> Icon(PICTURES.getValue("warning"), null, Modifier.size(icon), tint = Color.White)
                            kind == '#' -> {}
                            f.robot == r to c -> Icon(PICTURES.getValue("robot"), null, Modifier.size(icon), tint = Ink.brandDeep)
                            else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                if (arrow >= 0) Icon(Icons.Rounded.ArrowUpward, null, Modifier.size(if (value != null || columns > 5) 18.dp else 28.dp).rotate(floatArrayOf(0f, 180f, 270f, 90f)[arrow]), tint = Ink.brandDeep)
                                if (value != null) Text(value.tile(), style = MaterialTheme.typography.labelLarge.copy(fontSize = number.sp, lineHeight = (number * 1.15f).sp))
                                if (arrow < 0 && value == null && r to c in f.path) Box(Modifier.size(12.dp).clip(CircleShape).background(Ink.accent))
                            }
                        }
                        // A dot in the corner where the way passes a tile that also has a number or arrow.
                        if (r to c in f.path && kind in ".S" && (arrow >= 0 || value != null)) Box(Modifier.fillMaxSize().padding(4.dp), Alignment.TopEnd) { Box(Modifier.size(9.dp).clip(CircleShape).background(Ink.accent)) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GridPlayView(f: Figure.GridPlay) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
    val maze = remember(f) { Maze(f.map) }
    // Everything follows from this count, so a turn of the phone keeps it.
    var count by rememberSaveable { mutableIntStateOf(0) }
    fun <T> tiles(value: (Pair<Int, Int>) -> T?) = f.map.indices.map { r -> f.map[r].indices.map { c -> if (r to c in maze.cells) value(r to c) else null } }
    if (f.mode == "value") {
        val v = remember(f, count) { maze.values(count) }
        val old = remember(f, count) { maze.values(maxOf(0, count - 1)) }
        val done = count > 0 && v.all { (cell, x) -> kotlin.math.abs(x - old.getValue(cell)) < 0.05 }
        // An arrow only once news of the treasure has reached the tile.
        val arrows = tiles { cell -> if (v.getValue(cell) > 0) Maze.ARROWS[(0..3).maxByOrNull { maze.worth(v, cell, it) }!!] else null }
        GridView(Figure.Grid(f.map, tiles(v::get), arrows.map { row -> row.joinToString("") { (it ?: ' ').toString() } }, emptyList(), null), Modifier.fillMaxWidth())
        Text(
            when { count == 0 -> "Abhi sab jagah 0: kuch nahi pata."; done -> "Ab mol nahi badalte. Har jagah ka raasta pata hai!"; else -> "$count baar phailaya. Khabar khazane se ${minOf(count, 5)} kadam door tak pahunchi." },
            style = MaterialTheme.typography.titleMedium,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ count++ }, enabled = !done) { Text("Ek baar phailao") }
            TextButton({ count = 0 }) { Text("Shuru se") }
        }
    } else {
        val known = remember(f, count) { maze.learn(count) }
        val values = tiles { cell -> known.q.getValue(cell).max().takeIf { count > 0 } }
        val arrows = tiles { cell -> known.q.getValue(cell).let { q -> if (q.max() > 0) Maze.ARROWS[Maze.best(q)] else null } }
        GridView(Figure.Grid(f.map, values, arrows.map { row -> row.joinToString("") { (it ?: ' ').toString() } }, known.last, if (count == 0) maze.start else null), Modifier.fillMaxWidth())
        Text(
            if (count == 0) "Robot ko kuch nahi pata. Khelne do!" else "$count khel ho gaye. Aakhri khel: ${known.last.size - 1} kadam, ${if (known.won) "khazana mila" else "khazana nahi mila"}.",
            style = MaterialTheme.typography.titleMedium,
        )
        Text("Narangi dot aakhri khel ka raasta hai. Teer tab aata hai jab robot ko wahan se khazane ki khabar ho.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (n in listOf(1, 10, 100)) Button({ count = (count + n).coerceAtMost(MOST_GAMES) }, enabled = count < MOST_GAMES) { Text("$n khel") }
            TextButton({ count = 0 }) { Text("Shuru se") }
        }
    }
}

private const val MOST_GAMES = 1000

/** Did each play win? Every machine has its own run of luck, so the same plays always give the same wins. */
fun banditWins(plays: String, chances: List<Double>): List<Boolean> {
    val luck = chances.indices.map { Random(it + 17) }
    return plays.map { luck[it - 'A'].nextDouble() < chances[it - 'A'] }
}

/** The learner is the agent: which machine to play next? */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BanditPlay(f: Figure.Bandit) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
    // One letter per play, so it can be saved.
    var plays by rememberSaveable { mutableStateOf("") }
    var open by rememberSaveable { mutableStateOf(false) }
    val wins = remember(f, plays) { banditWins(plays, f.chances) }
    f.chances.forEachIndexed { i, chance ->
        val name = 'A' + i
        val count = plays.count { it == name }
        val won = plays.indices.count { plays[it] == name && wins[it] }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ink.brandSoft).padding(10.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Button({ plays += name }, enabled = plays.length < MOST_PLAYS) { Text("$name khelo") }
            Column(Modifier.weight(1f)) {
                Text(if (count == 0) "abhi nahi khela" else "$count baar, $won jeet", style = MaterialTheme.typography.titleMedium)
                if (count > 0) Text("average ${short(won.toDouble() / count)}", style = MaterialTheme.typography.bodyMedium)
                if (open) Text("asli chance ${short(chance)}", color = Ink.good, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
    val total = wins.count { it }
    Text(
        when {
            plays.isEmpty() -> "Kaun si machine sabse zyada jitati hai? Khel kar pata karo."
            plays.last().let { wins.last() } -> "Jeet! Kul $total jeet, ${plays.length} khel."
            else -> "Is baar kuch nahi. Kul $total jeet, ${plays.length} khel."
        },
        style = MaterialTheme.typography.titleMedium,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton({ open = !open }, Modifier.heightIn(min = 48.dp), enabled = plays.length >= 10) { Text(if (open) "Raaz chhupao" else "Raaz kholo") }
        TextButton({ plays = ""; open = false }) { Text("Shuru se") }
    }
    if (plays.length < 10) Text("Raaz 10 khel ke baad khulega.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
}

private const val MOST_PLAYS = 200

@Composable
fun DiscountPlay(f: Figure.Discount) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
    var tenths by rememberSaveable { mutableIntStateOf(9) }
    val gamma = tenths / 10.0
    val worth = List(8) { f.prize * Math.pow(gamma, it.toDouble()) }
    val words = "5 kadam door ka ${short(f.prize)} aaj ${short(worth[5])} ke barabar"
    BarsView(Figure.Bars(List(8) { if (it == 0) "abhi" else "$it" }, worth, -1), Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = "Graph. $words" })
    Text(words, style = MaterialTheme.typography.titleMedium)
    Text(when { gamma < 0.45 -> "Bahut besabra: bas abhi ka inaam dikhta hai."; gamma < 0.95 -> "Thoda sabr: door ka inaam bhi kuch maayne rakhta hai."; else -> "Poora sabr: kal aur aaj barabar." }, color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
    Knob("gamma = ${short(gamma)}", "gamma", tenths, 1..10) { tenths = it }
}
