package com.tobirama.terrarium.widget

import com.tobirama.terrarium.data.PortfolioSnapshot
import com.tobirama.terrarium.domain.Weather
import com.tobirama.terrarium.ui.creature.CreatureLook
import com.tobirama.terrarium.ui.creature.drawCreature
import com.tobirama.terrarium.ui.garden.GardenLayout
import com.tobirama.terrarium.ui.garden.TokenMark
import com.tobirama.terrarium.ui.garden.TokenMarks
import com.tobirama.terrarium.ui.garden.drawMark
import com.tobirama.terrarium.ui.garden.pick
import com.tobirama.terrarium.ui.pixel.PixelSink
import com.tobirama.terrarium.ui.pixel.offset
import com.tobirama.terrarium.ui.pixel.px
import com.tobirama.terrarium.ui.pixel.scaled
import kotlin.math.roundToInt
import kotlin.math.sqrt

/*
 * Widget scenes, ported from docs/design/Widgets.dc.html: the 4x2 hero (152x58 grid) and the
 * 2x2 scene (83x83 grid). Same PixelSink as the app; the creature is the app's layered sprite
 * drawn at 2/3 size so its body matches the board's footprint.
 */

const val HERO_W = 152
const val HERO_H = 58
const val SQUARE_W = 83
const val SQUARE_H = 83

private const val CREATURE_SCALE = 2f / 3f

data class WidgetPlant(val mark: TokenMark, val share: Double, val down: Boolean)

data class WidgetSceneSpec(
    val weather: Weather,
    val night: Boolean,
    val plants: List<WidgetPlant>,
    val stableMark: TokenMark?,
    val look: CreatureLook,
    /** Creature frame time in seconds (widgets are static; this picks the pose frame). */
    val t: Float = 0f,
) {
    companion object {
        fun plantsOf(s: PortfolioSnapshot): List<WidgetPlant> =
            s.tokens.filter { !it.stable && !it.risky && it.valueUsd > 0 }
                .sortedByDescending { it.share }
                .take(3)
                .map { WidgetPlant(TokenMarks.forSymbol(it.symbol, mint = it.mint), it.share, it.change24h < 0) }

        fun stableOf(s: PortfolioSnapshot): TokenMark? =
            s.tokens.filter { it.stable }.maxByOrNull { it.share }?.let { TokenMarks.forSymbol(it.symbol, mint = it.mint) }
    }
}

/** Board palette by weather, in board order (sunny, partly, drizzle, storm, rainbow). */
object WidgetPalette {
    private fun i(w: Weather) = w.pick(0, 1, 2, 3, 4)
    private val dayTop = longArrayOf(0xFF6EC6FF, 0xFF8FB8D8, 0xFF7A8FA3, 0xFF2E3550, 0xFF7FD0F5)
    private val dayBot = longArrayOf(0xFFBFE9FF, 0xFFD6E6F2, 0xFFA9B7C2, 0xFF55607A, 0xFFF6E3F0)
    private val nightTop = longArrayOf(0xFF14122E, 0xFF181C34, 0xFF161B2A, 0xFF0C0F1C, 0xFF1C1840)
    private val nightBot = longArrayOf(0xFF25205A, 0xFF2B3350, 0xFF2A3344, 0xFF1E2438, 0xFF3A2A5C)

    private fun mix(a: Int, b: Int): Int {
        fun ch(c: Int, s: Int) = (c shr s) and 0xFF
        fun m(s: Int) = ((ch(a, s) + ch(b, s) + 1) / 2) shl s
        return (0xFF shl 24) or m(16) or m(8) or m(0)
    }

    /** Top, middle, bottom sky bands. */
    fun sky(w: Weather, night: Boolean): IntArray {
        val top = px((if (night) nightTop else dayTop)[i(w)])
        val bot = px((if (night) nightBot else dayBot)[i(w)])
        return intArrayOf(top, mix(top, bot), bot)
    }

    fun cloud(w: Weather, night: Boolean): Int = px(
        (if (night) longArrayOf(0xFFFFFFFF, 0xFF3A4260, 0xFF3A4558, 0xFF2A3248, 0xFFFFFFFF)
        else longArrayOf(0xFFFFFFFF, 0xFFF4F7FA, 0xFFC5CED8, 0xFF4A5470, 0xFFFFFFFF))[i(w)],
    )

    fun grass(w: Weather, night: Boolean): Int = px(
        (if (night) longArrayOf(0xFF3F9B5A, 0xFF3A9055, 0xFF357A4C, 0xFF2A4A34, 0xFF3F9B5A)
        else longArrayOf(0xFF4CAF50, 0xFF46A64C, 0xFF3F8F4A, 0xFF2F5A3B, 0xFF55B85A))[i(w)],
    )

    fun soil(w: Weather, night: Boolean): Int = px(
        (if (night) longArrayOf(0xFF2B2140, 0xFF2B2140, 0xFF262038, 0xFF231B34, 0xFF2B2140)
        else longArrayOf(0xFF8A5A3B, 0xFF85563A, 0xFF6E4A33, 0xFF4E3626, 0xFF8A5A3B))[i(w)],
    )

    fun hill(w: Weather): Int = px(longArrayOf(0xFF8FD18B, 0xFF86C487, 0xFF6E9A78, 0xFF3F6B4E, 0xFF9BE0A0)[i(w)])

    /** Stem bend in degrees for each plant slot (board's bs, bj, bb). */
    fun bend(w: Weather, slot: Int): Float = when (slot) {
        0 -> w.pick(0f, 2f, 6f, 16f, 0f)
        1 -> w.pick(0f, -2f, -6f, -14f, 0f)
        else -> w.pick(0f, 3f, 8f, 18f, 0f)
    }
}

/** The scene parts that differ between widget sizes. Rects are x, y, w, h groups. */
private class Layout(
    val w: Int, val ground: Int, val skyCuts: IntArray,
    val stars: IntArray, val rainbow: FloatArray, val orb: IntArray, val clouds: IntArray, val cover: IntArray,
    val blanket: IntArray, val bolt: FloatArray, val hills: IntArray, val soilH: Int, val puddles: IntArray,
    val flowers: IntArray, val pond: IntArray?, val stableAt: IntArray?, val plantX: IntArray, val plantScale: Float,
    val creatureAt: FloatArray, val rainLight: IntArray, val rainHeavy: IntArray, val sparks: IntArray,
)

private val HERO = Layout(
    w = HERO_W, ground = 46, skyCuts = intArrayOf(22, 34, 46),
    stars = intArrayOf(76, 6, 1, 1, 110, 12, 1, 1, 92, 4, 2, 2, 50, 10, 1, 1, 146, 22, 1, 1, 30, 14, 1, 1),
    rainbow = floatArrayOf(76f, 46f, 44f, 1.3f),
    orb = intArrayOf(130, 6, 4, 1, 128, 7, 8, 1, 127, 8, 10, 4, 128, 12, 8, 1, 130, 13, 4, 1),
    clouds = intArrayOf(30, 10, 18, 3, 34, 7, 10, 3, 108, 22, 14, 3, 111, 19, 8, 3),
    cover = intArrayOf(118, 10, 24, 4, 122, 8, 14, 2),
    blanket = intArrayOf(0, 0, 152, 7, 6, 7, 30, 3, 48, 7, 40, 4, 100, 7, 46, 3, 120, 10, 22, 3),
    bolt = floatArrayOf(28f, 8f, 24f, 20f, 29f, 20f, 22f, 34f, 34f, 17f, 29f, 17f, 33f, 8f),
    hills = intArrayOf(0, 40, 40, 6, 40, 38, 36, 8, 76, 41, 30, 5, 106, 37, 46, 9),
    soilH = 10,
    puddles = intArrayOf(46, 47, 8, 1, 86, 47, 6, 1, 128, 47, 8, 1),
    flowers = intArrayOf(52, 45, 88, 45, 134, 45),
    pond = intArrayOf(6, 49, 30, 6), stableAt = intArrayOf(17, 48),
    plantX = intArrayOf(100, 120, 142), plantScale = 24f / 38f,
    creatureAt = floatArrayOf(58f, 17f),
    rainLight = intArrayOf(84, 15, 18, 33, 8, 25, 22, 27, 28, 3, 18, 35, 0, 35, 94, 7, 12, 3, 66, 29, 80, 37, 118, 17, 92, 35, 90, 13, 0, 21, 78, 35),
    rainHeavy = intArrayOf(
        96, 3, 54, 9, 4, 21, 74, 37, 112, 1, 30, 9, 68, 25, 138, 25, 96, 41, 38, 33, 124, 41, 114, 15, 56, 37, 22, 35, 132, 33,
        10, 37, 136, 13, 78, 27, 68, 31, 146, 19, 104, 13, 22, 31, 68, 1, 106, 1, 40, 13, 54, 33, 84, 27, 146, 23, 128, 33,
        102, 19, 132, 17, 66, 39, 136, 25, 38, 25, 124, 23, 34, 39, 16, 7, 6, 19, 132, 41, 10, 7, 72, 29, 70, 3, 132, 15, 130, 13,
    ),
    sparks = intArrayOf(20, 11, 50, 5, 120, 13, 146, 23, 88, 27, 8, 29),
)

private val SQUARE = Layout(
    w = SQUARE_W, ground = 63, skyCuts = intArrayOf(30, 50, 63),
    stars = intArrayOf(40, 12, 1, 1, 52, 20, 2, 2, 8, 40, 1, 1),
    rainbow = floatArrayOf(41f, 63f, 38f, 1.2f),
    orb = intArrayOf(68, 8, 4, 1, 66, 9, 8, 1, 65, 10, 10, 4, 66, 14, 8, 1, 68, 15, 4, 1),
    clouds = intArrayOf(30, 22, 16, 3, 34, 19, 8, 3),
    cover = intArrayOf(62, 12, 16, 4, 65, 10, 9, 2),
    blanket = intArrayOf(0, 0, 83, 6, 4, 6, 20, 3, 30, 6, 26, 4, 58, 6, 22, 3, 62, 9, 14, 2),
    bolt = floatArrayOf(20f, 24f, 16f, 36f, 21f, 36f, 14f, 50f, 26f, 34f, 21f, 34f, 25f, 24f),
    hills = intArrayOf(0, 56, 26, 7, 26, 53, 30, 10, 56, 57, 27, 6),
    soilH = 18,
    puddles = intArrayOf(8, 64, 7, 1, 46, 64, 6, 1, 66, 64, 8, 1),
    flowers = intArrayOf(20, 61, 50, 61, 72, 61),
    pond = null, stableAt = null,
    plantX = intArrayOf(62, 11), plantScale = 27f / 38f,
    creatureAt = floatArrayOf(23f, 34f),
    rainLight = intArrayOf(80, 48, 0, 1, 72, 42, 38, 57, 26, 28, 24, 1, 60, 45, 64, 14, 20, 46, 24, 11, 43, 38, 25, 51),
    rainHeavy = intArrayOf(
        66, 45, 55, 37, 1, 43, 26, 40, 26, 20, 77, 14, 6, 12, 3, 14, 16, 46, 23, 4, 39, 30, 13, 35, 78, 34, 73, 48, 81, 58,
        35, 2, 6, 37, 74, 22, 12, 45, 8, 47, 30, 10, 69, 22, 48, 10, 31, 44, 57, 44, 11, 15, 4, 32, 30, 56, 9, 57, 35, 44,
        37, 57, 24, 2, 25, 13, 66, 14,
    ),
    sparks = intArrayOf(10, 29, 52, 13, 74, 39, 18, 49),
)

fun drawHeroScene(sink: PixelSink, spec: WidgetSceneSpec) = drawScene(sink, spec, HERO)
fun drawSquareScene(sink: PixelSink, spec: WidgetSceneSpec) = drawScene(sink, spec, SQUARE)

private fun PixelSink.rects(xywh: IntArray, c: Int, a: Float = 1f) {
    var k = 0
    while (k + 3 < xywh.size) { rect(xywh[k], xywh[k + 1], xywh[k + 2], xywh[k + 3], c, a); k += 4 }
}

/** Even-odd scanline fill of a polygon given as x,y pairs, one logical row at a time. */
private fun PixelSink.polygon(pts: FloatArray, c: Int, a: Float = 1f) {
    val n = pts.size / 2
    val minY = (0 until n).minOf { pts[it * 2 + 1] }.toInt()
    val maxY = (0 until n).maxOf { pts[it * 2 + 1] }.toInt()
    for (y in minY until maxY) {
        val sy = y + .5f
        val xs = ArrayList<Float>(4)
        for (i in 0 until n) {
            val x1 = pts[i * 2]; val y1 = pts[i * 2 + 1]
            val x2 = pts[(i + 1) % n * 2]; val y2 = pts[(i + 1) % n * 2 + 1]
            if ((y1 <= sy && y2 > sy) || (y2 <= sy && y1 > sy)) xs += x1 + (sy - y1) / (y2 - y1) * (x2 - x1)
        }
        xs.sort()
        var k = 0
        while (k + 1 < xs.size) {
            val l = xs[k].roundToInt(); val r = xs[k + 1].roundToInt()
            if (r > l) rect(l, y, r - l, 1, c, a)
            k += 2
        }
    }
}

private val RAINBOW = longArrayOf(0xFFFF5E5E, 0xFFFFA94D, 0xFFFFE066, 0xFF69DB7C, 0xFF4DABF7, 0xFF748FFC, 0xFFB197FC)

private fun drawScene(sink: PixelSink, s: WidgetSceneSpec, L: Layout) {
    val w = s.weather
    val day = !s.night
    val sky = WidgetPalette.sky(w, s.night)
    var y0 = 0
    L.skyCuts.forEachIndexed { k, cut -> sink.rect(0, y0, L.w, cut - y0, sky[k]); y0 = cut }

    val starOp = if (day) 0f else w.pick(1f, .5f, 0f, 0f, 1f)
    if (starOp > 0) sink.rects(L.stars, px(0xFFEDE9FF), starOp)

    if (w == Weather.RAINBOW) {
        val (cx, cy, r0, sw) = L.rainbow.let { listOf(it[0], it[1], it[2], it[3]) }
        val a = if (day) .95f else .6f
        RAINBOW.forEachIndexed { k, c ->
            val r = r0 - k * sw
            val ro = r + sw / 2; val ri = r - sw / 2
            var x = (cx - ro).toInt()
            while (x <= (cx + ro).toInt()) {
                val dx = x + .5f - cx
                val outer = ro * ro - dx * dx
                if (outer > 0) {
                    val top = cy - sqrt(outer)
                    val inner = ri * ri - dx * dx
                    val bottom = if (inner > 0) cy - sqrt(inner) else cy
                    sink.rect(x.toFloat(), top, 1f, bottom - top, c.toInt(), a)
                }
                x++
            }
        }
    }

    if (w.pick(1f, 1f, 0f, 0f, 1f) > 0) sink.rects(L.orb, if (day) px(0xFFFFD257) else px(0xFFEDE9FF))
    val cloud = WidgetPalette.cloud(w, s.night)
    if (day || w.pick(false, true, true, true, false)) sink.rects(L.clouds, cloud)
    if (w == Weather.PARTLY_CLOUDY) sink.rects(L.cover, cloud)
    if (w == Weather.DRIZZLE || w == Weather.STORM) sink.rects(L.blanket, cloud)
    if (w == Weather.STORM) sink.polygon(L.bolt, px(0xFFFFF3A0))
    if (day) sink.rects(L.hills, WidgetPalette.hill(w))

    sink.rect(0, L.ground, L.w, 2, WidgetPalette.grass(w, s.night))
    sink.rect(0, L.ground + 2, L.w, L.soilH, WidgetPalette.soil(w, s.night))
    if (w == Weather.DRIZZLE || w == Weather.STORM) sink.rects(L.puddles, px(0xFF9FC9EA))
    val flowerOp = if (day) w.pick(1f, .6f, .2f, 0f, 1f) else 0f
    if (flowerOp > 0) {
        val fc = longArrayOf(0xFFFF8FB1, 0xFFFFD257, 0xFFFF8FB1)
        for (k in 0 until L.flowers.size / 2) sink.rect(L.flowers[k * 2], L.flowers[k * 2 + 1], 2, 2, px(fc[k % 3]), flowerOp)
    }

    L.pond?.let { p ->
        sink.rect(p[0], p[1], p[2], p[3], if (day) px(0xFF35A7E0) else px(0xFF2A8FC4))
        sink.rect(p[0], p[1], p[2], 2, if (day) px(0xFF7ED6FF) else px(0xFF4CC2FF))
        val at = L.stableAt
        if (s.stableMark != null && at != null) sink.drawMark(s.stableMark, at[0].toFloat(), at[1].toFloat())
    }

    s.plants.take(L.plantX.size).forEachIndexed { slot, p ->
        val x = L.plantX[slot]
        val h = (GardenLayout.baseHeight(p.share) * L.plantScale).roundToInt().coerceAtLeast(5)
        val top = L.ground - h
        sink.rotated(WidgetPalette.bend(w, slot), x + 1f, L.ground.toFloat()) {
            if (p.down) {
                val stem = px(0xFF8C7AA6)
                rect(x, top, 2, h, stem); rect(x - 2, top - 2, 2, 2, stem); rect(x + 2, top + 1, 3, 2, stem)
                drawMark(p.mark, x - 3f, top - 8f, alpha = .6f)
            } else {
                rect(x, top, 2, h, px(0xFF2F7D4A))
                val leaf = px(0xFF5FCB71)
                if (h >= 16) {
                    val lw = if (L === HERO) 6 else 5
                    rect(x + 2, top + (h * .33f).roundToInt(), lw, 2, leaf)
                    rect(x - 5, top + (h * .54f).roundToInt(), lw, 2, leaf)
                    rect(x + 2, top + (h * .71f).roundToInt(), lw, 2, leaf)
                } else {
                    rect(x + 2, top + (h * .33f).roundToInt(), 4, 2, leaf)
                    rect(x - 5, top + (h * .5f).roundToInt(), 4, 2, leaf)
                }
                drawMark(p.mark, x - 3f, top - 8f)
            }
        }
    }

    drawCreature(sink.offset(L.creatureAt[0], L.creatureAt[1]).scaled(CREATURE_SCALE), s.look, s.t, still = false)

    fun rain(list: IntArray, c: Int) {
        for (k in 0 until list.size / 2) {
            val x = list[k * 2]; val y = list[k * 2 + 1]
            for (j in 0 until 4) sink.rect(x - 1 - j / 2, y + j, 1, 1, c)
        }
    }
    if (w == Weather.DRIZZLE) rain(L.rainLight, px(0xFFCFE4F5))
    if (w == Weather.STORM) rain(L.rainHeavy, px(0xFFBFD8F0))
    if (w == Weather.RAINBOW) {
        for (k in 0 until L.sparks.size / 2) {
            val x = L.sparks[k * 2]; val y = L.sparks[k * 2 + 1]
            sink.rect(x, y, 1, 3, px(0xFFFFE08A)); sink.rect(x - 1, y + 1, 3, 1, px(0xFFFFE08A))
        }
    }
}
