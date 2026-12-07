package com.hush.focus.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hush.focus.HushApplication
import com.hush.focus.data.local.Achievement
import com.hush.focus.data.local.AppSettings
import com.hush.focus.data.local.PlayerState
import com.hush.focus.data.local.Preset
import com.hush.focus.data.local.Quest
import com.hush.focus.data.local.Session
import com.hush.focus.data.local.User
import com.hush.focus.data.repo.AchievementCatalog
import com.hush.focus.data.repo.ClaimResult
import com.hush.focus.domain.LevelCurve
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class AchievementItem(
    val id: String,
    val unlocked: Boolean
)

data class QuestItem(
    val id: Long,
    val type: String,
    val target: Int,
    val progress: Int,
    val xpReward: Int,
    val claimed: Boolean
) {
    val claimable: Boolean get() = !claimed && progress >= target
}

data class ProfileUiState(
    val displayName: String? = null,
    val level: Int = 1,
    val xpIntoLevel: Long = 0L,
    val xpForLevel: Long = LevelCurve.totalXpForLevel(2),
    val xpToNextLevel: Long = LevelCurve.totalXpForLevel(2),
    val nextLevel: Int = 2,
    val levelFraction: Float = 0f,
    val streak: Int = 0,
    val freezes: Int = 0,
    val tokens: Int = 0,
    val sessions: Int = 0,
    val bestStreak: Int = 0,
    val achievements: List<AchievementItem> = emptyList(),
    val unlockedAchievements: Int = 0,
    val totalAchievements: Int = AchievementCatalog.all.size,
    val quests: List<QuestItem> = emptyList(),
    val presets: List<Preset> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val completedSessions: List<Session> = emptyList()
) {
    val isGuest: Boolean get() = displayName == null
}

sealed interface ProfileEvent {
    data class QuestClaimed(val result: ClaimResult) : ProfileEvent
    data object SignedOut : ProfileEvent
}

class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as HushApplication).container
    private val playerRepository = container.playerRepository
    private val presetRepository = container.presetRepository
    private val sessionRepository = container.sessionRepository
    private val authRepository = container.authRepository
    private val settingsStore = container.settingsStore

    private val todayKey = LocalDate.now().toString()

    private val _events = MutableSharedFlow<ProfileEvent>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    private val progressFlow = combine(
        playerRepository.player,
        playerRepository.achievements,
        playerRepository.quests(todayKey),
        authRepository.user
    ) { player, achievements, quests, user ->
        ProgressSnapshot(player, achievements, quests, user)
    }

    private val contentFlow = combine(
        presetRepository.presets,
        settingsStore.settings,
        sessionRepository.completedSessions
    ) { presets, settings, sessions ->
        ContentSnapshot(presets, settings, sessions)
    }

    val uiState: StateFlow<ProfileUiState> = combine(progressFlow, contentFlow) { progress, content ->
        toUiState(progress, content)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState()
    )

    fun claimQuest(id: Long) {
        viewModelScope.launch {
            val result = runCatching { playerRepository.claimQuest(id) }.getOrNull() ?: return@launch
            if (result.success) _events.emit(ProfileEvent.QuestClaimed(result))
        }
    }

    fun savePreset(preset: Preset) {
        viewModelScope.launch {
            runCatching { presetRepository.save(preset) }
        }
    }

    fun deletePreset(preset: Preset) {
        viewModelScope.launch {
            runCatching { presetRepository.delete(preset) }
        }
    }

    fun setStrictDefault(enabled: Boolean) {
        viewModelScope.launch {
            runCatching { settingsStore.setDefaultStrict(enabled) }
        }
    }

    fun setHaptics(enabled: Boolean) {
        viewModelScope.launch {
            runCatching { settingsStore.setHaptics(enabled) }
        }
    }

    fun setSoundOnStart(enabled: Boolean) {
        viewModelScope.launch {
            runCatching { settingsStore.setSoundOnStart(enabled) }
        }
    }

    fun setGraceSec(seconds: Int) {
        viewModelScope.launch {
            runCatching { settingsStore.setGraceSec(seconds) }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            runCatching { authRepository.signOut() }
            _events.emit(ProfileEvent.SignedOut)
        }
    }

    private fun toUiState(progress: ProgressSnapshot, content: ContentSnapshot): ProfileUiState {
        val player = progress.player
        val xp = player?.xp ?: 0L
        val levelProgress = LevelCurve.progress(xp)
        val unlockedIds = progress.achievements
            .filter { it.unlockedAt != null }
            .map { it.id }
            .toSet()
        val achievements = AchievementCatalog.all.map { definition ->
            AchievementItem(
                id = definition.id,
                unlocked = definition.id in unlockedIds
            )
        }

        return ProfileUiState(
            displayName = progress.user?.displayName,
            level = levelProgress.level,
            xpIntoLevel = levelProgress.xpIntoLevel,
            xpForLevel = (levelProgress.nextThreshold - levelProgress.currentThreshold).coerceAtLeast(0L),
            xpToNextLevel = levelProgress.xpForNextLevel,
            nextLevel = levelProgress.level + 1,
            levelFraction = levelProgress.fraction,
            streak = player?.streak ?: 0,
            freezes = player?.freezes ?: 0,
            tokens = player?.tokens ?: 0,
            sessions = content.sessions.size,
            bestStreak = player?.bestStreak ?: 0,
            achievements = achievements,
            unlockedAchievements = achievements.count { it.unlocked },
            totalAchievements = achievements.size,
            quests = progress.quests.map { quest ->
                QuestItem(
                    id = quest.id,
                    type = quest.type,
                    target = quest.target,
                    progress = quest.progress,
                    xpReward = quest.xpReward,
                    claimed = quest.claimed
                )
            },
            presets = content.presets,
            settings = content.settings,
            completedSessions = content.sessions
        )
    }

    private data class ProgressSnapshot(
        val player: PlayerState?,
        val achievements: List<Achievement>,
        val quests: List<Quest>,
        val user: User?
    )

    private data class ContentSnapshot(
        val presets: List<Preset>,
        val settings: AppSettings,
        val sessions: List<Session>
    )
}
