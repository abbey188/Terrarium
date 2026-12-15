package com.tobirama.terrarium.ui.components

import androidx.compose.foundation.layout.fillMaxHeight

import androidx.compose.foundation.layout.aspectRatio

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tobirama.terrarium.ui.garden.rememberFrameClock
import com.tobirama.terrarium.ui.garden.rememberReduceMotion
import com.tobirama.terrarium.ui.theme.Brand
import com.tobirama.terrarium.ui.theme.Inter
import com.tobirama.terrarium.ui.theme.Terrarium
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** How trustworthy the data on screen is right now. */
enum class DataIssue { NONE, CACHED, FALLBACK_SAMPLE }

/** "09:14", or "Dec 13, 09:14" when not today. */
fun lastUpdatedText(asOfIso: String): String = runCatching {
    val at = Instant.parse(asOfIso).atZone(ZoneId.systemDefault())
    if (at.toLocalDate() == LocalDate.now()) DateTimeFormatter.ofPattern("HH:mm").format(at)
    else DateTimeFormatter.ofPattern("MMM d, HH:mm").format(at)
}.getOrDefault("earlier")

/** Skeleton fill that breathes slowly (static under reduce motion). */
@Composable
private fun skeletonColor(): Color {
    val t = Terrarium.colors
    val still = rememberReduceMotion()
    val clock = rememberFrameClock(6, enabled = !still)
    val phase = if (still) 0f else ((clock.floatValue % 1.6f) / 1.6f)
    val a = if (phase < .5f) .55f + phase * .5f else 1.05f - phase * .5f
    return t.border.copy(alpha = a.coerceIn(.4f, .9f))
}

@Composable
fun SkeletonBlock(width: Dp?, height: Dp, modifier: Modifier = Modifier, radius: Dp = 12.dp) {
    val c = skeletonColor()
    Box(
        (if (width == null) modifier.fillMaxWidth() else modifier.width(width)).height(height)
            .clip(RoundedCornerShape(radius)).background(c).clearAndSetSemantics { },
    )
}

/** Loading dome: the glass outline with empty sky and soil, no plants, no creature yet. */
@Composable
fun SkeletonDome(modifier: Modifier = Modifier) {
    val t = Terrarium.colors
    val c = skeletonColor()
    Box(
        // Same footprint as the edge-to-edge dome on Home (art 153x146 plus sky and stand).
        modifier.fillMaxWidth().padding(horizontal = 12.dp).aspectRatio(0.9f).semantics { contentDescription = "Loading your garden"; liveRegion = LiveRegionMode.Polite },
        contentAlignment = Alignment.TopCenter,
    ) {
        Canvas(Modifier.fillMaxWidth().fillMaxHeight(0.935f)) {
            val r = size.width / 2
            val path = androidx.compose.ui.graphics.Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = 0f, top = 0f, right = size.width, bottom = size.height,
                        topLeftCornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r),
                        topRightCornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r),
                        bottomLeftCornerRadius = androidx.compose.ui.geometry.CornerRadius(22.dp.toPx()),
                        bottomRightCornerRadius = androidx.compose.ui.geometry.CornerRadius(22.dp.toPx()),
                    ),
                )
            }
            drawPath(path, t.card)
            clipPath(path) {
                drawRect(c.copy(alpha = c.alpha * .5f), topLeft = androidx.compose.ui.geometry.Offset(0f, size.height * .71f))
            }
            drawPath(path, t.border, style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
        }
        Box(Modifier.padding(top = 286.dp).width(342.dp).height(36.dp).clip(RoundedCornerShape(18.dp)).background(c))
    }
}

/** Banner under the header: cached data (with its time) or a failed fetch, always with Retry. */
@Composable
fun StatusBanner(
    issue: DataIssue,
    lastUpdated: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    what: String = "data",
    message: String? = null,
) {
    if (issue == DataIssue.NONE) return
    val t = Terrarium.colors
    val amber = if (t.isNight) Brand.Warn else Color(0xFF9A5B00)
    val text = message ?: when (issue) {
        DataIssue.CACHED -> "Offline. Showing your $what from ${lastUpdated ?: "earlier"}."
        else -> "Couldn't load your wallet. Showing sample data."
    }
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Brand.Warn.copy(alpha = .14f))
            .border(1.dp, amber.copy(alpha = .35f), RoundedCornerShape(14.dp)).padding(start = 12.dp, end = 4.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, Modifier.weight(1f).padding(vertical = 10.dp), fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = amber)
        Box(
            Modifier.height(44.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClickLabel = "Retry", onClick = onRetry).padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) { Text("Retry", fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = t.accent) }
    }
}

/** One quiet line for an empty list or wallet. */
@Composable
fun EmptyLine(text: String, modifier: Modifier = Modifier) {
    Text(
        text, modifier.fillMaxWidth().padding(vertical = 20.dp, horizontal = 12.dp),
        fontFamily = Inter, fontSize = 14.sp, lineHeight = 20.sp, color = Terrarium.colors.muted, textAlign = TextAlign.Center,
    )
}

/** Inline error with Retry, for a section that failed to load (e.g. a token's chart). */
@Composable
fun ErrorCard(text: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val t = Terrarium.colors
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(t.card).border(1.dp, t.border, RoundedCornerShape(20.dp))
            .padding(16.dp).semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(text, fontFamily = Inter, fontSize = 14.sp, color = t.text2, textAlign = TextAlign.Center)
        ChunkyButton("Retry", onRetry, height = 40.dp)
    }
}

/** Placeholder list rows while a list loads. */
@Composable
fun SkeletonRows(count: Int = 4, rowHeight: Dp = 68.dp) {
    Column(Modifier.semantics { contentDescription = "Loading" }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(count) { SkeletonBlock(null, rowHeight, radius = 20.dp) }
    }
}
