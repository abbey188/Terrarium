package com.tobirama.terrarium.ui.garden

import com.tobirama.terrarium.data.PortfolioSnapshot
import com.tobirama.terrarium.domain.Weather
import com.tobirama.terrarium.ui.creature.CreatureLook
import com.tobirama.terrarium.ui.creature.drawCreature
import com.tobirama.terrarium.ui.pixel.PixelSink
import com.tobirama.terrarium.ui.pixel.Steps.frac
import com.tobirama.terrarium.ui.pixel.Steps.step
import com.tobirama.terrarium.ui.pixel.offset
import com.tobirama.terrarium.ui.pixel.px
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sqrt

/*
 * The dome scene: a 153x146 pixel grid, ported from docs/design/Main.dc.html. Drawn through a
 * PixelSink so the app (Compose) and the widget (Bitmap) share it.
 */

const val SCENE_W = 153
const val SCENE_H = 146
const val GROUND_Y = 104

/** Creature sprite box origin in scene coords (its body lands where the board draws it). */
const val CREATURE_X = 56
const val CREATURE_Y = 60

data class PlantSpec(
    val mint: String,
    val symbol: String,
    val mark: TokenMark,
    /** Stem x in scene coords. */
    val x: Int,
    val stemW: Int,
    /** Stem height on a calm day, before the weather multiplier. */
    val baseH: Int,
)

data class SceneSpec(
    val weather: Weather,
    val night: Boolean,
    val plants: List<PlantSpec>,
    val stableMark: TokenMark?,
    val stableMint: String?,
    val weedMint: String?,
    val look: CreatureLook,
    /** Planted seeds (watched tokens): small sprouts with the token's mark. */
    val sprouts: List<TokenMark> = emptyList(),
)

/** Pick by weather, arguments in the design board's order: sunny, partly, drizzle, storm, rainbow. */
fun <T> Weather.pick(sunny: T, partly: T, drizzle: T, storm: T, rainbow: T): T = when (this) {
    Weather.SUNNY -> sunny
    Weather.PARTLY_CLOUDY -> partly
    Weather.DRIZZLE -> drizzle
    Weather.STORM -> storm
    Weather.RAINBOW -> rainbow
}

object GardenLayout {
    /** Sprout slots (x on the ground) between the plants, clear of the pond and the weed. */
    val sproutXs = intArrayOf(119, 98, 139)
    const val SPROUT_SLOTS = 3

    /** Plant slots: the tallest plant stands right of the creature, then far right, then left by the pond. */
    private val slots = listOf(106 to 3, 130 to 2, 49 to 2)

    /** Stem height for a share of wallet. Hits the board's 38% -> 38, 12% -> 20, 8% -> 12. */
    fun baseHeight(share: Double): Int {
        val h = if (share <= 0.12) 12 + (share - 0.08) * 200 else 20 + (share - 0.12) * 69.2
        return h.roundToInt().coerceIn(8, 44)
    }

    fun plants(s: PortfolioSnapshot): List<PlantSpec> =
        s.tokens.filter { !it.stable && !it.risky && it.valueUsd > 0 }
            .sortedByDescending { it.share }
            .take(slots.size)
            .mapIndexed { i, t ->
                PlantSpec(t.mint, t.symbol, TokenMarks.forSymbol(t.symbol, mint = t.mint), slots[i].first, slots[i].second, baseHeight(t.share))
            }

    /** Weather multiplier on stem height. */
    fun growth(w: Weather) = w.pick(1f, .88f, .62f, .4f, 1.15f)

    /** Tap rectangle of a plant in scene coords: left, top, right, bottom. */
    fun plantBounds(p: PlantSpec, w: Weather): FloatArray {
        val h = (p.baseH * growth(w)).roundToInt()
        return floatArrayOf(p.x - 10f, (GROUND_Y - h - 14).toFloat(), p.x + 12f, GROUND_Y.toFloat())
    }

    val pondBounds = floatArrayOf(2f, 96f, 44f, 118f)
    val creatureBounds = floatArrayOf(62f, 66f, 90f, 104f)
    val weedBounds = floatArrayOf(140f, 84f, 153f, 104f)
}

private val SKY_DAY = arrayOf(
    longArrayOf(0xFF6EC6FF, 0xFF9ADBFF, 0xFFBFE9FF), longArrayOf(0xFF8FB8D8, 0xFFB3D0E6, 0xFFD6E6F2),
    longArrayOf(0xFF7A8FA3, 0xFF93A4B4, 0xFFA9B7C2), longArrayOf(0xFF2E3550, 0xFF414A66, 0xFF55607A),
    longArrayOf(0xFF7FD0F5, 0xFFBCDDF3, 0xFFF6E3F0),
)
private val SKY_NIGHT = arrayOf(
    longArrayOf(0xFF14122E, 0xFF1B1840, 0xFF25205A), longArrayOf(0xFF1A1A38, 0xFF232448, 0xFF2D2E58),
    longArrayOf(0xFF161A30, 0xFF1E2440, 0xFF283050), longArrayOf(0xFF0E1020, 0xFF161A30, 0xFF202640),
    longArrayOf(0xFF10163A, 0xFF17204A, 0xFF1F2E5C),
)

private fun boardIndex(w: Weather) = w.pick(0, 1, 2, 3, 4)

/** Soil colour for the weather and time (Home fades it into the page). Same values as the scene. */
fun soilColor(w: Weather, night: Boolean): Int =
    (if (night) longArrayOf(0xFF2B2140, 0xFF2B2140, 0xFF281F3C, 0xFF251C38, 0xFF2B2140)
    else longArrayOf(0xFF8A5A3B, 0xFF8A5A3B, 0xFF7B4F34, 0xFF6A4430, 0xFF8A5A3B))[boardIndex(w)].toInt()

/** Sky gradient stops (top, middle, bottom) for the weather and time. */
fun skyColors(w: Weather, night: Boolean): IntArray =
    (if (night) SKY_NIGHT else SKY_DAY)[boardIndex(w)].map { it.toInt() }.toIntArray()

private val RAIN_A = intArrayOf(86, 45, 105, 32, 22, 38, 97, 33, 133, 53, 13, 37, 115, 79, 21, 56, 27, 80, 19, 41, 61, 33, 60, 31, 146, 43)
private val RAIN_B = intArrayOf(
    78, 73, 40, 89, 34, 93, 82, 91, 50, 33, 52, 67, 28, 90, 20, 92, 19, 46, 131, 88, 113, 60, 123, 94,
    120, 66, 80, 51, 50, 51, 24, 93, 80, 87, 130, 63, 118, 56, 22, 35, 135, 73, 46, 63,
)

private fun twk(t: Float, period: Float, delay: Float = 0f, low: Float = .6f) = if (frac(t, period, delay) < .5f) 1f else low

/**
 * Draws the whole dome. [t] is seconds on the shared frame clock; [still] freezes every loop
 * (reduce motion and widget bitmaps).
 */

/** Which part of the scene to draw: Home caches the backdrop and redraws only the foreground. */
enum class SceneLayer { ALL, BACKDROP, FOREGROUND }

/** Allocation-free walks over flat coordinate arrays (x, y, ...) and (x, y, w, h, ...). */
private inline fun pairs(a: IntArray, f: (Int, Int) -> Unit) { var i = 0; while (i + 1 < a.size) { f(a[i], a[i + 1]); i += 2 } }
private inline fun quads(a: IntArray, f: (Int, Int, Int, Int) -> Unit) { var i = 0; while (i + 3 < a.size) { f(a[i], a[i + 1], a[i + 2], a[i + 3]); i += 4 } }

private val SC_1 = intArrayOf(20, 30, 36, 16, 52, 36, 70, 12, 88, 28)
private val SC_2 = intArrayOf(14, 52, 62, 54, 96, 48, 30, 66, 140, 60)
private val SC_3 = intArrayOf(0, 2, 4, -1, 1, 3, -2, 0, 2)
private val SC_4 = longArrayOf(0xFF6F7B8A, 0xFF6F7B8A, 0xFF7C8A9A, 0xFF586179, 0xFF6F7B8A)
private val SC_5 = longArrayOf(0xFF2E2A55, 0xFF2E2A55, 0xFF2E3454, 0xFF1C2036, 0xFF2E2A55)
private val SC_6 = longArrayOf(0xFFFF5E5E, 0xFFFFA94D, 0xFFFFE066, 0xFF69DB7C, 0xFF4DABF7, 0xFF748FFC, 0xFFB197FC)
private val SC_7 = intArrayOf(101, 16, 4, 6, 99, 22, 4, 6, 97, 28, 6, 4, 99, 32, 4, 6, 97, 38, 4, 6, 95, 44, 4, 6, 93, 50, 3, 6, 91, 56, 3, 4)
private val SC_8 = longArrayOf(0xFF8FD18B, 0xFF86C08A, 0xFF8CA98F, 0xFF6C8670, 0xFF98DA95)
private val SC_9 = longArrayOf(0xFF4CAF50, 0xFF4A9F4E, 0xFF43924A, 0xFF3A7A42, 0xFF52B955)
private val SC_10 = longArrayOf(0xFF3F9B5A, 0xFF3B8A55, 0xFF357A4D, 0xFF2F6B45, 0xFF3F9B5A)
private val SC_11 = longArrayOf(0xFF8A5A3B, 0xFF8A5A3B, 0xFF7B4F34, 0xFF6A4430, 0xFF8A5A3B)
private val SC_12 = longArrayOf(0xFF2B2140, 0xFF2B2140, 0xFF281F3C, 0xFF251C38, 0xFF2B2140)
private val SC_13 = intArrayOf(12, 122, 30, 130, 52, 118, 70, 128, 88, 120, 104, 134, 120, 124, 138, 132, 146, 120, 20, 138, 60, 140, 96, 142, 128, 142)
private val SC_14 = longArrayOf(0xFF2F7D4A, 0xFF2F7D4A, 0xFF4E7A3F, 0xFF8A5A2B, 0xFF2F7D4A)
private val SC_15 = intArrayOf(13, 20, 41, 12, 97, 8, 139, 30)
private val SC_16 = intArrayOf(23, 60, 147, 64, 61, 44, 125, 10)
private val SC_17 = intArrayOf(19, 69, 39, 51, 57, 87, 95, 63)
private val SC_18 = intArrayOf(117, 91, 133, 55, 79, 39, 145, 81)

fun drawGarden(
    sink: PixelSink, spec: SceneSpec, t: Float, still: Boolean = false,
    layer: SceneLayer = SceneLayer.ALL,
    /** Home's walking creature: art pixels left (-) or right (+) of its spot. */
    creatureDx: Float = 0f,
) {
    val back = layer != SceneLayer.FOREGROUND
    val front = layer != SceneLayer.BACKDROP
    val w = spec.weather
    val day = !spec.night
    val tt = if (still) 0f else t
    val storm = w == Weather.STORM
    val sky = skyColors(w, spec.night)

    if (back) { sink.rect(0, 0, SCENE_W, 48, sky[0]); sink.rect(0, 48, SCENE_W, 30, sky[1]); sink.rect(0, 78, SCENE_W, 30, sky[2]) }

    if (front) {

    // stars
    val starsOp = if (day) 0f else w.pick(.9f, .5f, .2f, 0f, .8f)
    if (starsOp > 0) {
        val a = starsOp * (if (still) 1f else twk(tt, 3f))
        val s = px(0xFFEDE9FF)
        SC_1.let { arr -> pairs(arr) { x, y -> sink.rect(x, y, 2, 2, s, a) } }
        SC_2.let { arr -> pairs(arr) { x, y -> sink.rect(x, y, 1, 1, s, a) } }
    }
    // aurora
    if (!day && w == Weather.RAINBOW) {
        val a = if (still) 1f else twk(tt, 5f)
        val offs = SC_3
        for (i in 0 until 9) {
            sink.rect(i * 17, 24 + offs[i], 17, 6, px(0xFF5FE3A1), .28f * a)
            sink.rect(i * 17, 32 + offs[i], 17, 6, px(0xFF4CC2FF), .22f * a)
            sink.rect(i * 17, 40 + offs[i], 17, 6, px(0xFFB197FC), .2f * a)
        }
    }
    // sun rays
    val raysOp = if (day) w.pick(1f, .5f, 0f, 0f, 1f) else 0f
    if (raysOp > 0) {
        val a = raysOp * (if (still) 1f else twk(tt, 1.6f, low = .55f))
        val c = px(0xFFFFE38A)
        sink.rect(117, 10, 2, 4, c, a); sink.rect(117, 34, 2, 4, c, a); sink.rect(104, 23, 4, 2, c, a); sink.rect(129, 23, 4, 2, c, a)
        sink.rect(108, 13, 2, 2, c, a); sink.rect(127, 13, 2, 2, c, a); sink.rect(108, 33, 2, 2, c, a); sink.rect(127, 33, 2, 2, c, a)
    }
    // sun / moon
    val orbOp = if (day) w.pick(1f, 1f, 0f, 0f, 1f) else w.pick(1f, .9f, .35f, .15f, 1f)
    if (orbOp > 0) {
        val o = sink.offset(0f, if (!still && frac(tt, 3f) >= .5f) 1f else 0f)
        val c = if (day) px(0xFFFFD257) else px(0xFFEDE9FF)
        o.rect(115, 17, 6, 1, c, orbOp); o.rect(113, 18, 10, 1, c, orbOp); o.rect(112, 19, 12, 1, c, orbOp)
        o.rect(111, 20, 14, 8, c, orbOp); o.rect(112, 28, 12, 1, c, orbOp); o.rect(113, 29, 10, 1, c, orbOp); o.rect(115, 30, 6, 1, c, orbOp)
        if (!day) { o.rect(115, 22, 3, 3, px(0xFFB9B2E6), .5f * orbOp); o.rect(120, 26, 2, 2, px(0xFFB9B2E6), .5f * orbOp) }
    }

    // drifting cloud layers: draw twice, one copy a full width behind, so the loop is seamless
    val driftX = if (still) 0f else step(frac(tt, if (storm) 30f else 60f), 51) * 153f
    fun drifting(block: PixelSink.() -> Unit) {
        sink.offset(driftX, 0f).block(); sink.offset(driftX - 153f, 0f).block()
    }
    if (w == Weather.PARTLY_CLOUDY) {
        val c = if (day) px(0xFFFFFFFF) else px(0xFF3D3F6E)
        drifting {
            rect(104, 24, 18, 6, c); rect(108, 20, 12, 5, c); rect(120, 22, 16, 6, c); rect(124, 18, 8, 5, c)
            rect(98, 28, 14, 5, c); rect(20, 34, 26, 5, c); rect(26, 30, 14, 5, c); rect(64, 46, 22, 4, c)
        }
    }
    if (day && (w == Weather.SUNNY || w == Weather.RAINBOW)) {
        val c = px(0xFFFFFFFF); val u = px(0xFFDCEFFB)
        drifting {
            rect(12, 30, 36, 6, c); rect(18, 25, 24, 6, c); rect(25, 21, 12, 5, c); rect(70, 14, 26, 5, c)
            rect(75, 10, 14, 5, c); rect(82, 52, 30, 5, c); rect(88, 48, 16, 5, c)
            rect(12, 35, 36, 1, u); rect(70, 18, 26, 1, u); rect(82, 56, 30, 1, u)
        }
    }
    if (w == Weather.DRIZZLE || storm) {
        val c = (if (day) SC_4
        else SC_5)[boardIndex(w)].toInt()
        drifting {
            rect(18, 24, 30, 5, c); rect(24, 19, 18, 5, c); rect(62, 32, 26, 5, c); rect(68, 27, 14, 5, c); rect(98, 42, 22, 4, c)
        }
    }
    if (storm) {
        val c = if (day) px(0xFF262D45) else px(0xFF141728)
        sink.rect(0, 0, SCENE_W, 16, c)
        drifting { rect(8, 16, 30, 6, c); rect(50, 16, 40, 8, c); rect(100, 16, 36, 5, c); rect(20, 22, 18, 4, c) }
    }
    // rainbow arcs, rasterised column by column
    if (day && w == Weather.RAINBOW) {
        val a = if (still) 1f else twk(tt, 2.4f)
        val colors = SC_6
        val cx = 76f; val cy = 106f
        colors.forEachIndexed { i, c ->
            val r = 60f - i * 2
            var x = (cx - r - 1).toInt()
            while (x <= (cx + r + 1).toInt()) {
                val dx = x + .5f - cx
                val outer = (r + 1) * (r + 1) - dx * dx
                if (outer > 0) {
                    val top = cy - sqrt(outer)
                    val inner = (r - 1) * (r - 1) - dx * dx
                    val bottom = if (inner > 0) cy - sqrt(inner) else cy
                    val y0 = floor(top); val y1 = floor(bottom).coerceAtLeast(y0 + 1)
                    if (y0 < GROUND_Y) sink.rect(x.toFloat(), y0, 1f, (y1.coerceAtMost(GROUND_Y.toFloat()) - y0), c.toInt(), a)
                }
                x++
            }
        }
    }
    // lightning
    if (storm) {
        val f = if (still) .91f else frac(tt, 6f)
        val a = when { f >= .9f && f < .92f -> 1f; f >= .92f && f < .94f -> .2f; f >= .94f && f < .98f -> 1f; else -> 0f }
        if (a > 0) {
            val y = px(0xFFFFF3A0)
            sink.rect(89, 14, 20, 48, y, .12f * a)
            SC_7
                .let { arr -> quads(arr) { x, yy, ww, hh -> sink.rect(x, yy, ww, hh, y, a) } }
        }
    }
    // rain
    if (w == Weather.DRIZZLE || storm) {
        val c = if (day) px(0xFFE3EEF7) else px(0xFF7FB8E8)
        fun drops(list: IntArray, period: Float, delay: Float) {
            val k = if (still) 0f else floor(frac(tt, period, delay) * 4)
            val s = sink.offset(k, k)
            list.let { arr -> pairs(arr) { x, y -> s.rect(x, y, 1, 1, c); s.rect(x + 1, y + 1, 1, 1, c); s.rect(x + 2, y + 2, 1, 1, c) } }
        }
        drops(RAIN_A, if (storm) .3f else .5f, 0f)
        if (storm) drops(RAIN_B, .3f, -.15f)
        // flash
        val f = if (still) 0f else frac(tt, 6f)
        val fa = if (storm && ((f >= .9f && f < .92f) || (f >= .94f && f < .98f))) 1f else 0f
        if (fa > 0) sink.rect(0, 0, SCENE_W, 104, px(0xFFFFFFFF), .07f * fa)
    }
    } // front: sky life

    if (back) {
    // hills
    if (day) {
        val c = SC_8[boardIndex(w)].toInt()
        sink.rect(0, 94, 30, 10, c); sink.rect(30, 90, 42, 14, c); sink.rect(72, 95, 28, 9, c); sink.rect(100, 88, 53, 16, c)
    }
    // ground
    val grass = (if (day) SC_9
    else SC_10)[boardIndex(w)].toInt()
    val soil = (if (day) SC_11
    else SC_12)[boardIndex(w)].toInt()
    sink.rect(0, GROUND_Y, SCENE_W, 4, grass)
    sink.rect(0, 108, SCENE_W, 38, soil)
    sink.rect(58, 102, 1, 2, grass); sink.rect(96, 102, 1, 2, grass); sink.rect(120, 101, 1, 3, grass); sink.rect(140, 102, 1, 2, grass)
    val flowerOp = if (day) w.pick(1f, .7f, .3f, 0f, 1f) else 0f
    if (flowerOp > 0) {
        sink.rect(36, 101, 2, 2, px(0xFFFF8FB1), flowerOp); sink.rect(94, 101, 2, 2, px(0xFFFFD257), flowerOp)
        sink.rect(118, 100, 2, 2, px(0xFFFF8FB1), flowerOp); sink.rect(14, 100, 2, 2, px(0xFFFFD257), flowerOp)
        sink.rect(146, 101, 2, 2, px(0xFFFF8FB1), flowerOp)
    }
    if (w == Weather.DRIZZLE || storm) {
        val c = if (day) px(0xFF9CC3E3) else px(0xFF3A6A9A)
        sink.rect(46, 105, 10, 1, c); sink.rect(78, 106, 8, 1, c); sink.rect(108, 105, 12, 1, c); sink.rect(136, 106, 8, 1, c)
    }
    val speck = if (day) px(0xFFA06B45) else px(0xFF3A2D55)
    SC_13
        .let { arr -> pairs(arr) { x, y -> sink.rect(x, y, 2, 1, speck) } }

    // pond
    sink.rect(6, 108, 34, 8, if (day) px(0xFF35A7E0) else px(0xFF2A8FC4))
    sink.rect(6, 108, 34, 2, if (day) px(0xFF7ED6FF) else px(0xFF4CC2FF))
    sink.rect(4, 106, 3, 4, px(0xFF4A3F6B)); sink.rect(39, 106, 3, 4, px(0xFF4A3F6B))
    sink.rect(24, 111, 5, 2, px(0xFFEF9F27)); sink.rect(29, 110, 2, 4, px(0xFFEF9F27)); sink.rect(25, 111, 1, 1, px(0xFF1A1440))
    sink.rect(12, 107, 12, 2, px(0xFF5FCB71))
    } // back: ground and pond

    if (front) {
    if (!still) {
        listOf(Triple(10, 1, 0f to 3f), Triple(19, 2, -1.1f to 3.6f), Triple(33, 1, -2f to 2.8f), Triple(37, 2, -.5f to 4f)).forEach { (x, sz, dp) ->
            val f = frac(tt, dp.second, dp.first)
            val (dy, a) = if (f < .85f) -floor(f / .85f * 7) * 6f / 7f to 1f else -7f to 1f - (f - .85f) / .15f
            sink.rect(x.toFloat(), 115f + floor(dy), sz.toFloat(), sz.toFloat(), px(0xFFE8F8FF), a)
        }
    }
    spec.stableMark?.let { m ->
        val bob = if (!still && frac(tt, 2.4f) >= .5f) 1f else 0f
        sink.drawMark(m, 15f, 100f + bob)
    }

    // the creature, behind the plants so a stroll never hides a bloom
    drawCreature(sink.offset(CREATURE_X + creatureDx, CREATURE_Y.toFloat()), spec.look, tt, still)

    // token plants
    val f = GardenLayout.growth(w)
    val lean = w.pick(0f, 0f, 5f, 15f, 0f)
    val wilting = f < .85f
    val stem = SC_14[boardIndex(w)].toInt()
    val bloomOp = w.pick(1f, 1f, .8f, .55f, 1f)
    val leaf = px(0xFF5FCB71)
    val wilt = px(0xFFB8742F)
    spec.plants.forEachIndexed { i, p ->
        val swayPeriod = if (storm) .9f else 3.2f
        val sway = if (!still && frac(tt, swayPeriod, -1.1f * i) >= .5f) 1f else 0f
        val h = (p.baseH * f).roundToInt().coerceAtLeast(4)
        val top = GROUND_Y - h
        sink.rotated(lean, p.x + 1f, GROUND_Y.toFloat()) {
            val s = offset(sway, 0f)
            s.rect(p.x, top, p.stemW, h, stem)
            if (!wilting) {
                val n = when { p.baseH >= 30 -> 4; p.baseH >= 18 -> 2; else -> 2 }
                val big = p.baseH >= 30
                val lw = if (big) 8 else 5
                val lh = if (big) 3 else 2
                val first = if (big) GROUND_Y - p.baseH + 10 else GROUND_Y - (if (p.baseH >= 18) 12 else 9)
                val gap = if (big) 6 else if (p.baseH >= 18) 4 else 3
                for (k in 0 until n) {
                    val ly = (first + k * gap).coerceAtMost(GROUND_Y - 3)
                    if (k % 2 == 0) s.rect(p.x + p.stemW, ly, lw, lh, leaf) else s.rect(p.x - lw, ly, lw, lh, leaf)
                }
            } else {
                if (p.stemW >= 3) { s.rect(p.x - 7, 96, 7, 3, wilt); s.rect(p.x + 3, 98, 6, 3, wilt) }
                else s.rect(p.x - 4, 100, 4, 2, wilt)
            }
            val bob = if (!still && frac(tt, 2.6f, -.9f * i) >= .5f) -1f else 0f
            val sink2 = s.offset(0f, bob + if (wilting) 1f else 0f)
            sink2.drawMark(p.mark, p.x - 5f, top - 12f, 1.5f, bloomOp)
        }
    }

    // seed sprouts: a short stem, two leaves and the watched token's mark (no sprout over the weed)
    spec.sprouts.forEachIndexed { i, m ->
        if (i >= GardenLayout.SPROUT_SLOTS) return@forEachIndexed
        val x = GardenLayout.sproutXs[i]
        if (spec.weedMint != null && x >= 136) return@forEachIndexed
        val bob = if (!still && frac(tt, 2.8f, -.7f * i) >= .5f) -1f else 0f
        sink.rect(x, GROUND_Y - 5, 1, 5, px(0xFF3E9B4F))
        sink.rect(x - 2, GROUND_Y - 4, 2, 1, leaf); sink.rect(x + 1, GROUND_Y - 3, 2, 1, leaf)
        sink.drawMark(m, x - 2.5f, GROUND_Y - 11f + bob, .75f)
    }

    // weed (a token with GT Score under 50)
    if (spec.weedMint != null) {
        val c = px(0xFF8C7AA6)
        sink.rect(146, 94, 2, 10, c); sink.rect(143, 97, 3, 2, c); sink.rect(148, 96, 4, 2, c); sink.rect(150, 99, 2, 2, c)
        sink.drawMark(TokenMarks.WEED, 143f, 86f)
    }


    // rainbow sparkles
    if (w == Weather.RAINBOW) {
        val y = px(0xFFFFF3A0)
        val a1 = if (still) 1f else twk(tt, 1.8f)
        val a2 = if (still) 1f else twk(tt, 1.8f, -.9f)
        SC_15.let { arr -> pairs(arr) { x, yy -> sink.rect(x, yy, 1, 3, y, a1); sink.rect(x - 1, yy + 1, 3, 1, y, a1) } }
        SC_16.let { arr -> pairs(arr) { x, yy -> sink.rect(x, yy, 1, 3, y, a2); sink.rect(x - 1, yy + 1, 3, 1, y, a2) } }
    }
    // fireflies
    val ffOp = if (day) 0f else w.pick(1f, .9f, .25f, 0f, 1f)
    if (ffOp > 0) {
        fun flies(list: IntArray, movePeriod: Float, moveDelay: Float, blinkPeriod: Float, blinkDelay: Float) {
            val mf = if (still) 0f else frac(tt, movePeriod, moveDelay)
            val (dx, dy) = when { mf < .25f -> 0 to 0; mf < .5f -> 2 to -1; mf < .75f -> 3 to 1; else -> 1 to 2 }
            val bf = if (still) 0f else frac(tt, blinkPeriod, blinkDelay)
            val a = ffOp * (if (bf >= .6f && bf < .8f) .35f else 1f)
            list.let { arr -> pairs(arr) { x, y ->
                sink.rect(x + dx, y + dy, 4, 4, px(0xFFF5E27A), .22f * a); sink.rect(x + dx + 1, y + dy + 1, 2, 2, px(0xFFFFF3A0), a)
            } }
        }
        flies(SC_17, 8f, 0f, 2.4f, 0f)
        flies(SC_18, 10f, -3f, 3f, -1f)
    }
    } // front: plants, creature, particles
}
