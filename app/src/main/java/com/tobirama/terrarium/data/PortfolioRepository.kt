package com.tobirama.terrarium.data

import android.content.Context
import android.util.AtomicFile
import com.tobirama.terrarium.domain.Deposits
import java.io.File
import java.time.Instant

/**
 * Where the snapshot comes from: the proxy (live), else the last live snapshot for this wallet
 * (cached), else the bundled sample. The result's `source` says which, and the UI shows it as a chip.
 */
class PortfolioRepository(
    private val context: Context,
    private val proxy: ProxyClient = ProxyClient(),
) {
    sealed interface Outcome {
        val snapshot: PortfolioSnapshot
        data class Live(override val snapshot: PortfolioSnapshot) : Outcome
        data class Cached(override val snapshot: PortfolioSnapshot, val error: Throwable) : Outcome
        data class Sample(override val snapshot: PortfolioSnapshot, val error: Throwable?) : Outcome
    }

    /** [wallet] null = sample mode (no wallet connected). */
    suspend fun load(wallet: String?): Outcome {
        if (wallet == null) return Outcome.Sample(SampleData.load(context), null)
        return try {
            val fetched = proxy.portfolio(wallet).copy(source = Source.LIVE, fetchedAt = Instant.now().toString())
            // Fed moment: a balance rise that price does not explain, against the last snapshot.
            val prev = runCatching { readLast(wallet) }.getOrNull()
            val deposit = Deposits.detect(prev, fetched, Instant.now())
            val live = if (deposit != null) fetched.copy(events = fetched.events + deposit) else fetched
            runCatching { saveLast(live) }
            Outcome.Live(live)
        } catch (e: Exception) {
            val cached = runCatching { readLast(wallet) }.getOrNull()
            if (cached != null) Outcome.Cached(cached.copy(source = Source.CACHED), e)
            else Outcome.Sample(SampleData.load(context), e)
        }
    }

    /** The last live snapshot for [wallet] on this device, marked cached; null if none. */
    fun cached(wallet: String): PortfolioSnapshot? =
        runCatching { readLast(wallet) }.getOrNull()?.copy(source = Source.CACHED)

    /** Portfolio value history at today's holdings, or null if the proxy has none. */
    suspend fun history(holdings: String): PortfolioHistory? = runCatching { proxy.history(holdings) }.getOrNull()

    suspend fun token(mint: String): TokenDetail? = runCatching { proxy.token(mint) }.getOrNull()

    // One file per wallet; the address is a public key, not a secret, but stays on device.
    private fun file(wallet: String) = AtomicFile(File(context.filesDir, "snapshot_${wallet.filter { it.isLetterOrDigit() }}.json"))

    private fun saveLast(s: PortfolioSnapshot) {
        val f = file(s.wallet)
        val out = f.startWrite()
        try {
            out.write(SnapshotJson.encodeToString(PortfolioSnapshot.serializer(), s).toByteArray())
            f.finishWrite(out)
        } catch (e: Exception) {
            f.failWrite(out); throw e
        }
    }

    private fun readLast(wallet: String): PortfolioSnapshot? {
        val f = file(wallet)
        if (!f.baseFile.exists()) return null
        return SnapshotJson.decodeFromString(PortfolioSnapshot.serializer(), String(f.readFully()))
    }
}
