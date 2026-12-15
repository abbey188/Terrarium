package com.tobirama.terrarium.domain

import com.tobirama.terrarium.data.PortfolioSnapshot
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * What TalkBack says about the creature: its name, mood and health with the data behind each,
 * then energy and any one-shot moment. Pure, so the same words serve the app and the widget.
 */
object CreatureSpeech {
    private fun pct(v: Double) = String.format(Locale.US, "%.1f%%", abs(v))

    fun moodReason(m: Mood, s: PortfolioSnapshot): String = when (m) {
        Mood.ECSTATIC -> if (s.newHigh7d) "your wallet hit a new 7-day high" else "your wallet is up ${pct(s.change24hPct)} today"
        Mood.THRIVING -> "your wallet is up ${pct(s.change24hPct)} today"
        Mood.RELIEVED -> "up ${pct(s.change24hPct)} today after a down week"
        Mood.CONTENT -> "your wallet barely moved today"
        Mood.SHRUG -> "down ${pct(s.change24hPct)} today but still up this week"
        Mood.WORRIED -> "your wallet is down ${pct(s.change24hPct)} today"
        Mood.SAD -> "your wallet is down ${pct(s.change24hPct)} today"
    }

    fun healthReason(h: Health, s: PortfolioSnapshot): String {
        val riskShare = (CreatureRules.riskShare(s) * 100).roundToInt()
        return when (h) {
            Health.GLOWING -> "every holding over 1% of your wallet has a GT Score of 80 or more"
            Health.HEALTHY -> "no flagged tokens"
            Health.QUEASY -> "$riskShare% of your wallet is in risky tokens"
            Health.SICK -> "$riskShare% of your wallet is in risky tokens"
        }
    }

    private fun momentLine(v: Moment?, name: String): String? = when (v) {
        Moment.CHEER -> "$name is cheering for a new 7-day high."
        Moment.FED -> "$name is eating a seed: a deposit just landed."
        Moment.SNEEZE -> "$name sneezed: a token with a low GT Score arrived."
        Moment.CURIOUS -> "$name is curious about a new seed."
        null -> null
    }

    /** e.g. "Mochi is thriving: your wallet is up 3.2% today. Health: queasy, 2% of your wallet is in risky tokens. Energy: calm." */
    fun describe(name: String, c: CreatureState, s: PortfolioSnapshot?): String {
        val base = if (s == null) "$name is ${c.mood.label.lowercase()}. Health: ${c.health.label.lowercase()}. Energy: ${c.energy.label.lowercase()}."
        else "$name is ${c.mood.label.lowercase()}: ${moodReason(c.mood, s)}. " +
            "Health: ${c.health.label.lowercase()}, ${healthReason(c.health, s)}. Energy: ${c.energy.label.lowercase()}."
        return listOfNotNull(momentLine(c.moment, name), base).joinToString(" ")
    }
}
