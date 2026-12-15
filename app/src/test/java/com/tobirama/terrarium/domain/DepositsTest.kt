package com.tobirama.terrarium.domain

import com.tobirama.terrarium.data.EventType
import com.tobirama.terrarium.data.PortfolioSnapshot
import com.tobirama.terrarium.data.TokenHolding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class DepositsTest {
    private val at = Instant.parse("2026-12-15T09:00:00Z")
    private fun t(sym: String, amount: Double, price: Double) =
        TokenHolding(mint = sym, symbol = sym, share = 0.0, price = price, change24h = 0.0, valueUsd = amount * price)
    private fun snap(vararg tokens: TokenHolding) =
        PortfolioSnapshot(wallet = "W", totalUsd = tokens.sumOf { it.valueUsd }, change24hPct = 0.0, change24hUsd = 0.0, tokens = tokens.toList(), asOf = at.toString())

    @Test fun priceMoveIsNotADeposit() {
        assertNull(Deposits.detect(snap(t("SOL", 2.0, 100.0)), snap(t("SOL", 2.0, 130.0)), at))
    }

    @Test fun moreTokensAtTheSamePriceIsADeposit() {
        val e = Deposits.detect(snap(t("SOL", 2.0, 100.0)), snap(t("SOL", 3.0, 101.0)), at)!!
        assertEquals(EventType.DEPOSIT, e.type); assertEquals("SOL", e.mint)
    }

    @Test fun newTokenArrivingIsADeposit() {
        val e = Deposits.detect(snap(t("SOL", 2.0, 100.0)), snap(t("SOL", 2.0, 100.0), t("JUP", 100.0, 0.2)), at)!!
        assertEquals("JUP", e.mint)
    }

    @Test fun swapNetsOut() {
        // 1 SOL (100) swapped for 500 JUP (0.2 each = 100).
        assertNull(Deposits.detect(snap(t("SOL", 2.0, 100.0)), snap(t("SOL", 1.0, 100.0), t("JUP", 500.0, 0.2)), at))
    }

    @Test fun dustAndWithdrawalsIgnored() {
        assertNull(Deposits.detect(snap(t("SOL", 2.0, 100.0)), snap(t("SOL", 2.001, 100.0)), at))
        assertNull(Deposits.detect(snap(t("SOL", 2.0, 100.0)), snap(t("SOL", 1.0, 100.0)), at))
        assertNull(Deposits.detect(null, snap(t("SOL", 2.0, 100.0)), at))
    }
}
