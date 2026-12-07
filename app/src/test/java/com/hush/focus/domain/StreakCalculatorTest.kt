package com.hush.focus.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreakCalculatorTest {

    private val today = LocalDate.of(2026, 12, 7)

    @Test
    fun consecutiveDayIncrements() {
        val result = StreakCalculator.applyQualifiedDay(
            currentStreak = 3,
            bestStreak = 5,
            freezes = 1,
            lastStreakDate = today.minusDays(1).toString(),
            today = today
        )
        assertEquals(4, result.streak)
        assertEquals(5, result.bestStreak)
        assertEquals(1, result.freezes)
        assertFalse(result.freezeEarned)
        assertEquals(today.toString(), result.lastStreakDate)
    }

    @Test
    fun sameDayDoesNothing() {
        val result = StreakCalculator.applyQualifiedDay(
            currentStreak = 6,
            bestStreak = 6,
            freezes = 0,
            lastStreakDate = today.toString(),
            today = today
        )
        assertEquals(6, result.streak)
        assertEquals(6, result.bestStreak)
        assertEquals(0, result.freezes)
        assertFalse(result.freezeEarned)
    }

    @Test
    fun missedOneDayWithFreezeContinues() {
        val result = StreakCalculator.applyQualifiedDay(
            currentStreak = 5,
            bestStreak = 8,
            freezes = 1,
            lastStreakDate = today.minusDays(2).toString(),
            today = today
        )
        assertEquals(6, result.streak)
        assertEquals(8, result.bestStreak)
        assertEquals(0, result.freezes)
        assertFalse(result.freezeEarned)
    }

    @Test
    fun missedOneDayWithoutFreezeResets() {
        val result = StreakCalculator.applyQualifiedDay(
            currentStreak = 10,
            bestStreak = 12,
            freezes = 0,
            lastStreakDate = today.minusDays(2).toString(),
            today = today
        )
        assertEquals(1, result.streak)
        assertEquals(12, result.bestStreak)
        assertEquals(0, result.freezes)
        assertFalse(result.freezeEarned)
    }

    @Test
    fun olderDateResetsEvenWithFreezes() {
        val result = StreakCalculator.applyQualifiedDay(
            currentStreak = 10,
            bestStreak = 10,
            freezes = 2,
            lastStreakDate = today.minusDays(3).toString(),
            today = today
        )
        assertEquals(1, result.streak)
        assertEquals(2, result.freezes)
    }

    @Test
    fun sevenDayStreakEarnsFreeze() {
        val result = StreakCalculator.applyQualifiedDay(
            currentStreak = 6,
            bestStreak = 6,
            freezes = 0,
            lastStreakDate = today.minusDays(1).toString(),
            today = today
        )
        assertEquals(7, result.streak)
        assertEquals(1, result.freezes)
        assertTrue(result.freezeEarned)
    }

    @Test
    fun freezeEarnedAfterConsumingFreezeStillApplies() {
        val result = StreakCalculator.applyQualifiedDay(
            currentStreak = 6,
            bestStreak = 6,
            freezes = 1,
            lastStreakDate = today.minusDays(2).toString(),
            today = today
        )
        assertEquals(7, result.streak)
        assertEquals(1, result.freezes)
        assertTrue(result.freezeEarned)
    }

    @Test
    fun freezesAreCappedAtTwo() {
        val result = StreakCalculator.applyQualifiedDay(
            currentStreak = 6,
            bestStreak = 6,
            freezes = 2,
            lastStreakDate = today.minusDays(1).toString(),
            today = today
        )
        assertEquals(7, result.streak)
        assertEquals(2, result.freezes)
        assertFalse(result.freezeEarned)
    }

    @Test
    fun nullOrInvalidDateStartsFresh() {
        val fromNull = StreakCalculator.applyQualifiedDay(
            currentStreak = 4,
            bestStreak = 4,
            freezes = 1,
            lastStreakDate = null,
            today = today
        )
        assertEquals(1, fromNull.streak)

        val fromInvalid = StreakCalculator.applyQualifiedDay(
            currentStreak = 4,
            bestStreak = 4,
            freezes = 1,
            lastStreakDate = "not-a-date",
            today = today
        )
        assertEquals(1, fromInvalid.streak)
        assertEquals(today.toString(), fromInvalid.lastStreakDate)
    }

    @Test
    fun bestStreakUpdatesWhenExceeded() {
        val result = StreakCalculator.applyQualifiedDay(
            currentStreak = 8,
            bestStreak = 8,
            freezes = 0,
            lastStreakDate = today.minusDays(1).toString(),
            today = today
        )
        assertEquals(9, result.streak)
        assertEquals(9, result.bestStreak)
    }
}
