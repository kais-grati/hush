package com.hush.focus.data.local;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Local data model for achievement.
 */
@Entity(tableName = "achievements")
public class Achievement {

    @PrimaryKey
    @NonNull
    public String id;

    @Nullable
    public Long unlockedAt;
}
