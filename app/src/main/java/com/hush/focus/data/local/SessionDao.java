package com.hush.focus.data.local;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

/**
 * Room DAO for session queries.
 */
@Dao
public interface SessionDao {

    @Insert
    long insert(Session session);

    @Update
    void update(Session session);

    @Query("UPDATE sessions SET note = :note WHERE id = :id")
    void updateNote(long id, @Nullable String note);

    @Query("DELETE FROM sessions WHERE id = :id")
    void deleteById(long id);

    @Query("SELECT * FROM sessions ORDER BY startedAt DESC")
    LiveData<List<Session>> observeAll();

    @Query("SELECT * FROM sessions WHERE completed = 1 ORDER BY startedAt DESC")
    LiveData<List<Session>> observeCompleted();

    @Query("SELECT * FROM sessions WHERE id = :id")
    LiveData<Session> observe(long id);

    @Query("SELECT * FROM sessions WHERE id = :id")
    Session get(long id);

    @Query("SELECT * FROM sessions WHERE soundId = :soundId AND completed = 1 ORDER BY startedAt DESC")
    LiveData<List<Session>> observeForSound(long soundId);

    @Query("SELECT * FROM sessions ORDER BY startedAt DESC")
    List<Session> getAllOnce();

    @Query("SELECT * FROM sessions WHERE completed = 1 ORDER BY startedAt DESC LIMIT 1")
    Session latestCompleted();

    @Query("SELECT * FROM sessions WHERE completed = 1 AND startedAt < :before ORDER BY startedAt DESC LIMIT 1")
    Session latestCompletedBefore(long before);

    @Query("SELECT COUNT(*) FROM sessions WHERE completed = 1")
    int completedCount();

    @Query("SELECT COUNT(DISTINCT soundId) FROM sessions WHERE completed = 1 AND soundId IS NOT NULL")
    int distinctSoundCount();

    @Query("SELECT COUNT(*) FROM sessions WHERE completed = 1 AND soundId = :soundId")
    int completedCountForSound(long soundId);

    @Query("SELECT COALESCE(SUM(graceReturns), 0) FROM sessions WHERE completed = 1")
    int totalGraceReturns();

    @Query("SELECT COALESCE(SUM(faceDownSec), 0) FROM sessions WHERE completed = 1 AND endedAt >= :from")
    long focusedSecondsSince(long from);

    @Query("SELECT * FROM sessions WHERE completed = 1 AND endedAt >= :from ORDER BY startedAt DESC")
    List<Session> completedSince(long from);
}
