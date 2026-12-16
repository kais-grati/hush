package com.hush.focus.data.local;

import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Local data model for session.
 */
@Entity(
        tableName = "sessions",
        foreignKeys = @ForeignKey(
                entity = Sound.class,
                parentColumns = "id",
                childColumns = "soundId",
                onDelete = ForeignKey.SET_NULL
        ),
        indices = {@Index("soundId"), @Index("startedAt")}
)
public class Session {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @Nullable
    public Long soundId;

    public long startedAt;

    public long endedAt;

    public int plannedSec;

    public int faceDownSec;

    public int awaySec;

    public int strikes;

    public int graceReturns;

    public int tokensUsed;

    public int penaltySec;

    public int score;

    public long xpEarned;

    public boolean strict;

    public boolean completed;

    @Nullable
    public String note;
}
