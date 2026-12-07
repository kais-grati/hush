package com.hush.focus.domain.javaport;

/** Computes the penalty for a pickup strike. */
public final class PenaltyCalculator {

    private PenaltyCalculator() {
    }

    public static int penaltySeconds(int strike, boolean strict) {
        return penaltySeconds(strike, strict, 30, 300);
    }

    public static int penaltySeconds(int strike, boolean strict, int base) {
        return penaltySeconds(strike, strict, base, 300);
    }

    /**
     * Penalty in seconds for the given 1-based {@code strike} number.
     * Gentle mode grows linearly; strict mode doubles for every strike.
     * A non-positive strike has no penalty.
     */
    public static int penaltySeconds(int strike, boolean strict, int base, int cap) {
        if (strike <= 0) {
            return 0;
        }

        long raw;
        if (strict) {
            int shift = strike - 1;
            raw = shift >= 31 ? Long.MAX_VALUE : (long) base << shift;
        } else {
            raw = (long) base * (long) strike;
        }

        return (int) Math.max(Math.min(raw, (long) cap), 0L);
    }
}
