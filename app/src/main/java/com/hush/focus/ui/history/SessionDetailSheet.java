package com.hush.focus.ui.history;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.hush.focus.R;
import com.hush.focus.data.local.Pickup;
import com.hush.focus.data.local.Session;
import com.hush.focus.databinding.BottomSheetSessionBinding;
import com.hush.focus.ui.design.Formats;
import com.hush.focus.ui.design.HushSheets;
import com.hush.focus.ui.design.ViewExtensions;

import java.util.ArrayList;
import java.util.List;

/**
 * Bottom sheet for session detail.
 */
public class SessionDetailSheet extends BottomSheetDialogFragment {

    public static final String TAG = "SessionDetailSheet";
    public static final String REQUEST_KEY = "history_refresh";

    private static final String ARG_SESSION_ID = "session_id";



    /**
     * New instance.
     *
     * @param sessionId the session id
     * @return the resulting value
     */
    public static SessionDetailSheet newInstance(long sessionId) {
        SessionDetailSheet sheet = new SessionDetailSheet();
        Bundle args = new Bundle();
        args.putLong(ARG_SESSION_ID, sessionId);
        sheet.setArguments(args);
        return sheet;
    }

    private BottomSheetSessionBinding binding;
    private SessionSheetViewModel viewModel;

    private long sessionId = -1L;
    private boolean noteInitialized = false;
    private boolean pickupsInitialized = false;
    private List<Pickup> lastPickups = new ArrayList<>();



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
        binding = BottomSheetSessionBinding.inflate(inflater, container, false);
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
        sessionId = getArguments() != null
                ? getArguments().getLong(ARG_SESSION_ID, -1L)
                : -1L;
        if (sessionId <= 0L) {
            dismissAllowingStateLoss();
            return;
        }

        viewModel = new androidx.lifecycle.ViewModelProvider(this)
                .get(SessionSheetViewModel.class);
        noteInitialized = false;
        pickupsInitialized = false;
        lastPickups = new ArrayList<>();

        viewModel.load(sessionId);
        binding.saveNoteButton.setOnClickListener(v -> saveNote());
        binding.deleteButton.setOnClickListener(v -> confirmDelete());

        viewModel.getUiState().observe(getViewLifecycleOwner(), this::render);
    }



    /**
     * Renders the current state to the view.
     *
     * @param state state to render
     */
    private void render(SessionDetailUiState state) {
        Session session = state.getSession();
        if (session == null) {
            return;
        }
        android.content.Context context = requireContext();

        binding.sheetDate.setText(Formats.dateTime(session.startedAt));
        binding.sheetSound.setText(state.getSoundName() != null ? state.getSoundName() : "");
        binding.sheetSound.setVisibility(state.getSoundName() != null
                && !state.getSoundName().trim().isEmpty() ? View.VISIBLE : View.GONE);
        binding.sheetStatus.setText(getString(session.completed
                ? R.string.history_status_completed
                : R.string.history_status_incomplete));
        binding.sheetStatus.setTextColor(ContextCompat.getColor(
                context,
                session.completed ? R.color.accent : R.color.alert
        ));
        binding.strictBadge.setVisibility(session.strict ? View.VISIBLE : View.GONE);
        binding.scoreValue.setText(getString(R.string.history_score, session.score));
        binding.metaDuration.setText(Formats.durationMinutes(session.faceDownSec));
        binding.metaStrikes.setText(session.strikes <= 0
                ? getString(R.string.timer_strikes_none)
                : getResources().getQuantityString(
                R.plurals.timer_strikes,
                session.strikes,
                session.strikes
        ));

        if (!noteInitialized) {
            binding.noteInput.setText(session.note != null ? session.note : "");
            noteInitialized = true;
        }

        if (!pickupsInitialized || !samePickups(state.getPickups(), lastPickups)) {
            pickupsInitialized = true;
            lastPickups = state.getPickups();
            renderPickups(state.getPickups());
        }
    }



    /**
     * Same pickups.
     *
     * @param a the a collection
     * @param b the b collection
     * @return true when the condition holds
     */
    private static boolean samePickups(List<Pickup> a, List<Pickup> b) {
        if (a == b) {
            return true;
        }
        if (a == null || b == null || a.size() != b.size()) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            Pickup left = a.get(i);
            Pickup right = b.get(i);
            if (left.timestamp != right.timestamp
                    || left.durationMs != right.durationMs
                    || left.wasStrike != right.wasStrike) {
                return false;
            }
        }
        return true;
    }



    /**
     * Renders pickups.
     *
     * @param pickups the pickups collection
     */
    private void renderPickups(List<Pickup> pickups) {
        binding.pickupsContainer.removeAllViews();
        binding.pickupsEmpty.setVisibility(pickups.isEmpty() ? View.VISIBLE : View.GONE);
        if (pickups.isEmpty()) {
            return;
        }

        android.content.Context context = requireContext();
        int rowPadding = getResources().getDimensionPixelSize(R.dimen.space_8);
        for (Pickup pickup : pickups) {
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));
            row.setPadding(0, rowPadding, 0, rowPadding);

            TextView time = new TextView(context);
            time.setLayoutParams(new LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
            ));
            TextViewCompat.setTextAppearance(time, R.style.TextAppearance_Hush_Subhead);
            time.setText(context.getString(
                    R.string.history_pickup,
                    Formats.hourMinute(pickup.timestamp)
            ));
            time.setMaxLines(1);
            time.setEllipsize(TextUtils.TruncateAt.END);

            String label = context.getString(pickup.wasStrike
                    ? R.string.history_pickup_strike
                    : R.string.history_pickup_return);
            TextView detail = new TextView(context);
            detail.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));
            TextViewCompat.setTextAppearance(detail, R.style.TextAppearance_Hush_Footnote);
            detail.setText(context.getString(
                    R.string.history_pickup_detail,
                    Math.max(pickup.durationMs / 1000L, 0L),
                    label
            ));
            detail.setGravity(Gravity.END);
            detail.setTextColor(ContextCompat.getColor(
                    context,
                    pickup.wasStrike ? R.color.alert : R.color.textTertiary
            ));

            row.addView(time);
            row.addView(detail);
            binding.pickupsContainer.addView(row);
        }
    }



    /**
     * Saves note.
     */
    private void saveNote() {
        String note = binding.noteInput.getText() != null
                ? binding.noteInput.getText().toString()
                : "";
        final android.content.Context appContext = requireContext().getApplicationContext();
        binding.noteInput.clearFocus();
        ViewExtensions.hideKeyboard(binding.noteInput);
        viewModel.saveNote(note, () ->
                Toast.makeText(appContext, R.string.history_session_saved, Toast.LENGTH_SHORT).show()
        );
    }



    /**
     * Confirm delete.
     */
    private void confirmDelete() {
        HushSheets.confirm(
                requireContext(),
                getString(R.string.history_delete_title),
                getString(R.string.history_delete_message),
                getString(R.string.action_delete),
                true,
                null,
                this::deleteSession,
                null
        );
    }



    /**
     * Deletes session.
     */
    private void deleteSession() {
        final android.content.Context appContext = requireContext().getApplicationContext();
        final FragmentManager manager = getParentFragmentManager();
        viewModel.delete(() -> {
            manager.setFragmentResult(REQUEST_KEY, new Bundle());
            Toast.makeText(
                    appContext,
                    R.string.history_session_deleted,
                    Toast.LENGTH_SHORT
            ).show();
            if (isAdded()) {
                dismissAllowingStateLoss();
            }
        });
    }



    /**
     * Releases view references when the view is destroyed.
     */
    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
