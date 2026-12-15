package com.tobirama.terrarium.data

import java.time.Duration
import java.time.Instant

/** Home's stale-data rule: a quiet "Updated 3h ago" only once real data is 3 hours old or more. */
object DataAge {
    val STALE: Duration = Duration.ofHours(3)

    /** Null when fresh, for sample data, or when the time can't be read. */
    fun label(snapshot: PortfolioSnapshot, now: Instant): String? {
        if (snapshot.source == Source.SAMPLE) return null
        val at = runCatching { Instant.parse(snapshot.updatedAt) }.getOrNull() ?: return null
        val age = Duration.between(at, now)
        if (age < STALE) return null
        val h = age.toHours()
        return if (h < 48) "Updated ${h}h ago" else "Updated ${h / 24}d ago"
    }
}
