package com.hush.focus.data.repo

import androidx.room.withTransaction
import com.hush.focus.data.local.Achievement
import com.hush.focus.data.local.HushDatabase
import com.hush.focus.data.local.PlayerState
import com.hush.focus.data.local.Quest
import com.hush.focus.domain.LevelCurve
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

data class ClaimResult(
    val success: Boolean,
    val xp: Int = 0,
    val newLevel: Int = 1,
    val leveledUp: Boolean = false,
    val achievements: List<String> = emptyList()
)

class PlayerRepository(private val db: HushDatabase) {

    private val playerDao = db.playerDao()
    private val achievementDao = db.achievementDao()
    private val questDao = db.questDao()
    private val sessionDao = db.sessionDao()

    val player: Flow<PlayerState?> = playerDao.observe()
    val achievements: Flow<List<Achievement>> = achievementDao.observeAll()

    fun quests(dateKey: String): Flow<List<Quest>> = questDao.observeForDate(dateKey)

    suspend fun ensureInitialized() {
        val todayKey = LocalDate.now().toString()
        playerDao.insertIfAbsent(
            PlayerState(
                id = 1,
                tokensDate = todayKey,
                tokens = 2
            )
        )
        val player = playerDao.get()
        if (player != null && player.tokensDate != todayKey) {
            playerDao.upsert(player.copy(tokens = 2, tokensDate = todayKey))
        }
        AchievementCatalog.seedIfNeeded(achievementDao)
        QuestSeeder.ensureForDate(questDao, todayKey)
    }

    suspend fun refreshDailyState() {
        ensureInitialized()
    }

    suspend fun ensureDailyQuests() {
        QuestSeeder.ensureForDate(questDao, LocalDate.now().toString())
    }

    suspend fun claimQuest(id: Long): ClaimResult = db.withTransaction {
        val quest = questDao.get(id) ?: return@withTransaction ClaimResult(false)
        if (quest.claimed || quest.progress < quest.target) return@withTransaction ClaimResult(false)
        val player = playerDao.get() ?: return@withTransaction ClaimResult(false)
        val newXp = player.xp + quest.xpReward
        val oldLevel = player.level.coerceAtLeast(1)
        val newLevel = LevelCurve.levelForXp(newXp)
        playerDao.upsert(player.copy(xp = newXp, level = newLevel))
        questDao.update(quest.copy(claimed = true))

        val unlocked = mutableListOf<String>()
        val now = System.currentTimeMillis()
        if (newLevel >= 5 && achievementDao.unlock("level_5", now) > 0) unlocked.add("level_5")
        if (newLevel >= 10 && achievementDao.unlock("level_10", now) > 0) unlocked.add("level_10")
        ClaimResult(
            success = true,
            xp = quest.xpReward,
            newLevel = newLevel,
            leveledUp = newLevel > oldLevel,
            achievements = unlocked
        )
    }

    /**
     * Consumes one emergency token immediately. The UI observes PlayerState, so
     * the count in the Grace state updates before the session ends. The daily
     * refill is applied here as well, so a token used just after midnight is
     * still deducted from the fresh allowance.
     */
    suspend fun consumeToken(): Boolean = db.withTransaction {
        val todayKey = LocalDate.now().toString()
        val player = playerDao.get() ?: return@withTransaction false
        val available = if (player.tokensDate == todayKey) player.tokens else 2
        if (available <= 0) return@withTransaction false
        playerDao.upsert(
            player.copy(
                tokens = available - 1,
                tokensDate = todayKey
            )
        )
        true
    }

    suspend fun completedCount(): Int = sessionDao.completedCount()

    suspend fun distinctSoundCount(): Int = sessionDao.distinctSoundCount()

    suspend fun totalGraceReturns(): Int = sessionDao.totalGraceReturns()

    suspend fun playerOnce(): PlayerState? = playerDao.get()
}
