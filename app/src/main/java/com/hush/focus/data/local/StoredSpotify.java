package com.hush.focus.data.local;

import androidx.annotation.Nullable;

import java.util.Objects;

/**
 * Stored Spotify authorization and selected playlist.
 */
public final class StoredSpotify {

    @Nullable
    private final String accessToken;
    @Nullable
    private final String refreshToken;
    private final long expiresAt;
    @Nullable
    private final String selectedUri;
    @Nullable
    private final String selectedName;
    private final boolean enabled;

    public StoredSpotify() {
        this(null, null, 0L, null, null, false);
    }



    /**
     * Creates a new StoredSpotify instance.
     *
     * @param accessToken the access token
     * @param refreshToken the refresh token
     * @param expiresAt the expires at
     * @param selectedUri the selected uri
     * @param selectedName the selected name
     * @param enabled whether the feature is enabled
     */
    public StoredSpotify(
            @Nullable String accessToken,
            @Nullable String refreshToken,
            long expiresAt,
            @Nullable String selectedUri,
            @Nullable String selectedName,
            boolean enabled
    ) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.expiresAt = expiresAt;
        this.selectedUri = selectedUri;
        this.selectedName = selectedName;
        this.enabled = enabled;
    }

    @Nullable
    public String getAccessToken() {
        return accessToken;
    }

    @Nullable
    public String getRefreshToken() {
        return refreshToken;
    }

    public long getExpiresAt() {
        return expiresAt;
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



    /**
     * Returns whether connected.
     *
     * @return true when the condition holds
     */
    public boolean isConnected() {
        if (refreshToken == null) {
            return false;
        }
        for (int i = 0; i < refreshToken.length(); i++) {
            char c = refreshToken.charAt(i);
            if (!Character.isWhitespace(c) && !Character.isSpaceChar(c)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof StoredSpotify)) {
            return false;
        }
        StoredSpotify that = (StoredSpotify) other;
        return expiresAt == that.expiresAt
                && enabled == that.enabled
                && Objects.equals(accessToken, that.accessToken)
                && Objects.equals(refreshToken, that.refreshToken)
                && Objects.equals(selectedUri, that.selectedUri)
                && Objects.equals(selectedName, that.selectedName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(accessToken, refreshToken, expiresAt, selectedUri, selectedName, enabled);
    }

    @Override
    public String toString() {
        return "StoredSpotify("
                + "accessToken=" + accessToken
                + ", refreshToken=" + refreshToken
                + ", expiresAt=" + expiresAt
                + ", selectedUri=" + selectedUri
                + ", selectedName=" + selectedName
                + ", enabled=" + enabled
                + ")";
    }
}
