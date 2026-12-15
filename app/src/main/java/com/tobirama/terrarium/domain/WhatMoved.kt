package com.tobirama.terrarium.domain

import com.tobirama.terrarium.data.PortfolioSnapshot
import com.tobirama.terrarium.data.TokenHolding
import kotlin.math.abs

/** One token's share of the day's move: weight x 24h move (38% x +7.5% = +2.85 pts). */
data class Contribution(val token: TokenHolding, val pts: Double, val usd: Double)

object WhatMoved {
    /** Market moves only: price change on current holdings, measured against yesterday's total. */
    fun contributions(s: PortfolioSnapshot): List<Contribution> {
        val prevTotal = s.totalUsd - s.change24hUsd
        return s.tokens
            .map { Contribution(it, it.contributionPts, it.contributionPts / 100.0 * prevTotal) }
            .sortedByDescending { abs(it.pts) }
    }

    fun top(s: PortfolioSnapshot): Contribution? = contributions(s).firstOrNull { it.pts != 0.0 }

    /** Biggest move in the same direction as the portfolio, for "SOL lifted you most". */
    fun topInDirection(s: PortfolioSnapshot): Contribution? {
        val up = s.change24hPct >= 0
        return contributions(s).firstOrNull { if (up) it.pts > 0 else it.pts < 0 } ?: top(s)
    }

    fun title(s: PortfolioSnapshot): String {
        val c = topInDirection(s) ?: return "Nothing moved today"
        return when {
            c.pts > 0 && s.change24hPct >= 1 -> "${c.token.symbol} lifted you most"
            c.pts > 0 -> "${c.token.symbol} edged you up"
            else -> "${c.token.symbol} pulled you down most"
        }
    }

    /** The creature's one line about the day. */
    fun creatureLine(s: PortfolioSnapshot): String {
        val cs = contributions(s)
        val lifter = cs.firstOrNull { it.pts > 0.3 }
        val dragger = cs.firstOrNull { it.pts < -0.3 }
        val stable = s.tokens.firstOrNull { it.stable && it.share >= 0.1 }
        val w = Weather.of(s)
        return when (w) {
            Weather.RAINBOW -> "New high! ${lifter?.token?.symbol ?: "Everything"} did the lifting."
            Weather.SUNNY -> if (lifter != null && dragger != null) "${lifter.token.symbol} carried you. ${dragger.token.symbol} dragged."
            else "${lifter?.token?.symbol ?: "Your garden"} carried you today."
            Weather.PARTLY_CLOUDY -> "Quiet day. Nothing big moved."
            Weather.DRIZZLE -> "${dragger?.token?.symbol ?: "Prices"} slipped." + (stable?.let { " ${it.symbol} held steady." } ?: "")
            Weather.STORM -> "Big drop." + (stable?.let { " ${it.symbol} kept you afloat." } ?: " Hold tight.")
        }
    }
}
