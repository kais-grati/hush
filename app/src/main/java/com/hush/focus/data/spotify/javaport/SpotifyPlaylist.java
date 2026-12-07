package com.hush.focus.data.spotify.javaport;

import java.util.Objects;

/** A playlist the user can choose as the focus soundtrack. */
public final class SpotifyPlaylist {

    private final String uri;
    private final String name;

    public SpotifyPlaylist(String uri, String name) {
        this.uri = uri;
        this.name = name;
    }

    public String getUri() {
        return uri;
    }

    public String getName() {
        return name;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SpotifyPlaylist)) {
            return false;
        }
        SpotifyPlaylist that = (SpotifyPlaylist) other;
        return Objects.equals(uri, that.uri) && Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(uri, name);
    }

    @Override
    public String toString() {
        return "SpotifyPlaylist(uri=" + uri + ", name=" + name + ")";
    }
}
