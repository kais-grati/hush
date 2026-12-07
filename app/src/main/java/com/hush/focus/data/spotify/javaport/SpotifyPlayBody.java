package com.hush.focus.data.spotify.javaport;

import com.google.gson.annotations.SerializedName;

/** Request body for {@code PUT /v1/me/player/play}. */
public final class SpotifyPlayBody {

    @SerializedName("context_uri")
    public String context_uri;

    public SpotifyPlayBody() {
    }

    public SpotifyPlayBody(String contextUri) {
        this.context_uri = contextUri;
    }
}
