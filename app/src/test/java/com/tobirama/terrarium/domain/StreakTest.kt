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

    @Test fun aMissedDayEndsTheRunButBestIsKept() {
        // Dec 9-13 checked in, Dec 8 missed, Dec 5-7 checked in: current 5, best 5.
        val s = StreakRules.summarize(days(1, 2, 3, 4, 5, 7, 8, 9), today)
        assertEquals(5, s.current); assertEquals(5, s.best)
        assertEquals(DayKind.MISSED, StreakRules.kindOf(today.minusDays(6), today, s, days(1, 2, 3, 4, 5, 7, 8, 9)))
        assertEquals(DayKind.TODAY_PENDING, StreakRules.kindOf(today, today, s, days(1, 2, 3, 4, 5, 7, 8, 9)))
    }

    @Test fun bestSurvivesABrokenRun() {
        val s = StreakRules.summarize(days(10, 11, 12, 13, 14, 15, 16, 1), today)
        assertEquals(1, s.current); assertEquals(7, s.best)
    }

    @Test fun twoMissedDaysBreakTheRun() {
        val s = StreakRules.summarize(days(3, 4, 5), today)
        assertEquals(0, s.current); assertEquals(3, s.best)
    }

    @Test fun yesterdayMissedEndsTheRunWhileTodayIsOpen() {
        val s = StreakRules.summarize(days(2, 3), today)
        assertEquals(0, s.current); assertEquals(2, s.best)
    }

    @Test fun longRunCountsEveryDay() {
        val s = StreakRules.summarize((0L..20L).map { today.minusDays(it) }.toSet(), today)
        assertEquals(21, s.current); assertEquals(21, s.best)
        assertEquals(Reward.CROWN, s.next)
    }

    @Test fun savedRecordsStillLoad() {
        // The stored format (check-in dates as ISO strings) is unchanged by removing freezes.
        val rec = com.tobirama.terrarium.data.StreakRecord(checkIns = listOf("2026-12-12", "2026-12-13"))
        val s = StreakRules.summarize(rec.dates, today)
        assertEquals(2, s.current)
    }

    @Test fun messageIsAFreeSignedMessage() {
        val m = StreakRules.message("Wa11et", today, 6)
        assertTrue(m.contains("2026-12-14")); assertTrue(m.contains("not a transaction"))
    }

    @Test fun weekRowIsTheCalendarWeekMondayToSunday() {
        // Tue Dec 15 2026: Mon 14 .. Sun 20, later days still to come.
        val tue = LocalDate.of(2026, 12, 15)
        val week = StreakRules.weekOf(tue)
        assertEquals(LocalDate.of(2026, 12, 14), week.first())
        assertEquals(LocalDate.of(2026, 12, 20), week.last())
        assertEquals(7, week.size)
        val s = StreakRules.summarize(setOf(tue.minusDays(1)), tue)
        assertEquals(DayKind.FUTURE, StreakRules.kindOf(week.last(), tue, s, emptySet()))
        // Monday and Sunday land at the ends of their own week.
        assertEquals(listOf(LocalDate.of(2026, 12, 14)), StreakRules.weekOf(LocalDate.of(2026, 12, 14)).take(1))
        assertEquals(LocalDate.of(2026, 12, 14), StreakRules.weekOf(LocalDate.of(2026, 12, 20)).first())
    }
}
