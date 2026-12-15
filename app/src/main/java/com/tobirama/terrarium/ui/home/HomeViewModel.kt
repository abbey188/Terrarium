package com.tobirama.terrarium.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tobirama.terrarium.data.PortfolioSnapshot
import com.tobirama.terrarium.data.SampleData
import com.tobirama.terrarium.data.SampleTokens
import com.tobirama.terrarium.data.TokenDetail
import com.tobirama.terrarium.data.SnapshotCache
import com.tobirama.terrarium.data.WidgetFeed
import com.tobirama.terrarium.domain.CreatureRules
import com.tobirama.terrarium.domain.CreatureState
import com.tobirama.terrarium.domain.Energy
import com.tobirama.terrarium.domain.Health
import com.tobirama.terrarium.domain.Moment
import com.tobirama.terrarium.domain.Mood
import com.tobirama.terrarium.domain.Weather
import com.tobirama.terrarium.domain.creatureOf
import com.tobirama.terrarium.ui.theme.isNightNow
import com.tobirama.terrarium.widget.TerrariumWidgets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant

/** Demo controls: each layer can be forced so the video never depends on live data. */
data class DemoOverrides(
    val weather: Weather? = null,
    val mood: Mood? = null,
    val health: Health? = null,
    val energy: Energy? = null,
    val moment: Moment? = null,
) {
    val any: Boolean get() = weather != null || mood != null || health != null || energy != null
}

data class HomeState(
    val snapshot: PortfolioSnapshot? = null,
    val weather: Weather = Weather.PARTLY_CLOUDY,
    val creature: CreatureState = CreatureState(Mood.CONTENT, Health.HEALTHY, Energy.CALM),
    val night: Boolean = isNightNow(),
    val overrides: DemoOverrides = DemoOverrides(),
    val creatureName: String = DEFAULT_NAME,
    val streakDays: Int = 5,
    val seeds: Int = 2,
    /** Token screen details by mint (sample file now; the proxy's /token/{mint} later). */
    val details: Map<String, TokenDetail> = emptyMap(),
) {
    companion object { const val DEFAULT_NAME = "Mochi" }
}

/** What the widgets render for this Home state: Demo layers included, moments excluded. */
fun HomeState.toWidgetFeed(): WidgetFeed? {
    val snap = snapshot ?: return null
    return WidgetFeed(
        snapshot = snap,
        mood = overrides.mood?.name, health = overrides.health?.name, energy = overrides.energy?.name,
        night = night.takeIf { it != isNightNow() },
        creatureName = creatureName, streakDays = streakDays,
    )
}

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private var base: PortfolioSnapshot? = null
    private var momentJob: Job? = null
    private var widgetJob: Job? = null

    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            base = runCatching { SampleData.load(getApplication()) }.getOrNull()
            val details = runCatching { SampleTokens.load(getApplication()) }.getOrDefault(emptyMap())
            _state.update { it.copy(details = details) }
            recompute()
        }
    }

    fun toggleNight() {
        _state.update { it.copy(night = !it.night) }
        recompute()
    }

    fun setWeather(w: Weather?) = override { it.copy(weather = w) }
    fun setMood(m: Mood?) = override { it.copy(mood = m) }
    fun setHealth(h: Health?) = override { it.copy(health = h) }
    fun setEnergy(e: Energy?) = override { it.copy(energy = e) }
    fun resetOverrides() = override { DemoOverrides() }

    /** Plays a one-shot moment for about 3 seconds, then back to the resting state. */
    fun playMoment(m: Moment) {
        momentJob?.cancel()
        override { it.copy(moment = m) }
        momentJob = viewModelScope.launch {
            delay(CreatureRules.MOMENT_LENGTH.toMillis())
            override { it.copy(moment = null) }
        }
    }

    private fun override(f: (DemoOverrides) -> DemoOverrides) {
        _state.update { it.copy(overrides = f(it.overrides)) }
        recompute()
    }

    private fun recompute() {
        val b = base ?: return
        val s = _state.value
        val o = s.overrides
        val snap = if (o.weather != null) SampleData.forWeather(b, o.weather) else b
        val weather = Weather.of(snap)
        val auto = creatureOf(snap, Instant.now())
        // Sleepy follows the dome's night (demo toggle included), not only the wall clock.
        val autoEnergy = CreatureRules.energy(snap.volatility14d, s.night)
        val creature = CreatureState(
            mood = o.mood ?: auto.mood,
            health = o.health ?: auto.health,
            energy = o.energy ?: autoEnergy,
            moment = o.moment ?: auto.moment,
        )
        _state.update { it.copy(snapshot = snap, weather = weather, creature = creature) }
        pushToWidgets()
    }

    /** The widget renders what Home shows (Demo layers included, moments excluded). Debounced. */
    private fun pushToWidgets() {
        val feed = _state.value.toWidgetFeed() ?: return
        widgetJob?.cancel()
        widgetJob = viewModelScope.launch(Dispatchers.IO) {
            delay(400)
            runCatching {
                SnapshotCache.save(getApplication(), feed)
                TerrariumWidgets.refreshAll(getApplication())
            }
        }
    }
}
