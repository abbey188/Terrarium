package com.tobirama.terrarium.ui.home

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.tobirama.terrarium.ui.components.ChunkyButton
import com.tobirama.terrarium.ui.components.Icons
import com.tobirama.terrarium.ui.theme.Inter
import com.tobirama.terrarium.ui.theme.Pixelify
import com.tobirama.terrarium.ui.theme.Terrarium
import com.tobirama.terrarium.widget.HeroWidgetReceiver
import com.tobirama.terrarium.widget.WidgetPins

private const val PREFS = "terrarium_settings"
private const val DISMISSED = "widget_card_dismissed"

/**
 * "Add Terrarium to your home screen": asks the launcher to place the 4x2 widget. Hidden once
 * any Terrarium widget is placed (checked on every resume) or after the user dismisses it.
 */
@Composable
fun AddWidgetCard(modifier: Modifier = Modifier) {
    val t = Terrarium.colors
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var dismissed by remember { mutableStateOf(prefs.getBoolean(DISMISSED, false)) }
    var placed by remember { mutableStateOf(WidgetPins.placed(context)) }
    var unsupported by remember { mutableStateOf(false) }
    // The launcher's add dialog pauses the app; on return, check whether a widget landed.
    LifecycleResumeEffect(Unit) {
        placed = WidgetPins.placed(context)
        onPauseOrDispose { }
    }
    if (dismissed || placed) return

    Column(
        modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(t.card).border(1.dp, t.border, RoundedCornerShape(20.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Widgets, null, Modifier.padding(top = 2.dp).size(22.dp), tint = t.accent)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Add Terrarium to your home screen", fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 22.sp, color = t.text)
                Text(
                    if (unsupported) "Long-press your home screen, tap Widgets, then pick Terrarium."
                    else "Your garden and today's change, right on the home screen.",
                    fontFamily = Inter, fontSize = 13.sp, lineHeight = 18.sp, color = t.text2,
                )
            }
            Box(
                Modifier.size(32.dp).clip(RoundedCornerShape(16.dp))
                    .clickable(role = Role.Button, onClickLabel = "Dismiss") { prefs.edit().putBoolean(DISMISSED, true).apply(); dismissed = true },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Close, "Dismiss", Modifier.size(18.dp), tint = t.muted) }
        }
        if (!unsupported) {
            ChunkyButton("Add", { if (!WidgetPins.request(context, HeroWidgetReceiver::class.java)) unsupported = true }, Modifier.fillMaxWidth())
        }
    }
}
