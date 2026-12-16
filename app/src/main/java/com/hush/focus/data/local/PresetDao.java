package com.hush.focus.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

/**
 * Room DAO for preset queries.
 */
@Dao
public interface PresetDao {

    @Query("SELECT * FROM presets ORDER BY id")
    LiveData<List<Preset>> observeAll();

    @Query("SELECT * FROM presets WHERE id = :id")
    LiveData<Preset> observe(long id);

    @Query("SELECT * FROM presets WHERE id = :id")
    Preset get(long id);

    @Insert
    long insert(Preset preset);

    @Update
    void update(Preset preset);

    @Delete
    void delete(Preset preset);
}
