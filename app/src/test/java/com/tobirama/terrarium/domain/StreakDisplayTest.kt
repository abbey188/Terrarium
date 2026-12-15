package com.tobirama.terrarium.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StreakDisplayTest {
    private val a = "7xKXtg2CW87d97TXJSDpbD5jBkheTqA83TZRuJosgAsU"

    @Test fun nothingShowsUntilThisWalletsRecordHasLoaded() {
        // The old bug: Home defaulted to the sample's 5 days, then jumped to the real 0.
        assertNull(StreakDisplay.value(a, a, loaded = false, current = 0))
        assertNull(StreakDisplay.value(a, null, loaded = false, current = 0))
    }

    @Test fun anotherWalletsStreakIsNeverShown() {
        assertNull(StreakDisplay.value(a, null, loaded = true, current = 5)) // sample's streak while a wallet is on screen
        assertNull(StreakDisplay.value(null, a, loaded = true, current = 3))
    }

    @Test fun loadedValueForTheWalletOnScreenShows() {
        assertEquals(0, StreakDisplay.value(a, a, loaded = true, current = 0))
        assertEquals(5, StreakDisplay.value(null, null, loaded = true, current = 5))
    }
}
