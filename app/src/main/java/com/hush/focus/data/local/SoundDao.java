package com.hush.focus.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Upsert;

import java.util.List;

/**
 * Room DAO for sound queries.
 */
@Dao
public interface SoundDao {

    @Query("SELECT * FROM sounds ORDER BY requiredLevel, name")
    LiveData<List<Sound>> observeAll();

    @Query("SELECT * FROM sounds WHERE id = :id")
    LiveData<Sound> observe(long id);

    @Query("SELECT * FROM sounds")
    List<Sound> getAllOnce();

    @Query("SELECT * FROM sounds WHERE id = :id")
    Sound get(long id);

    @Upsert
    void upsertAll(List<Sound> sounds);

    @Upsert
    void upsert(Sound sound);

    @Query("UPDATE sounds SET isFavorite = :favorite WHERE id = :id")
    void setFavorite(long id, boolean favorite);

    @Query("UPDATE sounds SET playCount = playCount + 1 WHERE id = :id")
    void incrementPlayCount(long id);

    @Query("SELECT COUNT(*) FROM sounds")
    int count();

    @Query("SELECT MAX(lastSyncedAt) FROM sounds")
    Long lastSyncedAt();
}
