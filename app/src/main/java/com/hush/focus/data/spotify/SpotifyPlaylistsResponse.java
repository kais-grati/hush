package com.hush.focus.data.spotify;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/**
 * Response of GET /v1/me/playlists.
 */
public final class SpotifyPlaylistsResponse {

    @SerializedName("items")
    public List<SpotifyPlaylistDto> items = new ArrayList<>();
}
