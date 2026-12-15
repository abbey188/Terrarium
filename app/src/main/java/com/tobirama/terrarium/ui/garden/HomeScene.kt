package com.tobirama.terrarium.ui.garden

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tobirama.terrarium.ui.pixel.ComposeSink
import com.tobirama.terrarium.ui.theme.Inter
import com.tobirama.terrarium.ui.theme.Terrarium
import kotlin.math.floor
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Canvas as GCanvas

/**
 * Where the creature stands on Home, in art pixels from its usual spot. A slow, stepped stroll
 * with pauses; 0 under reduce motion. Pure, so it is unit tested.
 */
object CreatureWalk {
    const val LEFT = -16f
    const val RIGHT = 18f
    const val CYCLE = 24f

    /** An asleep creature (Zzz) stays put: it walks only when awake. */
    fun dx(t: Float, still: Boolean, asleep: Boolean = false): Float {
        if (still || asleep) return 0f
        val c = ((t % CYCLE) + CYCLE) % CYCLE
        fun walk(from: Float, to: Float, t0: Float, t1: Float) = floor(from + (to - from) * (c - t0) / (t1 - t0))
        return when {
            c < 3f -> 0f
            c < 6f -> walk(0f, RIGHT, 3f, 6f)
            c < 9f -> RIGHT
            c < 15f -> walk(RIGHT, LEFT, 9f, 15f)
            c < 18f -> LEFT
            c < 21f -> walk(LEFT, 0f, 18f, 21f)
            else -> 0f
        }
    }
}

/** Fade from the soil into the page below the scene. */
val SOIL_FADE = 56.dp

/** Rows shown on an empty wallet: the scene down to a strip of soil (ground is at 104). */
const val EMPTY_ROWS = 120

/**
 * Home's hero: a full-bleed scene. The sky runs behind the status bar and header ([topInset]),
 * then grass and soil with no border or stand, and the soil fades into the page. The static
 * backdrop is drawn once into a cached bitmap; each frame only redraws the living parts.
 */
@Composable
fun HomeScene(
    spec: SceneSpec,
    changeText: String,
    /** Weather pill only with real data (not on an empty wallet). */
    showPill: Boolean,
    sceneLabel: String,
    time: () -> Float,
    still: Boolean,
    showTip: Boolean,
    onPill: () -> Unit,
    onTap: (DomeTap) -> Unit,
    topInset: Dp,
    pageBg: Color,
    modifier: Modifier = Modifier,
    creatureLabel: String = "",
    plantLabels: Map<String, String> = emptyMap(),
    pondLabel: String? = null,
    weedLabel: String? = null,
    /** Art rows to show (the full scene by default); fewer rows trim the soil, e.g. an empty wallet. */
    rows: Int = SCENE_H,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val art = maxWidth / SCENE_W
        val sceneH = art * rows
        Box(Modifier.fillMaxWidth().height(topInset + sceneH + SOIL_FADE)) {
            val sky = skyColors(spec.weather, spec.night)
            val soil = Color(soilColor(spec.weather, spec.night))
            Canvas(
                Modifier.fillMaxSize()
                    // Own offscreen layer: scrolling reuses the rasterised scene instead of replaying
                    // hundreds of pixel rects every frame; only the 12 fps clock re-renders it.
                    .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                    .semantics { contentDescription = sceneLabel }
                    .pointerInput(spec) {
                        detectTapGestures { p ->
                            val sc = size.width / SCENE_W.toFloat()
                            val x = p.x / sc
                            val y = (p.y - topInset.toPx()) / sc
                            fun hit(b: FloatArray, dx: Float = 0f) = x >= b[0] + dx && x <= b[2] + dx && y >= b[1] && y <= b[3]
                            val plant = spec.plants.firstOrNull { hit(GardenLayout.plantBounds(it, spec.weather)) }
                            when {
                                plant != null -> onTap(DomeTap.Plant(plant.mint))
                                hit(GardenLayout.creatureBounds, CreatureWalk.dx(time(), still, spec.look.zzz)) -> onTap(DomeTap.Creature)
                                spec.stableMint != null && hit(GardenLayout.pondBounds) -> onTap(DomeTap.Pond)
                                spec.weedMint != null && hit(GardenLayout.weedBounds) -> onTap(DomeTap.Weed)
                            }
                        }
                    }
                    .drawWithCache {
                        val sc = size.width / SCENE_W
                        val oy = topInset.toPx()
                        val artBottom = oy + rows * sc
                        // Static backdrop (sky, hills, ground, soil, pond) once per size and weather.
                        val bmp = ImageBitmap(size.width.roundToInt().coerceAtLeast(1), artBottom.roundToInt().coerceAtLeast(1))
                        CanvasDrawScope().draw(this, layoutDirection, GCanvas(bmp), Size(bmp.width.toFloat(), bmp.height.toFloat())) {
                            drawRect(Color(sky[0]), size = Size(size.width, oy + sc))
                            drawGarden(ComposeSink(this, sc, 0f, oy), spec, 0f, still = true, layer = SceneLayer.BACKDROP)
                        }
                        val fade = Brush.verticalGradient(listOf(soil, pageBg), startY = artBottom - 1f, endY = size.height)
                        val fadeTop = Offset(0f, artBottom - 1f)
                        val fadeSize = Size(size.width, size.height - artBottom + 1f)
                        onDrawBehind {
                            drawImage(bmp)
                            drawRect(fade, topLeft = fadeTop, size = fadeSize)
                            val t = time()
                            drawGarden(ComposeSink(this, sc, 0f, oy), spec, t, still, SceneLayer.FOREGROUND, CreatureWalk.dx(t, still, spec.look.zzz))
                        }
                    },
            ) {}

            // TalkBack targets over the art (taps still reach the canvas).
            @Composable
            fun Target(b: FloatArray, label: String, action: String, tap: DomeTap) {
                Box(
                    Modifier.offset(art * b[0], topInset + art * b[1]).size(art * (b[2] - b[0]), art * (b[3] - b[1]))
                        .semantics { contentDescription = label; role = Role.Button; onClick(action) { onTap(tap); true } },
                )
            }
            if (creatureLabel.isNotEmpty()) Target(GardenLayout.creatureBounds, creatureLabel, "hear what moved", DomeTap.Creature)
            spec.plants.forEach { p -> Target(GardenLayout.plantBounds(p, spec.weather), plantLabels[p.mint] ?: p.symbol, "open ${p.symbol}", DomeTap.Plant(p.mint)) }
            if (spec.stableMint != null && pondLabel != null) Target(GardenLayout.pondBounds, pondLabel, "open", DomeTap.Pond)
            if (spec.weedMint != null && weedLabel != null) Target(GardenLayout.weedBounds, weedLabel, "check it", DomeTap.Weed)

            if (showPill) WeatherPill(spec, changeText, showTip, onPill, Modifier.fillMaxWidth().padding(top = topInset + 4.dp))
            Box(Modifier.padding(top = topInset).fillMaxWidth().height(art * SCENE_H.coerceAtMost(rows))) { overlay() }
        }
    }
}

@Composable
private fun WeatherPill(spec: SceneSpec, changeText: String, showTip: Boolean, onPill: () -> Unit, modifier: Modifier) {
    val ps = pillColors(spec.weather)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.height(44.dp)
                .semantics { role = Role.Button; contentDescription = "Weather status: ${spec.weather.caption} $changeText" }
                .clickable(onClick = onPill),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                Modifier.height(32.dp).clip(RoundedCornerShape(16.dp)).background(ps.first)
                    .border(1.dp, ps.third, RoundedCornerShape(16.dp)).padding(start = 10.dp, end = 14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.size(10.dp).background(ps.fourth, CircleShape))
                Text(spec.weather.caption, color = ps.second, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(changeText, color = ps.second, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
        if (showTip) {
            Box(
                Modifier.height(28.dp).clip(RoundedCornerShape(14.dp)).background(ps.first)
                    .border(1.dp, ps.third, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) { Text("Weather follows your 24h change", color = ps.second, fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 12.sp) }
        }
    }
}

private data class Quad(val first: Brush, val second: Color, val third: Color, val fourth: Color)

/** Same pill colours as the dome (background, text, border, dot). */
private fun pillColors(w: com.tobirama.terrarium.domain.Weather): Quad {
    fun c(v: Long) = Color(v)
    fun solid(v: Long) = Brush.linearGradient(listOf(c(v), c(v)))
    return w.pick(
        Quad(solid(0xFFFFE9A8), c(0xFF5A3A00), c(0xFFE8C25A), c(0xFFE8A300)),
        Quad(solid(0xFFD6E2F0), c(0xFF1F3350), c(0xFFA9BEDB), c(0xFF4F7DB5)),
        Quad(solid(0xFFCFDAE4), c(0xFF1E2F40), c(0xFFA4B5C6), c(0xFF5B7A95)),
        Quad(solid(0xFF2B1B4A), c(0xFFFFD6D9), c(0xFFFF5A6A), c(0xFFFF5A6A)),
        Quad(
            Brush.horizontalGradient(listOf(c(0xFFFFD6E5), c(0xFFFFF1B8), c(0xFFC9F2D4), c(0xFFCFE6FF), c(0xFFE3D4FF))),
            c(0xFF2A1E4D), c(0xFFC9B8F5), c(0xFF7B5CFF),
        ),
    )
}

/** True when the top of the sky is dark, so header text on it should be light. */
fun skyIsDark(weather: com.tobirama.terrarium.domain.Weather, night: Boolean): Boolean {
    val c = skyColors(weather, night)[0]
    val r = (c shr 16) and 0xFF; val g = (c shr 8) and 0xFF; val b = c and 0xFF
    return (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0 < 0.5
}
