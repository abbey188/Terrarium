package com.tobirama.terrarium.ui.creature

/**
 * Body colours for the creature, picked from the wallet address so the same wallet always gets
 * the same creature (sample and view-only wallets use their own address too). Each palette has a
 * resting body plus the brighter (excited) and dimmer (sad) shades the mood layers swap in.
 * Sick keeps its green tint on every palette: that tint is the health signal. No green, grey,
 * yellow or pink bodies, so the sick tint, the weed, star eyes and cheeks always stand out.
 */
enum class CreaturePalette(val label: String, base: Long) {
    LAVENDER("Lavender", 0xFF7F77DD),
    OCEAN("Ocean", 0xFF2F86C8),
    LAGOON("Lagoon", 0xFF3FA8B0),
    PLUM("Plum", 0xFFA866B8),
    CLAY("Clay", 0xFFD47A4E),
    COCOA("Cocoa", 0xFFB08060);

    /** Resting body: mid, shade, highlight. */
    val body: Triple<Int, Int, Int> = shades(base.toInt())
    /** Ecstatic and Cheer: a little brighter. */
    val excited: Triple<Int, Int, Int> = shades(mix(base.toInt(), 0xFFFFFFFF.toInt(), .14f))
    /** Sad: dimmer and cooler. */
    val sad: Triple<Int, Int, Int> = shades(mix(base.toInt(), 0xFF3A3870.toInt(), .28f))

    companion object {
        /** Same address, same palette, on every device and run (FNV-1a over the UTF-8 bytes). */
        fun of(address: String?): CreaturePalette {
            if (address.isNullOrEmpty()) return LAVENDER
            var h = 0x811C9DC5.toInt()
            for (b in address.trim().toByteArray(Charsets.UTF_8)) { h = h xor (b.toInt() and 0xFF); h *= 0x01000193 }
            return entries[Integer.remainderUnsigned(h, entries.size)]
        }

    }
}

private fun shades(c: Int) = Triple(c, mix(c, 0xFF1A1440.toInt(), .16f), mix(c, 0xFFFFFFFF.toInt(), .22f))

private fun mix(a: Int, b: Int, k: Float): Int {
    fun ch(s: Int) = (((a shr s) and 0xFF) * (1 - k) + ((b shr s) and 0xFF) * k).toInt().coerceIn(0, 255)
    return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
}
