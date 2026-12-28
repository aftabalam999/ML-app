package org.navgurukul.mllab

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private const val PRIVACY = "https://github.com/aftabalam999/ML-app/blob/main/PRIVACY.md"

/** What happens to the learner's data, and whose work is inside: both must be in the app itself, not only on Play. */
@Composable
fun About() {
    val context = LocalContext.current
    var shown by remember { mutableStateOf(false) }
    TextButton({ shown = true }) { Text("Privacy aur licences") }
    if (shown) AlertDialog(
        onDismissRequest = { shown = false },
        title = { Text("Privacy aur licences") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
                Text("Tumhara code, jawab, drawings, tables, notebooks aur progress isi phone mein rehte hain. ML Lab inhe kahin nahi bhejta.", style = MaterialTheme.typography.bodyLarge)
                TextButton({ runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY))) } }) { Text("Poori privacy policy") }
                Text(remember { licences(context) }, style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = { Button({ shown = false }) { Text("Theek hai") } },
    )
}

private fun licences(context: Context) = context.assets.open("licences.txt").bufferedReader().use { it.readText() }
