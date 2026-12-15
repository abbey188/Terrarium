package com.tobirama.terrarium.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tobirama.terrarium.ui.creature.CreatureLook
import com.tobirama.terrarium.ui.creature.drawCreature
import com.tobirama.terrarium.ui.pixel.ComposeSink
import com.tobirama.terrarium.ui.theme.Pixelify

/** The night page colour: the launch screen is dark in both themes (matches the window background). */
val SPLASH_BG = Color(0xFF0E0B1A)

/**
 * In-app launch screen: the creature in the middle and the pixel "terrarium" wordmark under it,
 * as on the banner. Static (no motion), dark in day and night themes. Hands off with a short fade.
 */
@Composable
fun LaunchSplash(look: CreatureLook, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().background(SPLASH_BG).semantics { contentDescription = "Terrarium is starting" },
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.size(120.dp, 138.dp)) { drawCreature(ComposeSink(this, size.width / 40f), look, 0f, still = true) }
        Text("terrarium", fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 34.sp, letterSpacing = 0.5.sp, color = Color(0xFFF4F1FF))
    }
}
