package com.hush.focus.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

/**
 * Room DAO for achievement queries.
 */
@Dao
public interface AchievementDao {

    @Query("SELECT * FROM achievements ORDER BY id")
    LiveData<List<Achievement>> observeAll();

    @Query("SELECT * FROM achievements")
    List<Achievement> getAllOnce();

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertAll(List<Achievement> achievements);

    @Query("UPDATE achievements SET unlockedAt = :at WHERE id = :id AND unlockedAt IS NULL")
    int unlock(String id, long at);
}
