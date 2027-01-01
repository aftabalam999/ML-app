package org.navgurukul.mllab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A solid edge below something, so it looks raised. Takes its own space. */
fun Modifier.raised(radius: Dp, color: Color = Ink.edge, by: Dp = 6.dp) = padding(bottom = by).drawBehind {
    drawRoundRect(color, Offset(0f, by.toPx()), size, CornerRadius(radius.toPx()))
}

/** A raised card, white unless told otherwise. Tappable when [onClick] is given. */
@Composable
fun Panel(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, padding: Dp = 18.dp, color: Color = Ink.card, raised: Boolean = true, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier.fillMaxWidth().then(if (raised) Modifier.raised(26.dp) else Modifier).clip(shape).background(color)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(padding),
        Arrangement.spacedBy(8.dp),
    ) { content() }
}

/** The one main action of a screen. */
@Composable
fun MainButton(text: String, enabled: Boolean = true, color: Color = Ink.brand, onClick: () -> Unit) =
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 54.dp), enabled, colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White, disabledContainerColor = Ink.edge, disabledContentColor = Ink.soft)) {
        Text(text, fontSize = 17.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }

/** Small capitals above a title. */
@Composable
fun Label(text: String, color: Color = Ink.soft) = Text(text.uppercase(), color = color, style = MaterialTheme.typography.labelSmall)

/** The top of a screen: a round back button and the title, on the page itself. */
@Composable
fun TopBar(title: String, onBack: () -> Unit, trailing: @Composable () -> Unit = {}) =
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).clip(CircleShape).background(Ink.card).border(1.5.dp, Ink.line, CircleShape).clickable(onClick = onBack).semantics { contentDescription = "Wapas" }, Alignment.Center) {
            Canvas(Modifier.size(16.dp)) {
                val w = 2.5.dp.toPx()
                drawLine(Ink.text, Offset(size.width * 0.65f, size.height * 0.1f), Offset(size.width * 0.25f, size.height / 2), w, StrokeCap.Round)
                drawLine(Ink.text, Offset(size.width * 0.25f, size.height / 2), Offset(size.width * 0.65f, size.height * 0.9f), w, StrokeCap.Round)
            }
        }
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
        trailing()
    }

/** The steps of a lesson as pills in a raised white bar. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PillTabs(names: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    // With many steps or large text the names do not fit side by side; wrap them instead of cutting them.
    val wrap = LocalDensity.current.fontScale * names.size > 6.9f
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).raised(24.dp, by = 4.dp).clip(RoundedCornerShape(24.dp)).background(Ink.card).padding(5.dp),
        maxItemsInEachRow = if (!wrap) names.size else if (names.size > 6 && LocalDensity.current.fontScale < 1.2f) 4 else 3,
    ) {
        names.forEachIndexed { i, name ->
            val on = i == selected
            Box(
                Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(20.dp)).background(if (on) Ink.brand else Color.Transparent)
                    .selectable(on, role = Role.Tab) { onSelect(i) },
                Alignment.Center,
            ) { Text(name, color = if (on) Color.White else Ink.soft, style = MaterialTheme.typography.labelLarge.copy(fontSize = if (wrap || names.size < 5) 16.sp else if (names.size == 5) 14.sp else 13.sp, letterSpacing = 0.sp), maxLines = 1, softWrap = false) }
        }
    }
}

/** How much of something is done, from 0 to 1. */
@Composable
fun Progress(part: Float, color: Color = Ink.good, track: Color = Ink.line, modifier: Modifier = Modifier) =
    Box(modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(track)) {
        if (part > 0f) Box(Modifier.fillMaxWidth(part.coerceIn(0.04f, 1f)).height(10.dp).clip(CircleShape).background(color))
    }

/** A small rounded label. */
@Composable
fun Chip(text: String, color: Color = Ink.text, background: Color = Ink.card) =
    Text(text, Modifier.clip(CircleShape).background(background).padding(horizontal = 12.dp, vertical = 4.dp), color = color, style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp))

/** A tick drawn by us (no icon library). */
@Composable
fun Tick(color: Color, modifier: Modifier) = Canvas(modifier) {
    val w = size.width * 0.17f
    drawLine(color, Offset(size.width * 0.12f, size.height * 0.55f), Offset(size.width * 0.4f, size.height * 0.82f), w, StrokeCap.Round)
    drawLine(color, Offset(size.width * 0.4f, size.height * 0.82f), Offset(size.width * 0.9f, size.height * 0.22f), w, StrokeCap.Round)
}

/** A small arrow pointing right, for rows that open something. */
@Composable
fun Chevron(color: Color = Ink.soft) = Canvas(Modifier.size(14.dp)) {
    val w = 2.dp.toPx()
    drawLine(color, Offset(size.width * 0.3f, size.height * 0.1f), Offset(size.width * 0.75f, size.height / 2), w, StrokeCap.Round)
    drawLine(color, Offset(size.width * 0.75f, size.height / 2), Offset(size.width * 0.3f, size.height * 0.9f), w, StrokeCap.Round)
}

/**
 * ML Lab's own character: a round fellow with two data points on stalks, peeking up from the bottom edge.
 * Not Ella: she belongs to her own app.
 */
@Composable
fun Dotty(modifier: Modifier, body: Color = Ink.brand, happy: Boolean = false) = Canvas(modifier) {
    val w = size.width
    val h = size.height
    val top = h * 0.30f
    val stalk = w * 0.03f
    listOf(Triple(0.36f, 0.27f, Color(0xFFFF9838)), Triple(0.62f, 0.72f, Color(0xFF7CC242))).forEach { (from, to, dot) ->
        val tip = Offset(w * to, if (to < 0.5f) h * 0.17f else h * 0.09f)
        drawLine(body, Offset(w * from, top + h * 0.08f), tip, stalk, StrokeCap.Round)
        drawCircle(dot, w * 0.05f, tip)
    }
    val shape = Path().apply {
        moveTo(0f, h)
        cubicTo(w * 0.01f, h * 0.55f, w * 0.20f, top, w * 0.5f, top)
        cubicTo(w * 0.80f, top, w * 0.99f, h * 0.55f, w, h)
        close()
    }
    drawPath(shape, body)
    val eyeY = top + (h - top) * 0.36f
    val r = w * 0.032f
    for (x in listOf(0.40f, 0.60f)) {
        if (happy) drawArc(Ink.text, 180f, 180f, false, Offset(w * x - r * 1.3f, eyeY - r), Size(r * 2.6f, r * 2.2f), style = Stroke(r * 0.6f, cap = StrokeCap.Round))
        else {
            drawCircle(Color.White, r * 1.45f, Offset(w * x, eyeY))
            drawCircle(Ink.text, r, Offset(w * x + r * 0.2f, eyeY + r * 0.1f))
            drawCircle(Color.White, r * 0.32f, Offset(w * x + r * 0.5f, eyeY - r * 0.3f))
        }
    }
    drawArc(Ink.text, 20f, 140f, false, Offset(w * 0.45f, eyeY + r * 0.6f), Size(w * 0.10f, h * 0.12f), style = Stroke(r * 0.55f, cap = StrokeCap.Round))
}
