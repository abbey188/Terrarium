package com.tobirama.terrarium.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StreakTest {
    private val today = LocalDate.of(2026, 12, 14)
    private fun days(vararg back: Long) = back.map { today.minusDays(it) }.toSet()

    @Test fun emptyIsZero() {
        val s = StreakRules.summarize(emptySet(), today)
        assertEquals(0, s.current); assertEquals(0, s.best); assertEquals(Reward.STARS, s.next)
    }

    @Test fun openTodayKeepsYesterdaysRun() {
        val s = StreakRules.summarize(days(1, 2, 3, 4, 5), today)
        assertEquals(5, s.current); assertFalse(s.checkedInToday)
        val after = StreakRules.summarize(days(0, 1, 2, 3, 4, 5), today)
        assertEquals(6, after.current); assertTrue(after.checkedInToday)
    }

    @Test fun specSampleFreezeCoversOneMissedDay() {
        // Dec 9-13 checked in, Dec 8 saved by a freeze, Dec 7 checked in: 6 check-in days.
        val s = StreakRules.summarize(days(1, 2, 3, 4, 5, 7), today)
        assertEquals(6, s.current)
        assertTrue(today.minusDays(6) in s.frozen)
        assertEquals(DayKind.FREEZE, StreakRules.kindOf(today.minusDays(6), today, s, days(1, 2, 3, 4, 5, 7)))
        assertEquals(DayKind.TODAY_PENDING, StreakRules.kindOf(today, today, s, days(1, 2, 3, 4, 5, 7)))
    }

    @Test fun twoMissedDaysBreakTheRun() {
        val s = StreakRules.summarize(days(3, 4, 5), today)
        assertEquals(0, s.current); assertEquals(3, s.best)
    }

    @Test fun yesterdayMissedUsesFreezeWhileTodayIsOpen() {
        val s = StreakRules.summarize(days(2, 3), today)
        assertEquals(2, s.current)
        assertEquals(0, s.freezesLeft)
    }

    @Test fun freezesEarnedEverySevenDaysCappedAtTwo() {
        val s = StreakRules.summarize((0L..20L).map { today.minusDays(it) }.toSet(), today)
        assertEquals(21, s.current); assertEquals(StreakRules.MAX_FREEZES, s.freezesLeft)
        assertEquals(Reward.CROWN, s.next)
    }

    @Test fun messageIsAFreeSignedMessage() {
        val m = StreakRules.message("Wa11et", today, 6)
        assertTrue(m.contains("2026-12-14")); assertTrue(m.contains("not a transaction"))
    }
}
