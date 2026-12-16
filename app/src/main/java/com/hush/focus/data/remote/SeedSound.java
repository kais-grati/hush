package com.hush.focus.data.remote;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/**
 * Local data model for seed sound.
 */
public final class SeedSound {

    @SerializedName("id")
    public long id;

    @SerializedName("name")
    public String name;

    @SerializedName("description")
    public String description = "";

    @SerializedName("tags")
    public List<String> tags = new ArrayList<>();

    @SerializedName("durationSec")
    public int durationSec = 180;

    @SerializedName("username")
    public String username = "Hush Studio";

    @SerializedName("licenseUrl")
    public String licenseUrl = "https://creativecommons.org/publicdomain/zero/1.0/";

    @SerializedName("licenseLabel")
    public String licenseLabel = "CC0 1.0";

    @SerializedName("previewUrl")
    public String previewUrl;

    @SerializedName("waveformUrl")
    public String waveformUrl;

    @SerializedName("category")
    public String category;

    @SerializedName("groupTag")
    public String groupTag;

    @SerializedName("requiredLevel")
    public int requiredLevel;
}
