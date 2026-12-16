package com.hush.focus.data.local;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Data model that holds player state values.
 */
@Entity(tableName = "player")
public class PlayerState {

    @PrimaryKey
    public int id = 1;

    public long xp;

    public int level = 1;

    public int streak;

    public int bestStreak;

    @Nullable
    public String lastStreakDate;

    public int freezes;

    public int tokens = 2;

    @NonNull
    public String tokensDate = "";

    public int consecutiveCleanSessions;
}
