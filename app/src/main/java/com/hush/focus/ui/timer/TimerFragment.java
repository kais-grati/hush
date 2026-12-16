package com.hush.focus.ui.timer;

import android.Manifest;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.text.TextPaint;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityEvent;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.hush.focus.R;
import com.hush.focus.app.AppContainer;
import com.hush.focus.data.local.Preset;
import com.hush.focus.databinding.FragmentTimerBinding;
import com.hush.focus.session.FocusSessionService;
import com.hush.focus.session.Haptics;
import com.hush.focus.session.SessionState;
import com.hush.focus.session.SessionStore;
import com.hush.focus.ui.design.Dimensions;
import com.hush.focus.ui.design.Formats;
import com.hush.focus.ui.design.HushSheets;
import com.hush.focus.ui.design.Springs;
import com.hush.focus.ui.design.SpotifySheet;
import com.hush.focus.ui.design.SquircleTextView;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.disposables.Disposable;

/**
 * Fragment that presents the timer screen.
 */
public class TimerFragment extends Fragment {

    private FragmentTimerBinding binding;
    private TimerViewModel viewModel;

    private TimerUiState latestUi = new TimerUiState();
    private SessionState currentSession = new SessionState.Idle();
    private String lastDigits = "";
    private long lastSecond = -1L;
    private int lastStrikes = 0;
    private int lastGraceSecond = -1;
    private String lastPhaseKey = "";
    private long lastRemainingMs = 0L;
    private int cumulativePenaltySec = 0;
    private Long handledCompletionId = null;
    private AnimatorSet breathAnimator;
    private AnimatorSet pulseAnimator;
    private float lastRingProgress = -1f;
    private Disposable sessionSubscription;

    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) {
                    Toast.makeText(
                            requireContext(),
                            R.string.timer_notifications_denied,
                            Toast.LENGTH_SHORT
                    ).show();
                }
                startSession();
            });



    /**
     * Creates and returns the fragment view.
     *
     * @param inflater layout inflater
     * @param container parent container
     * @param savedInstanceState the saved instance state
     * @return the resulting value
     */
    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentTimerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }



    /**
     * Binds views and observers after the view is created.
     *
     * @param view target view
     * @param savedInstanceState the saved instance state
     */
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(TimerViewModel.class);
        binding.stateLabel.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        binding.timerDigits.setFontFeatureSettings("tnum");
        final TextView digits = binding.timerDigits;
        digits.post(() -> fitTimerDigits(digits));
        currentSession = SessionStore.get().getStateValue();
        lastRemainingMs = latestUi.getPlannedSec() * 1000L;
        lastDigits = "";
        lastRingProgress = -1f;
        lastPhaseKey = "";
        lastGraceSecond = -1;
        lastSecond = -1L;

        getChildFragmentManager().setFragmentResultListener(
                SoundPickerSheet.REQUEST_KEY,
                getViewLifecycleOwner(),
                (requestKey, bundle) -> {
                    long soundId = bundle.getLong(SoundPickerSheet.KEY_SOUND_ID, -1L);
                    if (soundId > 0L) {
                        viewModel.selectSoundId(soundId);
                    }
                    viewModel.setStrict(bundle.getBoolean(
                            SoundPickerSheet.KEY_STRICT,
                            latestUi.isStrict()
                    ));
                }
        );

        binding.actionButton.setOnClickListener(v -> onStartTapped());
        binding.soundButton.setOnClickListener(v -> {
            if (!SessionStore.isSessionActive(currentSession)) {
                if (latestUi.isSpotifyActive()) {
                    SpotifySheet.show(requireActivity(), latestUi.getLevel());
                } else {
                    SoundPickerSheet.newInstance(
                            latestUi.getSelectedSound() != null
                                    ? latestUi.getSelectedSound().id
                                    : null,
                            latestUi.isStrict(),
                            latestUi.getLevel()
                    ).show(getChildFragmentManager(), "sound_picker");
                }
            }
        });
        binding.pauseButton.setOnClickListener(v ->
                sendServiceAction(FocusSessionService.ACTION_PAUSE_TOGGLE));
        binding.endButton.setOnClickListener(v -> confirmEndSession());
        binding.tokenButton.setOnClickListener(v ->
                sendServiceAction(FocusSessionService.ACTION_TOKEN));

        viewModel.getState().observe(getViewLifecycleOwner(), ui -> {
            latestUi = ui;
            renderAll();
        });
        sessionSubscription = SessionStore.get().getState()
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(session -> {
                    currentSession = session;
                    renderAll();
                });
    }



    /**
     * Renders all.
     */
    private void renderAll() {
        if (binding == null) {
            return;
        }
        TimerUiState ui = latestUi;
        binding.topStreak.setText(ui.getStreak() > 0
                ? getResources().getQuantityString(
                R.plurals.timer_streak_days,
                ui.getStreak(),
                ui.getStreak()
        )
                : getString(R.string.timer_no_streak));
        binding.topLevel.setText(getString(R.string.timer_level_short, ui.getLevel()));
        binding.strictBadgeTop.setVisibility(ui.isStrict() ? View.VISIBLE : View.GONE);
        binding.spotifyPill.setVisibility(ui.isSpotifyActive() ? View.VISIBLE : View.GONE);
        if (ui.isSpotifyActive()) {
            binding.soundName.setText(getString(R.string.spotify_label));
            binding.soundSub.setText(ui.getSpotifyPlaylistName() != null
                    ? getString(R.string.timer_spotify_playlist, ui.getSpotifyPlaylistName())
                    : getString(R.string.timer_spotify_sub));
        } else {
            binding.soundName.setText(ui.getSelectedSound() != null
                    ? ui.getSelectedSound().name
                    : getString(R.string.timer_sound_none));
            if (ui.getSelectedSound() != null) {
                binding.soundSub.setText(getString(
                        R.string.sounds_tag_separator,
                        ui.getSelectedSound().category,
                        getString(
                                R.string.sounds_minutes,
                                Math.max(ui.getSelectedSound().durationSec / 60, 1)
                        )
                ));
            } else {
                binding.soundSub.setText(getString(R.string.timer_sound_none_sub));
            }
        }

        SessionState session = currentSession;
        if (session instanceof SessionState.Idle) {
            renderIdle(ui);
        } else if (session instanceof SessionState.Arming) {
            renderArming(ui, (SessionState.Arming) session);
        } else if (session instanceof SessionState.Running) {
            renderRunning(ui, (SessionState.Running) session);
        } else if (session instanceof SessionState.Grace) {
            renderGrace(ui, (SessionState.Grace) session);
        } else if (session instanceof SessionState.WaitingFaceDown) {
            renderWaiting(ui, (SessionState.WaitingFaceDown) session);
        } else if (session instanceof SessionState.TokenPause) {
            renderToken(ui, (SessionState.TokenPause) session);
        } else if (session instanceof SessionState.Paused) {
            renderPaused(ui, (SessionState.Paused) session);
        } else if (session instanceof SessionState.Completed) {
            handleCompleted((SessionState.Completed) session);
        } else if (session instanceof SessionState.Aborted) {
            handleAborted();
        }
    }



    /**
     * Binds idle controls.
     *
     * @param ui the ui
     */
    private void bindIdleControls(TimerUiState ui) {
        binding.presetScroll.setVisibility(View.VISIBLE);
        binding.presetScroll.setAlpha(1f);
        binding.soundButton.setVisibility(View.VISIBLE);
        binding.soundButton.setClickable(true);
        binding.actionButton.setVisibility(View.VISIBLE);
        binding.actionButton.setText(ui.isSpotifyActive()
                ? R.string.timer_start_spotify
                : R.string.timer_start);
        binding.actionButton.setEnabled(true);
        binding.modeCaption.setVisibility(View.VISIBLE);
        if (ui.isSpotifyActive() && ui.isStrict()) {
            binding.modeCaption.setText(getString(
                    R.string.timer_mode_spotify_strict,
                    ui.getGraceSec()
            ));
        } else if (ui.isSpotifyActive()) {
            binding.modeCaption.setText(getString(R.string.timer_mode_spotify, ui.getGraceSec()));
        } else if (ui.isStrict()) {
            binding.modeCaption.setText(getString(R.string.timer_mode_strict, ui.getGraceSec()));
        } else {
            binding.modeCaption.setText(getString(R.string.timer_mode_gentle, ui.getGraceSec()));
        }
        binding.tokenButton.setVisibility(View.GONE);
        binding.sessionActions.setVisibility(View.GONE);
        binding.pauseButton.setVisibility(View.GONE);
        binding.endButton.setVisibility(View.GONE);
        renderPresets(ui);
    }



    /**
     * Renders idle.
     *
     * @param ui the ui
     */
    private void renderIdle(TimerUiState ui) {
        stopBreathing();
        stopPulse();
        binding.timerRing.setAlertMode(false);
        binding.timerRing.snapTo(0f);
        lastRingProgress = 0f;
        setDigits(Formats.clock(ui.getPlannedSec()));
        binding.timerCaption.setText(R.string.timer_minutes_caption);
        binding.stateLabel.setText(R.string.timer_idle_title);
        binding.stateSub.setText(R.string.timer_idle_sub);
        bindIdleControls(ui);
        updateRingA11y(ui.getPlannedSec() * 1000L, 0, false);
        lastRemainingMs = ui.getPlannedSec() * 1000L;
        cumulativePenaltySec = 0;
        lastStrikes = 0;
        lastSecond = -1L;
        lastPhaseKey = "idle";
    }



    /**
     * Renders arming.
     *
     * @param ui the ui
     * @param state state to render
     */
    private void renderArming(TimerUiState ui, SessionState.Arming state) {
        stopBreathing();
        binding.timerRing.setAlertMode(false);
        binding.timerRing.snapTo(0f);
        lastRingProgress = 0f;
        setDigits(Formats.clock(state.plannedSec()));
        binding.timerCaption.setText(R.string.timer_minutes_caption);
        binding.stateLabel.setText(R.string.timer_arming_title);
        binding.stateSub.setText(R.string.timer_arming_sub);
        hideIdleControls();
        binding.sessionActions.setVisibility(View.VISIBLE);
        binding.pauseButton.setVisibility(View.GONE);
        binding.endButton.setVisibility(View.VISIBLE);
        binding.tokenButton.setVisibility(View.GONE);
        lastRemainingMs = state.plannedSec() * 1000L;
        startPulse();
        if (!"arming".equals(lastPhaseKey)) {
            lastPhaseKey = "arming";
            binding.stateLabel.announceForAccessibility(getString(R.string.timer_arming_title));
        }
    }



    /**
     * Renders running.
     *
     * @param ui the ui
     * @param state state to render
     */
    private void renderRunning(TimerUiState ui, SessionState.Running state) {
        stopPulse();
        startBreathing();
        binding.timerRing.setAlertMode(false);
        lastRemainingMs = state.remainingMs();
        cumulativePenaltySec = state.penaltySec();
        lastStrikes = state.strikes();
        long total = Math.max(ui.getPlannedSec() + state.penaltySec(), 1) * 1000L;
        float progress = (float) state.remainingMs() / (float) total;
        setRingProgress(progress);
        setDigits(Formats.clockMs(state.remainingMs()));
        binding.timerCaption.setText(R.string.timer_left_caption);
        binding.stateLabel.setText(R.string.timer_running_title);
        if (ui.isSpotifyActive()) {
            binding.stateSub.setText(getString(
                    R.string.timer_running_spotify,
                    ui.getSpotifyPlaylistName() != null
                            ? ui.getSpotifyPlaylistName()
                            : getString(R.string.spotify_label)
            ));
        } else {
            binding.stateSub.setText(getString(
                    R.string.timer_running_sub,
                    ui.getSelectedSound() != null
                            ? ui.getSelectedSound().name
                            : getString(R.string.timer_sound_none)
            ));
        }
        hideIdleControls();
        binding.sessionActions.setVisibility(View.VISIBLE);
        binding.pauseButton.setVisibility(View.VISIBLE);
        binding.pauseButton.setText(R.string.action_pause);
        binding.endButton.setVisibility(View.VISIBLE);
        binding.tokenButton.setVisibility(View.GONE);
        updateRingA11y(state.remainingMs(), state.strikes(), false);
        if (!"running".equals(lastPhaseKey)) {
            lastPhaseKey = "running";
            binding.stateLabel.announceForAccessibility(getString(R.string.timer_running_title));
        }
    }



    /**
     * Renders grace.
     *
     * @param ui the ui
     * @param state state to render
     */
    private void renderGrace(TimerUiState ui, SessionState.Grace state) {
        stopBreathing();
        stopPulse();
        binding.timerRing.setAlertMode(true);
        int sec = Math.max((int) Math.ceil(state.graceRemainingMs() / 1000.0), 0);
        long totalGrace = Math.max(ui.getGraceSec(), 1) * 1000L;
        setRingProgress((float) state.graceRemainingMs() / (float) totalGrace);
        setDigits(String.valueOf(sec));
        binding.timerCaption.setText(R.string.timer_seconds_caption);
        binding.stateLabel.setText(R.string.timer_grace_title);
        binding.stateSub.setText(getString(R.string.timer_grace_sub, sec));
        hideIdleControls();
        binding.sessionActions.setVisibility(View.VISIBLE);
        binding.pauseButton.setVisibility(View.GONE);
        binding.endButton.setVisibility(View.VISIBLE);
        binding.tokenButton.setVisibility(View.VISIBLE);
        binding.tokenButton.setText(ui.getTokens() > 0
                ? getString(R.string.timer_token_left, ui.getTokens())
                : getString(R.string.timer_token_none));
        binding.tokenButton.setEnabled(ui.getTokens() > 0);
        binding.timerRing.setContentDescription(getString(R.string.a11y_grace, sec));
        if (!"grace".equals(lastPhaseKey)) {
            lastPhaseKey = "grace";
            lastGraceSecond = -1;
            binding.stateLabel.announceForAccessibility(getString(R.string.a11y_grace, sec));
        }
        if (sec >= 1 && sec <= 3 && sec != lastGraceSecond) {
            lastGraceSecond = sec;
            Haptics.tick(requireContext(), ui.isHaptics());
        }
    }



    /**
     * Renders waiting.
     *
     * @param ui the ui
     * @param state state to render
     */
    private void renderWaiting(TimerUiState ui, SessionState.WaitingFaceDown state) {
        stopBreathing();
        stopPulse();
        binding.timerRing.setAlertMode(true);
        if (state.strikes() > lastStrikes) {
            lastRemainingMs += state.addedSec() * 1000L;
            cumulativePenaltySec += state.addedSec();
            lastStrikes = state.strikes();
        }
        long total = Math.max(ui.getPlannedSec() + cumulativePenaltySec, 1) * 1000L;
        setRingProgress((float) lastRemainingMs / (float) total);
        setDigits(Formats.clockMs(lastRemainingMs));
        binding.timerCaption.setText(R.string.timer_left_caption);
        binding.stateLabel.setText(getString(
                R.string.timer_waiting_title,
                state.strikes(),
                state.addedSec()
        ));
        binding.stateSub.setText(R.string.timer_waiting_sub);
        hideIdleControls();
        binding.sessionActions.setVisibility(View.VISIBLE);
        binding.pauseButton.setVisibility(View.GONE);
        binding.endButton.setVisibility(View.VISIBLE);
        binding.tokenButton.setVisibility(View.GONE);
        binding.timerRing.setContentDescription(getString(
                R.string.timer_waiting_title,
                state.strikes(),
                state.addedSec()
        ));
        if (!"waiting".equals(lastPhaseKey)) {
            lastPhaseKey = "waiting";
            binding.stateLabel.announceForAccessibility(
                    getString(
                            R.string.timer_waiting_title,
                            state.strikes(),
                            state.addedSec()
                    ) + " " + getString(R.string.timer_waiting_sub)
            );
        }
    }



    /**
     * Renders token.
     *
     * @param ui the ui
     * @param state state to render
     */
    private void renderToken(TimerUiState ui, SessionState.TokenPause state) {
        stopBreathing();
        stopPulse();
        binding.timerRing.setAlertMode(false);
        long total = Math.max(ui.getPlannedSec() + cumulativePenaltySec, 1) * 1000L;
        setRingProgress((float) lastRemainingMs / (float) total);
        setDigits(Formats.clockMs(lastRemainingMs));
        binding.timerCaption.setText(R.string.timer_left_caption);
        binding.stateLabel.setText(R.string.timer_token_title);
        binding.stateSub.setText(getString(
                R.string.timer_token_pause_sub,
                getResources().getQuantityString(
                        R.plurals.timer_tokens_left,
                        ui.getTokens(),
                        ui.getTokens()
                )
        ));
        hideIdleControls();
        binding.sessionActions.setVisibility(View.VISIBLE);
        binding.pauseButton.setVisibility(View.GONE);
        binding.endButton.setVisibility(View.VISIBLE);
        binding.tokenButton.setVisibility(View.GONE);
        binding.timerRing.setContentDescription(getString(R.string.timer_token_title));
        if (!"token".equals(lastPhaseKey)) {
            lastPhaseKey = "token";
            binding.stateLabel.announceForAccessibility(getString(R.string.timer_token_title));
        }
    }



    /**
     * Renders paused.
     *
     * @param ui the ui
     * @param state state to render
     */
    private void renderPaused(TimerUiState ui, SessionState.Paused state) {
        stopBreathing();
        stopPulse();
        binding.timerRing.setAlertMode(false);
        lastRemainingMs = state.remainingMs();
        long total = Math.max(ui.getPlannedSec() + cumulativePenaltySec, 1) * 1000L;
        setRingProgress((float) state.remainingMs() / (float) total);
        setDigits(Formats.clockMs(state.remainingMs()));
        binding.timerCaption.setText(R.string.timer_left_caption);
        binding.stateLabel.setText(R.string.timer_paused_title);
        binding.stateSub.setText(R.string.timer_paused_sub);
        hideIdleControls();
        binding.sessionActions.setVisibility(View.VISIBLE);
        binding.pauseButton.setVisibility(View.VISIBLE);
        binding.pauseButton.setText(R.string.action_resume);
        binding.endButton.setVisibility(View.VISIBLE);
        binding.tokenButton.setVisibility(View.GONE);
        if (!"paused".equals(lastPhaseKey)) {
            lastPhaseKey = "paused";
            binding.stateLabel.announceForAccessibility(getString(R.string.timer_paused_title));
        }
    }



    /**
     * Handles completed.
     *
     * @param state state to render
     */
    private void handleCompleted(SessionState.Completed state) {
        Long id = handledCompletionId;
        if (id != null && id == state.sessionId()) {
            return;
        }
        handledCompletionId = state.sessionId();
        stopBreathing();
        stopPulse();
        if (state.sessionId() <= 0L) {
            SessionStore.get().set(new SessionState.Idle());
            Toast.makeText(requireContext(), R.string.timer_summary_failed, Toast.LENGTH_SHORT).show();
            return;
        }
        Bundle args = new Bundle();
        args.putLong("sessionId", state.sessionId());
        NavHostFragment.findNavController(this).navigate(
                R.id.action_timer_to_summary,
                args
        );
        SessionStore.get().set(new SessionState.Idle());
    }



    /**
     * Handles aborted.
     */
    private void handleAborted() {
        SessionStore.get().set(new SessionState.Idle());
        Toast.makeText(requireContext(), R.string.timer_session_aborted, Toast.LENGTH_SHORT).show();
    }



    /**
     * Hides idle controls.
     */
    private void hideIdleControls() {
        binding.presetScroll.setVisibility(View.GONE);
        binding.soundButton.setVisibility(View.GONE);
        binding.actionButton.setVisibility(View.GONE);
        binding.modeCaption.setVisibility(View.GONE);
    }



    /**
     * Renders presets.
     *
     * @param ui the ui
     */
    private void renderPresets(TimerUiState ui) {
        LinearLayout row = binding.presetChips;
        row.removeAllViews();
        int[] fixedMinutes = {15, 25, 45, 60};
        Set<Integer> shownMinutes = new HashSet<>();
        for (final int minutes : fixedMinutes) {
            int seconds = minutes * 60;
            row.addView(makeChip(
                    getString(R.string.timer_minutes_chip, minutes),
                    ui.getPlannedSec() == seconds,
                    getString(R.string.timer_minutes_value, minutes),
                    () -> viewModel.setDuration(seconds)
            ));
            shownMinutes.add(minutes);
        }
        for (final Preset preset : ui.getPresets()) {
            if (shownMinutes.contains(preset.minutes)) {
                continue;
            }
            shownMinutes.add(preset.minutes);
            row.addView(makeChip(
                    getString(R.string.timer_minutes_chip, preset.minutes),
                    ui.getPlannedSec() == preset.minutes * 60,
                    getString(R.string.timer_preset_custom_name, preset.minutes)
                            + " " + preset.name,
                    () -> viewModel.selectPreset(preset)
            ));
        }
        row.addView(makeChip(
                "+",
                false,
                getString(R.string.timer_custom_title),
                this::showCustomDurationDialog
        ));
    }



    /**
     * Make chip.
     *
     * @param label the label
     * @param selected the selected
     * @param contentDescription the content description
     * @param onClick task to execute
     * @return the resulting value
     */
    private View makeChip(
            String label,
            boolean selected,
            String contentDescription,
            final Runnable onClick
    ) {
        android.content.Context context = requireContext();
        SquircleTextView chip = new SquircleTextView(context);
        chip.setText(label);
        chip.setGravity(Gravity.CENTER);
        TextViewCompat.setTextAppearance(chip, R.style.TextAppearance_Hush_Subhead);
        chip.setTextColor(ContextCompat.getColor(
                context,
                selected ? R.color.textPrimary : R.color.textSecondary
        ));
        chip.setCornerRadiusDp(18f);
        chip.setStrokeWidthDp(0f);
        chip.setFillColor(ContextCompat.getColor(
                context,
                selected ? R.color.surface3 : R.color.transparent
        ));
        chip.setStrokeColor(ContextCompat.getColor(context, R.color.transparent));
        chip.setPadding(
                (int) Dimensions.dp(context, 14f),
                (int) Dimensions.dp(context, 8f),
                (int) Dimensions.dp(context, 14f),
                (int) Dimensions.dp(context, 8f)
        );
        chip.setMinHeight((int) Dimensions.dp(context, 36f));
        chip.setClickable(true);
        chip.setFocusable(true);
        chip.setContentDescription(contentDescription);
        chip.setOnClickListener(v -> onClick.run());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMarginEnd((int) Dimensions.dp(context, 6f));
        chip.setLayoutParams(params);
        return chip;
    }



    /**
     * Shows custom duration dialog.
     */
    private void showCustomDurationDialog() {
        final android.content.Context context = requireContext();
        HushSheets.showInput(
                context,
                getString(R.string.timer_custom_title),
                null,
                getString(R.string.timer_custom_hint),
                "25",
                true,
                getString(R.string.action_add),
                value -> {
                    Integer minutes = parseInt(value);
                    if (minutes == null || minutes < 1 || minutes > 180) {
                        Toast.makeText(
                                context,
                                R.string.timer_custom_invalid,
                                Toast.LENGTH_SHORT
                        ).show();
                    } else {
                        viewModel.createCustomPreset(minutes, created ->
                                Toast.makeText(
                                        context,
                                        getString(R.string.timer_custom_created, created),
                                        Toast.LENGTH_SHORT
                                ).show()
                        );
                    }
                }
        );
    }

    @Nullable
    private static Integer parseInt(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException error) {
            return null;
        }
    }



    /**
     * Handles start tapped.
     */
    private void onStartTapped() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.POST_NOTIFICATIONS
        ) != PackageManager.PERMISSION_GRANTED) {
            HushSheets.confirm(
                    requireContext(),
                    getString(R.string.timer_notifications_title),
                    getString(R.string.timer_notifications_message),
                    getString(R.string.timer_notifications_allow),
                    false,
                    getString(R.string.action_not_now),
                    () -> permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS),
                    this::startSession
            );
        } else {
            startSession();
        }
    }



    /**
     * Starts session.
     */
    private void startSession() {
        TimerUiState ui = latestUi;
        Intent intent = new Intent(requireContext(), FocusSessionService.class);
        intent.setAction(FocusSessionService.ACTION_ARM);
        intent.putExtra(FocusSessionService.EXTRA_PLANNED_SEC, ui.getPlannedSec());
        String spotifyUri = ui.getSpotifyUri();
        boolean useSpotify = ui.isSpotifyActive() && spotifyUri != null;
        intent.putExtra(
                FocusSessionService.EXTRA_SOUND_ID,
                useSpotify ? -1L : (ui.getSelectedSound() != null
                        ? ui.getSelectedSound().id
                        : -1L)
        );
        intent.putExtra(FocusSessionService.EXTRA_STRICT, ui.isStrict());
        intent.putExtra(FocusSessionService.EXTRA_GRACE_SEC, ui.getGraceSec());
        if (useSpotify) {
            intent.putExtra(FocusSessionService.EXTRA_SPOTIFY_URI, spotifyUri);
            intent.putExtra(FocusSessionService.EXTRA_SPOTIFY_NAME, ui.getSpotifyPlaylistName());
        }
        ContextCompat.startForegroundService(requireContext(), intent);
    }



    /**
     * Send service action.
     *
     * @param action the action
     */
    private void sendServiceAction(String action) {
        Intent intent = new Intent(requireContext(), FocusSessionService.class);
        intent.setAction(action);
        try {
            requireContext().startService(intent);
        } catch (RuntimeException ignored) {

        }
    }



    /**
     * Confirm end session.
     */
    private void confirmEndSession() {
        HushSheets.confirm(
                requireContext(),
                getString(R.string.timer_end_title),
                getString(R.string.timer_end_message),
                getString(R.string.timer_end_confirm),
                true,
                null,
                () -> sendServiceAction(FocusSessionService.ACTION_ABORT),
                null
        );
    }

    private void setDigits(String text) {
        if (text.equals(lastDigits)) {
            return;
        }
        lastDigits = text;
        binding.timerDigits.setText(text);
    }



    /**
     * Fit timer digits.
     *
     * @param view target view
     */
    private void fitTimerDigits(TextView view) {
        if (view.getWidth() <= 0) {
            return;
        }
        TextViewCompat.setAutoSizeTextTypeWithDefaults(
                view,
                TextViewCompat.AUTO_SIZE_TEXT_TYPE_NONE
        );
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 86f);
        int available = view.getWidth() - view.getPaddingLeft() - view.getPaddingRight();
        if (available <= 0) {
            return;
        }
        TextPaint paint = new TextPaint(view.getPaint());
        paint.setTypeface(view.getTypeface());
        paint.setTextSize(view.getTextSize());
        paint.setFontFeatureSettings("tnum");
        float widest = paint.measureText("88:88");
        if (widest > available) {
            float fitted = view.getTextSize() * available / widest;
            view.setTextSize(TypedValue.COMPLEX_UNIT_PX, fitted);
        }
    }



    /**
     * Sets ring progress.
     *
     * @param progress the progress
     */
    private void setRingProgress(float progress) {
        float safe = Math.max(0f, Math.min(progress, 1f));
        if (Math.abs(safe - lastRingProgress) < 0.0008f) {
            return;
        }
        lastRingProgress = safe;
        binding.timerRing.setProgressAnimated(safe, Springs.DAMPING_RING);
    }



    /**
     * Updates ring a11y.
     *
     * @param remainingMs the remaining ms
     * @param strikes the strikes
     * @param alert the alert
     */
    private void updateRingA11y(long remainingMs, int strikes, boolean alert) {
        int minutes = Math.max((int) Math.ceil(remainingMs / 60000.0), 0);
        binding.timerRing.setContentDescription(strikes == 0
                ? getString(R.string.a11y_timer_ring_clean, minutes)
                : getString(R.string.a11y_timer_ring, minutes, strikes));
    }



    /**
     * Starts breathing.
     */
    private void startBreathing() {
        if (breathAnimator != null) {
            return;
        }
        if (!Springs.animationsEnabled(binding.timerRing)) {
            return;
        }
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(binding.timerRing, View.SCALE_X, 1f, 1.02f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(binding.timerRing, View.SCALE_Y, 1f, 1.02f);
        ObjectAnimator glow = ObjectAnimator.ofFloat(binding.ringGlow, View.ALPHA, 0.82f, 1f);
        AnimatorSet set = new AnimatorSet();
        set.playTogether(scaleX, scaleY, glow);
        configure(set, 6000L);
        breathAnimator = set;
        set.start();
    }



    /**
     * Stops breathing.
     */
    private void stopBreathing() {
        if (breathAnimator != null) {
            breathAnimator.cancel();
            breathAnimator = null;
        }
        binding.timerRing.setScaleX(1f);
        binding.timerRing.setScaleY(1f);
        binding.ringGlow.setAlpha(1f);
    }



    /**
     * Starts pulse.
     */
    private void startPulse() {
        if (pulseAnimator != null) {
            return;
        }
        if (!Springs.animationsEnabled(binding.timerRing)) {
            return;
        }
        ObjectAnimator alpha = ObjectAnimator.ofFloat(binding.ringGlow, View.ALPHA, 0.4f, 1f);
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(
                binding.timerRing,
                View.SCALE_X,
                0.995f,
                1.01f
        );
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(
                binding.timerRing,
                View.SCALE_Y,
                0.995f,
                1.01f
        );
        AnimatorSet set = new AnimatorSet();
        set.playTogether(alpha, scaleX, scaleY);
        configure(set, 1400L);
        pulseAnimator = set;
        set.start();
    }



    /**
     * Configure.
     *
     * @param set the set
     * @param duration duration value
     */
    private static void configure(AnimatorSet set, long duration) {
        for (android.animation.Animator animation : set.getChildAnimations()) {
            ObjectAnimator object = (ObjectAnimator) animation;
            object.setDuration(duration);
            object.setRepeatMode(ObjectAnimator.REVERSE);
            object.setRepeatCount(ObjectAnimator.INFINITE);
            object.setInterpolator(new AccelerateDecelerateInterpolator());
        }
    }



    /**
     * Stops pulse.
     */
    private void stopPulse() {
        if (pulseAnimator != null) {
            pulseAnimator.cancel();
            pulseAnimator = null;
        }
        binding.ringGlow.setAlpha(1f);
        binding.timerRing.setScaleX(1f);
        binding.timerRing.setScaleY(1f);
    }



    /**
     * Releases view references when the view is destroyed.
     */
    @Override
    public void onDestroyView() {
        if (sessionSubscription != null) {
            sessionSubscription.dispose();
            sessionSubscription = null;
        }
        if (binding != null) {
            stopBreathing();
            stopPulse();
        }
        binding = null;
        super.onDestroyView();
    }
}
