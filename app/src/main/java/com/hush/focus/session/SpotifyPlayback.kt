package com.hush.focus.session

import com.hush.focus.data.repo.SpotifyRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Bridges the focus engine to Spotify. The first play starts the chosen
 * playlist; later plays resume the current context.
 */
class SpotifyPlayback(
    private val repository: SpotifyRepository,
    private val playlistUri: String
) {
    private val mutex = Mutex()
    private var started = false
    private var playing = false

    suspend fun setPlaying(play: Boolean) = mutex.withLock {
        if (play == playing) return@withLock
        playing = play
        if (play) {
            if (started) repository.resume() else {
                repository.play(playlistUri)
                started = true
            }
        } else {
            repository.pause()
        }
    }

    suspend fun stop() = mutex.withLock {
        if (!playing) return@withLock
        playing = false
        repository.pause()
    }
}
