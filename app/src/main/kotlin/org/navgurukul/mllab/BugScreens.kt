package org.navgurukul.mllab

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The way in, on the home screen. */
@Composable
fun BugCard(vm: LessonViewModel) {
    val all = vm.catalog.bugs.sumOf { it.bugs.size }
    Panel {
        Label("Debugging", Ink.accent)
        Text("Bug pakdo", style = MaterialTheme.typography.titleLarge)
        Text("Code likha hua hai, par us mein ek galti chhupi hai. Dhoondho, theek karo, chalao.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
        if (vm.bugsFixed > 0) Text("${vm.bugsFixed} / $all bug theek kiye", color = Ink.accent, style = MaterialTheme.typography.titleMedium)
        SideButton(if (vm.bugsFixed == 0) "Pehla bug dhoondho" else "Aur bug dhoondho", onClick = vm::showBugs)
    }
}

private fun kindOf(bug: Bug) = if (bug.wrong) "Chalta hai, jawab galat" else "Error aata hai"

@Composable
fun BugsScreen(vm: LessonViewModel) = Column(Modifier.fillMaxSize().background(Ink.page).statusBarsPadding()) {
    val all = vm.catalog.bugs.sumOf { it.bugs.size }
    TopBar("Bug pakdo", { vm.back() }) { Chip("${vm.bugsFixed} / $all") }
    Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(14.dp)) {
        Panel(color = Ink.accent, raised = false) {
            Text("Asli coder ka aadha kaam galti dhoondhna hai. Har code mein ek hi bug hai. Kuch mein error aata hai, kuch chupchaap galat jawab dete hain.", color = Color.White, style = MaterialTheme.typography.bodyLarge)
        }
        var number = 0
        vm.catalog.bugs.forEach { group ->
            Panel(padding = 14.dp) {
                Label(group.title, Ink.accent)
                Text(group.text, color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
                group.bugs.forEach { bug ->
                    number++
                    val done = bug.lesson.id in vm.done
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button) { vm.openBug(bug) }.padding(vertical = 8.dp, horizontal = 4.dp),
                        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(40.dp).clip(CircleShape).background(if (done) Ink.good else Ink.accentSoft), Alignment.Center) {
                            if (done) Tick(Color.White, Modifier.size(18.dp)) else Text("$number", color = Ink.accent, style = MaterialTheme.typography.titleMedium)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(bug.lesson.title, style = MaterialTheme.typography.titleMedium)
                            Text(if (done) "Theek ho gaya" else kindOf(bug), color = if (done) Ink.good else Ink.soft, style = MaterialTheme.typography.bodyMedium)
                        }
                        Chevron()
                    }
                }
            }
        }
    }
}

/** One bug: the broken code to change and run, help one step at a time, and after the repair why it was a bug. */
@Composable
fun BugScreen(vm: LessonViewModel) {
    val bug = vm.catalog.bugs.flatMap { it.bugs }.firstOrNull { it.lesson == vm.lesson } ?: return
    val challenge = bug.lesson.challenge
    val fixed = bug.lesson.id in vm.done
    Column(Modifier.fillMaxSize().background(Ink.page).statusBarsPadding()) {
        TopBar("Bug pakdo", { vm.back() })
        // Every bug starts at its top.
        key(bug.lesson.id) {
            Column(Modifier.fillMaxWidth().weight(1f).imePadding().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(14.dp)) {
                Row { Chip(kindOf(bug), Ink.accent, Ink.accentSoft) }
                Download(vm)
                CodeCell(vm, challenge.cell)
                when (vm.challengeCorrect) {
                    true -> {
                        Feedback("Bug pakda gaya!", challenge.success, Ink.good, Ink.goodSoft, happy = true)
                        vm.newStreak?.let { NewStreakCard(it) }
                        val next = vm.nextBug
                        if (next != null) MainButton("Agla bug: ${next.lesson.title}") { vm.openBug(next) }
                        else MainButton("Saare bug theek ho gaye!") { vm.back() }
                    }
                    false -> Feedback("Bug abhi wahin hai.", if (bug.wrong) "Code chal gaya, par jawab ab bhi galat hai. Output ko dhyan se dekho." else "Jawab abhi sahi nahi hai. Code ek baar phir dekho.", Ink.miss, Ink.missSoft)
                    null -> if (fixed) {
                        Feedback("Yeh bug tum theek kar chuke ho.", "Reset dabakar ise dobara bhi theek kar sakte ho.", Ink.good, Ink.goodSoft)
                        vm.nextBug?.let { next -> MainButton("Agla bug: ${next.lesson.title}") { vm.openBug(next) } }
                    } else if (vm.results[challenge.cell.id] == null) Text(
                        if (bug.wrong) "Pehle Run dabakar dekho ki code kya jawab deta hai. Phir galti dhoondho." else "Pehle Run dabakar error padho. Error batata hai code kahan ruka.",
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                    )
                }
                if (vm.challengeCorrect != true && !(fixed && vm.challengeCorrect == null)) Help(vm)
            }
        }
    }
    DownloadAsk(vm)
}
