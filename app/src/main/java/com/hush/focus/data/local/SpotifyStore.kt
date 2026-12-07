package com.hush.focus.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

data class StoredSpotify(
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val expiresAt: Long = 0L,
    val selectedUri: String? = null,
    val selectedName: String? = null,
    val enabled: Boolean = false
) {
    val connected: Boolean get() = !refreshToken.isNullOrBlank()
}

private val Context.spotifyDataStore: DataStore<Preferences> by preferencesDataStore("spotify")

class SpotifyStore(private val context: Context) {

    private object Keys {
        val accessToken = stringPreferencesKey("access_token")
        val refreshToken = stringPreferencesKey("refresh_token")
        val expiresAt = longPreferencesKey("expires_at")
        val selectedUri = stringPreferencesKey("selected_uri")
        val selectedName = stringPreferencesKey("selected_name")
        val enabled = booleanPreferencesKey("enabled")
    }

    val state: Flow<StoredSpotify> = context.spotifyDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { p ->
            StoredSpotify(
                accessToken = p[Keys.accessToken],
                refreshToken = p[Keys.refreshToken],
                expiresAt = p[Keys.expiresAt] ?: 0L,
                selectedUri = p[Keys.selectedUri],
                selectedName = p[Keys.selectedName],
                enabled = p[Keys.enabled] ?: false
            )
        }

    suspend fun saveTokens(accessToken: String, refreshToken: String?, expiresAt: Long) {
        context.spotifyDataStore.edit {
            it[Keys.accessToken] = accessToken
            if (refreshToken != null) it[Keys.refreshToken] = refreshToken
            it[Keys.expiresAt] = expiresAt
        }
    }

    suspend fun setSelected(uri: String?, name: String?) {
        context.spotifyDataStore.edit {
            if (uri == null) it.remove(Keys.selectedUri) else it[Keys.selectedUri] = uri
            if (name == null) it.remove(Keys.selectedName) else it[Keys.selectedName] = name
        }
    }

    suspend fun setEnabled(enabled: Boolean) {
        context.spotifyDataStore.edit { it[Keys.enabled] = enabled }
    }

    suspend fun clearTokens() {
        context.spotifyDataStore.edit {
            it.remove(Keys.accessToken)
            it.remove(Keys.refreshToken)
            it.remove(Keys.expiresAt)
        }
    }

    suspend fun clearAll() {
        context.spotifyDataStore.edit { it.clear() }
    }
}
