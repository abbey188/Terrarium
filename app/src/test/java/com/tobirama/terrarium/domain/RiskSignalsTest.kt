package com.tobirama.terrarium.domain

import com.tobirama.terrarium.data.SampleTokens
import com.tobirama.terrarium.data.TokenDetail
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class RiskSignalsTest {
    private val details = SampleTokens.parse(File("src/main/assets/sample_tokens.json").readText()).values.associateBy { it.symbol }

    @Test fun verdictThresholds() {
        assertEquals(Verdict.HEALTHY, RiskSignals.verdict(75))
        assertEquals(Verdict.CAREFUL, RiskSignals.verdict(74))
        assertEquals(Verdict.CAREFUL, RiskSignals.verdict(50))
        assertEquals(Verdict.RISKY, RiskSignals.verdict(49))
        assertEquals(Verdict.RISKY, RiskSignals.verdict(96, honeypot = true))
        assertEquals(Verdict.UNKNOWN, RiskSignals.verdict(null))
    }

    @Test fun summariesMatchTheTokenBoard() {
        assertEquals("Deep liquidity, no red flags", RiskSignals.summary(details["SOL"], null))
        assertEquals("Pools fine, big holders own a lot", RiskSignals.summary(details["BONK"], null))
        assertEquals("Thin pools, owner can mint more", RiskSignals.summary(details["FREE-CLAIM"], null))
        assertEquals("Not enough data yet", RiskSignals.summary(TokenDetail("m", "X"), null))
    }

    @Test fun signalLevels() {
        val free = RiskSignals.signals(details["FREE-CLAIM"], null)
        assertEquals(listOf(Level.BAD, Level.BAD, Level.BAD), free.map { it.level })
        assertEquals("Low · $4.2K", free[0].value)
        val bonk = RiskSignals.signals(details["BONK"], null)
        assertEquals(listOf(Level.GOOD, Level.CAREFUL, Level.GOOD), bonk.map { it.level })
    }

    @Test fun compactNumbers() {
        assertEquals("$74.1B", RiskSignals.compactUsd(74.1e9))
        assertEquals("$96M", RiskSignals.compactUsd(96e6))
        assertEquals("890K", RiskSignals.compact(890_000.0))
        assertEquals("214", RiskSignals.compact(214.0))
    }
}
