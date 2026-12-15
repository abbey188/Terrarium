package com.tobirama.terrarium.ui.discover

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tobirama.terrarium.data.PlantedSeed
import com.tobirama.terrarium.data.ProxyClient
import com.tobirama.terrarium.data.SampleDiscover
import com.tobirama.terrarium.data.Seed
import com.tobirama.terrarium.data.SeedStore
import com.tobirama.terrarium.data.Source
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
    val source: Source = Source.SAMPLE,
    val loading: Boolean = false,
    /** A live fetch failed and the list fell back to sample seeds. */
    val offline: Boolean = false,
)

/**
 * Discover: trending and new pools from the proxy (sample seeds in sample mode or when offline),
 * and the user's planted seeds, stored on device per wallet.
 */
class DiscoverViewModel(application: Application) : AndroidViewModel(application) {
    private val proxy = ProxyClient()
    private val _state = MutableStateFlow(DiscoverState())
    val state: StateFlow<DiscoverState> = _state.asStateFlow()
    private var key: String = SeedStore.SAMPLE_KEY
    private var live = false
    private var job: Job? = null
    private var lastLoad = 0L

    /** [wallet] null = sample mode. Live mode reads the proxy; sample mode never needs the network. */
    fun bind(wallet: String?, liveData: Boolean) {
        val newKey = wallet ?: SeedStore.SAMPLE_KEY
        if (newKey == key && liveData == live && _state.value.seeds.isNotEmpty()) return
        key = newKey
        live = liveData
        _state.value = DiscoverState(loading = true)
        load(force = true)
    }

    fun load(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastLoad < 120_000) return
        lastLoad = now
        job?.cancel()
        job = viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val app = getApplication<Application>()
            val sample = withContext(Dispatchers.IO) { SampleDiscover.load(app) }
            val (seeds, source, offline) = if (!live) Triple(sample, Source.SAMPLE, false)
            else runCatching { proxy.discover() }.fold(
                { Triple(it, Source.LIVE, false) },
                { Triple(sample, Source.SAMPLE, true) },
            )
            val stored = withContext(Dispatchers.IO) { SeedStore.load(app, key) }
            val planted = (stored ?: if (key == SeedStore.SAMPLE_KEY) SampleDiscover.planted(sample) else emptyList())
                .map { p -> seeds.firstOrNull { it.mint == p.mint }?.priceUsd?.let { p.copy(lastPrice = it) } ?: p }
            _state.update { DiscoverState(seeds, planted, source, loading = false, offline = offline) }
            persist(planted)
            if (live && !offline) refreshUnlisted(planted, seeds)
        }
    }

    /** Planted seeds no longer in the trending/new lists get their price from the token route. */
    private suspend fun refreshUnlisted(planted: List<PlantedSeed>, seeds: List<Seed>) {
        val missing = planted.filter { p -> seeds.none { it.mint == p.mint } }
        if (missing.isEmpty()) return
        val prices = missing.mapNotNull { p -> runCatching { proxy.token(p.mint) }.getOrNull()?.let { d -> d.priceUsd?.let { p.mint to it } } }.toMap()
        if (prices.isEmpty()) return
        val updated = _state.value.planted.map { p -> prices[p.mint]?.let { p.copy(lastPrice = it) } ?: p }
        _state.update { it.copy(planted = updated) }
        persist(updated)
    }

    /** Plant, or un-plant if already planted (board behaviour). */
    fun togglePlant(seed: Seed) {
        val cur = _state.value.planted
        val next = if (cur.any { it.mint == seed.mint }) cur.filterNot { it.mint == seed.mint }
        else cur + PlantedSeed.of(seed, Instant.now())
        _state.update { it.copy(planted = next) }
        persist(next)
    }

    private fun persist(planted: List<PlantedSeed>) {
        val app = getApplication<Application>()
        val k = key
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { SeedStore.save(app, k, planted) }
            runCatching { TerrariumWidgets.refreshAll(app) } // the widget's New seed panel
        }
    }
}
