package com.tobirama.terrarium.data

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.runtime.mutableStateMapOf
import com.tobirama.terrarium.ui.garden.R
import com.tobirama.terrarium.ui.garden.TokenMark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

/**
 * Token logos as pixel art: the CoinGecko logo the proxy names (logoUri), shrunk to 16x16 with
 * nearest neighbour, reduced to a small palette, cached in memory and on disk by mint. Fetches
 * only over https from CoinGecko image hosts, no redirects, short timeout, small size cap. The
 * widgets never fetch: they read only what is already cached ([warm] loads the disk cache).
 */
object LogoArt {
    const val GRID = 16
    private const val MAX_BYTES = 256 * 1024
    private const val TIMEOUT_MS = 4000

    /** Mint -> art. Compose reads it, so a logo that arrives swaps in once, same size, no layout change. */
    val marks = mutableStateMapOf<String, TokenMark>()
    private val failed = mutableSetOf<String>()

    /** https only, and only CoinGecko's image hosts (e.g. coin-images.coingecko.com, assets.coingecko.com). */
    fun allowed(url: String?): Boolean {
        val u = runCatching { URI(url ?: return false) }.getOrNull() ?: return false
        val host = u.host?.lowercase() ?: return false
        return u.scheme == "https" && u.userInfo == null && (host == "coingecko.com" || host.endsWith(".coingecko.com"))
    }

    /** Nearest-neighbour shrink to [GRID]x[GRID] (no smoothing). Input is ARGB, row-major. */
    fun shrink(argb: IntArray, w: Int, h: Int, grid: Int = GRID): IntArray = IntArray(grid * grid) { i ->
        val gx = i % grid; val gy = i / grid
        val sx = ((gx + 0.5f) * w / grid).toInt().coerceIn(0, w - 1)
        val sy = ((gy + 0.5f) * h / grid).toInt().coerceIn(0, h - 1)
        argb[sy * w + sx]
    }

    /** Limited palette: each channel to 4 levels (64 colours); mostly transparent pixels stay transparent. */
    fun quantize(argb: Int): Int {
        if ((argb ushr 24) < 128) return 0
        fun q(c: Int) = ((c + 42) / 85).coerceIn(0, 3) * 85
        return (0xFF shl 24) or (q((argb shr 16) and 0xFF) shl 16) or (q((argb shr 8) and 0xFF) shl 8) or q(argb and 0xFF)
    }

    /** Pixels (already GRID x GRID) to a mark: horizontal runs of one colour become one rect. */
    fun toMark(px: IntArray, grid: Int = GRID): TokenMark? {
        val q = IntArray(px.size) { quantize(px[it]) }
        if (q.count { it != 0 } < grid * grid / 8) return null // nearly empty: keep the generated mark
        val rects = ArrayList<R>()
        for (y in 0 until grid) {
            var x = 0
            while (x < grid) {
                val c = q[y * grid + x]
                if (c == 0) { x++; continue }
                var e = x + 1
                while (e < grid && q[y * grid + e] == c) e++
                rects += R(x, y, e - x, 1, c); x = e
            }
        }
        val tint = q.filter { it != 0 }.groupingBy { it }.eachCount().maxByOrNull { it.value }!!.key
        return TokenMark(rects, tint, grid)
    }

    private fun dir(context: Context) = File(context.filesDir, "logos").apply { mkdirs() }
    private fun file(context: Context, mint: String) = File(dir(context), mint.filter { it.isLetterOrDigit() } + ".px")

    /** Disk cache only (widgets and cold starts): never touches the network. */
    fun warm(context: Context) {
        dir(context).listFiles()?.forEach { f ->
            val mint = f.name.removeSuffix(".px")
            if (mint in marks) return@forEach
            runCatching { f.readText().split(',').map { it.toLong(16).toInt() }.toIntArray() }.getOrNull()
                ?.takeIf { it.size == GRID * GRID }?.let { toMark(it) }?.let { marks[mint] = it }
        }
    }

    /** Fetch any missing logos (off the main thread). Failures fall back to the generated mark for this run. */
    suspend fun prefetch(context: Context, tokens: List<Pair<String, String?>>) = withContext(Dispatchers.IO) {
        warm(context)
        for ((mint, uri) in tokens) {
            if (mint in marks || mint in failed || !allowed(uri)) continue
            val px = runCatching { download(uri!!) }.getOrNull()
            val mark = px?.let { toMark(it) }
            if (px == null || mark == null) { failed += mint; continue }
            runCatching { file(context, mint).writeText(px.joinToString(",") { Integer.toHexString(it) }) }
            marks[mint] = mark
        }
    }

    private fun download(uri: String): IntArray? {
        val c = URL(uri).openConnection() as HttpURLConnection
        c.instanceFollowRedirects = false
        c.connectTimeout = TIMEOUT_MS; c.readTimeout = TIMEOUT_MS
        try {
            if (c.responseCode != 200 || !allowed(c.url.toString())) return null
            if (c.contentLengthLong > MAX_BYTES) return null
            val bytes = c.inputStream.use { s ->
                val buf = java.io.ByteArrayOutputStream(); val chunk = ByteArray(8192); var n: Int
                while (s.read(chunk).also { n = it } > 0) { buf.write(chunk, 0, n); if (buf.size() > MAX_BYTES) return null }
                buf.toByteArray()
            }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val all = IntArray(bmp.width * bmp.height).also { bmp.getPixels(it, 0, bmp.width, 0, 0, bmp.width, bmp.height) }
            return shrink(all, bmp.width, bmp.height)
        } finally { c.disconnect() }
    }
}
