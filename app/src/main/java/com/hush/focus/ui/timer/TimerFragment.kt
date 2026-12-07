package com.hush.focus.ui.timer

import android.Manifest
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityEvent
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.hush.focus.ui.design.HushSheets
import com.hush.focus.R
import com.hush.focus.databinding.FragmentTimerBinding
import com.hush.focus.session.FocusSessionService
import com.hush.focus.session.Haptics
import com.hush.focus.session.SessionState
import com.hush.focus.session.SessionStore
import com.hush.focus.session.isSessionActive
import com.hush.focus.ui.design.Dimensions
import com.hush.focus.ui.design.Formats
import com.hush.focus.ui.design.Springs
import com.hush.focus.ui.design.SquircleTextView
import com.hush.focus.ui.design.SpotifySheet
import com.hush.focus.ui.design.hide
import com.hush.focus.ui.design.show
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.ceil

class TimerFragment : Fragment() {

    private var _binding: FragmentTimerBinding? = null
    private val binding get() = _binding!!
    private val viewModel: TimerViewModel by viewModels()

    private var latestUi = TimerUiState()
    private var currentSession: SessionState = SessionState.Idle
    private var lastDigits = ""
    private var lastSecond = -1L
    private var lastStrikes = 0
    private var lastGraceSecond = -1
    private var lastPhaseKey = ""
    private var lastRemainingMs = 0L
    private var cumulativePenaltySec = 0
    private var handledCompletionId: Long? = null
    private var breathAnimator: AnimatorSet? = null
    private var pulseAnimator: AnimatorSet? = null
    private var lastRingProgress = -1f

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(requireContext(), R.string.timer_notifications_denied, Toast.LENGTH_SHORT).show()
        }
        startSession()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTimerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.stateLabel.accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        binding.timerDigits.fontFeatureSettings = "tnum"
        val digits = binding.timerDigits
        digits.post { fitTimerDigits(digits) }
        currentSession = SessionStore.state.value
        lastRemainingMs = latestUi.plannedSec * 1000L
        lastDigits = ""
        lastRingProgress = -1f
        lastPhaseKey = ""
        lastGraceSecond = -1
        lastSecond = -1L

        parentFragmentManager.setFragmentResultListener(
            SoundPickerSheet.REQUEST_KEY,
            viewLifecycleOwner
        ) { _, bundle ->
            val soundId = bundle.getLong(SoundPickerSheet.KEY_SOUND_ID, -1L)
            if (soundId > 0) viewModel.selectSoundId(soundId)
            viewModel.setStrict(bundle.getBoolean(SoundPickerSheet.KEY_STRICT, latestUi.strict))
        }

        binding.actionButton.setOnClickListener { onStartTapped() }
        binding.soundButton.setOnClickListener {
            if (!currentSession.isSessionActive()) {
                if (latestUi.spotifyActive) {
                    SpotifySheet.show(requireActivity(), latestUi.level)
                } else {
                    SoundPickerSheet.newInstance(
                        latestUi.selectedSound?.id,
                        latestUi.strict,
                        latestUi.level
                    ).show(childFragmentManager, "sound_picker")
                }
            }
        }
        binding.pauseButton.setOnClickListener {
            sendServiceAction(FocusSessionService.ACTION_PAUSE_TOGGLE)
        }
        binding.endButton.setOnClickListener { confirmEndSession() }
        binding.tokenButton.setOnClickListener {
            sendServiceAction(FocusSessionService.ACTION_TOKEN)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.state.collect { ui ->
                        latestUi = ui
                        renderAll()
                    }
                }
                launch {
                    SessionStore.state.collect { session ->
                        currentSession = session
                        renderAll()
                    }
                }
            }
        }
    }

    private fun renderAll() {
        if (_binding == null) return
        val ui = latestUi
        binding.topStreak.text = if (ui.streak > 0) {
            resources.getQuantityString(R.plurals.timer_streak_days, ui.streak, ui.streak)
        } else {
            getString(R.string.timer_no_streak)
        }
        binding.topLevel.text = getString(R.string.timer_level_short, ui.level)
        binding.strictBadgeTop.isVisible = ui.strict
        binding.spotifyPill.isVisible = ui.spotifyActive
        if (ui.spotifyActive) {
            binding.soundName.text = getString(R.string.spotify_label)
            binding.soundSub.text = ui.spotifyPlaylistName
                ?.let { getString(R.string.timer_spotify_playlist, it) }
                ?: getString(R.string.timer_spotify_sub)
        } else {
            binding.soundName.text =
                ui.selectedSound?.name ?: getString(R.string.timer_sound_none)
            binding.soundSub.text = ui.selectedSound?.let {
                getString(
                    R.string.sounds_tag_separator,
                    it.category,
                    getString(R.string.sounds_minutes, (it.durationSec / 60).coerceAtLeast(1))
                )
            } ?: getString(R.string.timer_sound_none_sub)
        }

        when (val session = currentSession) {
            SessionState.Idle -> renderIdle(ui)
            is SessionState.Arming -> renderArming(ui, session)
            is SessionState.Running -> renderRunning(ui, session)
            is SessionState.Grace -> renderGrace(ui, session)
            is SessionState.WaitingFaceDown -> renderWaiting(ui, session)
            is SessionState.TokenPause -> renderToken(ui, session)
            is SessionState.Paused -> renderPaused(ui, session)
            is SessionState.Completed -> handleCompleted(session)
            is SessionState.Aborted -> handleAborted()
        }
    }

    private fun bindIdleControls(ui: TimerUiState) {
        binding.presetScroll.show()
        binding.presetScroll.alpha = 1f
        binding.soundButton.show()
        binding.soundButton.isClickable = true
        binding.actionButton.show()
        binding.actionButton.text = getString(
            if (ui.spotifyActive) R.string.timer_start_spotify else R.string.timer_start
        )
        binding.actionButton.isEnabled = true
        binding.modeCaption.show()
        binding.modeCaption.text = when {
            ui.spotifyActive && ui.strict ->
                getString(R.string.timer_mode_spotify_strict, ui.graceSec)
            ui.spotifyActive -> getString(R.string.timer_mode_spotify, ui.graceSec)
            ui.strict -> getString(R.string.timer_mode_strict, ui.graceSec)
            else -> getString(R.string.timer_mode_gentle, ui.graceSec)
        }
        binding.tokenButton.hide()
        binding.sessionActions.hide()
        binding.pauseButton.hide()
        binding.endButton.hide()
        renderPresets(ui)
    }

    private fun renderIdle(ui: TimerUiState) {
        stopBreathing()
        stopPulse()
        binding.timerRing.setAlertMode(false)
        binding.timerRing.snapTo(0f)
        lastRingProgress = 0f
        setDigits(Formats.clock(ui.plannedSec.toLong()))
        binding.timerCaption.text = getString(R.string.timer_minutes_caption)
        binding.stateLabel.text = getString(R.string.timer_idle_title)
        binding.stateSub.text = getString(R.string.timer_idle_sub)
        bindIdleControls(ui)
        updateRingA11y(ui.plannedSec * 1000L, 0, alert = false)
        lastRemainingMs = ui.plannedSec * 1000L
        cumulativePenaltySec = 0
        lastStrikes = 0
        lastSecond = -1L
        lastPhaseKey = "idle"
    }

    private fun renderArming(ui: TimerUiState, state: SessionState.Arming) {
        stopBreathing()
        binding.timerRing.setAlertMode(false)
        binding.timerRing.snapTo(0f)
        lastRingProgress = 0f
        setDigits(Formats.clock(state.plannedSec.toLong()))
        binding.timerCaption.text = getString(R.string.timer_minutes_caption)
        binding.stateLabel.text = getString(R.string.timer_arming_title)
        binding.stateSub.text = getString(R.string.timer_arming_sub)
        hideIdleControls()
        binding.sessionActions.show()
        binding.pauseButton.hide()
        binding.endButton.show()
        binding.tokenButton.hide()
        lastRemainingMs = state.plannedSec * 1000L
        startPulse()
        if (lastPhaseKey != "arming") {
            lastPhaseKey = "arming"
            binding.stateLabel.announceForAccessibility(getString(R.string.timer_arming_title))
        }
    }

    private fun renderRunning(ui: TimerUiState, state: SessionState.Running) {
        stopPulse()
        startBreathing()
        binding.timerRing.setAlertMode(false)
        lastRemainingMs = state.remainingMs
        cumulativePenaltySec = state.penaltySec
        lastStrikes = state.strikes
        val total = (ui.plannedSec + state.penaltySec).coerceAtLeast(1) * 1000L
        val progress = (state.remainingMs.toFloat() / total).coerceIn(0f, 1f)
        setRingProgress(progress)
        setDigits(Formats.clockMs(state.remainingMs))
        binding.timerCaption.text = getString(R.string.timer_left_caption)
        binding.stateLabel.text = getString(R.string.timer_running_title)
        binding.stateSub.text = if (ui.spotifyActive) {
            getString(
                R.string.timer_running_spotify,
                ui.spotifyPlaylistName ?: getString(R.string.spotify_label)
            )
        } else {
            getString(
                R.string.timer_running_sub,
                ui.selectedSound?.name ?: getString(R.string.timer_sound_none)
            )
        }
        hideIdleControls()
        binding.sessionActions.show()
        binding.pauseButton.show()
        binding.pauseButton.text = getString(R.string.action_pause)
        binding.endButton.show()
        binding.tokenButton.hide()
        updateRingA11y(
            state.remainingMs,
            state.strikes,
            alert = false
        )
        if (lastPhaseKey != "running") {
            lastPhaseKey = "running"
            binding.stateLabel.announceForAccessibility(getString(R.string.timer_running_title))
        }
    }

    private fun renderGrace(ui: TimerUiState, state: SessionState.Grace) {
        stopBreathing()
        stopPulse()
        binding.timerRing.setAlertMode(true)
        val sec = ceil(state.graceRemainingMs / 1000.0).toInt().coerceAtLeast(0)
        val totalGrace = (ui.graceSec.coerceAtLeast(1) * 1000L)
        setRingProgress((state.graceRemainingMs.toFloat() / totalGrace).coerceIn(0f, 1f))
        setDigits(sec.toString())
        binding.timerCaption.text = getString(R.string.timer_seconds_caption)
        binding.stateLabel.text = getString(R.string.timer_grace_title)
        binding.stateSub.text = getString(R.string.timer_grace_sub, sec)
        hideIdleControls()
        binding.sessionActions.show()
        binding.pauseButton.hide()
        binding.endButton.show()
        binding.tokenButton.show()
        binding.tokenButton.text = if (ui.tokens > 0) {
            getString(R.string.timer_token_left, ui.tokens)
        } else {
            getString(R.string.timer_token_none)
        }
        binding.tokenButton.isEnabled = ui.tokens > 0
        binding.timerRing.contentDescription = getString(R.string.a11y_grace, sec)
        if (lastPhaseKey != "grace") {
            lastPhaseKey = "grace"
            lastGraceSecond = -1
            binding.stateLabel.announceForAccessibility(getString(R.string.a11y_grace, sec))
        }
        if (sec in 1..3 && sec != lastGraceSecond) {
            lastGraceSecond = sec
            Haptics.tick(requireContext(), ui.haptics)
        }
    }

    private fun renderWaiting(ui: TimerUiState, state: SessionState.WaitingFaceDown) {
        stopBreathing()
        stopPulse()
        binding.timerRing.setAlertMode(true)
        if (state.strikes > lastStrikes) {
            lastRemainingMs += state.addedSec * 1000L
            cumulativePenaltySec += state.addedSec
            lastStrikes = state.strikes
        }
        val total = (ui.plannedSec + cumulativePenaltySec).coerceAtLeast(1) * 1000L
        setRingProgress((lastRemainingMs.toFloat() / total).coerceIn(0f, 1f))
        setDigits(Formats.clockMs(lastRemainingMs))
        binding.timerCaption.text = getString(R.string.timer_left_caption)
        binding.stateLabel.text = getString(R.string.timer_waiting_title, state.strikes, state.addedSec)
        binding.stateSub.text = getString(R.string.timer_waiting_sub)
        hideIdleControls()
        binding.sessionActions.show()
        binding.pauseButton.hide()
        binding.endButton.show()
        binding.tokenButton.hide()
        binding.timerRing.contentDescription = getString(
            R.string.timer_waiting_title,
            state.strikes,
            state.addedSec
        )
        if (lastPhaseKey != "waiting") {
            lastPhaseKey = "waiting"
            binding.stateLabel.announceForAccessibility(
                getString(R.string.timer_waiting_title, state.strikes, state.addedSec) + " " +
                    getString(R.string.timer_waiting_sub)
            )
        }
    }

    private fun renderToken(ui: TimerUiState, state: SessionState.TokenPause) {
        stopBreathing()
        stopPulse()
        binding.timerRing.setAlertMode(false)
        val total = (ui.plannedSec + cumulativePenaltySec).coerceAtLeast(1) * 1000L
        setRingProgress((lastRemainingMs.toFloat() / total).coerceIn(0f, 1f))
        setDigits(Formats.clockMs(lastRemainingMs))
        binding.timerCaption.text = getString(R.string.timer_left_caption)
        binding.stateLabel.text = getString(R.string.timer_token_title)
        binding.stateSub.text = getString(
            R.string.timer_token_pause_sub,
            resources.getQuantityString(R.plurals.timer_tokens_left, ui.tokens, ui.tokens)
        )
        hideIdleControls()
        binding.sessionActions.show()
        binding.pauseButton.hide()
        binding.endButton.show()
        binding.tokenButton.hide()
        binding.timerRing.contentDescription = getString(R.string.timer_token_title)
        if (lastPhaseKey != "token") {
            lastPhaseKey = "token"
            binding.stateLabel.announceForAccessibility(getString(R.string.timer_token_title))
        }
    }

    private fun renderPaused(ui: TimerUiState, state: SessionState.Paused) {
        stopBreathing()
        stopPulse()
        binding.timerRing.setAlertMode(false)
        lastRemainingMs = state.remainingMs
        val total = (ui.plannedSec + cumulativePenaltySec).coerceAtLeast(1) * 1000L
        setRingProgress((state.remainingMs.toFloat() / total).coerceIn(0f, 1f))
        setDigits(Formats.clockMs(state.remainingMs))
        binding.timerCaption.text = getString(R.string.timer_left_caption)
        binding.stateLabel.text = getString(R.string.timer_paused_title)
        binding.stateSub.text = getString(R.string.timer_paused_sub)
        hideIdleControls()
        binding.sessionActions.show()
        binding.pauseButton.show()
        binding.pauseButton.text = getString(R.string.action_resume)
        binding.endButton.show()
        binding.tokenButton.hide()
        if (lastPhaseKey != "paused") {
            lastPhaseKey = "paused"
            binding.stateLabel.announceForAccessibility(getString(R.string.timer_paused_title))
        }
    }

    private fun handleCompleted(state: SessionState.Completed) {
        if (handledCompletionId == state.sessionId) return
        handledCompletionId = state.sessionId
        stopBreathing()
        stopPulse()
        if (state.sessionId <= 0L) {
            SessionStore.set(SessionState.Idle)
            Toast.makeText(requireContext(), R.string.timer_summary_failed, Toast.LENGTH_SHORT).show()
            return
        }
        findNavController().navigate(
            R.id.action_timer_to_summary,
            Bundle().apply { putLong("sessionId", state.sessionId) }
        )
        SessionStore.set(SessionState.Idle)
    }

    private fun handleAborted() {
        SessionStore.set(SessionState.Idle)
        Toast.makeText(requireContext(), R.string.timer_session_aborted, Toast.LENGTH_SHORT).show()
    }

    private fun hideIdleControls() {
        binding.presetScroll.hide()
        binding.soundButton.hide()
        binding.actionButton.hide()
        binding.modeCaption.hide()
    }

    private fun renderPresets(ui: TimerUiState) {
        val row = binding.presetChips
        row.removeAllViews()
        val fixedMinutes = listOf(15, 25, 45, 60)
        fixedMinutes.forEach { minutes ->
            val seconds = minutes * 60
            row.addView(makeChip(
                label = getString(R.string.timer_minutes_chip, minutes),
                selected = ui.plannedSec == seconds,
                contentDescription = getString(R.string.timer_minutes_value, minutes)
            ) { viewModel.setDuration(seconds) })
        }
        val shownMinutes = fixedMinutes.toMutableSet()
        ui.presets.forEach { preset ->
            if (preset.minutes in shownMinutes) return@forEach
            shownMinutes.add(preset.minutes)
            row.addView(makeChip(
                label = getString(R.string.timer_minutes_chip, preset.minutes),
                selected = ui.plannedSec == preset.minutes * 60,
                contentDescription = getString(
                    R.string.timer_preset_custom_name,
                    preset.minutes
                ) + " " + preset.name
            ) { viewModel.selectPreset(preset) })
        }
        row.addView(makeChip(
            label = "+",
            selected = false,
            contentDescription = getString(R.string.timer_custom_title)
        ) { showCustomDurationDialog() })
    }

    private fun makeChip(
        label: String,
        selected: Boolean,
        contentDescription: String,
        onClick: () -> Unit
    ): View {
        val context = requireContext()
        val chip = SquircleTextView(context).apply {
            text = label
            gravity = Gravity.CENTER
            setTextAppearance(R.style.TextAppearance_Hush_Subhead)
            setTextColor(
                ContextCompat.getColor(context, if (selected) R.color.textPrimary else R.color.textSecondary)
            )
            cornerRadiusDp = 18f
            strokeWidthDp = 0f
            fillColor = ContextCompat.getColor(context, if (selected) R.color.surface3 else R.color.transparent)
            strokeColor = ContextCompat.getColor(context, R.color.transparent)
            setPadding(
                Dimensions.dp(context, 14f).toInt(),
                Dimensions.dp(context, 8f).toInt(),
                Dimensions.dp(context, 14f).toInt(),
                Dimensions.dp(context, 8f).toInt()
            )
            minHeight = Dimensions.dp(context, 36f).toInt()
            isClickable = true
            isFocusable = true
            this.contentDescription = contentDescription
            setOnClickListener { onClick() }
        }
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            marginEnd = Dimensions.dp(context, 6f).toInt()
        }
        chip.layoutParams = params
        return chip
    }

    private fun showCustomDurationDialog() {
        val context = requireContext()
        HushSheets.showInput(
            context = context,
            title = getString(R.string.timer_custom_title),
            hint = getString(R.string.timer_custom_hint),
            initial = "25",
            numeric = true,
            confirmLabel = getString(R.string.action_add)
        ) { value ->
            val minutes = value.toIntOrNull()
            if (minutes == null || minutes !in 1..180) {
                Toast.makeText(context, R.string.timer_custom_invalid, Toast.LENGTH_SHORT).show()
            } else {
                viewModel.createCustomPreset(minutes) { created ->
                    Toast.makeText(
                        context,
                        getString(R.string.timer_custom_created, created),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun onStartTapped() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            HushSheets.confirm(
                context = requireContext(),
                title = getString(R.string.timer_notifications_title),
                message = getString(R.string.timer_notifications_message),
                confirmLabel = getString(R.string.timer_notifications_allow),
                cancelLabel = getString(R.string.action_not_now),
                onConfirm = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                onCancel = { startSession() }
            )
        } else {
            startSession()
        }
    }

    private fun startSession() {
        val ui = latestUi
        val intent = Intent(requireContext(), FocusSessionService::class.java).apply {
            action = FocusSessionService.ACTION_ARM
            putExtra(FocusSessionService.EXTRA_PLANNED_SEC, ui.plannedSec)
            val spotifyUri = ui.spotifyUri
            val useSpotify = ui.spotifyActive && spotifyUri != null
            putExtra(
                FocusSessionService.EXTRA_SOUND_ID,
                if (useSpotify) -1L else ui.selectedSound?.id ?: -1L
            )
            putExtra(FocusSessionService.EXTRA_STRICT, ui.strict)
            putExtra(FocusSessionService.EXTRA_GRACE_SEC, ui.graceSec)
            if (useSpotify) {
                putExtra(FocusSessionService.EXTRA_SPOTIFY_URI, spotifyUri)
                putExtra(FocusSessionService.EXTRA_SPOTIFY_NAME, ui.spotifyPlaylistName)
            }
        }
        ContextCompat.startForegroundService(requireContext(), intent)
    }

    private fun sendServiceAction(action: String) {
        val intent = Intent(requireContext(), FocusSessionService::class.java).setAction(action)
        runCatching { requireContext().startService(intent) }
    }

    private fun confirmEndSession() {
        HushSheets.confirm(
            context = requireContext(),
            title = getString(R.string.timer_end_title),
            message = getString(R.string.timer_end_message),
            confirmLabel = getString(R.string.timer_end_confirm),
            destructive = true,
            onConfirm = { sendServiceAction(FocusSessionService.ACTION_ABORT) }
        )
    }

    private fun setDigits(text: String) {
        if (text == lastDigits) return
        lastDigits = text
        binding.timerDigits.text = text
    }

    /**
     * AutoSizeTextType re-evaluates for every value and gives 25:00 a different
     * size than 15:00. Fit once against the widest string instead, so every
     * preset keeps exactly the same digits size.
     */
    private fun fitTimerDigits(view: TextView) {
        if (view.width <= 0) return
        androidx.core.widget.TextViewCompat.setAutoSizeTextTypeWithDefaults(
            view,
            androidx.core.widget.TextViewCompat.AUTO_SIZE_TEXT_TYPE_NONE
        )
        view.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 86f)
        val available = view.width - view.paddingLeft - view.paddingRight
        if (available <= 0) return
        val paint = android.text.TextPaint(view.paint)
        paint.typeface = view.typeface
        paint.textSize = view.textSize
        paint.fontFeatureSettings = "tnum"
        val widest = paint.measureText("88:88")
        if (widest > available) {
            val fitted = view.textSize * available / widest
            view.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, fitted)
        }
    }

    private fun setRingProgress(progress: Float) {
        val safe = progress.coerceIn(0f, 1f)
        if (kotlin.math.abs(safe - lastRingProgress) < 0.0008f) return
        lastRingProgress = safe
        binding.timerRing.setProgressAnimated(safe, Springs.DAMPING_RING)
    }

    private fun updateRingA11y(remainingMs: Long, strikes: Int, alert: Boolean) {
        val minutes = ceil(remainingMs / 60000.0).toInt().coerceAtLeast(0)
        binding.timerRing.contentDescription = if (strikes == 0) {
            getString(R.string.a11y_timer_ring_clean, minutes)
        } else {
            getString(R.string.a11y_timer_ring, minutes, strikes)
        }
    }

    private fun startBreathing() {
        if (breathAnimator != null) return
        if (!Springs.animationsEnabled(binding.timerRing)) return
        val scaleX = ObjectAnimator.ofFloat(binding.timerRing, View.SCALE_X, 1f, 1.02f)
        val scaleY = ObjectAnimator.ofFloat(binding.timerRing, View.SCALE_Y, 1f, 1.02f)
        val glow = ObjectAnimator.ofFloat(binding.ringGlow, View.ALPHA, 0.82f, 1f)
        val set = AnimatorSet().apply { playTogether(scaleX, scaleY, glow) }
        set.childAnimations.forEach {
            (it as ObjectAnimator).apply {
                duration = 6000
                repeatMode = ObjectAnimator.REVERSE
                repeatCount = ObjectAnimator.INFINITE
                interpolator = AccelerateDecelerateInterpolator()
            }
        }
        breathAnimator = set
        set.start()
    }

    private fun stopBreathing() {
        breathAnimator?.cancel()
        breathAnimator = null
        binding.timerRing.scaleX = 1f
        binding.timerRing.scaleY = 1f
        binding.ringGlow.alpha = 1f
    }

    private fun startPulse() {
        if (pulseAnimator != null) return
        if (!Springs.animationsEnabled(binding.timerRing)) return
        val alpha = ObjectAnimator.ofFloat(binding.ringGlow, View.ALPHA, 0.4f, 1f)
        val scaleX = ObjectAnimator.ofFloat(binding.timerRing, View.SCALE_X, 0.995f, 1.01f)
        val scaleY = ObjectAnimator.ofFloat(binding.timerRing, View.SCALE_Y, 0.995f, 1.01f)
        val set = AnimatorSet().apply { playTogether(alpha, scaleX, scaleY) }
        set.childAnimations.forEach {
            (it as ObjectAnimator).apply {
                duration = 1400
                repeatMode = ObjectAnimator.REVERSE
                repeatCount = ObjectAnimator.INFINITE
                interpolator = AccelerateDecelerateInterpolator()
            }
        }
        pulseAnimator = set
        set.start()
    }

    private fun stopPulse() {
        pulseAnimator?.cancel()
        pulseAnimator = null
        binding.ringGlow.alpha = 1f
        binding.timerRing.scaleX = 1f
        binding.timerRing.scaleY = 1f
    }

    override fun onDestroyView() {
        stopBreathing()
        stopPulse()
        _binding = null
        super.onDestroyView()
    }
}
