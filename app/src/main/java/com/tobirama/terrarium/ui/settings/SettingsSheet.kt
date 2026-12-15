package com.tobirama.terrarium.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tobirama.terrarium.data.CreatureNames
import com.tobirama.terrarium.ui.components.ChunkyButton
import com.tobirama.terrarium.ui.theme.Inter
import com.tobirama.terrarium.ui.theme.Pixelify
import com.tobirama.terrarium.ui.theme.Terrarium
import com.tobirama.terrarium.wallet.WalletSection
import com.tobirama.terrarium.wallet.WalletUiState

/** Settings: rename the creature, connect or disconnect the wallet, replay onboarding. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    creatureName: String,
    wallet: WalletUiState,
    onRename: (String) -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onDismiss: () -> Unit,
    viewing: String? = null,
    onLookAtWallet: () -> Unit = {},
) {
    val t = Terrarium.colors
    var name by remember(creatureName) { mutableStateOf(creatureName) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = t.card,
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Settings", Modifier.semantics { heading() }, fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, color = t.text)

            Label("Creature name")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(16.dp)).background(t.bg)
                        .border(1.dp, t.border, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicTextField(
                        value = name, onValueChange = { name = it.take(CreatureNames.MAX) }, singleLine = true,
                        textStyle = TextStyle(fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, color = t.text),
                        cursorBrush = SolidColor(t.accent),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                        modifier = Modifier.weight(1f).semantics { contentDescription = "Creature name" },
                    )
                    Text("${name.length}/${CreatureNames.MAX}", fontFamily = Inter, fontSize = 12.sp, color = t.muted)
                }
                val clean = CreatureNames.clean(name)
                ChunkyButton(
                    "Save", { clean?.let(onRename) }, Modifier.padding(top = 4.dp),
                    fill = if (clean != null && clean != creatureName) t.accent else t.border,
                    edge = if (clean != null && clean != creatureName) t.accentDark else t.border,
                    textColor = if (clean != null && clean != creatureName) Color.White else t.muted, height = 48.dp,
                )
            }
            Text("Stored on this device only, per wallet.", fontFamily = Inter, fontSize = 12.sp, color = t.muted)

            Label("Wallet")
            WalletSection(state = wallet, onConnect = onConnect, onDisconnect = onDisconnect)
            Text("Read only: Terrarium never holds your keys.", fontFamily = Inter, fontSize = 12.sp, color = t.muted)

            Label("Look at any wallet")
            Box(
                Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(14.dp)).background(t.bg)
                    .border(1.dp, t.border, RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onLookAtWallet)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    viewing?.let { "Viewing ${com.tobirama.terrarium.data.ViewedWallet.short(it)} · change or stop" } ?: "Paste a public address (read only)",
                    fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = t.text,
                )
            }

            Box(
                Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button, onClick = onReplayOnboarding),
                contentAlignment = Alignment.Center,
            ) { Text("Replay onboarding", fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = t.text2) }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text.uppercase(), Modifier.padding(top = 4.dp), fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = .8.sp, color = Terrarium.colors.muted)
}
