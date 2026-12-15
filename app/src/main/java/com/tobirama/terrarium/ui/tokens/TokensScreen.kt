package com.tobirama.terrarium.ui.tokens

import androidx.compose.ui.semantics.heading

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
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tobirama.terrarium.data.PortfolioSnapshot
import com.tobirama.terrarium.data.TokenDetail
import com.tobirama.terrarium.data.TokenHolding
import com.tobirama.terrarium.ui.components.CircleIconButton
import com.tobirama.terrarium.ui.components.Icons
import com.tobirama.terrarium.ui.components.MarkTile
import com.tobirama.terrarium.ui.components.Segmented
import com.tobirama.terrarium.ui.components.DataIssue
import com.tobirama.terrarium.ui.components.EmptyLine
import com.tobirama.terrarium.ui.components.SkeletonBlock
import com.tobirama.terrarium.ui.components.SkeletonRows
import com.tobirama.terrarium.ui.components.StatusBanner
import com.tobirama.terrarium.ui.components.lastUpdatedText
import com.tobirama.terrarium.ui.garden.R
import com.tobirama.terrarium.ui.garden.TokenMark
import com.tobirama.terrarium.ui.garden.TokenMarks
import com.tobirama.terrarium.ui.home.Currency
import com.tobirama.terrarium.ui.home.heroParts
import com.tobirama.terrarium.ui.home.pct
import com.tobirama.terrarium.ui.home.priceText
import com.tobirama.terrarium.ui.home.sharePct
import com.tobirama.terrarium.ui.home.sourceLabel
import com.tobirama.terrarium.ui.pixel.px
import com.tobirama.terrarium.ui.theme.Brand
import com.tobirama.terrarium.ui.theme.Inter
import com.tobirama.terrarium.ui.theme.Pixelify
import com.tobirama.terrarium.ui.theme.Terrarium

/** Holdings under this share (and not risky) fold into one "Smaller tokens" row, as on the board. */
const val SMALL_SHARE = 0.05

/** Board's green-bars mark for the smaller-tokens row. */
private val SMALL_BARS = TokenMark(
    listOf(R(0, 5, 2, 2, px(0xFF8BDCA0)), R(3, 2, 2, 5, px(0xFF5FCB71)), R(6, 4, 2, 3, px(0xFF8BDCA0))),
    px(0xFF5FCB71),
)

/** Text colour for warnings: dark amber by day, amber at night. */
@Composable
internal fun warnText(): Color = if (Terrarium.colors.isNight) Brand.Warn else Color(0xFF9A5B00)

@Composable
internal fun warnBg(): Color = Brand.Warn.copy(alpha = if (Terrarium.colors.isNight) .14f else .16f)

@Composable
internal fun warnBorder(): Color = if (Terrarium.colors.isNight) Brand.Warn.copy(alpha = .4f) else Color(0x669A5B00)

internal fun changeColorOf(v: Double, gain: Color, loss: Color, flat: Color) = when {
    kotlin.math.abs(v) < 0.05 -> flat
    v > 0 -> gain
    else -> loss
}

private enum class Filter(val label: String) { ALL("All"), GAIN("Gaining"), WILT("Wilting"), RISKY("Risky") }

/** Top bar shared by Tokens and Token: title or back link, source chip, sun/moon. */
@Composable
internal fun TokensTopBar(
    snap: PortfolioSnapshot,
    night: Boolean,
    onToggleNight: () -> Unit,
    offline: Boolean = false,
    /** Tokens list only: opens Look at any wallet. */
    onSearch: (() -> Unit)? = null,
    start: @Composable () -> Unit,
) {
    val t = Terrarium.colors
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().height(64.dp).padding(start = 20.dp, end = 16.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) { start() }
        if (DataLabels.showsSample(snap.source)) {
            SampleLabel()
            Spacer(Modifier.width(8.dp))
        }
        sourceLabel(snap, offline)?.let { label ->
            Box(
                Modifier.height(28.dp).clip(RoundedCornerShape(14.dp)).border(1.dp, t.border, RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, fontFamily = Inter, fontSize = 12.sp, color = t.muted) }
            Spacer(Modifier.width(8.dp))
        }
        onSearch?.let { CircleIconButton(Icons.Search, "Look at any wallet", it) }
    }
}

@Composable
fun TokensScreen(
    snap: PortfolioSnapshot,
    details: Map<String, TokenDetail>,
    night: Boolean,
    expandSmall: Boolean,
    onToggleNight: () -> Unit,
    onOpen: (String) -> Unit,
    issue: DataIssue = DataIssue.NONE,
    onRetry: () -> Unit = {},
    onSearch: () -> Unit = {},
    /** The wallet's watch list (planted seeds): free, nothing bought. */
    seeds: List<com.tobirama.terrarium.data.PlantedSeed> = emptyList(),
    onRemoveSeed: (String) -> Unit = {},
) {
    val t = Terrarium.colors
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var smallOpen by rememberSaveable(expandSmall) { mutableStateOf(expandSmall) }
    val f = Filter.entries[filter]
    val uri = LocalUriHandler.current

    val sorted = snap.tokens.sortedByDescending { it.share }
    val big = sorted.filter { it.risky || it.share >= SMALL_SHARE }
    val small = sorted.filter { !it.risky && it.share < SMALL_SHARE }
    fun keep(h: TokenHolding) = when (f) {
        Filter.ALL -> true
        Filter.GAIN -> h.change24h > 0.05
        Filter.WILT -> h.change24h < -0.05
        Filter.RISKY -> h.risky
    }

    Box(Modifier.fillMaxSize().background(t.bg)) {
        Column(Modifier.fillMaxSize()) {
            TokensTopBar(snap, night, onToggleNight, onSearch = onSearch) {
                Text("Tokens", fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 32.sp, color = t.text)
            }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = navBottomPadding()),
            ) {
                StatusBanner(issue, lastUpdatedText(snap.updatedAt), onRetry, Modifier.padding(bottom = 12.dp), what = "tokens")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val (sym, whole, cents) = heroParts(snap.totalUsd, Currency.USD, snap.fx.usdNgn)
                    Pill(t.card, t.border) {
                        Text("Total", fontFamily = Inter, fontSize = 13.sp, color = t.muted)
                        Spacer(Modifier.width(6.dp))
                        Text(sym + whole + cents, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = t.text)
                    }
                    val c = changeColorOf(snap.change24hPct, t.gain, t.loss, t.muted)
                    Pill(c.copy(alpha = if (t.isNight) .10f else .08f), c.copy(alpha = .3f)) {
                        Text("${pct(snap.change24hPct)} today", fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = c)
                    }
                    val risky = snap.tokens.count { it.risky }
                    if (risky > 0) Pill(warnBg(), warnBorder()) {
                        Text("$risky risky", fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = warnText())
                    }
                }
                Segmented(
                    Filter.entries.map { it.label }, filter, { filter = it },
                    Modifier.fillMaxWidth().padding(top = 12.dp), itemHeight = 40.dp, fill = true,
                )
                Spacer(Modifier.height(12.dp))

                var any = false
                for (h in big) {
                    if (!keep(h)) continue
                    any = true
                    TokenRow(h, chartFor(details[h.mint], h, "1D"), onClick = { onOpen(h.mint) })
                }
                val smallShown = small.filter(::keep)
                if (smallShown.isNotEmpty()) {
                    any = true
                    val share = small.sumOf { it.share }
                    val move = if (share > 0) small.sumOf { it.share * it.change24h } / share else 0.0
                    GroupRow(small.size, share, move, smallOpen, mergeSparks(small, details)) { smallOpen = !smallOpen }
                    if (smallOpen) smallShown.forEach { h ->
                        TokenRow(h, chartFor(details[h.mint], h, "1D"), indent = 16.dp, onClick = { onOpen(h.mint) })
                    }
                }
                if (!any) EmptyLine(if (snap.isEmpty) "No tokens in this wallet yet." else "Nothing here today.")
                if (seeds.isNotEmpty()) SeedsSection(seeds, onRemoveSeed)
                CoinGeckoAttribution()
            }
        }
    }
}

@Composable
private fun Pill(bg: Color, border: Color, content: @Composable () -> Unit) {
    Row(
        Modifier.height(32.dp).clip(RoundedCornerShape(16.dp)).background(bg).border(1.dp, border, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

/** Value-weighted 1D line for the grouped row, normalised per token. */
private fun mergeSparks(tokens: List<TokenHolding>, details: Map<String, TokenDetail>): List<Double>? {
    val lines = tokens.mapNotNull { h -> details[h.mint]?.charts?.get("1D")?.takeIf { it.size > 1 }?.let { h.share to it } }
    if (lines.isEmpty()) return null
    val n = lines.minOf { it.second.size }
    return (0 until n).map { i -> lines.sumOf { (w, l) -> w * l[i] / l[0] } }
}

@Composable
private fun RowCard(risky: Boolean, onClick: () -> Unit, label: String, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val t = Terrarium.colors
    val bg = if (risky) warnBg() else t.card
    val border = if (risky) warnBorder() else t.border
    Row(
        modifier.fillMaxWidth().padding(bottom = 8.dp).defaultMinSize(minHeight = 68.dp)
            .clip(RoundedCornerShape(20.dp)).background(bg).border(1.dp, border, RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClickLabel = "Open", onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = label }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) { content() }
}

@Composable
private fun TokenRow(h: TokenHolding, spark: List<Double>?, indent: Dp = 0.dp, onClick: () -> Unit) {
    val t = Terrarium.colors
    val col = changeColorOf(h.change24h, t.gain, t.loss, t.muted)
    val label = "${h.symbol}, ${priceText(h.price)}, ${pct(h.change24h)} today, ${sharePct(h.share)} of wallet" +
        if (h.risky) ", risky, GT Score ${h.gtScore ?: "unknown"}" else ""
    RowCard(h.risky, onClick, label, Modifier.padding(start = indent)) {
        MarkTile(TokenMarks.forSymbol(h.symbol, h.risky, h.mint), tile = 44.dp, markSize = 32.dp)
        Column(Modifier.weight(1f)) {
            Text(h.symbol, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = t.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (h.risky) {
                Box(
                    Modifier.padding(top = 2.dp).height(20.dp).clip(RoundedCornerShape(10.dp)).background(warnBg())
                        .border(1.dp, warnBorder(), RoundedCornerShape(10.dp)).padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Risky · GT ${h.gtScore ?: "?"}", fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = warnText())
                }
            } else {
                Text(priceText(h.price), fontFamily = Inter, fontSize = 12.sp, lineHeight = 18.sp, color = t.text2)
            }
        }
        Spark(spark, if (h.risky) warnText() else col)
        Column(Modifier.width(56.dp), horizontalAlignment = Alignment.End) {
            Text(pct(h.change24h), fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = col)
            Text(sharePct(h.share), fontFamily = Inter, fontSize = 12.sp, color = t.muted)
        }
    }
}

@Composable
private fun GroupRow(count: Int, share: Double, move: Double, open: Boolean, spark: List<Double>?, onClick: () -> Unit) {
    val t = Terrarium.colors
    val col = changeColorOf(move, t.gain, t.loss, t.muted)
    val label = "Smaller tokens, $count tokens, ${pct(move)} today, ${sharePct(share)} of wallet, ${if (open) "expanded" else "collapsed"}"
    RowCard(false, onClick, label) {
        MarkTile(SMALL_BARS, tile = 44.dp, markSize = 32.dp)
        Column(Modifier.weight(1f)) {
            Text("Smaller tokens", fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = t.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("$count tokens", fontFamily = Inter, fontSize = 12.sp, lineHeight = 18.sp, color = t.text2)
        }
        Spark(spark, col)
        Column(Modifier.width(56.dp), horizontalAlignment = Alignment.End) {
            Text(pct(move), fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = col)
            Text(sharePct(share), fontFamily = Inter, fontSize = 12.sp, color = t.muted)
        }
    }
}

/** 56x24 sparkline (board: 64x28 viewBox, 2.5 stroke). */
@Composable
private fun Spark(points: List<Double>?, color: Color) {
    Canvas(Modifier.size(56.dp, 24.dp).clearAndSetSemantics { }) {
        val p = points?.takeIf { it.size > 1 } ?: return@Canvas
        val lo = p.min(); val hi = p.max(); val rng = hi - lo
        val sx = size.width / 64f; val sy = size.height / 28f
        val path = Path()
        p.forEachIndexed { i, v ->
            val x = i * 64f / (p.size - 1) * sx
            val y = (if (rng == 0.0) 14f else (26 - (v - lo) / rng * 24).toFloat()) * sy
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, style = Stroke(2.5.dp.toPx() * .875f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** Tokens tab while the first snapshot loads. */
@Composable
fun TokensLoading(night: Boolean, onToggleNight: () -> Unit) {
    val t = Terrarium.colors
    Column(Modifier.fillMaxSize().background(t.bg).statusBarsPadding().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().height(64.dp).padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Tokens", Modifier.weight(1f), fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, color = t.text)
        }
        SkeletonBlock(240.dp, 32.dp, Modifier.padding(top = 4.dp), radius = 16.dp)
        SkeletonBlock(null, 48.dp, Modifier.padding(vertical = 12.dp), radius = 16.dp)
        SkeletonRows(5)
    }
}

/** Planted seeds: tokens the user watches for free (nothing bought), with live price and 24h change. */
@Composable
private fun SeedsSection(seeds: List<com.tobirama.terrarium.data.PlantedSeed>, onRemove: (String) -> Unit) {
    val t = Terrarium.colors
    Text(
        "Seeds", Modifier.padding(top = 20.dp).semantics { heading() },
        fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = t.text,
    )
    Text("Tokens you watch. Free: nothing is bought.", Modifier.padding(top = 2.dp, bottom = 8.dp), fontFamily = Inter, fontSize = 12.sp, color = t.muted)
    seeds.forEach { p ->
        val change = p.change24h
        val changeText = change?.let { "${pct(it)} today" } ?: "24h change unknown"
        Row(
            Modifier.padding(bottom = 8.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(t.card)
                .border(1.dp, t.border, RoundedCornerShape(16.dp)).padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                Modifier.weight(1f).semantics(mergeDescendants = true) {
                    contentDescription = "Seed ${p.symbol}, ${priceText(p.lastPrice)}, $changeText"
                },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MarkTile(TokenMarks.forSymbol(p.symbol, mint = p.mint), tile = 36.dp, markSize = 24.dp)
                Column(Modifier.weight(1f)) {
                    Text(p.symbol, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = t.text, maxLines = 1)
                    Text(priceText(p.lastPrice), fontFamily = Inter, fontSize = 12.sp, color = t.text2)
                }
                Text(
                    change?.let { pct(it) } ?: "–", fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                    color = change?.let { changeColorOf(it, t.gain, t.loss, t.muted) } ?: t.muted,
                )
            }
            Text(
                "Remove",
                Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClickLabel = "Stop watching ${p.symbol}") { onRemove(p.mint) }
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = t.accent,
            )
        }
    }
}
