package com.hush.focus.session.javaport;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.Nullable;
import androidx.annotation.OptIn;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.cache.CacheDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;

/**
 * Looping ambient audio for a session. Fades in and out over 2 s and ducks to
 * 40 % while a strike is being explained. Java port of SessionAudio.kt.
 */
@OptIn(markerClass = UnstableApi.class)
public final class SessionAudio {

    private final Context context;
    private final CacheDataSource.Factory dataSourceFactory;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final AudioManager audioManager;

    @Nullable
    private ExoPlayer player;
    private boolean active;
    @Nullable
    private ValueAnimator fade;
    @Nullable
    private Runnable duckRun;

    private final AudioManager.OnAudioFocusChangeListener focusListener = change -> {
        switch (change) {
            case AudioManager.AUDIOFOCUS_LOSS:
                if (player != null) {
                    player.pause();
                }
                break;
            case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT:
            case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK:
                if (player != null) {
                    player.setVolume(0.2f);
                }
                break;
            case AudioManager.AUDIOFOCUS_GAIN:
                if (active && player != null) {
                    player.play();
                    player.setVolume(1f);
                }
                break;
            default:
                break;
        }
    };

    private final AudioFocusRequest focusRequest = new AudioFocusRequest.Builder(
            AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(new android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build())
            .setWillPauseWhenDucked(false)
            .setOnAudioFocusChangeListener(focusListener)
            .build();

    public SessionAudio(Context context, CacheDataSource.Factory dataSourceFactory) {
        this.context = context.getApplicationContext();
        this.dataSourceFactory = dataSourceFactory;
        this.audioManager = context.getSystemService(AudioManager.class);
    }

    public void prepare(String source, boolean autoplay) {
        if (source == null || source.trim().isEmpty()) {
            return;
        }
        cancelFade();
        if (player != null) {
            player.release();
        }
        ExoPlayer next = buildPlayer();
        player = next;
        try {
            next.setMediaItem(MediaItem.fromUri(Uri.parse(source)));
            next.prepare();
        } catch (RuntimeException ignored) {
            // Kotlin wrapped this in runCatching; a bad URI must not end the session.
        }
        if (autoplay) {
            start();
        }
    }

    public void start() {
        ExoPlayer current = player;
        if (current == null) {
            return;
        }
        active = true;
        requestFocus();
        current.setPlayWhenReady(true);
        current.setVolume(0f);
        fadeTo(1f, 2000, null);
    }

    public void pause() {
        active = false;
        if (player != null) {
            player.pause();
        }
        cancelFade();
    }

    public void resume() {
        if (player == null) {
            return;
        }
        active = true;
        requestFocus();
        player.play();
        fadeTo(1f, 1200, null);
    }

    public void setPaused(boolean paused) {
        if (paused) {
            if (player != null) {
                player.pause();
            }
        } else if (active && player != null) {
            player.play();
        }
    }

    public void duckForStrike() {
        if (player == null) {
            return;
        }
        cancelFade();
        if (duckRun != null) {
            handler.removeCallbacks(duckRun);
        }
        fadeTo(0.4f, 300, null);
        Runnable restore = () -> {
            if (active) {
                fadeTo(1f, 700, null);
            }
        };
        duckRun = restore;
        handler.postDelayed(restore, 3000);
    }

    public void stopDuck() {
        if (duckRun != null) {
            handler.removeCallbacks(duckRun);
            duckRun = null;
        }
        if (active) {
            fadeTo(1f, 500, null);
        }
    }

    public void fadeOutAndRelease() {
        fadeOutAndRelease(null);
    }

    public void fadeOutAndRelease(@Nullable Runnable onDone) {
        active = false;
        cancelFade();
        ExoPlayer current = player;
        if (current == null) {
            if (onDone != null) {
                onDone.run();
            }
            return;
        }
        fadeTo(0f, 2000, () -> {
            current.pause();
            current.release();
            player = null;
            abandonFocus();
            if (onDone != null) {
                onDone.run();
            }
        });
    }

    public void release() {
        cancelFade();
        if (duckRun != null) {
            handler.removeCallbacks(duckRun);
            duckRun = null;
        }
        if (player != null) {
            player.release();
            player = null;
        }
        abandonFocus();
    }

    public boolean isPrepared() {
        return player != null;
    }

    private ExoPlayer buildPlayer() {
        ExoPlayer next = new ExoPlayer.Builder(context)
                .setMediaSourceFactory(new DefaultMediaSourceFactory(dataSourceFactory))
                .setAudioAttributes(
                        new AudioAttributes.Builder()
                                .setUsage(C.USAGE_MEDIA)
                                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                                .build(),
                        false
                )
                .setHandleAudioBecomingNoisy(true)
                .build();
        next.setRepeatMode(Player.REPEAT_MODE_ONE);
        next.setVolume(0f);
        return next;
    }

    private void fadeTo(float target, long durationMs, @Nullable Runnable end) {
        ExoPlayer current = player;
        if (current == null) {
            return;
        }
        cancelFade();
        float start = current.getVolume();
        ValueAnimator animator = ValueAnimator.ofFloat(start, target);
        animator.setDuration(durationMs);
        animator.addUpdateListener(animation ->
                current.setVolume((float) animation.getAnimatedValue()));
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (end != null) {
                    end.run();
                }
            }
        });
        fade = animator;
        animator.start();
    }

    private void cancelFade() {
        if (fade != null) {
            fade.cancel();
            fade = null;
        }
    }

    private void requestFocus() {
        try {
            audioManager.requestAudioFocus(focusRequest);
        } catch (RuntimeException ignored) {
            // Audio focus is best-effort, like the Kotlin runCatching.
        }
    }

    private void abandonFocus() {
        try {
            audioManager.abandonAudioFocusRequest(focusRequest);
        } catch (RuntimeException ignored) {
            // See requestFocus().
        }
    }
}
