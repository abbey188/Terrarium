package com.tobirama.terrarium.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavVisibilityTest {
    @Test fun scrollingDownHides() = assertFalse(NavVisibility.next(true, consumedY = -20f, overscrollY = 0f))

    @Test fun scrollingUpShows() = assertTrue(NavVisibility.next(false, consumedY = 20f, overscrollY = 0f))

    @Test fun reachingTheTopShows() = assertTrue(NavVisibility.next(false, consumedY = 0f, overscrollY = 12f))

    @Test fun tinyMovesKeepTheCurrentState() {
        assertTrue(NavVisibility.next(true, consumedY = -2f, overscrollY = 0f))
        assertFalse(NavVisibility.next(false, consumedY = 2f, overscrollY = 0f))
    }
}
