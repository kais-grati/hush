package com.hush.focus.domain;

/**
 * Computes XP earned from face-down session time.
 */
public final class XpCalculator {

    private XpCalculator() {
    }



    /**
     * XP for faceDownSec of face-down time. The base rate is 10 XP per minute, multiplied by a
     * clean-streak bonus of up to 2x. The caller is responsible for passing zero when the session
     * had strikes.
     *
     * @param faceDownSec the face down sec
     * @param consecutiveCleanAfter the consecutive clean after
     * @return the numeric result
     */
    public static long xpEarned(long faceDownSec, int consecutiveCleanAfter) {
        long seconds = Math.max(faceDownSec, 0L);
        int clean = Math.min(Math.max(consecutiveCleanAfter, 0), 10);
        double multiplier = 1.0 + 0.1 * clean;
        return (long) Math.floor(seconds / 60.0 * 10.0 * multiplier);
    }
}
