package com.hush.focus.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface SoundDao {
    @Query("SELECT * FROM sounds ORDER BY requiredLevel, name")
    fun observeAll(): Flow<List<Sound>>

    @Query("SELECT * FROM sounds WHERE id = :id")
    fun observe(id: Long): Flow<Sound?>

    @Query("SELECT * FROM sounds")
    suspend fun getAllOnce(): List<Sound>

    @Query("SELECT * FROM sounds WHERE id = :id")
    suspend fun get(id: Long): Sound?

    @Upsert
    suspend fun upsertAll(sounds: List<Sound>)

    @Upsert
    suspend fun upsert(sound: Sound)

    @Query("UPDATE sounds SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE sounds SET playCount = playCount + 1 WHERE id = :id")
    suspend fun incrementPlayCount(id: Long)

    @Query("SELECT COUNT(*) FROM sounds")
    suspend fun count(): Int

    @Query("SELECT MAX(lastSyncedAt) FROM sounds")
    suspend fun lastSyncedAt(): Long?
}

@Dao
interface SessionDao {
    @Insert
    suspend fun insert(session: Session): Long

    @Update
    suspend fun update(session: Session)

    @Query("UPDATE sessions SET note = :note WHERE id = :id")
    suspend fun updateNote(id: Long, note: String?)

    @Query("DELETE FROM sessions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM sessions ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<Session>>

    @Query("SELECT * FROM sessions WHERE completed = 1 ORDER BY startedAt DESC")
    fun observeCompleted(): Flow<List<Session>>

    @Query("SELECT * FROM sessions WHERE id = :id")
    fun observe(id: Long): Flow<Session?>

    @Query("SELECT * FROM sessions WHERE id = :id")
    suspend fun get(id: Long): Session?

    @Query("SELECT * FROM sessions WHERE soundId = :soundId AND completed = 1 ORDER BY startedAt DESC")
    fun observeForSound(soundId: Long): Flow<List<Session>>

    @Query("SELECT * FROM sessions ORDER BY startedAt DESC")
    suspend fun getAllOnce(): List<Session>

    @Query("SELECT * FROM sessions WHERE completed = 1 ORDER BY startedAt DESC LIMIT 1")
    suspend fun latestCompleted(): Session?

    @Query("SELECT * FROM sessions WHERE completed = 1 AND startedAt < :before ORDER BY startedAt DESC LIMIT 1")
    suspend fun latestCompletedBefore(before: Long): Session?

    @Query("SELECT COUNT(*) FROM sessions WHERE completed = 1")
    suspend fun completedCount(): Int

    @Query("SELECT COUNT(DISTINCT soundId) FROM sessions WHERE completed = 1 AND soundId IS NOT NULL")
    suspend fun distinctSoundCount(): Int

    @Query("SELECT COUNT(*) FROM sessions WHERE completed = 1 AND soundId = :soundId")
    suspend fun completedCountForSound(soundId: Long): Int

    @Query("SELECT COALESCE(SUM(graceReturns), 0) FROM sessions WHERE completed = 1")
    suspend fun totalGraceReturns(): Int

    @Query("SELECT COALESCE(SUM(faceDownSec), 0) FROM sessions WHERE completed = 1 AND endedAt >= :from")
    suspend fun focusedSecondsSince(from: Long): Long

    @Query("SELECT * FROM sessions WHERE completed = 1 AND endedAt >= :from ORDER BY startedAt DESC")
    suspend fun completedSince(from: Long): List<Session>
}

@Dao
interface PickupDao {
    @Insert
    suspend fun insertAll(pickups: List<Pickup>)

    @Query("SELECT * FROM pickups WHERE sessionId = :sessionId ORDER BY timestamp")
    fun observeForSession(sessionId: Long): Flow<List<Pickup>>

    @Query("SELECT * FROM pickups WHERE sessionId = :sessionId ORDER BY timestamp")
    suspend fun forSession(sessionId: Long): List<Pickup>

    @Query("SELECT * FROM pickups ORDER BY timestamp")
    suspend fun getAllOnce(): List<Pickup>
}

@Dao
interface PresetDao {
    @Query("SELECT * FROM presets ORDER BY id")
    fun observeAll(): Flow<List<Preset>>

    @Query("SELECT * FROM presets WHERE id = :id")
    fun observe(id: Long): Flow<Preset?>

    @Query("SELECT * FROM presets WHERE id = :id")
    suspend fun get(id: Long): Preset?

    @Insert
    suspend fun insert(preset: Preset): Long

    @Update
    suspend fun update(preset: Preset)

    @Delete
    suspend fun delete(preset: Preset)
}

@Dao
interface PlayerDao {
    @Query("SELECT * FROM player WHERE id = 1")
    fun observe(): Flow<PlayerState?>

    @Query("SELECT * FROM player WHERE id = 1")
    suspend fun get(): PlayerState?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(player: PlayerState)

    @Upsert
    suspend fun upsert(player: PlayerState)
}

@Dao
interface AchievementDao {
    @Query("SELECT * FROM achievements ORDER BY id")
    fun observeAll(): Flow<List<Achievement>>

    @Query("SELECT * FROM achievements")
    suspend fun getAllOnce(): List<Achievement>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(achievements: List<Achievement>)

    @Query("UPDATE achievements SET unlockedAt = :at WHERE id = :id AND unlockedAt IS NULL")
    suspend fun unlock(id: String, at: Long): Int
}

@Dao
interface QuestDao {
    @Query("SELECT * FROM quests WHERE dateKey = :dateKey ORDER BY id")
    fun observeForDate(dateKey: String): Flow<List<Quest>>

    @Query("SELECT * FROM quests WHERE dateKey = :dateKey ORDER BY id")
    suspend fun forDate(dateKey: String): List<Quest>

    @Query("SELECT * FROM quests WHERE id = :id")
    suspend fun get(id: Long): Quest?

    @Insert
    suspend fun insertAll(quests: List<Quest>)

    @Update
    suspend fun update(quest: Quest)

    @Query("UPDATE quests SET claimed = 1 WHERE id = :id AND claimed = 0")
    suspend fun markClaimed(id: Long)
}

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE displayName = :name COLLATE NOCASE LIMIT 1")
    suspend fun find(name: String): User?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): User?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<User?>

    @Insert
    suspend fun insert(user: User): Long

    @Query("SELECT COUNT(*) FROM users")
    suspend fun count(): Int
}
