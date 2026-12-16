package com.hush.focus.data.local;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Local data model for preset.
 */
@Entity(tableName = "presets")
public class Preset {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String name;

    public int minutes;

    @Nullable
    public Long soundId;

    public boolean strict;
}
