package com.hush.focus.domain;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Tests for level curve behavior.
 */
public class LevelCurveTest {



    /**
     * Tests total xp thresholds.
     */
    @Test
    public void totalXpThresholds() {
        assertEquals(0L, LevelCurve.totalXpForLevel(0));
        assertEquals(0L, LevelCurve.totalXpForLevel(1));
        assertEquals(282L, LevelCurve.totalXpForLevel(2));
        assertEquals(519L, LevelCurve.totalXpForLevel(3));
        assertEquals(800L, LevelCurve.totalXpForLevel(4));
        assertEquals(1118L, LevelCurve.totalXpForLevel(5));
        assertEquals(3162L, LevelCurve.totalXpForLevel(10));
    }



    /**
     * Tests level boundaries.
     */
    @Test
    public void levelBoundaries() {
        assertEquals(1, LevelCurve.levelForXp(-1));
        assertEquals(1, LevelCurve.levelForXp(0));
        assertEquals(1, LevelCurve.levelForXp(281));
        assertEquals(2, LevelCurve.levelForXp(282));
        assertEquals(2, LevelCurve.levelForXp(283));
        assertEquals(2, LevelCurve.levelForXp(518));
        assertEquals(3, LevelCurve.levelForXp(519));
        assertEquals(3, LevelCurve.levelForXp(799));
        assertEquals(4, LevelCurve.levelForXp(800));
        assertEquals(4, LevelCurve.levelForXp(1117));
        assertEquals(5, LevelCurve.levelForXp(1118));
        assertEquals(9, LevelCurve.levelForXp(3161));
        assertEquals(10, LevelCurve.levelForXp(3162));
    }



    /**
     * Tests progress helpers.
     */
    @Test
    public void progressHelpers() {
        LevelCurve.LevelProgress progress = LevelCurve.progress(300);
        assertEquals(2, progress.getLevel());
        assertEquals(282L, progress.getCurrentThreshold());
        assertEquals(519L, progress.getNextThreshold());
        assertEquals(18L, progress.getXpIntoLevel());
        assertEquals(219L, progress.getXpForNextLevel());
        assertEquals(18f / 237f, progress.getFraction(), 0.00001f);

        assertEquals(0L, LevelCurve.xpIntoLevel(0));
        assertEquals(282L, LevelCurve.xpForNextLevel(0));
        assertEquals(237L, LevelCurve.xpForNextLevel(282));
    }



    /**
     * Tests thresholds are monotonic.
     */
    @Test
    public void thresholdsAreMonotonic() {
        long previous = -1L;
        for (int level = 1; level <= 200; level++) {
            long threshold = LevelCurve.totalXpForLevel(level);
            assertTrue(threshold > previous);
            previous = threshold;
        }
    }
}
