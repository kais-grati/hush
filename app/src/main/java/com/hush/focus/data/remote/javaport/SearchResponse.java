package com.hush.focus.data.remote.javaport;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/** Freesound search envelope. Missing fields keep the Kotlin defaults. */
public final class SearchResponse {

    @SerializedName("count")
    public int count;

    @SerializedName("next")
    @Nullable
    public String next;

    @SerializedName("previous")
    @Nullable
    public String previous;

    @SerializedName("results")
    public List<SoundDto> results = new ArrayList<>();
}
