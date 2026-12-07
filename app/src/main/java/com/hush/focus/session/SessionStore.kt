package com.hush.focus.session

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface SessionState {
    data object Idle : SessionState
    data class Arming(val soundId: Long?, val plannedSec: Int) : SessionState
    data class Running(val remainingMs: Long, val strikes: Int, val penaltySec: Int) : SessionState
    data class Grace(val graceRemainingMs: Long, val strikes: Int) : SessionState
    data class WaitingFaceDown(val strikes: Int, val addedSec: Int) : SessionState
    data class TokenPause(val remainingPauseMs: Long) : SessionState
    data class Paused(val remainingMs: Long, val strikes: Int) : SessionState
    data class Completed(val sessionId: Long) : SessionState
    data class Aborted(val reason: String) : SessionState
}

object SessionStore {
    private val _state = MutableStateFlow<SessionState>(SessionState.Idle)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    fun set(value: SessionState) {
        _state.value = value
    }

    val isActive: Boolean
        get() = when (_state.value) {
            SessionState.Idle, is SessionState.Completed, is SessionState.Aborted -> false
            else -> true
        }
}

fun SessionState.isSessionActive(): Boolean = when (this) {
    SessionState.Idle, is SessionState.Completed, is SessionState.Aborted -> false
    else -> true
}
