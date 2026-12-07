package com.hush.focus.domain

import java.time.Instant
import java.time.ZoneId

data class AchievementContext(
    val sessionPlannedSec: Int,
    val sessionStrikes: Int,
    val sessionStartEpochMillis: Long,
    val sessionGraceReturns: Int,
    val totalGraceReturns: Long,
    val newConsecutiveClean: Int,
    val newLevel: Int,
    val daysSincePreviousSession: Long?,
    val previouslyUnlocked: Set<String>
)

/** Evaluates which achievements a completed session unlocks. */
object AchievementEvaluator {

    fun evaluate(ctx: AchievementContext): List<String> {
        val hour = Instant.ofEpochMilli(ctx.sessionStartEpochMillis)
            .atZone(ZoneId.systemDefault())
            .hour

        val unlocked = mutableListOf<String>()

        // evaluate() is only called for completed sessions.
        unlocked += "first_flip"

        if (ctx.sessionPlannedSec >= 3600 && ctx.sessionStrikes == 0) {
            unlocked += "monk_mode"
        }
        if (hour >= 23) {
            unlocked += "night_owl"
        }
        if (hour < 6) {
            unlocked += "early_bird"
        }
        if (ctx.newConsecutiveClean >= 10) {
            unlocked += "iron_phone"
        }
        if (ctx.totalGraceReturns >= 5) {
            unlocked += "phoenix"
        }
        if (ctx.daysSincePreviousSession != null && ctx.daysSincePreviousSession >= 7) {
            unlocked += "comeback"
        }
        if (ctx.newLevel >= 5) {
            unlocked += "level_5"
        }
        if (ctx.newLevel >= 10) {
            unlocked += "level_10"
        }

        return unlocked.filterNot { it in ctx.previouslyUnlocked }
    }
}
