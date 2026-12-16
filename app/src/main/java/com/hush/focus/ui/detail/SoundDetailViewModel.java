package com.hush.focus.ui.detail;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.hush.focus.app.AppContainer;
import com.hush.focus.data.local.Session;
import com.hush.focus.data.local.Sound;
import com.hush.focus.data.repo.SoundRepository;
import com.hush.focus.ui.design.PreviewPlayer;

import java.util.Collections;
import java.util.List;

/**
 * ViewModel that exposes state and actions for the sound detail screen.
 */
public class SoundDetailViewModel extends AndroidViewModel {

    private final long soundId;
    private final SoundRepository repository;
    private final PreviewPlayer previewPlayer;

    private final LiveData<Sound> soundSource;
    private final LiveData<List<Session>> sessionsSource;
    private final MutableLiveData<Boolean> missing = new MutableLiveData<>(false);
    private final MediatorLiveData<SoundDetailUiState> uiState = new MediatorLiveData<>();



    /**
     * Creates a new SoundDetailViewModel instance.
     *
     * @param application application instance
     * @param soundId sound identifier
     */
    public SoundDetailViewModel(Application application, long soundId) {
        super(application);
        this.soundId = soundId;
        AppContainer container = AppContainer.get(application);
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



    /**
     * Recompute.
     */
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



    /**
     * Toggles favorite.
     */
    public void toggleFavorite() {
        SoundDetailUiState value = uiState.getValue();
        Sound sound = value != null ? value.getSound() : null;
        if (sound == null) {
            return;
        }
        repository.setFavorite(sound.id, !sound.isFavorite);
    }



    /**
     * Toggles preview.
     */
    public void togglePreview() {
        SoundDetailUiState value = uiState.getValue();
        Sound sound = value != null ? value.getSound() : null;
        if (sound == null) {
            return;
        }
        previewPlayer.toggle(sound);
    }



    /**
     * Seek preview.
     *
     * @param positionMs the position ms
     */
    public void seekPreview(long positionMs) {
        SoundDetailUiState value = uiState.getValue();
        Long playingId = value != null ? value.getPreviewPlayingId() : null;
        if (playingId == null || playingId != soundId) {
            return;
        }
        previewPlayer.seekTo(positionMs);
    }



    /**
     * Factory that creates the surrounding component.
     */
    public static final class Factory implements ViewModelProvider.Factory {

        private final Application application;
        private final long soundId;

        public Factory(Application application, long soundId) {
            this.application = application;
            this.soundId = soundId;
        }



        /**
         * Creates the component.
         *
         * @param modelClass the model class
         * @return the resulting value
         */
        @NonNull
        @Override
        @SuppressWarnings("unchecked")
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            if (modelClass.isAssignableFrom(SoundDetailViewModel.class)) {
                return (T) new SoundDetailViewModel(application, soundId);
            }
            throw new IllegalArgumentException("Unknown ViewModel class");
        }
    }
}
