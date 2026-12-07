package com.hush.focus.ui.sounds.javaport;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.FragmentNavigator;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.snackbar.Snackbar;
import com.hush.focus.R;
import com.hush.focus.app.javaport.JavaAppContainer;
import com.hush.focus.data.local.javaport.Sound;
import com.hush.focus.data.spotify.javaport.SpotifyState;
import com.hush.focus.databinding.FragmentSoundsJavaBinding;
import com.hush.focus.ui.design.javaport.Dimensions;
import com.hush.focus.ui.design.javaport.SpotifySheet;
import com.hush.focus.ui.design.javaport.SquircleTextView;

import java.util.LinkedHashMap;
import java.util.Map;

/** Java port of SoundsFragment. */
public class JavaSoundsFragment extends Fragment {

    private FragmentSoundsJavaBinding binding;
    private JavaSoundsViewModel viewModel;
    private JavaSoundsAdapter adapter;

    private Map<SoundsViewModelFilter, SquircleTextView> chipViews = new LinkedHashMap<>();
    private String shownSyncError = null;
    private boolean navigatingToDetail = false;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentSoundsJavaBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(JavaSoundsViewModel.class);
        adapter = new JavaSoundsAdapter(this::openDetail, sound -> viewModel.togglePreview(sound));
        setupChips();
        setupList();
        setupRefresh();
        setupSpotifyBanner();
        observeState();
    }

    @Override
    public void onResume() {
        super.onResume();
        navigatingToDetail = false;
    }

    @Override
    public void onDestroyView() {
        if (binding != null) {
            binding.soundsList.setAdapter(null);
        }
        binding = null;
        chipViews = new LinkedHashMap<>();
        super.onDestroyView();
    }

    private void setupList() {
        binding.soundsList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.soundsList.setAdapter(adapter);
    }

    private void setupSpotifyBanner() {
        binding.spotifyBanner.setOnClickListener(v ->
                SpotifySheet.show(requireActivity(), viewModel.getUiStateValue().getPlayerLevel()));
        JavaAppContainer.get(requireContext()).getSpotifyRepository().getState()
                .observe(getViewLifecycleOwner(), state -> {
                    boolean active = state.isConnected()
                            && state.isEnabled()
                            && state.getSelectedUri() != null;
                    binding.spotifyBanner.setVisibility(active ? View.VISIBLE : View.GONE);
                    if (active) {
                        binding.spotifyBannerPlaylist.setText(
                                state.getSelectedName() != null
                                        ? state.getSelectedName()
                                        : getString(R.string.spotify_label)
                        );
                    }
                });
    }

    private void setupRefresh() {
        binding.swipeRefresh.setColorSchemeResources(R.color.accent);
        binding.swipeRefresh.setProgressBackgroundColorSchemeResource(R.color.bg);
        binding.swipeRefresh.setOnRefreshListener(() -> viewModel.refresh());
    }

    private void setupChips() {
        android.content.Context context = requireContext();
        Map<SoundsViewModelFilter, SquircleTextView> views = new LinkedHashMap<>();
        for (final SoundsViewModelFilter filter : SoundsViewModelFilter.values()) {
            SquircleTextView chip = new SquircleTextView(context);
            TextViewCompat.setTextAppearance(chip, R.style.TextAppearance_Hush_Footnote);
            chip.setText(getString(labelFor(filter)));
            chip.setGravity(Gravity.CENTER);
            chip.setMinHeight((int) Dimensions.dp(context, 32f));
            chip.setPadding(
                    (int) Dimensions.dp(context, 12f),
                    0,
                    (int) Dimensions.dp(context, 12f),
                    0
            );
            chip.setCornerRadiusDp(16f);
            chip.setStrokeWidthDp(0f);
            chip.setClickable(true);
            chip.setFocusable(true);
            chip.setOnClickListener(v -> {
                viewModel.setFilter(filter);
                binding.soundsList.scrollToPosition(0);
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            params.setMarginEnd((int) Dimensions.dp(context, 4f));
            binding.chipsContainer.addView(chip, params);
            views.put(filter, chip);
        }
        chipViews = views;
        renderChips(viewModel.getUiStateValue().getFilter());
    }

    private void observeState() {
        viewModel.getUiState().observe(getViewLifecycleOwner(), this::render);
    }

    private void render(SoundsUiState state) {
        if (!java.util.Objects.equals(state.getSyncError(), shownSyncError)) {
            if (state.getSyncError() != null) {
                showMessage(R.string.sounds_sync_failed);
            }
            shownSyncError = state.getSyncError();
        }

        binding.lastUpdated.setText(lastUpdatedLabel(state.getLastUpdated()));
        binding.offlinePill.setVisibility(state.isOnline() ? View.GONE : View.VISIBLE);
        binding.swipeRefresh.setEnabled(!state.isInitialLoading());
        binding.swipeRefresh.setRefreshing(state.isRefreshing() && !state.isInitialLoading());
        binding.skeleton.getRoot().setVisibility(state.isInitialLoading()
                ? View.VISIBLE
                : View.GONE);
        binding.soundsList.setVisibility(state.isInitialLoading() ? View.GONE : View.VISIBLE);

        boolean empty = !state.isInitialLoading() && state.getSounds().isEmpty();
        binding.emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) {
            boolean favourites = state.getFilter() == SoundsViewModelFilter.FAVOURITES;
            binding.emptyTitle.setText(favourites
                    ? R.string.sounds_favorites_empty_title
                    : R.string.sounds_empty_title);
            binding.emptyBody.setText(favourites
                    ? R.string.sounds_favorites_empty_body
                    : R.string.sounds_empty_body);
        }

        renderChips(state.getFilter());
        adapter.setPlayerLevel(state.getPlayerLevel());
        adapter.setPreviewState(state.getPreviewPlayingId(), state.isPreviewIsPlaying());
        adapter.submitList(state.getSounds());
    }

    private void renderChips(SoundsViewModelFilter selected) {
        for (Map.Entry<SoundsViewModelFilter, SquircleTextView> entry : chipViews.entrySet()) {
            boolean isSelected = entry.getKey() == selected;
            SquircleTextView chip = entry.getValue();
            chip.setFillColor(color(isSelected ? R.color.textPrimary : R.color.transparent));
            chip.setStrokeColor(color(R.color.transparent));
            chip.setTextColor(color(isSelected ? R.color.bg : R.color.textSecondary));
            chip.setSelected(isSelected);
        }
    }

    private void openDetail(Sound sound, View waveformView) {
        if (navigatingToDetail) {
            return;
        }
        navigatingToDetail = true;
        FragmentNavigator.Extras extras = new FragmentNavigator.Extras.Builder()
                .addSharedElement(waveformView, "wave_" + sound.id)
                .build();
        Bundle args = new Bundle();
        args.putLong("soundId", sound.id);
        NavHostFragment.findNavController(this).navigate(
                R.id.action_sounds_to_detail,
                args,
                null,
                extras
        );
    }

    private String lastUpdatedLabel(@Nullable Long epochMillis) {
        if (epochMillis == null || epochMillis <= 0L) {
            return getString(R.string.offline_last_updated, getString(R.string.offline_now));
        }
        long elapsedMinutes = Math.max(System.currentTimeMillis() - epochMillis, 0L) / 60_000L;
        String relative;
        if (elapsedMinutes < 1L) {
            relative = getString(R.string.offline_now);
        } else if (elapsedMinutes < 60L) {
            relative = getString(R.string.offline_minutes_ago, (int) elapsedMinutes);
        } else if (elapsedMinutes < 60L * 24L) {
            relative = getString(R.string.offline_hours_ago, (int) (elapsedMinutes / 60L));
        } else {
            relative = getString(R.string.offline_days_ago, (int) (elapsedMinutes / (60L * 24L)));
        }
        return getString(R.string.offline_last_updated, relative);
    }

    private void showMessage(@StringRes int message) {
        if (binding == null) {
            return;
        }
        Snackbar.make(binding.getRoot(), getString(message), Snackbar.LENGTH_SHORT)
                .setBackgroundTint(color(R.color.surface2))
                .setTextColor(color(R.color.textPrimary))
                .show();
    }

    private int color(@ColorRes int id) {
        return ContextCompat.getColor(requireContext(), id);
    }

    @StringRes
    private static int labelFor(SoundsViewModelFilter filter) {
        switch (filter) {
            case NATURE:
                return R.string.sounds_filter_nature;
            case URBAN:
                return R.string.sounds_filter_urban;
            case NOISE:
                return R.string.sounds_filter_noise;
            case FAVOURITES:
                return R.string.sounds_filter_favorites;
            case ALL:
            default:
                return R.string.sounds_filter_all;
        }
    }
}
