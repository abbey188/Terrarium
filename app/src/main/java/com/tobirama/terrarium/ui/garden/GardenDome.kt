package com.tobirama.terrarium.ui.garden

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.unit.times

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import com.tobirama.terrarium.domain.Weather
import com.tobirama.terrarium.ui.pixel.ComposeSink
import com.tobirama.terrarium.ui.pixel.PixelSink
import com.tobirama.terrarium.ui.pixel.px
import com.tobirama.terrarium.ui.theme.Inter
import com.tobirama.terrarium.ui.theme.Terrarium

/** Open sky above the art, so the weather pill never covers the scene. */
val SKY_EXTRA = 28.dp

sealed interface DomeTap {
    data class Plant(val mint: String) : DomeTap
    data object Pond : DomeTap
    data object Weed : DomeTap
    data object Creature : DomeTap
}

private class PillStyle(val bg: Brush, val text: Color, val dot: Color, val border: Color)

private fun pillStyle(w: Weather): PillStyle {
    fun c(v: Long) = Color(v)
    return w.pick(
        PillStyle(Brush.linearGradient(listOf(c(0xFFFFE9A8), c(0xFFFFE9A8))), c(0xFF5A3A00), c(0xFFE8A300), c(0xFFE8C25A)),
        PillStyle(Brush.linearGradient(listOf(c(0xFFD6E2F0), c(0xFFD6E2F0))), c(0xFF1F3350), c(0xFF4F7DB5), c(0xFFA9BEDB)),
        PillStyle(Brush.linearGradient(listOf(c(0xFFCFDAE4), c(0xFFCFDAE4))), c(0xFF1E2F40), c(0xFF5B7A95), c(0xFFA4B5C6)),
        PillStyle(Brush.linearGradient(listOf(c(0xFF2B1B4A), c(0xFF2B1B4A))), c(0xFFFFD6D9), c(0xFFFF5A6A), c(0xFFFF5A6A)),
        PillStyle(
            Brush.horizontalGradient(listOf(c(0xFFFFD6E5), c(0xFFFFF1B8), c(0xFFC9F2D4), c(0xFFCFE6FF), c(0xFFE3D4FF))),
            c(0xFF2A1E4D), c(0xFF7B5CFF), c(0xFFC9B8F5),
        ),
    )
}

/**
 * The glass dome on its wooden stand, as wide as its modifier allows (the art scales with the
 * width; Home draws it edge to edge, about 2.5 dp per art pixel on a phone). [overlay]
 * draws inside the dome (speech bubble, token card).
 */
@Composable
fun GardenDome(
    spec: SceneSpec,
    changeText: String,
    sceneLabel: String,
    time: () -> Float,
    still: Boolean,
    showTip: Boolean,
    onPill: () -> Unit,
    onTap: (DomeTap) -> Unit,
    modifier: Modifier = Modifier,
    /** TalkBack: the creature's spoken description, and labels for plants (by mint), pond and weed. */
    creatureLabel: String = "",
    plantLabels: Map<String, String> = emptyMap(),
    pondLabel: String? = null,
    weedLabel: String? = null,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    val t = Terrarium.colors
    val night = spec.night
    // Fills the width it is given (edge to edge on Home). The art scales with the width, so the
    // creature and plants grow with it; [SKY_EXTRA] of open sky on top leaves room for the pill.
    BoxWithConstraints(modifier) {
    val domeW = maxWidth
    val art = (domeW - 4.dp) / SCENE_W  // dp per art pixel
    val domeH = art * SCENE_H + 4.dp + SKY_EXTRA
    val standW = domeW + 28.dp
    Box(Modifier.width(domeW).height(domeH + 28.dp)) {
        // wooden stand
        Canvas(Modifier.align(Alignment.TopCenter).offset(y = domeH - 8.dp).requiredWidth(standW).height(40.dp)) {
            val woodA = Color(if (night) 0xFF6B4A33 else 0xFFB07A4F)
            val woodB = Color(if (night) 0xFF4F3524 else 0xFF8A5A3B)
            val woodC = Color(if (night) 0xFF33221A else 0xFF5E3B26)
            val shadow = if (night) Color(0x80000000) else Color(0x593C2416)
            val r = CornerRadius(14.dp.toPx())
            val h = 34.dp.toPx()
            drawRoundRect(shadow, Offset(0f, 6.dp.toPx()), Size(size.width, h), r)
            drawRoundRect(Brush.verticalGradient(0f to woodA, .55f to woodB, 1f to woodC, endY = h), Offset.Zero, Size(size.width, h), r)
            drawRoundRect(woodC, Offset.Zero, Size(size.width, h), r, style = Stroke(2.dp.toPx()))
            val s = ComposeSink(this, 2.dp.toPx(), 2.dp.toPx(), 2.dp.toPx())
            val hi = if (night) px(0xFF8A6246) else px(0xFFD9A574)
            intArrayOf(10, 12, 44, 6, 82, 14, 122, 8, 146, 6).toList().chunked(2).forEach { (x, w) -> s.rect(x, 2, w, 1, hi) }
            val grain = woodC.toArgb()
            intArrayOf(22, 9, 14, 64, 10, 10, 102, 9, 16, 136, 10, 8).toList().chunked(3).forEach { (x, y, w) -> s.rect(x, y, w, 1, grain, .5f) }
            s.rect(4, 5, 3, 4, px(0xFFF5C84B)); s.rect(162, 5, 3, 4, px(0xFFF5C84B))
            s.rect(4, 5, 1, 1, px(0xFFFFF3A0)); s.rect(162, 5, 1, 1, px(0xFFFFF3A0))
        }

        val shape = RoundedCornerShape(topStart = domeW / 2, topEnd = domeW / 2, bottomStart = 22.dp, bottomEnd = 22.dp)
        Box(
            Modifier
                .width(domeW).height(domeH)
                .clip(shape)
                .border(2.dp, t.accent, shape)
                .padding(2.dp),
        ) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .semantics { contentDescription = sceneLabel }
                    .pointerInput(spec) {
                        detectTapGestures { p ->
                            val sc = size.width / SCENE_W.toFloat()
                            val x = p.x / sc
                            val y = (p.y - (size.height - SCENE_H * sc)) / sc  // art is bottom-aligned
                            fun hit(b: FloatArray) = x >= b[0] && x <= b[2] && y >= b[1] && y <= b[3]
                            val plant = spec.plants.firstOrNull { hit(GardenLayout.plantBounds(it, spec.weather)) }
                            when {
                                plant != null -> onTap(DomeTap.Plant(plant.mint))
                                hit(GardenLayout.creatureBounds) -> onTap(DomeTap.Creature)
                                spec.stableMint != null && hit(GardenLayout.pondBounds) -> onTap(DomeTap.Pond)
                                spec.weedMint != null && hit(GardenLayout.weedBounds) -> onTap(DomeTap.Weed)
                            }
                        }
                    },
            ) {
                val sc = size.width / SCENE_W
                val sky = skyColors(spec.weather, spec.night)
                drawRect(Color(sky[0]))
                // the art is bottom-aligned (xMidYMax slice), so extra height shows sky on top
                val oy = size.height - SCENE_H * sc
                val sink: PixelSink = ComposeSink(this, sc, 0f, oy)
                drawGarden(sink, spec, time(), still)
            }
            // TalkBack targets over the art: invisible, they take no touches (taps still reach
            // the canvas) but each can be focused and activated like the tap it mirrors.
            @Composable
            fun Target(b: FloatArray, label: String, action: String, tap: DomeTap) {
                Box(
                    // art coordinates -> dp: scale, then shift down by the extra sky
                    Modifier.offset(art * b[0], art * b[1] + SKY_EXTRA).size(art * (b[2] - b[0]), art * (b[3] - b[1]))
                        .semantics {
                            contentDescription = label
                            role = Role.Button
                            onClick(action) { onTap(tap); true }
                        },
                )
            }
            if (creatureLabel.isNotEmpty()) Target(GardenLayout.creatureBounds, creatureLabel, "hear what moved", DomeTap.Creature)
            spec.plants.forEach { p ->
                Target(GardenLayout.plantBounds(p, spec.weather), plantLabels[p.mint] ?: p.symbol, "open ${p.symbol}", DomeTap.Plant(p.mint))
            }
            if (spec.stableMint != null && pondLabel != null) Target(GardenLayout.pondBounds, pondLabel, "open", DomeTap.Pond)
            if (spec.weedMint != null && weedLabel != null) Target(GardenLayout.weedBounds, weedLabel, "check it", DomeTap.Weed)

            // glass highlights
            Box(
                Modifier.offset(20.dp, 42.dp).width(12.dp).height(84.dp).rotate(16f)
                    .background(Color(0x29FFFFFF), RoundedCornerShape(12.dp)),
            )
            Box(Modifier.offset(42.dp, 24.dp).size(8.dp).background(Color(0x47FFFFFF), CircleShape))

            // weather pill
            val ps = pillStyle(spec.weather)
            Column(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.height(44.dp)
                        .semantics { role = Role.Button; contentDescription = "Weather status: ${spec.weather.caption} $changeText" }
                        .clickable(onClick = onPill),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        Modifier.height(32.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(ps.bg)
                            .border(1.dp, ps.border, RoundedCornerShape(16.dp))
                            .padding(start = 10.dp, end = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(Modifier.size(10.dp).background(ps.dot, CircleShape))
                        Text(spec.weather.caption, color = ps.text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text(changeText, color = ps.text, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
                if (showTip) {
                    Box(
                        Modifier.height(28.dp).clip(RoundedCornerShape(14.dp)).background(ps.bg)
                            .border(1.dp, ps.border, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Weather follows your 24h change", color = ps.text, fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 12.sp)
                    }
                }
            }
            overlay()
        }
    }
    }
}
