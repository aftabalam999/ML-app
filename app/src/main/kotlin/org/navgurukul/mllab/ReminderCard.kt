package org.navgurukul.mllab

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

private val TIMES = listOf("Subah" to 8 * 60, "Shaam" to 18 * 60, "Raat" to 21 * 60)

private fun isOffered(vm: LessonViewModel) = vm.started && vm.reminderOffer

/** Under the streak, once the learner has begun, until they choose a time or say no. */
@Composable
fun ReminderOffer(vm: LessonViewModel) {
    if (!isOffered(vm)) return
    val time = vm.reminder.time
    Panel {
        Label("Roz ka reminder", Ink.accent)
        Text(if (time == null) "Roz yaad dila doon?" else "Roz ${Reminder.clock(time)} ke aas-paas", style = MaterialTheme.typography.titleLarge)
        Text(if (time == null) "Tumhare chune hue time par. $NOT_TODAY" else NOT_TODAY, color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
        Refused(vm)
        Times(vm)
        if (time == null) TextButton(vm::closeReminderOffer, Modifier.fillMaxWidth()) { Text("Nahi chahiye") }
        else MainButton("Theek hai", onClick = vm::closeReminderOffer)
    }
}

private const val NOT_TODAY = "Jis din quiz, challenge ya $CARDS_A_DAY cards kar liye, us din nahi aayega."

/** Lower on the home screen, to change the time or turn it off. */
@Composable
fun ReminderPanel(vm: LessonViewModel) = if (isOffered(vm)) Unit else Panel(padding = 16.dp) {
    val time = vm.reminder.time
    Text("Roz ka reminder", style = MaterialTheme.typography.titleMedium)
    Text(if (time == null) "Abhi band hai. Time chuno, roz yaad dilaunga." else "Roz ${Reminder.clock(time)} ke aas-paas. $NOT_TODAY Ek hafte se zyada door raho, toh hafte mein ek hi baar.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
    Refused(vm)
    Times(vm)
    if (time != null) TextButton({ vm.setReminder(null) }, Modifier.fillMaxWidth()) { Text("Reminder band karo") }
}

@Composable
private fun Refused(vm: LessonViewModel) {
    if (vm.reminder.time == null || vm.reminderAllowed) return
    val context = LocalContext.current
    Text("Phone ne ML Lab ke notifications band rakhe hain, isliye reminder nahi dikhega.", color = Ink.miss, style = MaterialTheme.typography.bodyMedium)
    SideButton("Settings mein allow karo") { openSettings(context) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Times(vm: LessonViewModel) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    // Android 13 and later ask the learner whether the app may show notifications.
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.checkReminderAllowed() }
    fun choose(minutes: Int) {
        vm.setReminder(minutes)
        if (Build.VERSION.SDK_INT >= 33 && !vm.reminderAllowed) ask.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    val time = vm.reminder.time
    val own = time != null && TIMES.none { it.second == time }
    FlowRow(Modifier.fillMaxWidth().selectableGroup(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
        TIMES.forEach { (name, minutes) -> TimeChip("$name ${Reminder.clock(minutes)}", time == minutes) { choose(minutes) } }
        TimeChip(if (own) "Apna time ${Reminder.clock(time!!)}" else "Apna time", own) { choosing = true }
    }
    if (choosing) TimeDialog(time ?: (19 * 60), { choosing = false }) { choosing = false; choose(it) }
}

@Composable
private fun TimeChip(text: String, on: Boolean, onClick: () -> Unit) =
    Box(Modifier.heightIn(min = 48.dp).clip(CircleShape).background(if (on) Ink.brand else Ink.brandSoft).selectable(on, role = Role.RadioButton, onClick = onClick).padding(horizontal = 16.dp), Alignment.Center) {
        Text(text, color = if (on) Color.White else Ink.brandDeep, style = MaterialTheme.typography.labelLarge)
    }

/** Plus and minus instead of Material's typed time, where "07" becomes 12:07 (its hour box takes the 0 as 12 and moves on). */
@Composable
private fun TimeDialog(start: Int, onClose: () -> Unit, onPick: (Int) -> Unit) {
    var time by rememberSaveable { mutableIntStateOf(start) }
    Dialog(onClose) {
        Column(Modifier.clip(RoundedCornerShape(26.dp)).background(Ink.card).verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
            Text("Kis time yaad dilaun?", style = MaterialTheme.typography.titleLarge)
            Text(Reminder.clock(time), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = Ink.brandDeep, style = MaterialTheme.typography.headlineLarge)
            for ((name, step) in listOf("Ghanta" to 60, "Minute" to 5)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                StepButton("\u2212", "$name kam") { time = Reminder.step(time, -step) }
                StepButton("+", "$name zyada") { time = Reminder.step(time, step) }
            }
            MainButton("Yeh time rakho") { onPick(time) }
            TextButton(onClose) { Text("Rehne do") }
        }
    }
}

@Composable
private fun StepButton(sign: String, name: String, onClick: () -> Unit) =
    Box(Modifier.size(56.dp).clip(CircleShape).background(Ink.brandSoft).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = name }, Alignment.Center) {
        Text(sign, Modifier.clearAndSetSemantics { }, color = Ink.brandDeep, style = MaterialTheme.typography.headlineSmall)
    }

private fun openSettings(context: Context) {
    val app = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
    val notes = if (Build.VERSION.SDK_INT >= 26) Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName) else app
    if (runCatching { context.startActivity(notes) }.isFailure) runCatching { context.startActivity(app) }
}
