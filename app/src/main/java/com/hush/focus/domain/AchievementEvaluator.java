package com.hush.focus.domain;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * Evaluates which achievements a completed session unlocks.
 */
public final class AchievementEvaluator {

    private AchievementEvaluator() {
    }



    /**
     * Evaluate.
     *
     * @param ctx the ctx
     * @return the collection of results
     */
    public static List<String> evaluate(AchievementContext ctx) {
        int hour = Instant.ofEpochMilli(ctx.getSessionStartEpochMillis())
                .atZone(ZoneId.systemDefault())
                .getHour();

        List<String> unlocked = new ArrayList<>();

        unlocked.add("first_flip");

        if (ctx.getSessionPlannedSec() >= 3600 && ctx.getSessionStrikes() == 0) {
            unlocked.add("monk_mode");
        }
        if (hour >= 23) {
            unlocked.add("night_owl");
        }
        if (hour < 6) {
            unlocked.add("early_bird");
        }
        if (ctx.getNewConsecutiveClean() >= 10) {
            unlocked.add("iron_phone");
        }
        if (ctx.getTotalGraceReturns() >= 5) {
            unlocked.add("phoenix");
        }
        Long daysSincePreviousSession = ctx.getDaysSincePreviousSession();
        if (daysSincePreviousSession != null && daysSincePreviousSession >= 7) {
            unlocked.add("comeback");
        }
        if (ctx.getNewLevel() >= 5) {
            unlocked.add("level_5");
        }
        if (ctx.getNewLevel() >= 10) {
            unlocked.add("level_10");
        }

        unlocked.removeIf(ctx.getPreviouslyUnlocked()::contains);
        return unlocked;
    }
}
