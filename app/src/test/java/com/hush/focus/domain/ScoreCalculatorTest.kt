package com.hush.focus.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ScoreCalculatorTest {

    @Test
    fun perfectSession() {
        assertEquals(100, ScoreCalculator.score(600, 0, 0))
        assertEquals(100, ScoreCalculator.score(60, 0, 0))
    }

    @Test
    fun allAwayScoresZero() {
        assertEquals(0, ScoreCalculator.score(0, 600, 0))
    }

    @Test
    fun zeroTrackedTimeScoresZero() {
        assertEquals(0, ScoreCalculator.score(0, 0, 0))
        assertEquals(0, ScoreCalculator.score(-10, -10, 0))
    }

    @Test
    fun strikesSubtractTenEach() {
        assertEquals(90, ScoreCalculator.score(60, 0, 1))
        assertEquals(50, ScoreCalculator.score(60, 0, 5))
        assertEquals(0, ScoreCalculator.score(60, 0, 10))
    }

    @Test
    fun ratioAndRounding() {
        assertEquals(50, ScoreCalculator.score(1, 1, 0))
        assertEquals(33, ScoreCalculator.score(1, 2, 0))
        assertEquals(67, ScoreCalculator.score(2, 1, 0))
        assertEquals(51, ScoreCalculator.score(101, 99, 0))
    }

    @Test
    fun clampsToValidRange() {
        assertEquals(0, ScoreCalculator.score(1, 9, 20))
        assertEquals(100, ScoreCalculator.score(1, 0, -5))
    }
}
