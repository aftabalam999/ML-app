package org.navgurukul.mllab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val flameOrange = Color(0xFFFF8A1F)

/** A flame drawn by us. Grey until today's work is done. */
@Composable
fun Flame(lit: Boolean, modifier: Modifier, color: Color = flameOrange) = Canvas(modifier) {
    val w = size.width
    val h = size.height
    fun drop(scale: Float, base: Float) = Path().apply {
        val cx = w / 2
        val bottom = h * base
        moveTo(cx, bottom - h * scale)
        cubicTo(cx + w * 0.10f * scale, bottom - h * 0.72f * scale, cx + w * 0.46f * scale, bottom - h * 0.62f * scale, cx + w * 0.46f * scale, bottom - h * 0.32f * scale)
        cubicTo(cx + w * 0.46f * scale, bottom - h * 0.08f * scale, cx + w * 0.24f * scale, bottom, cx, bottom)
        cubicTo(cx - w * 0.24f * scale, bottom, cx - w * 0.46f * scale, bottom - h * 0.08f * scale, cx - w * 0.46f * scale, bottom - h * 0.32f * scale)
        cubicTo(cx - w * 0.46f * scale, bottom - h * 0.55f * scale, cx - w * 0.14f * scale, bottom - h * 0.66f * scale, cx, bottom - h * scale)
        close()
    }
    drawPath(drop(1f, 1f), if (lit) color else Ink.edge)
    drawPath(drop(0.5f, 0.95f), if (lit) Color(0xFFFFD98A) else Ink.card)
}

/** A medal with ribbon tails; pale until it is earned. */
@Composable
fun Medal(badge: Badge, earned: Boolean, size: Dp = 64.dp) {
    val color = if (earned) Ink.sections[badge.color % Ink.sections.size] else Ink.edge
    Box(Modifier.size(size), Alignment.TopCenter) {
        Canvas(Modifier.size(size)) {
            val w = this.size.width
            for (side in listOf(-1, 1)) drawPath(Path().apply {
                moveTo(w * (0.5f + side * 0.06f), w * 0.60f)
                lineTo(w * (0.5f + side * 0.34f), w * 0.60f)
                lineTo(w * (0.5f + side * 0.34f), w)
                lineTo(w * (0.5f + side * 0.20f), w * 0.90f)
                lineTo(w * (0.5f + side * 0.06f), w)
                close()
            }, color.copy(alpha = 0.55f))
            drawCircle(color, w * 0.40f, Offset(w / 2, w * 0.40f))
            drawCircle(Color.White.copy(alpha = if (earned) 0.9f else 0.6f), w * 0.31f, Offset(w / 2, w * 0.40f))
        }
        Box(Modifier.size(size * 0.8f), Alignment.Center) {
            // Fixed to the medal, not to the phone's text size: it must stay inside the circle.
            val fit = (size.value * if (badge.symbol.length > 2) 0.24f else 0.32f) / androidx.compose.ui.platform.LocalDensity.current.fontScale
            Text(badge.symbol, color = if (earned) color else Ink.soft, style = MaterialTheme.typography.titleMedium.copy(fontSize = fit.sp, lineHeight = fit.sp), maxLines = 1, softWrap = false)
        }
    }
}

@Composable
fun BadgesScreen(vm: LessonViewModel) {
    val streak = vm.streak
    val work = vm.work
    Column(Modifier.fillMaxSize().background(Ink.page).statusBarsPadding()) {
        TopBar("Mere badges", { vm.back() })
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(16.dp)) {
            val stats = listOf(
                "${vm.done.size} / ${vm.catalog.tracks.sumOf { it.lessons.size }}" to "Lessons poore", "${work.fullQuizzes}" to "Quiz mein sab sahi",
                "${streak.best} din" to "Sabse lambi streak", "${vm.earned.size} / ${vm.badges.size}" to "Badges",
            )
            stats.chunked(2).forEach { pair ->
                Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
                    pair.forEach { (value, label) ->
                        Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(20.dp)).background(Ink.card).padding(14.dp)) {
                            Text(value, style = MaterialTheme.typography.titleLarge)
                            Text(label, color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            vm.badges.chunked(2).forEach { pair ->
                Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
                    pair.forEach { badge -> BadgeTile(badge, badge.id in vm.earned, badge.progress(work), Modifier.weight(1f).fillMaxHeight()) }
                    if (pair.size == 1) Box(Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * The first thing on the home screen: how many days in a row, whether today is done, and the last seven days.
 * The orange is dark enough for small white text.
 */
@Composable
fun StreakCard(streak: Streak) =
    Panel(color = Color(0xFFB84D00), raised = false, padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(56.dp).clip(CircleShape).background(Color.White), Alignment.Center) { Flame(streak.doneToday, Modifier.size(34.dp)) }
            Column(Modifier.weight(1f)) {
                Text("${streak.current} din ki streak", color = Color.White, style = MaterialTheme.typography.titleLarge)
                Text(
                    when {
                        streak.doneToday -> "Aaj ka kaam ho gaya. Kal phir milte hain!"
                        streak.current > 0 -> "Aaj baaki hai: ek quiz ya challenge karo, warna streak toot jaayegi."
                        else -> "Aaj baaki hai: ek quiz ya challenge se streak shuru karo."
                    },
                    color = Color.White, style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            streak.week.forEach { (day, counted) ->
                val today = day == streak.today
                val name = if (today) "Aaj" else DAYS[Math.floorMod(day + 3, 7)] // day 0 was a Thursday
                Column(Modifier.clearAndSetSemantics { contentDescription = "$name: ${if (counted) "padha" else if (today) "abhi baaki" else "nahi padha"}" }, Arrangement.spacedBy(3.dp), Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(32.dp).clip(CircleShape).background(if (counted) Color.White else Color.White.copy(alpha = 0.25f))
                            .then(if (today && !counted) Modifier.border(2.5.dp, Color.White, CircleShape) else Modifier),
                        Alignment.Center,
                    ) { if (counted) Tick(Color(0xFFB84D00), Modifier.size(17.dp)) }
                    Text(name, color = Color.White, style = (if (today) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium).copy(fontSize = 12.sp))
                }
            }
        }
    }

/** A thin row under the streak: the newest badges, and the one that is closest. Opens all of them. */
@Composable
fun BadgeRow(vm: LessonViewModel) =
    Panel(onClick = vm::showBadges, padding = 12.dp) {
        val mine = vm.badges.filter { it.id in vm.earned }
        val next = nextBadge(vm.badges, vm.earned, vm.work)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) {
                if (mine.isEmpty()) next?.let { Medal(it, false, 40.dp) } else mine.takeLast(3).forEach { Medal(it, true, 40.dp) }
            }
            Column(Modifier.weight(1f)) {
                Text("Mere badges: ${mine.size} / ${vm.badges.size}", style = MaterialTheme.typography.titleMedium)
                if (next != null) Text("Agla: ${next.title}" + if (next.goal > 1) " (${next.progress(vm.work)} / ${next.goal})" else "", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
            }
            Chevron()
        }
    }

private val DAYS = listOf("Som", "Mangal", "Budh", "Guru", "Shukra", "Shani", "Ravi").map { it.take(3) }

@Composable
private fun BadgeTile(badge: Badge, earned: Boolean, progress: Int, modifier: Modifier) =
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(if (earned) Ink.card else Ink.card.copy(alpha = 0.6f)).semantics(mergeDescendants = true) {}.padding(14.dp),
        Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally,
    ) {
        Medal(badge, earned)
        Text(badge.title, color = if (earned) Ink.text else Ink.soft, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
        Text(badge.text, color = Ink.soft, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
        if (earned) Text("Mil gaya", color = Ink.good, style = MaterialTheme.typography.labelLarge)
        else if (badge.goal > 1) Text("$progress / ${badge.goal}", color = Ink.soft, style = MaterialTheme.typography.labelLarge)
    }

/** Shown once, under a quiz result or a solved challenge. Not a pop-up: it never gets in the way. */
@Composable
fun RewardCard(reward: Reward) {
    if (reward.streak != null) Panel(raised = false, color = Ink.accentSoft) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Flame(true, Modifier.size(36.dp))
            Column {
                Text(if (reward.streak == 1) "Streak shuru!" else "${reward.streak} din ki streak!", style = MaterialTheme.typography.titleMedium)
                Text("Aaj ka kaam ho gaya. Kal phir aana.", color = Ink.soft, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    reward.badges.forEach { badge ->
        Panel(raised = false, color = Ink.violetSoft) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Medal(badge, true, 56.dp)
                Column {
                    Label("Naya badge", Ink.violet)
                    Text(badge.title, style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}
