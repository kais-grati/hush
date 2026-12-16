package com.hush.focus.data.local;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Local data model for user.
 */
@Entity(tableName = "users", indices = @Index(value = "displayName", unique = true))
public class User {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String displayName;

    @NonNull
    public String passwordHash;

    @NonNull
    public String salt;
}
