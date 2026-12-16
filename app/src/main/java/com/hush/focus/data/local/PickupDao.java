package com.hush.focus.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

/**
 * Room DAO for pickup queries.
 */
@Dao
public interface PickupDao {

    @Insert
    void insertAll(List<Pickup> pickups);

    @Query("SELECT * FROM pickups WHERE sessionId = :sessionId ORDER BY timestamp")
    LiveData<List<Pickup>> observeForSession(long sessionId);

    @Query("SELECT * FROM pickups WHERE sessionId = :sessionId ORDER BY timestamp")
    List<Pickup> forSession(long sessionId);

    @Query("SELECT * FROM pickups ORDER BY timestamp")
    List<Pickup> getAllOnce();
}
