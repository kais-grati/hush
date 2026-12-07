package com.hush.focus.ui.timer.javaport;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.hush.focus.R;
import com.hush.focus.app.javaport.JavaAppContainer;
import com.hush.focus.app.javaport.SettingsRepository;
import com.hush.focus.data.local.javaport.AppSettings;
import com.hush.focus.data.local.javaport.PlayerState;
import com.hush.focus.data.local.javaport.Preset;
import com.hush.focus.data.local.javaport.Sound;
import com.hush.focus.data.repo.javaport.PresetRepository;
import com.hush.focus.data.repo.javaport.SpotifyRepository;
import com.hush.focus.data.spotify.javaport.SpotifyState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Java port of TimerViewModel: StateFlow combine becomes one MediatorLiveData
 * that recomputes the same TimerUiState from LiveData sources.
 */
public class JavaTimerViewModel extends AndroidViewModel {

    private final PresetRepository presetRepository;
    private final SettingsRepository settingsRepository;
    private final SpotifyRepository spotifyRepository;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final MutableLiveData<Integer> plannedSec = new MutableLiveData<>(25 * 60);
    private final MutableLiveData<Boolean> strict = new MutableLiveData<>(false);
    private final MutableLiveData<Integer> graceSec = new MutableLiveData<>(10);
    private final MutableLiveData<Boolean> haptics = new MutableLiveData<>(true);
    private final MutableLiveData<Long> selectedSoundId = new MutableLiveData<>();
    private final MediatorLiveData<TimerUiState> state = new MediatorLiveData<>();

    private boolean settingsLoaded = false;
    private boolean pendingSoundApplied = false;
    private boolean selectingSound = false;

    public JavaTimerViewModel(Application application) {
        super(application);
        JavaAppContainer container = JavaAppContainer.get(application);
        this.presetRepository = container.getPresetRepository();
        this.settingsRepository = container.getSettingsRepository();
        this.spotifyRepository = container.getSpotifyRepository();

        state.setValue(new TimerUiState());
        state.addSource(plannedSec, value -> recompute());
        state.addSource(strict, value -> recompute());
        state.addSource(graceSec, value -> recompute());
        state.addSource(haptics, value -> recompute());
        state.addSource(selectedSoundId, value -> recompute());
        state.addSource(container.getPresetRepository().getPresets(), value -> recompute());
        state.addSource(container.getSoundRepository().getSounds(), value -> recompute());
        state.addSource(container.getPlayerRepository().getPlayer(), value -> recompute());
        state.addSource(container.getSpotifyRepository().getState(), value -> recompute());
        state.addSource(settingsRepository.getSettings(), this::onSettings);
    }

    public LiveData<TimerUiState> getState() {
        return state;
    }

    private void onSettings(@Nullable AppSettings settings) {
        if (settings == null) {
            return;
        }
        graceSec.setValue(settings.getGraceSec());
        haptics.setValue(settings.isHaptics());
        if (!settingsLoaded) {
            settingsLoaded = true;
            strict.setValue(settings.isDefaultStrict());
        }
        Long pending = settings.getPendingSoundId();
        if (!pendingSoundApplied && pending != null) {
            pendingSoundApplied = true;
            selectedSoundId.setValue(pending);
            settingsRepository.setPendingSound(null);
        }
    }

    private void recompute() {
        List<Preset> presets = presetRepository.getPresets().getValue();
        if (presets == null) {
            presets = Collections.emptyList();
        }
        List<Sound> sounds = soundList();
        PlayerState player = playerValue();
        int level = player != null ? Math.max(player.level, 1) : 1;
        int streak = player != null ? player.streak : 0;
        int tokens = player != null ? player.tokens : 2;

        Long soundId = selectedSoundId.getValue();
        Sound chosen = null;
        if (soundId != null) {
            for (Sound sound : sounds) {
                if (sound.id == soundId) {
                    chosen = sound;
                    break;
                }
            }
        }
        if (chosen == null) {
            for (Sound sound : sounds) {
                if (sound.requiredLevel <= level) {
                    chosen = sound;
                    break;
                }
            }
        }
        if (soundId == null && chosen != null && !selectingSound) {
            selectingSound = true;
            selectedSoundId.setValue(chosen.id);
            selectingSound = false;
        }

        SpotifyState spotify = spotifyRepository.getState().getValue();
        boolean unlocked = level >= SpotifyRepository.UNLOCK_LEVEL;
        boolean spotifyActive = unlocked
                && spotify != null
                && spotify.isConnected()
                && spotify.isEnabled()
                && spotify.getSelectedUri() != null;

        Integer planned = plannedSec.getValue();
        Integer grace = graceSec.getValue();
        Boolean strictMode = strict.getValue();
        Boolean hapticsEnabled = haptics.getValue();
        state.setValue(new TimerUiState(
                planned != null ? planned : 25 * 60,
                new ArrayList<>(presets),
                chosen,
                level,
                streak,
                tokens,
                strictMode != null && strictMode,
                grace != null ? grace : 10,
                hapticsEnabled == null || hapticsEnabled,
                spotifyActive,
                unlocked,
                spotify != null && spotify.isConnected(),
                spotify != null ? spotify.getSelectedName() : null,
                spotify != null ? spotify.getSelectedUri() : null
        ));
    }

    private List<Sound> soundList() {
        LiveData<List<Sound>> source =
                JavaAppContainer.get(getApplication()).getSoundRepository().getSounds();
        List<Sound> sounds = source.getValue();
        return sounds != null ? sounds : Collections.emptyList();
    }

    @Nullable
    private PlayerState playerValue() {
        return JavaAppContainer.get(getApplication())
                .getPlayerRepository()
                .getPlayer()
                .getValue();
    }

    public void setDuration(int seconds) {
        plannedSec.setValue(Math.max(60, Math.min(seconds, 180 * 60)));
    }

    public void selectPreset(Preset preset) {
        plannedSec.setValue(Math.max(60, Math.min(preset.minutes * 60, 180 * 60)));
        strict.setValue(preset.strict);
        if (preset.soundId != null) {
            selectedSoundId.setValue(preset.soundId);
        }
    }

    public void setStrict(boolean enabled) {
        strict.setValue(enabled);
    }

    public void selectSound(Sound sound) {
        selectedSoundId.setValue(sound.id);
    }

    public void selectSoundId(long id) {
        selectedSoundId.setValue(id);
    }

    public void createCustomPreset(int minutes, final OnPresetCreated onCreated) {
        final int safeMinutes = Math.max(1, Math.min(minutes, 180));
        final Preset preset = new Preset();
        preset.name = getApplication().getString(
                R.string.timer_preset_custom_name,
                safeMinutes
        );
        preset.minutes = safeMinutes;
        Sound selected = currentSelectedSound();
        preset.soundId = selected != null ? selected.id : null;
        Boolean strictMode = strict.getValue();
        preset.strict = strictMode != null && strictMode;
        presetRepository.save(preset).thenAccept(id -> mainHandler.post(() -> {
            if (id != null && id > 0L) {
                plannedSec.setValue(safeMinutes * 60);
                onCreated.onCreated(safeMinutes);
            }
        }));
    }

    @Nullable
    private Sound currentSelectedSound() {
        TimerUiState value = state.getValue();
        return value != null ? value.getSelectedSound() : null;
    }

    public void refreshDailyState() {
        JavaAppContainer.get(getApplication()).getPlayerRepository().refreshDailyState();
    }

    public interface OnPresetCreated {
        void onCreated(int minutes);
    }
}
