package com.tobirama.terrarium.data

import kotlinx.serialization.Serializable

/** /api/history: portfolio value over time at today's holdings (proxy computes it from CoinGecko). */
@Serializable
data class PortfolioHistory(
    val asOf: String,
    val basis: String = "current_holdings",
    /** Keys 1D, 1W, 1M; a null period means the history was too thin to show honestly. */
    val periods: Map<String, PeriodSeries?> = emptyMap(),
)

@Serializable
data class PeriodSeries(val fromMs: Long, val toMs: Long, val points: List<Double>, val coverage: Double = 1.0)

enum class PerfPeriod(val key: String, val label: String, val spoken: String) {
    DAY("1D", "1D", "today"), WEEK("1W", "1W", "this week"), MONTH("1M", "1M", "this month"),
}

/**
 * Performance-card maths, pure so it is unit tested. The series is sum of qty x price(t) at today's
 * holdings (the proxy does it for live data; [fromCharts] does it for the bundled sample).
 */
object Performance {
    /** Percent change first -> last point, or null when there is nothing to compare. */
    fun changePct(points: List<Double>): Double? {
        if (points.size < 2) return null
        val first = points.first()
        if (!(first > 0)) return null
        return (points.last() / first - 1) * 100
    }

    /** "Up 3.0% this week", "Down 1.2% today", "Flat this month": the chart's text alternative. */
    fun spoken(points: List<Double>, period: PerfPeriod): String? {
        val c = changePct(points) ?: return null
        val r = Math.round(c * 10) / 10.0
        return when {
            r > 0 -> "Up ${"%.1f".format(java.util.Locale.US, r)}% ${period.spoken}"
            r < 0 -> "Down ${"%.1f".format(java.util.Locale.US, -r)}% ${period.spoken}"
            else -> "Flat ${period.spoken}"
        }
    }

    /**
     * Sample mode: weight each bundled token chart by the amount held (value / price), summed per
     * point. Every holding needs a chart of the same length for the period, else null (no guessing).
     */
    fun fromCharts(snapshot: PortfolioSnapshot, details: Map<String, TokenDetail>, period: PerfPeriod): List<Double>? {
        val held = snapshot.tokens.filter { it.valueUsd > 0 && it.price > 0 }
        if (held.isEmpty()) return null
        val charts = held.map { details[it.mint]?.charts?.get(period.key) ?: return null }
        val n = charts.first().size
        if (n < 2 || charts.any { it.size != n }) return null
        return (0 until n).map { k -> held.indices.sumOf { i -> held[i].valueUsd / held[i].price * charts[i][k] } }
    }

    /** The `h` query for /api/history: mint:qty for the holdings that have a price, largest first. */
    fun holdingsQuery(snapshot: PortfolioSnapshot, max: Int = 20): String? =
        snapshot.tokens.filter { it.valueUsd > 0 && it.price > 0 }.sortedByDescending { it.valueUsd }.take(max)
            .joinToString(",") { "${it.mint}:${"%.6g".format(java.util.Locale.US, it.valueUsd / it.price)}" }
            .ifEmpty { null }
}
