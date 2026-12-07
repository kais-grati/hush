package com.hush.focus.ui.design

import androidx.media3.common.util.UnstableApi
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.hush.focus.data.local.Sound
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * One preview player for the whole app. Only one soundscape previews at a
 * time, no matter which screen started it.
 */
@androidx.annotation.OptIn(UnstableApi::class)
class PreviewPlayer(
    context: Context,
    dataSourceFactory: CacheDataSource.Factory
) {
    private val player: ExoPlayer = ExoPlayer.Builder(context)
        .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
        .build()

    private val _playingId = MutableStateFlow<Long?>(null)
    val playingId: StateFlow<Long?> = _playingId.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            if (player.isPlaying) {
                _positionMs.value = player.currentPosition.coerceAtLeast(0L)
                _durationMs.value = player.duration.coerceAtLeast(0L)
                handler.postDelayed(this, 250)
            }
        }
    }

    init {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _isPlaying.value = isPlaying
                if (isPlaying) {
                    handler.removeCallbacks(ticker)
                    handler.post(ticker)
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    _durationMs.value = player.duration.coerceAtLeast(0L)
                }
                if (playbackState == Player.STATE_ENDED) {
                    _isPlaying.value = false
                    _playingId.value = null
                    _positionMs.value = 0L
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                _isPlaying.value = false
                _playingId.value = null
            }
        })
    }

    fun toggle(sound: Sound) {
        if (_playingId.value == sound.id) {
            if (player.isPlaying) {
                player.pause()
            } else {
                player.play()
            }
            return
        }
        if (sound.previewUrl.isBlank()) return
        _playingId.value = sound.id
        _positionMs.value = 0L
        _durationMs.value = sound.durationSec * 1000L
        runCatching {
            player.setMediaItem(MediaItem.fromUri(Uri.parse(sound.previewUrl)))
            player.prepare()
            player.play()
        }.onFailure {
            _playingId.value = null
            _isPlaying.value = false
        }
    }

    fun pause() {
        player.pause()
    }

    fun stop() {
        player.stop()
        _playingId.value = null
        _isPlaying.value = false
        _positionMs.value = 0L
    }

    fun seekTo(ms: Long) {
        player.seekTo(ms.coerceAtLeast(0L))
        _positionMs.value = ms.coerceAtLeast(0L)
    }

    fun release() {
        handler.removeCallbacks(ticker)
        player.release()
    }
}