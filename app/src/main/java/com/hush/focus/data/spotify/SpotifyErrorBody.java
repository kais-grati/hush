package com.hush.focus.data.spotify;

import com.google.gson.annotations.SerializedName;

/**
 * Body of SpotifyErrorEnvelope.
 */
public final class SpotifyErrorBody {

    @SerializedName("status")
    public int status;

    @SerializedName("message")
    public String message = "";
}
