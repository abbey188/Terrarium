package com.tobirama.terrarium.ui.creature

import com.tobirama.terrarium.domain.CreatureState
import com.tobirama.terrarium.domain.Energy
import com.tobirama.terrarium.domain.Health
import com.tobirama.terrarium.domain.Mood
import com.tobirama.terrarium.domain.Moment
import com.tobirama.terrarium.ui.pixel.PixelSink
import com.tobirama.terrarium.ui.pixel.Steps.frac
import com.tobirama.terrarium.ui.pixel.Steps.step
import com.tobirama.terrarium.ui.pixel.offset
import com.tobirama.terrarium.ui.pixel.px

/*
 * The creature: one 40x46 sprite built from stacked layers. Ported from
 * docs/design/creature-generator.py (art() for the rects, flags() for which layers show).
 */

enum class Eyes { NORMAL, HAPPY, STARS, WIDE, LIDS, SICK }
enum class Mouth { SMILE, GRIN, FLAT, FROWN, WAVY, OPEN, TEETH, SMIRK }
enum class BodyAnim(val period: Float) {
    BREATHE(2.4f), BOUNCE(0.8f), JUMP(1f), SHIVER(0.3f), WOBBLE(1.4f), JITTER(0.25f), SLEEP(3.6f), DROOP(3f), SNEEZE(1.8f)
}

/** Which layers are visible and in which colours. Mirrors the `o` object in flags(). */
data class CreatureLook(
    val bodyC: Int = px(0xFF7F77DD), val bodyD: Int = px(0xFF6A62C8), val bodyL: Int = px(0xFF9A93EC),
    val cheekC: Int = px(0xFFF08FB0),
    val anim: BodyAnim = BodyAnim.BREATHE,
    val chomp: Boolean = false,
    val earsUp: Boolean = true, val earTips: Boolean = false, val earsDroop: Boolean = false,
    val eyes: Eyes = Eyes.NORMAL, val brows: Boolean = false,
    val mouth: Mouth = Mouth.SMILE,
    val tears: Boolean = false, val sweat: Boolean = false, val thermometer: Boolean = false, val germs: Boolean = false,
    val bandage: Boolean = false, val zzz: Boolean = false, val hearts: Boolean = false, val sparkles: Boolean = false,
    val confetti: Boolean = false, val cloud: Boolean = false, val exclaim: Boolean = false, val jitterLines: Boolean = false,
    val coffee: Boolean = false, val aura: Boolean = false, val sneezePuff: Boolean = false, val seed: Boolean = false,
)

private val SICKC = Triple(px(0xFF8DB89A), px(0xFF739E82), px(0xFFB3D6BC))

private fun CreatureLook.body(c: Triple<Int, Int, Int>) = copy(bodyC = c.first, bodyD = c.second, bodyL = c.third)

/** Priority when layers collide: Moment, then Sick, then Sleepy or Wired, then Mood (applied last wins). */
fun lookOf(m: Mood, h: Health, e: Energy, v: Moment?, palette: CreaturePalette = CreaturePalette.LAVENDER): CreatureLook {
    val EXCITED = palette.excited
    val SADC = palette.sad
    var o = CreatureLook().body(palette.body)
    o = when (m) {
        Mood.ECSTATIC -> o.body(EXCITED).copy(eyes = Eyes.STARS, mouth = Mouth.GRIN, sparkles = true, confetti = true, hearts = true, earTips = true, anim = BodyAnim.JUMP)
        Mood.THRIVING -> o.copy(eyes = Eyes.HAPPY, mouth = Mouth.SMILE, hearts = true, sparkles = true, anim = BodyAnim.BOUNCE)
        Mood.RELIEVED -> o.copy(eyes = Eyes.HAPPY, mouth = Mouth.SMILE, bandage = true)
        Mood.CONTENT -> o.copy(eyes = Eyes.NORMAL, mouth = Mouth.SMILE)
        Mood.SHRUG -> o.copy(eyes = Eyes.NORMAL, mouth = Mouth.SMIRK, sweat = true)
        Mood.WORRIED -> o.copy(eyes = Eyes.NORMAL, brows = true, mouth = Mouth.OPEN, sweat = true, anim = BodyAnim.SHIVER)
        Mood.SAD -> o.body(SADC).copy(eyes = Eyes.NORMAL, brows = true, mouth = Mouth.FROWN, tears = true, cloud = true, earsDroop = true, earsUp = false, anim = BodyAnim.DROOP)
    }
    if (e == Energy.WIRED) o = o.copy(eyes = Eyes.WIDE, mouth = Mouth.TEETH, jitterLines = true, coffee = true, earTips = true, brows = false, sweat = false, anim = BodyAnim.JITTER)
    if (e == Energy.SLEEPY) o = o.copy(eyes = Eyes.LIDS, mouth = Mouth.FLAT, zzz = true, brows = false, sweat = false, confetti = false, sparkles = false, hearts = false, tears = false, cloud = false, anim = BodyAnim.SLEEP)
    if (h == Health.GLOWING) o = o.copy(aura = true, sparkles = true)
    if (h == Health.QUEASY) {
        o = o.copy(cheekC = px(0xFF7FD18B), germs = true)
        if (o.mouth == Mouth.SMILE || o.mouth == Mouth.GRIN || o.mouth == Mouth.SMIRK) o = o.copy(mouth = Mouth.WAVY)
    }
    if (h == Health.SICK) {
        o = o.body(SICKC).copy(
            cheekC = px(0xFF6FCF7F), eyes = if (e != Energy.SLEEPY) Eyes.SICK else o.eyes, mouth = Mouth.WAVY,
            thermometer = true, germs = true, earsDroop = true, earsUp = false, earTips = false, cloud = false, tears = false,
            confetti = false, hearts = false, sparkles = false, brows = false, sweat = true, jitterLines = false, coffee = false,
            anim = if (e == Energy.SLEEPY) BodyAnim.SLEEP else BodyAnim.WOBBLE,
        )
    }
    when (v) {
        Moment.CHEER -> o = o.body(EXCITED).copy(
            cheekC = px(0xFFF08FB0), eyes = Eyes.STARS, mouth = Mouth.GRIN, confetti = true, hearts = true, sparkles = true,
            earTips = true, earsUp = true, earsDroop = false, thermometer = false, germs = false, zzz = false, sweat = false,
            brows = false, tears = false, cloud = false, anim = BodyAnim.JUMP,
        )
        Moment.FED -> o = o.copy(eyes = Eyes.HAPPY, mouth = Mouth.SMILE, chomp = true, seed = true, hearts = true, zzz = false, brows = false, sweat = false, anim = BodyAnim.BOUNCE)
        Moment.SNEEZE -> o = o.copy(eyes = Eyes.LIDS, mouth = Mouth.OPEN, sneezePuff = true, germs = true, earsDroop = true, earsUp = false, earTips = false, zzz = false, anim = BodyAnim.SNEEZE)
        Moment.CURIOUS -> o = o.copy(eyes = Eyes.WIDE, mouth = Mouth.OPEN, exclaim = true, earTips = true, earsUp = true, earsDroop = false, zzz = false, brows = false, sweat = false, anim = BodyAnim.BOUNCE)
        null -> Unit
    }
    return o
}

fun lookOf(s: CreatureState, palette: CreaturePalette = CreaturePalette.LAVENDER): CreatureLook =
    lookOf(s.mood, s.health, s.energy, s.moment, palette)

private const val INK = 0xFF1A1440.toInt()
private const val PALE = 0xFFEDE9FF.toInt()
private const val PINK = 0xFFF08FB0.toInt()

/** Body offset for the current animation frame. */
private fun animOffset(a: BodyAnim, t: Float): Pair<Float, Float> {
    val f = frac(t, a.period)
    return when (a) {
        BodyAnim.BREATHE -> 0f to (if (f < .5f) 0f else -1f)
        BodyAnim.BOUNCE -> 0f to (if (f < .5f) 0f else -3f)
        BodyAnim.JUMP -> 0f to when {
            f < .175f -> 0f; f < .35f -> -4f; f < .5f -> -7f; f < .65f -> -4f; else -> 0f
        }
        BodyAnim.SHIVER -> (if (f < 1 / 3f) 0f else if (f < 2 / 3f) -1f else 1f) to 0f
        BodyAnim.WOBBLE -> if (f < .25f) 0f to 0f else if (f < .75f) 1f to 0f else -1f to 1f
        BodyAnim.JITTER -> when ((f * 5).toInt()) { 0 -> 0f to 0f; 1 -> 1f to -1f; 2 -> -1f to 0f; 3 -> 1f to 1f; else -> -1f to -1f }
        BodyAnim.SLEEP, BodyAnim.DROOP -> 0f to (if (f < .5f) 1f else 2f)
        BodyAnim.SNEEZE -> (if (f < .7f) 0f else if (f < .8f) -3f else 1f) to 0f
    }
}

/** Rise-and-fade alpha used by zzz and hearts: 0 -> 1 at 20%, -> 0 at 100%. */
private fun riseAlpha(k: Float) = if (k < .2f) k / .2f else 1f - (k - .2f) / .8f

/**
 * Draws the creature with its 40x46 box at the sink origin. [t] is seconds on the frame clock;
 * pass [still] = true (reduce motion) for the static pose.
 */
fun drawCreature(sink: PixelSink, o: CreatureLook, t: Float, still: Boolean = false) {
    val tt = if (still) 0f else t
    // aura
    if (o.aura) {
        val g = px(0xFFF5C84B)
        sink.rect(2, 12, 36, 32, g, .10f); sink.rect(4, 10, 32, 36, g, .10f); sink.rect(0, 16, 40, 24, g, .08f)
    }
    // shadow
    sink.rect(8, 43, 24, 1, px(0xFF000000), .28f)

    val (ax, ay) = if (still) 0f to 0f else animOffset(o.anim, tt)
    val b = sink.offset(4f + ax, 8f + ay)
    // feet
    b.rect(7, 32, 6, 3, o.bodyD); b.rect(19, 32, 6, 3, o.bodyD); b.rect(7, 31, 18, 1, o.bodyD)
    // ears
    if (o.earsUp) {
        b.rect(4, 4, 5, 8, o.bodyC); b.rect(5, 2, 3, 2, o.bodyC); b.rect(23, 4, 5, 8, o.bodyC); b.rect(24, 2, 3, 2, o.bodyC)
        b.rect(6, 5, 1, 5, PINK, .8f); b.rect(25, 5, 1, 5, PINK, .8f)
    }
    if (o.earTips) { b.rect(5, 0, 3, 2, o.bodyC); b.rect(24, 0, 3, 2, o.bodyC) }
    if (o.earsDroop) {
        b.rect(0, 13, 4, 7, o.bodyC); b.rect(28, 13, 4, 7, o.bodyC)
        b.rect(1, 14, 1, 4, PINK, .8f); b.rect(30, 14, 1, 4, PINK, .8f)
    }
    // body
    b.rect(8, 10, 16, 2, o.bodyC); b.rect(5, 12, 22, 2, o.bodyC); b.rect(3, 14, 26, 14, o.bodyC)
    b.rect(5, 28, 22, 2, o.bodyD); b.rect(7, 30, 18, 2, o.bodyD)
    b.rect(6, 15, 3, 2, o.bodyL); b.rect(9, 12, 4, 1, o.bodyL)
    // core
    b.rect(8, 24, 16, 8, px(0xFFEF9F27), .16f); b.rect(13, 26, 6, 4, px(0xFFEF9F27)); b.rect(14, 27, 4, 2, px(0xFFFAC775))
    // cheeks
    b.rect(6, 22, 3, 2, o.cheekC, .65f); b.rect(23, 22, 3, 2, o.cheekC, .65f)
    // eyes
    val blinking = !still && frac(tt, 4.8f) >= .96f
    when (o.eyes) {
        Eyes.NORMAL -> if (blinking) {
            b.rect(10f, 19.5f, 3f, 1f, INK); b.rect(19f, 19.5f, 3f, 1f, INK)
        } else {
            b.rect(10, 18, 3, 4, INK); b.rect(19, 18, 3, 4, INK); b.rect(10, 18, 1, 1, PALE); b.rect(19, 18, 1, 1, PALE)
        }
        Eyes.HAPPY -> {
            b.rect(10, 20, 1, 1, INK); b.rect(11, 19, 1, 1, INK); b.rect(12, 20, 1, 1, INK)
            b.rect(19, 20, 1, 1, INK); b.rect(20, 19, 1, 1, INK); b.rect(21, 20, 1, 1, INK)
        }
        Eyes.STARS -> {
            val y = px(0xFFFFF3A0)
            b.rect(11, 18, 1, 1, y); b.rect(10, 19, 3, 1, y); b.rect(11, 20, 1, 1, y)
            b.rect(20, 18, 1, 1, y); b.rect(19, 19, 3, 1, y); b.rect(20, 20, 1, 1, y)
        }
        Eyes.WIDE -> {
            b.rect(9, 17, 5, 6, PALE); b.rect(18, 17, 5, 6, PALE); b.rect(11, 19, 2, 2, INK); b.rect(20, 19, 2, 2, INK)
        }
        Eyes.LIDS -> { b.rect(10, 20, 3, 1, INK); b.rect(19, 20, 3, 1, INK) }
        Eyes.SICK -> {
            b.rect(9, 19, 5, 1, INK); b.rect(18, 19, 5, 1, INK); b.rect(10, 20, 3, 2, INK); b.rect(19, 20, 3, 2, INK)
        }
    }
    if (o.brows) { b.rect(9, 16, 2, 1, INK); b.rect(11, 15, 2, 1, INK); b.rect(19, 15, 2, 1, INK); b.rect(21, 16, 2, 1, INK) }
    // mouth (fed chomps between grin and smile)
    val mouth = if (o.chomp && !still) (if (frac(tt, 2f) < .59f) Mouth.GRIN else Mouth.SMILE) else o.mouth
    when (mouth) {
        Mouth.SMILE -> { b.rect(14, 23, 4, 1, INK); b.rect(13, 22, 1, 1, INK); b.rect(18, 22, 1, 1, INK) }
        Mouth.GRIN -> { b.rect(13, 22, 6, 3, INK); b.rect(13, 22, 6, 1, PALE); b.rect(15, 24, 2, 1, PINK) }
        Mouth.FLAT -> b.rect(14, 23, 4, 1, INK)
        Mouth.FROWN -> { b.rect(14, 22, 4, 1, INK); b.rect(13, 23, 1, 1, INK); b.rect(18, 23, 1, 1, INK) }
        Mouth.WAVY -> { b.rect(12, 23, 2, 1, INK); b.rect(14, 22, 2, 1, INK); b.rect(16, 23, 2, 1, INK); b.rect(18, 22, 2, 1, INK) }
        Mouth.OPEN -> b.rect(15, 22, 2, 3, INK)
        Mouth.TEETH -> {
            b.rect(13, 21, 6, 1, INK); b.rect(13, 24, 6, 1, INK); b.rect(13, 22, 6, 2, PALE)
            b.rect(14, 22, 1, 2, INK); b.rect(16, 22, 1, 2, INK); b.rect(18, 22, 1, 2, INK)
        }
        Mouth.SMIRK -> { b.rect(14, 23, 4, 1, INK); b.rect(18, 22, 1, 1, INK) }
    }
    // body accessories
    if (o.bandage) { b.rect(18, 12, 7, 3, px(0xFFF3D9B1)); b.rect(20, 12, 3, 3, px(0xFFFFF1D6)); b.rect(21, 13, 1, 1, px(0xFFD9B27C)) }
    if (o.thermometer) {
        b.rect(18, 24, 9, 2, PALE); b.rect(25, 24, 2, 2, px(0xFFE5484D)); b.rect(20, 24, 1, 1, px(0xFF9A93B8)); b.rect(22, 24, 1, 1, px(0xFF9A93B8))
    }
    if (o.sweat) {
        val dy = if (still) 0f else step(frac(tt, 1.2f), 3) * 3f
        b.rect(26f, 12f + dy, 2f, 3f, px(0xFF4CC2FF)); b.rect(26f, 12f + dy, 1f, 1f, px(0xFFCFF0FF))
    }
    if (o.tears) {
        for ((x, d) in listOf(9f to 0f, 22f to -.7f)) {
            val f = if (still) 0f else frac(tt, 1.4f, d)
            val (dy, a) = if (f < .8f) step(f / .8f, 5) * 5f to 1f else 5f to 1f - step((f - .8f) / .2f, 5)
            b.rect(x, 22f + dy, 1f, 2f, px(0xFF4CC2FF), a)
        }
    }

    // floating items, outer coords
    if (o.cloud) {
        val f = frac(tt, 3.6f)
        val dx = if (still) 0f else when { f < .25f -> 0f; f < .5f -> 1f; f < .75f -> 2f; else -> 1f }
        val c = sink.offset(dx, 0f)
        c.rect(11, 0, 8, 1, px(0xFF8996B8)); c.rect(8, 1, 14, 1, px(0xFF8996B8)); c.rect(6, 2, 18, 2, px(0xFF8996B8)); c.rect(8, 4, 14, 1, px(0xFF6B7799))
        val rf = if (still) 0f else step(frac(tt, .7f), 4)
        val r = sink.offset(0f, rf * 9f)
        val ra = 1f - rf * .7f
        r.rect(14, 6, 1, 2, px(0xFF4CC2FF), ra); r.rect(19, 7, 1, 2, px(0xFF4CC2FF), ra); r.rect(24, 6, 1, 2, px(0xFF4CC2FF), ra)
    }
    if (o.germs) {
        val g = px(0xFF7FD18B)
        listOf(Triple(1, 14, 0f), Triple(36, 20, -.8f), Triple(2, 28, -1.6f)).forEach { (x, y, d) ->
            val f = if (still) 0f else frac(tt, 2.4f, d)
            val (dx, dy) = if (f < 1 / 3f) 0 to 0 else if (f < 2 / 3f) 2 to -2 else -1 to -3
            sink.rect(x + dx, y + dy, 2, 2, g)
        }
    }
    if (o.zzz) {
        val z = px(0xFFCFC8FF)
        for ((i, d) in listOf(0f, -1.4f).withIndex()) {
            val k = if (still) .3f else step(frac(tt, 2.8f, d), 6)
            val s = sink.offset(3f * k, -6f * k)
            val a = riseAlpha(k)
            if (i == 0) { s.rect(31, 8, 3, 1, z, a); s.rect(33, 9, 1, 1, z, a); s.rect(32, 10, 1, 1, z, a); s.rect(31, 11, 3, 1, z, a) }
            else { s.rect(35, 2, 2, 1, z, a); s.rect(36, 3, 1, 1, z, a); s.rect(35, 4, 2, 1, z, a) }
        }
    }
    if (o.hearts) {
        for ((i, d) in listOf(0f, -1.1f).withIndex()) {
            val k = if (still) .3f else step(frac(tt, 2.2f, d), 6)
            val s = sink.offset(0f, -8f * k)
            val a = riseAlpha(k)
            val (hx, hy) = if (i == 0) 1 to 12 else 33 to 16
            s.rect(hx + 1, hy, 1, 1, PINK, a); s.rect(hx + 3, hy, 1, 1, PINK, a); s.rect(hx, hy + 1, 5, 2, PINK, a)
            s.rect(hx + 1, hy + 3, 3, 1, PINK, a); s.rect(hx + 2, hy + 4, 1, 1, PINK, a)
        }
    }
    if (o.sparkles) {
        val y = px(0xFFFFF3A0)
        val a1 = if (still || frac(tt, 1.6f) < .5f) 1f else .25f
        val a2 = if (still || frac(tt, 1.6f, -.8f) < .5f) 1f else .25f
        sink.rect(5, 5, 1, 3, y, a1); sink.rect(4, 6, 3, 1, y, a1); sink.rect(34, 8, 1, 3, y, a1); sink.rect(33, 9, 3, 1, y, a1)
        sink.rect(37, 26, 1, 3, y, a2); sink.rect(36, 27, 3, 1, y, a2); sink.rect(1, 24, 1, 3, y, a2); sink.rect(0, 25, 3, 1, y, a2)
    }
    if (o.confetti) {
        for ((i, d) in listOf(0f, -.7f).withIndex()) {
            val k = if (still) 0f else step(frac(tt, 1.4f, d), 6)
            val s = sink.offset(0f, 10f * k)
            val a = 1f - k
            if (i == 0) {
                s.rect(6, 2, 2, 2, px(0xFFFF6B8A), a); s.rect(22, 0, 2, 2, px(0xFFFFD23C), a)
                s.rect(31, 3, 2, 2, px(0xFF4CC2FF), a); s.rect(14, 4, 2, 2, px(0xFF7FD18B), a)
            } else {
                s.rect(10, 0, 2, 2, px(0xFFFFD23C), a); s.rect(27, 5, 2, 2, px(0xFFFF6B8A), a)
                s.rect(18, 1, 2, 2, px(0xFFB58CFF), a); s.rect(35, 1, 2, 2, px(0xFF7FD18B), a)
            }
        }
    }
    if (o.exclaim) {
        val dy = if (!still && frac(tt, .6f) >= .5f) -1f else 0f
        val s = sink.offset(0f, dy)
        s.rect(33, 1, 2, 5, px(0xFFFFD23C)); s.rect(33, 7, 2, 2, px(0xFFFFD23C))
    }
    if (o.jitterLines) {
        val a = if (still || frac(tt, .25f) < .5f) 1f else .2f
        val z = px(0xFFCFC8FF)
        sink.rect(0, 20, 1, 3, z, a); sink.rect(2, 25, 1, 3, z, a); sink.rect(39, 20, 1, 3, z, a); sink.rect(37, 25, 1, 3, z, a)
    }
    if (o.coffee) {
        sink.rect(34, 39, 4, 4, PALE); sink.rect(38, 40, 1, 2, PALE); sink.rect(35, 40, 2, 1, px(0xFF8A5A3B))
        val a = if (still || frac(tt, 1.2f) < .5f) 1f else .6f
        sink.rect(35, 37, 1, 1, px(0xFFCFC8FF), a); sink.rect(36, 36, 1, 1, px(0xFFCFC8FF), a)
    }
    if (o.sneezePuff) {
        val f = if (still) .7f else frac(tt, 1.8f)
        if (f >= .6f) {
            val k = step((f - .6f) / .4f, 5)
            val s = sink.offset(3f * k, 0f)
            val a = 1f - k
            s.rect(30, 31, 3, 3, PALE, a); s.rect(33, 29, 3, 3, PALE, a); s.rect(34, 33, 3, 3, PALE, a); s.rect(36, 30, 2, 2, PALE, a)
        }
    }
    if (o.seed) {
        val f = if (still) 0f else frac(tt, 2f)
        if (f < .6f) {
            val s = sink.offset(-14f * step(f / .6f, 7), 0f)
            s.rect(36, 30, 2, 2, px(0xFF5FCB71)); s.rect(36, 29, 1, 1, px(0xFF2F7D4A))
        }
    }
}
