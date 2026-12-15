package com.tobirama.terrarium.ui.streak

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tobirama.terrarium.domain.DayKind
import com.tobirama.terrarium.domain.Reward
import com.tobirama.terrarium.domain.StreakRules
import com.tobirama.terrarium.ui.components.ChunkyButton
import com.tobirama.terrarium.ui.components.CircleIconButton
import com.tobirama.terrarium.ui.components.Icons
import com.tobirama.terrarium.ui.garden.rememberFrameClock
import com.tobirama.terrarium.ui.garden.rememberReduceMotion
import com.tobirama.terrarium.ui.pixel.ComposeSink
import com.tobirama.terrarium.ui.pixel.PixelSink
import com.tobirama.terrarium.ui.pixel.px
import com.tobirama.terrarium.ui.theme.Doto
import com.tobirama.terrarium.ui.theme.Inter
import com.tobirama.terrarium.ui.theme.Pixelify
import com.tobirama.terrarium.ui.theme.Terrarium
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

private typealias Art = PixelSink.() -> Unit

private fun PixelSink.rs(c: Long, vararg xywh: Int) = xywh.toList().chunked(4).forEach { (x, y, w, h) -> rect(x, y, w, h, px(c)) }

private val FREEZE: Art = { rs(0xFF4FB8E0, 3, 0, 1, 7, 0, 3, 7, 1, 1, 1, 1, 1, 5, 1, 1, 1, 1, 5, 1, 1, 5, 5, 1, 1) }
private val SPROUT: Art = { rs(0xFF2F7D4A, 3, 3, 2, 5); rs(0xFF5FCB71, 2, 0, 4, 3, 0, 4, 3, 1, 5, 5, 3, 1) }
private fun trophy(gold: Long): Art = { rs(gold, 1, 0, 6, 1, 0, 1, 8, 2, 1, 3, 6, 1, 2, 4, 4, 1, 3, 5, 2, 1, 2, 6, 4, 2) }

/** Creature head-and-body base shared by the Scarf, Glasses and Crown icons (28 grid). */
private fun PixelSink.critter(earY: Int = 2, bodyY: Int = 10, bodyH: Int = 10) {
    rs(0xFF4B44A0, 8, 23, 4, 3, 16, 23, 4, 3)
    rs(0xFF7F77DD, 5, earY, 4, 8, 19, earY, 4, 8, 8, earY + 5, 12, 3, 5, bodyY, 18, bodyH)
    rs(0xFF6A62C8, 7, bodyY + bodyH, 14, 23 - bodyY - bodyH)
}

/** Board icons per reward, with their grid size and tile background. */
private fun rewardArt(r: Reward, night: Boolean): Triple<Int, Long, Art> {
    val tile = if (night) 0xFF241D45 else 0xFFEFEAFF
    return when (r) {
        Reward.STARS -> Triple(14, 0xFF14122E) { rs(0xFFEDE9FF, 2, 2, 1, 1, 6, 1, 1, 1, 4, 6, 1, 1, 2, 10, 1, 1, 7, 11, 1, 1, 12, 10, 1, 1, 10, 3, 3, 1, 9, 4, 4, 3, 10, 7, 3, 1) }
        Reward.SCARF -> Triple(28, tile) { critter(); rs(0xFF1A1440, 9, 12, 2, 3, 17, 12, 2, 3, 12, 16, 4, 1, 11, 15, 1, 1, 16, 15, 1, 1); rs(0xFFE5484D, 5, 17, 18, 2, 17, 19, 3, 5) }
        Reward.GLASSES -> Triple(28, tile) { critter(); rs(0xFF1A1440, 7, 11, 6, 5, 15, 11, 6, 5, 13, 12, 2, 1, 12, 17, 4, 1); rs(0xFF7CCBF5, 8, 12, 4, 3, 16, 12, 4, 3) }
        Reward.CROWN -> Triple(28, tile) {
            critter(earY = 4, bodyY = 12, bodyH = 9)
            rs(0xFF1A1440, 9, 14, 2, 3, 17, 14, 2, 3, 12, 18, 4, 1)
            rs(0xFFF5C84B, 9, 6, 10, 3, 9, 3, 2, 3, 13, 1, 2, 5, 17, 3, 2, 3); rs(0xFFE5484D, 13, 7, 2, 1)
        }
        Reward.GOLD_RIM -> Triple(14, 0xFF14122E) { rs(0xFFF5C84B, 4, 1, 6, 1, 2, 2, 2, 1, 10, 2, 2, 1, 1, 3, 1, 2, 12, 3, 1, 2, 0, 5, 1, 7, 13, 5, 1, 7, 0, 12, 14, 1); rs(0xFF5FCB71, 6, 8, 2, 4, 4, 9, 2, 1) }
        Reward.AURA -> Triple(14, 0xFF2A2058) { rs(0xFF4B3C8F, 2, 2, 10, 10); rs(0xFF7F77DD, 4, 4, 6, 6); rs(0xFFFAC775, 6, 6, 2, 2) }
    }
}

@Composable
private fun Pixel(size: Dp, grid: Int, gridH: Int = grid, modifier: Modifier = Modifier, art: Art) {
    Canvas(modifier.size(size, size * gridH / grid).clearAndSetSemantics { }) { ComposeSink(this, this.size.width / grid).art() }
}

@Composable
fun StreakScreen(
    state: StreakState,
    night: Boolean,
    onToggleNight: () -> Unit,
    onCheckIn: () -> Unit,
    onConnect: () -> Unit,
    onShare: (String) -> Unit,
    viewing: String? = null,
) {
    val t = Terrarium.colors
    val s = state.summary
    val chip = if (t.isNight) Color(0xFF241D45) else Color(0xFFEFEAFF)
    val gold = if (t.isNight) 0xFFF5C84B else 0xFFC9971C
    val doneBg = if (t.isNight) Color(0xFF1F3D2B) else Color(0xFFDDF3E4)
    val freezeBg = if (t.isNight) Color(0xFF16384A) else Color(0xFFD8F2FC)

    Box(Modifier.fillMaxSize().background(t.bg)) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().height(64.dp).padding(start = 20.dp, end = 20.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Streak", Modifier.weight(1f).semantics { heading() }, fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, color = t.text)
                Box(
                    Modifier.height(32.dp).clip(RoundedCornerShape(16.dp)).border(1.dp, t.border, RoundedCornerShape(16.dp)).padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(if (state.sample) "Sample data" else "On this device", fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = t.muted) }
                Spacer(Modifier.width(8.dp))
                CircleIconButton(if (night) Icons.Moon else Icons.Sun, "Switch between day and night theme", onToggleNight)
            }
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 96.dp)) {
                // chips: streak, freezes, best
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatChip(chip, "${s.current}", "${s.current} day streak") { Pixel(16.dp, 16, 20) { flame(this, 0f) } }
                    StatChip(chip, "${s.freezesLeft} freeze", "${s.freezesLeft} streak freeze left") { Pixel(16.dp, 7, art = FREEZE) }
                    StatChip(chip, "Best ${s.best}", "Best streak ${s.best} days") { Pixel(16.dp, 8, art = trophy(gold)) }
                }

                // big flame card
                val next = s.next ?: Reward.AURA
                val toGo = (next.days - s.current).coerceAtLeast(0)
                Column(
                    Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(t.card)
                        .border(1.dp, t.border, RoundedCornerShape(24.dp)).padding(16.dp)
                        .semantics(mergeDescendants = true) { contentDescription = "${s.current} day streak. $toGo days to the ${next.short}." },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Box(Modifier.size(80.dp, 100.dp)) {
                            Box(Modifier.offset((-10).dp, (-6).dp).size(170.dp).background(Brush.radialGradient(listOf(Color(0x4DFF9A2E), Color.Transparent))))
                            val still = rememberReduceMotion()
                            val clock = rememberFrameClock(12, enabled = !still)
                            Canvas(Modifier.size(80.dp, 100.dp)) { flame(ComposeSink(this, size.width / 16f), if (still) 0f else clock.floatValue) }
                        }
                        Column {
                            Text("${s.current}", fontFamily = Doto, fontWeight = FontWeight.Bold, fontSize = 84.sp, lineHeight = 88.sp, color = t.text)
                            Text("day streak", fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 24.sp, color = t.text)
                        }
                    }
                    Row(Modifier.padding(top = 14.dp)) {
                        Text(if (s.next == null) "Every reward collected" else "$toGo ${if (toGo == 1) "day" else "days"} to the ${next.short}", Modifier.weight(1f), fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = t.text2)
                        Text("${s.current} / ${next.days}", fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = t.muted)
                    }
                    Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(chip).border(1.dp, t.border, RoundedCornerShape(5.dp))) {
                        Box(Modifier.fillMaxWidth((s.current.toFloat() / next.days).coerceIn(0f, 1f)).height(10.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFFFF9A2E)))
                    }
                }

                // this week
                Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("This week", Modifier.weight(1f).semantics { heading() }, fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, color = t.text)
                    s.frozen.filter { !it.isBefore(state.today.minusDays(6)) }.maxOrNull()?.let { d ->
                        Row(
                            Modifier.height(28.dp).clip(RoundedCornerShape(14.dp)).background(chip).padding(start = 8.dp, end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Pixel(12.dp, 7, art = FREEZE)
                            Text("Freeze saved ${d.month.getDisplayName(TextStyle.SHORT, Locale.UK)} ${d.dayOfMonth}", fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = t.text2)
                        }
                    }
                }
                Row(Modifier.padding(top = 10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (6 downTo 0).map { state.today.minusDays(it.toLong()) }.forEach { d ->
                        val kind = StreakRules.kindOf(d, state.today, s, state.record.dates)
                        val isToday = d == state.today
                        val spoken = when (kind) { DayKind.DONE -> "checked in"; DayKind.FREEZE -> "saved by a freeze"; DayKind.TODAY_PENDING -> "today, not checked in yet"; else -> "no check-in" }
                        Column(
                            Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = "${d.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.UK)} ${d.dayOfMonth}, $spoken" },
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.UK), fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = if (isToday) t.text else t.muted)
                            Box(
                                Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp))
                                    .background(when (kind) { DayKind.DONE -> doneBg; DayKind.FREEZE -> freezeBg; else -> t.card })
                                    .border(if (isToday) 2.dp else 1.dp, if (isToday) t.accent else t.border, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                when (kind) {
                                    DayKind.DONE -> Pixel(24.dp, 8, art = SPROUT)
                                    DayKind.FREEZE -> Pixel(22.dp, 7, art = FREEZE)
                                    DayKind.TODAY_PENDING -> Box(Modifier.size(5.dp).background(t.accent))
                                    else -> Unit
                                }
                            }
                            Text("${d.dayOfMonth}", fontFamily = Inter, fontSize = 12.sp, color = if (isToday) t.text else t.muted)
                        }
                    }
                }

                CheckInCard(state, chip, gold, onCheckIn, onConnect, onShare, viewing)
                MonthCard(state, chip, doneBg = t.gain, freezeBg = Color(0xFF6FD3F5))
                CollectionCard(s.best, s.next, chip, t.isNight)
            }
        }
    }
}

@Composable
private fun StatChip(chip: Color, text: String, spoken: String, icon: @Composable () -> Unit) {
    val t = Terrarium.colors
    Row(
        Modifier.height(32.dp).clip(RoundedCornerShape(16.dp)).background(chip).border(1.dp, t.border, RoundedCornerShape(16.dp))
            .padding(start = 8.dp, end = 12.dp).semantics(mergeDescendants = true) { contentDescription = spoken },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        icon()
        Text(text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = t.text)
    }
}

/** Board flame (16x20): the inner flame bobs 1 px on a 0.7 s step; static under reduce motion. */
private fun flame(s: PixelSink, t: Float) {
    s.rs(0xFFE5484D, 7, 0, 2, 2, 6, 2, 4, 2, 5, 4, 5, 2, 4, 6, 7, 2, 3, 8, 10, 2, 2, 10, 12, 6, 3, 16, 10, 2, 5, 18, 6, 2)
    val bob = if ((t % .7f) < .35f) 0 else -1
    val inner = com.tobirama.terrarium.ui.pixel.OffsetSink(s, 0f, bob.toFloat())
    inner.rs(0xFFFF9A2E, 6, 6, 3, 2, 5, 8, 6, 2, 4, 10, 8, 2, 4, 12, 8, 4, 5, 16, 6, 2, 6, 18, 4, 2)
    inner.rs(0xFFFFD84D, 7, 10, 2, 2, 6, 12, 4, 4, 6, 16, 4, 2)
    s.rs(0xFF7A1F10, 6, 13, 1, 2, 9, 13, 1, 2)
}

@Composable
private fun CheckInCard(state: StreakState, chip: Color, gold: Long, onCheckIn: () -> Unit, onConnect: () -> Unit, onShare: (String) -> Unit, viewing: String?) {
    val t = Terrarium.colors
    val s = state.summary
    // Not clipped, so the CHECKED IN stamp can sit over the card's top edge as on the board.
    Box(
        Modifier.padding(top = 24.dp).fillMaxWidth().background(t.card, RoundedCornerShape(24.dp))
            .border(1.dp, t.border, RoundedCornerShape(24.dp)).padding(16.dp),
    ) {
        Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }) {
            when {
                viewing != null -> {
                    // Read-only view of someone's wallet: nothing can be signed for it.
                    ChunkyButton("Check in today", {}, Modifier.fillMaxWidth(), fill = t.border, edge = t.border, textColor = t.muted, height = 48.dp)
                    Caption("Check-ins are off while viewing ${com.tobirama.terrarium.data.ViewedWallet.short(viewing)}: only the wallet's owner can sign.")
                }
                state.signing -> {
                    Row(
                        Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(16.dp)).background(chip).border(1.dp, t.accent, RoundedCornerShape(16.dp)),
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(6.dp).background(t.accent)); Spacer(Modifier.width(6.dp))
                        Box(Modifier.size(6.dp).background(Color(0xFF9A93EC))); Spacer(Modifier.width(6.dp))
                        Box(Modifier.size(6.dp).background(t.muted)); Spacer(Modifier.width(10.dp))
                        Text("Waiting for your wallet", fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = t.text)
                    }
                    Caption("Approve in your wallet app.")
                }
                s.checkedInToday -> {
                    val sig = state.justSigned ?: state.record.lastSignature
                    ChunkyButton("Share", { onShare("Day ${s.current} of my Terrarium streak. A free signed check-in, nothing sent or spent.") }, Modifier.fillMaxWidth(), fill = t.text, edge = t.muted, textColor = t.bg, height = 48.dp)
                    Caption(sig?.let { "Signature ${it.take(4)}…${it.takeLast(4)}" } ?: "Checked in today")
                }
                state.sample -> {
                    ChunkyButton("Connect to check in", onConnect, Modifier.fillMaxWidth(), height = 48.dp)
                    Caption("Free signed message. Nothing is sent or spent.")
                }
                else -> {
                    ChunkyButton("Check in today", onCheckIn, Modifier.fillMaxWidth(), height = 48.dp)
                    Caption(state.error ?: "Free signed message. Nothing is sent or spent.")
                }
            }
        }
        if (s.checkedInToday && !state.signing) {
            Text(
                "CHECKED IN",
                Modifier.align(Alignment.TopEnd).offset(y = (-30).dp).rotate(-6f).clip(RoundedCornerShape(6.dp)).background(t.card)
                    .border(3.dp, Color(gold), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 1.dp),
                fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, letterSpacing = 1.sp, color = Color(gold),
            )
        }
    }
}

@Composable
private fun Caption(text: String) {
    Text(text, Modifier.fillMaxWidth().padding(top = 12.dp), fontFamily = Inter, fontSize = 12.sp, color = Terrarium.colors.muted, textAlign = TextAlign.Center)
}

@Composable
private fun MonthCard(state: StreakState, chip: Color, doneBg: Color, freezeBg: Color) {
    val t = Terrarium.colors
    val today = state.today
    val first = today.withDayOfMonth(1)
    val lead = first.dayOfWeek.value - DayOfWeek.MONDAY.value
    val days = today.lengthOfMonth()
    val count = state.record.dates.count { it.year == today.year && it.month == today.month }
    Column(
        Modifier.padding(top = 16.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(t.card)
            .border(1.dp, t.border, RoundedCornerShape(24.dp)).padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("${today.month.getDisplayName(TextStyle.FULL, Locale.UK)} ${today.year}", Modifier.weight(1f).semantics { heading() }, fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, color = t.text)
            Text("$count check-ins", fontFamily = Inter, fontSize = 12.sp, color = t.muted)
        }
        Row(Modifier.padding(top = 10.dp)) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach {
                Text(it, Modifier.weight(1f), fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = t.muted, textAlign = TextAlign.Center)
            }
        }
        val cells = List(lead) { null } + (1..days).map { first.withDayOfMonth(it) }
        cells.chunked(7).forEach { week ->
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (0 until 7).forEach { i ->
                    val d = week.getOrNull(i)
                    if (d == null) { Spacer(Modifier.weight(1f).height(34.dp)); return@forEach }
                    val kind = StreakRules.kindOf(d, today, state.summary, state.record.dates)
                    val (bg, fg, border) = when (kind) {
                        DayKind.DONE -> Triple(doneBg, if (t.isNight) Color(0xFF0E0B1A) else Color.White, null)
                        DayKind.FREEZE -> Triple(freezeBg, Color(0xFF0E0B1A), null)
                        DayKind.TODAY_PENDING -> Triple(Color.Transparent, t.text, t.accent)
                        DayKind.MISSED -> Triple(chip, t.muted, null)
                        DayKind.FUTURE -> Triple(Color.Transparent, t.muted, t.border)
                    }
                    Box(
                        Modifier.weight(1f).height(34.dp).clip(RoundedCornerShape(8.dp)).background(bg)
                            .then(if (border != null) Modifier.border(if (d == today) 2.dp else 1.dp, border, RoundedCornerShape(8.dp)) else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${d.dayOfMonth}", fontFamily = Inter, fontWeight = if (kind == DayKind.DONE || d == today) FontWeight.SemiBold else FontWeight.Normal, fontSize = 13.sp, color = fg)
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionCard(best: Int, next: Reward?, chip: Color, night: Boolean) {
    val t = Terrarium.colors
    Column(
        Modifier.padding(top = 16.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(t.card)
            .border(1.dp, t.border, RoundedCornerShape(24.dp)).padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("Collection", Modifier.weight(1f).semantics { heading() }, fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, color = t.text)
            Text("${Reward.entries.count { best >= it.days }} of ${Reward.entries.size}", fontFamily = Inter, fontSize = 12.sp, color = t.muted)
        }
        Reward.entries.chunked(3).forEach { row ->
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { r ->
                    val owned = best >= r.days
                    val isNext = !owned && r == next
                    val (grid, tile, art) = rewardArt(r, night)
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(if (isNext) chip else t.card)
                            .border(if (isNext) 2.dp else 1.dp, when { isNext -> t.accent; owned -> t.gain; else -> t.border }, RoundedCornerShape(18.dp))
                            .semantics(mergeDescendants = true) { contentDescription = "${r.title}, ${if (owned) "owned" else "unlocks at a ${r.days} day streak"}" },
                    ) {
                        Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(Color(tile)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Canvas(Modifier.size(48.dp).clearAndSetSemantics { }) {
                                    ComposeSink(this, size.width / grid).art()
                                }
                                if (!(owned || isNext)) Box(Modifier.size(48.dp).background(t.card.copy(alpha = .6f)))
                            }
                            Text(r.title, Modifier.padding(top = 4.dp), fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = t.text)
                            Text(
                                if (owned) "Owned" else "Day ${r.days}", fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 12.sp,
                                color = when { owned -> t.gain; isNext -> t.accent; else -> t.muted },
                            )
                        }
                        if (!owned) {
                            Box(
                                Modifier.align(Alignment.TopEnd).padding(8.dp).size(22.dp).clip(CircleShape).background(chip),
                                contentAlignment = Alignment.Center,
                            ) { Box(Modifier.size(8.dp, 7.dp).background(t.text2)) }
                        }
                    }
                }
            }
        }
    }
}
