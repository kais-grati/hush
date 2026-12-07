package com.hush.focus.ui.sounds

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hush.focus.HushApplication
import com.hush.focus.data.local.Sound
import com.hush.focus.data.repo.SyncResult
import com.hush.focus.data.sync.SyncState
import com.hush.focus.data.sync.SyncStatus
import com.hush.focus.ui.design.PreviewPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SoundsViewModel(application: Application) : AndroidViewModel(application) {

    enum class Filter {
        All,
        Nature,
        Urban,
        Noise,
        Favourites
    }

    data class UiState(
        val sounds: List<Sound> = emptyList(),
        val filter: Filter = Filter.All,
        val isRefreshing: Boolean = false,
        val isInitialLoading: Boolean = true,
        val isOnline: Boolean = true,
        val lastUpdated: Long? = null,
        val syncError: String? = null,
        val previewPlayingId: Long? = null,
        val previewIsPlaying: Boolean = false,
        val playerLevel: Int = 1
    )

    private val container = (application as HushApplication).container
    private val repository = container.soundRepository
    private val previewPlayer: PreviewPlayer = container.previewPlayer

    private val filter = MutableStateFlow(Filter.All)
    private val refreshing = MutableStateFlow(false)
    private val syncError = MutableStateFlow<String?>(null)
    private val lastUpdated = MutableStateFlow<Long?>(null)
    private val syncStatus = MutableStateFlow<SyncStatus>(SyncState.status.value)

    private var initialSyncRequested = false

    private data class SyncUi(
        val refreshing: Boolean,
        val error: String?,
        val lastUpdated: Long?,
        val status: SyncStatus
    )

    private data class Connectivity(val online: Boolean, val level: Int)

    private data class PreviewUi(val playingId: Long?, val isPlaying: Boolean)

    private val syncUi = combine(
        refreshing,
        syncError,
        lastUpdated,
        syncStatus
    ) { isRefreshing, error, updated, status ->
        SyncUi(isRefreshing, error, updated, status)
    }

    private val connectivity = combine(
        container.networkMonitor.isOnline,
        container.playerRepository.player
    ) { online, player ->
        Connectivity(online, player?.level?.coerceAtLeast(1) ?: 1)
    }

    private val previewUi = combine(
        previewPlayer.playingId,
        previewPlayer.isPlaying
    ) { id, playing ->
        PreviewUi(id, playing)
    }

    val uiState: StateFlow<UiState> = combine(
        repository.sounds,
        filter,
        syncUi,
        connectivity,
        previewUi
    ) { sounds, selectedFilter, sync, connection, preview ->
        val visible = when (selectedFilter) {
            Filter.All -> sounds
            Filter.Nature -> sounds.filter { it.groupTag.equals(NATURE, ignoreCase = true) }
            Filter.Urban -> sounds.filter { it.groupTag.equals(URBAN, ignoreCase = true) }
            Filter.Noise -> sounds.filter { it.groupTag.equals(NOISE, ignoreCase = true) }
            Filter.Favourites -> sounds.filter { it.isFavorite }
        }
        UiState(
            sounds = visible,
            filter = selectedFilter,
            isRefreshing = sync.refreshing,
            isInitialLoading = sounds.isEmpty() &&
                (sync.status is SyncStatus.Syncing || sync.refreshing),
            isOnline = connection.online,
            lastUpdated = sync.lastUpdated,
            syncError = sync.error,
            previewPlayingId = preview.playingId,
            previewIsPlaying = preview.isPlaying,
            playerLevel = connection.level
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    init {
        viewModelScope.launch {
            lastUpdated.value = runCatching { repository.lastSyncedAt() }.getOrNull()
        }
        viewModelScope.launch {
            SyncState.status.collect { status ->
                syncStatus.value = status
                when (status) {
                    is SyncStatus.Ready -> {
                        lastUpdated.value = status.lastSyncedAt
                        syncError.value = null
                    }
                    is SyncStatus.Error -> syncError.value = status.message
                    SyncStatus.Syncing -> syncError.value = null
                    SyncStatus.Idle -> Unit
                }
            }
        }
        viewModelScope.launch {
            val hasCachedSounds = runCatching {
                repository.sounds.first().isNotEmpty()
            }.getOrDefault(false)
            if (!hasCachedSounds && !initialSyncRequested &&
                SyncState.status.value !is SyncStatus.Syncing
            ) {
                initialSyncRequested = true
                refresh()
            }
        }
    }

    fun setFilter(value: Filter) {
        filter.value = value
    }

    fun refresh() {
        if (refreshing.value) return
        viewModelScope.launch {
            refreshing.value = true
            syncError.value = null
            val result = runCatching { repository.sync() }
                .getOrElse { error -> SyncResult.Failure(error.message.orEmpty()) }
            when (result) {
                is SyncResult.Success -> {
                    syncError.value = null
                    lastUpdated.value = runCatching { repository.lastSyncedAt() }.getOrNull()
                }
                is SyncResult.Failure -> {
                    syncError.value = result.message.ifBlank { "sync failed" }
                }
            }
            refreshing.value = false
        }
    }

    fun togglePreview(sound: Sound) {
        previewPlayer.toggle(sound)
    }

    private companion object {
        const val NATURE = "Nature"
        const val URBAN = "Urban"
        const val NOISE = "Noise"
    }
}
