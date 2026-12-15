package com.tobirama.terrarium.data

import android.content.Context
import com.tobirama.terrarium.domain.Weather
import com.tobirama.terrarium.domain.valueBefore

/** Demo-safe data: the bundled snapshot plus weather variants for the Demo controls sheet. */
object SampleData {
    const val ASSET = "sample_snapshot.json"
    const val WALLET_KEY = "sample"

    fun load(context: Context): PortfolioSnapshot =
        context.assets.open(ASSET).bufferedReader().use { parse(it.readText()) }

    fun parse(json: String): PortfolioSnapshot = SnapshotJson.decodeFromString(PortfolioSnapshot.serializer(), json)

    /**
     * Rewrites the sample's 24h moves so the portfolio lands in [weather]. Per-token moves come
     * from the Main design board; shares stay fixed so the dome layout does not jump.
     */
    fun forWeather(base: PortfolioSnapshot, weather: Weather): PortfolioSnapshot {
        // The bundled snapshot is the sunny day; keep its exact spec numbers.
        if (weather == Weather.SUNNY && Weather.of(base) == Weather.SUNNY) return base
        val i = weather.ordinal
        val table = mapOf(
            "SOL" to doubleArrayOf(14.2, 7.5, 1.2, -3.9, -9.8),
            "JUP" to doubleArrayOf(16.5, 8.0, 0.8, -4.4, -11.5),
            "BONK" to doubleArrayOf(9.0, -9.0, -1.6, -7.2, -16.0),
            "USDC" to doubleArrayOf(0.0, 0.0, 0.0, 0.0, 0.0),
        )
        val smallMove = doubleArrayOf(5.0, 1.0, 0.3, -2.0, -8.0)[i]
        val sunnySmall = 1.025 // the bundled small-token bucket's own average move
        val moved = base.tokens.map { t ->
            val row = table[t.symbol]
            if (row != null) t.copy(change24h = row[i])
            else t.copy(change24h = t.change24h - sunnySmall + smallMove)
        }
        // Exact model: each holding's value before the move stays fixed; its value now follows
        // the new move, so totals and per-token contributions add up.
        val before = base.tokens.associate { it.mint to valueBefore(it.valueUsd, it.change24h) }
        val withValues = moved.map { it.copy(valueUsd = (before[it.mint] ?: 0.0) * (1 + it.change24h / 100.0)) }
        val total = withValues.sumOf { it.valueUsd }
        val prev = before.values.sum()
        val pct = if (prev > 0) (total / prev - 1) * 100 else 0.0
        val scaled = withValues.map { it.copy(share = if (total > 0) it.valueUsd / total else 0.0) }
        val sparkEnd = base.sparkline.lastOrNull() ?: base.totalUsd
        return base.copy(
            tokens = scaled,
            totalUsd = total,
            change24hPct = pct,
            change24hUsd = total - prev,
            newHigh7d = weather == Weather.RAINBOW,
            change7dPct = if (weather == Weather.STORM) -6.0 else base.change7dPct,
            sparkline = base.sparkline.map { prev + (it - prev) * (total - prev) / (sparkEnd - prev).let { d -> if (d == 0.0) 1.0 else d } },
        )
    }
}
