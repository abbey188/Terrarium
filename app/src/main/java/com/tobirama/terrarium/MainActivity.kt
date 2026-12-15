package com.tobirama.terrarium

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
import com.tobirama.terrarium.ui.theme.Pixelify
import com.tobirama.terrarium.ui.discover.DiscoverScreen
import com.tobirama.terrarium.ui.discover.DiscoverViewModel
import com.tobirama.terrarium.ui.tokens.TokenScreen
import com.tobirama.terrarium.ui.tokens.TokensScreen
import com.tobirama.terrarium.ui.widgets.WidgetsScreen
import com.tobirama.terrarium.widget.RefreshWorker
import com.tobirama.terrarium.ui.theme.Terrarium
import com.tobirama.terrarium.ui.theme.TerrariumTheme
import com.tobirama.terrarium.wallet.WalletSection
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
            val state by home.state.collectAsStateWithLifecycle()
            val walletState by wallet.uiState.collectAsStateWithLifecycle()
            var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
            var demoOpen by rememberSaveable { mutableStateOf(false) }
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
            LaunchedEffect(walletState.address, debugWallet) { home.setWallet(walletState.address ?: debugWallet) }
            LifecycleResumeEffect(Unit) {
                home.refresh()
                onPauseOrDispose { }
            }
            LaunchedEffect(openMint, state.snapshot?.source) { openMint?.takeIf { it != "small" }?.let(home::loadDetail) }

            // Discover follows the wallet: live seeds when one is connected, sample seeds otherwise.
            LaunchedEffect(state.wallet) { discover.bind(state.wallet, liveData = state.wallet != null) }

            LaunchedEffect(state.night) {
                val bars = if (state.night) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }

            TerrariumTheme(night = state.night) {
                Box(Modifier.fillMaxSize()) {
                    when (tab) {
                        Tab.HOME -> HomeScreen(
                            state = state.copy(seeds = discoverState.planted.size),
                            onToggleNight = home::toggleNight,
                            onOpenDemo = { demoOpen = true },
                            onOpenToken = { openMint = it; tab = Tab.TOKENS },
                            onRefresh = { home.refresh(force = true) },
                        )
                        Tab.TOKENS -> {
                            val snap = state.snapshot
                            val mint = openMint
                            if (snap == null) ComingSoon(tab)
                            else if (mint != null && mint != "small") TokenScreen(
                                snap, mint, state.details, state.night, home::toggleNight,
                                onBack = { openMint = null }, onOpen = { openMint = it },
                            )
                            else TokensScreen(
                                snap, state.details, state.night, expandSmall = mint == "small",
                                onToggleNight = home::toggleNight, onOpen = { openMint = it },
                            )
                        }
                        Tab.WIDGETS -> WidgetsScreen(state, discoverState.planted.hashCode(), home::toggleNight, home::setWeather)
                        Tab.DISCOVER -> DiscoverScreen(
                            discoverState, state.night, home::toggleNight,
                            onPlant = discover::togglePlant, onRefresh = { discover.load(force = true) },
                        )
                        else -> ComingSoon(tab)
                    }
                    FloatingNav(tab, { if (it == Tab.TOKENS && tab == Tab.TOKENS) openMint = null; tab = it }, Modifier.align(Alignment.BottomCenter))
                }
                if (demoOpen) {
                    DemoSheet(
                        state = state,
                        actions = DemoActions(
                            setWeather = home::setWeather, setMood = home::setMood, setHealth = home::setHealth,
                            setEnergy = home::setEnergy, playMoment = home::playMoment, toggleNight = home::toggleNight,
                            reset = home::resetOverrides,
                        ),
                        onDismiss = { demoOpen = false },
                    ) {
                        WalletSection(
                            state = walletState,
                            onConnect = { wallet.connect(this@MainActivity) },
                            onSignMessage = { wallet.signMessage(this@MainActivity, "Hello from Terrarium!") },
                            onDisconnect = { wallet.disconnect() },
                        )
                    }
                }
                SeekerConnectDialogs(wallet.dialogs)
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
