package com.hush.focus.ui.history.javaport;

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
import com.hush.focus.data.local.javaport.Session;
import com.hush.focus.databinding.FragmentHistoryJavaBinding;
import com.hush.focus.share.javaport.ShareText;
import com.hush.focus.ui.design.javaport.Formats;

import java.util.ArrayList;
import java.util.List;

/** Java port of HistoryFragment. */
public class JavaHistoryFragment extends Fragment {

    private FragmentHistoryJavaBinding binding;
    private JavaHistoryViewModel viewModel;
    private JavaHistoryAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentHistoryJavaBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(JavaHistoryViewModel.class);
        adapter = new JavaHistoryAdapter(this::openSession);
        binding.sessionsList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.sessionsList.setAdapter(adapter);
        binding.sessionsList.setItemAnimator(null);
        binding.emptyText.setText(getString(R.string.history_empty_title)
                + " " + getString(R.string.history_empty_body));
        binding.shareButton.setOnClickListener(v -> shareWeek());

        getChildFragmentManager().setFragmentResultListener(
                JavaSessionDetailSheet.REQUEST_KEY,
                getViewLifecycleOwner(),
                (requestKey, bundle) -> viewModel.refreshPickups()
        );

        viewModel.getUiState().observe(getViewLifecycleOwner(), this::render);
    }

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

    private void shareWeek() {
        HistoryUiState state = viewModel.getUiState().getValue();
        if (state == null) {
            return;
        }
        ShareText.shareWeek(requireContext(), state.getSessions(), state.getBestStreak());
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.refreshPickups();
    }

    private void openSession(long sessionId) {
        FragmentManager manager = getChildFragmentManager();
        if (manager.isStateSaved()) {
            return;
        }
        if (manager.findFragmentByTag(JavaSessionDetailSheet.TAG) == null) {
            JavaSessionDetailSheet.newInstance(sessionId)
                    .show(manager, JavaSessionDetailSheet.TAG);
        }
    }

    @Override
    public void onDestroyView() {
        if (binding != null) {
            binding.sessionsList.setAdapter(null);
        }
        binding = null;
        super.onDestroyView();
    }
}
