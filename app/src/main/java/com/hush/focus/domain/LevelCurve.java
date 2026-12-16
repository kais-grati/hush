package com.hush.focus.domain;

/**
 * Maps between XP totals and levels. Thresholds are generated with the same formula that is used
 * for display, and level lookup compares the resulting long values so that no fractional drift
 * influences which level a given XP amount belongs to.
 */
public final class LevelCurve {

    private LevelCurve() {
    }



    /**
     * Total accumulated XP required to reach n. Level 1 starts at zero.
     *
     * @param n the n
     * @return the numeric result
     */
    public static long totalXpForLevel(int n) {
        if (n <= 1) {
            return 0L;
        }
        return (long) Math.floor(100.0 * Math.pow(n, 1.5));
    }



    /**
     * Largest level whose threshold is at or below xp, with a minimum of 1.
     *
     * @param xp experience points
     * @return the numeric result
     */
    public static int levelForXp(long xp) {
        if (xp <= 0L) {
            return 1;
        }

        int low = 1;
        int high = 2;
        while (high < Integer.MAX_VALUE && totalXpForLevel(high) <= xp) {
            low = high;
            high = high > Integer.MAX_VALUE / 2 ? Integer.MAX_VALUE : high * 2;
        }
        while (low < high) {
            int mid = low + (high - low + 1) / 2;
            if (totalXpForLevel(mid) <= xp) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        return low;
    }



    /**
     * Progress values used by the UI for the level containing xp.
     *
     * @param xp experience points
     * @return the resulting value
     */
    public static LevelProgress progress(long xp) {
        long safeXp = Math.max(xp, 0L);
        int level = levelForXp(safeXp);
        long currentThreshold = totalXpForLevel(level);
        long nextThreshold = level == Integer.MAX_VALUE
                ? currentThreshold
                : totalXpForLevel(level + 1);
        long span = Math.max(nextThreshold - currentThreshold, 0L);
        long into = Math.max(safeXp - currentThreshold, 0L);
        float fraction;
        if (span <= 0L) {
            fraction = 1f;
        } else {
            fraction = (float) Math.min(Math.max((double) into / (double) span, 0.0), 1.0);
        }
        return new LevelProgress(
                level,
                currentThreshold,
                nextThreshold,
                into,
                Math.max(nextThreshold - safeXp, 0L),
                fraction
        );
    }



    /**
     * XP earned inside the current level.
     *
     * @param xp experience points
     * @return the numeric result
     */
    public static long xpIntoLevel(long xp) {
        return progress(xp).getXpIntoLevel();
    }



    /**
     * XP still needed to reach the next level.
     *
     * @param xp experience points
     * @return the numeric result
     */
    public static long xpForNextLevel(long xp) {
        return progress(xp).getXpForNextLevel();
    }



    /**
     * Computed level progress values for a player.
     */
    public static final class LevelProgress {
        private final int level;
        private final long currentThreshold;
        private final long nextThreshold;
        private final long xpIntoLevel;
        private final long xpForNextLevel;
        private final float fraction;



        /**
         * Creates a new LevelProgress instance.
         *
         * @param level player level
         * @param currentThreshold the current threshold
         * @param nextThreshold the next threshold
         * @param xpIntoLevel the xp into level
         * @param xpForNextLevel the xp for next level
         * @param fraction the fraction
         */
        public LevelProgress(
                int level,
                long currentThreshold,
                long nextThreshold,
                long xpIntoLevel,
                long xpForNextLevel,
                float fraction
        ) {
            this.level = level;
            this.currentThreshold = currentThreshold;
            this.nextThreshold = nextThreshold;
            this.xpIntoLevel = xpIntoLevel;
            this.xpForNextLevel = xpForNextLevel;
            this.fraction = fraction;
        }

        public int getLevel() {
            return level;
        }

        public long getCurrentThreshold() {
            return currentThreshold;
        }

        public long getNextThreshold() {
            return nextThreshold;
        }

        public long getXpIntoLevel() {
            return xpIntoLevel;
        }

        public long getXpForNextLevel() {
            return xpForNextLevel;
        }

        public float getFraction() {
            return fraction;
        }



        /**
         * Returns a copy of this value.
         *
         * @param level player level
         * @param currentThreshold the current threshold
         * @param nextThreshold the next threshold
         * @param xpIntoLevel the xp into level
         * @param xpForNextLevel the xp for next level
         * @param fraction the fraction
         * @return the resulting value
         */
        public LevelProgress copy(
                int level,
                long currentThreshold,
                long nextThreshold,
                long xpIntoLevel,
                long xpForNextLevel,
                float fraction
        ) {
            return new LevelProgress(
                    level, currentThreshold, nextThreshold, xpIntoLevel, xpForNextLevel, fraction);
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof LevelProgress)) {
                return false;
            }
            LevelProgress that = (LevelProgress) other;
            return level == that.level
                    && currentThreshold == that.currentThreshold
                    && nextThreshold == that.nextThreshold
                    && xpIntoLevel == that.xpIntoLevel
                    && xpForNextLevel == that.xpForNextLevel
                    && Float.compare(fraction, that.fraction) == 0;
        }

        @Override
        public int hashCode() {
            int result = Integer.hashCode(level);
            result = 31 * result + Long.hashCode(currentThreshold);
            result = 31 * result + Long.hashCode(nextThreshold);
            result = 31 * result + Long.hashCode(xpIntoLevel);
            result = 31 * result + Long.hashCode(xpForNextLevel);
            result = 31 * result + Float.hashCode(fraction);
            return result;
        }

        @Override
        public String toString() {
            return "LevelProgress("
                    + "level=" + level
                    + ", currentThreshold=" + currentThreshold
                    + ", nextThreshold=" + nextThreshold
                    + ", xpIntoLevel=" + xpIntoLevel
                    + ", xpForNextLevel=" + xpForNextLevel
                    + ", fraction=" + fraction
                    + ")";
        }
    }
}
