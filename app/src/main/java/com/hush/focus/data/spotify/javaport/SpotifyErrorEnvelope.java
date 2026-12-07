package com.hush.focus.data.spotify.javaport;

import com.google.gson.annotations.SerializedName;

/** Spotify's error envelope, used to surface its message in exceptions. */
public final class SpotifyErrorEnvelope {

    @SerializedName("error")
    public SpotifyErrorBody error;
}
