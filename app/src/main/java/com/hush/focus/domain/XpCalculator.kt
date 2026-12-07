package com.hush.focus.domain

import kotlin.math.floor

/** Computes XP earned from face-down session time. */
object XpCalculator {

    /**
     * XP for [faceDownSec] of face-down time. The base rate is 10 XP per
     * minute, multiplied by a clean-streak bonus of up to 2x. The caller is
     * responsible for passing zero when the session had strikes.
     */
    fun xpEarned(faceDownSec: Long, consecutiveCleanAfter: Int): Long {
        val seconds = faceDownSec.coerceAtLeast(0L)
        val clean = consecutiveCleanAfter.coerceAtLeast(0).coerceAtMost(10)
        val multiplier = 1.0 + 0.1 * clean
        return floor(seconds / 60.0 * 10.0 * multiplier).toLong()
    }
}
