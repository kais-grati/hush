package com.hush.focus.data.local;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Local data model for sound.
 */
@Entity(tableName = "sounds", indices = @Index("category"))
public class Sound {

    @PrimaryKey
    public long id;

    @NonNull
    public String name;

    @NonNull
    public String description;

    @NonNull
    public String tags;

    public int durationSec;

    @NonNull
    public String username;

    @NonNull
    public String licenseUrl;

    @NonNull
    public String licenseLabel;

    @NonNull
    public String previewUrl;

    @NonNull
    public String waveformUrl;

    @NonNull
    public String category;

    @NonNull
    public String groupTag;

    public int requiredLevel;

    public boolean isFavorite;

    public int playCount;

    public long lastSyncedAt;
}
