package com.hush.focus.domain.javaport;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class PenaltyCalculatorTest {

    @Test
    public void nonPositiveStrikeHasNoPenalty() {
        assertEquals(0, PenaltyCalculator.penaltySeconds(0, false));
        assertEquals(0, PenaltyCalculator.penaltySeconds(-3, true));
    }

    @Test
    public void gentleGrowsLinearly() {
        assertEquals(30, PenaltyCalculator.penaltySeconds(1, false));
        assertEquals(60, PenaltyCalculator.penaltySeconds(2, false));
        assertEquals(90, PenaltyCalculator.penaltySeconds(3, false));
        assertEquals(150, PenaltyCalculator.penaltySeconds(5, false));
    }

    @Test
    public void strictDoubles() {
        assertEquals(30, PenaltyCalculator.penaltySeconds(1, true));
        assertEquals(60, PenaltyCalculator.penaltySeconds(2, true));
        assertEquals(120, PenaltyCalculator.penaltySeconds(3, true));
        assertEquals(240, PenaltyCalculator.penaltySeconds(4, true));
    }

    @Test
    public void respectsCap() {
        assertEquals(300, PenaltyCalculator.penaltySeconds(5, true));
        assertEquals(300, PenaltyCalculator.penaltySeconds(50, true));
        assertEquals(120, PenaltyCalculator.penaltySeconds(10, false, 30, 120));
    }

    @Test
    public void supportsCustomBase() {
        assertEquals(10, PenaltyCalculator.penaltySeconds(1, false, 10));
        assertEquals(40, PenaltyCalculator.penaltySeconds(2, true, 20));
    }
}
