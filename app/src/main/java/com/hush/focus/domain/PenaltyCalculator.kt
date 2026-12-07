package com.hush.focus.domain

/** Computes the penalty for a pickup strike. */
object PenaltyCalculator {

    /**
     * Penalty in seconds for the given 1-based [strike] number.
     * Gentle mode grows linearly; strict mode doubles for every strike.
     * A non-positive strike has no penalty.
     */
    fun penaltySeconds(strike: Int, strict: Boolean, base: Int = 30, cap: Int = 300): Int {
        if (strike <= 0) return 0

        val raw = if (strict) {
            val shift = strike - 1
            if (shift >= 31) Long.MAX_VALUE else base.toLong() shl shift
        } else {
            base.toLong() * strike.toLong()
        }

        return raw.coerceAtMost(cap.toLong()).coerceAtLeast(0L).toInt()
    }
}
