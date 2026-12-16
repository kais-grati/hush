package com.hush.focus.data.remote;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/**
 * Data model that holds search response values.
 */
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
