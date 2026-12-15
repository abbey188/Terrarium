package com.tobirama.terrarium.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tobirama.terrarium.BuildConfig
import com.tobirama.terrarium.data.CreatureNames
import com.tobirama.terrarium.ui.components.ChunkyButton
import com.tobirama.terrarium.ui.components.Icons
import com.tobirama.terrarium.ui.theme.Inter
import com.tobirama.terrarium.ui.theme.Pixelify
import com.tobirama.terrarium.ui.theme.Terrarium
import com.tobirama.terrarium.ui.theme.ThemeMode
import com.tobirama.terrarium.wallet.WalletSection
import com.tobirama.terrarium.wallet.WalletUiState

/**
 * Settings tab: Widgets (previews and Add buttons), Theme, Rename creature, Wallet, Look at any
 * wallet, About, and the CoinGecko attribution.
 */
@Composable
fun SettingsScreen(
    creatureName: String,
    wallet: WalletUiState,
    themeMode: ThemeMode,
    onTheme: (ThemeMode) -> Unit,
    onOpenWidgets: () -> Unit,
    onRename: (String) -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onReplayOnboarding: () -> Unit,
    viewing: String? = null,
    onLookAtWallet: () -> Unit = {},
) {
    val t = Terrarium.colors
    val uri = LocalUriHandler.current
    var name by remember(creatureName) { mutableStateOf(creatureName) }
    Box(Modifier.fillMaxSize().background(t.bg)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Settings", Modifier.height(52.dp).padding(top = 8.dp).semantics { heading() },
                fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, color = t.text,
            )

            Label("Widgets")
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(t.card)
                    .border(1.dp, t.border, RoundedCornerShape(16.dp))
                    .clickable(role = Role.Button, onClickLabel = "Open widgets", onClick = onOpenWidgets)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Widgets, null, Modifier.size(22.dp), tint = t.accent)
                Column(Modifier.weight(1f)) {
                    Text("Home-screen widgets", fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = t.text)
                    Text("Preview the 4x2 and 2x2, then add one", fontFamily = Inter, fontSize = 12.sp, color = t.muted)
                }
                Icon(Icons.Chevron, null, Modifier.size(18.dp), tint = t.muted)
            }

            Label("Theme")
            Row(
                Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(14.dp)).background(t.card)
                    .border(1.dp, t.border, RoundedCornerShape(14.dp)).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ThemeMode.entries.forEach { m ->
                    val on = m == themeMode
                    Box(
                        Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(10.dp))
                            .background(if (on) t.accent else Color.Transparent)
                            .semantics { selected = on; contentDescription = "Theme: ${m.label}" }
                            .clickable(role = Role.Tab) { onTheme(m) },
                        contentAlignment = Alignment.Center,
                    ) { Text(m.label, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = if (on) Color.White else t.text2) }
                }
            }
            Text("System follows the time of day, like the sky in the dome.", fontFamily = Inter, fontSize = 12.sp, color = t.muted)

            Label("Rename creature")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(16.dp)).background(t.card)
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
                val can = clean != null && clean != creatureName
                ChunkyButton(
                    "Save", { clean?.takeIf { can }?.let(onRename) }, Modifier.padding(top = 4.dp),
                    fill = if (can) t.accent else t.border, edge = if (can) t.accentDark else t.border,
                    textColor = if (can) Color.White else t.muted, height = 48.dp,
                )
            }
            Text("Stored on this device only, per wallet.", fontFamily = Inter, fontSize = 12.sp, color = t.muted)

            Label("Wallet")
            WalletSection(state = wallet, onConnect = onConnect, onDisconnect = onDisconnect)
            Text("Read only: Terrarium never holds your keys.", fontFamily = Inter, fontSize = 12.sp, color = t.muted)

            Label("Look at any wallet")
            Box(
                Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(14.dp)).background(t.card)
                    .border(1.dp, t.border, RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onLookAtWallet)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    viewing?.let { "Viewing ${com.tobirama.terrarium.data.ViewedWallet.short(it)} · change or stop" } ?: "Paste a public address (read only)",
                    fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = t.text,
                )
            }

            Label("About")
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(t.card)
                    .border(1.dp, t.border, RoundedCornerShape(16.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("Terrarium ${BuildConfig.VERSION_NAME}", fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = t.text)
                Text(
                    "Your portfolio, alive on your home screen. A portfolio, not a wallet: it reads public balances and never holds keys. Risk signals are not financial advice.",
                    fontFamily = Inter, fontSize = 13.sp, lineHeight = 18.sp, color = t.text2,
                )
                Text(
                    "Source code on GitHub", Modifier.padding(top = 2.dp).clickable(role = Role.Button) { uri.openUri("https://github.com/abbey188/Terrarium") },
                    fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = t.accent, textDecoration = TextDecoration.Underline,
                )
                Text(
                    "Replay onboarding", Modifier.clickable(role = Role.Button, onClick = onReplayOnboarding),
                    fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = t.accent, textDecoration = TextDecoration.Underline,
                )
            }

            Row(Modifier.padding(top = 4.dp)) {
                Text("Data provided by ", fontFamily = Inter, fontSize = 12.sp, color = t.muted)
                Text(
                    "CoinGecko", Modifier.clickable(onClickLabel = "Open coingecko.com", role = Role.Button) { uri.openUri("https://www.coingecko.com") },
                    fontFamily = Inter, fontSize = 12.sp, color = t.muted, textDecoration = TextDecoration.Underline,
                )
            }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text.uppercase(), Modifier.padding(top = 8.dp), fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = .8.sp, color = Terrarium.colors.muted)
}
