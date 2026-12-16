package com.hush.focus.session;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.app.ServiceCompat;

import com.hush.focus.R;
import com.hush.focus.app.AppContainer;
import com.hush.focus.data.local.Sound;
import com.hush.focus.data.repo.FinishResult;
import com.hush.focus.data.repo.PickupDraft;
import com.hush.focus.data.repo.SessionDraft;
import com.hush.focus.domain.EngineState;
import com.hush.focus.domain.FaceDownDetector;
import com.hush.focus.domain.PenaltyCalculator;
import com.hush.focus.domain.PickupEvent;
import com.hush.focus.domain.SessionConfig;
import com.hush.focus.domain.SessionEngine;
import com.hush.focus.domain.SessionMetrics;
import com.hush.focus.domain.Transition;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;

/**
 * Foreground media-playback service that owns a focus session. Handler loop on the main thread,
 * and every repository callback is marshalled back to the main thread before it touches engine or
 * UI state.
 */
public final class FocusSessionService extends Service {

    public static final String ACTION_ARM = "com.hush.focus.action.ARM";
    public static final String ACTION_TOKEN = "com.hush.focus.action.TOKEN";
    public static final String ACTION_ABORT = "com.hush.focus.action.ABORT";
    public static final String ACTION_PAUSE_TOGGLE = "com.hush.focus.action.PAUSE_TOGGLE";

    public static final String EXTRA_PLANNED_SEC = "planned_sec";
    public static final String EXTRA_SOUND_ID = "sound_id";
    public static final String EXTRA_STRICT = "strict";
    public static final String EXTRA_GRACE_SEC = "grace_sec";
    public static final String EXTRA_SPOTIFY_URI = "spotify_uri";
    public static final String EXTRA_SPOTIFY_NAME = "spotify_name";

    public static final int FOREGROUND_ID = HushNotifications.ID_ONGOING;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "hush-session");
        thread.setDaemon(true);
        return thread;
    });
    private final Runnable tickRunnable = this::tick;

    private AppContainer container;
    private SessionAudio audio;
    private AudioManager audioManager;

    @Nullable
    private SessionEngine engine;
    @Nullable
    private SessionConfig config;
    @Nullable
    private Sound sound;
    @Nullable
    private String spotifyName;
    @Nullable
    private SpotifyPlayback spotifyPlayback;
    private boolean spotifyPlaying;
    private long startedAtEpoch = 0L;

    @Nullable
    private SensorManager sensorManager;
    @Nullable
    private Sensor accelerometer;
    @Nullable
    private Sensor proximity;
    @Nullable
    private FaceDownDetector detector;
    private boolean proximityNear;

    @Nullable
    private PowerManager.WakeLock wakeLock;
    private boolean startedForeground;
    private boolean finishing;
    private boolean callActive;
    private boolean manualPaused;
    private volatile boolean hapticsEnabled = true;
    private String lastNotificationKey = "";
    private boolean everStartedAudio;
    private boolean tokenRequestInFlight;
    private boolean spotifyErrorPosted;
    private volatile boolean destroyed;

    private final SensorEventListener accelerometerListener = new SensorEventListener() {
        @Override
        public void onSensorChanged(SensorEvent event) {
            FaceDownDetector current = detector;
            if (current == null) {
                return;
            }
            Transition transition = current.onSample(
                    event.values[0],
                    event.values[1],
                    event.values[2],
                    proximityNear
            );
            if (transition == Transition.ENTERED_FACE_DOWN) {
                faceDownConfirmed();
            } else if (transition == Transition.EXITED_FACE_DOWN) {
                phoneLifted();
            }
        }

        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {

        }
    };

    private final SensorEventListener proximityListener = new SensorEventListener() {
        @Override
        public void onSensorChanged(SensorEvent event) {
            Sensor current = proximity;
            if (current == null) {
                return;
            }
            proximityNear = event.values.length > 0
                    && event.values[0] < current.getMaximumRange() * 0.5f;
        }

        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {

        }
    };



    /**
     * Initializes the component and its views.
     */
    @Override
    public void onCreate() {
        super.onCreate();
        container = AppContainer.get(this);
        audio = new SessionAudio(this, container.getMediaDataSourceFactory());
        audioManager = getSystemService(AudioManager.class);
        runOnIo(() -> {

            try {
                container.getPlayerRepository().ensureInitialized().join();
            } catch (RuntimeException ignored) {

            }
            try {
                hapticsEnabled = container.getSettingsAccess().haptics();
            } catch (RuntimeException ignored) {

            }
        });
    }



    /**
     * Dispatches the service command and returns its restart mode.
     *
     * @param intent the intent
     * @param flags the flags
     * @param startId the start id
     * @return the numeric result
     */
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : null;
        if (ACTION_ARM.equals(action)) {
            long rawSoundId = intent.getLongExtra(EXTRA_SOUND_ID, -1L);
            arm(
                    intent.getIntExtra(EXTRA_PLANNED_SEC, 25 * 60),
                    rawSoundId > 0L ? rawSoundId : null,
                    intent.getBooleanExtra(EXTRA_STRICT, false),
                    intent.getIntExtra(EXTRA_GRACE_SEC, 10),
                    intent.getStringExtra(EXTRA_SPOTIFY_URI),
                    intent.getStringExtra(EXTRA_SPOTIFY_NAME)
            );
        } else if (ACTION_TOKEN.equals(action)) {
            useToken();
        } else if (ACTION_PAUSE_TOGGLE.equals(action)) {
            togglePause();
        } else if (ACTION_ABORT.equals(action)) {
            abortSession();
        }
        return START_NOT_STICKY;
    }



    /**
     * Arms a new session with the configured options.
     *
     * @param plannedSec the planned sec
     * @param soundId sound identifier
     * @param strict whether strict mode is enabled
     * @param graceSec the grace sec
     * @param spotifyUri the spotify uri
     * @param spotifyName the spotify name
     */
    private void arm(
            int plannedSec,
            @Nullable Long soundId,
            boolean strict,
            int graceSec,
            @Nullable String spotifyUri,
            @Nullable String spotifyName
    ) {
        boolean useSpotify = !isBlank(spotifyUri);
        SessionEngine existing = engine;
        if (existing != null && existing.getState() != EngineState.Done
                && existing.getState() != EngineState.Stop) {
            return;
        }
        int safePlannedSec = Math.max(plannedSec, 60);
        config = new SessionConfig(
                safePlannedSec,
                useSpotify ? null : soundId,
                strict,
                Math.min(Math.max(graceSec, 5), 20)
        );
        this.spotifyName = spotifyName;
        spotifyPlaying = false;
        spotifyErrorPosted = false;
        spotifyPlayback = useSpotify
                ? new SpotifyPlayback(container.getSpotifyRepository(), spotifyUri)
                : null;
        startedAtEpoch = System.currentTimeMillis();
        finishing = false;
        manualPaused = false;
        callActive = false;
        everStartedAudio = false;
        proximityNear = false;

        Notification initial = HushNotifications.ongoing(
                this,
                getString(R.string.app_name),
                getString(R.string.notif_foreground_arming),
                safePlannedSec * 1000L,
                false,
                false,
                false,
                false
        );
        ServiceCompat.startForeground(
                this,
                FOREGROUND_ID,
                initial,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                        ? ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                        : 0
        );
        startedForeground = true;

        SessionEngine next = new SessionEngine(
                config,
                SystemClock::elapsedRealtime,
                strike -> PenaltyCalculator.penaltySeconds(strike, strict)
        );
        engine = next;
        next.start();
        SessionStore.get().set(new SessionState.Arming(
                useSpotify ? null : soundId,
                safePlannedSec
        ));

        registerSensors();
        acquireWakeLock(safePlannedSec);
        persistSnapshot();
        if (useSpotify) {
            sound = null;
        } else {
            loadSound(soundId);
        }
        startTicker();

        if (soundId != null && !useSpotify) {
            try {
                container.getSoundRepository().incrementPlayCount(soundId);
            } catch (RuntimeException ignored) {

            }
        }
    }



    /**
     * Registers sensors.
     */
    private void registerSensors() {
        sensorManager = getSystemService(SensorManager.class);
        SensorManager manager = sensorManager;
        if (manager == null) {
            return;
        }
        detector = new FaceDownDetector(SystemClock::elapsedRealtime);
        accelerometer = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        proximity = manager.getDefaultSensor(Sensor.TYPE_PROXIMITY);
        if (accelerometer != null) {
            manager.registerListener(
                    accelerometerListener,
                    accelerometer,
                    SensorManager.SENSOR_DELAY_GAME
            );
        }
        if (proximity != null) {
            manager.registerListener(
                    proximityListener,
                    proximity,
                    SensorManager.SENSOR_DELAY_NORMAL
            );
        }
    }



    /**
     * Unregisters sensors.
     */
    private void unregisterSensors() {
        SensorManager manager = sensorManager;
        if (manager != null) {
            try {
                manager.unregisterListener(accelerometerListener);
            } catch (RuntimeException ignored) {

            }
            try {
                manager.unregisterListener(proximityListener);
            } catch (RuntimeException ignored) {

            }
        }
        sensorManager = null;
        detector = null;
        accelerometer = null;
        proximity = null;
    }



    /**
     * Acquire wake lock.
     *
     * @param plannedSec the planned sec
     */
    @SuppressWarnings("WakelockTimeout")
    private void acquireWakeLock(int plannedSec) {
        PowerManager powerManager = (PowerManager) getSystemService(Context.POWER_SERVICE);
        PowerManager.WakeLock lock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "Hush:FocusSession"
        );
        lock.setReferenceCounted(false);
        lock.acquire((Math.max(plannedSec, 1) + 600) * 1000L);
        wakeLock = lock;
    }



    /**
     * Release wake lock.
     */
    private void releaseWakeLock() {
        PowerManager.WakeLock lock = wakeLock;
        if (lock != null) {
            try {
                if (lock.isHeld()) {
                    lock.release();
                }
            } catch (RuntimeException ignored) {

            }
        }
        wakeLock = null;
    }



    /**
     * Loads sound.
     *
     * @param soundId sound identifier
     */
    private void loadSound(@Nullable Long soundId) {
        if (soundId == null) {
            return;
        }
        container.getSoundRepository().getSound(soundId).whenComplete((loaded, error) ->
                onMain(() -> {
                    if (loaded == null) {
                        return;
                    }
                    sound = loaded;
                    audio.prepare(loaded.previewUrl, false);
                    if (engine != null && engine.getState() == EngineState.Run) {
                        audio.start();
                        everStartedAudio = true;
                    }
                    updateOngoingNotification(true);
                })
        );
    }

    private void startTicker() {
        mainHandler.removeCallbacks(tickRunnable);
        mainHandler.post(tickRunnable);
    }

    private void stopTicker() {
        mainHandler.removeCallbacks(tickRunnable);
    }



    /**
     * Evaluates deadlines and advances the state machine.
     */
    private void tick() {
        if (destroyed) {
            return;
        }
        SessionEngine current = engine;
        if (current == null || finishing) {
            return;
        }
        updateCallState(current);
        int strikesBefore = current.getStrikes();
        EngineState stateBefore = current.getState();
        current.tick();
        if (current.getState() == EngineState.Done) {
            completeSession();
            return;
        }
        if (current.getState() == EngineState.Stop) {
            return;
        }
        if (current.getStrikes() > strikesBefore) {
            onStrike(current);
        }
        if (stateBefore == EngineState.Token && current.getState() == EngineState.WaitDown) {
            HushNotifications.postResume(this);
            Haptics.tick(this, hapticsEnabled);
        }
        SessionStore.get().set(mapState(current));
        updateSpotify(current);
        updateOngoingNotification(false);
        mainHandler.postDelayed(tickRunnable, 250);
    }



    /**
     * Updates call state.
     *
     * @param current the current
     */
    private void updateCallState(SessionEngine current) {
        int mode = audioManager.getMode();
        boolean inCall = mode == AudioManager.MODE_RINGTONE
                || mode == AudioManager.MODE_IN_CALL
                || mode == AudioManager.MODE_IN_COMMUNICATION;
        if (inCall == callActive) {
            return;
        }
        callActive = inCall;
        if (inCall) {
            audio.setPaused(true);
            current.pauseGraceForCall();
        } else {
            current.resumeGraceAfterCall();
            if (!manualPaused && current.getState() == EngineState.Run) {
                audio.setPaused(false);
            }
        }
        updateOngoingNotification(true);
    }



    /**
     * Face down confirmed.
     */
    private void faceDownConfirmed() {
        SessionEngine current = engine;
        if (current == null) {
            return;
        }
        EngineState state = current.getState();
        if (state != EngineState.Arm
                && state != EngineState.GraceState
                && state != EngineState.WaitDown
                && state != EngineState.Token) {
            return;
        }
        boolean wasArming = state == EngineState.Arm;
        current.onFaceDown();
        if (wasArming && !everStartedAudio) {
            audio.start();
            everStartedAudio = true;
        }
        HushNotifications.cancelLift(this);
        audio.stopDuck();
        Haptics.tick(this, hapticsEnabled);
        SessionStore.get().set(mapState(current));
        updateOngoingNotification(true);
    }



    /**
     * Phone lifted.
     */
    private void phoneLifted() {
        SessionEngine current = engine;
        if (current == null) {
            return;
        }
        if (current.getState() != EngineState.Run || callActive || manualPaused) {
            return;
        }
        current.onLift(System.currentTimeMillis());
        Haptics.doubleClick(this, hapticsEnabled);
        HushNotifications.postLift(this, config != null ? config.getGraceSec() : 10);
        audio.duckForStrike();
        SessionStore.get().set(mapState(current));
        updateOngoingNotification(true);
    }



    /**
     * Handles strike.
     *
     * @param current the current
     */
    private void onStrike(SessionEngine current) {
        Haptics.heavy(this, hapticsEnabled);
        HushNotifications.postStrike(this, current.getStrikes(), current.getLastPenaltySec());
        audio.duckForStrike();
        updateOngoingNotification(true);
    }



    /**
     * Uses token.
     */
    private void useToken() {
        SessionEngine current = engine;
        if (current == null || current.getState() != EngineState.GraceState
                || tokenRequestInFlight) {
            return;
        }
        tokenRequestInFlight = true;
        CompletableFuture<Boolean> request;
        try {
            request = container.getPlayerRepository().consumeToken();
        } catch (RuntimeException error) {
            request = CompletableFuture.completedFuture(false);
        }
        request.whenComplete((consumed, error) -> onMain(() -> {
            try {
                if (destroyed) {
                    return;
                }
                boolean ok = error == null && Boolean.TRUE.equals(consumed);
                if (!ok) {
                    HushNotifications.postTokenEmpty(this);
                    return;
                }
                SessionEngine active = engine;
                if (active == null || active.getState() != EngineState.GraceState) {
                    return;
                }
                active.onToken();
                HushNotifications.cancelLift(this);
                audio.stopDuck();
                Haptics.tick(this, hapticsEnabled);
                SessionStore.get().set(mapState(active));
                updateOngoingNotification(true);
            } finally {
                tokenRequestInFlight = false;
            }
        }));
    }



    /**
     * Toggles the manual pause state.
     */
    private void togglePause() {
        SessionEngine current = engine;
        if (current == null) {
            return;
        }
        EngineState next = current.togglePause();
        if (next == EngineState.Pause) {
            manualPaused = true;
            audio.setPaused(true);
        } else if (next == EngineState.Run) {
            manualPaused = false;
            audio.setPaused(false);
        } else {
            return;
        }
        SessionStore.get().set(mapState(current));
        updateOngoingNotification(true);
    }



    /**
     * Maps state.
     *
     * @param current the current
     * @return the resulting value
     */
    private SessionState mapState(SessionEngine current) {
        switch (current.getState()) {
            case Arm:
                return new SessionState.Arming(
                        config != null ? config.getSoundId() : null,
                        config != null ? config.getPlannedSec() : 0
                );
            case Run:
                return new SessionState.Running(
                        current.remainingMs(),
                        current.getStrikes(),
                        current.getPenaltySec()
                );
            case GraceState:
                return new SessionState.Grace(
                        current.graceRemainingMs(),
                        current.getStrikes()
                );
            case WaitDown:
                return new SessionState.WaitingFaceDown(
                        current.getStrikes(),
                        current.getLastPenaltySec()
                );
            case Token:
                return new SessionState.TokenPause(current.tokenRemainingMs());
            case Pause:
                return new SessionState.Paused(
                        current.remainingMs(),
                        current.getStrikes()
                );
            case Done:
                return new SessionState.Completed(-1L);
            case Stop:
            default:
                return new SessionState.Aborted("stopped");
        }
    }



    /**
     * Completes session.
     */
    private void completeSession() {
        SessionEngine current = engine;
        if (current == null || finishing) {
            return;
        }
        finishing = true;
        stopTicker();
        long endedAt = System.currentTimeMillis();
        SessionDraft draft = buildDraft(current, endedAt);

        CompletableFuture<FinishResult> request;
        try {
            request = container.getSessionRepository().finish(draft);
        } catch (RuntimeException error) {
            request = CompletableFuture.completedFuture(null);
        }
        request.handle((result, error) -> {
            try {
                container.getSettingsAccess().setActiveSessionSnapshot(null);
            } catch (RuntimeException ignored) {

            }
            onMain(() -> {
                if (destroyed) {
                    return;
                }
                long sessionId = result != null ? result.getSessionId() : -1L;
                SessionStore.get().set(new SessionState.Completed(sessionId));
                if (result != null) {
                    HushNotifications.postComplete(this, sessionId, result.getScore());
                    for (String id : result.getAchievements()) {
                        HushNotifications.postAchievement(this, id);
                    }
                    if (result.isLeveledUp()) {
                        HushNotifications.postLevelUp(this, result.getNewLevel());
                    }
                }
                Haptics.complete(this, hapticsEnabled);
                cleanup(true);
            });
            return null;
        });
    }



    /**
     * Aborts session.
     */
    private void abortSession() {
        SessionEngine current = engine;
        if (current == null) {
            stopSelf();
            return;
        }
        if (finishing) {
            return;
        }
        finishing = true;
        stopTicker();
        current.abort();
        long endedAt = System.currentTimeMillis();
        SessionDraft draft = buildDraft(current, endedAt);

        CompletableFuture<Long> request;
        try {
            request = container.getSessionRepository().abort(draft);
        } catch (RuntimeException error) {
            request = CompletableFuture.completedFuture(null);
        }
        request.handle((sessionId, error) -> {
            try {
                container.getSettingsAccess().setActiveSessionSnapshot(null);
            } catch (RuntimeException ignored) {

            }
            onMain(() -> {
                if (destroyed) {
                    return;
                }
                SessionStore.get().set(new SessionState.Aborted("ended"));
                HushNotifications.cancelLift(this);
                cleanup(true);
            });
            return null;
        });
    }



    /**
     * Builds draft.
     *
     * @param current the current
     * @param endedAt the ended at
     * @return the resulting value
     */
    private SessionDraft buildDraft(SessionEngine current, long endedAt) {
        SessionMetrics metrics = current.metrics(endedAt);
        List<PickupDraft> pickups = new ArrayList<>();
        for (PickupEvent pickup : current.getPickups()) {
            pickups.add(new PickupDraft(
                    pickup.getWallClockMillis(),
                    pickup.getDurationMs(),
                    pickup.getWasStrike(),
                    pickup.getPenaltySec()
            ));
        }
        return new SessionDraft(
                config != null ? config.getSoundId() : null,
                startedAtEpoch,
                endedAt,
                metrics.getPlannedSec(),

                (int) (metrics.getFaceDownSec() / 1000L),
                (int) (metrics.getAwaySec() / 1000L),
                metrics.getStrikes(),
                metrics.getGraceReturns(),
                metrics.getTokensUsed(),
                metrics.getPenaltySec(),
                metrics.getStrict(),
                pickups
        );
    }



    /**
     * Updates spotify.
     *
     * @param current the current
     */
    private void updateSpotify(SessionEngine current) {
        SpotifyPlayback playback = spotifyPlayback;
        if (playback == null) {
            return;
        }
        boolean shouldPlay = current.getState() == EngineState.Run
                && !manualPaused
                && !callActive;
        if (shouldPlay == spotifyPlaying) {
            return;
        }
        spotifyPlaying = shouldPlay;
        runOnIo(() -> {
            try {
                playback.setPlaying(shouldPlay);
            } catch (RuntimeException error) {
                onMain(() -> {
                    if (shouldPlay && !spotifyErrorPosted) {
                        spotifyErrorPosted = true;
                        HushNotifications.postSpotifyProblem(this);
                    }
                });
            }
        });
    }



    /**
     * Stops spotify.
     */
    private void stopSpotify() {
        SpotifyPlayback playback = spotifyPlayback;
        if (playback == null) {
            return;
        }
        spotifyPlayback = null;
        spotifyPlaying = false;
        runOnIo(() -> {
            try {
                playback.stop();
            } catch (RuntimeException ignored) {

            }
        });
    }



    /**
     * Cleanup.
     *
     * @param stopEngine the stop engine
     */
    private void cleanup(boolean stopEngine) {
        stopTicker();
        unregisterSensors();
        releaseWakeLock();
        stopSpotify();
        audio.fadeOutAndRelease(null);
        if (startedForeground) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE);
            startedForeground = false;
        }
        if (stopEngine) {
            engine = null;
        }
        stopSelf();
    }



    /**
     * Persist snapshot.
     */
    private void persistSnapshot() {
        SessionConfig current = config;
        if (current == null) {
            return;
        }
        SessionSnapshot snapshot = new SessionSnapshot(
                startedAtEpoch,
                current.getPlannedSec(),
                current.getSoundId(),
                current.getStrict(),
                current.getGraceSec()
        );
        String json = SessionSnapshotCodec.encode(snapshot);
        runOnIo(() -> {
            try {
                container.getSettingsAccess().setActiveSessionSnapshot(json);
            } catch (RuntimeException ignored) {

            }
        });
    }



    /**
     * Updates ongoing notification.
     *
     * @param force the force
     */
    @SuppressLint("MissingPermission")
    private void updateOngoingNotification(boolean force) {
        SessionEngine current = engine;
        if (current == null) {
            return;
        }
        SessionState state = mapState(current);
        StringBuilder key = new StringBuilder(state.getClass().getSimpleName());
        key.append(':')
                .append(current.getStrikes())
                .append(':')
                .append(current.getPenaltySec())
                .append(':');
        if (state instanceof SessionState.Running running) {
            key.append(running.remainingMs() / 5000);
        } else if (state instanceof SessionState.Grace grace) {
            key.append(grace.graceRemainingMs() / 1000);
        } else if (state instanceof SessionState.TokenPause tokenPause) {
            key.append(tokenPause.remainingPauseMs() / 1000);
        }
        key.append(':').append(callActive);
        if (!force && key.toString().equals(lastNotificationKey)) {
            return;
        }
        lastNotificationKey = key.toString();

        String title = spotifyName != null
                ? spotifyName
                : sound != null ? sound.name : getString(R.string.app_name);
        String strikesText = getResources().getQuantityString(
                R.plurals.timer_strikes,
                current.getStrikes(),
                current.getStrikes()
        );
        boolean alert = state instanceof SessionState.Grace
                || state instanceof SessionState.WaitingFaceDown;
        String status;
        if (state instanceof SessionState.Arming) {
            status = getString(R.string.notif_foreground_arming);
        } else if (state instanceof SessionState.Running running) {
            status = getString(
                    R.string.notif_foreground_text,
                    formatClock(running.remainingMs()),
                    current.getStrikes() == 0
                            ? getString(R.string.timer_strikes_none)
                            : strikesText
            );
        } else if (state instanceof SessionState.Grace grace) {
            status = getString(
                    R.string.notif_foreground_grace,
                    (int) ((grace.graceRemainingMs() + 999) / 1000)
            );
        } else if (state instanceof SessionState.WaitingFaceDown waiting) {
            status = getString(R.string.notif_foreground_waiting, waiting.strikes());
        } else if (state instanceof SessionState.TokenPause) {
            status = getString(R.string.timer_token_title);
        } else if (state instanceof SessionState.Paused) {
            status = getString(R.string.notif_foreground_paused);
        } else {
            status = getString(R.string.app_name);
        }

        long remainingMs = 0L;
        if (state instanceof SessionState.Running running) {
            remainingMs = running.remainingMs();
        } else if (state instanceof SessionState.Paused paused) {
            remainingMs = paused.remainingMs();
        }
        Notification notification = HushNotifications.ongoing(
                this,
                title,
                status,
                remainingMs,
                state instanceof SessionState.Running && !callActive,
                state instanceof SessionState.Paused,
                true,
                alert
        );
        try {
            NotificationManagerCompat.from(this).notify(FOREGROUND_ID, notification);
        } catch (RuntimeException ignored) {

        }
    }

    private String formatClock(long ms) {
        long total = Math.max(ms / 1000L, 0L);
        return String.format(Locale.US, "%d:%02d", total / 60L, total % 60L);
    }



    /**
     * Handles main.
     *
     * @param action task to execute
     */
    private void onMain(Runnable action) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            if (!destroyed) {
                action.run();
            }
        } else {
            mainHandler.post(() -> {
                if (!destroyed) {
                    action.run();
                }
            });
        }
    }

    private void runOnIo(Runnable action) {
        try {
            ioExecutor.execute(action);
        } catch (RejectedExecutionException ignored) {

        }
    }



    /**
     * Returns whether blank.
     *
     * @param value value to apply
     * @return true when the condition holds
     */
    private static boolean isBlank(@Nullable String value) {
        if (value == null) {
            return true;
        }
        for (int i = 0; i < value.length(); i++) {
            if (!Character.isWhitespace(value.charAt(i))) {
                return false;
            }
        }
        return true;
    }



    /**
     * Releases resources when the component is destroyed.
     */
    @Override
    public void onDestroy() {
        destroyed = true;
        stopTicker();
        unregisterSensors();
        releaseWakeLock();
        stopSpotify();
        if (audio != null) {
            audio.release();
        }
        mainHandler.removeCallbacksAndMessages(null);
        ioExecutor.shutdown();
        super.onDestroy();
    }



    /**
     * Handles bind.
     *
     * @param intent the intent
     * @return the resulting value
     */
    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
