package com.tobirama.terrarium.data

import com.tobirama.terrarium.ui.home.sourceLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DataLabelsTest {
    private fun snap(source: Source) = PortfolioSnapshot(
        wallet = "w", totalUsd = 1.0, change24hPct = 0.0, change24hUsd = 0.0,
        asOf = "2026-12-15T13:18:00Z", source = source,
    )

    @Test fun sampleIsAlwaysLabelled() {
        assertTrue(DataLabels.showsSample(Source.SAMPLE))
        assertFalse(DataLabels.showsSample(Source.LIVE))
        assertFalse(DataLabels.showsSample(Source.CACHED))
        assertEquals("Sample data", DataLabels.SAMPLE)
    }

    @Test fun sampleNeverFallsBackToTheTappableSourceChip() {
        // Sample (by choice or offline) uses SampleLabel, not the source chip.
        assertNull(sourceLabel(snap(Source.SAMPLE), offline = false))
        assertNull(sourceLabel(snap(Source.SAMPLE), offline = true))
        assertNull(sourceLabel(snap(Source.LIVE)))
        assertTrue(sourceLabel(snap(Source.CACHED))!!.startsWith("Cached "))
    }
}
