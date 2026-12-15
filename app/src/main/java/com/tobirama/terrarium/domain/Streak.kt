package com.tobirama.terrarium.domain

import java.time.LocalDate

/** What happened on a day of the streak calendar. */
enum class DayKind { DONE, FREEZE, MISSED, TODAY_PENDING, FUTURE }

/** Collection rewards unlocked by the best streak (board: Stars, Scarf, Glasses, Crown, Gold rim, Aura). */
enum class Reward(val days: Int, val title: String, val short: String) {
    STARS(3, "Stars", "stars"), SCARF(7, "Scarf", "scarf"), GLASSES(14, "Glasses", "glasses"),
    CROWN(30, "Crown", "crown"), GOLD_RIM(60, "Gold rim", "gold rim"), AURA(100, "Aura", "aura"),
}

data class StreakSummary(
    /** Consecutive days through today, or through yesterday while today is still open. */
    val current: Int,
    val best: Int,
    val checkedInToday: Boolean,
    val freezesLeft: Int,
    /** Days a freeze covered (a single missed day between check-ins). */
    val frozen: Set<LocalDate>,
    val next: Reward?,
)

/**
 * Pure streak rules. A check-in is a free signed message, one per day. A single missed day
 * between check-ins is covered by a freeze if one is left (it keeps the run alive but does not
 * count as a day) (you start with one and earn one
 * every 7 days of streak, holding at most 2). Nothing here ever nags: an open day just waits.
 */
object StreakRules {
    const val START_FREEZES = 1
    const val MAX_FREEZES = 2
    const val FREEZE_EVERY = 7

    fun summarize(checkIns: Set<LocalDate>, today: LocalDate): StreakSummary {
        val days = checkIns.filter { !it.isAfter(today) }.sorted()
        var freezes = START_FREEZES
        val frozen = mutableSetOf<LocalDate>()
        var run = 0
        var best = 0
        var prev: LocalDate? = null
        for (d in days) {
            run = when {
                prev == null -> 1
                d == prev.plusDays(1) -> run + 1
                d == prev.plusDays(2) && freezes > 0 -> { freezes--; frozen += prev.plusDays(1); run + 1 }
                else -> 1
            }
            if (run % FREEZE_EVERY == 0) freezes = minOf(MAX_FREEZES, freezes + 1)
            best = maxOf(best, run)
            prev = d
        }
        val last = prev
        val checkedToday = last == today
        // A run is alive if it reaches today or yesterday (today still open), or the day before
        // yesterday when a freeze can cover yesterday.
        val current = when {
            last == null -> 0
            last == today || last == today.minusDays(1) -> run
            last == today.minusDays(2) && freezes > 0 -> { frozen += today.minusDays(1); run }
            else -> 0
        }
        if (last == today.minusDays(2) && current > 0) freezes--
        best = maxOf(best, current)
        return StreakSummary(current, best, checkedToday, freezes, frozen, Reward.entries.firstOrNull { it.days > current })
    }

    /** The calendar week containing [today], Monday first, Sunday last. */
    fun weekOf(today: LocalDate): List<LocalDate> {
        val monday = today.minusDays((today.dayOfWeek.value - java.time.DayOfWeek.MONDAY.value).toLong())
        return (0L..6L).map { monday.plusDays(it) }
    }

    fun kindOf(day: LocalDate, today: LocalDate, s: StreakSummary, checkIns: Set<LocalDate>): DayKind = when {
        day.isAfter(today) -> DayKind.FUTURE
        day in checkIns -> DayKind.DONE
        day in s.frozen -> DayKind.FREEZE
        day == today -> DayKind.TODAY_PENDING
        else -> DayKind.MISSED
    }

    /** The message the wallet signs. Human-readable, dated, no transaction and no fee. */
    fun message(wallet: String, day: LocalDate, streakAfter: Int): String =
        "Terrarium daily check-in\nWallet: $wallet\nDate: $day\nStreak: $streakAfter ${if (streakAfter == 1) "day" else "days"}\n" +
            "This is a free signed message, not a transaction."
}

/**
 * The streak number Home and the widget may show. Null (shown as a dash) until the streak record
 * for the wallet on screen has loaded, so a default or another wallet's value never flashes up
 * while loading or offline. The streak is device data, so being offline never changes it.
 */
object StreakDisplay {
    fun value(shownWallet: String?, loadedWallet: String?, loaded: Boolean, current: Int): Int? =
        if (loaded && loadedWallet == shownWallet) current else null
}
