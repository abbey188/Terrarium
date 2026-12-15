package com.tobirama.terrarium.wallet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solanamobile.seekerconnect.compose.SeekerConnectButton
import com.tobirama.terrarium.ui.components.ChunkyButton
import com.tobirama.terrarium.ui.theme.Inter
import com.tobirama.terrarium.ui.theme.Terrarium

/** Seeker Connect controls: connect, a free signed message (no transaction), disconnect. */
@Composable
fun WalletSection(
    state: WalletUiState,
    onConnect: () -> Unit,
    /** Optional; Settings leaves it out (the daily check-in signs from the Streak tab). */
    onSignMessage: (() -> Unit)? = null,
    onDisconnect: () -> Unit,
) {
    val t = Terrarium.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (state.address == null) {
            SeekerConnectButton(onClick = onConnect, enabled = !state.isLoading)
        } else {
            Text("Connected: ${state.address.take(4)}…${state.address.takeLast(4)}", color = t.text, fontFamily = Inter, fontSize = 14.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onSignMessage != null) ChunkyButton("Sign message", { if (!state.isLoading) onSignMessage() })
                ChunkyButton("Disconnect", { if (!state.isLoading) onDisconnect() }, fill = t.bg, edge = t.border, textColor = t.text)
            }
        }
        state.message?.let { Text(it, color = t.muted, fontFamily = Inter, fontSize = 12.sp) }
    }
}
