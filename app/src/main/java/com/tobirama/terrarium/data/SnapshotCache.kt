package com.tobirama.terrarium.data

import android.content.Context
import android.util.AtomicFile
import kotlinx.serialization.Serializable
import java.io.File

/**
 * What the widget renders: the last snapshot the app showed, plus the Demo-controls layers so the
 * home screen matches the app during a demo. The widget never fetches; it only reads this.
 */
@Serializable
data class WidgetFeed(
    val snapshot: PortfolioSnapshot,
    /** Connected wallet the background refresh fetches for; null = sample mode (no fetch). */
    val wallet: String? = null,
    /** Demo overrides by enum name; null follows the snapshot. */
    val mood: String? = null,
    val health: String? = null,
    val energy: String? = null,
    /** Forced day/night from Demo controls; null follows the phone clock. */
    val night: Boolean? = null,
    val creatureName: String = "Mochi",
    val streakDays: Int = SampleExtras.STREAK_DAYS,
)

/** Small on-device JSON cache (atomic writes). Keys and secrets never go here. */
object SnapshotCache {
    private const val FILE = "widget_feed.json"

    private fun file(context: Context) = AtomicFile(File(context.filesDir, FILE))

    fun save(context: Context, feed: WidgetFeed) {
        val f = file(context)
        val out = f.startWrite()
        try {
            out.write(SnapshotJson.encodeToString(WidgetFeed.serializer(), feed).toByteArray())
            f.finishWrite(out)
        } catch (e: Exception) {
            f.failWrite(out)
            throw e
        }
    }

    /** The cached feed, or the bundled sample when nothing is cached yet or the file is unreadable. */
    fun load(context: Context): WidgetFeed =
        runCatching { SnapshotJson.decodeFromString(WidgetFeed.serializer(), String(file(context).readFully())) }
            .getOrElse { WidgetFeed(SampleData.load(context)) }
}

/** Spec sample values that are not part of a portfolio snapshot yet (streak and seeds). */
object SampleExtras {
    const val STREAK_DAYS = 5
    const val SEED_SYMBOL = "NIMBUS"
    const val SEED_GAIN_PCT = 40
    const val SEED_GT = 91
}
