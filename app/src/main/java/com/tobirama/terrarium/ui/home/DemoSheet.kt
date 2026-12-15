package com.tobirama.terrarium.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tobirama.terrarium.domain.Energy
import com.tobirama.terrarium.domain.Health
import com.tobirama.terrarium.domain.Moment
import com.tobirama.terrarium.domain.Mood
import com.tobirama.terrarium.domain.Weather
import com.tobirama.terrarium.ui.components.CircleIconButton
import com.tobirama.terrarium.ui.components.Icons
import com.tobirama.terrarium.ui.components.Segmented
import com.tobirama.terrarium.ui.theme.Inter
import com.tobirama.terrarium.ui.theme.Pixelify
import com.tobirama.terrarium.ui.theme.Terrarium

class DemoActions(
    val setWeather: (Weather?) -> Unit,
    val setMood: (Mood?) -> Unit,
    val setHealth: (Health?) -> Unit,
    val setEnergy: (Energy?) -> Unit,
    val playMoment: (Moment) -> Unit,
    val toggleNight: () -> Unit,
    val reset: () -> Unit,
    /** Demo only: show the first-run flow again (not in Settings). */
    val replayOnboarding: () -> Unit = {},
)

private val WEATHER_ORDER = listOf(Weather.SUNNY, Weather.PARTLY_CLOUDY, Weather.DRIZZLE, Weather.STORM, Weather.RAINBOW)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DemoSheet(
    state: HomeState,
    actions: DemoActions,
    onDismiss: () -> Unit,
) {
    val t = Terrarium.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = t.card,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 28.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Demo controls", fontFamily = Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = t.text)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.overrides.any) {
                        Text(
                            "Reset", color = t.accent, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                            modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = actions.reset)
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                        )
                    }
                    CircleIconButton(Icons.Close, "Close demo controls", onDismiss)
                }
            }
            Text(
                "Replay onboarding", color = t.accent, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                modifier = Modifier.padding(top = 8.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = actions.replayOnboarding)
                    .padding(vertical = 12.dp),
            )
            Label("Weather")
            Segmented(
                WEATHER_ORDER.map { it.demoLabel },
                selected = state.overrides.weather?.let { WEATHER_ORDER.indexOf(it) } ?: -1,
                onSelect = { actions.setWeather(WEATHER_ORDER[it]) },
                fill = true, itemHeight = 44.dp, background = t.bg, fontSize = 12,
            )
            Label("Sky")
            Segmented(
                listOf("Day", "Night"), selected = if (state.night) 1 else 0,
                onSelect = { if ((it == 1) != state.night) actions.toggleNight() },
                fill = true, itemHeight = 44.dp, background = t.bg, fontSize = 13,
            )
            Label("Mood")
            Pills(Mood.entries.map { it.label }, state.overrides.mood?.ordinal) { actions.setMood(Mood.entries[it].takeIf { m -> m != state.overrides.mood }) }
            Label("Health")
            Pills(Health.entries.map { it.label }, state.overrides.health?.ordinal) { actions.setHealth(Health.entries[it].takeIf { h -> h != state.overrides.health }) }
            Label("Energy")
            Pills(Energy.entries.map { it.label }, state.overrides.energy?.ordinal) { actions.setEnergy(Energy.entries[it].takeIf { e -> e != state.overrides.energy }) }
            Label("Moment (3s)")
            Pills(Moment.entries.map { it.label }, state.overrides.moment?.ordinal) { actions.playMoment(Moment.entries[it]) }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, color = Terrarium.colors.muted, fontFamily = Inter, fontSize = 12.sp, modifier = Modifier.padding(top = 16.dp, bottom = 6.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Pills(labels: List<String>, selected: Int?, onPick: (Int) -> Unit) {
    val t = Terrarium.colors
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        labels.forEachIndexed { i, label ->
            val on = i == selected
            val shape = RoundedCornerShape(12.dp)
            Box(
                Modifier.height(40.dp).clip(shape).background(if (on) t.accent else t.card)
                    .border(1.dp, if (on) t.accent else t.border, shape)
                    .semantics { this.selected = on }
                    .clickable(role = Role.Button) { onPick(i) }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = if (on) Color.White else t.text2, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
        }
    }
}
