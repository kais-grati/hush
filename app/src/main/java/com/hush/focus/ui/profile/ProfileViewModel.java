package com.hush.focus.ui.profile;

import android.app.Application;

import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.hush.focus.app.AppContainer;
import com.hush.focus.app.SettingsRepository;
import com.hush.focus.data.local.Achievement;
import com.hush.focus.data.local.AppSettings;
import com.hush.focus.data.local.PlayerState;
import com.hush.focus.data.local.Preset;
import com.hush.focus.data.local.Quest;
import com.hush.focus.data.local.Session;
import com.hush.focus.data.local.User;
import com.hush.focus.data.repo.AchievementCatalog;
import com.hush.focus.data.repo.AuthRepository;
import com.hush.focus.data.repo.PlayerRepository;
import com.hush.focus.data.repo.PresetRepository;
import com.hush.focus.data.repo.SessionRepository;
import com.hush.focus.domain.LevelCurve;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * ViewModel that exposes state and actions for the profile screen.
 */
public class ProfileViewModel extends AndroidViewModel {

    private final PlayerRepository playerRepository;
    private final PresetRepository presetRepository;
    private final SessionRepository sessionRepository;
    private final AuthRepository authRepository;
    private final SettingsRepository settingsRepository;

    private final String todayKey = LocalDate.now().toString();

    private final MutableLiveData<ProfileEvent> events = new MutableLiveData<>();
    private final MediatorLiveData<ProfileUiState> uiState = new MediatorLiveData<>();
    private final LiveData<List<Quest>> questsSource;

    private AppSettings lastSettings = new AppSettings();



    /**
     * Creates a new ProfileViewModel instance.
     *
     * @param application application instance
     */
    public ProfileViewModel(Application application) {
        super(application);
        AppContainer container = AppContainer.get(application);
        this.playerRepository = container.getPlayerRepository();
        this.presetRepository = container.getPresetRepository();
        this.sessionRepository = container.getSessionRepository();
        this.authRepository = container.getAuthRepository();
        this.settingsRepository = container.getSettingsRepository();

        this.questsSource = playerRepository.quests(todayKey);
        uiState.setValue(new ProfileUiState());
        uiState.addSource(playerRepository.getPlayer(), value -> recompute());
        uiState.addSource(playerRepository.getAchievements(), value -> recompute());
        uiState.addSource(questsSource, value -> recompute());
        uiState.addSource(authRepository.getUser(), value -> recompute());
        uiState.addSource(presetRepository.getPresets(), value -> recompute());
        uiState.addSource(settingsRepository.getSettings(), value -> {
            if (value != null) {
                lastSettings = value;
            }
            recompute();
        });
        uiState.addSource(sessionRepository.getCompletedSessions(), value -> recompute());

        playerRepository.ensureDailyQuests();
    }

    public LiveData<ProfileUiState> getUiState() {
        return uiState;
    }

    public LiveData<ProfileEvent> getEvents() {
        return events;
    }

    public void clearEvent() {
        events.setValue(null);
    }



    /**
     * Claims quest.
     *
     * @param id record identifier
     */
    public void claimQuest(long id) {
        playerRepository.claimQuest(id).thenAccept(result -> {
            if (result != null && result.isSuccess()) {
                events.postValue(new ProfileEvent.QuestClaimed(result));
            }
        });
    }

    public void savePreset(Preset preset) {
        presetRepository.save(preset);
    }

    public void deletePreset(Preset preset) {
        presetRepository.delete(preset);
    }

    public void setStrictDefault(boolean enabled) {
        settingsRepository.setDefaultStrict(enabled);
    }

    public void setHaptics(boolean enabled) {
        settingsRepository.setHaptics(enabled);
    }

    public void setSoundOnStart(boolean enabled) {
        settingsRepository.setSoundOnStart(enabled);
    }

    public void setGraceSec(int seconds) {
        settingsRepository.setGraceSec(seconds);
    }

    public void signOut() {
        authRepository.signOut().thenRun(() ->
                events.postValue(new ProfileEvent.SignedOut())
        );
    }



    /**
     * Recompute.
     */
    private void recompute() {
        PlayerState player = playerRepository.getPlayer().getValue();
        List<Achievement> achievements = playerRepository.getAchievements().getValue();
        List<Quest> quests = questsSource.getValue();
        User user = authRepository.getUser().getValue();
        List<Preset> presets = presetRepository.getPresets().getValue();
        List<Session> sessions = sessionRepository.getCompletedSessions().getValue();
        uiState.setValue(toUiState(
                player,
                achievements != null ? achievements : Collections.emptyList(),
                quests != null ? quests : Collections.emptyList(),
                user,
                presets != null ? presets : Collections.emptyList(),
                lastSettings,
                sessions != null ? sessions : Collections.emptyList()
        ));
    }



    /**
     * To ui state.
     *
     * @param player the player
     * @param achievements the achievements collection
     * @param quests the quests collection
     * @param user the user
     * @param presets the presets collection
     * @param settings the settings
     * @param completedSessions the completed sessions collection
     * @return the resulting value
     */
    private ProfileUiState toUiState(
            @Nullable PlayerState player,
            List<Achievement> achievements,
            List<Quest> quests,
            @Nullable User user,
            List<Preset> presets,
            AppSettings settings,
            List<Session> completedSessions
    ) {
        long xp = player != null ? player.xp : 0L;
        LevelCurve.LevelProgress levelProgress = LevelCurve.progress(xp);

        Set<String> unlockedIds = new HashSet<>();
        for (Achievement achievement : achievements) {
            if (achievement.unlockedAt != null) {
                unlockedIds.add(achievement.id);
            }
        }
        List<AchievementItem> items = new ArrayList<>();
        for (String id : AchievementCatalog.allIds()) {
            items.add(new AchievementItem(id, unlockedIds.contains(id)));
        }
        int unlockedCount = 0;
        for (AchievementItem item : items) {
            if (item.isUnlocked()) {
                unlockedCount++;
            }
        }

        List<QuestItem> questItems = new ArrayList<>();
        for (Quest quest : quests) {
            questItems.add(new QuestItem(
                    quest.id,
                    quest.type,
                    quest.target,
                    quest.progress,
                    quest.xpReward,
                    quest.claimed
            ));
        }

        return new ProfileUiState(
                user != null ? user.displayName : null,
                levelProgress.getLevel(),
                levelProgress.getXpIntoLevel(),
                Math.max(levelProgress.getNextThreshold() - levelProgress.getCurrentThreshold(), 0L),
                levelProgress.getXpForNextLevel(),
                levelProgress.getLevel() + 1,
                levelProgress.getFraction(),
                player != null ? player.streak : 0,
                player != null ? player.freezes : 0,
                player != null ? player.tokens : 0,
                completedSessions.size(),
                player != null ? player.bestStreak : 0,
                items,
                unlockedCount,
                items.size(),
                questItems,
                presets,
                settings,
                completedSessions
        );
    }
}
