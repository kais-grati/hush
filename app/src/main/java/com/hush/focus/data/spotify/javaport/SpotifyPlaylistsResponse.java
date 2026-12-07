package com.hush.focus.data.spotify.javaport;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/** Response of {@code GET /v1/me/playlists}. */
public final class SpotifyPlaylistsResponse {

    @SerializedName("items")
    public List<SpotifyPlaylistDto> items = new ArrayList<>();
}
