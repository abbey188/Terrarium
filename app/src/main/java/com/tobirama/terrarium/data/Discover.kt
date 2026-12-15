package com.tobirama.terrarium.data

import android.content.Context
import android.util.AtomicFile
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import java.io.File
import java.time.Duration
import java.time.Instant

/** A trending or new pool offered as a seed. Mirrors the proxy's Seed (GET /api/discover). */
@Serializable
data class Seed(
    val mint: String,
    val symbol: String,
    val name: String = symbol,
    val pool: String = "",
    val priceUsd: Double? = null,
    val change24h: Double? = null,
    val liquidityUsd: Double? = null,
    val volume24hUsd: Double? = null,
    val poolCreatedAt: String? = null,
    val kind: String = "trending",
    val gtScore: Int? = null,
    val isHoneypot: Boolean = false,
    /** Prices at -24h, -6h, -1h, -30m, -15m, -5m and now. */
    val spark: List<Double> = emptyList(),
) {
    val isNew: Boolean get() = kind == "new"
}

@Serializable
data class DiscoverResponse(val seeds: List<Seed> = emptyList())

/** The last real Discover response, kept on device so a failed fetch can still show real data. */
@Serializable
data class CachedDiscover(val seeds: List<Seed>, val fetchedAt: String)

/**
 * Discover never uses sample data. A live list wins; if the fetch fails, the last real list
 * fetched on this device is shown (with its time); with neither, an error state with Retry.
 */
object DiscoverFallback {
    sealed interface Outcome {
        data class Live(val seeds: List<Seed>) : Outcome
        data class Cached(val seeds: List<Seed>, val fetchedAt: String) : Outcome
        data object Failed : Outcome
    }

    fun choose(live: Result<List<Seed>>, cached: CachedDiscover?): Outcome = live.fold(
        { Outcome.Live(it) },
        { if (cached != null && cached.seeds.isNotEmpty()) Outcome.Cached(cached.seeds, cached.fetchedAt) else Outcome.Failed },
    )
}

object DiscoverCache {
    private fun file(context: Context) = AtomicFile(File(context.filesDir, "discover_last.json"))

    fun load(context: Context): CachedDiscover? {
        val f = file(context)
        if (!f.baseFile.exists()) return null
        return runCatching { SnapshotJson.decodeFromString(CachedDiscover.serializer(), String(f.readFully())) }.getOrNull()
    }

    fun save(context: Context, value: CachedDiscover) {
        val f = file(context)
        val out = f.startWrite()
        try {
            out.write(SnapshotJson.encodeToString(CachedDiscover.serializer(), value).toByteArray()); f.finishWrite(out)
        } catch (e: Exception) {
            f.failWrite(out); throw e
        }
    }
}

/** Board seeds (NIMBUS, TOADSTL, WOBBLE, FERN) for sample mode and offline. */
object SampleDiscover {
    const val ASSET = "sample_discover.json"
    /** The sample's timestamps are written relative to this instant and shifted to "now" on load. */
    private val BASE: Instant = Instant.parse("2026-12-14T09:00:00Z")

    fun load(context: Context, now: Instant = Instant.now()): List<Seed> {
        val raw = context.assets.open(ASSET).bufferedReader().use { it.readText() }
        val shift = Duration.between(BASE, now)
        return SnapshotJson.decodeFromString(DiscoverResponse.serializer(), raw).seeds.map { s ->
            s.copy(poolCreatedAt = s.poolCreatedAt?.let { runCatching { Instant.parse(it).plus(shift).toString() }.getOrNull() })
        }
    }

    /** Spec sample: NIMBUS planted 3 days ago (+40%), TOADSTL 1 day ago (-6%). */
    fun planted(seeds: List<Seed>, now: Instant = Instant.now()): List<PlantedSeed> = listOfNotNull(
        seeds.firstOrNull { it.symbol == "NIMBUS" }?.let { PlantedSeed.of(it, now.minus(Duration.ofDays(3)), (it.priceUsd ?: 0.0) / 1.40) },
        seeds.firstOrNull { it.symbol == "TOADSTL" }?.let { PlantedSeed.of(it, now.minus(Duration.ofDays(1)), (it.priceUsd ?: 0.0) / 0.94) },
    )
}

/**
 * A seed the user planted. Planting a seed means watching a token: free, nothing is bought, no
 * transaction. Stored per wallet on this device only; grows as a sprout in the garden and shows in
 * Tokens under Seeds with its live price and 24h change.
 */
@Serializable
data class PlantedSeed(
    val mint: String,
    val symbol: String,
    /** ISO-8601. */
    val plantedAt: String,
    val priceAtPlant: Double,
    /** Latest known price (from Discover or the token route); the widget reads this, never fetches. */
    val lastPrice: Double,
    val gtScore: Int? = null,
    /** Latest 24h change, percent (from Discover or the token route); null until known. */
    val change24h: Double? = null,
) {
    /** Percent since planted. */
    val gainPct: Double get() = if (priceAtPlant > 0) (lastPrice / priceAtPlant - 1) * 100 else 0.0

    companion object {
        fun of(s: Seed, at: Instant, priceAtPlant: Double = s.priceUsd ?: 0.0) =
            PlantedSeed(s.mint, s.symbol, at.toString(), priceAtPlant, s.priceUsd ?: priceAtPlant, s.gtScore, s.change24h)
    }
}

/** Watch-list rules: one seed per token, toggle plants or removes, remove by mint. Pure. */
object Seeds {
    fun toggle(planted: List<PlantedSeed>, seed: Seed, now: Instant): List<PlantedSeed> =
        if (planted.any { it.mint == seed.mint }) remove(planted, seed.mint) else planted + PlantedSeed.of(seed, now)

    fun remove(planted: List<PlantedSeed>, mint: String): List<PlantedSeed> = planted.filterNot { it.mint == mint }

    /** Fresh price and 24h change by mint; seeds without news keep their last values. */
    fun withQuotes(planted: List<PlantedSeed>, quotes: Map<String, Pair<Double?, Double?>>): List<PlantedSeed> =
        planted.map { p ->
            val (price, change) = quotes[p.mint] ?: return@map p
            p.copy(lastPrice = price ?: p.lastPrice, change24h = change ?: p.change24h)
        }

    /** Storage key: one watch list per wallet; sample mode has its own. */
    fun key(wallet: String?): String = wallet ?: SeedStore.SAMPLE_KEY
}

/** Planted seeds per wallet (sample mode has its own key), stored as JSON on device. */
object SeedStore {
    const val SAMPLE_KEY = "sample"

    private fun file(context: Context, key: String) =
        AtomicFile(File(context.filesDir, "seeds_${key.filter { it.isLetterOrDigit() }}.json"))

    /** Null when nothing was ever stored for this key (callers may seed the sample defaults). */
    fun load(context: Context, key: String): List<PlantedSeed>? {
        val f = file(context, key)
        if (!f.baseFile.exists()) return null
        return runCatching { SnapshotJson.decodeFromString(ListSerializer(PlantedSeed.serializer()), String(f.readFully())) }.getOrNull()
    }

    fun save(context: Context, key: String, seeds: List<PlantedSeed>) {
        val f = file(context, key)
        val out = f.startWrite()
        try {
            out.write(SnapshotJson.encodeToString(ListSerializer(PlantedSeed.serializer()), seeds).toByteArray())
            f.finishWrite(out)
        } catch (e: Exception) {
            f.failWrite(out); throw e
        }
    }
}
