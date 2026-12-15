package com.tobirama.terrarium.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tobirama.terrarium.data.PortfolioSnapshot
import com.tobirama.terrarium.data.CreatureNames
import com.tobirama.terrarium.data.PortfolioRepository
import com.tobirama.terrarium.data.SampleData
import com.tobirama.terrarium.data.Source
import com.tobirama.terrarium.data.StartupPolicy
import com.tobirama.terrarium.data.PerfPeriod
import com.tobirama.terrarium.data.Performance
import com.tobirama.terrarium.ui.components.DataIssue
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
import com.tobirama.terrarium.ui.theme.ThemeMode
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
    /** Settings > Theme; [night] follows it (Demo controls can still flip [night] for a take). */
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val overrides: DemoOverrides = DemoOverrides(),
    val creatureName: String = DEFAULT_NAME,
    /** Null until the streak for the wallet on screen has loaded (shown as a dash). */
    val streakDays: Int? = null,
    val seeds: Int = 2,
    /** Token screen details by mint: the sample file in sample mode, the proxy's /token/{mint} when live. */
    val details: Map<String, TokenDetail> = emptyMap(),
    /** Connected wallet; null = sample mode. */
    val wallet: String? = null,
    val loading: Boolean = false,
    /** True when a live fetch failed and we fell back (to cached or sample). */
    val offline: Boolean = false,
    /** Token details being fetched, and ones whose fetch failed (Token screen shows retry). */
    val detailLoading: Set<String> = emptySet(),
    val detailFailed: Set<String> = emptySet(),
    /** Read-only "look at any wallet" mode: nothing is signed. */
    val viewOnly: Boolean = false,
    /** Planted seeds (watched tokens), drawn as sprouts in the garden. Set by the host from Discover. */
    val seedSymbols: List<String> = emptyList(),
    /** A friendly line for the banner (e.g. the proxy's wallet limit), else the default text. */
    val notice: String? = null,
    /** Cold start without a cache: the labelled sample stands in while the live fetch continues. */
    val interimSample: Boolean = false,
    /** A real wallet's first load failed and nothing is cached: Home shows "Couldn't load" with Retry (never sample data). */
    val loadFailed: Boolean = false,
    /** Counts failed refreshes for a real wallet; Home shows a short "Couldn't refresh" each time it rises. */
    val refreshFailures: Int = 0,
    /** Performance card series by period (value at today's holdings); empty = hide the card. */
    val performance: Map<PerfPeriod, List<Double>> = emptyMap(),
) {
    /** The creature's body colours, from the address on screen (connected, viewed or "sample"). */
    val palette: com.tobirama.terrarium.ui.creature.CreaturePalette
        get() = com.tobirama.terrarium.ui.creature.CreaturePalette.of(wallet ?: snapshot?.wallet)
    /** Banner state for data screens. */
    val issue: DataIssue
        get() = when {
            !offline -> DataIssue.NONE
            snapshot?.source == Source.CACHED -> DataIssue.CACHED
            else -> DataIssue.FALLBACK_SAMPLE
        }

    /** A real (live or cached) wallet with nothing in it. */
    val emptyWallet: Boolean get() = snapshot?.let { it.source != Source.SAMPLE && it.isEmpty } == true

    companion object { const val DEFAULT_NAME = "Mochi" }
}

/** What the widgets render for this Home state: Demo layers included, moments excluded. */
fun HomeState.toWidgetFeed(): WidgetFeed? {
    // The stand-in sample never reaches the home screen as if it were this wallet.
    if (interimSample) return null
    val snap = snapshot ?: return null
    // Wait for the streak of this wallet, so the widget never shows a default or stale streak.
    val streak = streakDays ?: return null
    return WidgetFeed(
        snapshot = snap,
        wallet = wallet,
        mood = overrides.mood?.name, health = overrides.health?.name, energy = overrides.energy?.name,
        night = night.takeIf { it != isNightNow() },
        creatureName = creatureName, streakDays = streak,
    )
}

private const val LAST_WALLET = "last_wallet"

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private var base: PortfolioSnapshot? = null
    private var momentJob: Job? = null
    private var widgetJob: Job? = null

    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state.asStateFlow()

    private val repo = PortfolioRepository(application)
    private val names = CreatureNames(application)
    private var refreshJob: Job? = null
    private var fallbackJob: Job? = null
    private var lastRefresh = 0L
    private val sampleDetails by lazy { runCatching { SampleTokens.load(getApplication()) }.getOrDefault(emptyMap()) }

    /** False until the activity says which wallet to show; until then Home shows the skeleton,
     *  so a cold start never flashes the sample garden before the saved wallet restores. */
    private var walletKnown = false

    private val prefs = application.getSharedPreferences("terrarium_settings", android.content.Context.MODE_PRIVATE)

    init {
        val mode = runCatching { ThemeMode.valueOf(prefs.getString("theme", null) ?: "") }.getOrDefault(ThemeMode.SYSTEM)
        _state.update { it.copy(creatureName = names.get(null) ?: HomeState.DEFAULT_NAME, themeMode = mode, night = mode.night()) }
        // Cold start: the last wallet's cached garden shows at once, before the wallet restores.
        prefs.getString(LAST_WALLET, null)?.let { last ->
            repo.cached(last)?.let { snap ->
                base = snap
                _state.update { it.copy(wallet = last, creatureName = names.get(last) ?: HomeState.DEFAULT_NAME) }
                recompute()
            }
        }
    }

    /** Settings > Theme: stored on device. */
    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString("theme", mode.name).apply()
        _state.update { it.copy(themeMode = mode, night = mode.night()) }
        recompute()
    }

    /** Wallet connected (address) or disconnected (null). A new wallet fetches right away. */
    fun setWallet(address: String?) {
        if (walletKnown && address == _state.value.wallet && base != null) return
        val preloaded = !walletKnown && address != null && address == _state.value.wallet && base != null
        walletKnown = true
        prefs.edit().putString(LAST_WALLET, address).apply()
        if (!preloaded) {
            // A different wallet: its cached garden at once if there is one, else the skeleton.
            val cached = address?.let(repo::cached)
            base = cached
            _state.update {
                it.copy(
                    wallet = address, creatureName = names.get(address) ?: HomeState.DEFAULT_NAME, snapshot = null,
                    offline = false, details = emptyMap(), detailFailed = emptySet(), detailLoading = emptySet(),
                    interimSample = false, notice = null,
                )
            }
            if (cached != null) recompute()
        }
        refresh(force = true)
    }

    /** Fetch from the proxy (live), falling back to cached then sample. Throttled to once a minute unless forced. */
    fun refresh(force: Boolean = false) {
        if (!walletKnown) return
        val now = System.currentTimeMillis()
        if (!force && now - lastRefresh < 60_000 && base != null) return
        lastRefresh = now
        refreshJob?.cancel()
        fallbackJob?.cancel()
        val wallet = _state.value.wallet
        // Nothing on screen yet for a real wallet: the skeleton stays until the fetch resolves.
        // Sample data is never put in for a real wallet; it is only shown when the user picks it.
        refreshJob = viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            var outcome = runCatching { repo.load(wallet) }.getOrNull()
            // A cold proxy can miss the deadline once; it is warm for the retry.
            var retries = StartupPolicy.TIMEOUT_RETRIES
            while (retries-- > 0 && outcome != null && outcome !is PortfolioRepository.Outcome.Live && outcome.timedOut()) {
                if (outcome !is PortfolioRepository.Outcome.Live) showFallback(outcome, wallet)
                outcome = runCatching { repo.load(wallet) }.getOrNull()
            }
            fallbackJob?.cancel()
            if (outcome != null) {
                showFallback(outcome, wallet)
                if (wallet != null && outcome !is PortfolioRepository.Outcome.Live && base != null) {
                    _state.update { it.copy(refreshFailures = it.refreshFailures + 1) }
                }
            }
            _state.update { it.copy(loading = false) }
            recompute()
        }
    }

    private fun PortfolioRepository.Outcome.timedOut(): Boolean = when (this) {
        is PortfolioRepository.Outcome.Cached -> error is java.net.SocketTimeoutException
        is PortfolioRepository.Outcome.Sample -> error is java.net.SocketTimeoutException
        else -> false
    }

    private var historyJob: Job? = null
    private var historyKey: String? = null

    /**
     * Performance series for the snapshot on screen. Live: /api/history at today's holdings (kept
     * while the holdings match). Sample: the bundled token charts. Cached or offline: none, so the
     * card hides rather than showing anything made up.
     */
    private fun loadPerformance(snap: com.tobirama.terrarium.data.PortfolioSnapshot) {
        // Token logo art for real data (sample tokens keep their marks); off the main thread, cached by mint.
        if (snap.source != Source.SAMPLE) {
            viewModelScope.launch { runCatching { com.tobirama.terrarium.data.LogoArt.prefetch(getApplication(), snap.tokens.map { it.mint to it.logoUri }) } }
        }
        historyJob?.cancel()
        when (snap.source) {
            Source.SAMPLE -> {
                historyKey = null
                val m = PerfPeriod.entries.mapNotNull { p -> Performance.fromCharts(snap, sampleDetails, p)?.let { p to it } }.toMap()
                _state.update { it.copy(performance = m) }
            }
            Source.CACHED -> { historyKey = null; _state.update { it.copy(performance = emptyMap()) } }
            Source.LIVE -> {
                val key = Performance.holdingsQuery(snap)
                if (key == null) { historyKey = null; _state.update { it.copy(performance = emptyMap()) }; return }
                if (key == historyKey && _state.value.performance.isNotEmpty()) return
                historyJob = viewModelScope.launch {
                    // A cold proxy can miss the deadline once; history is a background extra, so retry once.
                    val h = repo.history(key) ?: run { delay(3_000); repo.history(key) }
                    val m = PerfPeriod.entries.mapNotNull { p -> h?.periods?.get(p.key)?.points?.takeIf { it.size >= 2 }?.let { p to it } }.toMap()
                    historyKey = key.takeIf { m.isNotEmpty() }
                    _state.update { it.copy(performance = m) }
                }
            }
        }
    }

    /** Applies a load outcome (live, cached or sample) to the screen. */
    private fun showFallback(outcome: PortfolioRepository.Outcome, wallet: String?) {
        // A real wallet with no live or cached data: show the error state, never sample data.
        if (outcome is PortfolioRepository.Outcome.Sample && wallet != null) {
            _state.update {
                it.copy(
                    loadFailed = base == null, interimSample = false,
                    notice = (outcome.error as? com.tobirama.terrarium.data.ProxyClient.ProxyException)?.friendly,
                )
            }
            return
        }
        _state.update { it.copy(loadFailed = false) }
            run {
                base = outcome.snapshot
                val sample = outcome is PortfolioRepository.Outcome.Sample && wallet == null
                _state.update {
                    it.copy(
                        details = if (outcome.snapshot.source == Source.SAMPLE) sampleDetails else it.details.filterKeys { k -> outcome.snapshot.tokens.any { t -> t.mint == k } },
                        offline = !sample && outcome !is PortfolioRepository.Outcome.Live,
                        interimSample = false,
                        performance = if (outcome.snapshot.source == Source.LIVE && historyKey == Performance.holdingsQuery(outcome.snapshot)) it.performance else emptyMap(),
                        notice = when (outcome) {
                            is PortfolioRepository.Outcome.Cached -> (outcome.error as? com.tobirama.terrarium.data.ProxyClient.ProxyException)?.friendly
                            is PortfolioRepository.Outcome.Sample -> (outcome.error as? com.tobirama.terrarium.data.ProxyClient.ProxyException)?.friendly
                            else -> null
                        },
                    )
                }
            }
        loadPerformance(outcome.snapshot)
        recompute()
    }

    fun setViewOnly(on: Boolean) = _state.update { it.copy(viewOnly = on) }

    /** Streak length from the Streak tab (device data), shown on Home and in the widget. */
    fun setStreakDays(days: Int?) {
        if (days == _state.value.streakDays) return
        _state.update { it.copy(streakDays = days) }
        pushToWidgets()
    }

    /** Names the creature for the current wallet (on device only) and updates the widgets. */
    fun setName(name: String) {
        val clean = CreatureNames.clean(name) ?: return
        names.set(_state.value.wallet, clean)
        _state.update { it.copy(creatureName = clean) }
        pushToWidgets()
    }

    /** Token detail for the Token screen; sample mode already has every token's detail. */
    fun loadDetail(mint: String) {
        val s = _state.value
        if (s.snapshot?.source == Source.SAMPLE || s.details.containsKey(mint) || mint in s.detailLoading) return
        _state.update { it.copy(detailLoading = it.detailLoading + mint, detailFailed = it.detailFailed - mint) }
        viewModelScope.launch {
            val d = repo.token(mint)
            _state.update {
                if (d != null) it.copy(details = it.details + (mint to d), detailLoading = it.detailLoading - mint)
                else it.copy(detailLoading = it.detailLoading - mint, detailFailed = it.detailFailed + mint)
            }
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
        // A data-driven moment (e.g. Fed after a deposit) lasts about 3 seconds, then rests.
        if (auto.moment != null && o.moment == null) {
            momentJob?.cancel()
            momentJob = viewModelScope.launch { delay(CreatureRules.MOMENT_LENGTH.toMillis() + 100); recompute() }
        }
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
