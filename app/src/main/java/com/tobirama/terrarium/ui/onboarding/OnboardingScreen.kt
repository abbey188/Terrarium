package com.tobirama.terrarium.ui.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tobirama.terrarium.data.CreatureNames
import com.tobirama.terrarium.ui.components.ChunkyButton
import com.tobirama.terrarium.ui.components.CircleIconButton
import com.tobirama.terrarium.ui.components.Icons
import com.tobirama.terrarium.ui.creature.CreatureLook
import com.tobirama.terrarium.ui.creature.drawCreature
import com.tobirama.terrarium.ui.garden.rememberFrameClock
import com.tobirama.terrarium.ui.garden.rememberReduceMotion
import com.tobirama.terrarium.ui.garden.skyColors
import com.tobirama.terrarium.domain.Weather
import com.tobirama.terrarium.ui.pixel.ComposeSink
import com.tobirama.terrarium.ui.pixel.PixelSink
import com.tobirama.terrarium.ui.pixel.px
import com.tobirama.terrarium.ui.theme.Inter
import com.tobirama.terrarium.ui.theme.Pixelify
import com.tobirama.terrarium.ui.theme.Terrarium

/** Onboarding steps (docs/design/Onboarding.dc.html). DONE is the "Welcome home" card. */
enum class OnboardingStep { WELCOME, CONNECT, HATCH, NAME, SIGN, DONE }

/**
 * First run: Welcome -> Connect (or sample) -> Hatch (tap the seed, skippable) -> Name -> Home.
 * Also reused from Home: the Sample data chip opens CONNECT, and a newly connected wallet with
 * no stored name starts at HATCH.
 */
@Composable
fun OnboardingScreen(
    start: OnboardingStep,
    look: CreatureLook,
    night: Boolean,
    connecting: Boolean,
    connectError: String?,
    connectedAddress: String?,
    onToggleNight: () -> Unit,
    onConnect: () -> Unit,
    /** Sample path from Connect; [closeable] screens close instead (back to Home). */
    onSample: () -> Unit,
    onName: (String) -> Unit,
    onFinish: () -> Unit,
    closeable: Boolean = false,
    onClose: () -> Unit = {},
    /** Read-only "look at any wallet" from the Connect step. */
    onLookAtWallet: () -> Unit = {},
    /** Onboarding already finished once on this device: Connect goes straight to Home, no hatch again. */
    returning: Boolean = false,
    /** A connected wallet (not sample, not view-only) gets the optional first check-in step. */
    canSign: Boolean = false,
    /** Asks the wallet to sign today's check-in; reports true if signed. Never required. */
    onSign: (onResult: (Boolean) -> Unit) -> Unit = { it(false) },
) {
    val t = Terrarium.colors
    var step by rememberSaveable(start) { mutableStateOf(start) }
    var taps by rememberSaveable { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf(CreatureNames.SUGGESTIONS[0]) }
    var savedName by rememberSaveable { mutableStateOf(name) }
    /** SIGN step: null = not tried, true = signed, false = cancelled or failed (still free to go on). */
    var signResult by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var signing by rememberSaveable { mutableStateOf(false) }
    val total = if (canSign) 4 else 3
    val dots = total + 1

    // A successful connect moves on to the hatch.
    LaunchedEffect(connectedAddress, step) {
        if (step == OnboardingStep.CONNECT && connectedAddress != null) {
            if (returning) onFinish() else { step = OnboardingStep.HATCH; taps = 0 }
        }
    }
    val hatched = step == OnboardingStep.NAME || step == OnboardingStep.SIGN || step == OnboardingStep.DONE || (step == OnboardingStep.HATCH && taps >= 3)
    val index = when (step) {
        OnboardingStep.WELCOME -> 0; OnboardingStep.CONNECT -> 1; OnboardingStep.HATCH -> 2; OnboardingStep.NAME -> 3
        OnboardingStep.SIGN -> 4; OnboardingStep.DONE -> dots - 1
    }

    Box(Modifier.fillMaxSize().background(t.bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            // progress dots + day/night
            Row(Modifier.fillMaxWidth().height(64.dp).padding(start = 20.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).semantics { contentDescription = "Step ${index + 1} of $dots" },
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    repeat(dots) { i ->
                        Box(Modifier.height(8.dp).width(if (i == index) 22.dp else 8.dp).clip(RoundedCornerShape(4.dp)).background(if (i <= index) t.accent else t.border))
                    }
                }
                if (closeable) {
                    CircleIconButton(Icons.Close, "Close", onClose)
                    Spacer(Modifier.width(8.dp))
                }
            }

            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                HatchStage(
                    night = night, hatched = hatched, taps = if (step == OnboardingStep.HATCH) taps else 0, look = look,
                    onTapSeed = { if (step == OnboardingStep.HATCH && taps < 3) taps++ },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                val (eyebrow, title, body) = when (step) {
                    OnboardingStep.WELCOME -> Triple(
                        "TERRARIUM", "Your portfolio, alive on your home screen",
                        "A tiny garden that grows with your wallet. Read only: Terrarium never holds your keys.",
                    )
                    OnboardingStep.CONNECT -> Triple(
                        "STEP 1 OF $total", "Connect your Seeker wallet",
                        "We read your public balances and ask for one free signed message. No transactions, no keys.",
                    )
                    OnboardingStep.HATCH -> {
                        val lines = listOf(
                            "Something is in the seed" to "Tap the seed to help it hatch.",
                            "It is moving" to "Keep tapping.",
                            "Almost there" to "One more tap.",
                            "It hatched" to "Say hello to your creature.",
                        )
                        Triple("STEP 2 OF $total", lines[taps.coerceIn(0, 3)].first, lines[taps.coerceIn(0, 3)].second)
                    }
                    OnboardingStep.NAME -> Triple("STEP 3 OF $total", "What will you call it?", "Only you see this name. It stays on your device.")
                    OnboardingStep.SIGN -> Triple(
                        "STEP 4 OF 4 · OPTIONAL", "Sign your first check-in",
                        when (signResult) {
                            true -> "Signed. Day 1 of your streak is in. It cost nothing and moved nothing."
                            false -> "Not signed, and that's fine. You can check in any day from the Streak tab."
                            null -> "A free message, not a transaction. Your wallet signs one line with today's date; nothing is sent or spent."
                        },
                    )
                    OnboardingStep.DONE -> Triple(
                        "ALL SET", "Welcome home, $savedName",
                        "Add the widget to your home screen to keep an eye on each other.",
                    )
                }
                Column(
                    Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(eyebrow, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = .8.sp, color = t.accent)
                    Text(title, Modifier.semantics { heading() }, fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp, color = t.text)
                    Text(body, fontFamily = Inter, fontSize = 15.sp, lineHeight = 22.sp, color = t.text2)
                    if (step == OnboardingStep.CONNECT && connectError != null) {
                        Text(connectError, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = t.loss)
                    }
                }
                if (step == OnboardingStep.NAME) NameField(name, onChange = { name = it }, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp))
            }

            // actions
            Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp, top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                fun next(s: OnboardingStep) { step = s; taps = 0 }
                when (step) {
                    OnboardingStep.WELCOME -> Primary("Get started") { next(OnboardingStep.CONNECT) }
                    OnboardingStep.CONNECT -> {
                        Primary(if (connecting) "Connecting…" else "Connect with Seeker", enabled = !connecting, onClick = onConnect)
                        Secondary(if (closeable) "Keep sample data" else "Try sample data") {
                            if (closeable) onClose() else { onSample(); if (returning) onFinish() else next(OnboardingStep.HATCH) }
                        }
                        Secondary("Look at any wallet", onLookAtWallet)
                    }
                    OnboardingStep.HATCH -> {
                        Primary(if (taps >= 3) "Meet your creature" else "Tap the seed") {
                            if (taps >= 3) next(OnboardingStep.NAME) else taps++
                        }
                        if (taps < 3) Secondary("Skip") { next(OnboardingStep.NAME) }
                    }
                    OnboardingStep.NAME -> {
                        val clean = CreatureNames.clean(name)
                        val after = if (canSign) OnboardingStep.SIGN else OnboardingStep.DONE
                        Primary("Name it", enabled = clean != null) { clean?.let { savedName = it; onName(it); next(after) } }
                        Secondary("Skip, use ${CreatureNames.SUGGESTIONS[0]}") {
                            savedName = CreatureNames.SUGGESTIONS[0]; onName(savedName); next(after)
                        }
                    }
                    OnboardingStep.SIGN -> {
                        // Optional: a failure or cancel only changes the text; Skip/Continue always works.
                        if (signResult == true) Primary("Continue") { next(OnboardingStep.DONE) }
                        else {
                            Primary(if (signing) "Waiting for your wallet…" else if (signResult == false) "Try again" else "Sign", enabled = !signing) {
                                signing = true
                                onSign { ok -> signing = false; signResult = ok }
                            }
                            Secondary(if (signResult == false) "Continue without signing" else "Skip") { signing = false; next(OnboardingStep.DONE) }
                        }
                    }
                    OnboardingStep.DONE -> Primary("Go to Home", onClick = onFinish)
                }
            }
        }
    }
}

@Composable
private fun Primary(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    val t = Terrarium.colors
    ChunkyButton(
        label, { if (enabled) onClick() }, Modifier.fillMaxWidth(),
        fill = if (enabled) t.accent else t.border, edge = if (enabled) t.accentDark else t.border, height = 52.dp,
    )
}

@Composable
private fun Secondary(label: String, onClick: () -> Unit) {
    val t = Terrarium.colors
    Box(
        Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = t.text2) }
}

/** Name field with a 12-character counter, a reroll button and suggestion chips. */
@Composable
private fun NameField(name: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val t = Terrarium.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(16.dp)).background(t.card)
                    .border(2.dp, t.accent, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicTextField(
                    value = name,
                    onValueChange = { onChange(it.take(CreatureNames.MAX)) },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, color = t.text),
                    cursorBrush = SolidColor(t.accent),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(),
                    modifier = Modifier.weight(1f).semantics { contentDescription = "Creature name" },
                )
                Text("${name.length}/${CreatureNames.MAX}", fontFamily = Inter, fontSize = 12.sp, color = t.muted)
            }
            Box(
                Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(t.card).border(1.dp, t.border, RoundedCornerShape(16.dp))
                    .clickable(role = Role.Button, onClickLabel = "Suggest another name") {
                        val i = CreatureNames.SUGGESTIONS.indexOf(name)
                        onChange(CreatureNames.SUGGESTIONS[(i + 1).mod(CreatureNames.SUGGESTIONS.size)])
                    }.semantics { contentDescription = "Suggest another name" },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Dice, null, Modifier.size(24.dp), tint = t.accent) }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CreatureNames.SUGGESTIONS.forEach { n ->
                val on = n == name
                Box(
                    Modifier.height(36.dp).clip(RoundedCornerShape(12.dp)).background(if (on) t.accent else t.card)
                        .border(1.dp, if (on) t.accent else t.border, RoundedCornerShape(12.dp))
                        .semantics { selected = on }.clickable(role = Role.Button) { onChange(n) }.padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(n, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = if (on) Color.White else t.text2) }
            }
        }
    }
}

/** The board's 320 dp stage: sky, ground, the seed (cracking per tap) or the hatched creature. */
@Composable
private fun HatchStage(night: Boolean, hatched: Boolean, taps: Int, look: CreatureLook, onTapSeed: () -> Unit, modifier: Modifier) {
    val t = Terrarium.colors
    val sky = skyColors(Weather.SUNNY, night)
    val still = rememberReduceMotion()
    val clock = rememberFrameClock(12, enabled = !still)
    Box(
        modifier.fillMaxWidth().height(320.dp).clip(RoundedCornerShape(24.dp)).border(2.dp, t.accent, RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(0f to Color(sky[0]), .6f to Color(sky[1]), 1f to Color(sky[2]))),
    ) {
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(40.dp)
                .background(if (night) Color(0xFF2E6B45) else Color(0xFF4CAF50)),
        ) { Box(Modifier.fillMaxWidth().height(3.dp).background(if (night) Color(0xFF3F9B5A) else Color(0xFF2F8F3A))) }
        if (!hatched) {
            Canvas(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 36.dp).size(120.dp)
                    .clickable(role = Role.Button, onClickLabel = "Tap the seed", onClick = onTapSeed)
                    .semantics { contentDescription = "Seed, ${3 - taps} taps to hatch" },
            ) {
                val tt = clock.floatValue
                // shake once tapping starts (board: .5 s, five positions)
                val dx = if (taps > 0 && !still) intArrayOf(0, -2, 2, -2, 2)[((tt % .5f) / .1f).toInt().coerceIn(0, 4)] else 0
                val dy = if (taps > 0 && !still && ((tt % .5f) / .1f).toInt() == 3) 1 else 0
                drawSeed(ComposeSink(this, size.width / 16f, dx * size.width / 16f, dy * size.width / 16f), taps)
            }
        } else {
            Canvas(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp).size(220.dp, 253.dp).clearAndSetSemantics { contentDescription = "Your creature" },
            ) { drawCreature(ComposeSink(this, size.width / 40f), look, clock.floatValue, still) }
        }
    }
}

/** 16x16 seed from the board, with crack layers after the first and second taps. */
private fun drawSeed(s: PixelSink, taps: Int) {
    s.rect(3, 14, 10, 1, px(0xFF000000), .25f)
    val edge = px(0xFF5A3A22)
    intArrayOf(6, 2, 4, 1, 4, 3, 2, 1, 10, 3, 2, 1, 3, 4, 1, 2, 12, 4, 1, 2, 2, 6, 1, 4, 13, 6, 1, 4, 3, 10, 1, 2, 12, 10, 1, 2, 4, 12, 2, 1, 10, 12, 2, 1, 6, 13, 4, 1)
        .toList().chunked(4).forEach { (x, y, w, h) -> s.rect(x, y, w, h, edge) }
    val body = px(0xFFB9824E)
    intArrayOf(6, 3, 4, 1, 4, 4, 8, 2, 3, 6, 10, 4, 4, 10, 8, 2, 6, 12, 4, 1).toList().chunked(4).forEach { (x, y, w, h) -> s.rect(x, y, w, h, body) }
    val hi = px(0xFFD9A66E)
    s.rect(5, 4, 3, 1, hi); s.rect(4, 5, 2, 2, hi); s.rect(4, 7, 1, 2, hi)
    val dark = px(0xFF8F5E34)
    s.rect(9, 9, 3, 2, dark); s.rect(7, 11, 3, 1, dark); s.rect(11, 7, 1, 2, dark)
    val crack = px(0xFF3B2414)
    if (taps >= 2) { val glow = px(0xFFFFE9A8); s.rect(7, 6, 2, 3, glow); s.rect(6, 5, 1, 1, glow); s.rect(9, 8, 1, 1, glow) }
    if (taps >= 1) { s.rect(7, 5, 1, 2, crack); s.rect(8, 7, 1, 1, crack); s.rect(6, 8, 1, 2, crack) }
    if (taps >= 2) { s.rect(9, 5, 1, 2, crack); s.rect(10, 7, 1, 2, crack); s.rect(8, 9, 1, 1, crack) }
}
