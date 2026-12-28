package org.navgurukul.mllab

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

private fun colorOf(deck: Deck) = if (deck.id == "errors") Ink.miss else Ink.violet

/** All cards of a deck, to search and to open one at a time. Try to answer first: a card shows only its title. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeckScreen(vm: LessonViewModel, deck: Deck) = Column(Modifier.fillMaxSize().background(Ink.page).statusBarsPadding().imePadding()) {
    var query by rememberSaveable { mutableStateOf("") }
    var openId by rememberSaveable { mutableStateOf(-1) }
    val list = rememberLazyListState()
    /** Which cards: all, those not known, or those to look at again. */
    var pick by rememberSaveable { mutableIntStateOf(0) }
    val color = colorOf(deck)
    val known = deck.cards.count(vm::isKnown)
    val again = vm.again(deck)
    TopBar(deck.title, { vm.back() }) { Chip("$known / ${deck.cards.size}") }
    OutlinedTextField(
        query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp), singleLine = true, shape = RoundedCornerShape(20.dp),
        placeholder = { Text("Dhoondho") }, leadingIcon = { PICTURES["search"]?.let { Icon(it, null, tint = Ink.soft) } },
        colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Ink.card, unfocusedContainerColor = Ink.card),
    )
    FlowRow(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
        (listOf("Saare" to 0, "Jo yaad nahi" to 1) + (if (again > 0 || pick == 2) listOf("Dobara dekho ($again)" to 2) else emptyList())).forEach { (name, on) ->
            val chosen = pick == on
            Text(
                name, Modifier.clip(CircleShape).background(if (chosen) color else Ink.card).clickable(role = Role.Button) { pick = on }
                    .semantics { stateDescription = if (chosen) "Chuna hua" else "" }.padding(horizontal = 16.dp, vertical = 12.dp),
                color = if (chosen) Color.White else Ink.soft, style = MaterialTheme.typography.labelLarge,
            )
        }
    }
    // Above the list, so that the fifth card's reward is seen wherever the learner has scrolled to.
    Box(Modifier.padding(horizontal = 16.dp)) {
        vm.newStreak?.let { NewStreakCard(it) } ?: Text(
            if (vm.streak.doneToday) "Aaj ka kaam ho gaya. Yaad kiye cards kuch din baad \"Dobara dekho\" mein aayenge."
            else "Aaj ${vm.cardsToday} / $CARDS_A_DAY cards yaad kiye. $CARDS_A_DAY par aaj ki streak ban jaayegi.",
            color = Ink.soft, style = MaterialTheme.typography.bodyMedium,
        )
    }
    val groups = deck.groups.map { g -> g to g.cards.filter { it.matches(query.trim()) && (it.id == openId || pick == 0 || (if (pick == 1) !vm.isKnown(it) else vm.isAgain(it))) } }.filter { it.second.isNotEmpty() }
    // Sent here to look at one card: open it and bring it into view.
    LaunchedEffect(Unit) {
        val wanted = vm.cardToOpen.takeIf { it >= 0 } ?: return@LaunchedEffect
        vm.cardOpened()
        query = ""
        pick = 0
        openId = wanted
        var row = 0
        for (group in deck.groups) { val i = group.cards.indexOfFirst { it.id == wanted }; if (i >= 0) { row += i + 1; break } else row += group.cards.size + 1 }
        withFrameNanos { } // the whole deck is listed again by now
        list.scrollToItem(row)
    }
    LazyColumn(Modifier.fillMaxWidth().weight(1f).navigationBarsPadding(), list, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (groups.isEmpty()) item { Text(if (query.isBlank()) (if (pick == 2) "Abhi dobara dekhne ko kuch nahi." else "Saare cards yaad hain. Badhiya!") else "Is naam ka koi card nahi mila.", style = MaterialTheme.typography.bodyLarge) }
        groups.forEach { (group, cards) ->
            item(key = group.title) { Text(group.title, Modifier.padding(top = 8.dp), color = color, style = MaterialTheme.typography.titleMedium) }
            items(cards, key = { it.id }) { card ->
                CardRow(vm, card, color, card.id == openId) { openId = if (openId == card.id) -1 else card.id }
            }
        }
    }
}

@Composable
private fun CardRow(vm: LessonViewModel, card: DeckCard, color: Color, open: Boolean, onClick: () -> Unit) = Panel(padding = 0.dp) {
    val known = vm.isKnown(card)
    val again = vm.isAgain(card)
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).semantics { stateDescription = if (open) "Khula" else "Band" }.padding(14.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(if (known) Ink.good else color.copy(alpha = 0.14f)), Alignment.Center) {
            if (known) Tick(Color.White, Modifier.size(18.dp)) else PICTURES[card.icon]?.let { Icon(it, null, Modifier.size(24.dp), tint = color) }
        }
        Column(Modifier.weight(1f)) {
            Text(card.title, style = MaterialTheme.typography.titleMedium)
            if (again) Text("Ab bhi yaad hai?", color = color, style = MaterialTheme.typography.bodyMedium)
        }
        if (!open) Chevron()
    }
    AnimatedVisibility(open) {
        Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp), Arrangement.spacedBy(10.dp)) {
            card.lines.forEachIndexed { i, (name, text) ->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ink.tints[i % Ink.tints.size]).padding(12.dp)) {
                    Text(name, color = Ink.soft, style = MaterialTheme.typography.labelLarge)
                    Text(text, style = MaterialTheme.typography.bodyLarge)
                }
            }
            card.code?.let {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ink.code).horizontalScroll(rememberScrollState()).padding(12.dp)) {
                    Text(it, color = Ink.codeText, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace), softWrap = false)
                }
            }
            card.lesson?.let { lesson -> SideButton("Lesson: ${lesson.title}") { vm.open(lesson) } }
            if (!known) MainButton(if (again) "Haan, yaad hai" else "Yaad hai", color = Ink.good) { vm.know(card, true) }
            if (known || again) SideButton("Phir se yaad karna hai") { vm.know(card, false) }
        }
    }
}
