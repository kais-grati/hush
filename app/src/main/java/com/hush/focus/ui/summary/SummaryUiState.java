package com.hush.focus.ui.summary;

import androidx.annotation.Nullable;

import com.hush.focus.data.local.Pickup;
import com.hush.focus.data.local.PlayerState;
import com.hush.focus.data.local.Session;
import com.hush.focus.data.local.Sound;

import java.util.Collections;
import java.util.List;

/**
 * Data model that holds summary ui state values.
 */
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



    /**
     * Creates a new SummaryUiState instance.
     *
     * @param loading the loading
     * @param session session data
     * @param sound sound data
     * @param pickups the pickups collection
     * @param player the player
     */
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
