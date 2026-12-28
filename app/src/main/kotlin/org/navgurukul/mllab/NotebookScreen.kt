package org.navgurukul.mllab

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** [above] stays in sight however far the page is scrolled. */
@Composable
private fun Page(title: String, vm: LessonViewModel, trailing: @Composable () -> Unit = {}, above: @Composable () -> Unit = {}, content: @Composable () -> Unit) = Column(Modifier.fillMaxSize().background(Ink.page).statusBarsPadding()) {
    TopBar(title, { vm.back() }, trailing)
    above()
    Column(Modifier.fillMaxWidth().weight(1f).imePadding().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(14.dp)) { content() }
}

@Composable
fun NotebooksScreen(vm: LessonViewModel) = Page("Khaali notebook", vm) {
    Panel(color = Ink.good, raised = false) {
        Text("Jo mann kare woh Python likho aur chalao. Yahan koi sawaal nahi, koi number nahi. Sab isi phone mein rehta hai.", color = Color.White, style = MaterialTheme.typography.bodyLarge)
    }
    if (vm.notebooks.full) Text("${Notebook.MOST_NOTEBOOKS} notebooks ho gayi. Nayi ke liye koi purani hatao.", color = Ink.miss, style = MaterialTheme.typography.bodyLarge)
    MainButton("Nayi notebook banao", !vm.notebooks.full, Ink.good, vm::newNotebook)
    if (vm.notebooks.all.isNotEmpty()) Panel(padding = 14.dp) {
        Label("Meri notebooks", Ink.good)
        vm.notebooks.list.forEach { note ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button) { vm.openNotebook(note.id) }.heightIn(min = 56.dp).padding(8.dp),
                Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(note.name, style = MaterialTheme.typography.titleMedium)
                    // Its first line says more about it than "Notebook 3".
                    val first = note.cells.firstNotNullOfOrNull { c -> c.code.lineSequence().firstOrNull { it.isNotBlank() } }
                    Text(first?.trim() ?: "Abhi khaali hai", color = Ink.soft, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Chevron()
            }
        }
    }
}

@Composable
fun NotebookScreen(vm: LessonViewModel, id: String) {
    val note = vm.notebooks.all[id] ?: return
    var naming by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    Page(note.name, vm, { if (naming == null) TextButton({ naming = note.name }) { Text("Naam badlo") } }, {
        naming?.let { name ->
            Column(Modifier.padding(horizontal = 16.dp)) {
                Panel {
                    OutlinedTextField(name, { naming = it.take(Notebook.LONGEST_NAME) }, Modifier.fillMaxWidth().testTag("notebook-name"), singleLine = true,
                        label = { Text("Notebook ka naam") }, keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button({ vm.notebooks.rename(id, name); naming = null }, enabled = name.isNotBlank()) { Text("Theek hai") }
                        TextButton({ naming = null }) { Text("Rehne do") }
                    }
                }
            }
        }
    }) {
        Download(vm)
        if (note.blank) Text("numpy, pandas, scipy aur scikit-learn yahan chalte hain. Internet aur phone ki files nahi.", color = Ink.soft, style = MaterialTheme.typography.bodyLarge)
        val cells = vm.lesson.cells
        cells.forEach { cell -> key(cell.id) { CodeCell(vm, cell, if (cells.size > 1) ({ vm.removeNotebookCell(cell) }) else null) } }
        if (cells.size < Notebook.MOST_CELLS) SideButton("Naya cell jodo", onClick = vm::addNotebookCell)
        else Text("${Notebook.MOST_CELLS} cells ho gaye. Aage ke liye nayi notebook banao.", color = Ink.soft, style = MaterialTheme.typography.bodyLarge)
        TextButton({ deleting = true }, Modifier.fillMaxWidth()) { Text("Poori notebook hatao", color = Ink.miss) }
    }
    DownloadAsk(vm)
    if (deleting) AlertDialog(
        onDismissRequest = { deleting = false },
        title = { Text("Notebook hata dein?") },
        text = { Text("\"${note.name}\" aur uska saara code hamesha ke liye hat jaayega.") },
        confirmButton = { Button({ deleting = false; vm.deleteNotebook(id) }) { Text("Hata do") } },
        dismissButton = { TextButton({ deleting = false }) { Text("Rehne do") } },
    )
}
