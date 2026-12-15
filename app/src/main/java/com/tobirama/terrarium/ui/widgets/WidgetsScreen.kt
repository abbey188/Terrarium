package com.tobirama.terrarium.ui.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tobirama.terrarium.domain.Weather
import com.tobirama.terrarium.ui.components.ChunkyButton
import com.tobirama.terrarium.ui.components.CircleIconButton
import com.tobirama.terrarium.ui.components.Icons
import com.tobirama.terrarium.ui.components.InfoChip
import com.tobirama.terrarium.ui.home.HomeState
import com.tobirama.terrarium.ui.home.pct
import com.tobirama.terrarium.ui.home.toWidgetFeed
import com.tobirama.terrarium.ui.theme.Doto
import com.tobirama.terrarium.ui.theme.Inter
import com.tobirama.terrarium.ui.theme.Terrarium
import com.tobirama.terrarium.widget.HeroWidgetReceiver
import com.tobirama.terrarium.widget.SquareWidgetReceiver
import com.tobirama.terrarium.widget.WIDGET_STEPS
import com.tobirama.terrarium.widget.WidgetModel
import com.tobirama.terrarium.widget.WidgetRenderer
import com.tobirama.terrarium.widget.newestSeed
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Board order and labels from docs/design/Widgets.dc.html. */
private val CHIPS = listOf(
    Weather.SUNNY to "Sunny", Weather.PARTLY_CLOUDY to "Mixed", Weather.DRIZZLE to "Soft dip",
    Weather.STORM to "Sharp drop", Weather.RAINBOW to "New high",
)

/** Widgets tab: live previews of the 4x2 and 2x2 home-screen widgets, drawn by the widget renderer itself. */
@Composable
fun WidgetsScreen(
    state: HomeState,
    seedVersion: Int = 0,
    onToggleNight: () -> Unit,
    onWeather: (Weather) -> Unit,
    onBack: () -> Unit = {},
) {
    val t = Terrarium.colors
    val context = LocalContext.current
    val feed = state.toWidgetFeed() ?: return
    val model = remember(feed, seedVersion) { WidgetModel(feed, newestSeed(context, feed)) }
    val renderer = remember(context) { WidgetRenderer(context) }
    var step by remember { mutableIntStateOf(0) }
    var squareStep by remember { mutableIntStateOf(0) }
    val hero = remember(model, step) { renderer.hero(model, step, 342f, 199f).asImageBitmap() }
    val square = remember(model, squareStep) { renderer.square(model, squareStep, 166f, 166f).asImageBitmap() }

    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { delay(15_000); now = LocalDateTime.now() } }

    val wall = if (t.isNight) Brush.verticalGradient(0f to Color(0xFF0B0918), .62f to Color(0xFF1A1238), 1f to Color(0xFF0B0918))
    else Brush.verticalGradient(0f to Color(0xFF9AD6F7), .38f to Color(0xFFDCEFFB), 1f to Color(0xFFF6F3FF))

    Box(Modifier.fillMaxSize().background(wall)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(bottom = 96.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 24.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                CircleIconButton(Icons.Back, "Back to settings", onBack)
                Text("Widgets", Modifier.padding(start = 12.dp), fontFamily = com.tobirama.terrarium.ui.theme.Pixelify, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = t.text)
            }
            Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 12.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(
                        now.format(DateTimeFormatter.ofPattern("HH:mm")), fontFamily = Doto, fontWeight = FontWeight.Bold,
                        fontSize = 72.sp, lineHeight = 78.sp, letterSpacing = 2.sp, color = t.text,
                    )
                    Text(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.UK)), fontFamily = Inter, fontSize = 14.sp, color = t.text2)
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircleIconButton(if (t.isNight) Icons.Moon else Icons.Sun, "Switch between day and night theme", onToggleNight)
                }
            }

            FlowRow(
                Modifier.padding(start = 24.dp, end = 24.dp, top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CHIPS.forEach { (w, label) ->
                    val on = w == state.weather
                    Box(
                        Modifier.height(36.dp).clip(RoundedCornerShape(18.dp))
                            .background(if (on) Color(0xFF5B4BDB) else t.card)
                            .border(1.dp, if (on) Color(0xFF5B4BDB) else t.border, RoundedCornerShape(18.dp))
                            .semantics { contentDescription = "Weather: $label"; this.selected = on }
                            .clickable(role = Role.Button) { onWeather(w) }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = if (on) Color.White else t.text2)
                    }
                }
            }
            Caption("Weather = 24h change · now ${pct(feed.snapshot.change24hPct)}", Modifier.padding(start = 24.dp, top = 6.dp))

            Image(
                hero, contentDescription = model.description(step),
                modifier = Modifier.padding(top = 14.dp).align(Alignment.CenterHorizontally).size(342.dp, 199.dp)
                    .clip(RoundedCornerShape(26.dp)).clickable(role = Role.Button) { step = (step + 1) % WIDGET_STEPS },
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp)) {
                Caption("4x2", Modifier.weight(1f)); Caption("Tap to switch")
            }

            Row(Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(
                    square, contentDescription = model.description(squareStep),
                    modifier = Modifier.size(166.dp).clip(RoundedCornerShape(26.dp))
                        .clickable(role = Role.Button) { squareStep = (squareStep + 1) % WIDGET_STEPS },
                )
                Column(Modifier.height(166.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Spacer(Modifier.weight(1f))
                    ChunkyButton("Add 4x2", { pin(context, HeroWidgetReceiver::class.java) }, Modifier.width(166.dp))
                    ChunkyButton("Add 2x2", { pin(context, SquareWidgetReceiver::class.java) }, Modifier.width(166.dp))
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp)) {
                Caption("2x2 · tap for a new pose", Modifier.weight(1f))
            }
            Caption("Data provided by CoinGecko", Modifier.padding(start = 24.dp, top = 8.dp))
        }
    }
}

@Composable
private fun Caption(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, fontFamily = Inter, fontSize = 12.sp, color = Terrarium.colors.muted)
}

/** Asks the launcher to place the widget (Android 8+; launchers may decline). */
private fun pin(context: Context, receiver: Class<*>) {
    val m = AppWidgetManager.getInstance(context)
    if (m.isRequestPinAppWidgetSupported) m.requestPinAppWidget(ComponentName(context, receiver), null, null)
}
