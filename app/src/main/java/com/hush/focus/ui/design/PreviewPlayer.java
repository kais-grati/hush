package com.hush.focus.ui.design;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.cache.CacheDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;

import com.hush.focus.data.local.Sound;

/**
 * One preview player for the whole app. Only one soundscape previews at a time, no matter which
 * screen started it. LiveData with the same initial values.
 */
@UnstableApi
public class PreviewPlayer {

    private final ExoPlayer player;

    private final MutableLiveData<Long> playingId = new MutableLiveData<>(null);
    private final MutableLiveData<Boolean> isPlaying = new MutableLiveData<>(Boolean.FALSE);
    private final MutableLiveData<Long> positionMs = new MutableLiveData<>(0L);
    private final MutableLiveData<Long> durationMs = new MutableLiveData<>(0L);

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (player.isPlaying()) {
                set(positionMs, Math.max(player.getCurrentPosition(), 0L));
                set(durationMs, Math.max(player.getDuration(), 0L));
                handler.postDelayed(this, 250);
            }
        }
    };



    /**
     * Creates a new PreviewPlayer instance.
     *
     * @param context application context
     * @param dataSourceFactory the data source factory
     */
    public PreviewPlayer(Context context, CacheDataSource.Factory dataSourceFactory) {
        player = new ExoPlayer.Builder(context)
                .setMediaSourceFactory(new DefaultMediaSourceFactory(dataSourceFactory))
                .build();

        set(playingId, null);
        set(isPlaying, false);
        set(positionMs, 0L);
        set(durationMs, 0L);

        player.addListener(new Player.Listener() {
            @Override
            public void onIsPlayingChanged(boolean playing) {
                set(isPlaying, playing);
                if (playing) {
                    handler.removeCallbacks(ticker);
                    handler.post(ticker);
                }
            }

            @Override
            public void onPlaybackStateChanged(int playbackState) {
                if (playbackState == Player.STATE_READY) {
                    set(durationMs, Math.max(player.getDuration(), 0L));
                }
                if (playbackState == Player.STATE_ENDED) {
                    set(isPlaying, false);
                    set(playingId, null);
                    set(positionMs, 0L);
                }
            }

            @Override
            public void onPlayerError(PlaybackException error) {
                set(isPlaying, false);
                set(playingId, null);
            }
        });
    }

    public LiveData<Long> getPlayingId() {
        return playingId;
    }

    public LiveData<Boolean> getIsPlaying() {
        return isPlaying;
    }

    public LiveData<Long> getPositionMs() {
        return positionMs;
    }

    public LiveData<Long> getDurationMs() {
        return durationMs;
    }



    /**
     * Toggles the current state.
     *
     * @param sound sound data
     */
    public void toggle(Sound sound) {
        Long playing = playingId.getValue();
        if (playing != null && playing == sound.id) {
            if (player.isPlaying()) {
                player.pause();
            } else {
                player.play();
            }
            return;
        }
        String previewUrl = sound.previewUrl;
        if (previewUrl == null || previewUrl.trim().isEmpty()) {
            return;
        }
        set(playingId, sound.id);
        set(positionMs, 0L);
        set(durationMs, sound.durationSec * 1000L);
        try {
            player.setMediaItem(MediaItem.fromUri(Uri.parse(previewUrl)));
            player.prepare();
            player.play();
        } catch (RuntimeException e) {
            set(playingId, null);
            set(isPlaying, false);
        }
    }

    public void pause() {
        player.pause();
    }



    /**
     * Stops the session.
     */
    public void stop() {
        player.stop();
        set(playingId, null);
        set(isPlaying, false);
        set(positionMs, 0L);
    }

    public void seekTo(long ms) {
        player.seekTo(Math.max(ms, 0L));
        set(positionMs, Math.max(ms, 0L));
    }

    public void release() {
        handler.removeCallbacks(ticker);
        player.release();
    }



    /**
     * Sets the value.
     *
     * @param live the live
     * @param value value to apply
     */
    private static <T> void set(MutableLiveData<T> live, @Nullable T value) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            live.setValue(value);
        } else {
            live.postValue(value);
        }
    }
}
