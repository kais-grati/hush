package com.hush.focus.ui.detail;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.transition.Fade;
import androidx.transition.Transition;

import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.slider.Slider;
import com.google.android.material.transition.MaterialContainerTransform;
import com.hush.focus.R;
import com.hush.focus.app.AppContainer;
import com.hush.focus.data.local.Session;
import com.hush.focus.data.local.Sound;
import com.hush.focus.databinding.FragmentSoundDetailBinding;
import com.hush.focus.databinding.ItemDetailSessionBinding;
import com.hush.focus.share.ShareAudio;
import com.hush.focus.share.ShareText;
import com.hush.focus.ui.design.Formats;
import com.hush.focus.ui.design.HushSheets;

import java.util.ArrayList;
import java.util.List;

import coil.Coil;
import coil.request.ImageRequest;

/**
 * Fragment that presents the sound detail screen.
 */
public class SoundDetailFragment extends Fragment {

    public static final String ARG_SOUND_ID = "soundId";

    private static final String WAVE_TRANSITION_PREFIX = "wave_";
    private static final long SEED_ID_START = 900_000L;
    private static final int MAX_DETAIL_TAGS = 4;
    private static final float DISABLED_ALPHA = 0.4f;
    private static final long CONTAINER_TRANSFORM_MS = 400L;
    private static final long FALLBACK_TRANSITION_MS = 220L;

    private FragmentSoundDetailBinding binding;
    private SoundDetailViewModel viewModel;

    private long argumentSoundId = -1L;
    private Sound boundSound;
    private String boundWaveformUrl;
    private Sound currentSound;
    private List<Long> renderedSessionIds;
    private boolean isDraggingSlider = false;
    private boolean missingHandled = false;
    private boolean transitionStarted = false;
    private boolean isStartingSession = false;



    /**
     * Initializes the component and its views.
     *
     * @param savedInstanceState the saved instance state
     */
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        argumentSoundId = getArguments() != null
                ? getArguments().getLong(ARG_SOUND_ID, -1L)
                : -1L;
        if (argumentSoundId > 0L) {
            setSharedElementEnterTransition(buildSharedElementTransition());
            setSharedElementReturnTransition(buildSharedElementTransition());
        }
    }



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
        binding = FragmentSoundDetailBinding.inflate(inflater, container, false);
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
        viewModel = new ViewModelProvider(
                this,
                new SoundDetailViewModel.Factory(
                        requireActivity().getApplication(),
                        argumentSoundId
                )
        ).get(SoundDetailViewModel.class);

        if (argumentSoundId <= 0L) {
            NavHostFragment.findNavController(this).popBackStack();
            return;
        }

        postponeEnterTransition();
        binding.waveformCard.setTransitionName(WAVE_TRANSITION_PREFIX + argumentSoundId);
        binding.favoriteButton.setEnabled(false);
        binding.favoriteButton.setAlpha(DISABLED_ALPHA);
        binding.previewSlider.setValueTo(1f);
        binding.previewSlider.setValue(0f);

        setupActions();
        viewModel.getUiState().observe(getViewLifecycleOwner(), this::render);
    }



    /**
     * Resumes the screen and refreshes its state.
     */
    @Override
    public void onResume() {
        super.onResume();
        isStartingSession = false;
        if (binding != null) {
            binding.startButton.setEnabled(currentSound != null);
        }
    }



    /**
     * Releases view references when the view is destroyed.
     */
    @Override
    public void onDestroyView() {
        boundSound = null;
        boundWaveformUrl = null;
        currentSound = null;
        renderedSessionIds = null;
        isDraggingSlider = false;
        missingHandled = false;
        transitionStarted = false;
        isStartingSession = false;
        binding = null;
        super.onDestroyView();
    }



    /**
     * Sets up actions.
     */
    private void setupActions() {
        binding.backButton.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());
        binding.favoriteButton.setOnClickListener(v -> viewModel.toggleFavorite());

        View.OnClickListener previewClick = v -> viewModel.togglePreview();
        binding.bigPlayButton.setOnClickListener(previewClick);
        binding.miniPlayButton.setOnClickListener(previewClick);

        binding.previewSlider.addOnChangeListener((slider, value, fromUser) -> {
            if (fromUser) {
                viewModel.seekPreview((long) value);
            }
        });
        binding.previewSlider.addOnSliderTouchListener(new Slider.OnSliderTouchListener() {
            @Override
            public void onStartTrackingTouch(@NonNull Slider slider) {
                isDraggingSlider = true;
            }

            @Override
            public void onStopTrackingTouch(@NonNull Slider slider) {
                isDraggingSlider = false;
                viewModel.seekPreview((long) slider.getValue());
            }
        });

        binding.licenseRow.setOnClickListener(v -> {
            if (currentSound != null && currentSound.licenseUrl != null
                    && !currentSound.licenseUrl.trim().isEmpty()) {
                openUrl(currentSound.licenseUrl);
            }
        });
        binding.freesoundRow.setOnClickListener(v -> {
            if (currentSound != null && currentSound.id >= 1L && currentSound.id < SEED_ID_START) {
                openUrl("https://freesound.org/s/" + currentSound.id + "/");
            }
        });
        binding.shareButton.setOnClickListener(v -> {
            if (currentSound != null) {
                showShareOptions(currentSound);
            }
        });
        binding.startButton.setOnClickListener(v -> startSession());
    }



    /**
     * Renders the current state to the view.
     *
     * @param state state to render
     */
    private void render(SoundDetailUiState state) {
        if (state.isMissing()) {
            if (!missingHandled) {
                missingHandled = true;
                NavHostFragment.findNavController(this).popBackStack();
            }
            return;
        }

        Sound sound = state.getSound();
        if (sound == null) {
            binding.loadingContainer.setVisibility(View.VISIBLE);
            binding.contentScroll.setVisibility(View.GONE);
            return;
        }

        binding.loadingContainer.setVisibility(View.GONE);
        binding.contentScroll.setVisibility(View.VISIBLE);
        renderSound(sound);
        binding.startButton.setEnabled(!isStartingSession);
        renderPreview(sound, state);
        renderSessions(state.getSessions());
        startTransitionOnce();
    }



    /**
     * Renders sound.
     *
     * @param sound sound data
     */
    private void renderSound(Sound sound) {
        currentSound = sound;
        if (boundSound == sound) {
            return;
        }
        boundSound = sound;

        binding.title.setText(sound.name);
        binding.author.setText(getString(R.string.detail_by, sound.username));
        binding.durationChip.setText(getString(
                R.string.sounds_duration,
                sound.durationSec / 60,
                sound.durationSec % 60
        ));
        binding.categoryChip.setText(sound.category);
        binding.categoryChip.setVisibility(sound.category != null
                && !sound.category.trim().isEmpty() ? View.VISIBLE : View.GONE);

        List<String> tags = new ArrayList<>();
        if (sound.tags != null) {
            for (String raw : sound.tags.split(",")) {
                String tag = raw.trim();
                if (!tag.isEmpty()) {
                    tags.add(tag);
                }
                if (tags.size() == MAX_DETAIL_TAGS) {
                    break;
                }
            }
        }
        binding.tags.setVisibility(tags.isEmpty() ? View.GONE : View.VISIBLE);
        binding.tags.setText(tags.isEmpty() ? "" : joinTags(tags));

        boolean hasDescription = sound.description != null
                && !sound.description.trim().isEmpty();
        binding.descriptionLabel.setVisibility(hasDescription ? View.VISIBLE : View.GONE);
        binding.description.setVisibility(hasDescription ? View.VISIBLE : View.GONE);
        binding.description.setText(sound.description);

        binding.licenseText.setText(getString(R.string.detail_license, sound.licenseLabel));
        binding.licenseRow.setVisibility(sound.licenseUrl != null
                && !sound.licenseUrl.trim().isEmpty() ? View.VISIBLE : View.GONE);
        binding.freesoundRow.setVisibility(sound.id >= 1L && sound.id < SEED_ID_START
                ? View.VISIBLE
                : View.GONE);

        binding.waveformImage.setContentDescription(
                getString(R.string.a11y_sound_art, sound.name));

        String waveform = sound.waveformUrl != null ? sound.waveformUrl : "";
        if (!waveform.equals(boundWaveformUrl)) {
            if (waveform.trim().isEmpty()) {
                binding.waveformImage.setImageDrawable(null);
                binding.waveformImage.setBackgroundColor(
                        ContextCompat.getColor(requireContext(), R.color.surface2)
                );
            } else {
                binding.waveformImage.setBackgroundColor(
                        ContextCompat.getColor(requireContext(), R.color.transparent)
                );
                binding.waveformImage.setImageDrawable(null);
                Coil.imageLoader(requireContext()).enqueue(
                        new ImageRequest.Builder(requireContext())
                                .data(waveform)
                                .target(binding.waveformImage)
                                .build()
                );
            }
            boundWaveformUrl = waveform;
        }

        binding.favoriteButton.setEnabled(true);
        binding.favoriteButton.setAlpha(1f);
        renderFavorite(sound.isFavorite);
    }



    /**
     * Renders favorite.
     *
     * @param favorite the favorite
     */
    private void renderFavorite(boolean favorite) {
        binding.favoriteButton.setImageResource(
                favorite ? R.drawable.ic_heart_filled : R.drawable.ic_heart
        );
        binding.favoriteButton.setImageTintList(ColorStateList.valueOf(
                ContextCompat.getColor(
                        requireContext(),
                        favorite ? R.color.accent : R.color.textSecondary
                )
        ));
        binding.favoriteButton.setContentDescription(getString(
                favorite ? R.string.detail_unfavorite : R.string.detail_favorite
        ));
    }



    /**
     * Renders preview.
     *
     * @param sound sound data
     * @param state state to render
     */
    private void renderPreview(Sound sound, SoundDetailUiState state) {
        Long playingId = state.getPreviewPlayingId();
        boolean isCurrent = playingId != null && playingId == sound.id;
        boolean isPlaying = isCurrent && state.isPreviewIsPlaying();
        int icon = isPlaying ? R.drawable.ic_pause : R.drawable.ic_play;
        binding.bigPlayIcon.setImageResource(icon);
        binding.miniPlayIcon.setImageResource(icon);

        String description = getString(
                isPlaying ? R.string.a11y_pause_preview : R.string.a11y_play_preview,
                sound.name
        );
        binding.bigPlayButton.setContentDescription(description);
        binding.miniPlayButton.setContentDescription(description);
        binding.previewSlider.setEnabled(isCurrent);

        long fallbackDuration = Math.max(sound.durationSec, 1) * 1000L;
        long totalMs = isCurrent && state.getDurationMs() > 0L
                ? state.getDurationMs()
                : fallbackDuration;
        totalMs = Math.max(totalMs, 1L);
        float sliderMax = (float) totalMs;

        if (!isDraggingSlider) {
            if (binding.previewSlider.getValueTo() != sliderMax) {
                binding.previewSlider.setValue(0f);
                binding.previewSlider.setValueTo(sliderMax);
            }
            long position = isCurrent
                    ? Math.max(0L, Math.min(state.getPositionMs(), totalMs))
                    : 0L;
            binding.previewSlider.setValue(Math.max(0f, Math.min((float) position, sliderMax)));
        }

        long positionMs = isCurrent ? Math.max(state.getPositionMs(), 0L) : 0L;
        binding.previewTime.setText(getString(
                R.string.sounds_detail_preview_time,
                Formats.clockMs(positionMs),
                Formats.clockMs(totalMs)
        ));
    }



    /**
     * Renders sessions.
     *
     * @param sessions the sessions collection
     */
    private void renderSessions(List<Session> sessions) {
        List<Long> ids = new ArrayList<>();
        for (Session session : sessions) {
            ids.add(session.id);
        }
        if (ids.equals(renderedSessionIds)) {
            return;
        }
        renderedSessionIds = ids;

        binding.sessionsContainer.removeAllViews();
        binding.sessionsContainer.setVisibility(sessions.isEmpty() ? View.GONE : View.VISIBLE);
        binding.sessionsEmpty.setVisibility(sessions.isEmpty() ? View.VISIBLE : View.GONE);

        for (final Session session : sessions) {
            ItemDetailSessionBinding row = ItemDetailSessionBinding.inflate(
                    getLayoutInflater(),
                    binding.sessionsContainer,
                    false
            );
            row.date.setText(Formats.dateTime(session.startedAt));
            row.duration.setText(getString(
                    R.string.detail_minutes_short,
                    Math.max(session.faceDownSec / 60, 1)
            ));
            row.scoreBadge.setText(getString(R.string.detail_score_badge, session.score));
            row.scoreBadge.setContentDescription(getString(
                    R.string.sounds_detail_score_content,
                    session.score
            ));
            row.getRoot().setOnClickListener(v -> {
                Bundle args = new Bundle();
                args.putLong("sessionId", session.id);
                NavHostFragment.findNavController(this).navigate(
                        R.id.action_soundDetail_to_summary,
                        args
                );
            });
            binding.sessionsContainer.addView(row.getRoot());
        }
    }



    /**
     * Starts session.
     */
    private void startSession() {
        if (isStartingSession) {
            return;
        }
        isStartingSession = true;
        binding.startButton.setEnabled(false);

        AppContainer.get(requireContext())
                .getSettingsRepository()
                .setPendingSound(argumentSoundId);
        NavOptions options = new NavOptions.Builder()
                .setLaunchSingleTop(true)
                .setPopUpTo(R.id.timerFragment, false)
                .build();
        NavHostFragment.findNavController(this).navigate(
                R.id.timerFragment,
                null,
                options
        );
        isStartingSession = false;
    }



    /**
     * Shows share options.
     *
     * @param sound sound data
     */
    private void showShareOptions(final Sound sound) {
        final android.content.Context context = requireContext().getApplicationContext();
        HushSheets.Action text = new HushSheets.Action(
                getString(R.string.detail_share_text),
                () -> ShareText.shareSound(requireContext(), sound)
        );
        HushSheets.Action audio = new HushSheets.Action(
                getString(R.string.detail_share_audio),
                () -> ShareAudio.sharePreview(context, sound)
                        .thenAccept(shared -> {
                            if (!shared) {
                                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                                    if (isAdded()) {
                                        Snackbar.make(
                                                requireActivity().findViewById(android.R.id.content),
                                                context.getString(R.string.detail_share_audio_failed),
                                                Snackbar.LENGTH_SHORT
                                        ).show();
                                    }
                                });
                            }
                        })
        );
        List<HushSheets.Action> actions = new ArrayList<>();
        actions.add(text);
        actions.add(audio);
        HushSheets.showActions(
                requireContext(),
                getString(R.string.action_share),
                null,
                actions,
                null,
                null
        );
    }



    /**
     * Starts transition once.
     */
    private void startTransitionOnce() {
        if (transitionStarted) {
            return;
        }
        transitionStarted = true;
        binding.waveformCard.getViewTreeObserver().addOnPreDrawListener(
                new ViewTreeObserver.OnPreDrawListener() {
                    @Override
                    public boolean onPreDraw() {
                        if (binding == null) {
                            return true;
                        }
                        binding.waveformCard.getViewTreeObserver()
                                .removeOnPreDrawListener(this);
                        startPostponedEnterTransition();
                        return true;
                    }
                }
        );
    }



    /**
     * Builds shared element transition.
     *
     * @return the resulting value
     */
    private Transition buildSharedElementTransition() {
        View navHost = requireActivity().findViewById(R.id.nav_host_fragment);
        if (navHost == null) {
            Fade fade = new Fade();
            fade.setDuration(FALLBACK_TRANSITION_MS);
            return fade;
        }
        MaterialContainerTransform transform = new MaterialContainerTransform();
        transform.setDrawingViewId(R.id.nav_host_fragment);
        transform.setScrimColor(ContextCompat.getColor(requireContext(), R.color.transparent));
        transform.setDuration(CONTAINER_TRANSFORM_MS);
        return transform;
    }



    /**
     * Join tags.
     *
     * @param tags the tags collection
     * @return the text value
     */
    private String joinTags(List<String> tags) {
        String joined = tags.get(0);
        for (int i = 1; i < tags.size(); i++) {
            joined = getString(R.string.sounds_tag_separator, joined, tags.get(i));
        }
        return joined;
    }



    /**
     * Opens url.
     *
     * @param url the url
     */
    private void openUrl(String url) {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        try {
            startActivity(intent);
        } catch (RuntimeException error) {
            showMessage(R.string.error_generic);
        }
    }



    /**
     * Shows message.
     *
     * @param message the message
     */
    private void showMessage(@StringRes int message) {
        if (binding == null) {
            return;
        }
        Snackbar.make(binding.getRoot(), getString(message), Snackbar.LENGTH_SHORT)
                .setBackgroundTint(ContextCompat.getColor(requireContext(), R.color.surface2))
                .setTextColor(ContextCompat.getColor(requireContext(), R.color.textPrimary))
                .show();
    }
}
