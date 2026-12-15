package com.tobirama.terrarium.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleWalletTest {
    @Test fun threeValidPublicAddressesWithContentLabels() {
        val ex = ExampleWallet.EXAMPLES
        assertEquals(3, ex.size)
        assertEquals(3, ex.map { it.address }.toSet().size)
        assertTrue(ex.any { it.address == ExampleWallet.ADDRESS })
        ex.forEach {
            assertTrue(it.address, ViewedWallet.isValid(it.address))
            // Labels describe holdings, never a mood.
            listOf("happy", "sad", "thriving", "worried", "mood").forEach { w -> assertFalse(it.label.lowercase().contains(w)) }
        }
    }
}
