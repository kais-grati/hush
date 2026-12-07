package com.hush.focus.data.local.javaport;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "achievements")
public class Achievement {

    @PrimaryKey
    @NonNull
    public String id;

    @Nullable
    public Long unlockedAt;
}
