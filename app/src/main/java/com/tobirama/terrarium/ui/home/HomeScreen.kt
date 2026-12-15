package com.tobirama.terrarium.ui.home

import com.tobirama.terrarium.ui.components.navBottomPadding

import androidx.compose.ui.layout.layout

import com.tobirama.terrarium.ui.components.NAV_CLEARANCE

import com.tobirama.terrarium.data.DataAge

import androidx.compose.foundation.layout.navigationBarsPadding

import androidx.compose.runtime.LaunchedEffect

import androidx.compose.material3.pulltorefresh.PullToRefreshBox

import androidx.compose.material3.SnackbarResult

import androidx.compose.material3.SnackbarHostState

import androidx.compose.material3.SnackbarHost

import androidx.compose.material3.SnackbarDuration

import androidx.compose.material3.Snackbar

import com.tobirama.terrarium.ui.garden.skyIsDark

import com.tobirama.terrarium.ui.garden.HomeScene

import androidx.compose.foundation.layout.asPaddingValues

import androidx.compose.runtime.derivedStateOf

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

/** A slice of the allocation bar: one of the top 4 holdings by value, or "Other" (the rest). */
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
    val head = sorted.take(top).map { Slice(it.mint, it.symbol, it.name, it.share, it.change24h, TokenMarks.forSymbol(it.symbol, it.risky, it.mint)) }
    val rest = sorted.drop(top)
    if (rest.isEmpty()) return head
    val share = rest.sumOf { it.share }
    val move = if (share > 0) rest.sumOf { it.share * it.change24h } / share else 0.0
    return head + Slice(SMALL_KEY, "Other", "Other tokens", share, move, TokenMarks.SMALL)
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

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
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

    val snackbar = remember { SnackbarHostState() }
    var pulling by remember { mutableStateOf(false) }
    LaunchedEffect(state.loading) { if (!state.loading) pulling = false }
    LaunchedEffect(state.refreshFailures) {
        if (state.refreshFailures > 0) {
            val r = snackbar.showSnackbar(state.notice ?: "Couldn't refresh", actionLabel = "Retry", duration = SnackbarDuration.Short)
            if (r == SnackbarResult.ActionPerformed) onRefresh()
        }
    }

    Box(modifier.fillMaxSize().background(t.bg)) {
        val scroll = rememberScrollState()
        val density = androidx.compose.ui.platform.LocalDensity.current.density
        val scrimmed by remember { derivedStateOf { scroll.value > 24 * density } }
        PullToRefreshBox(isRefreshing = pulling && state.loading, onRefresh = { pulling = true; onRefresh() }, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            if (snap == null) {
                Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
                Spacer(Modifier.height(64.dp))
                if (state.loadFailed && !state.loading) {
                    // A real wallet that couldn't load and has nothing cached: no sample stand-in.
                    Column(Modifier.fillMaxWidth().padding(top = 48.dp, start = 24.dp, end = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Couldn't load your garden.", fontFamily = Inter, fontSize = 16.sp, color = t.text)
                        state.notice?.let { Text(it, Modifier.padding(top = 4.dp), fontFamily = Inter, fontSize = 13.sp, color = t.muted) }
                        Text(
                            "Retry", Modifier.padding(top = 8.dp).clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onRefresh).padding(12.dp),
                            fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = t.accent,
                        )
                    }
                } else {
                    // Loading: skeleton dome and placeholder rows.
                    SkeletonDome(Modifier.align(Alignment.CenterHorizontally))
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SkeletonBlock(200.dp, 56.dp)
                        SkeletonBlock(null, 20.dp)
                        SkeletonBlock(null, 96.dp, radius = 20.dp)
                    }
                }
            } else {
                Dome(state, snap, currency, selected, showTip, showSay,
                    onSelect = { selected = if (selected == it) null else it; showSay = false },
                    onPill = { showTip = !showTip },
                    onCreature = { showSay = !showSay; selected = null },
                    onOpenToken = onOpenToken,
                )
                if (state.emptyWallet) {
                    // Empty wallet: a shorter scene, then plain text and the two real buttons, all
                    // above the fold and clear of the floating nav; no $0.00 headline.
                    EmptyWalletCard(
                        state.creatureName,
                        onExample = onSeeExample.takeIf { viewing != com.tobirama.terrarium.data.ExampleWallet.ADDRESS },
                        onSample = onTrySample,
                    )
                    Vitals(state)
                    AddWidgetCard()
                } else {
                Vitals(state)
                // Notice slot: below the stats, so the scene never shifts when one appears.
                // (Cached data shows silently; a failed refresh is a short snackbar instead.)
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
                Hero(snap, currency)
                DataAge.label(snap, java.time.Instant.now())?.let { age ->
                    Text(age, Modifier.padding(start = 20.dp, top = 2.dp), fontFamily = Inter, fontSize = 12.sp, color = t.muted)
                }
                    // Order: hero, today's headline, performance, top movers, allocation, risk,
                    // what moved, add-widget (until placed), attribution.
                    ChangeRow(snap, currency) { currency = it }
                    PerformanceCard(state.performance, sample = DataLabels.showsSample(snap.source))
                    TopMoversCard(snap, onOpenToken)
                    AllocationCard(snap, onOpenToken)
                    RiskCard(snap, onOpenToken)
                    MovedLine(snap, currency, onOpenMoved)
                    AddWidgetCard()
                }
                CoinGeckoAttribution(Modifier.padding(horizontal = 20.dp))
            }
            Spacer(Modifier.height(navBottomPadding()))
        }
        }
        // A failed refresh: a short, self-dismissing note with Retry (cached data stays on screen).
        SnackbarHost(
            snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = NAV_CLEARANCE),
        ) { data ->
            Snackbar(
                data, containerColor = t.card, contentColor = t.text, actionColor = t.accent,
                shape = RoundedCornerShape(16.dp), modifier = Modifier.padding(horizontal = 20.dp).border(1.dp, t.border, RoundedCornerShape(16.dp)),
            )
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
            // On the sky: light text on a dark sky, dark on a light one; the page colour once scrolled.
            onSkyText = snap?.let { if (skyIsDark(state.weather, state.night)) Color(0xFFF4F1FF) else Color(0xFF1A1440) },
            scrimmed = scrimmed,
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
    /** Wordmark colour over the sky (null: no scene, use the theme text colour). */
    onSkyText: Color? = null,
    /** True once the scrim is mostly in: text goes back to the theme colour. */
    scrimmed: Boolean = false,
) {
    val t = Terrarium.colors
    val wordmark = if (scrimmed || onSkyText == null) t.text else onSkyText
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
            fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, letterSpacing = 0.5.sp, color = wordmark,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (snap != null && DataLabels.showsSample(snap.source)) SampleLabel()
            if (viewing != null) {
                // Read-only mode: say whose garden this is; tap to change or stop viewing.
                InfoChip(
                    "Viewing ${com.tobirama.terrarium.data.ViewedWallet.short(viewing)}",
                    Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClickLabel = "Change or stop viewing", onClick = onViewingChip),
                )
            }
            // No Cached chip on Home: cached data shows quietly; a failed refresh is a snackbar.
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
    val look = lookOf(state.creature, state.palette)
    val plants = GardenLayout.plants(snap)
    val stable = snap.tokens.filter { it.stable && it.valueUsd > 0 }.maxByOrNull { it.valueUsd }
    val weed = snap.tokens.filter { it.risky }.maxByOrNull { it.valueUsd }
    val spec = SceneSpec(
        weather = state.weather, night = state.night, plants = plants,
        stableMark = stable?.let { TokenMarks.forSymbol(it.symbol, mint = it.mint) }, stableMint = stable?.mint,
        weedMint = weed?.mint, look = look,
        sprouts = state.seedSymbols.take(GardenLayout.SPROUT_SLOTS).map { TokenMarks.forSymbol(it) },
    )
    val name = state.creatureName
    val c = state.creature
    val label = buildString {
        append("Terrarium, ${state.weather.demoLabel.lowercase()}, ${if (state.night) "night" else "daytime"}. ")
        append(plants.joinToString { it.symbol }.ifEmpty { "No plants yet" })
        if (state.seedSymbols.isNotEmpty()) append(". Seeds sprouting: ${state.seedSymbols.joinToString()}")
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
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        HomeScene(
            topInset = topInset,
            pageBg = Terrarium.colors.bg,
            showPill = !state.emptyWallet,
            rows = if (state.emptyWallet) com.tobirama.terrarium.ui.garden.EMPTY_ROWS else com.tobirama.terrarium.ui.garden.SCENE_H,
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

private fun TokenHolding.toSlice() = Slice(mint, symbol, name, share, change24h, TokenMarks.forSymbol(symbol, risky, mint))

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
    // One recessed strip, three equal columns: small muted label, value in the text colour.
    // The chip names the weather's mood, unless the creature is sick (then it says so).
    val t = Terrarium.colors
    val mood = if (state.creature.health == com.tobirama.terrarium.domain.Health.SICK) "Sick" else state.weather.moodChip
    val days = state.streakDays?.let { "$it ${if (it == 1) "day" else "days"}" } ?: "–"
    val seeds = "${state.seeds}"
    Row(
        Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(t.bg).background(Color.Black.copy(alpha = if (t.isNight) .22f else .045f))
            .padding(vertical = 12.dp),
    ) {
        listOf("Mood" to mood, "Streak" to days, "Seeds" to seeds).forEach { (label, value) ->
            Column(
                Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = "$label: $value" },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(label, fontFamily = Inter, fontSize = 12.sp, color = t.muted)
                Text(value, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = t.text, maxLines = 1)
            }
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
