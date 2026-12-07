package com.hush.focus.data.spotify.javaport;

import com.google.gson.annotations.SerializedName;

/** Token endpoint response. Gson leaves a missing access token null. */
public final class SpotifyTokenResponse {

    @SerializedName("access_token")
    public String access_token;

    @SerializedName("token_type")
    public String token_type;

    @SerializedName("expires_in")
    public int expires_in = 3600;

    @SerializedName("refresh_token")
    public String refresh_token;

    @SerializedName("scope")
    public String scope;
}
