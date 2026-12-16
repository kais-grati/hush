package com.hush.focus.domain;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Tests for xp calculator behavior.
 */
public class XpCalculatorTest {



    /**
     * Tests base rate is ten per minute.
     */
    @Test
    public void baseRateIsTenPerMinute() {
        assertEquals(250L, XpCalculator.xpEarned(25 * 60L, 0));
        assertEquals(600L, XpCalculator.xpEarned(60 * 60L, 0));
    }



    /**
     * Tests clean streak bonus caps at double.
     */
    @Test
    public void cleanStreakBonusCapsAtDouble() {
        assertEquals(275L, XpCalculator.xpEarned(25 * 60L, 1));
        assertEquals(500L, XpCalculator.xpEarned(25 * 60L, 10));
        assertEquals(500L, XpCalculator.xpEarned(25 * 60L, 50));
    }



    /**
     * Tests floors partial xp.
     */
    @Test
    public void floorsPartialXp() {
        assertEquals(9L, XpCalculator.xpEarned(59, 0));
        assertEquals(0L, XpCalculator.xpEarned(5, 0));
        assertEquals(11L, XpCalculator.xpEarned(60, 1));
    }



    /**
     * Tests negative inputs are safe.
     */
    @Test
    public void negativeInputsAreSafe() {
        assertEquals(250L, XpCalculator.xpEarned(25 * 60L, -4));
        assertEquals(0L, XpCalculator.xpEarned(-100, 3));
    }
}
