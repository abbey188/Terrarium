package com.tobirama.terrarium.ui.garden

import com.tobirama.terrarium.ui.pixel.PixelSink
import com.tobirama.terrarium.ui.pixel.px

/** One rect of an 8x8 mark. */
data class R(val x: Int, val y: Int, val w: Int, val h: Int, val c: Int)

/** A pixel token logo (the bloom) plus its tile tint colour for lists. Hand-made marks are 8x8; fetched logos 16x16. */
class TokenMark(val rects: List<R>, val tint: Int, val grid: Int = 8)

private fun rs(c: Long, vararg xywh: Int): List<R> = xywh.toList().chunked(4).map { (x, y, w, h) -> R(x, y, w, h, px(c)) }

object TokenMarks {
    private val SOL = TokenMark(
        rs(0xFF1A1440, 1, 0, 6, 8, 0, 1, 8, 6) + rs(0xFF19E3A6, 2, 1, 5, 1) + rs(0xFF9B6DFF, 1, 3, 5, 1) + rs(0xFF7B5CFF, 2, 5, 5, 1),
        px(0xFF9B6DFF),
    )
    private val JUP = TokenMark(
        rs(0xFFC7F284, 2, 0, 4, 1, 1, 1, 1, 1, 6, 1, 1, 1, 0, 2, 1, 4, 7, 2, 1, 4, 1, 6, 1, 1, 6, 6, 1, 1, 2, 7, 4, 1, 3, 3, 2, 2),
        px(0xFFC7F284),
    )
    private val BONK = TokenMark(
        rs(0xFFF7A23B, 1, 1, 6, 6) + rs(0xFFD9792A, 0, 0, 2, 2, 6, 0, 2, 2) + rs(0xFF2A1A10, 2, 3, 1, 1, 5, 3, 1, 1, 3, 5, 2, 1),
        px(0xFFF7A23B),
    )
    private val USDC = TokenMark(
        rs(0xFF2775CA, 2, 0, 4, 8, 0, 2, 8, 4, 1, 1, 6, 6) + rs(0xFFFFFFFF, 3, 2, 2, 1, 3, 3, 1, 1, 3, 4, 2, 1, 4, 5, 1, 1, 3, 6, 2, 1),
        px(0xFF2775CA),
    )
    val SMALL = TokenMark(rs(0xFF8C7AA6, 1, 1, 2, 2, 5, 1, 2, 2, 1, 5, 2, 2, 5, 5, 2, 2), px(0xFF8C7AA6))

    /** Grey "?" disc with a red dot: a weed (GT Score under 50). */
    val WEED = TokenMark(
        rs(0xFF6B6590, 2, 0, 4, 8, 0, 2, 8, 4, 1, 1, 6, 6) + rs(0xFFEDE9FF, 3, 2, 2, 1, 5, 3, 1, 1, 4, 4, 1, 1, 4, 6, 1, 1) + rs(0xFFE5484D, 6, 0, 2, 2),
        px(0xFFF2A93B),
    )

    /** Fictional seed from the design spec (Discover / widget "New seed" panel). */
    val NIMBUS = TokenMark(
        rs(0xFF7CCBF5, 3, 1, 3, 1, 1, 2, 6, 2, 0, 4, 8, 2) + rs(0xFFFFFFFF, 1, 3, 2, 1),
        px(0xFF7CCBF5),
    )

    // Fictional seeds from the Discover board.
    private val TOADSTL = TokenMark(
        rs(0xFFE5484D, 2, 0, 4, 1, 1, 1, 6, 3) + rs(0xFFFFFFFF, 2, 1, 1, 1, 5, 2, 1, 1, 3, 3, 1, 1) + rs(0xFFF4E9D8, 3, 4, 2, 4),
        px(0xFFE5484D),
    )
    private val WOBBLE = TokenMark(
        rs(0xFFFF8FB1, 2, 1, 4, 1, 1, 2, 6, 5, 2, 7, 4, 1) + rs(0xFFFFD0E0, 2, 2, 2, 1) + rs(0xFF2A1A10, 2, 4, 1, 1, 5, 4, 1, 1),
        px(0xFFFF8FB1),
    )
    private val FERN = TokenMark(
        rs(0xFF5FCB71, 5, 1, 2, 1, 4, 2, 3, 1, 2, 3, 5, 1, 2, 4, 4, 1, 1, 5, 4, 1, 1, 6, 2, 1) +
            rs(0xFF2F7D4A, 5, 2, 1, 1, 4, 3, 1, 1, 3, 4, 1, 1, 2, 5, 1, 1, 1, 6, 1, 1, 0, 7, 1, 1),
        px(0xFF5FCB71),
    )

    private val known = mapOf("NIMBUS" to NIMBUS, "TOADSTL" to TOADSTL, "WOBBLE" to WOBBLE, "FERN" to FERN, "SOL" to SOL, "WSOL" to SOL, "JUP" to JUP, "BONK" to BONK, "USDC" to USDC)

    private val palette = longArrayOf(0xFF4CC2FF, 0xFFFF8FB1, 0xFF5FCB71, 0xFFF5C84B, 0xFFB197FC, 0xFFFF9F5A, 0xFF7CCBF5, 0xFFE5484D)

    /** A disc in a colour picked from the symbol, with a light first letter-ish notch. */
    private fun generated(symbol: String): TokenMark {
        val c = palette[(symbol.hashCode() and 0x7fffffff) % palette.size]
        val rects = rs(c, 2, 0, 4, 8, 0, 2, 8, 4, 1, 1, 6, 6) + rs(0xFFFFFFFF, 2, 2, 2, 2) + rs(0x66000000, 4, 5, 2, 1)
        return TokenMark(rects, px(c))
    }

    /** Risky tokens keep the grey weed; then the token's fetched logo art (by mint), else the existing marks. */
    fun forSymbol(symbol: String, risky: Boolean = false, mint: String? = null): TokenMark =
        if (risky) WEED else mint?.let { com.tobirama.terrarium.data.LogoArt.marks[it] } ?: known[symbol.uppercase()] ?: generated(symbol.uppercase())
}

fun PixelSink.drawMark(mark: TokenMark, x: Float, y: Float, scale: Float = 1f, alpha: Float = 1f) {
    // Every mark fills the same 8-unit box, so a 16x16 logo draws at half-unit pixels.
    val k = scale * 8f / mark.grid
    for (r in mark.rects) rect(x + r.x * k, y + r.y * k, r.w * k, r.h * k, r.c, alpha)
}
