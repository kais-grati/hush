package com.hush.focus.session

import androidx.media3.common.util.UnstableApi
import android.animation.ValueAnimator
import android.content.Context
import android.media.AudioAttributes as AndroidAudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes as Media3AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory

/**
 * Looping ambient audio for a session. Fades in and out over 2 s and ducks to
 * 40 % while a strike is being explained.
 */
@androidx.annotation.OptIn(UnstableApi::class)
class SessionAudio(
    private val context: Context,
    private val dataSourceFactory: CacheDataSource.Factory
) {
    private val handler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                pausedForFocus = true
                player?.pause()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                pausedForFocus = true
                player?.volume = 0.2f
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                pausedForFocus = false
                if (active) {
                    player?.play()
                    player?.volume = 1f
                }
            }
        }
    }

    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(
            AndroidAudioAttributes.Builder()
                .setUsage(AndroidAudioAttributes.USAGE_MEDIA)
                .setContentType(AndroidAudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        .setWillPauseWhenDucked(false)
        .setOnAudioFocusChangeListener(focusListener)
        .build()

    private var player: ExoPlayer? = null
    private var active = false
    private var pausedForFocus = false
    private var ducked = false
    private var fade: ValueAnimator? = null
    private var duckRun: Runnable? = null

    private fun buildPlayer(): ExoPlayer = ExoPlayer.Builder(context)
        .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
        .setAudioAttributes(
            Media3AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build(),
            false
        )
        .setHandleAudioBecomingNoisy(true)
        .build()
        .apply {
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
        }

    fun prepare(source: String, autoplay: Boolean) {
        if (source.isBlank()) return
        fade?.cancel()
        player?.release()
        val p = buildPlayer()
        player = p
        runCatching {
            p.setMediaItem(MediaItem.fromUri(Uri.parse(source)))
            p.prepare()
        }
        if (autoplay) start()
    }

    fun start() {
        val p = player ?: return
        active = true
        requestFocus()
        p.playWhenReady = true
        p.volume = 0f
        fadeTo(1f, 2000)
    }

    fun pause() {
        active = false
        player?.pause()
        fade?.cancel()
    }

    fun resume() {
        if (player == null) return
        active = true
        requestFocus()
        player?.play()
        fadeTo(1f, 1200)
    }

    fun setPaused(paused: Boolean) {
        if (paused) player?.pause() else if (active) player?.play()
    }

    fun duckForStrike() {
        val p = player ?: return
        ducked = true
        fade?.cancel()
        duckRun?.let { handler.removeCallbacks(it) }
        fadeTo(0.4f, 300)
        val restore = Runnable {
            ducked = false
            if (active) fadeTo(1f, 700)
        }
        duckRun = restore
        handler.postDelayed(restore, 3000)
    }

    fun stopDuck() {
        ducked = false
        duckRun?.let { handler.removeCallbacks(it) }
        duckRun = null
        if (active) fadeTo(1f, 500)
    }

    fun fadeOutAndRelease(onDone: (() -> Unit)? = null) {
        active = false
        fade?.cancel()
        val p = player
        if (p == null) {
            onDone?.invoke()
            return
        }
        fadeTo(0f, 2000) {
            p.pause()
            p.release()
            player = null
            abandonFocus()
            onDone?.invoke()
        }
    }

    fun release() {
        fade?.cancel()
        duckRun?.let { handler.removeCallbacks(it) }
        player?.release()
        player = null
        abandonFocus()
    }

    private fun fadeTo(target: Float, durationMs: Long, end: (() -> Unit)? = null) {
        val p = player ?: return
        fade?.cancel()
        val start = p.volume
        val animator = ValueAnimator.ofFloat(start, target).apply {
            this.duration = durationMs
            addUpdateListener { p.volume = it.animatedValue as Float }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    end?.invoke()
                }
            })
        }
        fade = animator
        animator.start()
    }

    private fun requestFocus() {
        runCatching { audioManager.requestAudioFocus(focusRequest) }
    }

    private fun abandonFocus() {
        runCatching { audioManager.abandonAudioFocusRequest(focusRequest) }
    }

    fun isPrepared(): Boolean = player != null
}