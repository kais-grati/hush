package com.hush.focus.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hush.focus.HushApplication
import com.hush.focus.data.local.Pickup
import com.hush.focus.data.local.PlayerState
import com.hush.focus.data.local.Session
import com.hush.focus.ui.design.DayBar
import com.hush.focus.ui.design.Formats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class HistoryUiState(
    val sessions: List<Session> = emptyList(),
    val pickups: List<Pickup> = emptyList(),
    val player: PlayerState? = null,
    val soundNames: Map<Long, String> = emptyMap(),
    val weekBars: List<DayBar> = emptyList(),
    val weekMinutes: Int = 0,
    val weekSessionCount: Int = 0,
    val weekFocusSec: Int = 0,
    val pickupsByHour: IntArray = IntArray(24),
    val longestSessionSec: Int = 0,
    val bestStreak: Int = 0,
    val bestScore: Int = 0,
    val loaded: Boolean = false
)

class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as HushApplication).container

    private val pickups = MutableStateFlow<List<Pickup>>(emptyList())

    val uiState: StateFlow<HistoryUiState> = combine(
        container.sessionRepository.completedSessions,
        container.playerRepository.player,
        pickups,
        container.soundRepository.sounds
    ) { sessions, player, allPickups, sounds ->
        buildState(sessions, player, allPickups, sounds.associate { it.id to it.name })
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        HistoryUiState()
    )

    init {
        refreshPickups()
    }

    fun refreshPickups() {
        viewModelScope.launch {
            pickups.value = runCatching { container.sessionRepository.pickupsOnce() }
                .getOrDefault(emptyList())
        }
    }

    fun deleteSession(id: Long) {
        viewModelScope.launch {
            container.sessionRepository.delete(id)
            pickups.value = runCatching { container.sessionRepository.pickupsOnce() }
                .getOrDefault(emptyList())
        }
    }

    fun updateNote(id: Long, note: String) {
        viewModelScope.launch {
            container.sessionRepository.updateNote(id, note.trim().ifBlank { null })
        }
    }

    private fun buildState(
        sessions: List<Session>,
        player: PlayerState?,
        allPickups: List<Pickup>,
        names: Map<Long, String>
    ): HistoryUiState {
        val today = LocalDate.now()
        val weekStart = today.minusDays(6)
        val weekSessions = sessions.filter { session ->
            val day = Formats.epochToLocalDate(session.startedAt)
            !day.isBefore(weekStart) && !day.isAfter(today)
        }
        val byDay = weekSessions.groupBy { Formats.epochToLocalDate(it.startedAt) }
        val bars = (0L..6L).map { offset ->
            val date = weekStart.plusDays(offset)
            val minutes = byDay[date].orEmpty().sumOf { it.faceDownSec } / 60
            DayBar(
                label = Formats.weekdayShort(date),
                minutes = minutes,
                isToday = date == today
            )
        }
        val focusSec = weekSessions.sumOf { it.faceDownSec }
        val hourCounts = IntArray(24)
        allPickups.forEach { pickup ->
            val hour = Instant.ofEpochMilli(pickup.timestamp)
                .atZone(ZoneId.systemDefault())
                .hour
            hourCounts[hour] = hourCounts[hour] + 1
        }
        return HistoryUiState(
            sessions = sessions,
            pickups = allPickups,
            player = player,
            soundNames = names,
            weekBars = bars,
            weekMinutes = focusSec / 60,
            weekSessionCount = weekSessions.size,
            weekFocusSec = focusSec,
            pickupsByHour = hourCounts,
            longestSessionSec = sessions.maxOfOrNull { it.faceDownSec } ?: 0,
            bestStreak = player?.bestStreak ?: 0,
            bestScore = sessions.maxOfOrNull { it.score } ?: 0,
            loaded = true
        )
    }
}
