package org.navgurukul.mllab

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val mono = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 14.sp, lineHeight = 21.sp, color = Ink.text)
private val editor = mono.copy(color = Ink.codeText)
private val KEYS = listOf("    " to "Tab", "(" to "(", ")" to ")", "=" to "=", ":" to ":", "[" to "[", "]" to "]", "\"" to "\"", "." to ".", "," to ",", "_" to "_", "#" to "#")

private val coloured = VisualTransformation { text ->
    TransformedText(AnnotatedString(text.text, highlight(text.text).map { (range, token) ->
        val color = when (token) {
            Token.KEYWORD -> Ink.codeKeyword
            Token.TEXT -> Ink.codeString
            Token.COMMENT -> Ink.codeComment
            Token.NUMBER -> Ink.codeNumber
        }
        AnnotatedString.Range(SpanStyle(color = color), range.first, range.last + 1)
    }), OffsetMapping.Identity)
}

/** Code to read, not to edit. */
@Composable
fun CodeText(code: String) = Text(coloured.filter(AnnotatedString(code)).text, style = editor)

/** One notebook cell: editable code, Run / Stop, and its output. In the learner's own notebook a cell has no code to go back to; [onRemove], if given, takes it away. */
@Composable
fun CodeCell(vm: LessonViewModel, cell: Cell, onRemove: (() -> Unit)? = null) {
    val own = vm.lesson.id == Notebook.LESSON_ID
    var value by remember(vm.lesson.id, cell.id) { mutableStateOf(TextFieldValue(vm.code(cell))) }
    var focused by remember { mutableStateOf(false) }
    var tooLong by remember { mutableStateOf(false) }
    val change = change@{ new: TextFieldValue ->
        // Refused as a whole: code that is cut somewhere would only look saved.
        tooLong = own && new.text.length > Notebook.LONGEST_CODE && new.text.length > value.text.length
        if (tooLong) return@change
        val edit = if (new.text == value.text) null else tidyTyping(value.text, new.text, new.selection.end)
        value = if (edit == null || edit == Edit(new.text, new.selection.end)) new else TextFieldValue(edit.text, TextRange(edit.cursor))
        if (edit != null) vm.saveCode(cell, value.text)
    }
    var askReset by remember { mutableStateOf(false) }
    val reset: () -> Unit = {
        askReset = false
        if (own) onRemove?.invoke()
        else { vm.resetCode(cell); value = TextFieldValue(cell.code) }
    }
    val running = vm.runningCell == cell.id
    val result = vm.results[cell.id]

    if (askReset) AlertDialog(
        onDismissRequest = { askReset = false },
        title = { Text(if (own) "${cell.title} hata dein?" else "Apna code hata dein?") },
        text = { Text(if (own) "Is cell ka code hamesha ke liye hat jaayega." else "Tumhara likha code hat jaayega aur shuru wala code wapas aayega.") },
        confirmButton = { Button(reset) { Text("Hata do") } },
        dismissButton = { TextButton({ askReset = false }) { Text("Rehne do") } },
    )
    Panel {
        Text(cell.title, style = MaterialTheme.typography.titleLarge)
        if (cell.text.isNotEmpty()) Text(cell.text, style = MaterialTheme.typography.bodyLarge)
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Ink.code).horizontalScroll(rememberScrollState()).padding(12.dp)) {
            BasicTextField(
                value, change,
                Modifier.widthIn(min = 320.dp).testTag("code-${cell.id}").onFocusChanged { focused = it.isFocused }
                    .semantics { contentDescription = "Code: ${cell.title}" },
                textStyle = editor,
                keyboardOptions = KeyboardOptions(KeyboardCapitalization.None, autoCorrectEnabled = false, keyboardType = KeyboardType.Ascii),
                cursorBrush = SolidColor(Ink.codeNumber),
                visualTransformation = coloured,
                decorationBox = { field -> Box { if (own && value.text.isEmpty()) Text("Yahan Python likho", style = editor.copy(color = Ink.codeComment)); field() } },
            )
        }
        if (tooLong) Text("Ek cell mein itna code nahi aata. Isko do cells mein baanto.", color = Ink.miss, style = MaterialTheme.typography.bodyMedium)
        if (focused) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            KEYS.forEach { (insert, label) ->
                Box(
                    Modifier.clip(RoundedCornerShape(8.dp)).background(Ink.brandSoft).clickable {
                        val at = value.selection.min
                        change(TextFieldValue(value.text.replaceRange(at, value.selection.max, insert), TextRange(at + insert.length)))
                    }.heightIn(min = 44.dp).widthIn(min = 44.dp).padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(label, style = mono) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (running) {
                Button(vm::stop, colors = ButtonDefaults.buttonColors(containerColor = Ink.miss)) { Text("Stop") }
            } else {
                Button({ vm.run(cell) }, enabled = vm.runningCell == null && vm.labState !is LabState.Downloading) { Text("Run") }
            }
            if (!own) TextButton({ if (value.text == cell.code) reset() else askReset = true }, enabled = !running) { Text("Reset") }
            else if (onRemove != null) TextButton({ if (value.text.isBlank()) reset() else askReset = true }, enabled = vm.runningCell == null) { Text("Hatao") }
            val lab = vm.labState
            val note = when {
                // Run is off meanwhile, and the progress bar may be scrolled away.
                lab is LabState.Downloading -> "Python download ho raha hai: ${mb(lab.bytes)} / ${mb(vm.lab.totalBytes)} MB"
                lab is LabState.NotDownloaded && vm.problem != null -> "Python download nahi hua. Run dabakar dobara try karo."
                running && vm.labState != LabState.Ready -> "Python shuru ho raha hai..."
                running && vm.loadingPackage -> "Library khul rahi hai..."
                running -> "Chal raha hai..."
                result?.ms != null -> if (result.ms < 1000) "${result.ms} ms" else "${(result.ms / 1000.0).oneDecimal()} s"
                else -> null
            }
            if (note != null) Text(note, color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
        }
        if (result != null && (result.output.isNotEmpty() || result.error != null)) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Ink.page).padding(12.dp), Arrangement.spacedBy(6.dp)) {
                Label("Output")
                if (result.output.isNotEmpty()) Text(result.output.trimEnd(), Modifier.horizontalScroll(rememberScrollState()), style = mono)
                result.error?.let { Text(it, style = mono, color = Ink.miss) }
                result.help?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
            }
        }
    }
}
