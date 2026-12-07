package com.hush.focus.data.repo.javaport;

import java.util.List;
import java.util.Objects;

/** Java mirror of the Kotlin {@code FinishResult} data class. */
public final class FinishResult {

    private final long sessionId;
    private final int score;
    private final long xpEarned;
    private final int oldLevel;
    private final int newLevel;
    private final int streak;
    private final List<String> achievements;

    public FinishResult(
            long sessionId,
            int score,
            long xpEarned,
            int oldLevel,
            int newLevel,
            int streak,
            List<String> achievements
    ) {
        this.sessionId = sessionId;
        this.score = score;
        this.xpEarned = xpEarned;
        this.oldLevel = oldLevel;
        this.newLevel = newLevel;
        this.streak = streak;
        this.achievements = achievements;
    }

    public long getSessionId() {
        return sessionId;
    }

    public int getScore() {
        return score;
    }

    public long getXpEarned() {
        return xpEarned;
    }

    public int getOldLevel() {
        return oldLevel;
    }

    public int getNewLevel() {
        return newLevel;
    }

    public int getStreak() {
        return streak;
    }

    public List<String> getAchievements() {
        return achievements;
    }

    public boolean isLeveledUp() {
        return newLevel > oldLevel;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof FinishResult)) {
            return false;
        }
        FinishResult that = (FinishResult) other;
        return sessionId == that.sessionId
                && score == that.score
                && xpEarned == that.xpEarned
                && oldLevel == that.oldLevel
                && newLevel == that.newLevel
                && streak == that.streak
                && Objects.equals(achievements, that.achievements);
    }

    @Override
    public int hashCode() {
        return Objects.hash(sessionId, score, xpEarned, oldLevel, newLevel, streak, achievements);
    }

    @Override
    public String toString() {
        return "FinishResult("
                + "sessionId=" + sessionId
                + ", score=" + score
                + ", xpEarned=" + xpEarned
                + ", oldLevel=" + oldLevel
                + ", newLevel=" + newLevel
                + ", streak=" + streak
                + ", achievements=" + achievements
                + ")";
    }
}
