package com.hush.focus.data.local.javaport;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "quests", indices = @Index("dateKey"))
public class Quest {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String type;

    public int target;

    public int progress;

    @NonNull
    public String dateKey;

    public int xpReward;

    public boolean claimed;
}
