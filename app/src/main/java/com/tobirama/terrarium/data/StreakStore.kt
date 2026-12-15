package com.tobirama.terrarium.data

import android.content.Context
import android.util.AtomicFile
import kotlinx.serialization.Serializable
import java.io.File
import java.time.LocalDate

/** Check-ins for one wallet: dates plus the latest signature (base58). On device only. */
@Serializable
data class StreakRecord(
    val checkIns: List<String> = emptyList(),
    val lastSignature: String? = null,
) {
    val dates: Set<LocalDate> get() = checkIns.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()
}

/** Streak days per wallet (sample mode has its own key), stored as JSON on device. */
object StreakStore {
    const val SAMPLE_KEY = "sample"

    private fun file(context: Context, key: String) =
        AtomicFile(File(context.filesDir, "streak_${key.filter { it.isLetterOrDigit() }}.json"))

    fun load(context: Context, key: String, today: LocalDate = LocalDate.now()): StreakRecord {
        val f = file(context, key)
        if (!f.baseFile.exists()) return if (key == SAMPLE_KEY) sample(today) else StreakRecord()
        return runCatching { SnapshotJson.decodeFromString(StreakRecord.serializer(), String(f.readFully())) }.getOrDefault(StreakRecord())
    }

    fun save(context: Context, key: String, r: StreakRecord) {
        val f = file(context, key)
        val out = f.startWrite()
        try {
            out.write(SnapshotJson.encodeToString(StreakRecord.serializer(), r).toByteArray())
            f.finishWrite(out)
        } catch (e: Exception) {
            f.failWrite(out); throw e
        }
    }

    /** Spec sample: the 5 days before today checked in (today open), and an older 11-day best. */
    fun sample(today: LocalDate): StreakRecord {
        val recent = (1L..5L).map { today.minusDays(it) }
        val older = (20L..30L).map { today.minusDays(it) }
        return StreakRecord((older + recent).sorted().map { it.toString() })
    }
}
