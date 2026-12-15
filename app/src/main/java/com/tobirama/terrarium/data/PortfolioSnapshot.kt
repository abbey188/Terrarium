package com.tobirama.terrarium.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The single contract between data and UI. Screens, the widget, weather and the creature all
 * render from one of these. The proxy returns this shape; the widget renders the cached copy.
 */
@Serializable
data class PortfolioSnapshot(
    val wallet: String,
    val totalUsd: Double,
    /** Value-weighted 24h move of current holdings, in percent (3.2 = +3.2%). */
    val change24hPct: Double,
    val change24hUsd: Double,
    /** Same holdings, close today vs 7 days ago, deposits excluded. Percent. */
    val change7dPct: Double = 0.0,
    /** Portfolio value closed at a new 7-day high. */
    val newHigh7d: Boolean = false,
    /** Value-weighted stdev of daily returns over 14 days, percent. Null when unknown. */
    val volatility14d: Double? = null,
    val fx: Fx = Fx(),
    val tokens: List<TokenHolding> = emptyList(),
    /** Portfolio value points, oldest first, for the 24h chart. */
    val sparkline: List<Double> = emptyList(),
    /** One-shot events the creature reacts to (deposit, new weed, new seed, new high). */
    val events: List<PortfolioEvent> = emptyList(),
    /** ISO-8601 instant. */
    val asOf: String,
    val source: Source = Source.SAMPLE,
    /** ISO-8601 instant this device last fetched it from the proxy; null for sample data. */
    val fetchedAt: String? = null,
) {
    val isEmpty: Boolean get() = tokens.isEmpty() || totalUsd <= 0.0
    /** When this data was last good on this device: the fetch time, else the data's own time. */
    val updatedAt: String get() = fetchedAt ?: asOf
}

@Serializable
data class Fx(val usdNgn: Double = 1540.0)

@Serializable
data class TokenHolding(
    val mint: String,
    val symbol: String,
    val name: String = symbol,
    /** Fraction of wallet value, 0..1. */
    val share: Double,
    val price: Double,
    /** 24h price move in percent. */
    val change24h: Double,
    val valueUsd: Double,
    val gtScore: Int? = null,
    val risky: Boolean = false,
    val stable: Boolean = false,
    val isHoneypot: Boolean = false,
    val hasFreezeAuthority: Boolean = false,
    val logoUri: String? = null,
) {
}

@Serializable
data class PortfolioEvent(
    val type: EventType,
    /** ISO-8601 instant when the event was detected. */
    val at: String,
    val mint: String? = null,
)

@Serializable
enum class EventType {
    @SerialName("new_high") NEW_HIGH,
    @SerialName("deposit") DEPOSIT,
    @SerialName("new_weed") NEW_WEED,
    @SerialName("new_seed") NEW_SEED,
}

@Serializable
enum class Source {
    @SerialName("live") LIVE,
    @SerialName("cached") CACHED,
    @SerialName("sample") SAMPLE,
}

val SnapshotJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    encodeDefaults = true
}
