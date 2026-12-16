package com.hush.focus.ui.profile;

import androidx.annotation.Nullable;

import com.hush.focus.data.local.AppSettings;
import com.hush.focus.data.local.Preset;
import com.hush.focus.data.local.Session;
import com.hush.focus.data.repo.AchievementCatalog;
import com.hush.focus.domain.LevelCurve;

import java.util.Collections;
import java.util.List;

/**
 * Data model that holds profile ui state values.
 */
public final class ProfileUiState {

    @Nullable
    private final String displayName;
    private final int level;
    private final long xpIntoLevel;
    private final long xpForLevel;
    private final long xpToNextLevel;
    private final int nextLevel;
    private final float levelFraction;
    private final int streak;
    private final int freezes;
    private final int tokens;
    private final int sessions;
    private final int bestStreak;
    private final List<AchievementItem> achievements;
    private final int unlockedAchievements;
    private final int totalAchievements;
    private final List<QuestItem> quests;
    private final List<Preset> presets;
    private final AppSettings settings;
    private final List<Session> completedSessions;



    /**
     * Creates a new ProfileUiState instance.
     */
    public ProfileUiState() {
        this(
                null,
                1,
                0L,
                LevelCurve.totalXpForLevel(2),
                LevelCurve.totalXpForLevel(2),
                2,
                0f,
                0,
                0,
                0,
                0,
                0,
                Collections.emptyList(),
                0,
                AchievementCatalog.allIds().length,
                Collections.emptyList(),
                Collections.emptyList(),
                new AppSettings(),
                Collections.emptyList()
        );
    }



    /**
     * Creates a new ProfileUiState instance.
     *
     * @param displayName the display name
     * @param level player level
     * @param xpIntoLevel the xp into level
     * @param xpForLevel the xp for level
     * @param xpToNextLevel the xp to next level
     * @param nextLevel the next level
     * @param levelFraction the level fraction
     * @param streak the streak
     * @param freezes the freezes
     * @param tokens the tokens
     * @param sessions the sessions
     * @param bestStreak the best streak
     * @param achievements the achievements collection
     * @param unlockedAchievements the unlocked achievements
     * @param totalAchievements the total achievements
     * @param quests the quests collection
     * @param presets the presets collection
     * @param settings the settings
     * @param completedSessions the completed sessions collection
     */
    public ProfileUiState(
            @Nullable String displayName,
            int level,
            long xpIntoLevel,
            long xpForLevel,
            long xpToNextLevel,
            int nextLevel,
            float levelFraction,
            int streak,
            int freezes,
            int tokens,
            int sessions,
            int bestStreak,
            List<AchievementItem> achievements,
            int unlockedAchievements,
            int totalAchievements,
            List<QuestItem> quests,
            List<Preset> presets,
            AppSettings settings,
            List<Session> completedSessions
    ) {
        this.displayName = displayName;
        this.level = level;
        this.xpIntoLevel = xpIntoLevel;
        this.xpForLevel = xpForLevel;
        this.xpToNextLevel = xpToNextLevel;
        this.nextLevel = nextLevel;
        this.levelFraction = levelFraction;
        this.streak = streak;
        this.freezes = freezes;
        this.tokens = tokens;
        this.sessions = sessions;
        this.bestStreak = bestStreak;
        this.achievements = achievements;
        this.unlockedAchievements = unlockedAchievements;
        this.totalAchievements = totalAchievements;
        this.quests = quests;
        this.presets = presets;
        this.settings = settings;
        this.completedSessions = completedSessions;
    }

    @Nullable
    public String getDisplayName() {
        return displayName;
    }

    public int getLevel() {
        return level;
    }

    public long getXpIntoLevel() {
        return xpIntoLevel;
    }

    public long getXpForLevel() {
        return xpForLevel;
    }

    public long getXpToNextLevel() {
        return xpToNextLevel;
    }

    public int getNextLevel() {
        return nextLevel;
    }

    public float getLevelFraction() {
        return levelFraction;
    }

    public int getStreak() {
        return streak;
    }

    public int getFreezes() {
        return freezes;
    }

    public int getTokens() {
        return tokens;
    }

    public int getSessions() {
        return sessions;
    }

    public int getBestStreak() {
        return bestStreak;
    }

    public List<AchievementItem> getAchievements() {
        return achievements;
    }

    public int getUnlockedAchievements() {
        return unlockedAchievements;
    }

    public int getTotalAchievements() {
        return totalAchievements;
    }

    public List<QuestItem> getQuests() {
        return quests;
    }

    public List<Preset> getPresets() {
        return presets;
    }

    public AppSettings getSettings() {
        return settings;
    }

    public List<Session> getCompletedSessions() {
        return completedSessions;
    }

    public boolean isGuest() {
        return displayName == null;
    }
}
