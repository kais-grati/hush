package com.hush.focus.data.spotify.javaport;

import com.google.gson.annotations.SerializedName;

/** One item of the playlist list response. */
public final class SpotifyPlaylistDto {

    @SerializedName("uri")
    public String uri = "";

    @SerializedName("name")
    public String name = "";
}
