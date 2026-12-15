package com.tobirama.terrarium.domain

import com.tobirama.terrarium.data.PortfolioSnapshot
import com.tobirama.terrarium.data.TokenHolding

/** Best and worst 24h movers among the holdings (stablecoins left out). Pure, unit tested. */
object TopMovers {
    data class Pair(val best: TokenHolding, val worst: TokenHolding?)

    fun of(s: PortfolioSnapshot): Pair? {
        val c = s.tokens.filter { it.valueUsd > 0 && !it.stable }
        if (c.isEmpty()) return null
        val best = c.maxBy { it.change24h }
        val worst = c.minBy { it.change24h }.takeIf { it.mint != best.mint }
        return Pair(best, worst)
    }
}

/**
 * GT Score summary for the risk card: how many holdings score healthy (80+), middling (50-79),
 * and which are below 50 or flagged (honeypot, freeze authority). A risk signal, not advice.
 */
object RiskSummary {
    const val WEED = 50
    const val HEALTHY = 80

    data class Summary(val healthy: Int, val middling: Int, val unscored: Int, val weeds: List<TokenHolding>)

    fun of(s: PortfolioSnapshot): Summary? {
        val held = s.tokens.filter { it.valueUsd > 0 && !it.stable }
        if (held.isEmpty() || held.none { it.gtScore != null }) return null
        val weeds = held.filter { (it.gtScore ?: 100) < WEED || it.isHoneypot || it.hasFreezeAuthority }
            .sortedByDescending { it.valueUsd }
        val rest = held - weeds.toSet()
        return Summary(
            healthy = rest.count { (it.gtScore ?: -1) >= HEALTHY },
            middling = rest.count { it.gtScore != null && it.gtScore < HEALTHY },
            unscored = rest.count { it.gtScore == null },
            weeds = weeds,
        )
    }
}
