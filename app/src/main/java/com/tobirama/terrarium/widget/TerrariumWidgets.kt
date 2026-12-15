package com.tobirama.terrarium.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.currentState
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import com.tobirama.terrarium.data.SnapshotCache

/*
 * Home-screen widgets. They never fetch: each render reads the cached feed (SnapshotCache) and
 * draws one static bitmap. Tapping advances a step in Glance state (strip panel and creature pose).
 */

internal val StepKey = intPreferencesKey("step")
/** Bumped by [TerrariumWidgets.refreshAll] so a running session re-reads the cache. */
internal val VersionKey = intPreferencesKey("version")

abstract class TerrariumWidget(private val hero: Boolean) : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { Content(hero) }
    }
}

@Composable
private fun Content(hero: Boolean) {
    val context = LocalContext.current
    val prefs = currentState<Preferences>()
    val step = prefs[StepKey] ?: 0
    val version = prefs[VersionKey] ?: 0
    val size = LocalSize.current
    val model = remember(version) { SnapshotCache.load(context).let { WidgetModel(it, newestSeed(context, it)) } }
    val bitmap = remember(model, step, size) {
        val r = WidgetRenderer(context)
        if (hero) r.hero(model, step, size.width.value, size.height.value)
        else r.square(model, step, size.width.value, size.height.value)
    }
    Image(
        provider = ImageProvider(bitmap),
        contentDescription = model.description(step),
        contentScale = ContentScale.FillBounds,
        modifier = GlanceModifier.fillMaxSize().clickable(actionRunCallback<CycleAction>()),
    )
}

class HeroWidget : TerrariumWidget(hero = true)
class SquareWidget : TerrariumWidget(hero = false)

class HeroWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HeroWidget()
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        RefreshWorker.schedule(context)
    }
}

class SquareWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SquareWidget()
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        RefreshWorker.schedule(context)
    }
}

/** Tap: next strip panel / creature pose. */
class CycleAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        updateAppWidgetState(context, glanceId) { it[StepKey] = ((it[StepKey] ?: 0) + 1) % WIDGET_STEPS }
        val manager = GlanceAppWidgetManager(context)
        val widget = if (manager.getGlanceIds(HeroWidget::class.java).contains(glanceId)) HeroWidget() else SquareWidget()
        widget.update(context, glanceId)
    }
}

object TerrariumWidgets {
    /** Re-render every placed widget from the cache (call after saving a new feed). */
    suspend fun refreshAll(context: Context) {
        val manager = GlanceAppWidgetManager(context)
        listOf(HeroWidget(), SquareWidget()).forEach { widget ->
            manager.getGlanceIds(widget.javaClass).forEach { id ->
                updateAppWidgetState(context, id) { it[VersionKey] = (it[VersionKey] ?: 0) + 1 }
                widget.update(context, id)
            }
        }
    }
}

/** Placing widgets from inside the app (Home's add card and Settings > Widgets). */
object WidgetPins {
    /** True when at least one Terrarium widget (4x2 or 2x2) is on the home screen. */
    fun placed(context: Context): Boolean {
        val m = android.appwidget.AppWidgetManager.getInstance(context)
        return listOf(HeroWidgetReceiver::class.java, SquareWidgetReceiver::class.java).any {
            m.getAppWidgetIds(android.content.ComponentName(context, it)).isNotEmpty()
        }
    }

    /** Asks the launcher to place the widget (Android 8+; launchers may decline). False if unsupported. */
    fun request(context: Context, receiver: Class<*>): Boolean {
        val m = android.appwidget.AppWidgetManager.getInstance(context)
        if (!m.isRequestPinAppWidgetSupported) return false
        return m.requestPinAppWidget(android.content.ComponentName(context, receiver), null, null)
    }
}
