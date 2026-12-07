package com.hush.focus.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hush.focus.HushApplication
import com.hush.focus.data.local.Pickup
import com.hush.focus.data.local.Session
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SessionDetailUiState(
    val session: Session? = null,
    val pickups: List<Pickup> = emptyList(),
    val soundName: String? = null,
    val loaded: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class SessionSheetViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as HushApplication).container
    private val sessionId = MutableStateFlow(-1L)

    private val sessionFlow = sessionId.flatMapLatest { id ->
        if (id <= 0L) flowOf(null) else container.sessionRepository.session(id)
    }

    private val pickupsFlow = sessionId.flatMapLatest { id ->
        if (id <= 0L) flowOf(emptyList()) else container.sessionRepository.pickups(id)
    }

    private val soundFlow = sessionFlow.flatMapLatest { session ->
        val soundId = session?.soundId
        if (soundId == null) flowOf(null) else container.soundRepository.sound(soundId)
    }

    val uiState: StateFlow<SessionDetailUiState> = combine(
        sessionFlow,
        pickupsFlow,
        soundFlow
    ) { session, pickups, sound ->
        SessionDetailUiState(
            session = session,
            pickups = pickups,
            soundName = sound?.name,
            loaded = true
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        SessionDetailUiState()
    )

    fun load(id: Long) {
        if (id > 0L && id != sessionId.value) sessionId.value = id
    }

    fun saveNote(note: String, onSaved: () -> Unit = {}) {
        val id = sessionId.value
        if (id <= 0L) return
        val clean = note.trim().ifBlank { null }
        viewModelScope.launch {
            container.sessionRepository.updateNote(id, clean)
            onSaved()
        }
    }

    fun delete(onDeleted: () -> Unit = {}) {
        val id = sessionId.value
        if (id <= 0L) return
        viewModelScope.launch {
            container.sessionRepository.delete(id)
            onDeleted()
        }
    }
}
