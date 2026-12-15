package com.tobirama.terrarium.ui.tokens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tobirama.terrarium.data.PortfolioSnapshot
import com.tobirama.terrarium.data.TokenDetail
import com.tobirama.terrarium.data.TokenHolding
import com.tobirama.terrarium.domain.Level
import com.tobirama.terrarium.domain.RiskSignals
import com.tobirama.terrarium.domain.Verdict
import com.tobirama.terrarium.ui.components.Icons
import com.tobirama.terrarium.ui.components.Segmented
import com.tobirama.terrarium.ui.components.ErrorCard
import com.tobirama.terrarium.ui.components.SkeletonBlock
import com.tobirama.terrarium.ui.garden.TokenMarks
import com.tobirama.terrarium.ui.garden.drawMark
import com.tobirama.terrarium.ui.home.Currency
import com.tobirama.terrarium.ui.home.heroParts
import com.tobirama.terrarium.ui.home.pct
import com.tobirama.terrarium.ui.home.priceText
import com.tobirama.terrarium.ui.home.sharePct
import com.tobirama.terrarium.ui.pixel.ComposeSink
import com.tobirama.terrarium.ui.pixel.px
import com.tobirama.terrarium.ui.theme.Doto
import com.tobirama.terrarium.ui.theme.Inter
import com.tobirama.terrarium.ui.theme.Pixelify
import com.tobirama.terrarium.ui.theme.Terrarium
import kotlin.math.abs
import kotlin.math.pow

private val TIMEFRAMES = listOf("1H", "1D", "1W", "1M")
private val TF_WORD = mapOf("1H" to "past hour", "1D" to "past day", "1W" to "past week", "1M" to "past month")
private val TF_START = mapOf("1H" to "60m ago", "1D" to "24h ago", "1W" to "7d ago", "1M" to "30d ago")

/** Tabs at the top of the Token screen: the three biggest plants plus the first weed. */
private fun tabTokens(snap: PortfolioSnapshot): List<TokenHolding> {
    val plants = snap.tokens.filter { !it.stable && !it.risky }.sortedByDescending { it.share }.take(3)
    return plants + listOfNotNull(snap.tokens.firstOrNull { it.risky })
}

/**
 * The chart for a timeframe, ending at the holding's current price. The 1D line is tilted so its
 * move matches the snapshot's 24h change (keeps sample mode consistent with the Demo weather).
 */
internal fun chartFor(d: TokenDetail?, h: TokenHolding, tf: String): List<Double> {
    val raw = d?.charts?.get(tf)?.takeIf { it.size > 1 } ?: return emptyList()
    val tilted = if (tf == "1D") {
        val want = 1 + h.change24h / 100.0
        val have = raw.last() / raw.first()
        val k = want / have
        raw.mapIndexed { i, v -> v * k.pow(i.toDouble() / (raw.size - 1)) }
    } else raw
    val s = h.price / tilted.last()
    return tilted.map { it * s }
}

private data class VerdictStyle(val fg: Color, val bg: Color, val border: Color, val iconBg: Color)

@Composable
private fun styleOf(v: Verdict): VerdictStyle {
    val t = Terrarium.colors
    val night = t.isNight
    return when (v) {
        Verdict.HEALTHY -> VerdictStyle(t.gain, t.gain.copy(alpha = if (night) .10f else .08f), t.gain.copy(alpha = .30f), t.gain.copy(alpha = if (night) .16f else .14f))
        Verdict.CAREFUL -> VerdictStyle(warnText(), com.tobirama.terrarium.ui.theme.Brand.Warn.copy(alpha = if (night) .12f else .14f), warnBorder(), com.tobirama.terrarium.ui.theme.Brand.Warn.copy(alpha = if (night) .18f else .22f))
        Verdict.RISKY -> VerdictStyle(t.loss, t.loss.copy(alpha = if (night) .12f else .08f), t.loss.copy(alpha = .35f), t.loss.copy(alpha = if (night) .18f else .14f))
        Verdict.UNKNOWN -> VerdictStyle(t.muted, t.card, t.border, t.muted.copy(alpha = .14f))
    }
}

@Composable
fun TokenScreen(
    snap: PortfolioSnapshot,
    mint: String,
    details: Map<String, TokenDetail>,
    night: Boolean,
    onToggleNight: () -> Unit,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    /** Live mode: this token's detail is being fetched / failed to fetch. */
    detailLoading: Boolean = false,
    detailFailed: Boolean = false,
    onRetryDetail: () -> Unit = {},
) {
    val t = Terrarium.colors
    val h = snap.tokens.firstOrNull { it.mint == mint } ?: return onBackMissing(onBack)
    val d = details[mint]
    var tfIndex by rememberSaveable { mutableIntStateOf(1) }
    var whyOpen by rememberSaveable(mint) { mutableStateOf(false) }
    val tf = TIMEFRAMES[tfIndex]
    val verdict = RiskSignals.verdict(h.gtScore, h.isHoneypot)
    val vs = styleOf(verdict)
    val uri = LocalUriHandler.current
    val name = if (h.name.equals(h.symbol, ignoreCase = true)) h.symbol else "${h.name} (${h.symbol})"

    Box(Modifier.fillMaxSize().background(t.bg)) {
        Column(Modifier.fillMaxSize()) {
            TokensTopBar(snap, night, onToggleNight) {
                Row(
                    Modifier.height(44.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClickLabel = "Back to Tokens", onClick = onBack)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Back, null, Modifier.size(20.dp), tint = t.text2)
                    Text("Tokens", fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = t.text2)
                }
            }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 100.dp),
            ) {
                val tabs = tabTokens(snap)
                val sel = tabs.indexOfFirst { it.mint == mint }
                if (sel >= 0) {
                    Segmented(
                        tabs.map { it.symbol.substringBefore('-') }, sel, { onOpen(tabs[it].mint) },
                        Modifier.fillMaxWidth(), itemHeight = 40.dp, fill = true,
                    )
                    Spacer(Modifier.height(12.dp))
                }

                // verdict
                Row(
                    Modifier.fillMaxWidth().defaultMinSize(minHeight = 64.dp).clip(RoundedCornerShape(20.dp))
                        .background(vs.bg).border(1.dp, vs.border, RoundedCornerShape(20.dp))
                        .clickable(role = Role.Button, onClickLabel = if (whyOpen) "Hide risk signals" else "Show risk signals") { whyOpen = !whyOpen }
                        .semantics(mergeDescendants = true) { stateDescription = if (whyOpen) "Expanded" else "Collapsed" }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(vs.iconBg), contentAlignment = Alignment.Center) {
                        Icon(Icons.Shield, null, Modifier.size(22.dp), tint = vs.fg)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(verdict.label, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = vs.fg)
                        Text(RiskSignals.summary(d, h), fontFamily = Inter, fontSize = 12.sp, lineHeight = 16.sp, color = t.text2)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("GT Score", fontFamily = Inter, fontSize = 12.sp, color = t.muted)
                        Text(h.gtScore?.toString() ?: "--", fontFamily = Doto, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 26.sp, color = vs.fg)
                    }
                    Icon(Icons.ChevronDown, null, Modifier.size(18.dp).rotate(if (whyOpen) 180f else 0f), tint = t.muted)
                }
                if (whyOpen) SignalsCard(d, h, verdict, vs)

                // price
                val chart = chartFor(d, h, tf)
                val move = if (chart.size > 1) (chart.last() / chart.first() - 1) * 100 else h.change24h
                val up = move >= 0
                val lineColor = if (up) t.gain else t.loss
                Box(
                    Modifier.padding(top = 16.dp).fillMaxWidth().drawBehind {
                        // Board: 300x140 glow box at (-30, -20), radial to transparent at 70%.
                        val c = Offset(60.dp.toPx(), size.height * .45f)
                        val r = 130.dp.toPx()
                        drawCircle(
                            Brush.radialGradient(
                                listOf(lineColor.copy(alpha = if (t.isNight) .16f else .13f), Color.Transparent),
                                center = c, radius = r,
                            ),
                            radius = r, center = c,
                        )
                    },
                ) {
                    Column {
                        Text(name, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = t.text2)
                        Text(
                            priceText(h.price, detail = true), fontFamily = Doto, fontWeight = FontWeight.Bold,
                            fontSize = 48.sp, lineHeight = 58.sp, color = t.text,
                        )
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(pct(move), fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = lineColor)
                            Text(" ${TF_WORD[tf]}", fontFamily = Inter, fontSize = 15.sp, color = t.muted)
                        }
                    }
                }
                if (d == null && detailLoading) {
                    // Loading: chart and stats placeholders.
                    SkeletonBlock(null, 184.dp, Modifier.padding(top = 8.dp), radius = 16.dp)
                    SkeletonBlock(null, 48.dp, Modifier.padding(top = 8.dp), radius = 16.dp)
                    Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SkeletonBlock(null, 72.dp, Modifier.weight(1f), radius = 20.dp); SkeletonBlock(null, 72.dp, Modifier.weight(1f), radius = 20.dp)
                    }
                } else if (d == null && detailFailed) {
                    ErrorCard("Couldn't load the chart and stats for ${h.symbol}.", onRetryDetail, Modifier.padding(top = 12.dp))
                } else {
                    PriceChart(chart, lineColor, tf, "$name price chart, ${pct(move)} over the ${TF_WORD[tf]}")
                    Segmented(TIMEFRAMES, tfIndex, { tfIndex = it }, Modifier.fillMaxWidth().padding(top = 8.dp), itemHeight = 40.dp, fill = true)

                    // stats
                    val stats = listOf(
                        "Market cap" to d?.marketCapUsd?.let(RiskSignals::compactUsd),
                        "24h volume" to d?.volume24hUsd?.let(RiskSignals::compactUsd),
                        "Holders" to d?.holders?.let { RiskSignals.compact(it.toDouble()) },
                        "Liquidity" to d?.liquidityUsd?.let(RiskSignals::compactUsd),
                    )
                    Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        stats.chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                row.forEach { (label, value) -> StatCard(label, value ?: "--", Modifier.weight(1f)) }
                            }
                        }
                    }
                }

                GtRingCard(h.gtScore, verdict, vs)
                PlantCard(h)

                Text(
                    "Data provided by CoinGecko",
                    Modifier.padding(top = 14.dp).clickable { uri.openUri("https://www.coingecko.com") },
                    fontFamily = Inter, fontSize = 12.sp, color = t.muted,
                )
            }
        }
    }
}

/** The token left the snapshot (e.g. sold): go back to the list. */
@Composable
private fun onBackMissing(onBack: () -> Unit) {
    androidx.compose.runtime.LaunchedEffect(Unit) { onBack() }
}

@Composable
private fun SignalsCard(d: TokenDetail?, h: TokenHolding, verdict: Verdict, vs: VerdictStyle) {
    val t = Terrarium.colors
    val levelColor = mapOf(Level.GOOD to t.gain, Level.CAREFUL to warnText(), Level.BAD to t.loss, Level.UNKNOWN to t.muted)
    Column(
        Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(t.card)
            .border(1.dp, vs.border, RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                "Risk signals", Modifier.weight(1f).semantics { heading() },
                fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp, color = t.text,
            )
            Text(
                if (verdict == Verdict.HEALTHY) "Why this looks healthy" else "Why this is flagged",
                fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = vs.fg,
            )
        }
        RiskSignals.signals(d, h).forEach { s ->
            val c = levelColor.getValue(s.level)
            Row(
                Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp).drawBehind {
                    drawRect(t.border, size = Size(size.width, 1.dp.toPx()))
                }.semantics(mergeDescendants = true) { },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(c))
                Text(s.label, Modifier.weight(1f), fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = t.text)
                Text(s.value, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = c)
            }
        }
        Text("A risk signal, not financial advice.", Modifier.padding(top = 8.dp), fontFamily = Inter, fontSize = 12.sp, lineHeight = 16.sp, color = t.muted)
        Text("Data provided by CoinGecko", fontFamily = Inter, fontSize = 12.sp, lineHeight = 16.sp, color = t.muted)
    }
}

/** Board chart: 350x184, plot 8..342 x 24..160, dashed guides, gradient area, glowing end dot. */
@Composable
private fun PriceChart(prices: List<Double>, color: Color, tf: String, label: String) {
    val t = Terrarium.colors
    val measurer = rememberTextMeasurer()
    val style = TextStyle(fontFamily = Inter, fontSize = 12.sp, color = t.muted)
    Canvas(
        Modifier.padding(top = 8.dp).fillMaxWidth().height(184.dp).clearAndSetSemantics { contentDescription = label },
    ) {
        val sx = size.width / 350f; val sy = size.height / 184f
        val x0 = 8 * sx; val x1 = 342 * sx; val y0 = 24 * sy; val y1 = 160 * sy
        val dash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 5.dp.toPx()))
        listOf(24f, 92f, 160f).forEach { y ->
            drawLine(t.border, Offset(x0, y * sy), Offset(x1, y * sy), 1.dp.toPx(), pathEffect = dash)
        }
        if (prices.size < 2) return@Canvas
        val mn = prices.min(); val mx = prices.max()
        val pad = (mx - mn) * .08
        val lo = mn - pad; val hi = (mx + pad).let { if (it == lo) lo + 1 else it }
        val pts = prices.mapIndexed { i, v ->
            Offset(x0 + i * (x1 - x0) / (prices.size - 1), (y1 - (v - lo) / (hi - lo) * (y1 - y0)).toFloat())
        }
        val line = Path().apply { pts.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
        val area = Path().apply { addPath(line); lineTo(x1, y1); lineTo(x0, y1); close() }
        drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = .38f), color.copy(alpha = 0f)), startY = y0, endY = y1))
        drawPath(line, color.copy(alpha = .14f), style = Stroke(7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(line, color, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        val end = pts.last()
        drawCircle(color.copy(alpha = .14f), 13.dp.toPx(), end)
        drawCircle(color.copy(alpha = .26f), 8.dp.toPx(), end)
        drawCircle(color, 4.5.dp.toPx(), end)
        drawCircle(t.bg, 1.8.dp.toPx(), end)

        fun label(s: String, x: Float, baseline: Float, right: Boolean = false) {
            val r = measurer.measure(s, style)
            val lx = if (right) x - r.size.width else x
            val top = baseline - r.firstBaseline
            drawRoundRect(
                t.bg.copy(alpha = .85f), Offset(lx - 4.dp.toPx(), top - 1.dp.toPx()),
                Size(r.size.width + 8.dp.toPx(), r.size.height + 2.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(6.dp.toPx()),
            )
            drawText(r, topLeft = Offset(lx, top))
        }
        label(priceText(mx, detail = true), 10 * sx, 18 * sy)
        label(priceText(mn, detail = true), 10 * sx, 156 * sy)
        label(TF_START.getValue(tf), x0, 179 * sy)
        label("now", x1, 179 * sy, right = true)
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier) {
    val t = Terrarium.colors
    Column(
        modifier.defaultMinSize(minHeight = 72.dp).clip(RoundedCornerShape(20.dp)).background(t.card)
            .border(1.dp, t.border, RoundedCornerShape(20.dp)).padding(horizontal = 14.dp, vertical = 12.dp)
            .semantics(mergeDescendants = true) { },
    ) {
        Text(label, fontFamily = Inter, fontSize = 12.sp, color = t.muted)
        Text(value, Modifier.padding(top = 4.dp), fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = t.text)
    }
}

@Composable
private fun GtRingCard(gt: Int?, verdict: Verdict, vs: VerdictStyle) {
    val t = Terrarium.colors
    val chip = if (t.isNight) Color(0xFF241D45) else Color(0xFFEFEAFF)
    Row(
        Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(t.card)
            .border(1.dp, t.border, RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 14.dp)
            .semantics(mergeDescendants = true) { contentDescription = "GT Score ${gt ?: "unknown"} out of 100, ${verdict.label}" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(Modifier.size(88.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(88.dp)) {
                val stroke = 9.dp.toPx(); val r = 34.dp.toPx()
                val tl = Offset(center.x - r, center.y - r); val sz = Size(r * 2, r * 2)
                drawArc(chip, 0f, 360f, false, tl, sz, style = Stroke(stroke))
                drawArc(vs.fg, -90f, 360f * (gt ?: 0) / 100f, false, tl, sz, style = Stroke(stroke, cap = StrokeCap.Round))
            }
            Text(gt?.toString() ?: "--", fontFamily = Doto, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = t.text)
        }
        Column(Modifier.weight(1f)) {
            Text("GT Score", fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = t.text)
            Text("out of 100", fontFamily = Inter, fontSize = 12.sp, color = t.muted)
            Box(
                Modifier.padding(top = 8.dp).height(28.dp).clip(RoundedCornerShape(14.dp)).background(vs.bg)
                    .border(1.dp, vs.border, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) { Text(verdict.label, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = vs.fg) }
        }
    }
}

/** "Your plant": the token's plant in a 20x22 pixel pot (board's up, bent and weed states). */
@Composable
private fun PlantCard(h: TokenHolding) {
    val t = Terrarium.colors
    val state = when { h.risky -> 2; h.change24h < -0.05 -> 1; else -> 0 }
    val title = when (state) { 2 -> "Weed"; 1 -> "Wilting"; else -> if (abs(h.change24h) < 0.05) "Resting" else "Growing" } + " " + pct(h.change24h)
    val color = when (state) { 2 -> warnText(); 1 -> t.loss; else -> if (abs(h.change24h) < 0.05) t.muted else t.gain }
    val (sym, whole, cents) = heroParts(h.valueUsd, Currency.USD, 0.0)
    val sky = if (t.isNight) listOf(Color(0xFF14122E), Color(0xFF25205A)) else listOf(Color(0xFF7CCBF5), Color(0xFFB5E3FA))
    Row(
        Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(t.card)
            .border(1.dp, t.border, RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 14.dp)
            .semantics(mergeDescendants = true) { },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(Modifier.size(76.dp, 84.dp).clip(RoundedCornerShape(16.dp)).background(Brush.verticalGradient(sky))) {
            Canvas(Modifier.size(76.dp, 84.dp).clearAndSetSemantics { }) { ComposeSink(this, size.width / 20f).run {
                rect(0, 19, 20, 3, if (t.isNight) px(0xFF2B2140) else px(0xFF8A5A3B))
                val stem = when (state) { 0 -> px(0xFF2F7D4A); 1 -> px(0xFF7C8F5A); else -> px(0xFF8C7AA6) }
                val leaf = if (state == 0) px(0xFF5FCB71) else px(0xFF8C9A6A)
                when (state) {
                    0 -> { rect(9, 9, 2, 10, stem); rect(5, 14, 4, 2, leaf); rect(11, 12, 4, 2, leaf); drawMark(TokenMarks.forSymbol(h.symbol), 6f, 1f) }
                    1 -> {
                        rect(9, 14, 2, 5, stem); rect(9, 12, 2, 2, stem); rect(11, 11, 2, 2, stem)
                        rect(5, 17, 4, 2, leaf); rect(11, 16, 3, 2, leaf)
                        drawMark(TokenMarks.forSymbol(h.symbol), 12f, 11f, alpha = .75f)
                    }
                    else -> {
                        rect(4, 14, 2, 5, stem); rect(8, 11, 2, 8, stem); rect(12, 13, 2, 6, stem); rect(15, 16, 2, 3, stem)
                        drawMark(TokenMarks.WEED, 6f, 3f, alpha = .85f)
                    }
                }
            } }
        }
        Column(Modifier.weight(1f)) {
            Text("Your plant", fontFamily = Inter, fontSize = 12.sp, color = t.muted)
            Text(title, Modifier.padding(top = 2.dp), fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = color)
            Text("$sym$whole$cents · ${sharePct(h.share)} of wallet", Modifier.padding(top = 2.dp), fontFamily = Inter, fontSize = 13.sp, color = t.text2)
        }
    }
}
