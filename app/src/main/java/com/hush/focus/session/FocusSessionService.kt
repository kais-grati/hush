package com.hush.focus.session

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.hush.focus.HushApplication
import com.hush.focus.R
import com.hush.focus.app.AppContainer
import com.hush.focus.data.local.Sound
import com.hush.focus.data.repo.SessionDraft
import com.hush.focus.domain.EngineState
import com.hush.focus.domain.FaceDownDetector
import com.hush.focus.domain.SessionConfig
import com.hush.focus.domain.SessionEngine
import com.hush.focus.domain.Transition
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

class FocusSessionService : Service() {

    companion object {
        const val ACTION_ARM = "com.hush.focus.action.ARM"
        const val ACTION_TOKEN = "com.hush.focus.action.TOKEN"
        const val ACTION_ABORT = "com.hush.focus.action.ABORT"
        const val ACTION_PAUSE_TOGGLE = "com.hush.focus.action.PAUSE_TOGGLE"

        const val EXTRA_PLANNED_SEC = "planned_sec"
        const val EXTRA_SOUND_ID = "sound_id"
        const val EXTRA_STRICT = "strict"
        const val EXTRA_GRACE_SEC = "grace_sec"
        const val EXTRA_SPOTIFY_URI = "spotify_uri"
        const val EXTRA_SPOTIFY_NAME = "spotify_name"

        const val FOREGROUND_ID = HushNotifications.ID_ONGOING
    }

    private lateinit var container: AppContainer
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var audio: SessionAudio
    private lateinit var audioManager: AudioManager

    private var engine: SessionEngine? = null
    private var config: SessionConfig? = null
    private var sound: Sound? = null
    private var spotifyName: String? = null
    private var spotifyPlayback: SpotifyPlayback? = null
    private var spotifyPlaying = false
    private var startedAtEpoch: Long = 0L

    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var proximity: Sensor? = null
    private var detector: FaceDownDetector? = null
    private var proximityNear: Boolean = false

    private var wakeLock: PowerManager.WakeLock? = null
    private var ticker: Job? = null
    private var startedForeground = false
    private var finishing = false
    private var callActive = false
    private var manualPaused = false
    private var hapticsEnabled = true
    private var lastNotificationKey = ""
    private var everStartedAudio = false
    private var tokenRequestInFlight = false
    private var spotifyErrorPosted = false

    private val accelerometerListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val det = detector ?: return
            val transition = det.onSample(
                event.values[0],
                event.values[1],
                event.values[2],
                proximityNear
            )
            when (transition) {
                Transition.ENTERED_FACE_DOWN -> faceDownConfirmed()
                Transition.EXITED_FACE_DOWN -> phoneLifted()
                Transition.NONE -> Unit
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val proximityListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val s = proximity ?: return
            proximityNear = event.values.firstOrNull()?.let {
                it < s.maximumRange * 0.5f
            } ?: false
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    override fun onCreate() {
        super.onCreate()
        container = (application as HushApplication).container
        audio = SessionAudio(this, container.mediaDataSourceFactory)
        audioManager = getSystemService(AudioManager::class.java)
        scope.launch {
            hapticsEnabled = container.settingsStore.current().haptics
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_ARM -> arm(
                plannedSec = intent.getIntExtra(EXTRA_PLANNED_SEC, 25 * 60),
                soundId = intent.getLongExtra(EXTRA_SOUND_ID, -1L).takeIf { it > 0L },
                strict = intent.getBooleanExtra(EXTRA_STRICT, false),
                graceSec = intent.getIntExtra(EXTRA_GRACE_SEC, 10),
                spotifyUri = intent.getStringExtra(EXTRA_SPOTIFY_URI),
                spotifyName = intent.getStringExtra(EXTRA_SPOTIFY_NAME)
            )
            ACTION_TOKEN -> useToken()
            ACTION_PAUSE_TOGGLE -> togglePause()
            ACTION_ABORT -> abortSession()
            else -> Unit
        }
        return START_NOT_STICKY
    }

    private fun arm(
        plannedSec: Int,
        soundId: Long?,
        strict: Boolean,
        graceSec: Int,
        spotifyUri: String?,
        spotifyName: String?
    ) {
        val useSpotify = !spotifyUri.isNullOrBlank()
        val existing = engine
        if (existing != null && existing.state !in setOf(EngineState.Done, EngineState.Stop)) {
            return
        }
        val safePlannedSec = plannedSec.coerceAtLeast(60)
        config = SessionConfig(
            plannedSec = safePlannedSec,
            soundId = soundId.takeUnless { useSpotify },
            strict = strict,
            graceSec = graceSec.coerceIn(5, 20)
        )
        this.spotifyName = spotifyName
        spotifyPlaying = false
        spotifyErrorPosted = false
        spotifyPlayback = if (useSpotify) {
            SpotifyPlayback(container.spotifyRepository, spotifyUri!!)
        } else {
            null
        }
        startedAtEpoch = System.currentTimeMillis()
        finishing = false
        manualPaused = false
        callActive = false
        everStartedAudio = false
        proximityNear = false

        val initial = HushNotifications.ongoing(
            this,
            getString(R.string.app_name),
            getString(R.string.notif_foreground_arming),
            remainingMs = safePlannedSec * 1000L,
            chronometer = false,
            paused = false,
            showToken = false,
            alert = false
        )
        ServiceCompat.startForeground(
            this,
            FOREGROUND_ID,
            initial,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else 0
        )
        startedForeground = true

        val e = SessionEngine(
            config = config!!,
            clock = { SystemClock.elapsedRealtime() },
            penaltySeconds = { strike ->
                com.hush.focus.domain.PenaltyCalculator.penaltySeconds(strike, strict)
            }
        )
        engine = e
        e.start()
        SessionStore.set(SessionState.Arming(soundId.takeUnless { useSpotify }, safePlannedSec))

        registerSensors()
        acquireWakeLock(safePlannedSec)
        persistSnapshot()
        if (useSpotify) sound = null else loadSound(soundId)
        startTicker()

        if (soundId != null && !useSpotify) {
            scope.launch { runCatching { container.soundRepository.incrementPlayCount(soundId) } }
        }
    }

    private fun registerSensors() {
        sensorManager = getSystemService(SensorManager::class.java)
        val manager = sensorManager ?: return
        detector = FaceDownDetector(clock = { SystemClock.elapsedRealtime() })
        accelerometer = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        proximity = manager.getDefaultSensor(Sensor.TYPE_PROXIMITY)
        accelerometer?.let {
            manager.registerListener(accelerometerListener, it, SensorManager.SENSOR_DELAY_GAME)
        }
        proximity?.let {
            manager.registerListener(proximityListener, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    private fun unregisterSensors() {
        sensorManager?.let { manager ->
            runCatching { manager.unregisterListener(accelerometerListener) }
            runCatching { manager.unregisterListener(proximityListener) }
        }
        sensorManager = null
        detector = null
        accelerometer = null
        proximity = null
    }

    private fun acquireWakeLock(plannedSec: Int) {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Hush:FocusSession").apply {
            setReferenceCounted(false)
            acquire((plannedSec.coerceAtLeast(1) + 600) * 1000L)
        }
    }

    private fun releaseWakeLock() {
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        wakeLock = null
    }

    private fun loadSound(soundId: Long?) {
        if (soundId == null) return
        scope.launch {
            val loaded = runCatching { container.soundRepository.getSound(soundId) }.getOrNull()
            if (loaded != null) {
                sound = loaded
                audio.prepare(loaded.previewUrl, autoplay = false)
                if (engine?.state == EngineState.Run) {
                    audio.start()
                    everStartedAudio = true
                }
                updateOngoingNotification(force = true)
            }
        }
    }

    private fun startTicker() {
        ticker?.cancel()
        ticker = scope.launch {
            while (isActive) {
                val e = engine ?: break
                if (finishing) break
                updateCallState(e)
                val strikesBefore = e.strikes
                val stateBefore = e.state
                e.tick()
                if (e.state == EngineState.Done) {
                    completeSession()
                    break
                }
                if (e.state == EngineState.Stop) break
                if (e.strikes > strikesBefore) {
                    onStrike(e)
                }
                if (stateBefore == EngineState.Token && e.state == EngineState.WaitDown) {
                    HushNotifications.postResume(this@FocusSessionService)
                    Haptics.tick(this@FocusSessionService, hapticsEnabled)
                }
                val mapped = mapState(e)
                SessionStore.set(mapped)
                updateSpotify(e)
                updateOngoingNotification()
                delay(250)
            }
        }
    }

    private fun updateCallState(e: SessionEngine) {
        val mode = audioManager.mode
        val inCall = mode == AudioManager.MODE_RINGTONE ||
            mode == AudioManager.MODE_IN_CALL ||
            mode == AudioManager.MODE_IN_COMMUNICATION
        if (inCall == callActive) return
        callActive = inCall
        if (inCall) {
            audio.setPaused(true)
            e.pauseGraceForCall()
        } else {
            e.resumeGraceAfterCall()
            if (!manualPaused && e.state == EngineState.Run) {
                audio.setPaused(false)
            }
        }
        updateOngoingNotification(force = true)
    }

    private fun faceDownConfirmed() {
        val e = engine ?: return
        if (e.state !in setOf(
                EngineState.Arm,
                EngineState.GraceState,
                EngineState.WaitDown,
                EngineState.Token
            )
        ) {
            return
        }
        val wasArming = e.state == EngineState.Arm
        e.onFaceDown()
        if (wasArming) {
            if (!everStartedAudio) {
                audio.start()
                everStartedAudio = true
            }
        }
        HushNotifications.cancelLift(this@FocusSessionService)
        audio.stopDuck()
        Haptics.tick(this, hapticsEnabled)
        SessionStore.set(mapState(e))
        updateOngoingNotification(force = true)
    }

    private fun phoneLifted() {
        val e = engine ?: return
        if (e.state != EngineState.Run || callActive || manualPaused) return
        e.onLift(System.currentTimeMillis())
        Haptics.doubleClick(this, hapticsEnabled)
        HushNotifications.postLift(this, config?.graceSec ?: 10)
        audio.duckForStrike()
        SessionStore.set(mapState(e))
        updateOngoingNotification(force = true)
    }

    private fun onStrike(e: SessionEngine) {
        Haptics.heavy(this, hapticsEnabled)
        HushNotifications.postStrike(this, e.strikes, e.lastPenaltySec)
        audio.duckForStrike()
        updateOngoingNotification(force = true)
    }

    private fun useToken() {
        val e = engine ?: return
        if (e.state != EngineState.GraceState || tokenRequestInFlight) return
        tokenRequestInFlight = true
        scope.launch {
            try {
                if (e.state != EngineState.GraceState) return@launch
                val consumed = runCatching { container.playerRepository.consumeToken() }
                    .getOrDefault(false)
                if (!consumed) {
                    HushNotifications.postTokenEmpty(this@FocusSessionService)
                    return@launch
                }
                if (e.state != EngineState.GraceState) return@launch
                e.onToken()
                HushNotifications.cancelLift(this@FocusSessionService)
                audio.stopDuck()
                Haptics.tick(this@FocusSessionService, hapticsEnabled)
                SessionStore.set(mapState(e))
                updateOngoingNotification(force = true)
            } finally {
                tokenRequestInFlight = false
            }
        }
    }

    private fun togglePause() {
        val e = engine ?: return
        val newState = e.togglePause()
        when (newState) {
            EngineState.Pause -> {
                manualPaused = true
                audio.setPaused(true)
            }
            EngineState.Run -> {
                manualPaused = false
                audio.setPaused(false)
            }
            else -> return
        }
        SessionStore.set(mapState(e))
        updateOngoingNotification(force = true)
    }

    private fun mapState(e: SessionEngine): SessionState = when (e.state) {
        EngineState.Arm -> SessionState.Arming(config?.soundId, config?.plannedSec ?: 0)
        EngineState.Run -> SessionState.Running(e.remainingMs(), e.strikes, e.penaltySec)
        EngineState.GraceState -> SessionState.Grace(e.graceRemainingMs(), e.strikes)
        EngineState.WaitDown -> SessionState.WaitingFaceDown(e.strikes, e.lastPenaltySec)
        EngineState.Token -> SessionState.TokenPause(e.tokenRemainingMs())
        EngineState.Pause -> SessionState.Paused(e.remainingMs(), e.strikes)
        EngineState.Done -> SessionState.Completed(-1L)
        EngineState.Stop -> SessionState.Aborted("stopped")
    }

    private fun completeSession() {
        val e = engine ?: return
        if (finishing) return
        finishing = true
        ticker?.cancel()
        val endedAt = System.currentTimeMillis()
        val metrics = e.metrics(endedAt)
        val draft = SessionDraft(
            soundId = config?.soundId,
            startedAt = startedAtEpoch,
            endedAt = endedAt,
            plannedSec = metrics.plannedSec,
            // SessionMetrics reports milliseconds; sessions store seconds.
            faceDownSec = (metrics.faceDownSec / 1000L).toInt(),
            awaySec = (metrics.awaySec / 1000L).toInt(),
            strikes = metrics.strikes,
            graceReturns = metrics.graceReturns,
            tokensUsed = metrics.tokensUsed,
            penaltySec = metrics.penaltySec,
            strict = metrics.strict,
            pickups = e.pickups.map {
                com.hush.focus.data.repo.PickupDraft(
                    timestamp = it.wallClockMillis,
                    durationMs = it.durationMs,
                    wasStrike = it.wasStrike,
                    penaltySec = it.penaltySec
                )
            }
        )
        scope.launch {
            val result = runCatching { container.sessionRepository.finish(draft) }.getOrNull()
            runCatching { container.settingsStore.setActiveSessionSnapshot(null) }
            val sessionId = result?.sessionId ?: -1L
            SessionStore.set(SessionState.Completed(sessionId))
            if (result != null) {
                HushNotifications.postComplete(this@FocusSessionService, result.sessionId, result.score)
                for (id in result.achievements) {
                    HushNotifications.postAchievement(this@FocusSessionService, id)
                }
                if (result.leveledUp) {
                    HushNotifications.postLevelUp(this@FocusSessionService, result.newLevel)
                }
            }
            Haptics.complete(this@FocusSessionService, hapticsEnabled)
            cleanup(stopEngine = true)
        }
    }

    private fun abortSession() {
        val e = engine ?: run {
            stopSelf()
            return
        }
        if (finishing) return
        finishing = true
        ticker?.cancel()
        e.abort()
        val endedAt = System.currentTimeMillis()
        val metrics = e.metrics(endedAt)
        val draft = SessionDraft(
            soundId = config?.soundId,
            startedAt = startedAtEpoch,
            endedAt = endedAt,
            plannedSec = metrics.plannedSec,
            // SessionMetrics reports milliseconds; sessions store seconds.
            faceDownSec = (metrics.faceDownSec / 1000L).toInt(),
            awaySec = (metrics.awaySec / 1000L).toInt(),
            strikes = metrics.strikes,
            graceReturns = metrics.graceReturns,
            tokensUsed = metrics.tokensUsed,
            penaltySec = metrics.penaltySec,
            strict = metrics.strict,
            pickups = e.pickups.map {
                com.hush.focus.data.repo.PickupDraft(
                    timestamp = it.wallClockMillis,
                    durationMs = it.durationMs,
                    wasStrike = it.wasStrike,
                    penaltySec = it.penaltySec
                )
            }
        )
        scope.launch {
            runCatching { container.sessionRepository.abort(draft) }
            runCatching { container.settingsStore.setActiveSessionSnapshot(null) }
            SessionStore.set(SessionState.Aborted("ended"))
            HushNotifications.cancelLift(this@FocusSessionService)
            cleanup(stopEngine = true)
        }
    }

    private fun updateSpotify(e: SessionEngine) {
        val playback = spotifyPlayback ?: return
        val shouldPlay = e.state == EngineState.Run && !manualPaused && !callActive
        if (shouldPlay == spotifyPlaying) return
        spotifyPlaying = shouldPlay
        scope.launch {
            try {
                playback.setPlaying(shouldPlay)
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (_: Exception) {
                if (shouldPlay && !spotifyErrorPosted) {
                    spotifyErrorPosted = true
                    HushNotifications.postSpotifyProblem(this@FocusSessionService)
                }
            }
        }
    }

    private fun stopSpotify() {
        val playback = spotifyPlayback ?: return
        spotifyPlayback = null
        spotifyPlaying = false
        container.appScope.launch { runCatching { playback.stop() } }
    }

    private fun cleanup(stopEngine: Boolean) {
        ticker?.cancel()
        unregisterSensors()
        releaseWakeLock()
        stopSpotify()
        audio.fadeOutAndRelease()
        if (startedForeground) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            startedForeground = false
        }
        if (stopEngine) {
            engine = null
        }
        stopSelf()
    }

    private fun persistSnapshot() {
        val cfg = config ?: return
        val snapshot = SessionSnapshot(
            startedAt = startedAtEpoch,
            plannedSec = cfg.plannedSec,
            soundId = cfg.soundId,
            strict = cfg.strict,
            graceSec = cfg.graceSec
        )
        scope.launch {
            runCatching { container.settingsStore.setActiveSessionSnapshot(SessionSnapshotCodec.encode(snapshot)) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun updateOngoingNotification(force: Boolean = false) {
        val e = engine ?: return
        val state = mapState(e)
        val key = buildString {
            append(state::class.java.simpleName)
            append(':')
            append(e.strikes)
            append(':')
            append(e.penaltySec)
            append(':')
            when (state) {
                is SessionState.Running -> append(state.remainingMs / 5000)
                is SessionState.Grace -> append(state.graceRemainingMs / 1000)
                is SessionState.TokenPause -> append(state.remainingPauseMs / 1000)
                else -> Unit
            }
            append(':')
            append(callActive)
        }
        if (!force && key == lastNotificationKey) return
        lastNotificationKey = key

        val title = spotifyName ?: sound?.name ?: getString(R.string.app_name)
        val strikesText = resources.getQuantityString(R.plurals.timer_strikes, e.strikes, e.strikes)
        val alert = state is SessionState.Grace || state is SessionState.WaitingFaceDown
        val status = when (state) {
            is SessionState.Arming -> getString(R.string.notif_foreground_arming)
            is SessionState.Running -> getString(
                R.string.notif_foreground_text,
                formatClock(state.remainingMs),
                if (e.strikes == 0) getString(R.string.timer_strikes_none) else strikesText
            )
            is SessionState.Grace -> getString(
                R.string.notif_foreground_grace,
                ((state.graceRemainingMs + 999) / 1000).toInt()
            )
            is SessionState.WaitingFaceDown -> getString(
                R.string.notif_foreground_waiting,
                state.strikes
            )
            is SessionState.TokenPause -> getString(R.string.timer_token_title)
            is SessionState.Paused -> getString(R.string.notif_foreground_paused)
            else -> getString(R.string.app_name)
        }
        val notification = HushNotifications.ongoing(
            this,
            title,
            status,
            remainingMs = when (state) {
                is SessionState.Running -> state.remainingMs
                is SessionState.Paused -> state.remainingMs
                else -> 0L
            },
            chronometer = state is SessionState.Running && !callActive,
            paused = state is SessionState.Paused,
            showToken = true,
            alert = alert
        )
        runCatching {
            NotificationManagerCompat.from(this).notify(FOREGROUND_ID, notification)
        }
    }

    private fun formatClock(ms: Long): String {
        val total = (ms / 1000).coerceAtLeast(0)
        return String.format(Locale.US, "%d:%02d", total / 60, total % 60)
    }

    override fun onDestroy() {
        ticker?.cancel()
        unregisterSensors()
        releaseWakeLock()
        stopSpotify()
        audio.release()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
