package com.hush.focus.domain;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Pure streak/day bookkeeping.
 */
public final class StreakCalculator {

    private static final int MAX_FREEZES = 2;

    private StreakCalculator() {
    }



    /**
     * Applies one qualified day to the streak state. same day: no streak change (and no duplicate
     * freeze) yesterday: streak continues day before yesterday with a freeze available: consume a
     * freeze and continue anything else (null, older, invalid, future): streak restarts at 1
     * Reaching a multiple of seven earns a freeze while below the cap.
     *
     * @param currentStreak the current streak
     * @param bestStreak the best streak
     * @param freezes the freezes
     * @param lastStreakDate the last streak date
     * @param today the today
     * @return the resulting value
     */
    public static StreakResult applyQualifiedDay(
            int currentStreak,
            int bestStreak,
            int freezes,
            String lastStreakDate,
            LocalDate today
    ) {
        int safeCurrent = Math.max(currentStreak, 0);
        int safeBest = Math.max(bestStreak, 0);
        int safeFreezes = Math.min(Math.max(freezes, 0), MAX_FREEZES);
        LocalDate previous = null;
        if (lastStreakDate != null) {
            try {
                previous = LocalDate.parse(lastStreakDate.trim());
            } catch (DateTimeParseException ignored) {
                previous = null;
            }
        }

        if (today.equals(previous)) {
            return new StreakResult(
                    safeCurrent,
                    Math.max(safeBest, safeCurrent),
                    safeFreezes,
                    today.toString(),
                    false
            );
        }

        int nextFreezes = safeFreezes;
        int nextStreak;
        if (today.minusDays(1).equals(previous)) {
            nextStreak = Math.max(safeCurrent + 1, 1);
        } else if (today.minusDays(2).equals(previous) && nextFreezes > 0) {
            nextFreezes -= 1;
            nextStreak = Math.max(safeCurrent + 1, 1);
        } else {
            nextStreak = 1;
        }

        boolean freezeEarned = false;
        if (nextStreak > 0 && nextStreak % 7 == 0 && nextFreezes < MAX_FREEZES) {
            nextFreezes += 1;
            freezeEarned = true;
        }

        return new StreakResult(
                nextStreak,
                Math.max(safeBest, nextStreak),
                Math.min(nextFreezes, MAX_FREEZES),
                today.toString(),
                freezeEarned
        );
    }
}
