package com.tobirama.terrarium

import androidx.compose.ui.unit.dp

import androidx.compose.ui.graphics.graphicsLayer

import androidx.compose.ui.input.nestedscroll.nestedScroll

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogs
import com.tobirama.terrarium.ui.components.FloatingNav
import com.tobirama.terrarium.ui.components.Tab
import com.tobirama.terrarium.ui.home.DemoActions
import com.tobirama.terrarium.ui.home.DemoSheet
import com.tobirama.terrarium.ui.home.HomeScreen
import com.tobirama.terrarium.ui.home.HomeViewModel
import com.tobirama.terrarium.ui.home.HomeState
import com.tobirama.terrarium.ui.home.MovedScreen
import com.tobirama.terrarium.ui.theme.Pixelify
import com.tobirama.terrarium.ui.discover.DiscoverScreen
import com.tobirama.terrarium.ui.discover.DiscoverViewModel
import com.tobirama.terrarium.ui.tokens.TokenScreen
import com.tobirama.terrarium.ui.tokens.TokensScreen
import com.tobirama.terrarium.ui.tokens.TokensLoading
import com.tobirama.terrarium.ui.widgets.WidgetsScreen
import com.tobirama.terrarium.widget.RefreshWorker
import com.tobirama.terrarium.ui.theme.Terrarium
import com.tobirama.terrarium.ui.theme.TerrariumTheme
import com.tobirama.terrarium.data.CreatureNames
import com.tobirama.terrarium.ui.creature.lookOf
import com.tobirama.terrarium.ui.onboarding.OnboardingScreen
import com.tobirama.terrarium.ui.onboarding.OnboardingStep
import com.tobirama.terrarium.ui.settings.SettingsScreen
import com.tobirama.terrarium.ui.settings.LookSheet
import com.tobirama.terrarium.data.ViewedWallet
import com.tobirama.terrarium.ui.streak.StreakScreen
import com.tobirama.terrarium.ui.streak.StreakViewModel
import com.tobirama.terrarium.wallet.WalletViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        RefreshWorker.schedule(applicationContext)

        setContent {
            val home: HomeViewModel = viewModel()
            val wallet: WalletViewModel = viewModel()
            val discover: DiscoverViewModel = viewModel()
            val discoverState by discover.state.collectAsStateWithLifecycle()
            val streak: StreakViewModel = viewModel()
            val streakState by streak.state.collectAsStateWithLifecycle()
            val state by home.state.collectAsStateWithLifecycle()
            val walletState by wallet.uiState.collectAsStateWithLifecycle()
            var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
            var demoOpen by rememberSaveable { mutableStateOf(false) }
            /** Settings > Widgets page open. */
            var widgetsOpen by rememberSaveable { mutableStateOf(false) }
            BackHandler(enabled = widgetsOpen && tab == Tab.SETTINGS) { widgetsOpen = false }
            var movedOpen by rememberSaveable { mutableStateOf(false) }
            BackHandler(enabled = movedOpen && tab == Tab.HOME) { movedOpen = false }
            val names = remember { CreatureNames(applicationContext) }
            /** Onboarding step on screen, or null for the app. [closeable] = opened from Home (chip), not first run. */
            var onboarding by rememberSaveable { mutableStateOf<OnboardingStep?>(null) }
            var onboardingCloseable by rememberSaveable { mutableStateOf(false) }
            /** Token open on the Tokens tab; "small" opens the list with smaller tokens expanded. */
            var openMint by rememberSaveable { mutableStateOf<String?>(null) }
            BackHandler(enabled = tab == Tab.TOKENS && openMint != null && openMint != "small") { openMint = null }
            BackHandler(enabled = tab != Tab.HOME && (tab != Tab.TOKENS || openMint == null || openMint == "small")) {
                tab = Tab.HOME; openMint = null
            }

            // Connected wallet drives live data; disconnecting returns to sample mode.
            // Debug builds only: `adb shell am start -n com.tobirama.terrarium/.MainActivity --es wallet <address>`
            // reads any public address through the proxy (QA without a funded wallet). Ignored in release.
            val debugWallet = remember { if (BuildConfig.DEBUG) intent?.getStringExtra("wallet") else null }
            // An explicit debug extra wins over a connected wallet (QA with real holdings).
            // Look at any wallet (read only): a pasted public address, remembered on device.
            val viewedStore = remember { ViewedWallet(applicationContext) }
            var viewing by remember { mutableStateOf(viewedStore.get()) }
            var lookOpen by rememberSaveable { mutableStateOf(false) }
            /** Empty wallet > Try sample data: sample for this session while staying connected. */
            var trySample by rememberSaveable { mutableStateOf(false) }
            /** Debug extra, then a viewed address, then the connected wallet. */
            val activeWallet = debugWallet ?: viewing ?: walletState.address
            LaunchedEffect(activeWallet, walletState.restored) {
                // Wait for the saved wallet to restore (unless an address is already explicit).
                if (!walletState.restored && debugWallet == null && viewing == null) return@LaunchedEffect
                trySample = false
                home.setWallet(activeWallet)
                home.setViewOnly(debugWallet == null && viewing != null)
            }

            // First run and new wallets: once the saved wallet (if any) is restored, decide whether
            // to show onboarding. A wallet with a stored name skips it; a new wallet hatches anew.
            LaunchedEffect(walletState.restored, walletState.address, viewing) {
                if (!walletState.restored) return@LaunchedEffect
                val address = viewing ?: walletState.address ?: debugWallet
                val named = names.get(address) != null
                when {
                    named && onboarding == OnboardingStep.CONNECT && onboardingCloseable -> onboarding = null
                    // Onboarding finished once: it never shows again by itself. A wallet picked from
                    // the Connect screen (after a disconnect) goes straight to Home.
                    names.onboardedOnce && onboarding == OnboardingStep.CONNECT && (viewing ?: walletState.address) != null -> onboarding = null
                    named || names.onboardedOnce -> Unit
                    (viewing ?: walletState.address) != null && onboarding == null -> { onboarding = OnboardingStep.HATCH; onboardingCloseable = false }
                    address == null && onboarding == null -> { onboarding = OnboardingStep.WELCOME; onboardingCloseable = false }
                }
            }
            LifecycleResumeEffect(Unit) {
                home.refresh()
                onPauseOrDispose { }
            }
            LaunchedEffect(openMint, state.snapshot?.source) { openMint?.takeIf { it != "small" }?.let(home::loadDetail) }

            // Discover follows the wallet: live seeds when one is connected, sample seeds otherwise.
            LaunchedEffect(state.wallet) { discover.bind(state.wallet) }
            // Streak days are per wallet on device; Home's chip and the widget show the same number.
            LaunchedEffect(state.wallet) { streak.bind(state.wallet) }
            LaunchedEffect(streakState.loaded, streakState.wallet, streakState.summary.current, state.wallet) {
                home.setStreakDays(
                    com.tobirama.terrarium.domain.StreakDisplay.value(state.wallet, streakState.wallet, streakState.loaded, streakState.summary.current),
                )
            }

            LaunchedEffect(state.night) {
                val bars = if (state.night) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }

            // Floating nav: hides on scroll down, returns on scroll up or at the top. A short slide,
            // none under reduce motion; never hidden while TalkBack is on.
            var navShown by remember { mutableStateOf(true) }
            val reduceMotion = com.tobirama.terrarium.ui.garden.rememberReduceMotion()
            val talkBack = remember {
                (getSystemService(ACCESSIBILITY_SERVICE) as android.view.accessibility.AccessibilityManager).isTouchExplorationEnabled
            }
            val navHide = androidx.compose.animation.core.animateFloatAsState(
                if (navShown || talkBack) 0f else 1f,
                if (reduceMotion) androidx.compose.animation.core.snap() else androidx.compose.animation.core.tween(180),
                label = "nav",
            )
            val navScroll = remember {
                object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
                    override fun onPostScroll(
                        consumed: androidx.compose.ui.geometry.Offset, available: androidx.compose.ui.geometry.Offset,
                        source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
                    ): androidx.compose.ui.geometry.Offset {
                        navShown = com.tobirama.terrarium.ui.components.NavVisibility.next(navShown, consumed.y, available.y)
                        return androidx.compose.ui.geometry.Offset.Zero
                    }
                }
            }
            // Any screen change starts with the nav showing (a new screen opens at its top).
            LaunchedEffect(tab, movedOpen, openMint, widgetsOpen) { navShown = true }

            TerrariumTheme(night = state.night) {
                val step = onboarding
                if (!walletState.restored && state.snapshot == null) {
                    // Brief: wait for the saved wallet before choosing onboarding or Home (no flash).
                    Box(Modifier.fillMaxSize().background(com.tobirama.terrarium.ui.components.SPLASH_BG))
                } else if (step != null) {
                    BackHandler(enabled = onboardingCloseable) { onboarding = null }
                    OnboardingScreen(
                        start = step,
                        look = lookOf(state.creature, state.palette),
                        night = state.night,
                        connecting = walletState.isLoading,
                        connectError = walletState.message?.takeIf { it.startsWith("Failed") }?.let { "Connect did not finish. Try again or use sample data." },
                        connectedAddress = viewing ?: walletState.address,
                        onLookAtWallet = { lookOpen = true },
                        canSign = walletState.address != null && viewing == null && debugWallet == null,
                        onSign = { done ->
                            val msg = streak.message()
                            if (msg == null) done(false)
                            else {
                                streak.signing(true)
                                wallet.signCheckIn(this@MainActivity, msg) { sig -> streak.signed(sig); done(sig != null) }
                            }
                        },
                        onToggleNight = home::toggleNight,
                        onConnect = { wallet.connect(this@MainActivity) },
                        onSample = { home.setWallet(null) },
                        onName = home::setName,
                        onFinish = { onboarding = null; tab = Tab.HOME },
                        closeable = onboardingCloseable,
                        returning = names.onboardedOnce,
                        onClose = { onboarding = null },
                    )
                } else Box(Modifier.fillMaxSize().nestedScroll(navScroll)) {
                    when (tab) {
                        Tab.HOME -> if (movedOpen && state.snapshot != null) MovedScreen(
                            snap = state.snapshot!!, details = state.details, look = lookOf(state.creature, state.palette), night = state.night,
                            onToggleNight = home::toggleNight, onBack = { movedOpen = false },
                            onNeedDetails = { mints -> mints.forEach(home::loadDetail) },
                        ) else HomeScreen(
                            state = state.copy(seeds = discoverState.planted.size, seedSymbols = discoverState.planted.map { it.symbol }),
                            onToggleNight = home::toggleNight,
                            onOpenDemo = { demoOpen = true },
                            onOpenToken = { openMint = it; tab = Tab.TOKENS },
                            onRefresh = { home.refresh(force = true) },
                            onConnect = { onboarding = OnboardingStep.CONNECT; onboardingCloseable = true },
                            onOpenMoved = { movedOpen = true },
                            viewing = viewing,
                            onViewingChip = { lookOpen = true },
                            onSearch = { lookOpen = true },
                            onSeeExample = {
                                // A demo shortcut: no hatch for the example, it gets a default name.
                                if (names.get(com.tobirama.terrarium.data.ExampleWallet.ADDRESS) == null) {
                                    names.set(com.tobirama.terrarium.data.ExampleWallet.ADDRESS, HomeState.DEFAULT_NAME)
                                }
                                viewedStore.set(com.tobirama.terrarium.data.ExampleWallet.ADDRESS)
                                viewing = com.tobirama.terrarium.data.ExampleWallet.ADDRESS
                            },
                            // Sample by choice for this session; the wallet stays connected.
                            onTrySample = { trySample = true; home.setWallet(null) },
                            onBackToWallet = if (trySample) ({ trySample = false; home.setWallet(activeWallet) }) else null,
                        )
                        Tab.TOKENS -> {
                            val snap = state.snapshot
                            val mint = openMint
                            if (snap == null) TokensLoading(state.night, home::toggleNight)
                            else if (mint != null && mint != "small") TokenScreen(
                                snap, mint, state.details, state.night, home::toggleNight,
                                onBack = { openMint = null }, onOpen = { openMint = it },
                                detailLoading = mint in state.detailLoading, detailFailed = mint in state.detailFailed,
                                onRetryDetail = { home.loadDetail(mint) },
                            )
                            else TokensScreen(
                                snap, state.details, state.night, expandSmall = mint == "small",
                                onToggleNight = home::toggleNight, onOpen = { openMint = it },
                                issue = state.issue, onRetry = { home.refresh(force = true) },
                                onSearch = { lookOpen = true },
                                seeds = discoverState.planted, onRemoveSeed = discover::remove,
                            )
                        }
                        Tab.SETTINGS -> if (widgetsOpen) WidgetsScreen(
                            state, discoverState.planted.hashCode(), home::toggleNight, home::setWeather,
                            onBack = { widgetsOpen = false },
                        ) else SettingsScreen(
                            creatureName = state.creatureName,
                            wallet = walletState,
                            themeMode = state.themeMode,
                            onTheme = home::setThemeMode,
                            onOpenWidgets = { widgetsOpen = true },
                            onRename = home::setName,
                            onConnect = { wallet.connect(this@MainActivity) },
                            // Disconnect returns to the Connect screen: Connect, Look at any wallet, Try sample data.
                            onDisconnect = {
                                wallet.disconnect(); viewedStore.clear(); viewing = null
                                onboarding = OnboardingStep.CONNECT; onboardingCloseable = false
                            },
                        )
                        Tab.DISCOVER -> DiscoverScreen(
                            discoverState, state.night, home::toggleNight,
                            onPlant = discover::togglePlant, onRefresh = { discover.load(force = true) },
                        )
                        Tab.STREAK -> StreakScreen(
                            streakState, state.night, home::toggleNight,
                            viewing = viewing,
                            onCheckIn = {
                                streak.message()?.let { msg ->
                                    streak.signing(true)
                                    wallet.signCheckIn(this@MainActivity, msg) { sig -> streak.signed(sig) }
                                }
                            },
                            onConnect = { onboarding = OnboardingStep.CONNECT; onboardingCloseable = true },
                            onShare = { text ->
                                startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
                            },
                        )
                        else -> ComingSoon(tab)
                    }
                    FloatingNav(tab, {
                        if (it == Tab.TOKENS && tab == Tab.TOKENS) openMint = null
                        if (it == Tab.HOME) movedOpen = false
                        if (it == Tab.SETTINGS && tab == Tab.SETTINGS) widgetsOpen = false
                        tab = it
                    }, Modifier.align(Alignment.BottomCenter).graphicsLayer { translationY = navHide.value * (size.height + 48.dp.toPx()) })
                }
                if (demoOpen) {
                    DemoSheet(
                        state = state,
                        actions = DemoActions(
                            setWeather = home::setWeather, setMood = home::setMood, setHealth = home::setHealth,
                            setEnergy = home::setEnergy, playMoment = home::playMoment, toggleNight = home::toggleNight,
                            reset = home::resetOverrides,
                            replayOnboarding = { demoOpen = false; onboarding = OnboardingStep.WELCOME; onboardingCloseable = false },
                        ),
                        onDismiss = { demoOpen = false },
                    )
                }
                if (lookOpen) {
                    LookSheet(
                        viewing = viewing,
                        onView = { a -> viewedStore.set(a); viewing = a; lookOpen = false; tab = Tab.HOME; movedOpen = false; openMint = null },
                        onStop = { viewedStore.clear(); viewing = null; lookOpen = false },
                        onDismiss = { lookOpen = false },
                    )
                }
                SeekerConnectDialogs(wallet.dialogs)
            }
            // Launch: a short dark splash (creature and wordmark) that fades into onboarding or Home.
            var splashMin by remember { mutableStateOf(true) }
            LaunchedEffect(Unit) { kotlinx.coroutines.delay(700); splashMin = false }
            val splashOn = splashMin || (!walletState.restored && state.snapshot == null)
            val splashAlpha = androidx.compose.animation.core.animateFloatAsState(
                if (splashOn) 1f else 0f,
                if (reduceMotion) androidx.compose.animation.core.snap() else androidx.compose.animation.core.tween(250),
                label = "splash",
            )
            if (splashAlpha.value > 0f) {
                com.tobirama.terrarium.ui.components.LaunchSplash(
                    com.tobirama.terrarium.ui.creature.lookOf(state.creature, state.palette),
                    Modifier.graphicsLayer { alpha = splashAlpha.value },
                )
            }
        }
    }
}

/** Placeholder for tabs that are not built yet. */
@Composable
private fun ComingSoon(tab: Tab) {
    val t = Terrarium.colors
    Box(Modifier.fillMaxSize().background(t.bg), contentAlignment = Alignment.Center) {
        Text("${tab.label} is growing", fontFamily = Pixelify, fontSize = 22.sp, color = t.muted)
    }
}
