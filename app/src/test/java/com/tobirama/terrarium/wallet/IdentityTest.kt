package com.tobirama.terrarium.wallet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.net.URI

class IdentityTest {
    @Test fun iconIsRelativeAndResolvesToTheRepoIcon() {
        assertFalse(URI(ICON_RELATIVE_URI).isAbsolute)
        val expected = "https://raw.githubusercontent.com/abbey188/Terrarium/main/docs/assets/Terrarium-icon-512.png"
        // RFC 3986 resolution and plain appending (what some wallets do) agree.
        assertEquals(expected, URI(IDENTITY_URI).resolve(ICON_RELATIVE_URI).toString())
        assertEquals(expected, IDENTITY_URI.trimEnd('/') + "/" + ICON_RELATIVE_URI)
    }

    @Test fun theIconFileIsInTheRepo() {
        val f = listOf(File("../docs/assets/Terrarium-icon-512.png"), File("docs/assets/Terrarium-icon-512.png")).firstOrNull { it.exists() }
        assertTrue("docs/assets/Terrarium-icon-512.png missing", f != null && f.length() > 0)
    }
}
