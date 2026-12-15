package com.tobirama.terrarium.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.tobirama.terrarium.R
import com.tobirama.terrarium.data.PlantedSeed
import com.tobirama.terrarium.data.SeedStore
import com.tobirama.terrarium.data.SampleDiscover
import com.tobirama.terrarium.data.Source
import com.tobirama.terrarium.data.WidgetFeed
import com.tobirama.terrarium.domain.CreatureRules
import com.tobirama.terrarium.domain.CreatureSpeech
import com.tobirama.terrarium.domain.CreatureState
import com.tobirama.terrarium.domain.Energy
import com.tobirama.terrarium.domain.Health
import com.tobirama.terrarium.domain.Moment
import com.tobirama.terrarium.domain.Mood
import com.tobirama.terrarium.domain.Weather
import com.tobirama.terrarium.domain.creatureOf
import com.tobirama.terrarium.ui.creature.lookOf
import com.tobirama.terrarium.ui.garden.TokenMarks
import com.tobirama.terrarium.ui.garden.drawMark
import com.tobirama.terrarium.ui.garden.pick
import com.tobirama.terrarium.ui.home.Currency
import com.tobirama.terrarium.ui.home.heroParts
import com.tobirama.terrarium.ui.home.pct
import com.tobirama.terrarium.ui.pixel.BitmapSink
import com.tobirama.terrarium.ui.theme.DayColors
import com.tobirama.terrarium.ui.theme.NightColors
import com.tobirama.terrarium.ui.theme.isNightNow
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.max
import kotlin.math.roundToInt

/** Number of tap-to-cycle steps: strip panels on the 4x2 (Value, Streak, 24h chart, New seed) and creature poses. */
const val WIDGET_STEPS = 4

/** Creature pose per tap step: resting look, then Cheer, Fed and Curious one-shots frozen mid-move. */
private val POSES = arrayOf<Moment?>(null, Moment.CHEER, Moment.FED, Moment.CURIOUS)
private val POSE_T = floatArrayOf(.2f, .4f, .2f, .2f)

/** Everything the widget shows, derived from the cached feed. */
class WidgetModel(
    val feed: WidgetFeed,
    /** Newest planted seed for the New seed panel (from the device's seed store; never fetched here). */
    val seed: PlantedSeed? = null,
    now: Instant = Instant.now(),
) {
    val snap = feed.snapshot
    val night: Boolean = feed.night ?: isNightNow()
    val weather: Weather = Weather.of(snap)
    val creature: CreatureState = creatureOf(snap, now).let { auto ->
        CreatureState(
            mood = feed.mood?.let { runCatching { Mood.valueOf(it) }.getOrNull() } ?: auto.mood,
            health = feed.health?.let { runCatching { Health.valueOf(it) }.getOrNull() } ?: auto.health,
            energy = feed.energy?.let { runCatching { Energy.valueOf(it) }.getOrNull() }
                ?: CreatureRules.energy(snap.volatility14d, night),
            moment = null,
        )
    }
    val up: Boolean = snap.change24hPct >= 0
    val valueText: String = heroParts(snap.totalUsd, Currency.USD, snap.fx.usdNgn).let { (s, w, c) -> s + w + c }
    val shortText: String = heroParts(snap.totalUsd, Currency.USD, snap.fx.usdNgn).let { (s, w, _) -> s + w }
    val pctText: String = pct(snap.change24hPct)
    /** Board captions: Steady, Mixed, Dip, Drop, High. */
    val caption: String = weather.pick("Steady", "Mixed", "Dip", "Drop", "High")
    val asOf: String = runCatching {
        DateTimeFormatter.ofPattern("HH:mm").format(Instant.parse(snap.updatedAt).atZone(ZoneId.systemDefault()))
    }.getOrDefault("--:--")
    /** Sample data is always labelled on the widgets too (same rule and text as the app). */
    val sample: Boolean = com.tobirama.terrarium.data.DataLabels.showsSample(snap.source)
    /** Top pill: when the numbers are from; sample data says so instead. */
    val stampText: String = when {
        sample -> com.tobirama.terrarium.data.DataLabels.SAMPLE
        snap.source == Source.CACHED -> "Cached $asOf"
        else -> "as of $asOf"
    }

    fun scene(step: Int): WidgetSceneSpec {
        val k = step.mod(WIDGET_STEPS)
        val look = lookOf(creature.copy(moment = POSES[k]), com.tobirama.terrarium.ui.creature.CreaturePalette.of(snap.wallet))
        return WidgetSceneSpec(
            weather, night, WidgetSceneSpec.plantsOf(snap), WidgetSceneSpec.stableOf(snap), look, POSE_T[k],
        )
    }

    fun description(step: Int): String {
        val panel = when (step.mod(WIDGET_STEPS)) {
            1 -> "${feed.streakDays} day streak"
            2 -> "last 24 hours $pctText"
            3 -> seed?.let { "newest seed ${it.symbol} ${pct(it.gainPct, 0)} since planted" } ?: "no seeds planted yet"
            else -> "wallet $valueText, $pctText today"
        }
        return "${if (sample) com.tobirama.terrarium.data.DataLabels.SAMPLE_SPOKEN + ". " else ""}Terrarium, ${weather.caption.lowercase()}. ${CreatureSpeech.describe(feed.creatureName, creature, snap)} $panel. Tap to switch."
    }
}

/** Newest planted seed for this feed's wallet (sample mode uses the spec's sample seeds). */
fun newestSeed(context: Context, feed: WidgetFeed): PlantedSeed? {
    val key = feed.wallet ?: SeedStore.SAMPLE_KEY
    val stored = SeedStore.load(context, key)
        ?: if (key == SeedStore.SAMPLE_KEY) runCatching { SampleDiscover.planted(SampleDiscover.load(context)) }.getOrNull() else null
    return stored?.maxByOrNull { it.plantedAt }
}

/** Draws widget bitmaps: the pixel scene through BitmapSink, text with the app's own fonts. */
class WidgetRenderer(private val context: Context) {
    private val d = context.resources.displayMetrics.density
    private fun dp(v: Float) = v * d

    private val inter by lazy { ResourcesCompat.getFont(context, R.font.inter_regular) ?: Typeface.DEFAULT }
    private val interSemi by lazy { ResourcesCompat.getFont(context, R.font.inter_semibold) ?: Typeface.DEFAULT_BOLD }
    private val doto by lazy { ResourcesCompat.getFont(context, R.font.doto_bold) ?: Typeface.MONOSPACE }

    private class Theme(night: Boolean) {
        private val c = if (night) NightColors else DayColors
        val card = c.card.toArgb(); val border = c.border.toArgb(); val text = c.text.toArgb()
        val text2 = c.text2.toArgb(); val muted = c.muted.toArgb(); val gain = c.gain.toArgb(); val loss = c.loss.toArgb()
        val frame = if (night) 0x1AFFFFFF else 0x241D1738
        val pillBg = if (night) 0xD10E0B1A.toInt() else 0xE0FFFFFF.toInt()
        val stripBg = if (night) 0xDB0E0B1A.toInt() else 0xF0FFFFFF.toInt()
    }

    private fun paint(tf: Typeface, sizeSp: Float, color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = tf; textSize = dp(sizeSp); this.color = color
    }

    /** Text with its top at [top] (CSS-like line box of [lineDp]). */
    private fun Canvas.text(s: String, x: Float, top: Float, lineDp: Float, p: Paint, alignRight: Boolean = false) {
        val fm = p.fontMetrics
        val baseline = top + (dp(lineDp) - (fm.descent - fm.ascent)) / 2 - fm.ascent
        val xx = if (alignRight) x - p.measureText(s) else x
        drawText(s, xx, baseline, p)
    }

    private fun Canvas.pill(left: Float, top: Float, h: Float, padX: Float, label: String, p: Paint, bg: Int, right: Boolean = false): RectF {
        val w = p.measureText(label) + dp(padX) * 2
        val l = if (right) left - w else left
        val r = RectF(l, top, l + w, top + dp(h))
        drawRoundRect(r, dp(h / 2), dp(h / 2), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg })
        text(label, l + dp(padX), top, h, p)
        return r
    }

    private fun newCanvas(wPx: Int, hPx: Int, radiusDp: Float): Pair<Bitmap, Canvas> {
        val bmp = Bitmap.createBitmap(max(1, wPx), max(1, hPx), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val path = Path().apply { addRoundRect(RectF(0f, 0f, wPx.toFloat(), hPx.toFloat()), dp(radiusDp), dp(radiusDp), Path.Direction.CW) }
        c.clipPath(path)
        return bmp to c
    }

    private fun Canvas.frame(wPx: Int, hPx: Int, radiusDp: Float, color: Int) {
        val half = dp(.5f)
        drawRoundRect(
            RectF(half, half, wPx - half, hPx - half), dp(radiusDp), dp(radiusDp),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = dp(1f); this.color = color },
        )
    }

    /** Scene scaled to the full width with its ground at the bottom of the area; extra height is sky. */
    private fun Canvas.scene(m: WidgetModel, step: Int, areaW: Float, areaH: Float, gridW: Int, gridH: Int, hero: Boolean) {
        val s = areaW / gridW
        val originY = areaH - gridH * s
        save()
        clipRect(0f, 0f, areaW, areaH)
        val spec = m.scene(step)
        drawRect(0f, 0f, areaW, max(0f, originY) + 1, Paint().apply { color = WidgetPalette.sky(spec.weather, spec.night)[0] })
        val sink = BitmapSink(this, s, 0f, originY)
        if (hero) drawHeroScene(sink, spec) else drawSquareScene(sink, spec)
        restore()
    }

    /** 4x2 hero: scene on top, a strip below that cycles Value, Streak, 24h chart, New seed. */
    fun hero(m: WidgetModel, step: Int, wDp: Float, hDp: Float): Bitmap {
        val wPx = dp(wDp).roundToInt(); val hPx = dp(hDp).roundToInt()
        val (bmp, c) = newCanvas(wPx, hPx, 26f)
        val t = Theme(m.night)
        val stripH = dp(68f).coerceAtMost(hPx * .45f)
        val sceneH = hPx - stripH
        c.scene(m, step, wPx.toFloat(), sceneH, HERO_W, HERO_H, hero = true)

        c.pill(dp(10f), dp(10f), 20f, 8f, m.stampText, paint(if (m.sample) interSemi else inter, 12f, t.text2), t.pillBg)
        c.pill(wPx - dp(10f), sceneH - dp(24f), 20f, 10f, m.caption, paint(interSemi, 12f, t.text), t.pillBg, right = true)

        // strip
        c.drawRect(0f, sceneH, wPx.toFloat(), hPx.toFloat(), Paint().apply { color = t.stripBg })
        c.drawRect(0f, sceneH, wPx.toFloat(), sceneH + dp(1f), Paint().apply { color = t.frame })
        val l = dp(14f); val r = wPx - dp(14f)
        val top = sceneH + dp(8f); val boxH = dp(44f)
        val chg = if (m.up) t.gain else t.loss
        when (step.mod(WIDGET_STEPS)) {
            0 -> {
                c.text("Wallet", l, top + boxH / 2 - dp(23f), 16f, paint(inter, 12f, t.muted))
                c.text(m.valueText, l, top + boxH / 2 - dp(7f), 30f, paint(doto, 28f, t.text))
                c.text(m.pctText, r, top + boxH / 2 - dp(19f), 24f, paint(interSemi, 18f, chg), alignRight = true)
                c.text("today", r, top + boxH / 2 + dp(4f), 16f, paint(inter, 12f, t.muted), alignRight = true)
            }
            1 -> {
                val icon = dp(34f); val iy = top + (boxH - icon) / 2
                drawFire(c, l, iy, icon / 8f)
                val numP = paint(doto, 34f, t.text)
                val num = m.feed.streakDays.toString()
                c.text(num, l + icon + dp(8f), top + boxH / 2 - dp(18f), 36f, numP)
                c.text("day streak", l + icon + dp(16f) + numP.measureText(num), top + boxH / 2 - dp(10f), 20f, paint(interSemi, 14f, t.text))
                val sq = dp(16f); val gap = dp(5f)
                var x = r - 6 * sq - 5 * gap
                val sy = top + (boxH - sq) / 2
                val fire = 0xFFFF6B3D.toInt()
                for (k in 0 until 6) {
                    val rect = RectF(x, sy, x + sq, sy + sq)
                    if (k < m.feed.streakDays.coerceAtMost(6)) c.drawRoundRect(rect, dp(4f), dp(4f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fire })
                    else {
                        rect.inset(dp(1f), dp(1f))
                        c.drawRoundRect(rect, dp(3f), dp(3f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fire; style = Paint.Style.STROKE; strokeWidth = dp(2f) })
                    }
                    x += sq + gap
                }
            }
            2 -> {
                c.text("Last 24 hours", l, top + boxH / 2 - dp(22f), 16f, paint(inter, 12f, t.muted))
                c.text(m.pctText, l, top + boxH / 2 - dp(6f), 26f, paint(interSemi, 20f, chg))
                val cw = dp(190f).coerceAtMost((r - l) * .58f); val ch = dp(40f)
                drawChart(c, m.snap.sparkline, r - cw, top + (boxH - ch) / 2, cw, ch, chg)
            }
            else -> {
                val sd = m.seed
                val tile = dp(36f); val ty = top + (boxH - tile) / 2
                val mark = TokenMarks.forSymbol(sd?.symbol ?: "NIMBUS")
                c.drawRoundRect(RectF(l, ty, l + tile, ty + tile), dp(10f), dp(10f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = (mark.tint and 0xFFFFFF) or 0x2E000000 })
                val ms = dp(28f) / 8f
                BitmapSink(c, ms, l + (tile - dp(28f)) / 2, ty + (tile - dp(28f)) / 2).drawMark(mark, 0f, 0f, alpha = if (sd == null) .4f else 1f)
                if (sd == null) {
                    c.text("No seeds yet", l + tile + dp(10f), top + boxH / 2 - dp(19f), 20f, paint(interSemi, 15f, t.text))
                    c.text("Plant one in Discover", l + tile + dp(10f), top + boxH / 2 + dp(1f), 16f, paint(inter, 12f, t.muted))
                } else {
                    val gc = if (sd.gainPct >= 0) t.gain else t.loss
                    c.text(sd.symbol, l + tile + dp(10f), top + boxH / 2 - dp(19f), 20f, paint(interSemi, 15f, t.text))
                    c.text("${pct(sd.gainPct, 0)} since planted", l + tile + dp(10f), top + boxH / 2 + dp(1f), 16f, paint(interSemi, 12f, gc))
                    val gp = paint(interSemi, 12f, t.text2)
                    val label = "GT ${sd.gtScore ?: "?"}"
                    val gw = gp.measureText(label) + dp(20f)
                    val gr = RectF(r - gw, top + boxH / 2 - dp(14f), r, top + boxH / 2 + dp(14f))
                    c.drawRoundRect(gr, dp(14f), dp(14f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = t.border; style = Paint.Style.STROKE; strokeWidth = dp(1f) })
                    c.text(label, gr.left + dp(10f), gr.top, 28f, gp)
                }
            }
        }
        // panel dots
        val dot = dp(5f); val dgap = dp(5f)
        var dx = wPx / 2f - (WIDGET_STEPS * dot + (WIDGET_STEPS - 1) * dgap) / 2
        val dy = hPx - dp(5f) - dot
        for (k in 0 until WIDGET_STEPS) {
            val a = if (k == step.mod(WIDGET_STEPS)) 255 else 77
            c.drawRoundRect(RectF(dx, dy, dx + dot, dy + dot), dot / 2, dot / 2, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = t.text; alpha = a })
            dx += dot + dgap
        }
        c.attribution(wPx - dp(16f), hPx - dp(13f), t.muted)
        c.frame(wPx, hPx, 26f, t.frame)
        return bmp
    }

    /** Single tiny source line at the bottom of each widget: plain text, no logo. */
    private fun Canvas.attribution(right: Float, top: Float, color: Int) {
        text("CoinGecko", right, top, 11f, paint(inter, 9f, color).apply { alpha = 210 }, alignRight = true)
    }

    /** 2x2 scene with the short value, 24h change and weather caption. */
    fun square(m: WidgetModel, step: Int, wDp: Float, hDp: Float): Bitmap {
        val wPx = dp(wDp).roundToInt(); val hPx = dp(hDp).roundToInt()
        val (bmp, c) = newCanvas(wPx, hPx, 26f)
        val t = Theme(m.night)
        c.scene(m, step, wPx.toFloat(), hPx.toFloat(), SQUARE_W, SQUARE_H, hero = false)

        val vp = paint(doto, 24f, t.text); val pp = paint(interSemi, 13f, if (m.up) t.gain else t.loss)
        val bw = max(vp.measureText(m.shortText), pp.measureText(m.pctText)) + dp(16f)
        val box = RectF(dp(10f), dp(10f), dp(10f) + bw, dp(10f) + dp(50f))
        c.drawRoundRect(box, dp(12f), dp(12f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = t.pillBg })
        c.text(m.shortText, box.left + dp(8f), box.top + dp(3f), 28f, vp)
        c.text(m.pctText, box.left + dp(8f), box.top + dp(31f), 16f, pp)
        c.pill(dp(10f), hPx - dp(34f), 20f, 10f, m.caption, paint(interSemi, 12f, t.text), t.pillBg)
        if (m.sample) c.pill(wPx - dp(10f), hPx - dp(34f), 20f, 8f, com.tobirama.terrarium.data.DataLabels.SAMPLE, paint(interSemi, 11f, t.text2), t.pillBg, right = true)
        // On the soil: a light tint so the line stays readable.
        c.attribution(wPx - dp(16f), hPx - dp(13f), 0xFFF3E6D6.toInt())
        c.frame(wPx, hPx, 26f, t.frame)
        return bmp
    }

    private fun drawFire(c: Canvas, x: Float, y: Float, s: Float) {
        val sink = BitmapSink(c, s, x, y)
        val o = 0xFFFF6B3D.toInt()
        sink.rect(3, 0, 2, 1, o); sink.rect(2, 1, 4, 2, o); sink.rect(1, 3, 6, 4, o)
        sink.rect(2, 4, 4, 3, 0xFFFFB43C.toInt()); sink.rect(3, 5, 2, 2, 0xFFFFE08A.toInt()); sink.rect(2, 7, 4, 1, o)
    }

    private fun drawChart(c: Canvas, pts: List<Double>, x: Float, y: Float, w: Float, h: Float, color: Int) {
        if (pts.size < 2) return
        val lo = pts.min(); val hi = pts.max(); val span = (hi - lo).takeIf { it > 0 } ?: 1.0
        val pad = dp(3f)
        val line = Path(); val area = Path()
        pts.forEachIndexed { k, v ->
            val px = x + k * w / (pts.size - 1)
            val py = y + pad + ((1 - (v - lo) / span) * (h - 2 * pad)).toFloat()
            if (k == 0) { line.moveTo(px, py); area.moveTo(px, y + h); area.lineTo(px, py) } else { line.lineTo(px, py); area.lineTo(px, py) }
        }
        area.lineTo(x + w, y + h); area.close()
        c.drawPath(area, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; alpha = 41 })
        c.drawPath(line, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color; style = Paint.Style.STROKE; strokeWidth = dp(2.5f)
            strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND
        })
    }
}
