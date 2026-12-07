package com.hush.focus.data.spotify.javaport;

/** Spotify Web API / authorization error with Spotify's HTTP status. */
public final class SpotifyException extends RuntimeException {

    private final int statusCode;

    public SpotifyException(String message) {
        this(message, 0);
    }

    public SpotifyException(String message, int statusCode) {
        super(message);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
