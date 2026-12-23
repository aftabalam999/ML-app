package org.navgurukul.mllab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A white card with a thin warm border. Tappable when [onClick] is given. */
@Composable
fun Panel(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, padding: Dp = 16.dp, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(Ink.card).border(1.dp, Ink.line, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(padding),
        Arrangement.spacedBy(8.dp),
    ) { content() }
}

/** The bar at the top of a screen: a back arrow drawn by us (no icon library) and the screen's title. */
@Composable
fun TopBar(title: String, onBack: () -> Unit, trailing: @Composable () -> Unit = {}) =
    Row(Modifier.fillMaxWidth().background(Ink.card).statusBarsPadding().heightIn(min = 56.dp).padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(56.dp).clip(CircleShape).clickable(onClick = onBack).semantics { contentDescription = "Wapas" }, Alignment.Center) {
            Canvas(Modifier.size(20.dp)) {
                val w = 2.5.dp.toPx()
                drawLine(Ink.text, Offset(size.width * 0.65f, size.height * 0.1f), Offset(size.width * 0.2f, size.height / 2), w, StrokeCap.Round)
                drawLine(Ink.text, Offset(size.width * 0.2f, size.height / 2), Offset(size.width * 0.65f, size.height * 0.9f), w, StrokeCap.Round)
            }
        }
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        trailing()
    }

/** How much of something is done, from 0 to 1. */
@Composable
fun Progress(part: Float, color: Color = Ink.good, track: Color = Ink.line, modifier: Modifier = Modifier) =
    Box(modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(track)) {
        if (part > 0f) Box(Modifier.fillMaxWidth(part.coerceIn(0.03f, 1f)).height(8.dp).clip(CircleShape).background(color))
    }

/** A small rounded label. */
@Composable
fun Chip(text: String, color: Color = Ink.brandDeep, background: Color = Ink.brandSoft) =
    Text(text, Modifier.clip(CircleShape).background(background).padding(horizontal = 10.dp, vertical = 3.dp), color = color, style = MaterialTheme.typography.bodyMedium)

/** A lesson's number in a circle; green with a tick once the lesson is done. */
@Composable
fun NumberDot(number: Int, done: Boolean) =
    Box(Modifier.size(36.dp).clip(CircleShape).background(if (done) Ink.good else Ink.brandSoft), Alignment.Center) {
        if (done) Canvas(Modifier.size(16.dp).semantics { contentDescription = "Ho gaya" }) {
            val w = 2.5.dp.toPx()
            drawLine(Color.White, Offset(size.width * 0.1f, size.height * 0.55f), Offset(size.width * 0.4f, size.height * 0.85f), w, StrokeCap.Round)
            drawLine(Color.White, Offset(size.width * 0.4f, size.height * 0.85f), Offset(size.width * 0.92f, size.height * 0.2f), w, StrokeCap.Round)
        } else Text("$number", color = Ink.brandDeep, style = MaterialTheme.typography.labelLarge)
    }

/** A small arrow pointing right, for rows that open something. */
@Composable
fun Chevron(color: Color = Ink.soft) = Canvas(Modifier.size(14.dp)) {
    val w = 2.dp.toPx()
    drawLine(color, Offset(size.width * 0.3f, size.height * 0.1f), Offset(size.width * 0.75f, size.height / 2), w, StrokeCap.Round)
    drawLine(color, Offset(size.width * 0.75f, size.height / 2), Offset(size.width * 0.3f, size.height * 0.9f), w, StrokeCap.Round)
}
