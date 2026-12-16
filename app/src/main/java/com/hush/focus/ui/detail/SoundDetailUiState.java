package com.hush.focus.ui.detail;

import androidx.annotation.Nullable;

import com.hush.focus.data.local.Session;
import com.hush.focus.data.local.Sound;

import java.util.Collections;
import java.util.List;

/**
 * Data model that holds sound detail ui state values.
 */
public final class SoundDetailUiState {

    @Nullable
    private final Sound sound;
    private final List<Session> sessions;
    @Nullable
    private final Long previewPlayingId;
    private final boolean previewIsPlaying;
    private final long positionMs;
    private final long durationMs;
    private final boolean missing;

    public SoundDetailUiState() {
        this(null, Collections.emptyList(), null, false, 0L, 0L, false);
    }



    /**
     * Creates a new SoundDetailUiState instance.
     *
     * @param sound sound data
     * @param sessions the sessions collection
     * @param previewPlayingId the preview playing id
     * @param previewIsPlaying the preview is playing
     * @param positionMs the position ms
     * @param durationMs the duration ms
     * @param missing the missing
     */
    public SoundDetailUiState(
            @Nullable Sound sound,
            List<Session> sessions,
            @Nullable Long previewPlayingId,
            boolean previewIsPlaying,
            long positionMs,
            long durationMs,
            boolean missing
    ) {
        this.sound = sound;
        this.sessions = sessions;
        this.previewPlayingId = previewPlayingId;
        this.previewIsPlaying = previewIsPlaying;
        this.positionMs = positionMs;
        this.durationMs = durationMs;
        this.missing = missing;
    }

    @Nullable
    public Sound getSound() {
        return sound;
    }

    public List<Session> getSessions() {
        return sessions;
    }

    @Nullable
    public Long getPreviewPlayingId() {
        return previewPlayingId;
    }

    public boolean isPreviewIsPlaying() {
        return previewIsPlaying;
    }

    public long getPositionMs() {
        return positionMs;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public boolean isMissing() {
        return missing;
    }
}
