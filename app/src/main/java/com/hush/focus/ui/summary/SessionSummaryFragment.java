package com.hush.focus.ui.summary;

import android.animation.ValueAnimator;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.snackbar.Snackbar;
import com.hush.focus.R;
import com.hush.focus.data.local.Pickup;
import com.hush.focus.data.local.PlayerState;
import com.hush.focus.data.local.Session;
import com.hush.focus.databinding.FragmentSessionSummaryBinding;
import com.hush.focus.domain.LevelCurve;
import com.hush.focus.share.ShareCardRenderer;
import com.hush.focus.ui.design.Dimensions;
import com.hush.focus.ui.design.Formats;
import com.hush.focus.ui.design.HushSheets;
import com.hush.focus.ui.design.Springs;

import java.util.ArrayList;
import java.util.List;

/**
 * Fragment that presents the session summary screen.
 */
public class SessionSummaryFragment extends Fragment {

    private FragmentSessionSummaryBinding binding;
    private SessionSummaryViewModel viewModel;

    private SummaryUiState uiState = new SummaryUiState();
    private boolean animated = false;
    private ValueAnimator scoreAnimator;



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
        binding = FragmentSessionSummaryBinding.inflate(inflater, container, false);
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
        viewModel = new ViewModelProvider(this).get(SessionSummaryViewModel.class);
        long sessionId = getArguments() != null
                ? getArguments().getLong("sessionId", -1L)
                : -1L;
        viewModel.load(sessionId);
        binding.scoreRing.setStrokeWidthDp(6f);
        binding.scoreRing.setProgressAnimated(0f, Springs.DAMPING_RING);

        binding.shareButton.setOnClickListener(v -> shareCard());
        binding.doneButton.setOnClickListener(v -> done());
        binding.saveNote.setOnClickListener(v -> saveNote());

        viewModel.getState().observe(getViewLifecycleOwner(), state -> {
            uiState = state;
            render(state);
        });
    }



    /**
     * Renders the current state to the view.
     *
     * @param state state to render
     */
    private void render(SummaryUiState state) {
        if (state.isLoading()) {
            return;
        }
        Session session = state.getSession();
        if (session == null) {
            binding.summaryHeadline.setText(R.string.summary_empty_title);
            binding.summarySubline.setText(R.string.summary_empty_body);
            binding.scoreRing.setVisibility(View.GONE);
            binding.scoreValue.setVisibility(View.GONE);
            binding.shareButton.setVisibility(View.GONE);
            binding.saveNote.setVisibility(View.GONE);
            binding.timelineRow.setVisibility(View.GONE);
            binding.timelineCaption.setVisibility(View.GONE);
            binding.xpRow.setVisibility(View.GONE);
            binding.noteInput.setVisibility(View.GONE);
            return;
        }
        binding.scoreRing.setVisibility(View.VISIBLE);
        binding.scoreValue.setVisibility(View.VISIBLE);
        binding.shareButton.setVisibility(View.VISIBLE);
        binding.saveNote.setVisibility(View.VISIBLE);
        binding.timelineRow.setVisibility(View.VISIBLE);
        binding.timelineCaption.setVisibility(View.VISIBLE);
        binding.xpRow.setVisibility(View.VISIBLE);
        binding.noteInput.setVisibility(View.VISIBLE);
        binding.summaryDate.setText(Formats.dateTime(session.startedAt));
        binding.summaryHeadline.setText(getString(
                R.string.summary_held,
                Formats.durationMinutes(session.faceDownSec)
        ));
        binding.summarySubline.setText(state.getSound() != null
                ? getString(R.string.summary_sound_with, state.getSound().name)
                : "");

        binding.xpValue.setText(getString(R.string.summary_xp_gain, session.xpEarned));
        PlayerState player = state.getPlayer();
        long xp = player != null ? player.xp : 0L;
        int level = player != null ? player.level : LevelCurve.levelForXp(xp);
        int levelBefore = LevelCurve.levelForXp(xp - session.xpEarned);
        binding.levelUp.setVisibility(level > levelBefore ? View.VISIBLE : View.GONE);
        if (level > levelBefore) {
            binding.levelUp.setText(getString(R.string.summary_level_up, level));
        }

        if (!binding.noteInput.hasFocus() && binding.noteInput.getText().length() == 0) {
            binding.noteInput.setText(session.note != null ? session.note : "");
        }

        renderTimeline(session, state);
        if (!animated) {
            animated = true;
            animateScore(session.score);
            Springs.springScale(
                    binding.xpRow,
                    0.96f,
                    1f,
                    Springs.DAMPING_CELEBRATE,
                    220f
            );
        }
    }



    /**
     * Animate score.
     *
     * @param score session score
     */
    private void animateScore(int score) {
        if (scoreAnimator != null) {
            scoreAnimator.cancel();
        }
        ValueAnimator animator = ValueAnimator.ofInt(0, score);
        animator.setDuration(900);
        animator.addUpdateListener(animation ->
                binding.scoreValue.setText(String.valueOf((int) animation.getAnimatedValue()))
        );
        animator.start();
        scoreAnimator = animator;
        binding.scoreRing.setProgressAnimated(score / 100f, Springs.DAMPING_CELEBRATE);
        binding.scoreRing.setContentDescription(
                getString(R.string.summary_score_caption) + " " + score
        );
    }



    /**
     * Renders timeline.
     *
     * @param session session data
     * @param state state to render
     */
    private void renderTimeline(Session session, SummaryUiState state) {
        LinearLayout row = binding.timelineRow;
        row.removeAllViews();
        List<Pickup> strikePickups = new ArrayList<>();
        for (Pickup pickup : state.getPickups()) {
            if (pickup.wasStrike) {
                strikePickups.add(pickup);
            }
        }
        if (strikePickups.isEmpty()) {
            View check = new View(requireContext());
            check.setBackground(ResourcesCompat.getDrawable(
                    getResources(),
                    R.drawable.ic_check,
                    requireContext().getTheme()
            ));
            check.setContentDescription(getString(R.string.summary_clean));
            int size = (int) Dimensions.dp(requireContext(), 20f);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
            params.setMarginEnd((int) Dimensions.dp(requireContext(), 10f));
            row.addView(check, params);
            binding.timelineCaption.setText(R.string.summary_clean);
            return;
        }
        int dotSize = (int) Dimensions.dp(requireContext(), 12f);
        for (int index = 0; index < strikePickups.size(); index++) {
            final Pickup pickup = strikePickups.get(index);
            View dot = new View(requireContext());
            GradientDrawable background = new GradientDrawable();
            background.setShape(GradientDrawable.OVAL);
            background.setColor(ContextCompat.getColor(
                    requireContext(),
                    pickup.wasStrike ? R.color.alert : R.color.accentDim
            ));
            dot.setBackground(background);
            dot.setContentDescription(pickup.wasStrike
                    ? getString(
                    R.string.summary_strike_dot,
                    Formats.hourMinute(pickup.timestamp)
            )
                    : getString(R.string.summary_return_dot, Formats.clockMs(pickup.durationMs)));
            LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(dotSize, dotSize);
            dotParams.setMarginEnd((int) Dimensions.dp(requireContext(), 8f));
            row.addView(dot, dotParams);
            if (index < strikePickups.size() - 1) {
                View link = new View(requireContext());
                link.setBackgroundColor(ContextCompat.getColor(
                        requireContext(),
                        R.color.hairline
                ));
                LinearLayout.LayoutParams linkParams = new LinearLayout.LayoutParams(
                        (int) Dimensions.dp(requireContext(), 16f),
                        (int) Dimensions.dp(requireContext(), 1f)
                );
                linkParams.setMarginEnd((int) Dimensions.dp(requireContext(), 8f));
                linkParams.gravity = Gravity.CENTER_VERTICAL;
                row.addView(link, linkParams);
            }
        }
        binding.timelineCaption.setText(session.strikes == 0
                ? getString(R.string.summary_clean)
                : getResources().getQuantityString(
                R.plurals.timer_strikes,
                session.strikes,
                session.strikes
        ));
        StringBuilder description = new StringBuilder();
        for (int i = 0; i < strikePickups.size(); i++) {
            if (i > 0) {
                description.append(", ");
            }
            View child = binding.timelineRow.getChildAt(i * 2);
            if (child != null && child.getContentDescription() != null) {
                description.append(child.getContentDescription());
            }
        }
        binding.timelineCaption.setContentDescription(description.toString());
    }



    /**
     * Saves note.
     */
    private void saveNote() {
        viewModel.saveNote(binding.noteInput.getText() != null
                ? binding.noteInput.getText().toString()
                : null);
        Snackbar.make(binding.getRoot(), R.string.summary_note_saved, Snackbar.LENGTH_SHORT).show();
    }



    /**
     * Shares card.
     */
    private void shareCard() {
        Session session = uiState.getSession();
        if (session == null) {
            return;
        }
        saveNoteSilently();
        PlayerState player = uiState.getPlayer();
        int level = player != null ? player.level : 1;
        int streak = player != null ? player.streak : 0;
        boolean shared = ShareCardRenderer.shareSessionCard(
                requireContext(),
                session,
                level,
                streak
        );
        if (!shared) {
            List<HushSheets.Action> actions = new ArrayList<>();
            actions.add(new HushSheets.Action(
                    getString(R.string.action_ok),
                    false,
                    true,
                    () -> {
                    }
            ));
            HushSheets.showActions(
                    requireContext(),
                    getString(R.string.summary_share_action),
                    getString(R.string.summary_share_failed),
                    actions,
                    null,
                    null
            );
        }
    }

    private void saveNoteSilently() {
        viewModel.saveNote(binding.noteInput.getText() != null
                ? binding.noteInput.getText().toString()
                : null);
    }



    /**
     * Finishes the screen and returns to the previous screen.
     */
    private void done() {
        saveNoteSilently();
        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.timerFragment, false)
                .setLaunchSingleTop(true)
                .build();
        NavHostFragment.findNavController(this).navigate(
                R.id.timerFragment,
                null,
                options
        );
    }



    /**
     * Releases view references when the view is destroyed.
     */
    @Override
    public void onDestroyView() {
        if (scoreAnimator != null) {
            scoreAnimator.cancel();
            scoreAnimator = null;
        }
        binding = null;
        super.onDestroyView();
    }
}
