package com.tobirama.terrarium.data

import com.tobirama.terrarium.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Talks only to our proxy (never to CoinGecko or Helius). Holds no keys. */
class ProxyClient(private val baseUrl: String = BuildConfig.PROXY_BASE_URL) {
    companion object {
        /** History loads in the background (the card appears when it lands), so it may take longer. */
        const val HISTORY_TIMEOUT_MS = 12_000L
    }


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

    /** [holdings] is Performance.holdingsQuery (public mints and amounts; no wallet is sent). */
    suspend fun history(holdings: String): PortfolioHistory =
        SnapshotJson.decodeFromString(PortfolioHistory.serializer(), get("/api/history?h=" + enc(holdings), HISTORY_TIMEOUT_MS))

    suspend fun discover(): List<Seed> =
        SnapshotJson.decodeFromString(DiscoverResponse.serializer(), get("/api/discover")).seeds

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    /**
     * One GET with a whole-request deadline of [StartupPolicy.NETWORK_TIMEOUT_MS]. On timeout the
     * connection is closed and a [SocketTimeoutException] is thrown (an IOException, so callers
     * fall back to cached or sample data). No retries here.
     */
    private suspend fun get(path: String, deadlineMs: Long = StartupPolicy.NETWORK_TIMEOUT_MS): String {
        val c = URL(baseUrl + path).openConnection() as HttpURLConnection
        val ms = deadlineMs.toInt()
        c.connectTimeout = ms
        c.readTimeout = ms
        c.setRequestProperty("Accept", "application/json")
        return try {
            withTimeout(deadlineMs) {
                suspendCancellableCoroutine { cont ->
                    cont.invokeOnCancellation { runCatching { c.disconnect() } }
                    Dispatchers.IO.asExecutor().execute {
                        val r = runCatching { read(c) }
                        if (cont.isActive) cont.resumeWith(r)
                    }
                }
            }
        } catch (e: TimeoutCancellationException) {
            throw SocketTimeoutException("proxy did not answer in $deadlineMs ms")
        } finally {
            c.disconnect()
        }
    }

    private fun read(c: HttpURLConnection): String {
        val code = c.responseCode
        if (code !in 200..299) {
            val err = runCatching { c.errorStream?.bufferedReader()?.use { it.readText() } }.getOrNull()
                ?.let { Regex("\"error\"\\s*:\\s*\"([a-z_]+)\"").find(it)?.groupValues?.get(1) }
            throw ProxyException(code, err)
        }
        return c.inputStream.bufferedReader().use { it.readText() }
    }
}
