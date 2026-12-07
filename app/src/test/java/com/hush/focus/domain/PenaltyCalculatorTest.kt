package com.hush.focus.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PenaltyCalculatorTest {

    @Test
    fun nonPositiveStrikeHasNoPenalty() {
        assertEquals(0, PenaltyCalculator.penaltySeconds(0, strict = false))
        assertEquals(0, PenaltyCalculator.penaltySeconds(-3, strict = true))
    }

    @Test
    fun gentleGrowsLinearly() {
        assertEquals(30, PenaltyCalculator.penaltySeconds(1, strict = false))
        assertEquals(60, PenaltyCalculator.penaltySeconds(2, strict = false))
        assertEquals(90, PenaltyCalculator.penaltySeconds(3, strict = false))
        assertEquals(150, PenaltyCalculator.penaltySeconds(5, strict = false))
    }

    @Test
    fun strictDoubles() {
        assertEquals(30, PenaltyCalculator.penaltySeconds(1, strict = true))
        assertEquals(60, PenaltyCalculator.penaltySeconds(2, strict = true))
        assertEquals(120, PenaltyCalculator.penaltySeconds(3, strict = true))
        assertEquals(240, PenaltyCalculator.penaltySeconds(4, strict = true))
    }

    @Test
    fun respectsCap() {
        assertEquals(300, PenaltyCalculator.penaltySeconds(5, strict = true))
        assertEquals(300, PenaltyCalculator.penaltySeconds(50, strict = true))
        assertEquals(120, PenaltyCalculator.penaltySeconds(10, strict = false, cap = 120))
    }

    @Test
    fun supportsCustomBase() {
        assertEquals(10, PenaltyCalculator.penaltySeconds(1, strict = false, base = 10))
        assertEquals(40, PenaltyCalculator.penaltySeconds(2, strict = true, base = 20))
    }
}
