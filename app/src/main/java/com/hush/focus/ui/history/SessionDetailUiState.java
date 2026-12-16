package com.hush.focus.ui.history;

import androidx.annotation.Nullable;

import com.hush.focus.data.local.Pickup;
import com.hush.focus.data.local.Session;

import java.util.Collections;
import java.util.List;

/**
 * Data model that holds session detail ui state values.
 */
public final class SessionDetailUiState {

    @Nullable
    private final Session session;
    private final List<Pickup> pickups;
    @Nullable
    private final String soundName;
    private final boolean loaded;

    public SessionDetailUiState() {
        this(null, Collections.emptyList(), null, false);
    }



    /**
     * Creates a new SessionDetailUiState instance.
     *
     * @param session session data
     * @param pickups the pickups collection
     * @param soundName the sound name
     * @param loaded the loaded
     */
    public SessionDetailUiState(
            @Nullable Session session,
            List<Pickup> pickups,
            @Nullable String soundName,
            boolean loaded
    ) {
        this.session = session;
        this.pickups = pickups;
        this.soundName = soundName;
        this.loaded = loaded;
    }

    @Nullable
    public Session getSession() {
        return session;
    }

    public List<Pickup> getPickups() {
        return pickups;
    }

    @Nullable
    public String getSoundName() {
        return soundName;
    }

    public boolean isLoaded() {
        return loaded;
    }
}
