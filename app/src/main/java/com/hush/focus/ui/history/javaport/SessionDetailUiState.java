package com.hush.focus.ui.history.javaport;

import androidx.annotation.Nullable;

import com.hush.focus.data.local.javaport.Pickup;
import com.hush.focus.data.local.javaport.Session;

import java.util.Collections;
import java.util.List;

/** Java mirror of the Kotlin {@code SessionDetailUiState} data class. */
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
