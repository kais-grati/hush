package com.hush.focus.ui.summary.javaport;

import androidx.annotation.Nullable;

import com.hush.focus.data.local.javaport.Pickup;
import com.hush.focus.data.local.javaport.PlayerState;
import com.hush.focus.data.local.javaport.Session;
import com.hush.focus.data.local.javaport.Sound;

import java.util.Collections;
import java.util.List;

/** Java mirror of the Kotlin {@code SummaryUiState} data class. */
public final class SummaryUiState {

    private final boolean loading;
    @Nullable
    private final Session session;
    @Nullable
    private final Sound sound;
    private final List<Pickup> pickups;
    @Nullable
    private final PlayerState player;

    public SummaryUiState() {
        this(true, null, null, Collections.emptyList(), null);
    }

    public SummaryUiState(
            boolean loading,
            @Nullable Session session,
            @Nullable Sound sound,
            List<Pickup> pickups,
            @Nullable PlayerState player
    ) {
        this.loading = loading;
        this.session = session;
        this.sound = sound;
        this.pickups = pickups;
        this.player = player;
    }

    public boolean isLoading() {
        return loading;
    }

    @Nullable
    public Session getSession() {
        return session;
    }

    @Nullable
    public Sound getSound() {
        return sound;
    }

    public List<Pickup> getPickups() {
        return pickups;
    }

    @Nullable
    public PlayerState getPlayer() {
        return player;
    }
}
