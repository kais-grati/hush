package com.hush.focus.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        Sound::class,
        Session::class,
        Pickup::class,
        Preset::class,
        PlayerState::class,
        Achievement::class,
        Quest::class,
        User::class
    ],
    version = 1,
    exportSchema = true
)
abstract class HushDatabase : RoomDatabase() {
    abstract fun soundDao(): SoundDao
    abstract fun sessionDao(): SessionDao
    abstract fun pickupDao(): PickupDao
    abstract fun presetDao(): PresetDao
    abstract fun playerDao(): PlayerDao
    abstract fun achievementDao(): AchievementDao
    abstract fun questDao(): QuestDao
    abstract fun userDao(): UserDao

    companion object {
        const val NAME = "hush.db"

        /**
         * Version 1 is the initial schema. Future versions must add a Migration
         * here; the database is never rebuilt destructively.
         */
        val MIGRATIONS: Array<androidx.room.migration.Migration> = emptyArray()
    }
}
