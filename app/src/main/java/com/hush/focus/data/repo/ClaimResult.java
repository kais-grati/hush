package com.hush.focus.data.repo;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Data model that holds claim result values.
 */
public final class ClaimResult {

    private final boolean success;
    private final int xp;
    private final int newLevel;
    private final boolean leveledUp;
    private final List<String> achievements;

    public ClaimResult(boolean success) {
        this(success, 0, 1, false, Collections.emptyList());
    }



    /**
     * Creates a new ClaimResult instance.
     *
     * @param success the success
     * @param xp experience points
     * @param newLevel the new level
     * @param leveledUp the leveled up
     * @param achievements the achievements collection
     */
    public ClaimResult(
            boolean success,
            int xp,
            int newLevel,
            boolean leveledUp,
            List<String> achievements
    ) {
        this.success = success;
        this.xp = xp;
        this.newLevel = newLevel;
        this.leveledUp = leveledUp;
        this.achievements = achievements;
    }

    public boolean isSuccess() {
        return success;
    }

    public int getXp() {
        return xp;
    }

    public int getNewLevel() {
        return newLevel;
    }

    public boolean isLeveledUp() {
        return leveledUp;
    }

    public List<String> getAchievements() {
        return achievements;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ClaimResult)) {
            return false;
        }
        ClaimResult that = (ClaimResult) other;
        return success == that.success
                && xp == that.xp
                && newLevel == that.newLevel
                && leveledUp == that.leveledUp
                && Objects.equals(achievements, that.achievements);
    }

    @Override
    public int hashCode() {
        return Objects.hash(success, xp, newLevel, leveledUp, achievements);
    }

    @Override
    public String toString() {
        return "ClaimResult("
                + "success=" + success
                + ", xp=" + xp
                + ", newLevel=" + newLevel
                + ", leveledUp=" + leveledUp
                + ", achievements=" + achievements
                + ")";
    }
}
