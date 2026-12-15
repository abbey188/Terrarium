package com.tobirama.terrarium.domain

import com.tobirama.terrarium.data.EventType
import com.tobirama.terrarium.data.PortfolioSnapshot
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

enum class Mood(val label: String) {
    ECSTATIC("Ecstatic"), THRIVING("Thriving"), RELIEVED("Relieved"), CONTENT("Content"),
    SHRUG("Shrug"), WORRIED("Worried"), SAD("Sad"),
}

enum class Health(val label: String) { GLOWING("Glowing"), HEALTHY("Healthy"), QUEASY("Queasy"), SICK("Sick") }

enum class Energy(val label: String) { SLEEPY("Sleepy"), CALM("Calm"), WIRED("Wired") }

enum class Moment(val label: String) { CHEER("Cheer"), FED("Fed"), SNEEZE("Sneeze"), CURIOUS("Curious") }

data class CreatureState(
    val mood: Mood,
    val health: Health,
    val energy: Energy,
    val moment: Moment? = null,
)

object CreatureRules {
    /** Energy thresholds on 14-day volatility (stdev of daily returns, %): Sleepy below LOW at night, Wired above HIGH. */
    const val VOL_LOW = 2.5
    /** Daily volatility (%) above which the creature is Wired. Plain SOL runs around 5-6%. */
    const val VOL_HIGH = 7.0
    const val RISK_SICK = 0.15
    const val GT_WEED = 50
    const val GT_GLOW = 80
    /** Holdings under this share of the wallet do not block Glowing (dust). They still count as risk. */
    const val GLOW_MIN_SHARE = 0.01
    val MOMENT_LENGTH: Duration = Duration.ofSeconds(3)

    fun mood(change24h: Double, change7d: Double, newHigh7d: Boolean): Mood = when {
        change24h >= 8.0 || newHigh7d -> Mood.ECSTATIC
        change24h >= 1.0 && change7d < -3.0 -> Mood.RELIEVED
        change24h >= 1.0 -> Mood.THRIVING
        change24h > -1.0 -> Mood.CONTENT
        change24h > -5.0 && change7d > 3.0 -> Mood.SHRUG
        change24h > -5.0 -> Mood.WORRIED
        else -> Mood.SAD
    }

    private fun flagged(t: com.tobirama.terrarium.data.TokenHolding) =
        (t.gtScore != null && t.gtScore < GT_WEED) || t.risky || t.isHoneypot || t.hasFreezeAuthority

    /** Share of wallet value (0..1) in flagged tokens: GT Score under 50, honeypot or freeze authority. */
    fun riskShare(snapshot: PortfolioSnapshot): Double {
        val holdings = snapshot.tokens.filter { it.valueUsd > 0 }
        val total = holdings.sumOf { it.valueUsd }
        return if (total > 0) holdings.filter(::flagged).sumOf { it.valueUsd } / total else 0.0
    }

    fun health(snapshot: PortfolioSnapshot): Health {
        val holdings = snapshot.tokens.filter { it.valueUsd > 0 }
        if (holdings.isEmpty()) return Health.HEALTHY
        val flagged = holdings.filter(::flagged)
        val riskShare = riskShare(snapshot)
        return when {
            riskShare >= RISK_SICK || flagged.any { it.isHoneypot } -> Health.SICK
            riskShare > 0.0 -> Health.QUEASY
            holdings.filter { it.valueUsd / holdings.sumOf { h -> h.valueUsd } >= GLOW_MIN_SHARE }
                .all { it.gtScore != null && it.gtScore >= GT_GLOW } -> Health.GLOWING
            else -> Health.HEALTHY
        }
    }

    fun energy(volatility14d: Double?, night: Boolean): Energy = when {
        volatility14d == null -> if (night) Energy.SLEEPY else Energy.CALM
        volatility14d > VOL_HIGH -> Energy.WIRED
        volatility14d < VOL_LOW && night -> Energy.SLEEPY
        else -> Energy.CALM
    }

    fun moment(snapshot: PortfolioSnapshot, now: Instant): Moment? {
        val live = snapshot.events
            .mapNotNull { e -> runCatching { Instant.parse(e.at) }.getOrNull()?.let { it to e.type } }
            .filter { (at, _) -> !now.isBefore(at) && Duration.between(at, now) < MOMENT_LENGTH }
            .maxByOrNull { it.first } ?: return null
        return when (live.second) {
            EventType.NEW_HIGH -> Moment.CHEER
            EventType.DEPOSIT -> Moment.FED
            EventType.NEW_WEED -> Moment.SNEEZE
            EventType.NEW_SEED -> Moment.CURIOUS
        }
    }
}

/** Pure: the creature's layers for this snapshot at [now]. Night follows the phone clock in [zone]. */
fun creatureOf(
    snapshot: PortfolioSnapshot,
    now: Instant,
    zone: ZoneId = ZoneId.systemDefault(),
): CreatureState {
    val hour = now.atZone(zone).hour
    val night = hour < 6 || hour >= 18
    return CreatureState(
        mood = CreatureRules.mood(snapshot.change24hPct, snapshot.change7dPct, snapshot.newHigh7d),
        health = CreatureRules.health(snapshot),
        energy = CreatureRules.energy(snapshot.volatility14d, night),
        moment = CreatureRules.moment(snapshot, now),
    )
}
