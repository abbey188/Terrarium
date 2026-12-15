package com.tobirama.terrarium.wallet

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import com.funkatronics.encoders.Base58
import com.solanamobile.seekerconnect.DappIdentity
import com.solanamobile.seekerconnect.SeekerConnect
import com.solanamobile.seekerconnect.SeekerConnectConfig
import com.solanamobile.seekerconnect.SeekerConnectException
import com.solanamobile.seekerconnect.android.MwaSeekerLink
import com.solanamobile.seekerconnect.android.SharedPreferencesAuthorizationCache
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WalletUiState(
    val address: String? = null,
    val isLoading: Boolean = false,
    val message: String? = null,
    /** True once the saved authorization (if any) has been restored; gates onboarding. */
    val restored: Boolean = false,
)

/** Trailing slash so both RFC 3986 resolution and simple path appending land on the icon. */
const val IDENTITY_URI = "https://raw.githubusercontent.com/abbey188/Terrarium/main/"
const val ICON_RELATIVE_URI = "docs/assets/Terrarium-icon-512.png"

class WalletViewModel(application: Application) : AndroidViewModel(application) {

    val dialogs = SeekerConnectDialogState()

    // App identity shown by the wallet. Chain id "solana:mainnet" maps to the MWA cluster "mainnet-beta" in seeker-connect 0.2.0.
    // MWA only accepts a *relative* icon (the client library throws on an absolute one), resolved
    // against the identity URI: ".../Terrarium/main/" + "docs/assets/Terrarium-icon-512.png" is
    // https://raw.githubusercontent.com/abbey188/Terrarium/main/docs/assets/Terrarium-icon-512.png,
    // served directly (no redirect, which some wallets' image loaders don't follow).
    private val seekerConnect = SeekerConnect(
        SeekerConnectConfig(
            identity = DappIdentity("Terrarium", IDENTITY_URI, ICON_RELATIVE_URI),
            chain = "solana:mainnet",
        ),
        MwaSeekerLink(application),
        SharedPreferencesAuthorizationCache(application),
        dialogs,
    )

    private val _uiState = MutableStateFlow(WalletUiState())
    val uiState: StateFlow<WalletUiState> = _uiState.asStateFlow()

    init {
        seekerConnect.authorization
            .onEach { authorization -> _uiState.update { it.copy(address = authorization?.accounts?.first()?.address) } }
            .launchIn(viewModelScope)
        viewModelScope.launch {
            runCatching { seekerConnect.restore() }
            _uiState.update { it.copy(restored = true) }
        }
    }

    fun connect(host: ComponentActivity) = host.lifecycleScope.launch {
        perform { seekerConnect.connect(host); null }
    }

    fun signMessage(host: ComponentActivity, message: String) = host.lifecycleScope.launch {
        perform {
            val address = checkNotNull(_uiState.value.address)
            val signature = seekerConnect.signMessages(host, listOf(address), listOf(message.encodeToByteArray())).single()
            "Signature: ${Base58.encodeToString(signature)}"
        }
    }

    /**
     * Daily check-in: a free signed message (signMessages), never a transaction. Calls [onDone]
     * with the base58 signature, or null if the user cancelled or the wallet failed.
     */
    fun signCheckIn(host: ComponentActivity, message: String, onDone: (String?) -> Unit) = host.lifecycleScope.launch {
        val address = _uiState.value.address ?: return@launch onDone(null)
        _uiState.update { it.copy(isLoading = true, message = null) }
        val sig = try {
            Base58.encodeToString(seekerConnect.signMessages(host, listOf(address), listOf(message.encodeToByteArray())).single())
        } catch (e: SeekerConnectException) {
            _uiState.update { it.copy(message = "Failed: ${e.code}") }
            null
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            // Any other wallet failure is a quiet "not signed", never a crash or a stuck screen.
            null
        } finally {
            _uiState.update { it.copy(isLoading = false) }
        }
        onDone(sig)
    }

    fun disconnect() = viewModelScope.launch {
        perform { seekerConnect.disconnect(); null }
    }

    private suspend fun perform(action: suspend () -> String?) {
        _uiState.update { it.copy(isLoading = true, message = null) }
        try {
            val message = action()
            _uiState.update { it.copy(message = message) }
        } catch (e: SeekerConnectException) {
            _uiState.update { it.copy(message = "Failed: ${e.code}") }
        } finally {
            _uiState.update { it.copy(isLoading = false) }
        }
    }
}
