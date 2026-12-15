package com.tobirama.terrarium.data

import com.tobirama.terrarium.ui.garden.TokenMarks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class LogoArtTest {
    @Test fun onlyHttpsCoinGeckoImageHosts() {
        assertTrue(LogoArt.allowed("https://coin-images.coingecko.com/coins/images/21629/large/solana.jpg?1696520989"))
        assertTrue(LogoArt.allowed("https://assets.coingecko.com/coins/images/1/small/x.png"))
        assertFalse(LogoArt.allowed("http://coin-images.coingecko.com/a.png"))
        assertFalse(LogoArt.allowed("https://coingecko.com.evil.example/a.png"))
        assertFalse(LogoArt.allowed("https://evilcoingecko.com/a.png"))
        assertFalse(LogoArt.allowed("https://user@coin-images.coingecko.com/a.png"))
        assertFalse(LogoArt.allowed("https://arweave.net/abc"))
        assertFalse(LogoArt.allowed(null))
        assertFalse(LogoArt.allowed("not a url"))
    }

    @Test fun nearestNeighbourShrinkKeepsHardEdges() {
        // 32x32: left half red, right half blue -> 16x16 split exactly in half, no blended colours.
        val red = 0xFFFF0000.toInt(); val blue = 0xFF0000FF.toInt()
        val src = IntArray(32 * 32) { if (it % 32 < 16) red else blue }
        val out = LogoArt.shrink(src, 32, 32)
        assertEquals(256, out.size)
        assertTrue(out.indices.all { out[it] == if (it % 16 < 8) red else blue })
    }

    @Test fun shrinkUpscalesSmallImagesTooAndStaysInBounds() {
        val src = IntArray(4) { 0xFF112233.toInt() + it }
        val out = LogoArt.shrink(src, 2, 2)
        assertEquals(256, out.size)
        assertEquals(src[0], out[0]); assertEquals(src[3], out[255])
    }

    @Test fun paletteIsLimitedAndTransparencyStays() {
        assertEquals(0, LogoArt.quantize(0x40FFFFFF))
        val seen = (0 until 256 step 7).map { LogoArt.quantize((0xFF shl 24) or (it shl 16) or ((255 - it) shl 8) or it) }.toSet()
        seen.forEach { c -> listOf(16, 8, 0).forEach { s -> assertTrue(((c shr s) and 0xFF) in setOf(0, 85, 170, 255)) } }
        assertTrue(seen.size <= 64)
    }

    @Test fun markKeepsTransparentPixelsEmptyAndFitsTheGrid() {
        val px = IntArray(256) { if (it / 16 in 4..11 && it % 16 in 4..11) 0xFFEE3311.toInt() else 0 }
        val m = LogoArt.toMark(px)!!
        assertEquals(16, m.grid)
        assertTrue(m.rects.all { it.x in 4..11 && it.y in 4..11 && it.x + it.w <= 12 })
        assertEquals(8 * 8, m.rects.sumOf { it.w * it.h })
    }

    @Test fun nearlyEmptyLogoFallsBackAndUnknownMintsUseExistingMarks() {
        assertNull(LogoArt.toMark(IntArray(256)))
        // No art for this mint: the existing mark, same object every time (no flicker).
        assertSame(TokenMarks.forSymbol("SOL"), TokenMarks.forSymbol("SOL", mint = "no-art-mint"))
        assertNotNull(TokenMarks.forSymbol("ZZZ", mint = "no-art-mint"))
    }

    @Test fun riskyAlwaysKeepsTheWeed() {
        val px = IntArray(256) { 0xFF33AA55.toInt() }
        LogoArt.marks["weedmint"] = LogoArt.toMark(px)!!
        assertSame(TokenMarks.forSymbol("X", risky = true), TokenMarks.forSymbol("X", risky = true, mint = "weedmint"))
        assertEquals(16, TokenMarks.forSymbol("X", mint = "weedmint").grid)
        LogoArt.marks.remove("weedmint")
    }
}
