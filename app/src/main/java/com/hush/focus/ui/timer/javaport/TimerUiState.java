package com.hush.focus.ui.timer.javaport;

import androidx.annotation.Nullable;

import com.hush.focus.data.local.javaport.Preset;
import com.hush.focus.data.local.javaport.Sound;

/** Java mirror of the Kotlin {@code TimerUiState} data class. */
public final class TimerUiState {

    private final int plannedSec;
    private final java.util.List<Preset> presets;
    @Nullable
    private final Sound selectedSound;
    private final int level;
    private final int streak;
    private final int tokens;
    private final boolean strict;
    private final int graceSec;
    private final boolean haptics;
    private final boolean spotifyActive;
    private final boolean spotifyUnlocked;
    private final boolean spotifyConnected;
    @Nullable
    private final String spotifyPlaylistName;
    @Nullable
    private final String spotifyUri;

    public TimerUiState() {
        this(
                25 * 60,
                java.util.Collections.emptyList(),
                null,
                1,
                0,
                2,
                false,
                10,
                true,
                false,
                false,
                false,
                null,
                null
        );
    }

    public TimerUiState(
            int plannedSec,
            java.util.List<Preset> presets,
            @Nullable Sound selectedSound,
            int level,
            int streak,
            int tokens,
            boolean strict,
            int graceSec,
            boolean haptics,
            boolean spotifyActive,
            boolean spotifyUnlocked,
            boolean spotifyConnected,
            @Nullable String spotifyPlaylistName,
            @Nullable String spotifyUri
    ) {
        this.plannedSec = plannedSec;
        this.presets = presets;
        this.selectedSound = selectedSound;
        this.level = level;
        this.streak = streak;
        this.tokens = tokens;
        this.strict = strict;
        this.graceSec = graceSec;
        this.haptics = haptics;
        this.spotifyActive = spotifyActive;
        this.spotifyUnlocked = spotifyUnlocked;
        this.spotifyConnected = spotifyConnected;
        this.spotifyPlaylistName = spotifyPlaylistName;
        this.spotifyUri = spotifyUri;
    }

    public int getPlannedSec() {
        return plannedSec;
    }

    public java.util.List<Preset> getPresets() {
        return presets;
    }

    @Nullable
    public Sound getSelectedSound() {
        return selectedSound;
    }

    public int getLevel() {
        return level;
    }

    public int getStreak() {
        return streak;
    }

    public int getTokens() {
        return tokens;
    }

    public boolean isStrict() {
        return strict;
    }

    public int getGraceSec() {
        return graceSec;
    }

    public boolean isHaptics() {
        return haptics;
    }

    public boolean isSpotifyActive() {
        return spotifyActive;
    }

    public boolean isSpotifyUnlocked() {
        return spotifyUnlocked;
    }

    public boolean isSpotifyConnected() {
        return spotifyConnected;
    }

    @Nullable
    public String getSpotifyPlaylistName() {
        return spotifyPlaylistName;
    }

    @Nullable
    public String getSpotifyUri() {
        return spotifyUri;
    }
}
