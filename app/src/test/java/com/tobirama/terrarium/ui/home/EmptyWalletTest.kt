package com.tobirama.terrarium.ui.home

import com.tobirama.terrarium.data.ExampleWallet
import com.tobirama.terrarium.data.PortfolioSnapshot
import com.tobirama.terrarium.data.Source
import com.tobirama.terrarium.data.TokenHolding
import com.tobirama.terrarium.data.ViewedWallet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmptyWalletTest {
    private val sol = TokenHolding(mint = "So11111111111111111111111111111111111111112", symbol = "SOL", share = 1.0, price = 150.0, change24h = 1.0, valueUsd = 300.0)
    private fun snap(source: Source, tokens: List<TokenHolding>) = PortfolioSnapshot(
        wallet = "w", totalUsd = tokens.sumOf { it.valueUsd }, change24hPct = 0.0, change24hUsd = 0.0,
        tokens = tokens, asOf = "2026-12-15T13:00:00Z", source = source,
    )

    @Test fun aConnectedWalletWithNothingGetsTheEmptyState() {
        assertTrue(HomeState(snapshot = snap(Source.LIVE, emptyList())).emptyWallet)
        assertTrue(HomeState(snapshot = snap(Source.CACHED, emptyList())).emptyWallet)
    }

    @Test fun holdingsOrSampleNeverShowIt() {
        assertFalse(HomeState(snapshot = snap(Source.LIVE, listOf(sol))).emptyWallet)
        assertFalse(HomeState(snapshot = snap(Source.SAMPLE, emptyList())).emptyWallet)
        assertFalse(HomeState(snapshot = null).emptyWallet)
    }

    @Test fun theExampleIsAValidPublicAddress() {
        assertEquals(ExampleWallet.ADDRESS, ViewedWallet.normalize(ExampleWallet.ADDRESS))
    }
}
