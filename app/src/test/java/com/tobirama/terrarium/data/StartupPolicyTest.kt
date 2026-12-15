package com.tobirama.terrarium.data

import com.tobirama.terrarium.data.StartupPolicy.Show
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StartupPolicyTest {
    @Test fun cachedShowsAtOnce() {
        assertEquals(Show.CACHED, StartupPolicy.whileLoading(hasCached = true, waitedMs = 0))
        assertEquals(Show.CACHED, StartupPolicy.whileLoading(hasCached = true, waitedMs = 60_000))
    }

    @Test fun skeletonForAtMostFourSecondsThenSample() {
        assertEquals(Show.SKELETON, StartupPolicy.whileLoading(false, 0))
        assertEquals(Show.SKELETON, StartupPolicy.whileLoading(false, 3_999))
        assertEquals(Show.SAMPLE, StartupPolicy.whileLoading(false, 4_000))
        assertEquals(Show.SAMPLE, StartupPolicy.whileLoading(false, 30_000))
    }

    @Test fun timingsMatchTheBrief() {
        assertEquals(4_000L, StartupPolicy.SKELETON_MAX_MS)
        assertEquals(6_000L, StartupPolicy.NETWORK_TIMEOUT_MS)
        // The sample takes over before a single request can even time out.
        assertTrue(StartupPolicy.SKELETON_MAX_MS < StartupPolicy.NETWORK_TIMEOUT_MS)
    }
}
