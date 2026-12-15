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

/** Periods on the What moved screen. */
enum class MovePeriod(val label: String, val since: String, val chart: String?) {
    TODAY("Today", "vs yesterday", null), WEEK("Week", "vs a week ago", "1W"), MONTH("Month", "vs a month ago", "1M"),
}

/** One row: [share] 0..1, [move] percent over the period (null if unknown), [pts] = share x move. */
data class MoveRow(val key: String, val name: String, val symbol: String, val share: Double, val move: Double?, val risky: Boolean) {
    val pts: Double get() = (move ?: 0.0) * share
}

object Movers {
    const val SMALL_SHARE = 0.05
    const val SMALL_KEY = "small"

    /** Percent change over a period from a token's close series (first to last). */
    private fun chartMove(series: List<Double>?): Double? =
        series?.takeIf { it.size > 1 && it.first() > 0 }?.let { (it.last() / it.first() - 1) * 100 }

    /**
     * Rows for a period, largest absolute contribution first. Holdings under 5% fold into one
     * "Smaller tokens" row whose move is their value-weighted average.
     */
    fun rows(s: com.tobirama.terrarium.data.PortfolioSnapshot, details: Map<String, com.tobirama.terrarium.data.TokenDetail>, p: MovePeriod): List<MoveRow> {
        fun moveOf(t: com.tobirama.terrarium.data.TokenHolding): Double? = when (p.chart) {
            null -> t.change24h
            else -> if (t.stable) 0.0 else chartMove(details[t.mint]?.charts?.get(p.chart))
        }
        val big = s.tokens.filter { it.share >= SMALL_SHARE }
        val small = s.tokens.filter { it.share < SMALL_SHARE }
        val rows = big.map { MoveRow(it.mint, it.symbol, it.symbol, it.share, moveOf(it), it.risky) }.toMutableList()
        if (small.isNotEmpty()) {
            val share = small.sumOf { it.share }
            val known = small.mapNotNull { t -> moveOf(t)?.let { t.share to it } }
            val move = if (known.isEmpty() || share <= 0) null else known.sumOf { (w, m) -> w * m } / known.sumOf { it.first }
            rows += MoveRow(SMALL_KEY, "Smaller tokens", "", share, move, false)
        }
        return rows.sortedByDescending { kotlin.math.abs(it.pts) }
    }

    /** Portfolio move in percent and USD for the rows (same holdings; USD on the starting value). */
    fun total(s: com.tobirama.terrarium.data.PortfolioSnapshot, rows: List<MoveRow>): Pair<Double, Double> {
        val pts = rows.sumOf { it.pts }
        val start = s.totalUsd / (1 + pts / 100)
        return pts to (s.totalUsd - start)
    }

    /** What-if: the selected row moving [pct] changes the wallet by share x pct points. */
    fun whatIf(s: com.tobirama.terrarium.data.PortfolioSnapshot, row: MoveRow, pct: Int): Pair<Double, Double> {
        val pts = row.share * pct
        return pts to s.totalUsd * pts / 100
    }

    fun speech(row: MoveRow?): String = when {
        row == null -> "Nothing moved."
        row.move == null -> "${row.name}: no history yet."
        row.pts > 0.005 -> "${row.name} pulled you up ${String.format(java.util.Locale.US, "%.2f", row.pts)} points."
        row.pts < -0.005 -> "${row.name} dragged you down ${String.format(java.util.Locale.US, "%.2f", -row.pts)} points."
        else -> "${row.name} stayed flat."
    }
}
