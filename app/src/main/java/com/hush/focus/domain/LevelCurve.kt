package com.hush.focus.domain

import kotlin.math.floor
import kotlin.math.pow

/**
 * Maps between XP totals and levels.
 *
 * Thresholds are generated with the same formula that is used for display, and
 * level lookup compares the resulting Long values so that no fractional drift
 * influences which level a given XP amount belongs to.
 */
object LevelCurve {

    /** Total accumulated XP required to reach [n]. Level 1 starts at zero. */
    fun totalXpForLevel(n: Int): Long {
        if (n <= 1) return 0L
        return floor(100.0 * n.toDouble().pow(1.5)).toLong()
    }

    /** Largest level whose threshold is at or below [xp], with a minimum of 1. */
    fun levelForXp(xp: Long): Int {
        if (xp <= 0L) return 1

        // Find an upper bound, then binary-search the largest matching level.
        // Both loops compare integral thresholds, so the decision itself is
        // not affected by floating-point rounding.
        var low = 1
        var high = 2
        while (high < Int.MAX_VALUE && totalXpForLevel(high) <= xp) {
            low = high
            high = if (high > Int.MAX_VALUE / 2) Int.MAX_VALUE else high * 2
        }
        while (low < high) {
            val mid = low + (high - low + 1) / 2
            if (totalXpForLevel(mid) <= xp) {
                low = mid
            } else {
                high = mid - 1
            }
        }
        return low
    }

    /** Progress values used by the UI for the level containing [xp]. */
    data class LevelProgress(
        val level: Int,
        val currentThreshold: Long,
        val nextThreshold: Long,
        val xpIntoLevel: Long,
        val xpForNextLevel: Long,
        val fraction: Float
    )

    fun progress(xp: Long): LevelProgress {
        val safeXp = xp.coerceAtLeast(0L)
        val level = levelForXp(safeXp)
        val currentThreshold = totalXpForLevel(level)
        val nextThreshold = if (level == Int.MAX_VALUE) {
            currentThreshold
        } else {
            totalXpForLevel(level + 1)
        }
        val span = (nextThreshold - currentThreshold).coerceAtLeast(0L)
        val into = (safeXp - currentThreshold).coerceAtLeast(0L)
        val fraction = if (span <= 0L) {
            1f
        } else {
            (into.toDouble() / span.toDouble()).coerceIn(0.0, 1.0).toFloat()
        }
        return LevelProgress(
            level = level,
            currentThreshold = currentThreshold,
            nextThreshold = nextThreshold,
            xpIntoLevel = into,
            xpForNextLevel = (nextThreshold - safeXp).coerceAtLeast(0L),
            fraction = fraction
        )
    }

    /** XP earned inside the current level. */
    fun xpIntoLevel(xp: Long): Long = progress(xp).xpIntoLevel

    /** XP still needed to reach the next level. */
    fun xpForNextLevel(xp: Long): Long = progress(xp).xpForNextLevel
}
