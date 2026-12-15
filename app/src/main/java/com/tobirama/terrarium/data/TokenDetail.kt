package com.tobirama.terrarium.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

/**
 * Per-token detail for the Token screen. The proxy's GET /token/{mint} returns this shape
 * (CoinGecko token info + pool OHLCV closes); the bundled sample_tokens.json mirrors it.
 */
@Serializable
data class TokenDetail(
    val mint: String,
    val symbol: String,
    val name: String = symbol,
    val priceUsd: Double? = null,
    val gtScore: Int? = null,
    val isHoneypot: Boolean = false,
    val marketCapUsd: Double? = null,
    val volume24hUsd: Double? = null,
    val holders: Long? = null,
    val liquidityUsd: Double? = null,
    /** Share of supply held by the 10 largest holders, percent. */
    val top10Pct: Double? = null,
    val mintRenounced: Boolean? = null,
    val freezeRenounced: Boolean? = null,
    /** Close prices, oldest first, keyed by timeframe: 1H, 1D, 1W, 1M. */
    val charts: Map<String, List<Double>> = emptyMap(),
)

object SampleTokens {
    const val ASSET = "sample_tokens.json"

    fun load(context: Context): Map<String, TokenDetail> =
        context.assets.open(ASSET).bufferedReader().use { parse(it.readText()) }

    fun parse(json: String): Map<String, TokenDetail> =
        SnapshotJson.decodeFromString(ListSerializer(TokenDetail.serializer()), json).associateBy { it.mint }
}
