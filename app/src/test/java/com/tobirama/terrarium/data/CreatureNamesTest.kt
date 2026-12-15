package com.tobirama.terrarium.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CreatureNamesTest {
    @Test fun cleanTrimsAndCapsAtTwelve() {
        assertEquals("Mochi", CreatureNames.clean("  Mochi  "))
        assertEquals("Abcdefghijkl", CreatureNames.clean("Abcdefghijklmnop"))
        assertEquals("Ab", CreatureNames.clean("Ab          xyz".take(12)))
        assertNull(CreatureNames.clean("   "))
        assertNull(CreatureNames.clean(""))
    }

    @Test fun suggestionsAreValidNames() {
        CreatureNames.SUGGESTIONS.forEach { assertEquals(it, CreatureNames.clean(it)) }
        assertEquals("Mochi", CreatureNames.SUGGESTIONS.first())
    }
}
