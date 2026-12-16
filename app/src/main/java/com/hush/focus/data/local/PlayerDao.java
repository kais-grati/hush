package com.hush.focus.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Upsert;

/**
 * Room DAO for player queries.
 */
@Dao
public interface PlayerDao {

    @Query("SELECT * FROM player WHERE id = 1")
    LiveData<PlayerState> observe();

    @Query("SELECT * FROM player WHERE id = 1")
    PlayerState get();

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertIfAbsent(PlayerState player);

    @Upsert
    void upsert(PlayerState player);
}
