package com.tobirama.terrarium.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class SeedsTest {
    private val now = Instant.parse("2026-12-15T19:00:00Z")
    private fun seed(mint: String, price: Double = 2.0, change: Double? = 5.0) = Seed(mint, mint.uppercase(), priceUsd = price, change24h = change)

    @Test fun plantingWatchesATokenOnceAndToggleRemovesIt() {
        val one = Seeds.toggle(emptyList(), seed("a"), now)
        assertEquals(listOf("a"), one.map { it.mint })
        assertEquals(2.0, one[0].priceAtPlant, 0.0)
        assertEquals(5.0, one[0].change24h!!, 0.0)
        val two = Seeds.toggle(one, seed("b"), now)
        assertEquals(2, two.size)
        assertEquals(listOf("b"), Seeds.toggle(two, seed("a"), now).map { it.mint })
    }

    @Test fun removeDropsOnlyThatSeed() {
        val list = Seeds.toggle(Seeds.toggle(emptyList(), seed("a"), now), seed("b"), now)
        assertEquals(listOf("a"), Seeds.remove(list, "b").map { it.mint })
        assertEquals(list, Seeds.remove(list, "zzz"))
    }

    @Test fun quotesUpdatePriceAndChangeAndKeepOldValuesWhenMissing() {
        val list = Seeds.toggle(Seeds.toggle(emptyList(), seed("a"), now), seed("b"), now)
        val q = Seeds.withQuotes(list, mapOf("a" to (3.0 to -2.0), "b" to (null to null)))
        assertEquals(3.0, q[0].lastPrice, 0.0)
        assertEquals(-2.0, q[0].change24h!!, 0.0)
        assertEquals(50.0, q[0].gainPct, 1e-9)
        assertEquals(list[1], q[1])
    }

    @Test fun eachWalletHasItsOwnList() {
        assertEquals("w1", Seeds.key("w1"))
        assertEquals(SeedStore.SAMPLE_KEY, Seeds.key(null))
        assertTrue(Seeds.key("w1") != Seeds.key("w2"))
    }
}
