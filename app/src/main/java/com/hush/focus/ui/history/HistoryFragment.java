package com.hush.focus.ui.history;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.hush.focus.R;
import com.hush.focus.data.local.Session;
import com.hush.focus.databinding.FragmentHistoryBinding;
import com.hush.focus.share.ShareText;
import com.hush.focus.ui.design.Formats;

import java.util.ArrayList;
import java.util.List;

/**
 * Fragment that presents the history screen.
 */
public class HistoryFragment extends Fragment {

    private FragmentHistoryBinding binding;
    private HistoryViewModel viewModel;
    private HistoryAdapter adapter;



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
        binding = FragmentHistoryBinding.inflate(inflater, container, false);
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
        viewModel = new ViewModelProvider(this).get(HistoryViewModel.class);
        adapter = new HistoryAdapter(this::openSession);
        binding.sessionsList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.sessionsList.setAdapter(adapter);
        binding.sessionsList.setItemAnimator(null);
        binding.emptyText.setText(getString(R.string.history_empty_title)
                + " " + getString(R.string.history_empty_body));
        binding.shareButton.setOnClickListener(v -> shareWeek());

        getChildFragmentManager().setFragmentResultListener(
                SessionDetailSheet.REQUEST_KEY,
                getViewLifecycleOwner(),
                (requestKey, bundle) -> viewModel.refreshPickups()
        );

        viewModel.getUiState().observe(getViewLifecycleOwner(), this::render);
    }



    /**
     * Renders the current state to the view.
     *
     * @param state state to render
     */
    private void render(HistoryUiState state) {
        if (!state.isLoaded()) {
            return;
        }

        boolean hasSessions = !state.getSessions().isEmpty();
        binding.contentGroup.setVisibility(hasSessions ? View.VISIBLE : View.GONE);
        binding.emptyText.setVisibility(hasSessions ? View.GONE : View.VISIBLE);
        if (!hasSessions) {
            adapter.submitList(new ArrayList<>());
            return;
        }

        binding.weekMinutes.setText(getString(R.string.history_week_minutes, state.getWeekMinutes()));
        String sessionLabel = getResources().getQuantityString(
                R.plurals.history_week_sessions,
                state.getWeekSessionCount(),
                state.getWeekSessionCount()
        );
        binding.weekCaption.setText(getString(
                R.string.history_week_caption_format,
                sessionLabel,
                ShareText.formatFocused(state.getWeekFocusSec())
        ));
        binding.weekBars.setData(state.getWeekBars());
        binding.heatmap.setCounts(state.getPickupsByHour());
        binding.recordLongestValue.setText(
                Formats.durationMinutes(state.getLongestSessionSec())
        );
        binding.recordStreakValue.setText(getResources().getQuantityString(
                R.plurals.history_days_value,
                state.getBestStreak(),
                state.getBestStreak()
        ));
        binding.recordScoreValue.setText(getString(
                R.string.history_score,
                state.getBestScore()
        ));

        List<HistoryRow> rows = new ArrayList<>();
        for (Session session : state.getSessions()) {
            String soundName = session.soundId != null
                    ? state.getSoundNames().get(session.soundId)
                    : null;
            rows.add(new HistoryRow(session, soundName));
        }
        adapter.submitList(rows);
    }



    /**
     * Shares week.
     */
    private void shareWeek() {
        HistoryUiState state = viewModel.getUiState().getValue();
        if (state == null) {
            return;
        }
        ShareText.shareWeek(requireContext(), state.getSessions(), state.getBestStreak());
    }



    /**
     * Resumes the screen and refreshes its state.
     */
    @Override
    public void onResume() {
        super.onResume();
        viewModel.refreshPickups();
    }



    /**
     * Opens session.
     *
     * @param sessionId the session id
     */
    private void openSession(long sessionId) {
        FragmentManager manager = getChildFragmentManager();
        if (manager.isStateSaved()) {
            return;
        }
        if (manager.findFragmentByTag(SessionDetailSheet.TAG) == null) {
            SessionDetailSheet.newInstance(sessionId)
                    .show(manager, SessionDetailSheet.TAG);
        }
    }



    /**
     * Releases view references when the view is destroyed.
     */
    @Override
    public void onDestroyView() {
        if (binding != null) {
            binding.sessionsList.setAdapter(null);
        }
        binding = null;
        super.onDestroyView();
    }
}
