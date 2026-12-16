package com.hush.focus.data.spotify;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Observable Spotify connection and playback selection state.
 */
public final class SpotifyState {

    private final boolean configured;
    private final boolean connected;
    private final boolean connecting;
    @Nullable
    private final String userName;
    @Nullable
    private final Boolean premium;
    private final List<SpotifyPlaylist> playlists;
    @Nullable
    private final String selectedUri;
    @Nullable
    private final String selectedName;
    private final boolean enabled;
    @Nullable
    private final String error;



    /**
     * Creates a new SpotifyState instance.
     *
     * @param configured the configured
     */
    public SpotifyState(boolean configured) {
        this(
                configured,
                false,
                false,
                null,
                null,
                Collections.emptyList(),
                null,
                null,
                false,
                null
        );
    }



    /**
     * Creates a new SpotifyState instance.
     *
     * @param configured the configured
     * @param connected the connected
     * @param connecting the connecting
     * @param userName the user name
     * @param premium the premium
     * @param playlists the playlists collection
     * @param selectedUri the selected uri
     * @param selectedName the selected name
     * @param enabled whether the feature is enabled
     * @param error the error
     */
    public SpotifyState(
            boolean configured,
            boolean connected,
            boolean connecting,
            @Nullable String userName,
            @Nullable Boolean premium,
            List<SpotifyPlaylist> playlists,
            @Nullable String selectedUri,
            @Nullable String selectedName,
            boolean enabled,
            @Nullable String error
    ) {
        this.configured = configured;
        this.connected = connected;
        this.connecting = connecting;
        this.userName = userName;
        this.premium = premium;
        this.playlists = Collections.unmodifiableList(new ArrayList<>(playlists));
        this.selectedUri = selectedUri;
        this.selectedName = selectedName;
        this.enabled = enabled;
        this.error = error;
    }

    public boolean isConfigured() {
        return configured;
    }

    public boolean isConnected() {
        return connected;
    }

    public boolean isConnecting() {
        return connecting;
    }

    @Nullable
    public String getUserName() {
        return userName;
    }

    @Nullable
    public Boolean getPremium() {
        return premium;
    }

    public List<SpotifyPlaylist> getPlaylists() {
        return playlists;
    }

    @Nullable
    public String getSelectedUri() {
        return selectedUri;
    }

    @Nullable
    public String getSelectedName() {
        return selectedName;
    }

    public boolean isEnabled() {
        return enabled;
    }

    @Nullable
    public String getError() {
        return error;
    }

    public boolean canPlay() {
        return connected && selectedUri != null;
    }

    public Builder toBuilder() {
        return new Builder(this);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SpotifyState)) {
            return false;
        }
        SpotifyState that = (SpotifyState) other;
        return configured == that.configured
                && connected == that.connected
                && connecting == that.connecting
                && enabled == that.enabled
                && Objects.equals(userName, that.userName)
                && Objects.equals(premium, that.premium)
                && Objects.equals(playlists, that.playlists)
                && Objects.equals(selectedUri, that.selectedUri)
                && Objects.equals(selectedName, that.selectedName)
                && Objects.equals(error, that.error);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                configured,
                connected,
                connecting,
                userName,
                premium,
                playlists,
                selectedUri,
                selectedName,
                enabled,
                error
        );
    }

    @Override
    public String toString() {
        return "SpotifyState(configured=" + configured
                + ", connected=" + connected
                + ", connecting=" + connecting
                + ", userName=" + userName
                + ", premium=" + premium
                + ", playlists=" + playlists
                + ", selectedUri=" + selectedUri
                + ", selectedName=" + selectedName
                + ", enabled=" + enabled
                + ", error=" + error
                + ")";
    }



    /**
     * Copy-with helper used by the repository's state updates.
     */
    public static final class Builder {

        private boolean configured;
        private boolean connected;
        private boolean connecting;
        @Nullable
        private String userName;
        @Nullable
        private Boolean premium;
        private List<SpotifyPlaylist> playlists = Collections.emptyList();
        @Nullable
        private String selectedUri;
        @Nullable
        private String selectedName;
        private boolean enabled;
        @Nullable
        private String error;



        /**
         * Creates a new Builder instance.
         *
         * @param state state to render
         */
        private Builder(SpotifyState state) {
            this.configured = state.configured;
            this.connected = state.connected;
            this.connecting = state.connecting;
            this.userName = state.userName;
            this.premium = state.premium;
            this.playlists = state.playlists;
            this.selectedUri = state.selectedUri;
            this.selectedName = state.selectedName;
            this.enabled = state.enabled;
            this.error = state.error;
        }

        public Builder connected(boolean value) {
            this.connected = value;
            return this;
        }

        public Builder connecting(boolean value) {
            this.connecting = value;
            return this;
        }

        public Builder userName(@Nullable String value) {
            this.userName = value;
            return this;
        }

        public Builder premium(@Nullable Boolean value) {
            this.premium = value;
            return this;
        }

        public Builder playlists(List<SpotifyPlaylist> value) {
            this.playlists = value;
            return this;
        }

        public Builder selectedUri(@Nullable String value) {
            this.selectedUri = value;
            return this;
        }

        public Builder selectedName(@Nullable String value) {
            this.selectedName = value;
            return this;
        }

        public Builder enabled(boolean value) {
            this.enabled = value;
            return this;
        }

        public Builder error(@Nullable String value) {
            this.error = value;
            return this;
        }



        /**
         * Builds the resulting object.
         *
         * @return the resulting value
         */
        public SpotifyState build() {
            return new SpotifyState(
                    configured,
                    connected,
                    connecting,
                    userName,
                    premium,
                    playlists,
                    selectedUri,
                    selectedName,
                    enabled,
                    error
            );
        }
    }
}
