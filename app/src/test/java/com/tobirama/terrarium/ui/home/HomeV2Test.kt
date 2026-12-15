package com.tobirama.terrarium.ui.home

import com.tobirama.terrarium.data.PerfPeriod
import com.tobirama.terrarium.data.Performance
import com.tobirama.terrarium.data.PortfolioSnapshot
import com.tobirama.terrarium.data.SampleTokens
import com.tobirama.terrarium.data.SnapshotJson
import com.tobirama.terrarium.data.Source
import com.tobirama.terrarium.data.TokenDetail
import com.tobirama.terrarium.data.TokenHolding
import com.tobirama.terrarium.domain.RiskSummary
import com.tobirama.terrarium.domain.TopMovers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class HomeV2Test {
    private fun h(sym: String, value: Double, price: Double, ch: Double = 0.0, gt: Int? = 90, stable: Boolean = false) =
        TokenHolding(mint = sym.padEnd(32, '1'), symbol = sym, share = 0.0, price = price, change24h = ch, valueUsd = value, gtScore = gt, stable = stable)
    private fun snap(vararg t: TokenHolding, source: Source = Source.LIVE): PortfolioSnapshot {
        val total = t.sumOf { it.valueUsd }
        return PortfolioSnapshot("w", total, 0.0, 0.0, tokens = t.map { it.copy(share = it.valueUsd / total) }, asOf = "2026-12-15T12:00:00Z", source = source)
    }

    @Test fun seriesMathsWeightsChartsByAmountHeld() {
        // 2 SOL (value 200 at $100) + 50 USDC; SOL chart 120 -> 100, USDC flat.
        val s = snap(h("SOL", 200.0, 100.0), h("USDC", 50.0, 1.0, stable = true))
        val d = mapOf(
            s.tokens[0].mint to TokenDetail(s.tokens[0].mint, "SOL", charts = mapOf("1W" to listOf(120.0, 110.0, 100.0))),
            s.tokens[1].mint to TokenDetail(s.tokens[1].mint, "USDC", charts = mapOf("1W" to listOf(1.0, 1.0, 1.0))),
        )
        val pts = Performance.fromCharts(s, d, PerfPeriod.WEEK)!!
        assertEquals(listOf(290.0, 270.0, 250.0), pts.map { Math.round(it * 100) / 100.0 })
        assertEquals(-13.79, Performance.changePct(pts)!!, 0.01)
        assertEquals("Down 13.8% this week", Performance.spoken(pts, PerfPeriod.WEEK))
        assertEquals("Up 3.0% today", Performance.spoken(listOf(100.0, 103.0), PerfPeriod.DAY))
        assertEquals("Flat this month", Performance.spoken(listOf(100.0, 100.0), PerfPeriod.MONTH))
        // A holding without that period's chart: no series (never guessed).
        assertNull(Performance.fromCharts(s, d, PerfPeriod.MONTH))
        assertNull(Performance.changePct(listOf(1.0)))
    }

    @Test fun bundledSampleSeriesEndsAtTheSampleTotal() {
        val dir = listOf(File("src/main/assets"), File("app/src/main/assets")).first { it.exists() }
        val s = SnapshotJson.decodeFromString(PortfolioSnapshot.serializer(), File(dir, "sample_snapshot.json").readText())
        val d = SampleTokens.parse(File(dir, "sample_tokens.json").readText())
        for (p in PerfPeriod.entries) {
            val pts = Performance.fromCharts(s, d, p)!!
            assertEquals("$p ends at today's value", s.totalUsd, pts.last(), 1.0)
        }
    }

    @Test fun holdingsQuerySendsMintAndAmountOnly() {
        val q = Performance.holdingsQuery(snap(h("SOL", 300.0, 150.0), h("JUP", 10.0, 0.5)))!!
        assertEquals("${"SOL".padEnd(32, '1')}:2.00000,${"JUP".padEnd(32, '1')}:20.0000", q)
        assertNull(Performance.holdingsQuery(snap()))
    }

    @Test fun allocationNamesTopFourAndGroupsTheRestAsOther() {
        val s = snap(h("A", 40.0, 1.0), h("B", 25.0, 1.0), h("C", 15.0, 1.0), h("D", 10.0, 1.0), h("E", 6.0, 1.0), h("F", 4.0, 1.0))
        val slices = slicesOf(s)
        assertEquals(listOf("A", "B", "C", "D", "Other"), slices.map { it.symbol })
        assertEquals(0.10, slices.last().share, 1e-9)
        assertEquals(1.0, slices.sumOf { it.share }, 1e-9)
        assertEquals(listOf("A", "B"), slicesOf(snap(h("B", 1.0, 1.0), h("A", 2.0, 1.0))).map { it.symbol })
    }

    @Test fun topMoversSkipStablesAndNeedTwoForWorst() {
        val m = TopMovers.of(snap(h("A", 10.0, 1.0, 5.0), h("B", 10.0, 1.0, -3.0), h("USDC", 10.0, 1.0, 0.1, stable = true)))!!
        assertEquals("A", m.best.symbol); assertEquals("B", m.worst!!.symbol)
        assertNull(TopMovers.of(snap(h("A", 10.0, 1.0, 2.0)))!!.worst)
        assertNull(TopMovers.of(snap(h("USDC", 10.0, 1.0, stable = true))))
    }

    @Test fun riskSummaryListsTokensBelowFifty() {
        val r = RiskSummary.of(snap(h("A", 10.0, 1.0, gt = 91), h("B", 5.0, 1.0, gt = 60), h("W", 20.0, 1.0, gt = 22), h("N", 1.0, 1.0, gt = null)))!!
        assertEquals(1, r.healthy); assertEquals(1, r.middling); assertEquals(1, r.unscored)
        assertEquals(listOf("W"), r.weeds.map { it.symbol })
        assertNull(RiskSummary.of(snap(h("A", 1.0, 1.0, gt = null))))
        assertTrue(RiskSummary.of(snap(h("A", 1.0, 1.0, gt = 85)))!!.weeds.isEmpty())
    }
}
