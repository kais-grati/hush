package com.hush.focus.ui.summary

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hush.focus.HushApplication
import com.hush.focus.data.local.Pickup
import com.hush.focus.data.local.PlayerState
import com.hush.focus.data.local.Session
import com.hush.focus.data.local.Sound
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SummaryUiState(
    val loading: Boolean = true,
    val session: Session? = null,
    val sound: Sound? = null,
    val pickups: List<Pickup> = emptyList(),
    val player: PlayerState? = null
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SessionSummaryViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as HushApplication).container
    private val sessionId = MutableStateFlow(-1L)

    private val sessionFlow = sessionId.flatMapLatest { id ->
        if (id <= 0L) flowOf(null) else container.sessionRepository.session(id)
    }

    private val pickupsFlow = sessionId.flatMapLatest { id ->
        if (id <= 0L) flowOf(emptyList()) else container.sessionRepository.pickups(id)
    }

    private val soundFlow = sessionFlow.flatMapLatest { session ->
        val id = session?.soundId
        if (id == null) flowOf(null) else container.soundRepository.sound(id)
    }

    val state: StateFlow<SummaryUiState> = combine(
        sessionFlow,
        pickupsFlow,
        soundFlow,
        container.playerRepository.player
    ) { session, pickups, sound, player ->
        SummaryUiState(
            loading = false,
            session = session,
            sound = sound,
            pickups = pickups,
            player = player
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        SummaryUiState()
    )

    fun load(id: Long) {
        if (id != sessionId.value) {
            sessionId.value = id
        }
    }

    fun saveNote(note: String?) {
        val id = sessionId.value
        if (id <= 0L) return
        viewModelScope.launch {
            container.sessionRepository.updateNote(id, note?.trim()?.takeIf { it.isNotBlank() })
        }
    }
}
