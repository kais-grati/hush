package com.hush.focus.ui.timer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hush.focus.HushApplication
import com.hush.focus.data.local.PlayerState
import com.hush.focus.data.local.Preset
import com.hush.focus.data.local.Sound
import com.hush.focus.data.local.AppSettings
import com.hush.focus.data.repo.SpotifyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TimerUiState(
    val plannedSec: Int = 25 * 60,
    val presets: List<Preset> = emptyList(),
    val selectedSound: Sound? = null,
    val level: Int = 1,
    val streak: Int = 0,
    val tokens: Int = 2,
    val strict: Boolean = false,
    val graceSec: Int = 10,
    val haptics: Boolean = true,
    val spotifyActive: Boolean = false,
    val spotifyUnlocked: Boolean = false,
    val spotifyConnected: Boolean = false,
    val spotifyPlaylistName: String? = null,
    val spotifyUri: String? = null
)

private data class TimerStats(
    val level: Int = 1,
    val streak: Int = 0,
    val tokens: Int = 2
)

class TimerViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as HushApplication).container

    private val plannedSec = MutableStateFlow(25 * 60)
    private val strict = MutableStateFlow(false)
    private val graceSec = MutableStateFlow(10)
    private val haptics = MutableStateFlow(true)
    private val selectedSoundId = MutableStateFlow<Long?>(null)
    private var settingsLoaded = false

    private val presets = container.presetRepository.presets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val stats = container.playerRepository.player
        .map { player ->
            TimerStats(
                level = player?.level?.coerceAtLeast(1) ?: 1,
                streak = player?.streak ?: 0,
                tokens = player?.tokens ?: 2
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TimerStats())

    private val selectedSound = combine(
        container.soundRepository.sounds,
        selectedSoundId,
        stats
    ) { sounds, id, stats ->
        val chosen = id?.let { soundId -> sounds.firstOrNull { it.id == soundId } }
            ?: sounds.firstOrNull { it.requiredLevel <= stats.level }
        if (id == null && chosen != null) {
            selectedSoundId.value = chosen.id
        }
        chosen
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private data class Partial(
        val plannedSec: Int,
        val presets: List<Preset>,
        val strict: Boolean,
        val graceSec: Int,
        val haptics: Boolean
    )

    private val baseState: StateFlow<TimerUiState> = combine(
        plannedSec,
        presets,
        strict,
        graceSec,
        haptics
    ) { planned, presets, strictMode, grace, hapticsEnabled ->
        Partial(planned, presets, strictMode, grace, hapticsEnabled)
    }.combine(selectedSound) { partial, sound ->
        partial to sound
    }.combine(stats) { (partial, sound), stat ->
        TimerUiState(
            plannedSec = partial.plannedSec,
            presets = partial.presets,
            selectedSound = sound,
            level = stat.level,
            streak = stat.streak,
            tokens = stat.tokens,
            strict = partial.strict,
            graceSec = partial.graceSec,
            haptics = partial.haptics
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        TimerUiState()
    )

    val state: StateFlow<TimerUiState> = baseState
        .combine(container.spotifyRepository.state) { ui, spotify ->
            val unlocked = ui.level >= SpotifyRepository.UNLOCK_LEVEL
            ui.copy(
                spotifyUnlocked = unlocked,
                spotifyConnected = spotify.connected,
                spotifyPlaylistName = spotify.selectedName,
                spotifyUri = spotify.selectedUri,
                spotifyActive = unlocked && spotify.connected && spotify.enabled &&
                    spotify.selectedUri != null
            )
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            TimerUiState()
        )

    init {
        viewModelScope.launch {
            val settings = container.settingsStore.settings.first()
            applySettings(settings)
            settings.pendingSoundId?.let { id ->
                selectedSoundId.value = id
                container.settingsStore.setPendingSound(null)
            }
        }
        viewModelScope.launch {
            container.settingsStore.settings.collect { settings ->
                graceSec.value = settings.graceSec
                haptics.value = settings.haptics
                if (!settingsLoaded) applySettings(settings)
            }
        }
    }

    private fun applySettings(settings: AppSettings) {
        if (settingsLoaded) return
        settingsLoaded = true
        strict.value = settings.defaultStrict
        graceSec.value = settings.graceSec
        haptics.value = settings.haptics
    }

    fun setDuration(seconds: Int) {
        plannedSec.value = seconds.coerceIn(60, 180 * 60)
    }

    fun selectPreset(preset: Preset) {
        plannedSec.value = (preset.minutes * 60).coerceIn(60, 180 * 60)
        strict.value = preset.strict
        preset.soundId?.let { selectedSoundId.value = it }
    }

    fun setStrict(enabled: Boolean) {
        strict.value = enabled
    }

    fun selectSound(sound: Sound) {
        selectedSoundId.value = sound.id
    }

    fun selectSoundId(id: Long) {
        selectedSoundId.value = id
    }

    fun createCustomPreset(minutes: Int, onCreated: (Int) -> Unit) {
        val safeMinutes = minutes.coerceIn(1, 180)
        viewModelScope.launch {
            val id = container.presetRepository.save(
                Preset(
                    name = getApplication<Application>().getString(
                        com.hush.focus.R.string.timer_preset_custom_name,
                        safeMinutes
                    ),
                    minutes = safeMinutes,
                    soundId = selectedSound.value?.id,
                    strict = strict.value
                )
            )
            if (id > 0) {
                plannedSec.value = safeMinutes * 60
                onCreated(safeMinutes)
            }
        }
    }

    fun refreshDailyState() {
        viewModelScope.launch { container.playerRepository.refreshDailyState() }
    }
}
