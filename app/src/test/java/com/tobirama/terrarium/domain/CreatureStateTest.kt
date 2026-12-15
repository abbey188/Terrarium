package com.tobirama.terrarium.domain

import com.tobirama.terrarium.data.EventType
import com.tobirama.terrarium.data.PortfolioEvent
import com.tobirama.terrarium.data.PortfolioSnapshot
import com.tobirama.terrarium.data.SampleData
import com.tobirama.terrarium.data.TokenHolding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File
import java.time.Instant
import java.time.ZoneOffset

class CreatureStateTest {
    private val noon = Instant.parse("2026-12-14T12:00:00Z")
    private val midnight = Instant.parse("2026-12-14T23:00:00Z")

    private fun tok(sym: String, value: Double, gt: Int?, honeypot: Boolean = false, freeze: Boolean = false) =
        TokenHolding(mint = sym, symbol = sym, share = 0.0, price = 1.0, change24h = 0.0, valueUsd = value, gtScore = gt, isHoneypot = honeypot, hasFreezeAuthority = freeze)

    private fun snap(
        c24: Double = 0.0, c7: Double = 0.0, high: Boolean = false, vol: Double? = 3.0,
        tokens: List<TokenHolding> = listOf(tok("A", 100.0, 70)),
        events: List<PortfolioEvent> = emptyList(),
    ) = PortfolioSnapshot(wallet = "w", totalUsd = tokens.sumOf { it.valueUsd }, change24hPct = c24, change24hUsd = 0.0,
        change7dPct = c7, newHigh7d = high, volatility14d = vol, tokens = tokens, events = events, asOf = noon.toString())

    @Test fun moodThresholds() {
        assertEquals(Mood.ECSTATIC, CreatureRules.mood(8.0, 0.0, false))
        assertEquals(Mood.ECSTATIC, CreatureRules.mood(0.0, 0.0, true))
        assertEquals(Mood.THRIVING, CreatureRules.mood(1.0, 0.0, false))
        assertEquals(Mood.THRIVING, CreatureRules.mood(7.99, 2.0, false))
        assertEquals(Mood.RELIEVED, CreatureRules.mood(2.0, -3.5, false))
        assertEquals(Mood.THRIVING, CreatureRules.mood(2.0, -3.0, false))
        assertEquals(Mood.CONTENT, CreatureRules.mood(0.99, 0.0, false))
        assertEquals(Mood.CONTENT, CreatureRules.mood(-0.99, 0.0, false))
        assertEquals(Mood.SHRUG, CreatureRules.mood(-2.0, 3.5, false))
        assertEquals(Mood.WORRIED, CreatureRules.mood(-1.0, 3.0, false))
        assertEquals(Mood.WORRIED, CreatureRules.mood(-4.99, 0.0, false))
        assertEquals(Mood.SAD, CreatureRules.mood(-5.0, 10.0, false))
    }

    @Test fun healthThresholds() {
        assertEquals(Health.GLOWING, CreatureRules.health(snap(tokens = listOf(tok("A", 50.0, 80), tok("B", 50.0, 95)))))
        // Dust under 1% of the wallet does not block Glowing (a $6 token next to $70K of SOL)...
        assertEquals(Health.GLOWING, CreatureRules.health(snap(tokens = listOf(tok("SOL", 99.5, 90), tok("FO", 0.5, 61)))))
        // ...but a holding of 1% or more does.
        assertEquals(Health.HEALTHY, CreatureRules.health(snap(tokens = listOf(tok("SOL", 99.0, 90), tok("FO", 1.0, 61)))))
        // Risky dust still counts as risk: Queasy, not Glowing.
        assertEquals(Health.QUEASY, CreatureRules.health(snap(tokens = listOf(tok("SOL", 99.5, 90), tok("W", 0.5, 22)))))
        assertEquals(Health.HEALTHY, CreatureRules.health(snap(tokens = listOf(tok("A", 50.0, 79), tok("B", 50.0, 95)))))
        assertEquals(Health.HEALTHY, CreatureRules.health(snap(tokens = listOf(tok("A", 50.0, null)))))
        assertEquals(Health.QUEASY, CreatureRules.health(snap(tokens = listOf(tok("A", 90.0, 90), tok("W", 10.0, 22)))))
        assertEquals(Health.SICK, CreatureRules.health(snap(tokens = listOf(tok("A", 85.0, 90), tok("W", 15.0, 22)))))
        assertEquals(Health.SICK, CreatureRules.health(snap(tokens = listOf(tok("A", 99.0, 90), tok("H", 1.0, 90, honeypot = true)))))
        assertEquals(Health.QUEASY, CreatureRules.health(snap(tokens = listOf(tok("A", 99.0, 90), tok("F", 1.0, 90, freeze = true)))))
    }

    @Test fun energyThresholds() {
        // Wired above 7% daily volatility, Sleepy below 2.5% at night, otherwise Calm.
        assertEquals(Energy.WIRED, CreatureRules.energy(7.1, night = false))
        assertEquals(Energy.WIRED, CreatureRules.energy(7.1, night = true))
        assertEquals(Energy.CALM, CreatureRules.energy(7.0, night = false))
        assertEquals(Energy.CALM, CreatureRules.energy(5.7, night = false)) // a SOL-only wallet
        assertEquals(Energy.CALM, CreatureRules.energy(2.5, night = true))
        assertEquals(Energy.SLEEPY, CreatureRules.energy(1.0, night = true))
        assertEquals(Energy.CALM, CreatureRules.energy(1.0, night = false))
        assertEquals(Energy.CALM, CreatureRules.energy(3.0, night = true))
    }

    @Test fun momentLastsThreeSeconds() {
        val s = snap(events = listOf(PortfolioEvent(EventType.DEPOSIT, noon.toString())))
        assertEquals(Moment.FED, CreatureRules.moment(s, noon.plusSeconds(2)))
        assertNull(CreatureRules.moment(s, noon.plusSeconds(3)))
        assertNull(CreatureRules.moment(s, noon.minusSeconds(1)))
    }

    @Test fun creatureOfUsesClockForSleep() {
        val s = snap(vol = 1.0)
        assertEquals(Energy.CALM, creatureOf(s, noon, ZoneOffset.UTC).energy)
        assertEquals(Energy.SLEEPY, creatureOf(s, midnight, ZoneOffset.UTC).energy)
    }

    @Test fun weatherThresholds() {
        assertEquals(Weather.RAINBOW, Weather.of(8.0))
        assertEquals(Weather.RAINBOW, Weather.of(0.0, newHigh7d = true))
        assertEquals(Weather.SUNNY, Weather.of(1.0))
        assertEquals(Weather.PARTLY_CLOUDY, Weather.of(0.5))
        assertEquals(Weather.PARTLY_CLOUDY, Weather.of(-0.99))
        assertEquals(Weather.DRIZZLE, Weather.of(-1.0))
        assertEquals(Weather.DRIZZLE, Weather.of(-4.99))
        assertEquals(Weather.STORM, Weather.of(-5.0))
    }

    @Test fun sampleSnapshotMatchesSpec() {
        val s = SampleData.parse(File("src/main/assets/sample_snapshot.json").readText())
        assertEquals(1240.50, s.totalUsd, 0.001)
        assertEquals(Weather.SUNNY, Weather.of(s))
        val state = creatureOf(s, noon, ZoneOffset.UTC)
        assertEquals(Mood.THRIVING, state.mood)
        assertEquals(Health.QUEASY, state.health)
        assertEquals(Energy.CALM, state.energy)
        val top = WhatMoved.topInDirection(s)!!
        assertEquals("SOL", top.token.symbol)
        // Exact: $471.39 x 7.5 / 107.5 = $32.89, i.e. 2.73 pts of yesterday's $1,204.95.
        assertEquals(32.89, top.usd, 0.01)
        assertEquals(2.73, top.pts, 0.01)
        // Contributions add up to the wallet's 24h change.
        assertEquals(s.change24hUsd, WhatMoved.contributions(s).sumOf { it.usd }, 0.01)
        assertEquals("SOL lifted you most", WhatMoved.title(s))
        assertEquals("SOL carried you. BONK dragged.", WhatMoved.creatureLine(s))
        for (w in Weather.entries) assertEquals(w, Weather.of(SampleData.forWeather(s, w)))
    }
}
