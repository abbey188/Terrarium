package com.tobirama.terrarium.ui.pixel

import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.roundToInt

/**
 * Target for pixel art drawn from rect tables. Coordinates are logical art pixels; the sink maps
 * them to device pixels and snaps edges so adjacent rects never show seams. The Compose sink draws
 * the app; the Bitmap sink (android.graphics.Canvas) draws the widget from the same tables.
 */
interface PixelSink {
    /** ARGB colour, extra [alpha] multiplies the colour's own alpha. */
    fun rect(x: Float, y: Float, w: Float, h: Float, argb: Int, alpha: Float = 1f)
    fun rotated(degrees: Float, pivotX: Float, pivotY: Float, block: PixelSink.() -> Unit)

    fun rect(x: Int, y: Int, w: Int, h: Int, argb: Int, alpha: Float = 1f) =
        rect(x.toFloat(), y.toFloat(), w.toFloat(), h.toFloat(), argb, alpha)
}

/** Shifts everything drawn through it by (dx, dy) logical pixels. */
class OffsetSink(private val base: PixelSink, private val dx: Float, private val dy: Float) : PixelSink {
    override fun rect(x: Float, y: Float, w: Float, h: Float, argb: Int, alpha: Float) =
        base.rect(x + dx, y + dy, w, h, argb, alpha)

    override fun rotated(degrees: Float, pivotX: Float, pivotY: Float, block: PixelSink.() -> Unit) =
        base.rotated(degrees, pivotX + dx, pivotY + dy) { OffsetSink(this, dx, dy).block() }
}

fun PixelSink.offset(dx: Float, dy: Float): PixelSink = if (dx == 0f && dy == 0f) this else OffsetSink(this, dx, dy)

/** Scales everything drawn through it by [s] (e.g. the creature at 2/3 size in the widget scenes). */
class ScaledSink(private val base: PixelSink, private val s: Float) : PixelSink {
    override fun rect(x: Float, y: Float, w: Float, h: Float, argb: Int, alpha: Float) =
        base.rect(x * s, y * s, w * s, h * s, argb, alpha)

    override fun rotated(degrees: Float, pivotX: Float, pivotY: Float, block: PixelSink.() -> Unit) =
        base.rotated(degrees, pivotX * s, pivotY * s) { ScaledSink(this, s).block() }
}

fun PixelSink.scaled(s: Float): PixelSink = if (s == 1f) this else ScaledSink(this, s)

private fun withAlpha(argb: Int, alpha: Float): Int {
    if (alpha >= 1f) return argb
    val a = ((argb ushr 24) * alpha.coerceIn(0f, 1f)).roundToInt()
    return (a shl 24) or (argb and 0xFFFFFF)
}

class ComposeSink(
    private val scope: DrawScope,
    private val scale: Float,
    private val originX: Float = 0f,
    private val originY: Float = 0f,
) : PixelSink {
    override fun rect(x: Float, y: Float, w: Float, h: Float, argb: Int, alpha: Float) {
        if (alpha <= 0f || w <= 0f || h <= 0f) return
        val l = (originX + x * scale).roundToInt().toFloat()
        val t = (originY + y * scale).roundToInt().toFloat()
        val r = (originX + (x + w) * scale).roundToInt().toFloat()
        val b = (originY + (y + h) * scale).roundToInt().toFloat()
        if (r <= l || b <= t) return
        scope.drawRect(Color(withAlpha(argb, alpha)), Offset(l, t), Size(r - l, b - t))
    }

    override fun rotated(degrees: Float, pivotX: Float, pivotY: Float, block: PixelSink.() -> Unit) {
        if (degrees == 0f) return block()
        scope.rotate(degrees, Offset(originX + pivotX * scale, originY + pivotY * scale)) { this@ComposeSink.block() }
    }
}

class BitmapSink(
    private val canvas: android.graphics.Canvas,
    private val scale: Float,
    private val originX: Float = 0f,
    private val originY: Float = 0f,
) : PixelSink {
    private val paint = Paint().apply { isAntiAlias = false; style = Paint.Style.FILL }

    override fun rect(x: Float, y: Float, w: Float, h: Float, argb: Int, alpha: Float) {
        if (alpha <= 0f || w <= 0f || h <= 0f) return
        paint.color = withAlpha(argb, alpha)
        canvas.drawRect(
            (originX + x * scale).roundToInt().toFloat(), (originY + y * scale).roundToInt().toFloat(),
            (originX + (x + w) * scale).roundToInt().toFloat(), (originY + (y + h) * scale).roundToInt().toFloat(), paint,
        )
    }

    override fun rotated(degrees: Float, pivotX: Float, pivotY: Float, block: PixelSink.() -> Unit) {
        if (degrees == 0f) return block()
        canvas.save()
        canvas.rotate(degrees, originX + pivotX * scale, originY + pivotY * scale)
        block()
        canvas.restore()
    }
}

/** Hex helper so tables read like the design boards: px(0xFF7F77DD). */
@Suppress("NOTHING_TO_INLINE")
inline fun px(argb: Long): Int = argb.toInt()

/** Stepped animation helpers. [t] is seconds on the shared frame clock. */
object Steps {
    /** Fraction 0..1 through a loop of [period] seconds, shifted by [delay] (negative = ahead, as in CSS). */
    fun frac(t: Float, period: Float, delay: Float = 0f): Float {
        val v = ((t - delay) / period) % 1f
        return if (v < 0) v + 1f else v
    }

    /** Quantise a 0..1 fraction to [n] steps (CSS steps(n, end)). */
    fun step(f: Float, n: Int): Float = kotlin.math.floor(f * n) / n
}
