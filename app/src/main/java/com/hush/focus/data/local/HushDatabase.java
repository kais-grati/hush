package com.hush.focus.data.local;

import androidx.room.Database;
import androidx.room.RoomDatabase;

/**
 * Room database for the app's local data.
 */
@Database(
        entities = {
                Sound.class,
                Session.class,
                Pickup.class,
                Preset.class,
                PlayerState.class,
                Achievement.class,
                Quest.class,
                User.class
        },
        version = 1,
        exportSchema = true
)
public abstract class HushDatabase extends RoomDatabase {

    public static final String NAME = "hush.db";

    public abstract SoundDao soundDao();

    public abstract SessionDao sessionDao();

    public abstract PickupDao pickupDao();

    public abstract PresetDao presetDao();

    public abstract PlayerDao playerDao();

    public abstract AchievementDao achievementDao();

    public abstract QuestDao questDao();

    public abstract UserDao userDao();
}
