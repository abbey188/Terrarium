package com.tobirama.terrarium.ui.discover

import com.tobirama.terrarium.ui.components.navBottomPadding

import com.tobirama.terrarium.ui.components.CoinGeckoAttribution

import com.tobirama.terrarium.data.DataLabels
import com.tobirama.terrarium.ui.components.SampleLabel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tobirama.terrarium.data.PlantedSeed
import com.tobirama.terrarium.data.Seed
import com.tobirama.terrarium.data.Source
import com.tobirama.terrarium.domain.RiskSignals
import com.tobirama.terrarium.ui.components.ChunkyButton
import com.tobirama.terrarium.ui.components.CircleIconButton
import com.tobirama.terrarium.ui.components.Icons
import com.tobirama.terrarium.ui.components.MarkTile
import com.tobirama.terrarium.ui.components.DataIssue
import com.tobirama.terrarium.ui.components.SkeletonRows
import com.tobirama.terrarium.ui.components.StatusBanner
import com.tobirama.terrarium.ui.garden.TokenMarks
import com.tobirama.terrarium.ui.theme.Brand
import com.tobirama.terrarium.ui.theme.Doto
import com.tobirama.terrarium.ui.theme.Inter
import com.tobirama.terrarium.ui.theme.Pixelify
import com.tobirama.terrarium.ui.theme.Terrarium
import java.time.Duration
import java.time.Instant
import java.util.Locale
import kotlin.math.abs

/** Below this GT Score a seed gets the warning line (same weed threshold as the garden). */
const val SEED_GT_WARN = 50

private enum class Filter(val label: String) { TRENDING("Trending"), NEW("New"), HEALTHY("Healthy only") }

@Composable
private fun chipColor() = if (Terrarium.colors.isNight) Color(0xFF241D45) else Color(0xFFEFEAFF)

@Composable
private fun amber() = if (Terrarium.colors.isNight) Brand.Warn else Color(0xFF9A5B00)

@Composable
private fun gtColor(gt: Int?): Color {
    val t = Terrarium.colors
    return when {
        gt == null -> t.muted
        gt >= RiskSignals.HEALTHY_GT -> t.gain
        gt >= RiskSignals.CAREFUL_GT -> amber()
        else -> t.loss
    }
}

private fun pctText(v: Double): String {
    // Three-digit moves drop the decimal so "+284%" fits the 64 dp column.
    val r = String.format(Locale.US, if (abs(v) >= 100) "%.0f" else "%.1f", abs(v))
    return when { r == "0.0" -> "0.0%"; v > 0 -> "+$r%"; else -> "−$r%" }
}

private fun ageOf(iso: String?, now: Instant = Instant.now()): String {
    val at = iso?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: return "new"
    val h = Duration.between(at, now).toHours()
    return when { h < 1 -> "<1h old"; h < 48 -> "${h}h old"; h < 24 * 365 -> "${h / 24}d old"; else -> "${h / (24 * 365)}y old" }
}

private fun plantedAgo(iso: String, now: Instant = Instant.now()): String {
    val at = runCatching { Instant.parse(iso) }.getOrNull() ?: return "planted"
    val d = Duration.between(at, now)
    return when {
        d.toMinutes() < 60 -> "Just planted"
        d.toHours() < 24 -> "planted ${d.toHours()}h ago"
        d.toDays() == 1L -> "planted 1 day ago"
        else -> "planted ${d.toDays()} days ago"
    }
}

@Composable
fun DiscoverScreen(
    state: DiscoverState,
    night: Boolean,
    onToggleNight: () -> Unit,
    onPlant: (Seed) -> Unit,
    onRefresh: () -> Unit,
) {
    val t = Terrarium.colors
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val uri = LocalUriHandler.current

    Box(
        Modifier.fillMaxSize().background(t.bg),
    ) {
        Box(
            Modifier.padding(start = 35.dp).size(320.dp, 300.dp).background(
                Brush.radialGradient(listOf(t.glow, Color.Transparent), radius = 330f * 1.0f),
            ),
        )
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().height(64.dp).padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Discover", Modifier.weight(1f), fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 32.sp, color = t.text)
            }
            Text(
                "Plant a seed to watch a token. It's free, and nothing is bought.",
                Modifier.padding(start = 20.dp, end = 20.dp, bottom = 10.dp),
                fontFamily = Inter, fontSize = 13.sp, color = t.muted,
            )

            // Discover | Seeds (count)
            Row(
                Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(44.dp).clip(RoundedCornerShape(16.dp))
                    .background(chipColor()).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf("Discover", "Seeds").forEachIndexed { i, label ->
                    val on = i == tab
                    Row(
                        Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(12.dp))
                            .background(if (on) t.accent else Color.Transparent)
                            .semantics { selected = on }.clickable(role = Role.Tab) { tab = i },
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(label, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = if (on) Color.White else t.text2)
                        if (i == 1) {
                            Spacer(Modifier.width(8.dp))
                            Box(
                                Modifier.height(20.dp).clip(RoundedCornerShape(10.dp))
                                    .background(if (on) Color.White.copy(alpha = .25f) else t.accent.copy(alpha = .18f)).padding(horizontal = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) { Text("${state.planted.size}", fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = if (on) Color.White else t.accent) }
                        }
                    }
                }
            }

            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = navBottomPadding()),
            ) {
                // Always real data: the last list fetched on this device when offline, else an error with Retry.
                state.cachedAt?.let { at ->
                    val time = runCatching {
                        java.time.format.DateTimeFormatter.ofPattern("HH:mm").format(Instant.parse(at).atZone(java.time.ZoneId.systemDefault()))
                    }.getOrDefault("earlier")
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Couldn't refresh. Showing Discover from $time.", Modifier.weight(1f), fontFamily = Inter, fontSize = 12.sp, color = t.muted)
                        Text(
                            "Retry", Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onRefresh).padding(8.dp),
                            fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = t.accent,
                        )
                    }
                }
                if (tab == 0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Filter.entries.forEachIndexed { i, f ->
                            val on = i == filter
                            Box(
                                Modifier.height(44.dp).semantics { selected = on }.clickable(role = Role.Button) { filter = i }.padding(end = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    Modifier.height(32.dp).clip(RoundedCornerShape(16.dp)).background(if (on) t.accent else Color.Transparent)
                                        .border(1.dp, if (on) t.accent else t.border, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center,
                                ) { Text(f.label, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = if (on) Color.White else t.text2) }
                            }
                        }
                    }
                    val list = when (Filter.entries[filter]) {
                        Filter.TRENDING -> state.seeds.filter { !it.isNew }.sortedByDescending { it.volume24hUsd ?: 0.0 }
                        Filter.NEW -> state.seeds.filter { it.isNew }.sortedByDescending { it.poolCreatedAt ?: "" }
                        Filter.HEALTHY -> state.seeds.filter { (it.gtScore ?: 0) >= RiskSignals.HEALTHY_GT && !it.isHoneypot }.sortedByDescending { it.gtScore ?: 0 }
                    }
                    if (state.failed && state.seeds.isEmpty() && !state.loading) {
                        Column(Modifier.fillMaxWidth().padding(vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Couldn't load Discover.", fontFamily = Inter, fontSize = 14.sp, color = t.muted)
                            Text(
                                "Retry", Modifier.padding(top = 4.dp).clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onRefresh).padding(10.dp),
                                fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = t.accent,
                            )
                        }
                    } else if (state.loading && state.seeds.isEmpty()) Column(Modifier.padding(top = 4.dp)) { SkeletonRows(3, rowHeight = 132.dp) }
                    else if (list.isEmpty()) Empty("Nothing to plant here right now.")
                    Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        list.forEach { s -> SeedCard(s, planted = state.planted.any { it.mint == s.mint }) { onPlant(s) } }
                    }
                } else {
                    if (state.planted.isEmpty()) Empty("No seeds yet. Plant one from Discover.")
                    val ranked = state.planted.sortedByDescending { it.gainPct }
                    ranked.firstOrNull()?.let { SeedReport(it, state.seeds.firstOrNull { s -> s.mint == it.mint }) }
                    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ranked.drop(1).forEach { p -> PlantedRow(p, state.seeds.firstOrNull { it.mint == p.mint }) }
                    }
                }
                CoinGeckoAttribution()
            }
        }
    }
}

@Composable
private fun Empty(text: String) {
    Text(
        text, Modifier.fillMaxWidth().padding(vertical = 28.dp), fontFamily = Inter, fontSize = 14.sp,
        color = Terrarium.colors.muted, textAlign = TextAlign.Center,
    )
}

@Composable
private fun SmallChip(text: String, color: Color = Terrarium.colors.muted) {
    Box(
        Modifier.height(20.dp).clip(RoundedCornerShape(10.dp)).background(chipColor()).padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontFamily = Inter, fontSize = 12.sp, color = color, maxLines = 1) }
}

@Composable
private fun SeedCard(s: Seed, planted: Boolean, onPlant: () -> Unit) {
    val t = Terrarium.colors
    val move = s.change24h ?: 0.0
    val moveColor = if (move >= 0) t.gain else t.loss
    val low = s.isHoneypot || (s.gtScore != null && s.gtScore < SEED_GT_WARN)
    val liq = s.liquidityUsd?.let { RiskSignals.compactUsd(it) } ?: "--"
    val desc = "${s.symbol}, ${ageOf(s.poolCreatedAt)}, liquidity $liq, GT Score ${s.gtScore ?: "unknown"}, ${pctText(move)} in 24 hours" +
        if (low) ", low GT Score, risk signal" else ""
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(t.card)
            .border(1.dp, if (low) amber().copy(alpha = .45f) else t.border, RoundedCornerShape(20.dp)).padding(14.dp),
    ) {
        Row(
            Modifier.semantics(mergeDescendants = true) { contentDescription = desc },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MarkTile(TokenMarks.forSymbol(s.symbol, mint = s.mint), tile = 40.dp, markSize = 32.dp)
            Column(Modifier.weight(1f)) {
                Text(s.symbol, fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 24.sp, color = t.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallChip(ageOf(s.poolCreatedAt))
                    SmallChip("Liq $liq", if ((s.liquidityUsd ?: 0.0) < 50_000) amber() else t.muted)
                }
            }
            GtRing(s.gtScore)
        }
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.widthIn(min = 64.dp)) {
                Text(pctText(move), fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp, color = moveColor, maxLines = 1)
                Text("24h", fontFamily = Inter, fontSize = 12.sp, color = t.muted)
            }
            Spark(s.spark, moveColor, Modifier.weight(1f).height(36.dp))
            ChunkyButton(
                if (planted) "Planted" else "Plant seed", onPlant, Modifier.width(112.dp),
                fill = if (planted) chipColor() else t.accent, edge = if (planted) t.border else t.accentDark,
                textColor = if (planted) t.gain else Color.White, height = 40.dp,
            )
        }
        if (low) {
            Row(
                Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Brand.Warn.copy(alpha = .14f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (s.isHoneypot) "Flagged as a honeypot · risk signal, not advice"
                    else "Low GT Score (${s.gtScore}) · risk signal, not advice",
                    fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = amber(),
                )
            }
        } else if (s.gtScore == null) {
            Text("No GT Score yet", Modifier.padding(top = 8.dp), fontFamily = Inter, fontSize = 12.sp, color = t.muted)
        }
    }
}

/** 44 dp ring (board: r16 in a 40 box, 4 stroke) with the score in the middle. */
@Composable
private fun GtRing(gt: Int?) {
    val t = Terrarium.colors
    val c = gtColor(gt)
    Box(Modifier.size(44.dp).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(44.dp)) {
            val s = size.width / 40f
            val r = 16 * s; val tl = Offset(center.x - r, center.y - r); val sz = Size(r * 2, r * 2)
            drawArc(t.border, 0f, 360f, false, tl, sz, style = Stroke(4 * s))
            if (gt != null) drawArc(c, -90f, 360f * gt / 100f, false, tl, sz, style = Stroke(4 * s))
        }
        Text(gt?.toString() ?: "?", fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = t.text)
    }
}

@Composable
private fun Spark(points: List<Double>, color: Color, modifier: Modifier, padDp: Dp = 5.dp, dot: Boolean = false) {
    Canvas(modifier.clearAndSetSemantics { }) {
        if (points.size < 2) return@Canvas
        val pad = padDp.toPx()
        val lo = points.min(); val hi = points.max(); val rng = (hi - lo).takeIf { it > 0 } ?: 1.0
        val pts = points.mapIndexed { i, v ->
            Offset(pad + i * (size.width - 2 * pad) / (points.size - 1), (pad + (hi - v) / rng * (size.height - 2 * pad)).toFloat())
        }
        val line = Path().apply { pts.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
        val area = Path().apply { addPath(line); lineTo(size.width - pad, size.height); lineTo(pad, size.height); close() }
        drawPath(area, color.copy(alpha = .16f))
        drawPath(line, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        if (dot) {
            drawCircle(color.copy(alpha = .25f), 7.dp.toPx(), pts.last())
            drawCircle(color, 3.5.dp.toPx(), pts.last())
        }
    }
}

/** Line for a planted seed: its market spark from planting on, or a straight plant-to-now line. */
private fun seedLine(p: PlantedSeed, s: Seed?): List<Double> {
    if (abs(p.gainPct) < 0.05) return listOf(1.0, 1.0) // nothing has moved since planting yet
    val spark = s?.spark.orEmpty()
    // Use the market line only when it points the same way as the since-planted result.
    val agrees = spark.size > 1 && (spark.last() >= spark.first()) == (p.gainPct >= 0)
    return if (agrees) spark.map { it.coerceAtLeast(0.0) } else listOf(p.priceAtPlant, p.lastPrice)
}

@Composable
private fun SeedReport(p: PlantedSeed, s: Seed?) {
    val t = Terrarium.colors
    val gt = s?.gtScore ?: p.gtScore
    val color = if (p.gainPct >= 0) t.gain else t.loss
    val verdict = RiskSignals.verdict(gt, s?.isHoneypot == true)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(t.card).border(1.dp, t.border, RoundedCornerShape(20.dp))
            .padding(16.dp).semantics(mergeDescendants = true) {
                contentDescription = "Seed report: ${p.symbol}, ${plantedAgo(p.plantedAt)}, ${pctText(p.gainPct)} since planted, GT Score ${gt ?: "unknown"}"
            },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Seed report", Modifier.weight(1f), fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = t.text2)
            Box(
                Modifier.height(24.dp).clip(RoundedCornerShape(12.dp)).background(chipColor()).padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) { Text("${verdict.label} · GT ${gt ?: "?"}", fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = gtColor(gt)) }
        }
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MarkTile(TokenMarks.forSymbol(p.symbol, mint = p.mint), tile = 40.dp, markSize = 32.dp)
            Column(Modifier.weight(1f)) {
                Text(p.symbol, fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 24.sp, color = t.text)
                Text(plantedAgo(p.plantedAt), fontFamily = Inter, fontSize = 12.sp, color = t.muted)
            }
        }
        Text(pctText(p.gainPct).replace(".0%", "%"), Modifier.padding(top = 12.dp), fontFamily = Doto, fontWeight = FontWeight.Bold, fontSize = 52.sp, lineHeight = 56.sp, color = color)
        Text("since planted", fontFamily = Inter, fontSize = 12.sp, color = t.muted)
        Spark(seedLine(p, s), color, Modifier.padding(top = 8.dp).fillMaxWidth().height(90.dp), dot = true)
    }
}

@Composable
private fun PlantedRow(p: PlantedSeed, s: Seed?) {
    val t = Terrarium.colors
    val flat = abs(p.gainPct) < 0.05
    val color = when { flat -> t.muted; p.gainPct > 0 -> t.gain; else -> t.loss }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(t.card).border(1.dp, t.border, RoundedCornerShape(20.dp))
            .padding(14.dp).semantics(mergeDescendants = true) { contentDescription = "${p.symbol}, ${plantedAgo(p.plantedAt)}, ${pctText(p.gainPct)}" },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MarkTile(TokenMarks.forSymbol(p.symbol, mint = p.mint), tile = 40.dp, markSize = 32.dp)
        Column(Modifier.weight(1f)) {
            Text(p.symbol, fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 24.sp, color = t.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(plantedAgo(p.plantedAt), fontFamily = Inter, fontSize = 12.sp, color = t.muted)
        }
        Spark(if (flat) listOf(1.0, 1.0) else seedLine(p, s), color, Modifier.size(80.dp, 36.dp))
        Text(
            pctText(p.gainPct).replace(".0%", "%"), Modifier.width(56.dp), fontFamily = Inter, fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp, color = color, textAlign = TextAlign.End, maxLines = 1,
        )
    }
}
