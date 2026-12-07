package com.hush.focus.ui.detail.javaport;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.hush.focus.app.javaport.JavaAppContainer;
import com.hush.focus.data.local.javaport.Session;
import com.hush.focus.data.local.javaport.Sound;
import com.hush.focus.data.repo.javaport.SoundRepository;
import com.hush.focus.ui.design.javaport.PreviewPlayer;

import java.util.Collections;
import java.util.List;

/**
 * Java port of SoundDetailViewModel. The session and preview flows are merged
 * by a MediatorLiveData; the one-shot "missing" check runs on the repository
 * executor.
 */
public class JavaSoundDetailViewModel extends AndroidViewModel {

    private final long soundId;
    private final SoundRepository repository;
    private final PreviewPlayer previewPlayer;

    private final LiveData<Sound> soundSource;
    private final LiveData<List<Session>> sessionsSource;
    private final MutableLiveData<Boolean> missing = new MutableLiveData<>(false);
    private final MediatorLiveData<SoundDetailUiState> uiState = new MediatorLiveData<>();

    public JavaSoundDetailViewModel(Application application, long soundId) {
        super(application);
        this.soundId = soundId;
        JavaAppContainer container = JavaAppContainer.get(application);
        this.repository = container.getSoundRepository();
        this.previewPlayer = container.getPreviewPlayer();

        this.soundSource = repository.sound(soundId);
        this.sessionsSource = repository.sessionsForSound(soundId);
        uiState.setValue(new SoundDetailUiState());
        uiState.addSource(soundSource, sound -> recompute());
        uiState.addSource(sessionsSource, sessions -> recompute());
        uiState.addSource(previewPlayer.getPlayingId(), value -> recompute());
        uiState.addSource(previewPlayer.getIsPlaying(), value -> recompute());
        uiState.addSource(previewPlayer.getPositionMs(), value -> recompute());
        uiState.addSource(previewPlayer.getDurationMs(), value -> recompute());
        uiState.addSource(missing, value -> recompute());

        repository.getSound(soundId).thenAccept(sound -> {
            if (sound == null) {
                missing.postValue(true);
            }
        });
    }

    public LiveData<SoundDetailUiState> getUiState() {
        return uiState;
    }

    private void recompute() {
        Sound sound = soundSource.getValue();
        List<Session> sessions = sessionsSource.getValue();
        uiState.setValue(new SoundDetailUiState(
                sound,
                sessions != null ? sessions : Collections.emptyList(),
                previewPlayer.getPlayingId().getValue(),
                Boolean.TRUE.equals(previewPlayer.getIsPlaying().getValue()),
                previewPlayer.getPositionMs().getValue() != null
                        ? previewPlayer.getPositionMs().getValue()
                        : 0L,
                previewPlayer.getDurationMs().getValue() != null
                        ? previewPlayer.getDurationMs().getValue()
                        : 0L,
                Boolean.TRUE.equals(missing.getValue())
        ));
    }

    public void toggleFavorite() {
        SoundDetailUiState value = uiState.getValue();
        Sound sound = value != null ? value.getSound() : null;
        if (sound == null) {
            return;
        }
        repository.setFavorite(sound.id, !sound.isFavorite);
    }

    public void togglePreview() {
        SoundDetailUiState value = uiState.getValue();
        Sound sound = value != null ? value.getSound() : null;
        if (sound == null) {
            return;
        }
        previewPlayer.toggle(sound);
    }

    public void seekPreview(long positionMs) {
        SoundDetailUiState value = uiState.getValue();
        Long playingId = value != null ? value.getPreviewPlayingId() : null;
        if (playingId == null || playingId != soundId) {
            return;
        }
        previewPlayer.seekTo(positionMs);
    }

    public static final class Factory implements ViewModelProvider.Factory {

        private final Application application;
        private final long soundId;

        public Factory(Application application, long soundId) {
            this.application = application;
            this.soundId = soundId;
        }

        @NonNull
        @Override
        @SuppressWarnings("unchecked")
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            if (modelClass.isAssignableFrom(JavaSoundDetailViewModel.class)) {
                return (T) new JavaSoundDetailViewModel(application, soundId);
            }
            throw new IllegalArgumentException("Unknown ViewModel class");
        }
    }
}
