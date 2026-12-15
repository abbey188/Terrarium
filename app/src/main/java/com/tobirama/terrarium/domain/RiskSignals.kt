package com.tobirama.terrarium.domain

import com.tobirama.terrarium.data.TokenDetail
import com.tobirama.terrarium.data.TokenHolding

/** GT Score verdict on the Token screen (board thresholds). A risk signal, not financial advice. */
enum class Verdict(val label: String) { HEALTHY("Healthy"), CAREFUL("Careful"), RISKY("Risky"), UNKNOWN("No score") }

enum class Level { GOOD, CAREFUL, BAD, UNKNOWN }

data class Signal(val label: String, val value: String, val level: Level)

object RiskSignals {
    const val HEALTHY_GT = 75
    const val CAREFUL_GT = 50
    const val DEEP_LIQ = 30_000_000.0
    const val OK_LIQ = 100_000.0
    const val TOP10_OK = 30.0
    const val TOP10_CAREFUL = 60.0

    fun verdict(gt: Int?, honeypot: Boolean = false): Verdict = when {
        honeypot -> Verdict.RISKY
        gt == null -> Verdict.UNKNOWN
        gt >= HEALTHY_GT -> Verdict.HEALTHY
        gt >= CAREFUL_GT -> Verdict.CAREFUL
        else -> Verdict.RISKY
    }

    fun liquidity(d: TokenDetail?): Signal {
        val l = d?.liquidityUsd ?: return Signal("Liquidity", "Unknown", Level.UNKNOWN)
        return when {
            l >= DEEP_LIQ -> Signal("Liquidity", "Deep · ${compactUsd(l)}", Level.GOOD)
            l >= OK_LIQ -> Signal("Liquidity", "OK · ${compactUsd(l)}", Level.GOOD)
            else -> Signal("Liquidity", "Low · ${compactUsd(l)}", Level.BAD)
        }
    }

    fun holders(d: TokenDetail?): Signal {
        val p = d?.top10Pct ?: return Signal("Top-10 holders", "Unknown", Level.UNKNOWN)
        val level = when { p < TOP10_OK -> Level.GOOD; p < TOP10_CAREFUL -> Level.CAREFUL; else -> Level.BAD }
        return Signal("Top-10 holders", "${p.toInt()}% of supply", level)
    }

    fun authorities(d: TokenDetail?, h: TokenHolding?): Signal {
        val mintActive = d?.mintRenounced == false
        val freezeActive = d?.freezeRenounced == false || h?.hasFreezeAuthority == true
        if (h?.isHoneypot == true) return Signal("Authorities", "Honeypot flagged", Level.BAD)
        if (d?.mintRenounced == null && d?.freezeRenounced == null && h?.hasFreezeAuthority != true) {
            return Signal("Authorities", "Unknown", Level.UNKNOWN)
        }
        return when {
            mintActive && freezeActive -> Signal("Authorities", "Mint and freeze active", Level.BAD)
            mintActive -> Signal("Authorities", "Mint not renounced", Level.BAD)
            freezeActive -> Signal("Authorities", "Freeze not renounced", Level.BAD)
            else -> Signal("Authorities", "Renounced", Level.GOOD)
        }
    }

    fun signals(d: TokenDetail?, h: TokenHolding?): List<Signal> = listOf(liquidity(d), holders(d), authorities(d, h))

    /** One line under the verdict, built from the signals (e.g. "Pools fine, big holders own a lot"). */
    fun summary(d: TokenDetail?, h: TokenHolding?): String {
        val liq = liquidity(d); val top = holders(d); val auth = authorities(d, h)
        if (listOf(liq, top, auth).all { it.level == Level.UNKNOWN }) return "Not enough data yet"
        val flags = buildList {
            if (auth.level == Level.BAD) add(
                when (auth.value) {
                    "Honeypot flagged" -> "may not be sellable"
                    "Mint not renounced", "Mint and freeze active" -> "owner can mint more"
                    else -> "owner can freeze tokens"
                },
            )
            if (top.level == Level.BAD) add("a few wallets own most")
            if (top.level == Level.CAREFUL) add("big holders own a lot")
        }
        val pools = when {
            liq.level == Level.BAD -> "Thin pools"
            liq.value.startsWith("Deep") && flags.isEmpty() -> "Deep liquidity"
            flags.isEmpty() -> "Healthy pools"
            else -> "Pools fine"
        }
        return if (flags.isEmpty()) "$pools, no red flags" else "$pools, ${flags.first()}"
    }

    /** $74.1B, $96M, $4.2K. */
    fun compactUsd(v: Double): String = "$" + compact(v)

    fun compact(v: Double): String {
        fun f(x: Double) = if (x >= 100) "%.0f".format(java.util.Locale.US, x) else "%.1f".format(java.util.Locale.US, x).removeSuffix(".0")
        return when {
            v >= 1e9 -> f(v / 1e9) + "B"
            v >= 1e6 -> f(v / 1e6) + "M"
            v >= 1e3 -> f(v / 1e3) + "K"
            else -> "%.0f".format(java.util.Locale.US, v)
        }
    }
}
