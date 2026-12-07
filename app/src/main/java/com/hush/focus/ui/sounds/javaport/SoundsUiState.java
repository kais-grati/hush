package com.hush.focus.ui.sounds.javaport;

import androidx.annotation.Nullable;

import com.hush.focus.data.local.javaport.Sound;

import java.util.Collections;
import java.util.List;

/** Java mirror of the Kotlin {@code SoundsViewModel.UiState} data class. */
public final class SoundsUiState {

    private final List<Sound> sounds;
    private final SoundsViewModelFilter filter;
    private final boolean refreshing;
    private final boolean initialLoading;
    private final boolean online;
    @Nullable
    private final Long lastUpdated;
    @Nullable
    private final String syncError;
    @Nullable
    private final Long previewPlayingId;
    private final boolean previewIsPlaying;
    private final int playerLevel;

    public SoundsUiState() {
        this(
                Collections.emptyList(),
                SoundsViewModelFilter.ALL,
                false,
                true,
                true,
                null,
                null,
                null,
                false,
                1
        );
    }

    public SoundsUiState(
            List<Sound> sounds,
            SoundsViewModelFilter filter,
            boolean refreshing,
            boolean initialLoading,
            boolean online,
            @Nullable Long lastUpdated,
            @Nullable String syncError,
            @Nullable Long previewPlayingId,
            boolean previewIsPlaying,
            int playerLevel
    ) {
        this.sounds = sounds;
        this.filter = filter;
        this.refreshing = refreshing;
        this.initialLoading = initialLoading;
        this.online = online;
        this.lastUpdated = lastUpdated;
        this.syncError = syncError;
        this.previewPlayingId = previewPlayingId;
        this.previewIsPlaying = previewIsPlaying;
        this.playerLevel = playerLevel;
    }

    public List<Sound> getSounds() {
        return sounds;
    }

    public SoundsViewModelFilter getFilter() {
        return filter;
    }

    public boolean isRefreshing() {
        return refreshing;
    }

    public boolean isInitialLoading() {
        return initialLoading;
    }

    public boolean isOnline() {
        return online;
    }

    @Nullable
    public Long getLastUpdated() {
        return lastUpdated;
    }

    @Nullable
    public String getSyncError() {
        return syncError;
    }

    @Nullable
    public Long getPreviewPlayingId() {
        return previewPlayingId;
    }

    public boolean isPreviewIsPlaying() {
        return previewIsPlaying;
    }

    public int getPlayerLevel() {
        return playerLevel;
    }
}
