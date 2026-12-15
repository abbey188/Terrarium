package com.tobirama.terrarium.ui.creature

import com.tobirama.terrarium.domain.Energy
import com.tobirama.terrarium.domain.Health
import com.tobirama.terrarium.domain.Mood
import com.tobirama.terrarium.domain.Weather
import com.tobirama.terrarium.ui.garden.skyColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow
import kotlin.math.sqrt

class CreaturePaletteTest {
    private fun lum(c: Int): Double {
        fun f(v: Int): Double { val s = v / 255.0; return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4) }
        return 0.2126 * f((c shr 16) and 0xFF) + 0.7152 * f((c shr 8) and 0xFF) + 0.0722 * f(c and 0xFF)
    }
    private fun contrast(a: Int, b: Int): Double { val x = lum(a); val y = lum(b); return (maxOf(x, y) + .05) / (minOf(x, y) + .05) }
    private fun dist(a: Int, b: Int): Double {
        fun d(s: Int) = (((a shr s) and 0xFF) - ((b shr s) and 0xFF)).toDouble()
        return sqrt(d(16).pow(2) + d(8).pow(2) + d(0).pow(2))
    }
    private val INK = 0xFF1A1440.toInt()

    @Test fun sameWalletAlwaysGetsTheSamePalette() {
        val a = "7xKXtg2CW87d97TXJSDpbD5jBkheTqA83TZRuJosgAsU"
        repeat(5) { assertEquals(CreaturePalette.of(a), CreaturePalette.of(a)) }
        assertEquals(CreaturePalette.of(a), CreaturePalette.of(" $a "))
        assertEquals(CreaturePalette.of("sample"), CreaturePalette.of("sample"))
        assertEquals(CreaturePalette.LAVENDER, CreaturePalette.of(null))
    }

    @Test fun atLeastSixPalettesAndWalletsSpreadAcrossThem() {
        assertTrue(CreaturePalette.entries.size >= 6)
        val seen = (0 until 600).map { CreaturePalette.of("wallet-$it") }.groupingBy { it }.eachCount()
        assertEquals(CreaturePalette.entries.size, seen.size)
        seen.values.forEach { assertTrue("each palette gets a fair share: $seen", it in 50..150) }
        assertNotEquals(
            setOf(CreaturePalette.of("7xKXtg2CW87d97TXJSDpbD5jBkheTqA83TZRuJosgAsU")),
            setOf("86xCnPeV69n6t3DnyGvkKobf9FdN2H9oiVDdaMpo2MMY", "sample", "8L8q").map { CreaturePalette.of(it) }.toSet() + CreaturePalette.of("x"),
        )
    }

    @Test fun everyBodyStandsOutFromTheSkyBehindIt() {
        // The creature spans art rows 68..104: the middle and bottom sky bands. Each shade is checked
        // on the skies it can appear on (resting: all; excited: rainbow, the Ecstatic weather; sad:
        // storm, the Sad weather), day and night. Bar: the original lavender creature (luminance
        // contrast 1.5, or a clear colour difference).
        fun check(p: CreaturePalette, c: Int, w: Weather) = listOf(false, true).forEach { night ->
            for (sky in skyColors(w, night).drop(1)) {
                assertTrue("$p on $w night=$night: ${contrast(c, sky)} / ${dist(c, sky)}", contrast(c, sky) >= 1.5 || dist(c, sky) >= 60.0)
            }
        }
        for (p in CreaturePalette.entries) {
            Weather.entries.forEach { check(p, p.body.first, it) }
            check(p, p.excited.first, Weather.RAINBOW)
            check(p, p.sad.first, Weather.STORM)
        }
    }

    @Test fun palettesLookDifferentFromEachOther() {
        val all = CreaturePalette.entries
        for (i in all.indices) for (j in i + 1 until all.size) {
            assertTrue("${all[i]} vs ${all[j]}", dist(all[i].body.first, all[j].body.first) >= 40.0)
        }
    }

    @Test fun moodAndHealthLayersStayReadableOnEveryPalette() {
        val sick = lookOf(Mood.CONTENT, Health.SICK, Energy.CALM, null).bodyC
        val queasyCheek = lookOf(Mood.CONTENT, Health.QUEASY, Energy.CALM, null).cheekC
        val stars = 0xFFFFF3A0.toInt(); val pink = 0xFFF08FB0.toInt()
        for (p in CreaturePalette.entries) for (body in listOf(p.body, p.excited, p.sad)) {
            assertTrue("$p eyes", contrast(body.first, INK) >= 3.0)            // eyes, brows, mouth
            assertTrue("$p vs sick tint", dist(body.first, sick) >= 60.0)       // sick still reads as sick
            assertTrue("$p vs queasy cheeks", dist(body.first, queasyCheek) >= 60.0)
            assertTrue("$p vs star eyes", contrast(body.first, stars) >= 2.0)
            assertTrue("$p vs pink cheeks", dist(body.first, pink) >= 60.0)
        }
        // The palette carries into every layer; sick overrides it.
        for (p in CreaturePalette.entries) {
            assertEquals(p.body.first, lookOf(Mood.CONTENT, Health.HEALTHY, Energy.CALM, null, p).bodyC)
            assertEquals(p.sad.first, lookOf(Mood.SAD, Health.HEALTHY, Energy.CALM, null, p).bodyC)
            assertEquals(p.excited.first, lookOf(Mood.ECSTATIC, Health.HEALTHY, Energy.CALM, null, p).bodyC)
            assertEquals(sick, lookOf(Mood.SAD, Health.SICK, Energy.CALM, null, p).bodyC)
        }
    }
}
