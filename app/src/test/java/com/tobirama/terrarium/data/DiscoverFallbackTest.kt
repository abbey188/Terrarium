package com.tobirama.terrarium.data

import org.junit.Assert.assertEquals
import org.junit.Test

class DiscoverFallbackTest {
    private val live = listOf(Seed("m1", "ONE"))
    private val cached = CachedDiscover(listOf(Seed("m0", "OLD")), "2026-12-15T10:00:00Z")

    @Test fun liveWins() {
        assertEquals(DiscoverFallback.Outcome.Live(live), DiscoverFallback.choose(Result.success(live), cached))
    }

    @Test fun failedFetchShowsTheLastRealListNeverSample() {
        assertEquals(
            DiscoverFallback.Outcome.Cached(cached.seeds, cached.fetchedAt),
            DiscoverFallback.choose(Result.failure(Exception("offline")), cached),
        )
    }

    @Test fun failedFetchWithNothingCachedIsAnError() {
        assertEquals(DiscoverFallback.Outcome.Failed, DiscoverFallback.choose(Result.failure(Exception("offline")), null))
        assertEquals(DiscoverFallback.Outcome.Failed, DiscoverFallback.choose(Result.failure(Exception("x")), CachedDiscover(emptyList(), "t")))
    }
}
