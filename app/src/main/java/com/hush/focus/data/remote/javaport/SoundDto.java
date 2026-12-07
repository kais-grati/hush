package com.hush.focus.data.remote.javaport;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** One Freesound search result. Nullable fields mirror the Kotlin DTO. */
public final class SoundDto {

    @SerializedName("id")
    public long id;

    @SerializedName("name")
    @Nullable
    public String name = "";

    @SerializedName("description")
    @Nullable
    public String description = "";

    @SerializedName("tags")
    @Nullable
    public List<String> tags = new ArrayList<>();

    @SerializedName("duration")
    public double duration;

    @SerializedName("username")
    @Nullable
    public String username = "";

    @SerializedName("license")
    @Nullable
    public String license = "";

    @SerializedName("previews")
    @Nullable
    public Map<String, String> previews = new HashMap<>();

    @SerializedName("images")
    @Nullable
    public Map<String, String> images = new HashMap<>();
}
