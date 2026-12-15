package com.tobirama.terrarium.domain

import com.tobirama.terrarium.data.EventType
import com.tobirama.terrarium.data.PortfolioEvent
import com.tobirama.terrarium.data.PortfolioSnapshot
import java.time.Instant
import kotlin.math.max

/**
 * Deposit detection for the Fed moment: a rise in token amounts that price movement does not
 * explain. Amounts are value / price, so a pure price move changes nothing. Valued at today's
 * prices, the net change in amounts across all tokens is the inflow; a swap nets to about zero.
 */
object Deposits {
    const val MIN_USD = 1.0
    const val MIN_SHARE = 0.005

    private fun amounts(s: PortfolioSnapshot): Map<String, Double> =
        s.tokens.filter { it.price > 0 }.associate { it.mint to it.valueUsd / it.price }

    /** Net inflow in USD between two snapshots of the same wallet (negative = withdrawal). */
    fun inflowUsd(prev: PortfolioSnapshot, now: PortfolioSnapshot): Double {
        val before = amounts(prev)
        return now.tokens.filter { it.price > 0 }.sumOf { t -> (t.valueUsd / t.price - (before[t.mint] ?: 0.0)) * t.price } -
            prev.tokens.filter { p -> now.tokens.none { it.mint == p.mint } }.sumOf { it.valueUsd }
    }

    /** A deposit event if the inflow clears max($1, 0.5% of the wallet); mint = the token that grew most. */
    fun detect(prev: PortfolioSnapshot?, now: PortfolioSnapshot, at: Instant): PortfolioEvent? {
        if (prev == null || prev.wallet != now.wallet) return null
        val inflow = inflowUsd(prev, now)
        if (inflow < max(MIN_USD, MIN_SHARE * now.totalUsd)) return null
        val before = amounts(prev)
        val top = now.tokens.filter { it.price > 0 }.maxByOrNull { t -> (t.valueUsd / t.price - (before[t.mint] ?: 0.0)) * t.price }
        return PortfolioEvent(EventType.DEPOSIT, at.toString(), top?.mint)
    }
}
