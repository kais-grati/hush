package com.hush.focus.ui.detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hush.focus.HushApplication
import com.hush.focus.data.local.Session
import com.hush.focus.data.local.Sound
import com.hush.focus.ui.design.PreviewPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SoundDetailViewModel(
    application: Application,
    private val soundId: Long
) : AndroidViewModel(application) {

    data class UiState(
        val sound: Sound? = null,
        val sessions: List<Session> = emptyList(),
        val previewPlayingId: Long? = null,
        val previewIsPlaying: Boolean = false,
        val positionMs: Long = 0L,
        val durationMs: Long = 0L,
        val missing: Boolean = false
    )

    private val container = (application as HushApplication).container
    private val repository = container.soundRepository
    private val previewPlayer: PreviewPlayer = container.previewPlayer

    private val missing = MutableStateFlow(false)

    private data class Content(val sound: Sound?, val sessions: List<Session>)

    private data class PreviewUi(
        val playingId: Long?,
        val isPlaying: Boolean,
        val positionMs: Long,
        val durationMs: Long
    )

    private val content = combine(
        repository.sound(soundId),
        repository.sessionsForSound(soundId)
    ) { sound, sessions ->
        Content(sound, sessions)
    }

    private val preview = combine(
        previewPlayer.playingId,
        previewPlayer.isPlaying,
        previewPlayer.positionMs,
        previewPlayer.durationMs
    ) { id, playing, position, duration ->
        PreviewUi(id, playing, position, duration)
    }

    val uiState: StateFlow<UiState> = combine(
        content,
        preview,
        missing
    ) { content, preview, isMissing ->
        UiState(
            sound = content.sound,
            sessions = content.sessions,
            previewPlayingId = preview.playingId,
            previewIsPlaying = preview.isPlaying,
            positionMs = preview.positionMs,
            durationMs = preview.durationMs,
            missing = isMissing
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    init {
        viewModelScope.launch {
            val sound = runCatching { repository.getSound(soundId) }.getOrNull()
            if (sound == null) missing.value = true
        }
    }

    fun toggleFavorite() {
        val sound = uiState.value.sound ?: return
        viewModelScope.launch {
            repository.setFavorite(sound.id, !sound.isFavorite)
        }
    }

    fun togglePreview() {
        val sound = uiState.value.sound ?: return
        previewPlayer.toggle(sound)
    }

    fun seekPreview(positionMs: Long) {
        if (uiState.value.previewPlayingId != soundId) return
        previewPlayer.seekTo(positionMs)
    }

    class Factory(
        private val application: Application,
        private val soundId: Long
    ) : ViewModelProvider.Factory {

        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(SoundDetailViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return SoundDetailViewModel(application, soundId) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
