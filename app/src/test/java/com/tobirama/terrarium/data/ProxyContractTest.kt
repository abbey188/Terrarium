package com.tobirama.terrarium.data

import com.tobirama.terrarium.domain.Weather
import com.tobirama.terrarium.domain.creatureOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/** Decodes the proxy's real output (written by proxy/test/proxy.test.ts) into the app's models. */
class ProxyContractTest {
    private fun res(name: String) = javaClass.classLoader!!.getResource(name)!!.readText()

    @Test fun portfolioDecodes() {
        val s = SnapshotJson.decodeFromString(PortfolioSnapshot.serializer(), res("proxy_portfolio.json"))
        assertEquals(Source.LIVE, s.source)
        assertTrue(s.tokens.isNotEmpty())
        assertEquals(1.0, s.tokens.sumOf { it.share }, 1e-6)
        assertEquals(25, s.sparkline.size)
        val usdc = s.tokens.first { it.symbol == "USDC" }
        assertTrue(usdc.stable)
        assertNull(usdc.gtScore)
        val weed = s.tokens.first { it.risky }
        assertTrue(weed.hasFreezeAuthority)
        // Domain rules run on it without surprises.
        Weather.of(s)
        creatureOf(s, Instant.parse(s.asOf))
    }

    @Test fun tokenDecodes() {
        val d = SnapshotJson.decodeFromString(TokenDetail.serializer(), res("proxy_token.json"))
        assertEquals("BONK", d.symbol)
        assertEquals(setOf("1H", "1D", "1W", "1M"), d.charts.keys)
        assertEquals(true, d.mintRenounced)
        assertTrue((d.holders ?: 0) > 1_000_000)
    }
}
