package com.hush.focus.domain;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Tests for score calculator behavior.
 */
public class ScoreCalculatorTest {



    /**
     * Tests perfect session.
     */
    @Test
    public void perfectSession() {
        assertEquals(100, ScoreCalculator.score(600, 0, 0));
        assertEquals(100, ScoreCalculator.score(60, 0, 0));
    }

    @Test
    public void allAwayScoresZero() {
        assertEquals(0, ScoreCalculator.score(0, 600, 0));
    }



    /**
     * Tests zero tracked time scores zero.
     */
    @Test
    public void zeroTrackedTimeScoresZero() {
        assertEquals(0, ScoreCalculator.score(0, 0, 0));
        assertEquals(0, ScoreCalculator.score(-10, -10, 0));
    }



    /**
     * Tests strikes subtract ten each.
     */
    @Test
    public void strikesSubtractTenEach() {
        assertEquals(90, ScoreCalculator.score(60, 0, 1));
        assertEquals(50, ScoreCalculator.score(60, 0, 5));
        assertEquals(0, ScoreCalculator.score(60, 0, 10));
    }



    /**
     * Tests ratio and rounding.
     */
    @Test
    public void ratioAndRounding() {
        assertEquals(50, ScoreCalculator.score(1, 1, 0));
        assertEquals(33, ScoreCalculator.score(1, 2, 0));
        assertEquals(67, ScoreCalculator.score(2, 1, 0));
        assertEquals(51, ScoreCalculator.score(101, 99, 0));
    }



    /**
     * Tests clamps to valid range.
     */
    @Test
    public void clampsToValidRange() {
        assertEquals(0, ScoreCalculator.score(1, 9, 20));
        assertEquals(100, ScoreCalculator.score(1, 0, -5));
    }
}
