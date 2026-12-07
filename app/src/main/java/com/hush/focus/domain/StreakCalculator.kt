package com.hush.focus.domain

import java.time.LocalDate

data class StreakResult(
    val streak: Int,
    val bestStreak: Int,
    val freezes: Int,
    val lastStreakDate: String,
    val freezeEarned: Boolean
)

/** Pure streak/day bookkeeping. */
object StreakCalculator {

    private const val MAX_FREEZES = 2

    /**
     * Applies one qualified day to the streak state.
     *
     * - same day: no streak change (and no duplicate freeze)
     * - yesterday: streak continues
     * - day before yesterday with a freeze available: consume a freeze and continue
     * - anything else (null, older, invalid, future): streak restarts at 1
     *
     * Reaching a multiple of seven earns a freeze while below the cap.
     */
    fun applyQualifiedDay(
        currentStreak: Int,
        bestStreak: Int,
        freezes: Int,
        lastStreakDate: String?,
        today: LocalDate
    ): StreakResult {
        val safeCurrent = currentStreak.coerceAtLeast(0)
        val safeBest = bestStreak.coerceAtLeast(0)
        val safeFreezes = freezes.coerceIn(0, MAX_FREEZES)
        val previous = lastStreakDate?.let { raw ->
            runCatching { LocalDate.parse(raw.trim()) }.getOrNull()
        }

        if (previous == today) {
            return StreakResult(
                streak = safeCurrent,
                bestStreak = maxOf(safeBest, safeCurrent),
                freezes = safeFreezes,
                lastStreakDate = today.toString(),
                freezeEarned = false
            )
        }

        var nextFreezes = safeFreezes
        val nextStreak = when {
            previous == today.minusDays(1) -> (safeCurrent + 1).coerceAtLeast(1)

            previous == today.minusDays(2) && nextFreezes > 0 -> {
                nextFreezes -= 1
                (safeCurrent + 1).coerceAtLeast(1)
            }

            else -> 1
        }

        var freezeEarned = false
        if (nextStreak > 0 && nextStreak % 7 == 0 && nextFreezes < MAX_FREEZES) {
            nextFreezes += 1
            freezeEarned = true
        }

        return StreakResult(
            streak = nextStreak,
            bestStreak = maxOf(safeBest, nextStreak),
            freezes = nextFreezes.coerceAtMost(MAX_FREEZES),
            lastStreakDate = today.toString(),
            freezeEarned = freezeEarned
        )
    }
}
