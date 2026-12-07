package com.hush.focus.data.spotify.javaport;

import com.google.gson.annotations.SerializedName;

/** Response of {@code GET /v1/me}. */
public final class SpotifyMe {

    @SerializedName("display_name")
    public String display_name;

    @SerializedName("product")
    public String product;
}
