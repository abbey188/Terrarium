package com.tobirama.terrarium.data

import com.tobirama.terrarium.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Talks only to our proxy (never to CoinGecko or Helius). Holds no keys. */
class ProxyClient(private val baseUrl: String = BuildConfig.PROXY_BASE_URL) {

    /** [code] is the proxy's error code (e.g. wallet_limit, rate_limited, busy), never a secret. */
    class ProxyException(val status: Int, val code: String? = null) : IOException("proxy returned $status") {
        /** One friendly line for limits the user can do something about, else null. */
        val friendly: String?
            get() = when (code) {
                "wallet_limit" -> "You've looked at 5 different wallets this hour. Try again later, or view one you've already seen."
                "rate_limited" -> "Lots of refreshes just now. Give it a minute."
                "busy" -> "Terrarium is busy right now. Try again in a few minutes."
                "bad_wallet" -> "That doesn't look like a Solana address."
                else -> null
            }
    }

    suspend fun portfolio(wallet: String): PortfolioSnapshot =
        SnapshotJson.decodeFromString(PortfolioSnapshot.serializer(), get("/api/portfolio?wallet=" + enc(wallet)))

    suspend fun token(mint: String): TokenDetail =
        SnapshotJson.decodeFromString(TokenDetail.serializer(), get("/api/token/" + enc(mint)))

    suspend fun discover(): List<Seed> =
        SnapshotJson.decodeFromString(DiscoverResponse.serializer(), get("/api/discover")).seeds

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private suspend fun get(path: String): String = withContext(Dispatchers.IO) {
        val c = URL(baseUrl + path).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 8_000
            c.readTimeout = 20_000
            c.setRequestProperty("Accept", "application/json")
            val code = c.responseCode
            if (code !in 200..299) {
                val err = runCatching { c.errorStream?.bufferedReader()?.use { it.readText() } }.getOrNull()
                    ?.let { Regex("\"error\"\\s*:\\s*\"([a-z_]+)\"").find(it)?.groupValues?.get(1) }
                throw ProxyException(code, err)
            }
            c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }
}
