package com.hush.focus.data.repo

import androidx.room.withTransaction
import com.hush.focus.data.local.HushDatabase
import com.hush.focus.data.local.Pickup
import com.hush.focus.data.local.PlayerState
import com.hush.focus.data.local.Quest
import com.hush.focus.data.local.Session
import com.hush.focus.domain.AchievementContext
import com.hush.focus.domain.AchievementEvaluator
import com.hush.focus.domain.LevelCurve
import com.hush.focus.domain.ScoreCalculator
import com.hush.focus.domain.StreakCalculator
import com.hush.focus.domain.XpCalculator
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class PickupDraft(
    val timestamp: Long,
    val durationMs: Long,
    val wasStrike: Boolean,
    val penaltySec: Int
)

data class SessionDraft(
    val soundId: Long?,
    val startedAt: Long,
    val endedAt: Long,
    val plannedSec: Int,
    val faceDownSec: Int,
    val awaySec: Int,
    val strikes: Int,
    val graceReturns: Int,
    val tokensUsed: Int,
    val penaltySec: Int,
    val strict: Boolean,
    val pickups: List<PickupDraft> = emptyList()
)

data class FinishResult(
    val sessionId: Long,
    val score: Int,
    val xpEarned: Long,
    val oldLevel: Int,
    val newLevel: Int,
    val streak: Int,
    val achievements: List<String>
) {
    val leveledUp: Boolean get() = newLevel > oldLevel
}

class SessionRepository(private val db: HushDatabase) {

    private val sessionDao = db.sessionDao()
    private val pickupDao = db.pickupDao()
    private val playerDao = db.playerDao()
    private val achievementDao = db.achievementDao()
    private val questDao = db.questDao()

    val sessions: Flow<List<Session>> = sessionDao.observeAll()
    val completedSessions: Flow<List<Session>> = sessionDao.observeCompleted()

    fun session(id: Long): Flow<Session?> = sessionDao.observe(id)

    fun pickups(sessionId: Long): Flow<List<Pickup>> = pickupDao.observeForSession(sessionId)

    suspend fun allSessionsOnce(): List<Session> = sessionDao.getAllOnce()

    suspend fun pickupsOnce(): List<Pickup> = pickupDao.getAllOnce()

    suspend fun latestCompleted(): Session? = sessionDao.latestCompleted()

    suspend fun updateNote(sessionId: Long, note: String?) = sessionDao.updateNote(sessionId, note)

    suspend fun delete(sessionId: Long) = sessionDao.deleteById(sessionId)

    suspend fun finish(draft: SessionDraft): FinishResult = db.withTransaction {
        val today = LocalDate.now()
        val todayKey = today.toString()
        val now = System.currentTimeMillis()
        val score = ScoreCalculator.score(
            draft.faceDownSec.toLong(),
            draft.awaySec.toLong(),
            draft.strikes
        )
        val oldPlayer = playerDao.get() ?: defaultPlayer(todayKey)
        val cleanAfter = if (draft.strikes == 0) oldPlayer.consecutiveCleanSessions + 1 else 0
        val xpEarned = XpCalculator.xpEarned(draft.faceDownSec.toLong(), cleanAfter)
        val newXp = oldPlayer.xp + xpEarned
        val oldLevel = oldPlayer.level.coerceAtLeast(1)
        val newLevel = LevelCurve.levelForXp(newXp)

        val previous = sessionDao.latestCompletedBefore(draft.startedAt)
        val previousDate = previous?.let {
            java.time.Instant.ofEpochMilli(it.endedAt).atZone(ZoneId.systemDefault()).toLocalDate()
        }
        val daysSince = previousDate?.let { ChronoUnit.DAYS.between(it, today).coerceAtLeast(0) }

        val sessionId = sessionDao.insert(
            Session(
                soundId = draft.soundId,
                startedAt = draft.startedAt,
                endedAt = draft.endedAt,
                plannedSec = draft.plannedSec,
                faceDownSec = draft.faceDownSec,
                awaySec = draft.awaySec,
                strikes = draft.strikes,
                graceReturns = draft.graceReturns,
                tokensUsed = draft.tokensUsed,
                penaltySec = draft.penaltySec,
                score = score,
                xpEarned = xpEarned,
                strict = draft.strict,
                completed = true,
                note = null
            )
        )
        if (draft.pickups.isNotEmpty()) {
            pickupDao.insertAll(
                draft.pickups.map {
                    Pickup(
                        sessionId = sessionId,
                        timestamp = it.timestamp,
                        durationMs = it.durationMs,
                        wasStrike = it.wasStrike,
                        penaltySec = it.penaltySec
                    )
                }
            )
        }

        val qualified = score >= 50
        val streakResult = if (qualified) {
            StreakCalculator.applyQualifiedDay(
                oldPlayer.streak,
                oldPlayer.bestStreak,
                oldPlayer.freezes,
                oldPlayer.lastStreakDate,
                today
            )
        } else {
            null
        }

        // The token was consumed immediately when it was used; do not deduct it again.
        val tokensLeft = if (oldPlayer.tokensDate != todayKey) 2 else oldPlayer.tokens
        val updatedPlayer = oldPlayer.copy(
            xp = newXp,
            level = newLevel,
            streak = streakResult?.streak ?: oldPlayer.streak,
            bestStreak = streakResult?.bestStreak ?: oldPlayer.bestStreak,
            lastStreakDate = streakResult?.lastStreakDate ?: oldPlayer.lastStreakDate,
            freezes = streakResult?.freezes ?: oldPlayer.freezes,
            tokens = tokensLeft,
            tokensDate = todayKey,
            consecutiveCleanSessions = cleanAfter
        )
        playerDao.upsert(updatedPlayer)

        updateQuests(todayKey, draft, score, sessionId)

        val previouslyUnlocked = achievementDao.getAllOnce()
            .filter { it.unlockedAt != null }
            .map { it.id }
            .toSet()
        val totalGrace = sessionDao.totalGraceReturns()
        val newlyUnlockedIds = AchievementEvaluator.evaluate(
            AchievementContext(
                sessionPlannedSec = draft.plannedSec,
                sessionStrikes = draft.strikes,
                sessionStartEpochMillis = draft.startedAt,
                sessionGraceReturns = draft.graceReturns,
                totalGraceReturns = totalGrace.toLong(),
                newConsecutiveClean = cleanAfter,
                newLevel = newLevel,
                daysSincePreviousSession = daysSince,
                previouslyUnlocked = previouslyUnlocked
            )
        )
        val unlocked = mutableListOf<String>()
        for (id in newlyUnlockedIds) {
            if (achievementDao.unlock(id, now) > 0) unlocked.add(id)
        }

        FinishResult(
            sessionId = sessionId,
            score = score,
            xpEarned = xpEarned,
            oldLevel = oldLevel,
            newLevel = newLevel,
            streak = updatedPlayer.streak,
            achievements = unlocked
        )
    }

    suspend fun abort(draft: SessionDraft): Long = db.withTransaction {
        val todayKey = LocalDate.now().toString()
        val sessionId = sessionDao.insert(
            Session(
                soundId = draft.soundId,
                startedAt = draft.startedAt,
                endedAt = draft.endedAt,
                plannedSec = draft.plannedSec,
                faceDownSec = draft.faceDownSec,
                awaySec = draft.awaySec,
                strikes = draft.strikes,
                graceReturns = draft.graceReturns,
                tokensUsed = draft.tokensUsed,
                penaltySec = draft.penaltySec,
                score = 0,
                xpEarned = 0,
                strict = draft.strict,
                completed = false,
                note = null
            )
        )
        if (draft.pickups.isNotEmpty()) {
            pickupDao.insertAll(
                draft.pickups.map {
                    Pickup(
                        sessionId = sessionId,
                        timestamp = it.timestamp,
                        durationMs = it.durationMs,
                        wasStrike = it.wasStrike,
                        penaltySec = it.penaltySec
                    )
                }
            )
        }
        // The token was already consumed when it was used.
        sessionId
    }

    private suspend fun updateQuests(dateKey: String, draft: SessionDraft, score: Int, sessionId: Long) {
        QuestSeeder.ensureForDate(questDao, dateKey)
        val quests = questDao.forDate(dateKey)
        for (quest in quests) {
            val updated: Quest? = when (quest.type) {
                "complete_sessions" -> quest.copy(progress = (quest.progress + 1).coerceAtMost(quest.target))
                "try_new_sound" -> {
                    val soundId = draft.soundId
                    if (soundId != null && sessionDao.completedCountForSound(soundId) == 1) {
                        quest.copy(progress = quest.target)
                    } else null
                }
                "low_strikes" -> if (draft.strikes <= 1 && score >= 50) {
                    quest.copy(progress = quest.target)
                } else null
                else -> null
            }
            if (updated != null && updated != quest) questDao.update(updated)
        }
    }

    private fun defaultPlayer(todayKey: String) = PlayerState(
        id = 1,
        xp = 0,
        level = 1,
        streak = 0,
        bestStreak = 0,
        lastStreakDate = null,
        freezes = 0,
        tokens = 2,
        tokensDate = todayKey,
        consecutiveCleanSessions = 0
    )
}
