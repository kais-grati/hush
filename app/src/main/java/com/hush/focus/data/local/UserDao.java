package com.hush.focus.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

/**
 * Room DAO for user queries.
 */
@Dao
public interface UserDao {

    @Query("SELECT * FROM users WHERE displayName = :name COLLATE NOCASE LIMIT 1")
    User find(String name);

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    User getById(long id);

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    LiveData<User> observeById(long id);

    @Insert
    long insert(User user);

    @Query("SELECT COUNT(*) FROM users")
    int count();
}
