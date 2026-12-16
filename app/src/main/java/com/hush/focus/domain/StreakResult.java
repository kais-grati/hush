package com.hush.focus.domain;

/**
 * Data model that holds streak result values.
 */
public final class StreakResult {
    private final int streak;
    private final int bestStreak;
    private final int freezes;
    private final String lastStreakDate;
    private final boolean freezeEarned;



    /**
     * Creates a new StreakResult instance.
     *
     * @param streak the streak
     * @param bestStreak the best streak
     * @param freezes the freezes
     * @param lastStreakDate the last streak date
     * @param freezeEarned the freeze earned
     */
    public StreakResult(
            int streak,
            int bestStreak,
            int freezes,
            String lastStreakDate,
            boolean freezeEarned
    ) {
        this.streak = streak;
        this.bestStreak = bestStreak;
        this.freezes = freezes;
        this.lastStreakDate = lastStreakDate;
        this.freezeEarned = freezeEarned;
    }

    public int getStreak() {
        return streak;
    }

    public int getBestStreak() {
        return bestStreak;
    }

    public int getFreezes() {
        return freezes;
    }

    public String getLastStreakDate() {
        return lastStreakDate;
    }

    public boolean getFreezeEarned() {
        return freezeEarned;
    }



    /**
     * Returns a copy of this value.
     *
     * @param streak the streak
     * @param bestStreak the best streak
     * @param freezes the freezes
     * @param lastStreakDate the last streak date
     * @param freezeEarned the freeze earned
     * @return the resulting value
     */
    public StreakResult copy(
            int streak,
            int bestStreak,
            int freezes,
            String lastStreakDate,
            boolean freezeEarned
    ) {
        return new StreakResult(streak, bestStreak, freezes, lastStreakDate, freezeEarned);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof StreakResult)) {
            return false;
        }
        StreakResult that = (StreakResult) other;
        return streak == that.streak
                && bestStreak == that.bestStreak
                && freezes == that.freezes
                && freezeEarned == that.freezeEarned
                && (lastStreakDate == null
                        ? that.lastStreakDate == null
                        : lastStreakDate.equals(that.lastStreakDate));
    }

    @Override
    public int hashCode() {
        int result = Integer.hashCode(streak);
        result = 31 * result + Integer.hashCode(bestStreak);
        result = 31 * result + Integer.hashCode(freezes);
        result = 31 * result + (lastStreakDate == null ? 0 : lastStreakDate.hashCode());
        result = 31 * result + Boolean.hashCode(freezeEarned);
        return result;
    }

    @Override
    public String toString() {
        return "StreakResult("
                + "streak=" + streak
                + ", bestStreak=" + bestStreak
                + ", freezes=" + freezes
                + ", lastStreakDate=" + lastStreakDate
                + ", freezeEarned=" + freezeEarned
                + ")";
    }
}
