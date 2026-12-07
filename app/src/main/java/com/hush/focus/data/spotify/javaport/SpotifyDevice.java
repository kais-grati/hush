package com.hush.focus.data.spotify.javaport;

import com.google.gson.annotations.SerializedName;

/** One Spotify Connect playback device. */
public final class SpotifyDevice {

    @SerializedName("id")
    public String id;

    @SerializedName("is_active")
    public boolean is_active;

    @SerializedName("type")
    public String type;

    @SerializedName("name")
    public String name;
}
