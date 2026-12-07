package com.hush.focus.data.spotify.javaport;

import com.google.gson.annotations.SerializedName;

/** Body of {@link SpotifyErrorEnvelope}. */
public final class SpotifyErrorBody {

    @SerializedName("status")
    public int status;

    @SerializedName("message")
    public String message = "";
}
