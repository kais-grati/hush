package com.hush.focus.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "sounds", indices = [Index("category")])
data class Sound(
    @PrimaryKey val id: Long,
    val name: String,
    val description: String,
    val tags: String,
    val durationSec: Int,
    val username: String,
    val licenseUrl: String,
    val licenseLabel: String,
    val previewUrl: String,
    val waveformUrl: String,
    val category: String,
    val groupTag: String,
    val requiredLevel: Int,
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val lastSyncedAt: Long = 0L
)

@Entity(
    tableName = "sessions",
    foreignKeys = [
        ForeignKey(
            entity = Sound::class,
            parentColumns = ["id"],
            childColumns = ["soundId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("soundId"), Index("startedAt")]
)
data class Session(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val soundId: Long?,
    val startedAt: Long,
    val endedAt: Long,
    val plannedSec: Int,
    val faceDownSec: Int,
    val awaySec: Int,
    val strikes: Int,
    val graceReturns: Int,
    val tokensUsed: Int,
    val penaltySec: Int,
    val score: Int,
    val xpEarned: Long,
    val strict: Boolean,
    val completed: Boolean,
    val note: String? = null
)

@Entity(
    tableName = "pickups",
    foreignKeys = [
        ForeignKey(
            entity = Session::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId")]
)
data class Pickup(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val timestamp: Long,
    val durationMs: Long,
    val wasStrike: Boolean,
    val penaltySec: Int
)

@Entity(tableName = "presets")
data class Preset(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val minutes: Int,
    val soundId: Long? = null,
    val strict: Boolean = false
)

@Entity(tableName = "player")
data class PlayerState(
    @PrimaryKey val id: Int = 1,
    val xp: Long = 0,
    val level: Int = 1,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val lastStreakDate: String? = null,
    val freezes: Int = 0,
    val tokens: Int = 2,
    val tokensDate: String = "",
    val consecutiveCleanSessions: Int = 0
)

@Entity(tableName = "achievements")
data class Achievement(
    @PrimaryKey val id: String,
    val unlockedAt: Long? = null
)

@Entity(tableName = "quests", indices = [Index("dateKey")])
data class Quest(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val target: Int,
    val progress: Int = 0,
    val dateKey: String,
    val xpReward: Int,
    val claimed: Boolean = false
)

@Entity(tableName = "users", indices = [Index(value = ["displayName"], unique = true)])
data class User(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val displayName: String,
    val passwordHash: String,
    val salt: String
)
