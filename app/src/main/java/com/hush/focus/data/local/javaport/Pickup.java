package com.hush.focus.data.local.javaport;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "pickups",
        foreignKeys = @ForeignKey(
                entity = Session.class,
                parentColumns = "id",
                childColumns = "sessionId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = @Index("sessionId")
)
public class Pickup {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long sessionId;

    public long timestamp;

    public long durationMs;

    public boolean wasStrike;

    public int penaltySec;
}
