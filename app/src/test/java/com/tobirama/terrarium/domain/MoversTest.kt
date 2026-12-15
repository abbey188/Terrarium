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
        assertEquals(2.85, sol.pts, 1e-9) // 38% x +7.5%
        val (pct, usd) = Movers.total(snap, rows)
        assertEquals(snap.change24hPct, pct, 0.05)
        assertEquals(snap.change24hUsd, usd, 0.6)
        assertEquals("SOL pulled you up 2.85 points.", Movers.speech(sol))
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
}
