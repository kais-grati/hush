package com.hush.focus.domain.javaport;

/** Computes the focus score for a session. */
public final class ScoreCalculator {

    private ScoreCalculator() {
    }

    /**
     * Score from 0 to 100 based on the ratio of face-down time to total tracked
     * time, minus ten points per strike. Returns 0 when there is no tracked time.
     */
    public static int score(long faceDownSec, long awaySec, int strikes) {
        long down = Math.max(faceDownSec, 0L);
        long away = Math.max(awaySec, 0L);
        double total = (double) down + (double) away;
        if (total <= 0.0) {
            return 0;
        }

        double ratio = (double) down / total;
        double raw = 100.0 * ratio - 10.0 * strikes;
        // Math.round matches Kotlin's roundToInt for ties; clamping to 0..100
        // keeps the result identical even when Kotlin's Int saturation occurs.
        long rounded = Math.round(raw);
        return (int) Math.min(Math.max(rounded, 0L), 100L);
    }
}
