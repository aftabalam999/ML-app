package org.navgurukul.mllab

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlin.random.Random

/** How the learner thinks an answer went. Only they heard it. */
enum class Mark(val label: String) { WELL("Achha bola"), PARTLY("Thoda atka"), NOT("Nahi aaya") }

/** One practice interview: the learner answers aloud, looks at the card's answer, and marks themself. */
class MockInterview(val cards: List<DeckCard>) {
    var marks by mutableStateOf(emptyList<Mark>())
        private set
    /** Whether the answer to the open question is shown. */
    var open by mutableStateOf(false)
        private set
    val index get() = marks.size
    val finished get() = index >= cards.size
    fun show() { if (!finished) open = true }
    /** False if there is nothing to mark: marking comes only after the answer was seen. */
    fun mark(mark: Mark): Boolean {
        if (finished || !open) return false
        marks = marks + mark
        open = false
        return true
    }
    fun of(mark: Mark) = cards.zip(marks).filter { it.second == mark }.map { it.first }

    companion object {
        const val QUESTIONS = 10

        /** From as many topics as there are, cards the learner does not know yet first. */
        fun from(deck: Deck, known: (DeckCard) -> Boolean, random: Random = Random): MockInterview {
            val piles = deck.groups.map { g -> ArrayDeque(g.cards.shuffled(random).sortedBy(known)) }.shuffled(random)
            val turns = generateSequence(0) { it + 1 }.take(deck.cards.size).flatMap { round -> piles.mapNotNull { it.getOrNull(round) } }
            return MockInterview(turns.take(QUESTIONS).toList().shuffled(random))
        }
    }
}

@Composable
fun InterviewScreen(vm: LessonViewModel) = Column(Modifier.fillMaxSize().background(Ink.page).statusBarsPadding()) {
    val run = vm.interview
    TopBar("Mock interview", { vm.back() }) { if (run != null && !run.finished) Chip("${run.index + 1} / ${run.cards.size}") }
    // Every question starts at its top.
    key(run, run?.index) {
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(14.dp)) {
            when {
                run == null -> Welcome(vm)
                run.finished -> Result(vm, run)
                else -> Asked(vm, run)
            }
        }
    }
}

@Composable
private fun Welcome(vm: LessonViewModel) {
    Panel(color = Ink.violet, raised = false) {
        Text("${MockInterview.QUESTIONS} sawaal, alag-alag topics se. Asli interview ki tarah zor se bolkar jawab do.", color = Color.White, style = MaterialTheme.typography.bodyLarge)
    }
    Panel {
        listOf("Sawaal padho aur bolkar jawab do. Hindi, Hinglish ya English, jaisa aaye.", "\"Jawab dekho\" dabao aur apne jawab se milao.", "Khud ko imaandaari se number do.").forEachIndexed { i, step ->
            Text("${i + 1}. $step", style = MaterialTheme.typography.bodyLarge)
        }
        Text("App tumhari awaaz nahi sunta aur record nahi karta.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
    }
    MainButton("Interview shuru karo", color = Ink.violet, onClick = vm::startInterview)
}

@Composable
private fun Asked(vm: LessonViewModel, run: MockInterview) {
    val card = run.cards[run.index]
    Progress(run.index.toFloat() / run.cards.size, Ink.violet)
    Panel {
        Label("Sawaal ${run.index + 1}", Ink.violet)
        Text(card.title, style = MaterialTheme.typography.headlineSmall)
        if (!run.open) Text("Pehle zor se bolo: kya hai, kyun kaam aata hai, aur ek udaharan.", color = Ink.soft, style = MaterialTheme.typography.bodyLarge)
    }
    if (!run.open) return MainButton("Jawab dekho", color = Ink.violet, onClick = run::show)
    card.lines.forEachIndexed { i, (name, text) ->
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ink.tints[i % Ink.tints.size]).padding(12.dp)) {
            Text(name, color = Ink.soft, style = MaterialTheme.typography.labelLarge)
            Text(text, style = MaterialTheme.typography.bodyLarge)
        }
    }
    Text("Tumhara jawab kaisa tha?", style = MaterialTheme.typography.titleMedium)
    MainButton(Mark.WELL.label, color = Ink.good) { vm.markInterview(Mark.WELL) }
    SideButton(Mark.PARTLY.label) { vm.markInterview(Mark.PARTLY) }
    SideButton(Mark.NOT.label) { vm.markInterview(Mark.NOT) }
}

@Composable
private fun Result(vm: LessonViewModel, run: MockInterview) {
    val well = run.of(Mark.WELL).size
    Feedback("$well / ${run.cards.size} achhe bole", if (well == run.cards.size) "Kamaal! Ab kisi dost ko interviewer banao." else "Interview ka darr practice se hi jaata hai. Neeche wale jawab ek baar zor se bolo.", if (well * 2 >= run.cards.size) Ink.good else Ink.brandDeep, if (well * 2 >= run.cards.size) Ink.goodSoft else Ink.brandSoft, happy = true)
    vm.newStreak?.let { NewStreakCard(it) }
    val again = run.of(Mark.NOT) + run.of(Mark.PARTLY)
    if (again.isNotEmpty()) Panel(padding = 14.dp) {
        Label("Inhe dobara dekho", Ink.violet)
        again.forEach { card ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button) { vm.showCard(card) }.heightIn(min = 52.dp).padding(8.dp),
                Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
            ) {
                Text(card.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Chevron()
            }
        }
    }
    MainButton("Naya interview", color = Ink.violet, onClick = vm::startInterview)
}
