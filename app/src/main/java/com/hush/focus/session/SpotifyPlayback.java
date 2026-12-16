package com.hush.focus.session;

import com.hush.focus.data.repo.SpotifyRepository;

/**
 * Bridges the focus engine to Spotify. The first play starts the chosen
 */
public final class SpotifyPlayback {

    private final SpotifyRepository repository;
    private final String playlistUri;

    private boolean started;
    private boolean playing;

    public SpotifyPlayback(SpotifyRepository repository, String playlistUri) {
        this.repository = repository;
        this.playlistUri = playlistUri;
    }



    /**
     * Blocks until the request finishes; call from a background thread.
     *
     * @param play the play
     */
    public synchronized void setPlaying(boolean play) {
        if (play == playing) {
            return;
        }
        playing = play;
        if (play) {
            if (started) {
                repository.resume().join();
            } else {
                repository.play(playlistUri).join();
                started = true;
            }
        } else {
            repository.pause().join();
        }
    }



    /**
     * Blocks until the pause request finishes; call from a background thread.
     */
    public synchronized void stop() {
        if (!playing) {
            return;
        }
        playing = false;
        repository.pause().join();
    }
}
