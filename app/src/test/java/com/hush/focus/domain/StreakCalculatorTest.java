package com.hush.focus.domain;

import org.junit.Test;

import java.time.LocalDate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Tests for streak calculator behavior.
 */
public class StreakCalculatorTest {

    private final LocalDate today = LocalDate.of(2026, 12, 7);



    /**
     * Tests consecutive day increments.
     */
    @Test
    public void consecutiveDayIncrements() {
        StreakResult result = StreakCalculator.applyQualifiedDay(
                3,
                5,
                1,
                today.minusDays(1).toString(),
                today
        );
        assertEquals(4, result.getStreak());
        assertEquals(5, result.getBestStreak());
        assertEquals(1, result.getFreezes());
        assertFalse(result.getFreezeEarned());
        assertEquals(today.toString(), result.getLastStreakDate());
    }



    /**
     * Tests same day does nothing.
     */
    @Test
    public void sameDayDoesNothing() {
        StreakResult result = StreakCalculator.applyQualifiedDay(
                6,
                6,
                0,
                today.toString(),
                today
        );
        assertEquals(6, result.getStreak());
        assertEquals(6, result.getBestStreak());
        assertEquals(0, result.getFreezes());
        assertFalse(result.getFreezeEarned());
    }



    /**
     * Tests missed one day with freeze continues.
     */
    @Test
    public void missedOneDayWithFreezeContinues() {
        StreakResult result = StreakCalculator.applyQualifiedDay(
                5,
                8,
                1,
                today.minusDays(2).toString(),
                today
        );
        assertEquals(6, result.getStreak());
        assertEquals(8, result.getBestStreak());
        assertEquals(0, result.getFreezes());
        assertFalse(result.getFreezeEarned());
    }



    /**
     * Tests missed one day without freeze resets.
     */
    @Test
    public void missedOneDayWithoutFreezeResets() {
        StreakResult result = StreakCalculator.applyQualifiedDay(
                10,
                12,
                0,
                today.minusDays(2).toString(),
                today
        );
        assertEquals(1, result.getStreak());
        assertEquals(12, result.getBestStreak());
        assertEquals(0, result.getFreezes());
        assertFalse(result.getFreezeEarned());
    }



    /**
     * Tests older date resets even with freezes.
     */
    @Test
    public void olderDateResetsEvenWithFreezes() {
        StreakResult result = StreakCalculator.applyQualifiedDay(
                10,
                10,
                2,
                today.minusDays(3).toString(),
                today
        );
        assertEquals(1, result.getStreak());
        assertEquals(2, result.getFreezes());
    }



    /**
     * Tests seven day streak earns freeze.
     */
    @Test
    public void sevenDayStreakEarnsFreeze() {
        StreakResult result = StreakCalculator.applyQualifiedDay(
                6,
                6,
                0,
                today.minusDays(1).toString(),
                today
        );
        assertEquals(7, result.getStreak());
        assertEquals(1, result.getFreezes());
        assertTrue(result.getFreezeEarned());
    }



    /**
     * Tests freeze earned after consuming freeze still applies.
     */
    @Test
    public void freezeEarnedAfterConsumingFreezeStillApplies() {
        StreakResult result = StreakCalculator.applyQualifiedDay(
                6,
                6,
                1,
                today.minusDays(2).toString(),
                today
        );
        assertEquals(7, result.getStreak());
        assertEquals(1, result.getFreezes());
        assertTrue(result.getFreezeEarned());
    }



    /**
     * Tests freezes are capped at two.
     */
    @Test
    public void freezesAreCappedAtTwo() {
        StreakResult result = StreakCalculator.applyQualifiedDay(
                6,
                6,
                2,
                today.minusDays(1).toString(),
                today
        );
        assertEquals(7, result.getStreak());
        assertEquals(2, result.getFreezes());
        assertFalse(result.getFreezeEarned());
    }



    /**
     * Tests null or invalid date starts fresh.
     */
    @Test
    public void nullOrInvalidDateStartsFresh() {
        StreakResult fromNull = StreakCalculator.applyQualifiedDay(
                4,
                4,
                1,
                null,
                today
        );
        assertEquals(1, fromNull.getStreak());

        StreakResult fromInvalid = StreakCalculator.applyQualifiedDay(
                4,
                4,
                1,
                "not-a-date",
                today
        );
        assertEquals(1, fromInvalid.getStreak());
        assertEquals(today.toString(), fromInvalid.getLastStreakDate());
    }



    /**
     * Tests best streak updates when exceeded.
     */
    @Test
    public void bestStreakUpdatesWhenExceeded() {
        StreakResult result = StreakCalculator.applyQualifiedDay(
                8,
                8,
                0,
                today.minusDays(1).toString(),
                today
        );
        assertEquals(9, result.getStreak());
        assertEquals(9, result.getBestStreak());
    }
}
