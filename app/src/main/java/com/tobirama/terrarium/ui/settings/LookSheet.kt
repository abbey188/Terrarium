package com.tobirama.terrarium.ui.settings

import androidx.compose.foundation.layout.heightIn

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
import androidx.compose.foundation.text.KeyboardActions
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tobirama.terrarium.data.ViewedWallet
import com.tobirama.terrarium.ui.components.ChunkyButton
import com.tobirama.terrarium.ui.theme.Inter
import com.tobirama.terrarium.ui.theme.Pixelify
import com.tobirama.terrarium.ui.theme.Terrarium

/** "Look at any wallet": paste a public Solana address to view it read-only. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LookSheet(
    viewing: String?,
    onView: (String) -> Unit,
    onStop: () -> Unit,
    onDismiss: () -> Unit,
) {
    val t = Terrarium.colors
    val clipboard = LocalClipboardManager.current
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    fun submit() {
        val a = ViewedWallet.normalize(text)
        if (a == null) error = "That isn't a Solana wallet address. It should be 32 to 44 letters and numbers."
        else onView(a)
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = t.card) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Look at any wallet", Modifier.semantics { heading() }, fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = t.text)
            Text("Paste a public Solana address. Read only: nothing is signed.", fontFamily = Inter, fontSize = 14.sp, color = t.text2)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(16.dp)).background(t.bg)
                        .border(if (error != null) 2.dp else 1.dp, if (error != null) t.loss else t.border, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (text.isEmpty()) Text("Wallet address", fontFamily = Inter, fontSize = 15.sp, color = t.muted)
                    BasicTextField(
                        value = text, onValueChange = { text = it.take(64); error = null }, singleLine = true,
                        textStyle = TextStyle(fontFamily = Inter, fontSize = 15.sp, color = t.text),
                        cursorBrush = SolidColor(t.accent),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Go, autoCorrectEnabled = false),
                        keyboardActions = KeyboardActions(onGo = { submit() }),
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Wallet address" },
                    )
                }
                Box(
                    Modifier.height(52.dp).clip(RoundedCornerShape(16.dp)).background(t.bg).border(1.dp, t.border, RoundedCornerShape(16.dp))
                        .clickable(role = Role.Button, onClickLabel = "Paste address") {
                            clipboard.getText()?.text?.let { text = it.trim().take(64); error = null }
                        }.padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) { Text("Paste", fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = t.accent) }
            }
            error?.let {
                Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = t.loss)
            }
            ChunkyButton("View wallet", { submit() }, Modifier.fillMaxWidth(), height = 48.dp)
            // Try an example: real public wallets, labelled by what they hold; data is always live.
            Text("Try an example", Modifier.padding(top = 4.dp).semantics { heading() }, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = t.muted)
            com.tobirama.terrarium.data.ExampleWallet.EXAMPLES.forEach { ex ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).background(t.bg)
                        .border(1.dp, t.border, RoundedCornerShape(14.dp))
                        .clickable(role = Role.Button, onClickLabel = "View this example") { onView(ex.address) }
                        .semantics(mergeDescendants = true) { contentDescription = "Example wallet, ${ex.label}, ${ViewedWallet.short(ex.address)}" }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(ex.label, Modifier.weight(1f), fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = t.text)
                    Text(ViewedWallet.short(ex.address), fontFamily = Inter, fontSize = 13.sp, color = t.muted)
                }
            }
            if (viewing != null) {
                Box(
                    Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onStop),
                    contentAlignment = Alignment.Center,
                ) { Text("Stop viewing ${ViewedWallet.short(viewing)}", fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = t.text2) }
            }
            Text("Daily check-ins need your own wallet, so they're off while viewing.", fontFamily = Inter, fontSize = 12.sp, color = t.muted)
        }
    }
}
