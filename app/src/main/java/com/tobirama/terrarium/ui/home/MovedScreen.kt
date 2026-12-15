package com.tobirama.terrarium.ui.home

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tobirama.terrarium.data.PortfolioSnapshot
import com.tobirama.terrarium.data.TokenDetail
import com.tobirama.terrarium.domain.MovePeriod
import com.tobirama.terrarium.domain.MoveRow
import com.tobirama.terrarium.domain.Movers
import com.tobirama.terrarium.ui.components.ChunkyButton
import com.tobirama.terrarium.ui.components.CircleIconButton
import com.tobirama.terrarium.ui.components.Icons
import com.tobirama.terrarium.ui.components.MarkTile
import com.tobirama.terrarium.ui.components.Segmented
import com.tobirama.terrarium.ui.creature.CreatureLook
import com.tobirama.terrarium.ui.creature.drawCreature
import com.tobirama.terrarium.ui.garden.TokenMark
import com.tobirama.terrarium.ui.garden.TokenMarks
import com.tobirama.terrarium.ui.pixel.ComposeSink
import com.tobirama.terrarium.ui.theme.Doto
import com.tobirama.terrarium.ui.theme.Inter
import com.tobirama.terrarium.ui.theme.Pixelify
import com.tobirama.terrarium.ui.theme.Terrarium
import java.util.Locale
import kotlin.math.abs

private fun signed(v: Double, digits: Int): String {
    val a = String.format(Locale.US, "%.${digits}f", abs(v))
    return when { a.toDouble() == 0.0 -> a; v > 0 -> "+$a"; else -> "−$a" }
}

/** What moved (docs/design/Moved.dc.html): per-token contribution = share x move, by period. */
@Composable
fun MovedScreen(
    snap: PortfolioSnapshot,
    details: Map<String, TokenDetail>,
    look: CreatureLook,
    night: Boolean,
    onToggleNight: () -> Unit,
    onBack: () -> Unit,
    onNeedDetails: (List<String>) -> Unit,
) {
    val t = Terrarium.colors
    var periodIndex by rememberSaveable { mutableIntStateOf(0) }
    val period = MovePeriod.entries[periodIndex]
    var sel by rememberSaveable { mutableStateOf<String?>(null) }
    var whatIf by rememberSaveable { mutableStateOf(false) }

    // Week and month need each token's price history (already there in sample mode).
    LaunchedEffect(period) { if (period.chart != null) onNeedDetails(snap.tokens.filter { !it.stable }.map { it.mint }) }

    val rows = Movers.rows(snap, details, period)
    val selected = rows.firstOrNull { it.key == sel } ?: rows.firstOrNull()
    // Rows are exact (valueNow x c / (1 + c)), so their sum is the wallet's change for the period.
    val (pct, usd) = Movers.total(snap, rows)
    val maxPts = rows.maxOfOrNull { abs(it.pts) }?.takeIf { it > 0 } ?: 1.0
    val heroColor = when { abs(usd) < 0.005 -> t.text2; usd > 0 -> t.gain; else -> t.loss }

    Box(Modifier.fillMaxSize().background(t.bg)) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().height(64.dp).padding(start = 12.dp, end = 16.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier.height(44.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClickLabel = "Back to Home", onClick = onBack).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Back, null, Modifier.size(20.dp), tint = t.text2)
                    Text("What moved", fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, color = t.text)
                }
                Spacer(Modifier.weight(1f))
                CircleIconButton(if (night) Icons.Moon else Icons.Sun, "Switch between day and night theme", onToggleNight)
            }
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 100.dp)) {
                Segmented(MovePeriod.entries.map { it.label }, periodIndex, { periodIndex = it }, Modifier.fillMaxWidth(), itemHeight = 40.dp, fill = true)

                // hero
                Row(
                    Modifier.padding(top = 16.dp).fillMaxWidth().semantics(mergeDescendants = true) { },
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            (if (usd >= 0) "+" else "−") + "$" + String.format(Locale.US, "%,.2f", abs(usd)),
                            fontFamily = Doto, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 50.sp, color = heroColor,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.clip(RoundedCornerShape(10.dp)).background(heroColor.copy(alpha = .14f)).padding(horizontal = 8.dp, vertical = 2.dp)) {
                                Text(signed(pct, 1) + "%", fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = heroColor)
                            }
                            Text(period.since, fontFamily = Inter, fontSize = 13.sp, color = t.muted)
                        }
                    }
                }

                // creature speaks about the selected row
                Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Canvas(Modifier.size(56.dp, 64.dp).clearAndSetSemantics { }) { drawCreature(ComposeSink(this, size.width / 40f), look, 0f, still = true) }
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(t.card).border(2.dp, t.accent, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    ) { Text(Movers.speech(selected), fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp, color = t.text) }
                }

                Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    rows.forEach { r -> MoveRowItem(r, r == selected, maxPts) { sel = r.key } }
                }

                if (selected != null) {
                    ChunkyButton("What if?", { whatIf = true }, Modifier.padding(top = 12.dp).fillMaxWidth(), height = 48.dp)
                }
                Text("Data provided by CoinGecko", Modifier.padding(top = 14.dp), fontFamily = Inter, fontSize = 12.sp, color = t.muted)
            }
        }
    }
    if (whatIf && selected != null) WhatIfSheet(snap, selected) { whatIf = false }
}

private fun markFor(r: MoveRow): TokenMark = if (r.key == Movers.SMALL_KEY) TokenMarks.SMALL else TokenMarks.forSymbol(r.symbol, r.risky)

@Composable
private fun MoveRowItem(r: MoveRow, picked: Boolean, maxPts: Double, onPick: () -> Unit) {
    val t = Terrarium.colors
    val dir = when { r.move == null || abs(r.move) < 0.005 -> 0; r.move > 0 -> 1; else -> -1 }
    val barColor = when (dir) { 1 -> Color(0xFF5FCB71); -1 -> Color(0xFFE8893A); else -> Color(0xFF4CC2FF) }
    val amtColor = when (dir) { 1 -> t.gain; -1 -> t.loss; else -> t.text2 }
    val mv = when { r.move == null -> "no history yet"; dir == 0 -> "flat"; dir > 0 -> "up ${String.format(Locale.US, "%.1f", abs(r.move))}%"; else -> "down ${String.format(Locale.US, "%.1f", abs(r.move))}%" }
    val sharePct = (r.share * 100).let { if (it >= 1) "${it.toInt()}%" else String.format(Locale.US, "%.1f%%", it) }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (picked) t.card else Color.Transparent)
            .border(2.dp, if (picked) t.accent else Color.Transparent, RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onPick)
            .semantics(mergeDescendants = true) {
                selected = picked
                stateDescription = "${r.name}, $sharePct of wallet, $mv, ${signed(r.pts, 2)} points"
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MarkTile(markFor(r), tile = 40.dp, markSize = 28.dp)
            Column(Modifier.weight(1f)) {
                Text(r.name, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = t.text)
                Text("$sharePct of wallet · $mv", fontFamily = Inter, fontSize = 12.sp, color = t.text2)
            }
            Text(signed(r.pts, 2) + " pts", fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = amtColor)
        }
        Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(t.border)) {
            Box(Modifier.fillMaxWidth((abs(r.pts) / maxPts).toFloat().coerceIn(.01f, 1f)).height(6.dp).clip(RoundedCornerShape(3.dp)).background(barColor))
        }
        if (picked && r.move != null) {
            Text(
                "$" + String.format(Locale.US, "%,.2f", r.valueNow) + " × ${String.format(Locale.US, "%.1f", r.move)} ÷ ${String.format(Locale.US, "%.1f", 100 + r.move)} = " +
                    (if (r.usd >= 0) "+$" else "−$") + String.format(Locale.US, "%,.2f", abs(r.usd)) + " (${signed(r.pts, 2)} pts)",
                Modifier.padding(top = 6.dp),
                fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = amtColor,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WhatIfSheet(snap: PortfolioSnapshot, row: MoveRow, onDismiss: () -> Unit) {
    val t = Terrarium.colors
    var wi by rememberSaveable(row.key) { mutableIntStateOf(0) }
    val (pts, usd) = Movers.whatIf(snap, row, wi)
    val color = when { wi > 0 -> t.gain; wi < 0 -> t.loss; else -> t.text2 }
    val sharePct = "${(row.share * 100).toInt()}%"
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = t.card) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("What if ${row.name} moved", fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, color = t.text)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(signed(wi.toDouble(), 0) + "%", fontFamily = Doto, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 50.sp, color = color)
                Text("$sharePct × ${signed(wi.toDouble(), 0)}% = ${signed(pts, 2)} pts", Modifier.padding(bottom = 8.dp), fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = t.text2)
            }
            Slider(
                value = wi.toFloat(), onValueChange = { wi = kotlin.math.round(it).toInt() }, valueRange = -30f..30f, steps = 0,
                colors = SliderDefaults.colors(thumbColor = t.accent, activeTrackColor = t.accent, inactiveTrackColor = t.border),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Move in percent" },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(-30, -10, 0, 10, 30).forEach { v ->
                    val on = v == wi
                    Box(
                        Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(12.dp)).background(if (on) t.accent else t.bg)
                            .border(1.dp, if (on) t.accent else t.border, RoundedCornerShape(12.dp))
                            .semantics { selected = on }.clickable(role = Role.Button) { wi = v },
                        contentAlignment = Alignment.Center,
                    ) { Text(signed(v.toDouble(), 0), fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = if (on) Color.White else t.text) }
                }
            }
            Row(
                Modifier.padding(top = 4.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(t.bg).padding(14.dp)
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Wallet would be", Modifier.weight(1f), fontFamily = Inter, fontSize = 14.sp, color = t.text2)
                Column(horizontalAlignment = Alignment.End) {
                    Text("$" + String.format(Locale.US, "%,.2f", snap.totalUsd + usd), fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = t.text)
                    Text((if (usd >= 0) "+$" else "−$") + String.format(Locale.US, "%,.2f", abs(usd)), fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = color)
                }
            }
            Text("A what-if, not a forecast.", fontFamily = Inter, fontSize = 12.sp, color = t.muted)
        }
    }
}
