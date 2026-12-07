package com.hush.focus.data.spotify.javaport;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/** Response of {@code GET /v1/me/player/devices}. */
public final class SpotifyDevicesResponse {

    @SerializedName("devices")
    public List<SpotifyDevice> devices = new ArrayList<>();
}
