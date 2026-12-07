package com.hush.focus.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

data class AppSettings(
    val onboardingDone: Boolean = false,
    val defaultStrict: Boolean = false,
    val graceSec: Int = 10,
    val haptics: Boolean = true,
    val soundOnStart: Boolean = true,
    val pendingSoundId: Long? = null,
    val keepSignedIn: Boolean = false,
    val signedInUserId: Long? = null,
    val lastReminderDate: String? = null,
    val activeSessionSnapshot: String? = null
)

private val Context.hushDataStore: DataStore<Preferences> by preferencesDataStore("hush_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val onboardingDone = booleanPreferencesKey("onboarding_done")
        val defaultStrict = booleanPreferencesKey("default_strict")
        val graceSec = intPreferencesKey("grace_sec")
        val haptics = booleanPreferencesKey("haptics")
        val soundOnStart = booleanPreferencesKey("sound_on_start")
        val pendingSoundId = longPreferencesKey("pending_sound_id")
        val keepSignedIn = booleanPreferencesKey("keep_signed_in")
        val signedInUserId = longPreferencesKey("signed_in_user_id")
        val lastReminderDate = stringPreferencesKey("last_reminder_date")
        val activeSessionSnapshot = stringPreferencesKey("active_session_snapshot")
    }

    val settings: Flow<AppSettings> = context.hushDataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map { p ->
            AppSettings(
                onboardingDone = p[Keys.onboardingDone] ?: false,
                defaultStrict = p[Keys.defaultStrict] ?: false,
                graceSec = (p[Keys.graceSec] ?: 10).coerceIn(5, 20),
                haptics = p[Keys.haptics] ?: true,
                soundOnStart = p[Keys.soundOnStart] ?: true,
                pendingSoundId = p[Keys.pendingSoundId],
                keepSignedIn = p[Keys.keepSignedIn] ?: false,
                signedInUserId = p[Keys.signedInUserId],
                lastReminderDate = p[Keys.lastReminderDate],
                activeSessionSnapshot = p[Keys.activeSessionSnapshot]
            )
        }

    suspend fun current(): AppSettings = settings.first()

    suspend fun setOnboardingDone(done: Boolean) = edit { it[Keys.onboardingDone] = done }

    suspend fun setDefaultStrict(strict: Boolean) = edit { it[Keys.defaultStrict] = strict }

    suspend fun setGraceSec(seconds: Int) = edit { it[Keys.graceSec] = seconds.coerceIn(5, 20) }

    suspend fun setHaptics(enabled: Boolean) = edit { it[Keys.haptics] = enabled }

    suspend fun setSoundOnStart(enabled: Boolean) = edit { it[Keys.soundOnStart] = enabled }

    suspend fun setPendingSound(id: Long?) = edit {
        if (id == null) it.remove(Keys.pendingSoundId) else it[Keys.pendingSoundId] = id
    }

    suspend fun setKeepSignedIn(keep: Boolean) = edit { it[Keys.keepSignedIn] = keep }

    suspend fun setSignedInUserId(id: Long?) = edit {
        if (id == null) {
            it.remove(Keys.signedInUserId)
            it[Keys.keepSignedIn] = false
        } else {
            it[Keys.signedInUserId] = id
        }
    }

    suspend fun setLastReminderDate(date: String) = edit { it[Keys.lastReminderDate] = date }

    suspend fun setActiveSessionSnapshot(json: String?) = edit {
        if (json == null) it.remove(Keys.activeSessionSnapshot) else it[Keys.activeSessionSnapshot] = json
    }

    private suspend fun edit(block: (MutablePreferences) -> Unit) {
        context.hushDataStore.edit { block(it) }
    }
}
