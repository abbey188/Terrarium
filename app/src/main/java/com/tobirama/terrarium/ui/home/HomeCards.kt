package com.tobirama.terrarium.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tobirama.terrarium.data.PerfPeriod
import com.tobirama.terrarium.data.Performance
import com.tobirama.terrarium.data.PortfolioSnapshot
import com.tobirama.terrarium.data.TokenHolding
import com.tobirama.terrarium.domain.RiskSummary
import com.tobirama.terrarium.domain.TopMovers
import com.tobirama.terrarium.domain.WhatMoved
import com.tobirama.terrarium.ui.components.Icons
import com.tobirama.terrarium.ui.components.MarkTile
import com.tobirama.terrarium.ui.components.SampleLabel
import com.tobirama.terrarium.ui.components.Segmented
import com.tobirama.terrarium.ui.components.card
import com.tobirama.terrarium.ui.garden.TokenMarks
import com.tobirama.terrarium.ui.theme.Brand
import com.tobirama.terrarium.ui.theme.Inter
import com.tobirama.terrarium.ui.theme.Pixelify
import com.tobirama.terrarium.ui.theme.Terrarium

/** Home's one card style: same margins, radius, border and inner padding everywhere. */
@Composable
internal fun HomeCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    clickLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val t = Terrarium.colors
    Column(
        modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp).fillMaxWidth().card(t.border, t.card)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClickLabel = clickLabel, onClick = onClick) else Modifier)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
private fun CardTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.semantics { heading() }, fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = Terrarium.colors.text)
}

@Composable
private fun moveTint(v: Double): Color {
    val t = Terrarium.colors
    // Matches the one-decimal text: anything that reads 0.0% is neutral, not red or green.
    return when { v >= 0.05 -> t.gain; v <= -0.05 -> t.loss; else -> t.muted }
}

/**
 * Portfolio value over 1D / 1W / 1M at today's holdings. Shown only for periods with real history
 * (live: CoinGecko via the proxy; sample: the bundled sample charts, labelled). Static drawing, so
 * nothing moves under reduce motion.
 */
@Composable
internal fun PerformanceCard(series: Map<PerfPeriod, List<Double>>, sample: Boolean) {
    val t = Terrarium.colors
    val periods = PerfPeriod.entries.filter { series.containsKey(it) }
    if (periods.isEmpty()) return
    var picked by rememberSaveable { mutableStateOf(PerfPeriod.WEEK) }
    val period = picked.takeIf { it in periods } ?: periods.first()
    val points = series.getValue(period)
    val change = Performance.changePct(points) ?: return
    val spoken = Performance.spoken(points, period) ?: return
    HomeCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CardTitle("Performance", Modifier.weight(1f))
            if (sample) SampleLabel()
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(pct(change), fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = moveTint(change))
                Text(period.spoken.replaceFirstChar { it.uppercase() }, fontFamily = Inter, fontSize = 12.sp, color = t.muted)
            }
            if (periods.size > 1) {
                Segmented(periods.map { it.label }, periods.indexOf(period), { picked = periods[it] })
            }
        }
        AreaChart(
            points, moveTint(change),
            Modifier.fillMaxWidth().height(112.dp)
                .clearAndSetSemantics { contentDescription = "Portfolio value chart. $spoken, based on current holdings." },
        )
        Text("Based on current holdings", fontFamily = Inter, fontSize = 12.sp, color = t.muted)
    }
}

@Composable
private fun AreaChart(points: List<Double>, color: Color, modifier: Modifier) {
    Canvas(modifier) {
        if (points.size < 2) return@Canvas
        val lo = points.min(); val hi = points.max()
        val span = (hi - lo).takeIf { it > 0 } ?: 1.0
        val pad = 6.dp.toPx()
        fun x(i: Int) = i * size.width / (points.size - 1)
        fun y(v: Double) = (pad + (1 - (v - lo) / span) * (size.height - 2 * pad)).toFloat()
        val line = Path().apply { points.forEachIndexed { i, v -> if (i == 0) moveTo(x(i), y(v)) else lineTo(x(i), y(v)) } }
        val area = Path().apply { addPath(line); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
        drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = .22f), color.copy(alpha = 0f))))
        drawPath(line, color, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(color, 4.dp.toPx(), Offset(size.width, y(points.last())))
    }
}

/** Best and worst 24h movers among the holdings; a row opens Token detail. */
@Composable
internal fun TopMoversCard(snap: PortfolioSnapshot, onOpenToken: (String) -> Unit) {
    val m = TopMovers.of(snap) ?: return
    HomeCard {
        CardTitle("Top movers today")
        MoverRow(m.best, "Best", onOpenToken)
        m.worst?.let { MoverRow(it, "Worst", onOpenToken) }
    }
}

@Composable
private fun MoverRow(h: TokenHolding, label: String, onOpen: (String) -> Unit) {
    val t = Terrarium.colors
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClickLabel = "Open ${h.symbol}") { onOpen(h.mint) }
            .semantics(mergeDescendants = true) { contentDescription = "$label today: ${h.symbol}, ${pct(h.change24h)}" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MarkTile(TokenMarks.forSymbol(h.symbol, h.risky, h.mint), tile = 36.dp, markSize = 24.dp)
        Column(Modifier.weight(1f)) {
            Text(h.symbol, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = t.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(label, fontFamily = Inter, fontSize = 12.sp, color = t.muted)
        }
        Text(pct(h.change24h), fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = moveTint(h.change24h))
        Icon(Icons.Chevron, null, tint = t.muted, modifier = Modifier.size(14.dp))
    }
}

/** Holdings by value: a segmented bar with the top 4 named and the rest as "Other". */
@Composable
internal fun AllocationCard(snap: PortfolioSnapshot, onOpen: (String) -> Unit) {
    val t = Terrarium.colors
    val slices = slicesOf(snap)
    if (slices.isEmpty()) return
    val palette = if (t.isNight) listOf(0xFF9C8CFF, 0xFF5FCB71, 0xFFF5C84B, 0xFF6FD3F5, 0xFF8A7FA8)
    else listOf(0xFF5B4BDB, 0xFF2F9E55, 0xFFE0A21B, 0xFF2BA3D1, 0xFFA89FC0)
    val described = slices.joinToString { "${it.symbol} ${sharePct(it.share)}" }
    HomeCard {
        CardTitle("Allocation")
        Row(
            Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp))
                .clearAndSetSemantics { contentDescription = "Allocation by value: $described" },
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            slices.forEachIndexed { i, s ->
                Box(Modifier.weight(s.share.toFloat().coerceAtLeast(0.01f)).height(14.dp).background(Color(palette[i % palette.size])))
            }
        }
        slices.forEachIndexed { i, s ->
            Row(
                Modifier.fillMaxWidth().defaultMinSize(minHeight = 32.dp).clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button, onClickLabel = "Open ${s.name}") { onOpen(s.key) }
                    .semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(10.dp).background(Color(palette[i % palette.size]), CircleShape))
                Spacer(Modifier.width(10.dp))
                Text(s.symbol, Modifier.weight(1f), fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = t.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(sharePct(s.share), fontFamily = Inter, fontSize = 14.sp, color = t.text2)
            }
        }
    }
}

/** GT Score summary and the holdings below 50, worded as a risk signal. */
@Composable
internal fun RiskCard(snap: PortfolioSnapshot, onOpenToken: (String) -> Unit) {
    val t = Terrarium.colors
    val r = RiskSummary.of(snap) ?: return
    val parts = buildList {
        if (r.healthy > 0) add("${r.healthy} healthy (80+)")
        if (r.middling > 0) add("${r.middling} middling (50-79)")
        if (r.weeds.isNotEmpty()) add("${r.weeds.size} below 50 or flagged")
        if (r.unscored > 0) add("${r.unscored} without a score")
    }
    HomeCard {
        CardTitle("GT Score check")
        Text(parts.joinToString(" · "), fontFamily = Inter, fontSize = 14.sp, lineHeight = 20.sp, color = t.text2)
        if (r.weeds.isEmpty()) {
            Text("No holdings below GT Score 50.", fontFamily = Inter, fontSize = 14.sp, color = t.text)
        } else r.weeds.forEach { w ->
            Row(
                Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).clip(RoundedCornerShape(12.dp))
                    .background(Brand.Warn.copy(alpha = if (t.isNight) .12f else .14f))
                    .clickable(role = Role.Button, onClickLabel = "Check ${w.symbol}") { onOpenToken(w.mint) }
                    .padding(horizontal = 10.dp)
                    .semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MarkTile(TokenMarks.WEED, tile = 32.dp, markSize = 22.dp)
                Text(w.symbol, Modifier.weight(1f), fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = t.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    when {
                        w.isHoneypot -> "Honeypot flag"
                        w.hasFreezeAuthority && (w.gtScore ?: 100) >= RiskSummary.WEED -> "Freeze authority"
                        else -> "GT ${w.gtScore ?: "?"}"
                    },
                    fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = t.text2,
                )
                Icon(Icons.Chevron, null, tint = t.muted, modifier = Modifier.size(14.dp))
            }
        }
        Text("A risk signal from GeckoTerminal's GT Score, not financial advice.", fontFamily = Inter, fontSize = 12.sp, color = t.muted)
    }
}

/** One line: what moved the wallet today; opens the full page. */
@Composable
internal fun MovedLine(snap: PortfolioSnapshot, currency: Currency, onOpen: () -> Unit) {
    val t = Terrarium.colors
    val top = WhatMoved.topInDirection(snap) ?: return
    HomeCard(onClick = onOpen, clickLabel = "See what moved") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(WhatMoved.title(snap), Modifier.weight(1f), fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = t.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(signedMoney(top.usd, currency, snap.fx.usdNgn), fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = moveTint(top.usd))
            Icon(Icons.Chevron, null, tint = t.muted, modifier = Modifier.size(16.dp))
        }
    }
}
