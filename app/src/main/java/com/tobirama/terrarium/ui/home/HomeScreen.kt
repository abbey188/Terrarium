package com.tobirama.terrarium.ui.home

import com.tobirama.terrarium.ui.components.CoinGeckoAttribution

import com.tobirama.terrarium.data.DataLabels
import com.tobirama.terrarium.ui.components.SampleLabel

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tobirama.terrarium.data.PortfolioSnapshot
import com.tobirama.terrarium.data.Source
import com.tobirama.terrarium.data.TokenHolding
import com.tobirama.terrarium.domain.Weather
import com.tobirama.terrarium.domain.WhatMoved
import com.tobirama.terrarium.ui.components.ChunkyButton
import com.tobirama.terrarium.ui.components.CircleIconButton
import com.tobirama.terrarium.ui.components.Icons
import com.tobirama.terrarium.ui.components.EmptyLine
import com.tobirama.terrarium.ui.components.SkeletonBlock
import com.tobirama.terrarium.ui.components.SkeletonDome
import com.tobirama.terrarium.ui.components.StatusBanner
import com.tobirama.terrarium.ui.components.lastUpdatedText
import com.tobirama.terrarium.ui.components.InfoChip
import com.tobirama.terrarium.ui.components.MarkTile
import com.tobirama.terrarium.ui.components.Segmented
import com.tobirama.terrarium.ui.components.VitalChip
import com.tobirama.terrarium.ui.components.card
import com.tobirama.terrarium.ui.creature.lookOf
import com.tobirama.terrarium.ui.garden.DomeTap
import com.tobirama.terrarium.ui.garden.GardenDome
import com.tobirama.terrarium.ui.garden.GardenLayout
import com.tobirama.terrarium.ui.garden.SceneSpec
import com.tobirama.terrarium.ui.garden.TokenMark
import com.tobirama.terrarium.ui.garden.TokenMarks
import com.tobirama.terrarium.ui.garden.rememberFrameClock
import com.tobirama.terrarium.ui.garden.rememberReduceMotion
import com.tobirama.terrarium.domain.CreatureSpeech
import com.tobirama.terrarium.ui.pixel.px
import com.tobirama.terrarium.ui.theme.Brand
import com.tobirama.terrarium.ui.theme.Doto
import com.tobirama.terrarium.ui.theme.Inter
import com.tobirama.terrarium.ui.theme.Pixelify
import com.tobirama.terrarium.ui.theme.Terrarium
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** A slice of the allocation bar: one of the top holdings, or the "Small" bucket. */
data class Slice(
    val key: String,
    val symbol: String,
    val name: String,
    val share: Double,
    val change24h: Double,
    val mark: TokenMark,
)

const val SMALL_KEY = "small"

fun slicesOf(s: PortfolioSnapshot, top: Int = 4): List<Slice> {
    val sorted = s.tokens.filter { it.valueUsd > 0 }.sortedByDescending { it.valueUsd }
    val head = sorted.take(top).map { Slice(it.mint, it.symbol, it.name, it.share, it.change24h, TokenMarks.forSymbol(it.symbol, it.risky)) }
    val rest = sorted.drop(top)
    if (rest.isEmpty()) return head
    val share = rest.sumOf { it.share }
    val move = if (share > 0) rest.sumOf { it.share * it.change24h } / share else 0.0
    return head + Slice(SMALL_KEY, "Small", "Smaller tokens", share, move, TokenMarks.SMALL)
}

/**
 * Source chip text, or null when there is nothing to flag (live data, or sample mode by choice).
 * A chip appears only for Cached, Offline or Viewing. [offline]: a live fetch failed and we fell
 * back to sample data.
 */
internal fun sourceLabel(s: PortfolioSnapshot, offline: Boolean = false): String? = when (s.source) {
    // Sample data always carries the shared SampleLabel instead (offline is in the banner).
    Source.SAMPLE -> null
    Source.LIVE -> null
    Source.CACHED -> "Cached " + runCatching {
        DateTimeFormatter.ofPattern("HH:mm").format(Instant.parse(s.updatedAt).atZone(ZoneId.systemDefault()))
    }.getOrDefault("")
}

@Composable
fun HomeScreen(
    state: HomeState,
    onToggleNight: () -> Unit,
    onOpenDemo: () -> Unit,
    onOpenToken: (String) -> Unit,
    modifier: Modifier = Modifier,
    onRefresh: () -> Unit = {},
    onConnect: () -> Unit = {},
    onOpenMoved: () -> Unit = {},
    viewing: String? = null,
    onViewingChip: () -> Unit = {},
    onSearch: () -> Unit = {},
    onSeeExample: () -> Unit = {},
    onTrySample: () -> Unit = {},
    /** Non-null while a connected wallet is showing the sample by choice: back to the wallet. */
    onBackToWallet: (() -> Unit)? = null,
) {
    val t = Terrarium.colors
    val snap = state.snapshot
    var currency by rememberSaveable { mutableStateOf(Currency.USD) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var showTip by rememberSaveable { mutableStateOf(false) }
    var showSay by rememberSaveable { mutableStateOf(false) }

    Box(modifier.fillMaxSize().background(t.bg)) {
        // soft radial glow behind the dome
        Box(
            Modifier.statusBarsPadding().padding(top = 20.dp).align(Alignment.TopCenter).fillMaxWidth().height(420.dp)
                .drawBehind {
                    drawRect(Brush.radialGradient(0f to t.glow, .66f to Color.Transparent, center = center, radius = size.minDimension / 2 * 1.06f))
                },
        )
        val scroll = rememberScrollState()
        val density = androidx.compose.ui.platform.LocalDensity.current.density
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
            Spacer(Modifier.height(64.dp))
            StatusBanner(
                state.issue, snap?.let { lastUpdatedText(it.updatedAt) }, onRefresh,
                Modifier.padding(horizontal = 20.dp, vertical = 4.dp), what = "garden", message = state.notice,
            )
            onBackToWallet?.let { back ->
                Row(
                    Modifier.padding(horizontal = 20.dp, vertical = 4.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(t.card).border(1.dp, t.border, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("You're trying sample data.", Modifier.weight(1f), fontFamily = Inter, fontSize = 13.sp, color = t.text2)
                    Text(
                        "Back to my wallet", Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = back).padding(6.dp),
                        fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = t.accent,
                    )
                }
            }
            if (snap == null) {
                // Loading: skeleton dome and placeholder rows.
                SkeletonDome(Modifier.align(Alignment.CenterHorizontally))
                Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SkeletonBlock(200.dp, 56.dp)
                    SkeletonBlock(null, 20.dp)
                    SkeletonBlock(null, 96.dp, radius = 20.dp)
                }
            } else {
                Dome(state, snap, currency, selected, showTip, showSay,
                    onSelect = { selected = if (selected == it) null else it; showSay = false },
                    onPill = { showTip = !showTip },
                    onCreature = { showSay = !showSay; selected = null },
                    onOpenToken = onOpenToken,
                )
                Vitals(state)
                Hero(snap, currency)
                if (state.emptyWallet) {
                    // Empty wallet: the creature in a bare garden and one line.
                    EmptyWalletCard(
                        state.creatureName,
                        onExample = onSeeExample.takeIf { viewing != com.tobirama.terrarium.data.ExampleWallet.ADDRESS },
                        onSample = onTrySample,
                    )
                    AddWidgetCard()
                } else {
                    ChangeRow(snap, currency) { currency = it }
                    Allocation(snap, selected) { selected = if (selected == it) null else it; showSay = false }
                    MovedCard(snap, currency, onOpenMoved)
                    AddWidgetCard()
                    snap.tokens.firstOrNull { it.risky }?.let { WeedCard(it) { onOpenToken(it.mint) } }
                }
                CoinGeckoAttribution(Modifier.padding(horizontal = 20.dp))
            }
            Spacer(Modifier.height(104.dp))
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
        Header(
            scrim = { HeaderScrim.alpha(scroll.value.toFloat(), density) },
            snap, onOpenDemo, onToggleNight, state.night, state.offline, state.loading,
            // In sample mode the chip opens Connect; otherwise it retries the live fetch.
            onChip = if (state.wallet == null) onConnect else onRefresh,
            chipAction = if (state.wallet == null) "Connect wallet" else "Refresh",
            viewing = viewing?.takeIf { state.viewOnly },
            onViewingChip = onViewingChip,
            onSearch = onSearch,
        )
    }
}

/** Header scrim: fully on after [FULL_DP] of scroll. Pure, so it is unit tested. */
internal object HeaderScrim {
    const val FULL_DP = 24f
    fun alpha(scrollPx: Float, density: Float): Float = (scrollPx / (FULL_DP * density)).coerceIn(0f, 1f)
}

@Composable
private fun Header(
    /** 0 at the top, 1 once scrolled; read in the draw phase so scrolling never recomposes. */
    scrim: () -> Float,
    snap: PortfolioSnapshot?,
    onOpenDemo: () -> Unit,
    onToggleNight: () -> Unit,
    night: Boolean,
    offline: Boolean,
    loading: Boolean,
    onChip: () -> Unit,
    chipAction: String,
    viewing: String? = null,
    onViewingChip: () -> Unit = {},
    onSearch: () -> Unit = {},
) {
    val t = Terrarium.colors
    Row(
        Modifier.fillMaxWidth().drawBehind {
            // Soft scrim that fades in as content scrolls under the wordmark row, plus a short
            // fade below it so nothing cuts off hard.
            val a = scrim()
            if (a > 0f) {
                drawRect(t.bg.copy(alpha = a))
                val fade = 16.dp.toPx()
                drawRect(
                    Brush.verticalGradient(listOf(t.bg.copy(alpha = a), t.bg.copy(alpha = 0f)), startY = size.height, endY = size.height + fade),
                    topLeft = androidx.compose.ui.geometry.Offset(0f, size.height),
                    size = androidx.compose.ui.geometry.Size(size.width, fade),
                )
            }
        }
            .statusBarsPadding().height(64.dp).padding(start = 20.dp, end = 20.dp, top = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Demo controls stay hidden: long-press the wordmark.
        Text(
            "terrarium",
            Modifier.combinedClickable(onClick = {}, onLongClick = onOpenDemo, onLongClickLabel = "Open demo controls"),
            fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, letterSpacing = 0.5.sp, color = t.text,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (snap != null && DataLabels.showsSample(snap.source)) SampleLabel()
            if (viewing != null) {
                // Read-only mode: say whose garden this is; tap to change or stop viewing.
                InfoChip(
                    "Viewing ${com.tobirama.terrarium.data.ViewedWallet.short(viewing)}",
                    Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClickLabel = "Change or stop viewing", onClick = onViewingChip),
                )
            } else snap?.let { sourceLabel(it, offline) }?.let { label ->
                InfoChip(
                    label,
                    Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClickLabel = chipAction, onClick = onChip),
                )
            }
            CircleIconButton(Icons.Search, "Look at any wallet", onSearch)
        }
    }
}

@Composable
private fun Dome(
    state: HomeState,
    snap: PortfolioSnapshot,
    currency: Currency,
    selected: String?,
    showTip: Boolean,
    showSay: Boolean,
    onSelect: (String) -> Unit,
    onPill: () -> Unit,
    onCreature: () -> Unit,
    onOpenToken: (String) -> Unit,
) {
    val still = rememberReduceMotion()
    val clock = rememberFrameClock(fps = 12, enabled = !still)
    val look = lookOf(state.creature)
    val plants = GardenLayout.plants(snap)
    val stable = snap.tokens.filter { it.stable && it.valueUsd > 0 }.maxByOrNull { it.valueUsd }
    val weed = snap.tokens.filter { it.risky }.maxByOrNull { it.valueUsd }
    val spec = SceneSpec(
        weather = state.weather, night = state.night, plants = plants,
        stableMark = stable?.let { TokenMarks.forSymbol(it.symbol) }, stableMint = stable?.mint,
        weedMint = weed?.mint, look = look,
    )
    val name = state.creatureName
    val c = state.creature
    val label = buildString {
        append("Terrarium, ${state.weather.demoLabel.lowercase()}, ${if (state.night) "night" else "daytime"}. ")
        append(plants.joinToString { it.symbol }.ifEmpty { "No plants yet" })
        if (plants.isNotEmpty()) append(" bloom with their logos. ")
        if (stable != null) append("${stable.symbol} floats on the pond. ")
        if (weed != null) append("A grey weed marks ${weed.symbol}. ")
    }
    // The creature is its own TalkBack target: name, mood and health, with the reasons.
    val creatureLabel = CreatureSpeech.describe(name, c, snap)
    val plantLabels = plants.associate { p ->
        val h = snap.tokens.first { it.mint == p.mint }
        p.mint to "${h.symbol} plant, ${sharePct(h.share)} of wallet, ${pct(h.change24h)} today"
    }
    Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.TopCenter) {
        GardenDome(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            spec = spec,
            changeText = pct(snap.change24hPct),
            sceneLabel = label,
            creatureLabel = creatureLabel,
            plantLabels = plantLabels,
            pondLabel = stable?.let { "${it.symbol} on the pond, ${sharePct(it.share)} of wallet" },
            weedLabel = weed?.let { "Weed: ${it.symbol}, GT Score ${it.gtScore ?: "unknown"}. Risk signal, not advice" },
            time = { clock.floatValue },
            still = still,
            showTip = showTip,
            onPill = onPill,
            onTap = { tap ->
                when (tap) {
                    is DomeTap.Plant -> onSelect(tap.mint)
                    DomeTap.Pond -> stable?.let { onSelect(it.mint) }
                    DomeTap.Weed -> weed?.let { onSelect(it.mint) }
                    DomeTap.Creature -> onCreature()
                }
            },
        ) {
            if (showSay) SpeechBubble(WhatMoved.creatureLine(snap), name)
            val slice = selected?.let { key -> slicesOf(snap).firstOrNull { it.key == key } ?: snap.tokens.firstOrNull { it.mint == key }?.toSlice() }
            if (slice != null) TokenPopup(slice, currency, onClose = { onSelect(slice.key) }, onDetails = { onOpenToken(slice.key) })
        }
    }
}

private fun TokenHolding.toSlice() = Slice(mint, symbol, name, share, change24h, TokenMarks.forSymbol(symbol, risky))

@Composable
private fun BoxScope.SpeechBubble(text: String, name: String) {
    val t = Terrarium.colors
    val bg = if (t.isNight) Color(0xBD0E0B1A) else Color(0xE0FFFFFF)
    // Announced when it appears, with who is speaking.
    Box(
        Modifier.offset(20.dp, 88.dp).width(156.dp)
            .clearAndSetSemantics { contentDescription = "$name says: $text"; liveRegion = LiveRegionMode.Polite },
    ) {
        Box(
            Modifier.clip(RoundedCornerShape(6.dp)).background(bg).border(2.dp, t.accent, RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Text(text, fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp, color = t.text)
        }
    }
}

@Composable
private fun BoxScope.TokenPopup(slice: Slice, currency: Currency, onClose: () -> Unit, onDetails: () -> Unit) {
    val t = Terrarium.colors
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.align(Alignment.BottomStart).padding(start = 10.dp, end = 10.dp, bottom = 64.dp).fillMaxWidth().height(64.dp)
            .drawBehind { drawRoundRect(Color(0x2E000000), Offset(0f, 4.dp.toPx()), size, androidx.compose.ui.geometry.CornerRadius(16.dp.toPx())) }
            .clip(shape).background(t.card).border(2.dp, t.accent, shape).padding(start = 6.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier.weight(1f).defaultMinSize(minHeight = 44.dp).clip(RoundedCornerShape(12.dp))
                .clickable(onClickLabel = "Close token card", role = Role.Button, onClick = onClose).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MarkTile(slice.mark)
            Column {
                Text(slice.name, color = t.text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(
                    buildAnnotatedString {
                        append("${sharePct(slice.share)} of wallet · ")
                        withStyle(SpanStyle(color = moveColor(slice.change24h), fontWeight = FontWeight.SemiBold)) { append(pct(slice.change24h)) }
                    },
                    color = t.muted, fontFamily = Inter, fontSize = 12.sp,
                )
            }
        }
        ChunkyButton("Details", onDetails, fill = t.accent, edge = Color(0x47000000), height = 44.dp)
    }
}

@Composable
private fun moveColor(v: Double): Color {
    val t = Terrarium.colors
    return when { v > 0.0 -> t.gain; v < 0.0 -> t.loss; else -> t.muted }
}

@Composable
private fun Vitals(state: HomeState) {
    // The chip names the weather's mood, unless the creature is sick (then it says so).
    val mood = if (state.creature.health == com.tobirama.terrarium.domain.Health.SICK) "Sick" else state.weather.moodChip
    val up = state.weather == Weather.SUNNY || state.weather == Weather.RAINBOW
    val flat = state.weather == Weather.PARTLY_CLOUDY
    Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        VitalChip(mood) {
            rect(1, 1, 6, 6, px(0xFF7F77DD)); rect(2, 3, 1, 2, px(0xFF1A1440)); rect(5, 3, 1, 2, px(0xFF1A1440))
            when {
                up -> rect(3, 5, 2, 1, px(0xFF1A1440))
                flat -> rect(3, 5, 2, 1, px(0xFF1A1440))
                else -> rect(3, 6, 2, 1, px(0xFF1A1440))
            }
        }
        VitalChip("${state.streakDays} ${if (state.streakDays == 1) "day" else "days"}") {
            rect(3, 0, 2, 1, px(0xFFFF6B3D)); rect(2, 1, 4, 2, px(0xFFFF6B3D)); rect(1, 3, 6, 4, px(0xFFFF6B3D))
            rect(2, 4, 4, 3, px(0xFFFFB43C)); rect(3, 5, 2, 2, px(0xFFFFE08A)); rect(2, 7, 4, 1, px(0xFFFF6B3D))
        }
        VitalChip("${state.seeds} seeds") {
            rect(3, 3, 2, 5, px(0xFF2F7D4A)); rect(0, 1, 4, 2, px(0xFF5FCB71)); rect(4, 0, 4, 2, px(0xFF5FCB71))
        }
    }
}

@Composable
private fun Hero(snap: PortfolioSnapshot, currency: Currency) {
    val t = Terrarium.colors
    val (sym, whole, cents) = heroParts(snap.totalUsd, currency, snap.fx.usdNgn)
    Row(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp).height(62.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(sym, fontFamily = Doto, fontWeight = FontWeight.Bold, fontSize = 30.sp, color = t.muted, modifier = Modifier.padding(bottom = 8.dp))
        Text(
            whole, fontFamily = Doto, fontWeight = FontWeight.Bold, fontSize = 54.sp, lineHeight = 62.sp, color = t.text,
            style = TextStyle(shadow = Shadow(t.glow, Offset.Zero, 28f)),
        )
        if (cents.isNotEmpty()) Text(cents, fontFamily = Doto, fontWeight = FontWeight.Bold, fontSize = 28.sp, color = t.muted, modifier = Modifier.padding(bottom = 8.dp))
    }
}

@Composable
private fun ChangeRow(snap: PortfolioSnapshot, currency: Currency, onCurrency: (Currency) -> Unit) {
    val t = Terrarium.colors
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = moveColor(snap.change24hPct), fontWeight = FontWeight.SemiBold)) { append(pct(snap.change24hPct)) }
                withStyle(SpanStyle(color = t.muted, fontWeight = FontWeight.Normal)) { append(" today") }
            },
            fontFamily = Inter, fontSize = 16.sp,
        )
        Segmented(listOf("USD", "NGN"), currency.ordinal, { onCurrency(Currency.entries[it]) })
    }
}

@Composable
private fun Allocation(snap: PortfolioSnapshot, selected: String?, onSelect: (String) -> Unit) {
    val t = Terrarium.colors
    val slices = slicesOf(snap)
    if (slices.isEmpty()) return
    val soil = if (t.isNight) listOf(0xFF4A3A6E, 0xFF3E3060, 0xFF342853, 0xFF2B2146, 0xFF231A3A)
    else listOf(0xFF8A5A3B, 0xFF7A4E33, 0xFF6B432B, 0xFF5C3924, 0xFF4D301F)
    val grass = if (t.isNight) Color(0xFF3F9B5A) else Color(0xFF4CAF50)
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp)) {
        Row(Modifier.fillMaxWidth().height(16.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            slices.forEachIndexed { i, s ->
                val first = i == 0; val last = i == slices.lastIndex
                val shape = RoundedCornerShape(
                    topStart = if (first) 6.dp else 3.dp, bottomStart = if (first) 6.dp else 3.dp,
                    topEnd = if (last) 6.dp else 3.dp, bottomEnd = if (last) 6.dp else 3.dp,
                )
                val dim = selected != null && selected != s.key
                Box(
                    Modifier.weight(s.share.toFloat().coerceAtLeast(0.01f)).height(16.dp).clip(shape)
                        .background(Color(soil[i % soil.size]).copy(alpha = if (dim) .45f else 1f)),
                ) { Box(Modifier.fillMaxWidth().height(4.dp).background(grass.copy(alpha = if (dim) .45f else 1f))) }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            slices.forEach { s ->
                val on = selected == s.key
                val shape = RoundedCornerShape(16.dp)
                Column(
                    Modifier.weight(1f).defaultMinSize(minHeight = 76.dp).clip(shape)
                        .background(if (on) t.selectedBg else t.card).border(2.dp, if (on) t.accent else t.border, shape)
                        .semantics { contentDescription = "${s.name}, ${(s.share * 100).toInt()} percent of wallet" }
                        .clickable(role = Role.Button) { onSelect(s.key) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                ) {
                    MarkTile(s.mark)
                    if (s.symbol.length <= 4) {
                        Text("${s.symbol} ${sharePct(s.share)}", color = t.text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1)
                    } else {
                        // Long symbols: name on one line (ellipsized), share below, so neither is cut off.
                        Text(s.symbol, Modifier.padding(horizontal = 4.dp), color = t.text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text(sharePct(s.share), color = t.text2, fontFamily = Inter, fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun MovedCard(snap: PortfolioSnapshot, currency: Currency, onOpen: () -> Unit) {
    val t = Terrarium.colors
    val top = WhatMoved.topInDirection(snap) ?: return
    Row(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp).fillMaxWidth().defaultMinSize(minHeight = 64.dp)
            .card(t.border, t.card).clickable(role = Role.Button, onClickLabel = "See what moved", onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MarkTile(TokenMarks.forSymbol(top.token.symbol, top.token.risky))
        Text(WhatMoved.title(snap), Modifier.weight(1f), color = t.text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        Text(signedMoney(top.usd, currency, snap.fx.usdNgn), color = moveColor(top.usd), fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Icon(Icons.Chevron, null, tint = t.muted, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun WeedCard(token: TokenHolding, onCheck: () -> Unit) {
    val t = Terrarium.colors
    Row(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp).fillMaxWidth().defaultMinSize(minHeight = 72.dp)
            .card(Color(0x8CF2A93B), Brand.Warn.copy(alpha = if (t.isNight) .12f else .14f))
            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MarkTile(TokenMarks.WEED)
        Column(Modifier.weight(1f)) {
            Text("${token.symbol} looks risky", color = t.text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(
                "GT Score ${token.gtScore ?: "?"} · Risk signal, not advice",
                color = t.text2, fontFamily = Inter, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp),
            )
        }
        ChunkyButton("Check", onCheck, fill = Brand.Warn, edge = Brand.WarnDark, textColor = Brand.Ink)
    }
}

