package org.navgurukul.mllab

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

/** The long explanation of a lesson, for the Detail step: everything in words, and films of how it works. From assets/details/ and assets/films/. */
data class Detail(val parts: List<Part>) {
    data class Part(val title: String, val blocks: List<Block>)

    sealed interface Block {
        /** Plain words. Code in them is between backticks. */
        data class Words(val text: String) : Block
        /** A formula, and what each sign in it means. */
        data class Formula(val text: String, val where: List<Pair<String, String>>) : Block
        /** Something worked out with numbers, or from everyday life. */
        data class Example(val text: String) : Block
        data class Steps(val lines: List<String>) : Block
        data class Points(val lines: List<String>) : Block
        data class Code(val text: String) : Block
        data class Table(val headers: List<String>, val rows: List<List<String>>) : Block
        /** A mistake many make, and what is right. */
        data class Mistake(val text: String) : Block
        /** Asked in interviews: question and answer. */
        data class Asked(val question: String, val answer: String) : Block
        /** A moving picture of how it works. */
        data class Moving(val film: Film) : Block
    }

    companion object {
        /** [films]: the films this explanation names. */
        fun parse(json: String, films: Map<String, Film> = emptyMap()): Detail {
            val parts = JSONObject(json).getJSONArray("parts")
            return Detail(List(parts.length()) { i ->
                val p = parts.getJSONObject(i)
                val blocks = p.getJSONArray("blocks")
                Part(p.getString("title"), List(blocks.length()) { block(blocks.get(it), films) })
            })
        }

        private fun block(o: Any, films: Map<String, Film>): Block {
            if (o is String) return Block.Words(o)
            o as JSONObject
            return when (val kind = o.keys().asSequence().first { it != "where" }) {
                "formula" -> Block.Formula(o.getString(kind), o.optJSONArray("where")?.let { a -> List(a.length()) { a.getJSONArray(it).let { p -> p.getString(0) to p.getString(1) } } }.orEmpty())
                "example" -> Block.Example(o.getString(kind))
                "steps" -> Block.Steps(o.getJSONArray(kind).strings())
                "points" -> Block.Points(o.getJSONArray(kind).strings())
                "code" -> Block.Code(o.getString(kind))
                "table" -> o.getJSONObject(kind).let { t -> Block.Table(t.getJSONArray("headers").strings(), t.getJSONArray("rows").let { a -> List(a.length()) { a.getJSONArray(it).strings() } }) }
                "mistake" -> Block.Mistake(o.getString(kind))
                "asked" -> o.getJSONArray(kind).let { Block.Asked(it.getString(0), it.getString(1)) }
                "film" -> Block.Moving(films.getValue(o.getString(kind)))
                else -> throw IllegalArgumentException("no such block: $kind")
            }
        }

        private fun JSONArray.strings() = List(length()) { getString(it) }
    }
}

/** One part of the long explanation. */
@Composable
fun DetailPart(part: Detail.Part, number: Int) = Panel {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(Ink.brand), Alignment.Center) { Text("$number", color = Color.White, style = MaterialTheme.typography.labelLarge) }
        Text(part.title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
    }
    part.blocks.forEach { BlockView(it) }
}

@Composable
private fun BlockView(block: Detail.Block) {
    val body = MaterialTheme.typography.bodyLarge
    when (block) {
        is Detail.Block.Words -> Text(withCode(block.text), style = body)
        is Detail.Block.Formula -> Tinted(Ink.brandSoft) {
            // It wraps: what runs off the edge, nobody looks for.
            Text(block.text, color = Ink.brandDeep, style = body.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold))
            block.where.forEach { (sign, meaning) -> Text(withCode("`$sign` : $meaning"), style = MaterialTheme.typography.bodyMedium) }
        }
        is Detail.Block.Example -> Tinted(Ink.goodSoft) { Label("Example", Ink.good); Text(withCode(block.text), style = body) }
        is Detail.Block.Steps -> block.lines.forEachIndexed { i, line ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${i + 1}.", color = Ink.brand, style = MaterialTheme.typography.titleMedium)
                Text(withCode(line), Modifier.weight(1f), style = body)
            }
        }
        is Detail.Block.Points -> block.lines.forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.padding(top = 9.dp).size(7.dp).clip(CircleShape).background(Ink.accent))
                Text(withCode(line), Modifier.weight(1f), style = body)
            }
        }
        is Detail.Block.Code -> Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Ink.code).horizontalScroll(rememberScrollState()).padding(12.dp)) { CodeText(block.text) }
        is Detail.Block.Table -> FigureView(Figure.Table(block.headers, block.rows, -1), "")
        is Detail.Block.Moving -> FilmView(block.film)
        is Detail.Block.Mistake -> Tinted(Ink.missSoft) { Label("Aam galti", Ink.miss); Text(withCode(block.text), style = body) }
        is Detail.Block.Asked -> Tinted(Ink.violetSoft) {
            Label("Interview mein", Ink.violet)
            Text(block.question, style = MaterialTheme.typography.titleMedium)
            Text(withCode(block.answer), style = body)
        }
    }
}

@Composable
private fun Tinted(color: Color, content: @Composable () -> Unit) =
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(color).padding(14.dp), Arrangement.spacedBy(6.dp)) { content() }
