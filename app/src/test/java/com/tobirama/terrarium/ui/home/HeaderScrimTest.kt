package com.tobirama.terrarium.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class HeaderScrimTest {
    @Test fun clearAtTopFullOnceScrolled() {
        val d = 2.625f
        assertEquals(0f, HeaderScrim.alpha(0f, d), 0f)
        assertEquals(.5f, HeaderScrim.alpha(12f * d, d), 1e-4f)
        assertEquals(1f, HeaderScrim.alpha(24f * d, d), 0f)
        assertEquals(1f, HeaderScrim.alpha(5000f, d), 0f)
    }
}
