package com.hush.focus.domain;

import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Tests for achievement evaluator behavior.
 */
public class AchievementEvaluatorTest {



    /**
     * Tests completed session always unlocks first flip.
     */
    @Test
    public void completedSessionAlwaysUnlocksFirstFlip() {
        assertEquals(List.of("first_flip"), AchievementEvaluator.evaluate(new Ctx().build()));
    }



    /**
     * Tests already unlocked achievements are filtered.
     */
    @Test
    public void alreadyUnlockedAchievementsAreFiltered() {
        Ctx ctx = new Ctx();
        ctx.previouslyUnlocked = Set.of("first_flip");
        assertTrue(AchievementEvaluator.evaluate(ctx.build()).isEmpty());
    }



    /**
     * Tests monk mode requires an hour without strikes.
     */
    @Test
    public void monkModeRequiresAnHourWithoutStrikes() {
        Ctx ctx = new Ctx();
        ctx.sessionPlannedSec = 3599;
        ctx.sessionStrikes = 0;
        assertFalse(unlocks(ctx, "monk_mode"));
        ctx.sessionPlannedSec = 3600;
        assertTrue(unlocks(ctx, "monk_mode"));
        ctx.sessionStrikes = 1;
        assertFalse(unlocks(ctx, "monk_mode"));
    }



    /**
     * Tests night owl and early bird boundaries.
     */
    @Test
    public void nightOwlAndEarlyBirdBoundaries() {
        Ctx ctx = new Ctx();
        ctx.sessionStartEpochMillis = epochAt(23, 0);
        assertTrue(unlocks(ctx, "night_owl"));
        ctx.sessionStartEpochMillis = epochAt(22, 59);
        assertFalse(unlocks(ctx, "night_owl"));
        ctx.sessionStartEpochMillis = epochAt(5, 59);
        assertTrue(unlocks(ctx, "early_bird"));
        ctx.sessionStartEpochMillis = epochAt(6, 0);
        assertFalse(unlocks(ctx, "early_bird"));
    }



    /**
     * Tests clean streak and phoenix thresholds.
     */
    @Test
    public void cleanStreakAndPhoenixThresholds() {
        Ctx ctx = new Ctx();
        ctx.newConsecutiveClean = 9;
        assertFalse(unlocks(ctx, "iron_phone"));
        ctx.newConsecutiveClean = 10;
        assertTrue(unlocks(ctx, "iron_phone"));
        ctx.totalGraceReturns = 4;
        assertFalse(unlocks(ctx, "phoenix"));
        ctx.totalGraceReturns = 5;
        assertTrue(unlocks(ctx, "phoenix"));
    }



    /**
     * Tests comeback requires a week.
     */
    @Test
    public void comebackRequiresAWeek() {
        Ctx ctx = new Ctx();
        ctx.daysSincePreviousSession = 6L;
        assertFalse(unlocks(ctx, "comeback"));
        ctx.daysSincePreviousSession = null;
        assertFalse(unlocks(ctx, "comeback"));
        ctx.daysSincePreviousSession = 7L;
        assertTrue(unlocks(ctx, "comeback"));
    }



    /**
     * Tests level achievements.
     */
    @Test
    public void levelAchievements() {
        Ctx ctx = new Ctx();
        ctx.newLevel = 4;
        assertEquals(List.of("first_flip"), AchievementEvaluator.evaluate(ctx.build()));
        ctx.newLevel = 5;
        assertEquals(List.of("first_flip", "level_5"),
                AchievementEvaluator.evaluate(ctx.build()));
        ctx.newLevel = 10;
        assertEquals(List.of("first_flip", "level_5", "level_10"),
                AchievementEvaluator.evaluate(ctx.build()));
    }



    /**
     * Tests all achievements are returned in stable order.
     */
    @Test
    public void allAchievementsAreReturnedInStableOrder() {
        Ctx ctx = new Ctx();
        ctx.sessionPlannedSec = 3600;
        ctx.sessionStrikes = 0;
        ctx.sessionStartEpochMillis = epochAt(23, 30);
        ctx.totalGraceReturns = 5;
        ctx.newConsecutiveClean = 10;
        ctx.newLevel = 10;
        ctx.daysSincePreviousSession = 7L;
        assertEquals(
                List.of(
                        "first_flip",
                        "monk_mode",
                        "night_owl",
                        "iron_phone",
                        "phoenix",
                        "comeback",
                        "level_5",
                        "level_10"
                ),
                AchievementEvaluator.evaluate(ctx.build())
        );
    }

    private static boolean unlocks(Ctx ctx, String id) {
        return AchievementEvaluator.evaluate(ctx.build()).contains(id);
    }



    /**
     * Tests epoch at.
     *
     * @param hour the hour
     * @param minute the minute
     * @return the numeric result
     */
    private static long epochAt(int hour, int minute) {
        ZoneId zone = ZoneId.systemDefault();
        return ZonedDateTime.of(
                LocalDate.of(2026, 1, 1),
                LocalTime.of(hour, minute),
                zone
        ).toInstant().toEpochMilli();
    }



    /**
     * Minimal Android context used in tests.
     */
    private static final class Ctx {
        int sessionPlannedSec = 1800;
        int sessionStrikes = 1;
        long sessionStartEpochMillis = epochAt(12, 0);
        int sessionGraceReturns = 0;
        long totalGraceReturns = 0;
        int newConsecutiveClean = 0;
        int newLevel = 1;
        Long daysSincePreviousSession = null;
        Set<String> previouslyUnlocked = Set.of();



        /**
         * Builds the resulting object.
         *
         * @return the resulting value
         */
        AchievementContext build() {
            return new AchievementContext(
                    sessionPlannedSec,
                    sessionStrikes,
                    sessionStartEpochMillis,
                    sessionGraceReturns,
                    totalGraceReturns,
                    newConsecutiveClean,
                    newLevel,
                    daysSincePreviousSession,
                    previouslyUnlocked
            );
        }
    }
}
