package com.tobirama.terrarium.ui.discover

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tobirama.terrarium.data.PlantedSeed
import com.tobirama.terrarium.data.ProxyClient
import com.tobirama.terrarium.data.CachedDiscover
import com.tobirama.terrarium.data.DiscoverCache
import com.tobirama.terrarium.data.DiscoverFallback
import com.tobirama.terrarium.data.Seeds
import com.tobirama.terrarium.data.Seed
import com.tobirama.terrarium.data.SeedStore
import com.tobirama.terrarium.widget.TerrariumWidgets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant

data class DiscoverState(
    val seeds: List<Seed> = emptyList(),
    val planted: List<PlantedSeed> = emptyList(),
    val loading: Boolean = false,
    /** Set when the live fetch failed and the last real list from this device is shown. */
    val cachedAt: String? = null,
    /** The live fetch failed and no real list was ever fetched: show "Couldn't load Discover. Retry". */
    val failed: Boolean = false,
)

/**
 * Discover: trending and new pools, always real CoinGecko data through the proxy, with or without
 * a wallet; never sample data. The user's planted seeds (a free watch list) are stored on device
 * per wallet.
 */
class DiscoverViewModel(application: Application) : AndroidViewModel(application) {
    private val proxy = ProxyClient()
    private val _state = MutableStateFlow(DiscoverState())
    val state: StateFlow<DiscoverState> = _state.asStateFlow()
    private var key: String? = null
    private var job: Job? = null
    private var lastLoad = 0L

    /** [wallet] null = sample mode or nothing connected: Discover is still live; only the seed list key differs. */
    fun bind(wallet: String?) {
        val newKey = Seeds.key(wallet)
        if (newKey == key) return
        key = newKey
        val app = getApplication<Application>()
        viewModelScope.launch {
            val stored = withContext(Dispatchers.IO) { SeedStore.load(app, newKey) } ?: emptyList()
            _state.update { it.copy(planted = stored) }
            load(force = _state.value.seeds.isEmpty())
            if (_state.value.seeds.isNotEmpty()) refreshQuotes(stored, _state.value.seeds)
        }
    }

    fun load(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastLoad < 120_000) return
        lastLoad = now
        job?.cancel()
        job = viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val app = getApplication<Application>()
            val live = runCatching { proxy.discover() }
            live.getOrNull()?.takeIf { it.isNotEmpty() }?.let { seeds ->
                withContext(Dispatchers.IO) { runCatching { DiscoverCache.save(app, CachedDiscover(seeds, Instant.now().toString())) } }
            }
            val cached = if (live.isFailure) withContext(Dispatchers.IO) { DiscoverCache.load(app) } else null
            when (val o = DiscoverFallback.choose(live, cached)) {
                is DiscoverFallback.Outcome.Live -> _state.update { it.copy(seeds = o.seeds, loading = false, cachedAt = null, failed = false) }
                is DiscoverFallback.Outcome.Cached -> _state.update { it.copy(seeds = o.seeds, loading = false, cachedAt = o.fetchedAt, failed = false) }
                DiscoverFallback.Outcome.Failed -> _state.update { it.copy(loading = false, failed = it.seeds.isEmpty(), cachedAt = it.cachedAt) }
            }
            if (live.isSuccess) refreshQuotes(_state.value.planted, _state.value.seeds)
        }
    }

    /** Live price and 24h change for every planted seed: from the Discover list, else the token route. */
    private suspend fun refreshQuotes(planted: List<PlantedSeed>, seeds: List<Seed>) {
        if (planted.isEmpty()) return
        val quotes = planted.associate { p ->
            val listed = seeds.firstOrNull { it.mint == p.mint }
            p.mint to (if (listed != null) listed.priceUsd to listed.change24h
            else runCatching { proxy.token(p.mint) }.getOrNull()?.let { d ->
                val day = d.charts["1D"].orEmpty()
                val change = if (day.size >= 2 && day.first() > 0) (day.last() / day.first() - 1) * 100 else null
                d.priceUsd to change
            } ?: (null to null))
        }
        val updated = Seeds.withQuotes(_state.value.planted, quotes)
        _state.update { it.copy(planted = updated) }
        persist(updated)
    }

    /** Plant (start watching) or remove. Free: nothing is bought, nothing is signed. */
    fun togglePlant(seed: Seed) = save(Seeds.toggle(_state.value.planted, seed, Instant.now()))

    fun remove(mint: String) = save(Seeds.remove(_state.value.planted, mint))

    private fun save(next: List<PlantedSeed>) {
        _state.update { it.copy(planted = next) }
        persist(next)
    }

    private fun persist(planted: List<PlantedSeed>) {
        val app = getApplication<Application>()
        val k = key ?: return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { SeedStore.save(app, k, planted) }
            runCatching { TerrariumWidgets.refreshAll(app) } // the widget's New seed panel
        }
    }
}
