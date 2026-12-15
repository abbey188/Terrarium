package com.tobirama.terrarium.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class DataAgeTest {
    private val now = Instant.parse("2026-12-15T18:00:00Z")
    private fun snap(source: Source, asOf: String) = PortfolioSnapshot(
        wallet = "w", totalUsd = 1.0, change24hPct = 0.0, change24hUsd = 0.0, asOf = asOf, source = source,
    )

    @Test fun freshDataSaysNothing() {
        assertNull(DataAge.label(snap(Source.LIVE, "2026-12-15T17:59:00Z"), now))
        assertNull(DataAge.label(snap(Source.CACHED, "2026-12-15T15:00:01Z"), now))
    }

    @Test fun threeHoursOrMoreShowsTheAge() {
        assertEquals("Updated 3h ago", DataAge.label(snap(Source.CACHED, "2026-12-15T15:00:00Z"), now))
        assertEquals("Updated 5h ago", DataAge.label(snap(Source.CACHED, "2026-12-15T12:30:00Z"), now))
        assertEquals("Updated 2d ago", DataAge.label(snap(Source.CACHED, "2026-12-13T12:00:00Z"), now))
    }

    @Test fun sampleAndUnreadableTimesNeverShowAnAge() {
        assertNull(DataAge.label(snap(Source.SAMPLE, "2026-01-01T00:00:00Z"), now))
        assertNull(DataAge.label(snap(Source.CACHED, "not a time"), now))
    }
}
