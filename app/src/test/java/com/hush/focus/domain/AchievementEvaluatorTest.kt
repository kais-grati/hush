package com.hush.focus.domain

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementEvaluatorTest {

    @Test
    fun completedSessionAlwaysUnlocksFirstFlip() {
        val unlocked = AchievementEvaluator.evaluate(baseContext())
        assertEquals(listOf("first_flip"), unlocked)
    }

    @Test
    fun alreadyUnlockedAchievementsAreFiltered() {
        val unlocked = AchievementEvaluator.evaluate(
            baseContext().copy(previouslyUnlocked = setOf("first_flip"))
        )
        assertTrue(unlocked.isEmpty())
    }

    @Test
    fun monkModeRequiresAnHourWithoutStrikes() {
        assertFalse("monk_mode" in AchievementEvaluator.evaluate(
            baseContext().copy(sessionPlannedSec = 3599, sessionStrikes = 0)
        ))
        assertTrue("monk_mode" in AchievementEvaluator.evaluate(
            baseContext().copy(sessionPlannedSec = 3600, sessionStrikes = 0)
        ))
        assertFalse("monk_mode" in AchievementEvaluator.evaluate(
            baseContext().copy(sessionPlannedSec = 3600, sessionStrikes = 1)
        ))
    }

    @Test
    fun nightOwlAndEarlyBirdBoundaries() {
        assertTrue("night_owl" in AchievementEvaluator.evaluate(
            baseContext().copy(sessionStartEpochMillis = epochAt(23, 0))
        ))
        assertFalse("night_owl" in AchievementEvaluator.evaluate(
            baseContext().copy(sessionStartEpochMillis = epochAt(22, 59))
        ))
        assertTrue("early_bird" in AchievementEvaluator.evaluate(
            baseContext().copy(sessionStartEpochMillis = epochAt(5, 59))
        ))
        assertFalse("early_bird" in AchievementEvaluator.evaluate(
            baseContext().copy(sessionStartEpochMillis = epochAt(6, 0))
        ))
    }

    @Test
    fun cleanStreakAndPhoenixThresholds() {
        assertFalse("iron_phone" in AchievementEvaluator.evaluate(
            baseContext().copy(newConsecutiveClean = 9)
        ))
        assertTrue("iron_phone" in AchievementEvaluator.evaluate(
            baseContext().copy(newConsecutiveClean = 10)
        ))
        assertFalse("phoenix" in AchievementEvaluator.evaluate(
            baseContext().copy(totalGraceReturns = 4)
        ))
        assertTrue("phoenix" in AchievementEvaluator.evaluate(
            baseContext().copy(totalGraceReturns = 5)
        ))
    }

    @Test
    fun comebackRequiresAWeek() {
        assertFalse("comeback" in AchievementEvaluator.evaluate(
            baseContext().copy(daysSincePreviousSession = 6)
        ))
        assertFalse("comeback" in AchievementEvaluator.evaluate(
            baseContext().copy(daysSincePreviousSession = null)
        ))
        assertTrue("comeback" in AchievementEvaluator.evaluate(
            baseContext().copy(daysSincePreviousSession = 7)
        ))
    }

    @Test
    fun levelAchievements() {
        assertEquals(listOf("first_flip"), AchievementEvaluator.evaluate(
            baseContext().copy(newLevel = 4)
        ))
        assertEquals(listOf("first_flip", "level_5"), AchievementEvaluator.evaluate(
            baseContext().copy(newLevel = 5)
        ))
        assertEquals(listOf("first_flip", "level_5", "level_10"), AchievementEvaluator.evaluate(
            baseContext().copy(newLevel = 10)
        ))
    }

    @Test
    fun allAchievementsAreReturnedInStableOrder() {
        val context = baseContext().copy(
            sessionPlannedSec = 3600,
            sessionStrikes = 0,
            sessionStartEpochMillis = epochAt(23, 30),
            totalGraceReturns = 5,
            newConsecutiveClean = 10,
            newLevel = 10,
            daysSincePreviousSession = 7
        )
        assertEquals(
            listOf(
                "first_flip",
                "monk_mode",
                "night_owl",
                "iron_phone",
                "phoenix",
                "comeback",
                "level_5",
                "level_10"
            ),
            AchievementEvaluator.evaluate(context)
        )
    }

    private fun baseContext(): AchievementContext = AchievementContext(
        sessionPlannedSec = 1800,
        sessionStrikes = 1,
        sessionStartEpochMillis = epochAt(12, 0),
        sessionGraceReturns = 0,
        totalGraceReturns = 0,
        newConsecutiveClean = 0,
        newLevel = 1,
        daysSincePreviousSession = null,
        previouslyUnlocked = emptySet()
    )

    private fun epochAt(hour: Int, minute: Int): Long {
        val zone = ZoneId.systemDefault()
        return ZonedDateTime.of(
            LocalDate.of(2026, 1, 1),
            LocalTime.of(hour, minute),
            zone
        ).toInstant().toEpochMilli()
    }
}
