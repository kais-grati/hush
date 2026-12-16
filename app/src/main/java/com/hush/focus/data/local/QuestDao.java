package com.hush.focus.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

/**
 * Room DAO for quest queries.
 */
@Dao
public interface QuestDao {

    @Query("SELECT * FROM quests WHERE dateKey = :dateKey ORDER BY id")
    LiveData<List<Quest>> observeForDate(String dateKey);

    @Query("SELECT * FROM quests WHERE dateKey = :dateKey ORDER BY id")
    List<Quest> forDate(String dateKey);

    @Query("SELECT * FROM quests WHERE id = :id")
    Quest get(long id);

    @Insert
    void insertAll(List<Quest> quests);

    @Update
    void update(Quest quest);

    @Query("UPDATE quests SET claimed = 1 WHERE id = :id AND claimed = 0")
    void markClaimed(long id);
}
