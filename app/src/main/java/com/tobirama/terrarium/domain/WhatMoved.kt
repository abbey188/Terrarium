package com.tobirama.terrarium.domain

import com.tobirama.terrarium.data.PortfolioSnapshot
import com.tobirama.terrarium.data.TokenHolding
import kotlin.math.abs

/**
 * One token's part of the day's move, in dollars and in points of yesterday's total.
 * Exact: a holding worth V now after a move of c% gained V x c / (100 + c), so the
 * contributions add up to the wallet's 24h change.
 */
data class Contribution(val token: TokenHolding, val pts: Double, val usd: Double)

/** Dollars gained by a holding worth [valueNow] after a move of [pct] percent. */
fun gainOf(valueNow: Double, pct: Double): Double = if (pct <= -100.0) 0.0 else valueNow * pct / (100.0 + pct)

/** What a holding worth [valueNow] was worth before a move of [pct] percent. */
fun valueBefore(valueNow: Double, pct: Double): Double = valueNow - gainOf(valueNow, pct)

object WhatMoved {
    /** Market moves only: price change on current holdings, measured against yesterday's total. */
    fun contributions(s: PortfolioSnapshot): List<Contribution> {
        val prevTotal = s.tokens.sumOf { valueBefore(it.valueUsd, it.change24h) }
        return s.tokens
            .map { t -> gainOf(t.valueUsd, t.change24h).let { usd -> Contribution(t, if (prevTotal > 0) usd / prevTotal * 100 else 0.0, usd) } }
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
            Weather.RAINBOW -> "New high. ${lifter?.token?.symbol ?: "Everything"} did the lifting."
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

/** One row: [share] 0..1, [move] percent over the period (null if unknown), [usd] gained, [pts] of the starting total. */
data class MoveRow(
    val key: String, val name: String, val symbol: String, val share: Double, val move: Double?,
    val risky: Boolean, val valueNow: Double, val usd: Double, val pts: Double,
)

object Movers {
    const val SMALL_SHARE = 0.05
    const val SMALL_KEY = "small"

    /** Percent change over a period from a token's close series (first to last). */
    private fun chartMove(series: List<Double>?): Double? =
        series?.takeIf { it.size > 1 && it.first() > 0 }?.let { (it.last() / it.first() - 1) * 100 }

    /**
     * Rows for a period, largest absolute contribution first. Each row's dollars are
     * valueNow x c / (1 + c), so the rows add up to the wallet's exact change. Holdings under 5%
     * fold into one "Smaller tokens" row.
     */
    fun rows(s: com.tobirama.terrarium.data.PortfolioSnapshot, details: Map<String, com.tobirama.terrarium.data.TokenDetail>, p: MovePeriod): List<MoveRow> {
        fun moveOf(t: com.tobirama.terrarium.data.TokenHolding): Double? = when (p.chart) {
            null -> t.change24h
            else -> if (t.stable) 0.0 else chartMove(details[t.mint]?.charts?.get(p.chart))
        }
        val moves = s.tokens.associate { it.mint to moveOf(it) }
        val start = s.tokens.sumOf { valueBefore(it.valueUsd, moves[it.mint] ?: 0.0) }
        fun pts(usd: Double) = if (start > 0) usd / start * 100 else 0.0
        val big = s.tokens.filter { it.share >= SMALL_SHARE }
        val small = s.tokens.filter { it.share < SMALL_SHARE }
        val rows = big.map { t ->
            val m = moves[t.mint]
            val usd = m?.let { gainOf(t.valueUsd, it) } ?: 0.0
            MoveRow(t.mint, t.symbol, t.symbol, t.share, m, t.risky, t.valueUsd, usd, pts(usd))
        }.toMutableList()
        if (small.isNotEmpty()) {
            val known = small.filter { moves[it.mint] != null }
            val usd = known.sumOf { gainOf(it.valueUsd, moves[it.mint]!!) }
            val before = known.sumOf { valueBefore(it.valueUsd, moves[it.mint]!!) }
            val move = if (known.isEmpty() || before <= 0) null else usd / before * 100
            rows += MoveRow(SMALL_KEY, "Smaller tokens", "", small.sumOf { it.share }, move, false, small.sumOf { it.valueUsd }, usd, pts(usd))
        }
        return rows.sortedByDescending { kotlin.math.abs(it.pts) }
    }

    /** Wallet move in percent and USD: the rows' dollars add up exactly. */
    fun total(s: com.tobirama.terrarium.data.PortfolioSnapshot, rows: List<MoveRow>): Pair<Double, Double> {
        val usd = rows.sumOf { it.usd }
        val start = s.totalUsd - usd
        return (if (start > 0) usd / start * 100 else 0.0) to usd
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
