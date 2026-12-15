package com.tobirama.terrarium.domain

import com.tobirama.terrarium.data.SampleData
import com.tobirama.terrarium.data.SampleTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.io.File

class MoversTest {
    private val snap = SampleData.parse(File("src/main/assets/sample_snapshot.json").readText())
    private val details = SampleTokens.parse(File("src/main/assets/sample_tokens.json").readText())

    @Test fun todayMatchesSpecMath() {
        val rows = Movers.rows(snap, details, MovePeriod.TODAY)
        val sol = rows.first()
        assertEquals("SOL", sol.name)
        assertEquals(32.89, sol.usd, 0.01) // $471.39 x 7.5 / 107.5
        assertEquals(2.73, sol.pts, 0.01)
        val (pct, usd) = Movers.total(snap, rows)
        assertEquals(snap.change24hPct, pct, 0.05)
        assertEquals(snap.change24hUsd, usd, 0.01) // rows sum to the exact total
        assertEquals(snap.change24hUsd, rows.sumOf { it.usd }, 0.01)
        assertEquals("SOL pulled you up 2.73 points.", Movers.speech(sol))
    }

    @Test fun smallHoldingsFoldIntoOneRow() {
        val rows = Movers.rows(snap, details, MovePeriod.TODAY)
        val small = rows.first { it.key == Movers.SMALL_KEY }
        assertEquals(0.12, small.share, 1e-9) // PYTH, RAY, WIF, FREE-CLAIM
    }

    @Test fun weekAndMonthUseChartHistory() {
        val week = Movers.rows(snap, details, MovePeriod.WEEK).first { it.name == "SOL" }
        assertNotNull(week.move)
        assertEquals(12.0, week.move!!, 0.5) // board: SOL 1W ends at +12%
        assertEquals(0.0, Movers.rows(snap, details, MovePeriod.MONTH).first { it.name == "USDC" }.move!!, 1e-9)
    }

    @Test fun whatIfIsShareTimesMove() {
        val sol = Movers.rows(snap, details, MovePeriod.TODAY).first()
        val (pts, usd) = Movers.whatIf(snap, sol, 10)
        assertEquals(3.8, pts, 1e-9)
        assertEquals(snap.totalUsd * 0.038, usd, 1e-6)
    }

    @Test fun exactForBigMovesAndEveryDemoWeather() {
        com.tobirama.terrarium.domain.Weather.entries.forEach { w ->
            val s = com.tobirama.terrarium.data.SampleData.forWeather(snap, w)
            val rows = Movers.rows(s, details, MovePeriod.TODAY)
            assertEquals("$w", s.change24hUsd, rows.sumOf { it.usd }, 0.01)
            assertEquals("$w", s.change24hPct, Movers.total(s, rows).first, 0.01)
            assertEquals("$w lands in its weather", w, com.tobirama.terrarium.domain.Weather.of(s))
        }
        // A token up 25% that is 77% of the wallet: its dollars can never exceed the wallet's gain.
        assertEquals(25.0, gainOf(125.0, 25.0), 1e-9)
        assertEquals(100.0, valueBefore(125.0, 25.0), 1e-9)
    }
}
