package com.tobirama.terrarium.ui.home

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

private val sym = DecimalFormatSymbols(Locale.US)
private val grouped = DecimalFormat("#,##0", sym)
private val money2 = DecimalFormat("#,##0.00", sym)
private const val MINUS = "−"

enum class Currency(val symbol: String) { USD("$"), NGN("₦") }

/** Hero number split into symbol, whole and cents ("$", "1,240", ".50"); NGN has no cents. */
fun heroParts(usd: Double, cur: Currency, fx: Double): Triple<String, String, String> = when (cur) {
    Currency.USD -> {
        val s = money2.format(usd)
        Triple(cur.symbol, s.substringBefore('.'), "." + s.substringAfter('.'))
    }
    Currency.NGN -> Triple(cur.symbol, grouped.format((usd * fx).roundToLong()), "")
}

fun pct(v: Double, digits: Int = 1): String {
    val r = String.format(Locale.US, "%.${digits}f", abs(v))
    if (r.toDouble() == 0.0) return "$r%"
    return (if (v > 0) "+" else MINUS) + r + "%"
}

fun signedMoney(usd: Double, cur: Currency, fx: Double): String {
    val sign = if (usd >= 0) "+" else MINUS
    return when (cur) {
        Currency.USD -> sign + cur.symbol + money2.format(abs(usd))
        Currency.NGN -> sign + cur.symbol + grouped.format(abs(usd * fx).roundToLong())
    }
}

fun sharePct(share: Double): String =
    if (share > 0 && share < 0.005) "<1%" else "${(share * 100).roundToLong()}%"

/**
 * Token price: $152.40, $0.92 (list) or $0.920 (detail), $0.000021 (two significant digits under a cent).
 */
fun priceText(p: Double, detail: Boolean = false): String = when {
    p >= 1.0 -> "$" + money2.format(p)
    p >= 0.01 -> "$" + String.format(Locale.US, if (detail) "%.3f" else "%.2f", p)
    p <= 0.0 -> "$0"
    else -> "$" + java.math.BigDecimal(p).round(java.math.MathContext(2)).stripTrailingZeros().toPlainString()
}
