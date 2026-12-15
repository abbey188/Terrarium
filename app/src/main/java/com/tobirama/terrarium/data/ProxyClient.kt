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

    class ProxyException(val status: Int) : IOException("proxy returned $status")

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
            if (code !in 200..299) throw ProxyException(code)
            c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }
}
