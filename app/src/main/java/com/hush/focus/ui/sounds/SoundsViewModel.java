package com.hush.focus.ui.sounds;

import android.app.Application;

import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.hush.focus.app.AppContainer;
import com.hush.focus.data.local.PlayerState;
import com.hush.focus.data.local.Sound;
import com.hush.focus.data.repo.SoundRepository;
import com.hush.focus.data.repo.SyncResult;
import com.hush.focus.data.sync.SyncState;
import com.hush.focus.data.sync.SyncStatus;
import com.hush.focus.ui.design.PreviewPlayer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * ViewModel that exposes state and actions for the sounds screen.
 */
public class SoundsViewModel extends AndroidViewModel {

    private static final String NATURE = "Nature";
    private static final String URBAN = "Urban";
    private static final String NOISE = "Noise";

    private final SoundRepository repository;
    private final PreviewPlayer previewPlayer;

    private final MutableLiveData<SoundsViewModelFilter> filter =
            new MutableLiveData<>(SoundsViewModelFilter.ALL);
    private final MutableLiveData<Boolean> refreshing = new MutableLiveData<>(false);
    private final MutableLiveData<String> syncError = new MutableLiveData<>();
    private final MutableLiveData<Long> lastUpdated = new MutableLiveData<>();
    private final MutableLiveData<SyncStatus> syncStatus =
            new MutableLiveData<>(SyncState.getStatusValue());
    private final MediatorLiveData<SoundsUiState> uiState = new MediatorLiveData<>();

    private boolean initialSyncRequested = false;
    private boolean soundsEmitted = false;



    /**
     * Creates a new SoundsViewModel instance.
     *
     * @param application application instance
     */
    public SoundsViewModel(Application application) {
        super(application);
        AppContainer container = AppContainer.get(application);
        this.repository = container.getSoundRepository();
        this.previewPlayer = container.getPreviewPlayer();

        uiState.setValue(new SoundsUiState());
        uiState.addSource(repository.getSounds(), sounds -> {
            soundsEmitted = true;
            recompute();
            maybeRequestInitialSync(sounds);
        });
        uiState.addSource(filter, value -> recompute());
        uiState.addSource(refreshing, value -> recompute());
        uiState.addSource(syncError, value -> recompute());
        uiState.addSource(lastUpdated, value -> recompute());
        uiState.addSource(syncStatus, value -> recompute());
        uiState.addSource(container.getOnline(), value -> recompute());
        uiState.addSource(container.getPlayerRepository().getPlayer(), value -> recompute());
        uiState.addSource(previewPlayer.getPlayingId(), value -> recompute());
        uiState.addSource(previewPlayer.getIsPlaying(), value -> recompute());
        uiState.addSource(SyncState.getStatus(), status -> {
            syncStatus.setValue(status);
            if (status instanceof SyncStatus.Ready) {
                lastUpdated.setValue(((SyncStatus.Ready) status).getLastSyncedAt());
                syncError.setValue(null);
            } else if (status instanceof SyncStatus.Error) {
                syncError.setValue(((SyncStatus.Error) status).getMessage());
            } else if (status instanceof SyncStatus.Syncing) {
                syncError.setValue(null);
            }
            recompute();
        });

        repository.lastSyncedAt().thenAccept(value -> lastUpdated.postValue(value));
    }

    public LiveData<SoundsUiState> getUiState() {
        return uiState;
    }

    public SoundsUiState getUiStateValue() {
        SoundsUiState value = uiState.getValue();
        return value != null ? value : new SoundsUiState();
    }

    public void setFilter(SoundsViewModelFilter value) {
        filter.setValue(value);
    }



    /**
     * Reloads the current data.
     */
    public void refresh() {
        Boolean busy = refreshing.getValue();
        if (busy != null && busy) {
            return;
        }
        refreshing.setValue(true);
        syncError.setValue(null);
        repository.sync().whenComplete((result, error) -> {
            SyncResult resolved = result;
            if (resolved == null) {
                resolved = new SyncResult.Failure(
                        error != null && error.getMessage() != null ? error.getMessage() : ""
                );
            }
            if (resolved instanceof SyncResult.Success) {
                syncError.postValue(null);
                repository.lastSyncedAt().thenAccept(value -> lastUpdated.postValue(value));
            } else {
                String message = ((SyncResult.Failure) resolved).getMessage();
                syncError.postValue(message != null && !message.trim().isEmpty()
                        ? message
                        : "sync failed");
            }
            refreshing.postValue(false);
        });
    }

    public void togglePreview(Sound sound) {
        previewPlayer.toggle(sound);
    }



    /**
     * Maybe request initial sync.
     *
     * @param sounds the sounds collection
     */
    private void maybeRequestInitialSync(@Nullable List<Sound> sounds) {
        boolean hasCachedSounds = sounds != null && !sounds.isEmpty();
        SyncStatus status = syncStatus.getValue();
        if (!hasCachedSounds && !initialSyncRequested && !(status instanceof SyncStatus.Syncing)) {
            initialSyncRequested = true;
            refresh();
        }
    }



    /**
     * Recompute.
     */
    private void recompute() {
        if (!soundsEmitted) {
            return;
        }
        List<Sound> all = repository.getSounds().getValue();
        if (all == null) {
            all = Collections.emptyList();
        }
        SoundsViewModelFilter selected = filter.getValue();
        if (selected == null) {
            selected = SoundsViewModelFilter.ALL;
        }
        List<Sound> visible = new ArrayList<>();
        for (Sound sound : all) {
            boolean include;
            switch (selected) {
                case NATURE:
                    include = NATURE.equalsIgnoreCase(sound.groupTag);
                    break;
                case URBAN:
                    include = URBAN.equalsIgnoreCase(sound.groupTag);
                    break;
                case NOISE:
                    include = NOISE.equalsIgnoreCase(sound.groupTag);
                    break;
                case FAVOURITES:
                    include = sound.isFavorite;
                    break;
                case ALL:
                default:
                    include = true;
                    break;
            }
            if (include) {
                visible.add(sound);
            }
        }

        Boolean isRefreshing = refreshing.getValue();
        SyncStatus status = syncStatus.getValue();
        boolean freshLoading = all.isEmpty()
                && (status instanceof SyncStatus.Syncing
                || (isRefreshing != null && isRefreshing));

        PlayerState player = AppContainer.get(getApplication())
                .getPlayerRepository()
                .getPlayer()
                .getValue();
        int level = player != null ? Math.max(player.level, 1) : 1;
        Boolean online = AppContainer.get(getApplication())
                .getOnline()
                .getValue();

        uiState.setValue(new SoundsUiState(
                visible,
                selected,
                isRefreshing != null && isRefreshing,
                freshLoading,
                online == null || online,
                lastUpdated.getValue(),
                syncError.getValue(),
                previewPlayer.getPlayingId().getValue(),
                Boolean.TRUE.equals(previewPlayer.getIsPlaying().getValue()),
                level
        ));
    }
}
