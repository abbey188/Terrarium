package com.tobirama.terrarium.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tobirama.terrarium.ui.components.ChunkyButton
import com.tobirama.terrarium.ui.theme.Inter
import com.tobirama.terrarium.ui.theme.Pixelify
import com.tobirama.terrarium.ui.theme.Terrarium

/**
 * A real wallet with nothing in it (e.g. a fresh or Fake Wallet on mainnet). No animation of its
 * own (the dome above already follows reduce motion); a heading and two plain buttons for TalkBack.
 */
@Composable
fun EmptyWalletCard(
    name: String,
    onExample: (() -> Unit)?,
    onSample: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = Terrarium.colors
    Column(
        modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(t.card).border(1.dp, t.border, RoundedCornerShape(20.dp)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "Nothing is growing yet", Modifier.semantics { heading() },
            fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, color = t.text, textAlign = TextAlign.Center,
        )
        Text(
            "This wallet holds no tokens, so $name's garden is bare. Tokens you add will sprout here. Meanwhile, look around:",
            fontFamily = Inter, fontSize = 14.sp, lineHeight = 20.sp, color = t.text2, textAlign = TextAlign.Center,
        )
        if (onExample != null) {
            ChunkyButton("See a live example wallet", onExample, Modifier.padding(top = 4.dp).fillMaxWidth(), height = 48.dp)
        }
        ChunkyButton("Try sample data", onSample, Modifier.fillMaxWidth(), fill = t.bg, edge = t.border, textColor = t.text, height = 48.dp)
        Text("The example is read only: nothing is signed.", fontFamily = Inter, fontSize = 12.sp, color = t.muted, textAlign = TextAlign.Center)
    }
}
