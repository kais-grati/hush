package com.hush.focus.domain;

import java.util.Objects;
import java.util.Set;

/**
 * Data model that holds achievement context values.
 */
public final class AchievementContext {
    private final int sessionPlannedSec;
    private final int sessionStrikes;
    private final long sessionStartEpochMillis;
    private final int sessionGraceReturns;
    private final long totalGraceReturns;
    private final int newConsecutiveClean;
    private final int newLevel;
    private final Long daysSincePreviousSession;
    private final Set<String> previouslyUnlocked;



    /**
     * Creates a new AchievementContext instance.
     *
     * @param sessionPlannedSec the session planned sec
     * @param sessionStrikes the session strikes
     * @param sessionStartEpochMillis the session start epoch millis
     * @param sessionGraceReturns the session grace returns
     * @param totalGraceReturns the total grace returns
     * @param newConsecutiveClean the new consecutive clean
     * @param newLevel the new level
     * @param daysSincePreviousSession the days since previous session
     * @param previouslyUnlocked the previously unlocked collection
     */
    public AchievementContext(
            int sessionPlannedSec,
            int sessionStrikes,
            long sessionStartEpochMillis,
            int sessionGraceReturns,
            long totalGraceReturns,
            int newConsecutiveClean,
            int newLevel,
            Long daysSincePreviousSession,
            Set<String> previouslyUnlocked
    ) {
        this.sessionPlannedSec = sessionPlannedSec;
        this.sessionStrikes = sessionStrikes;
        this.sessionStartEpochMillis = sessionStartEpochMillis;
        this.sessionGraceReturns = sessionGraceReturns;
        this.totalGraceReturns = totalGraceReturns;
        this.newConsecutiveClean = newConsecutiveClean;
        this.newLevel = newLevel;
        this.daysSincePreviousSession = daysSincePreviousSession;
        this.previouslyUnlocked = previouslyUnlocked;
    }

    public int getSessionPlannedSec() {
        return sessionPlannedSec;
    }

    public int getSessionStrikes() {
        return sessionStrikes;
    }

    public long getSessionStartEpochMillis() {
        return sessionStartEpochMillis;
    }

    public int getSessionGraceReturns() {
        return sessionGraceReturns;
    }

    public long getTotalGraceReturns() {
        return totalGraceReturns;
    }

    public int getNewConsecutiveClean() {
        return newConsecutiveClean;
    }

    public int getNewLevel() {
        return newLevel;
    }

    public Long getDaysSincePreviousSession() {
        return daysSincePreviousSession;
    }

    public Set<String> getPreviouslyUnlocked() {
        return previouslyUnlocked;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof AchievementContext)) {
            return false;
        }
        AchievementContext that = (AchievementContext) other;
        return sessionPlannedSec == that.sessionPlannedSec
                && sessionStrikes == that.sessionStrikes
                && sessionStartEpochMillis == that.sessionStartEpochMillis
                && sessionGraceReturns == that.sessionGraceReturns
                && totalGraceReturns == that.totalGraceReturns
                && newConsecutiveClean == that.newConsecutiveClean
                && newLevel == that.newLevel
                && Objects.equals(daysSincePreviousSession, that.daysSincePreviousSession)
                && Objects.equals(previouslyUnlocked, that.previouslyUnlocked);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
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

    @Override
    public String toString() {
        return "AchievementContext("
                + "sessionPlannedSec=" + sessionPlannedSec
                + ", sessionStrikes=" + sessionStrikes
                + ", sessionStartEpochMillis=" + sessionStartEpochMillis
                + ", sessionGraceReturns=" + sessionGraceReturns
                + ", totalGraceReturns=" + totalGraceReturns
                + ", newConsecutiveClean=" + newConsecutiveClean
                + ", newLevel=" + newLevel
                + ", daysSincePreviousSession=" + daysSincePreviousSession
                + ", previouslyUnlocked=" + previouslyUnlocked
                + ")";
    }
}
