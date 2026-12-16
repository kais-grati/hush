package com.hush.focus.data.spotify;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/**
 * Response of GET /v1/me/player/devices.
 */
public final class SpotifyDevicesResponse {

    @SerializedName("devices")
    public List<SpotifyDevice> devices = new ArrayList<>();
}
