package com.hush.focus.ui.profile;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.snackbar.Snackbar;
import com.hush.focus.BuildConfig;
import com.hush.focus.R;
import com.hush.focus.app.AppContainer;
import com.hush.focus.data.local.AppSettings;
import com.hush.focus.data.local.Preset;
import com.hush.focus.data.repo.AchievementCatalog;
import com.hush.focus.data.repo.ClaimResult;
import com.hush.focus.data.repo.SpotifyRepository;
import com.hush.focus.data.spotify.SpotifyState;
import com.hush.focus.databinding.FragmentProfileBinding;
import com.hush.focus.share.ShareText;
import com.hush.focus.ui.design.Dimensions;
import com.hush.focus.ui.design.HushSheets;
import com.hush.focus.ui.design.HushSwitch;
import com.hush.focus.ui.design.SpotifySheet;
import com.hush.focus.ui.design.SquircleButton;
import com.hush.focus.ui.design.SquircleFrameLayout;
import com.hush.focus.ui.login.LoginActivity;

import java.util.ArrayList;
import java.util.List;

/**
 * Fragment that presents the profile screen.
 */
public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private ProfileViewModel viewModel;

    private AchievementAdapter achievementAdapter;
    private PresetAdapter presetAdapter;
    private List<QuestRowViews> questRows;
    private boolean bindingSettings = false;
    private int latestLevel = 1;
    private SpotifyState spotifyState = new SpotifyState(true);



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
        binding = FragmentProfileBinding.inflate(inflater, container, false);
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
        viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);

        setupAchievements();
        setupPresets();
        setupQuestRows();
        setupSettings();

        binding.profileSignIn.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), LoginActivity.class)));
        binding.presetAdd.setOnClickListener(v -> showPresetDialog(null));
        binding.levelRing.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        binding.appVersion.setText(getString(
                R.string.profile_screen_version,
                BuildConfig.VERSION_NAME
        ));

        viewModel.getUiState().observe(getViewLifecycleOwner(), this::render);
        viewModel.getEvents().observe(getViewLifecycleOwner(), event -> {
            if (event != null) {
                handleEvent(event);
                viewModel.clearEvent();
            }
        });
        AppContainer.get(requireContext()).getSpotifyRepository().getState()
                .observe(getViewLifecycleOwner(), state -> {
                    spotifyState = state;
                    updateSpotifyRow();
                });
    }



    /**
     * Releases view references when the view is destroyed.
     */
    @Override
    public void onDestroyView() {
        if (binding != null) {
            binding.achievementsRecycler.setAdapter(null);
            binding.presetsRecycler.setAdapter(null);
        }
        binding = null;
        super.onDestroyView();
    }



    /**
     * Sets up achievements.
     */
    private void setupAchievements() {
        achievementAdapter = new AchievementAdapter(item -> {
            int descriptionRes = AchievementCatalog.descriptionRes(item.getId());
            if (descriptionRes != 0) {
                Snackbar.make(
                        binding.getRoot(),
                        getString(descriptionRes),
                        Snackbar.LENGTH_LONG
                ).show();
            }
        });
        binding.achievementsRecycler.setLayoutManager(new GridLayoutManager(requireContext(), 3));
        binding.achievementsRecycler.setAdapter(achievementAdapter);
        binding.achievementsRecycler.setNestedScrollingEnabled(false);
    }



    /**
     * Sets up presets.
     */
    private void setupPresets() {
        presetAdapter = new PresetAdapter(
                this::showPresetDialog,
                this::confirmDeletePreset
        );
        binding.presetsRecycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.presetsRecycler.setAdapter(presetAdapter);
        binding.presetsRecycler.setNestedScrollingEnabled(false);
    }



    /**
     * Sets up quest rows.
     */
    private void setupQuestRows() {
        questRows = new ArrayList<>();
        questRows.add(new QuestRowViews(
                binding.questRow1,
                binding.questTitle1,
                binding.questDescription1,
                binding.questProgress1,
                binding.questReward1,
                binding.questClaim1,
                binding.questClaimed1
        ));
        questRows.add(new QuestRowViews(
                binding.questRow2,
                binding.questTitle2,
                binding.questDescription2,
                binding.questProgress2,
                binding.questReward2,
                binding.questClaim2,
                binding.questClaimed2
        ));
        questRows.add(new QuestRowViews(
                binding.questRow3,
                binding.questTitle3,
                binding.questDescription3,
                binding.questProgress3,
                binding.questReward3,
                binding.questClaim3,
                binding.questClaimed3
        ));
    }



    /**
     * Sets up settings.
     */
    private void setupSettings() {
        binding.strictSwitch.setOnCheckedChangeListener((control, checked) -> {
            if (!bindingSettings) {
                viewModel.setStrictDefault(checked);
            }
        });
        binding.hapticsSwitch.setOnCheckedChangeListener((control, checked) -> {
            if (!bindingSettings) {
                viewModel.setHaptics(checked);
            }
        });
        binding.soundSwitch.setOnCheckedChangeListener((control, checked) -> {
            if (!bindingSettings) {
                viewModel.setSoundOnStart(checked);
            }
        });
        binding.strictRow.setOnClickListener(v -> binding.strictSwitch.toggle());
        binding.hapticsRow.setOnClickListener(v -> binding.hapticsSwitch.toggle());
        binding.soundRow.setOnClickListener(v -> binding.soundSwitch.toggle());
        binding.spotifyRow.setOnClickListener(v ->
                SpotifySheet.show(requireActivity(), latestLevel));
        binding.graceRow.setOnClickListener(v -> showGraceDialog());
        binding.shareWeekRow.setOnClickListener(v -> shareWeek());
        binding.signOutRow.setOnClickListener(v -> confirmSignOut());
    }



    /**
     * Renders the current state to the view.
     *
     * @param state state to render
     */
    private void render(ProfileUiState state) {
        latestLevel = state.getLevel();
        updateSpotifyRow();
        binding.profileDisplayName.setText(
                state.getDisplayName() != null
                        ? state.getDisplayName()
                        : getString(R.string.profile_guest)
        );
        binding.profileSignIn.setVisibility(state.isGuest() ? View.VISIBLE : View.GONE);

        binding.levelRing.setProgress(state.getLevelFraction());
        binding.levelTitle.setText(getString(R.string.profile_level, state.getLevel()));
        binding.xpProgress.setText(getString(
                R.string.profile_xp_progress,
                state.getXpIntoLevel(),
                state.getXpForLevel()
        ));
        binding.xpToNext.setText(getString(
                R.string.profile_xp_to_next,
                state.getXpToNextLevel(),
                state.getNextLevel()
        ));
        binding.statStreak.setText(getString(R.string.profile_streak_days, state.getStreak()));
        binding.statFreezes.setText(getString(R.string.profile_freezes_value, state.getFreezes()));
        binding.statTokens.setText(getString(R.string.profile_tokens_value, state.getTokens()));
        binding.statSessions.setText(getString(
                R.string.profile_screen_stat_value,
                state.getSessions()
        ));

        binding.achievementCount.setText(getString(
                R.string.profile_achievements_count,
                state.getUnlockedAchievements(),
                state.getTotalAchievements()
        ));
        achievementAdapter.submitList(state.getAchievements());

        renderQuests(state.getQuests());

        presetAdapter.submitList(state.getPresets());
        binding.presetsEmpty.setVisibility(state.getPresets().isEmpty()
                ? View.VISIBLE
                : View.GONE);
        binding.presetsRecycler.setVisibility(state.getPresets().isEmpty()
                ? View.GONE
                : View.VISIBLE);

        renderSettings(state.getSettings());
    }



    /**
     * Renders quests.
     *
     * @param quests the quests collection
     */
    private void renderQuests(List<QuestItem> quests) {
        binding.questsEmpty.setVisibility(quests.isEmpty() ? View.VISIBLE : View.GONE);
        for (int index = 0; index < questRows.size(); index++) {
            QuestRowViews views = questRows.get(index);
            QuestItem quest = index < quests.size() ? quests.get(index) : null;
            int[] copy = quest != null ? questCopy(quest.getType()) : null;
            if (quest == null || copy == null) {
                views.row.setVisibility(View.GONE);
                continue;
            }

            views.row.setVisibility(View.VISIBLE);
            views.title.setText(copy[0]);
            views.description.setText(copy[1]);
            views.progress.setText(getString(
                    R.string.profile_quest_progress,
                    quest.getProgress(),
                    quest.getTarget()
            ));
            views.reward.setText(getString(R.string.quest_reward, quest.getXpReward()));
            views.claim.setVisibility(quest.isClaimable() ? View.VISIBLE : View.GONE);
            views.claimed.setVisibility(quest.isClaimed() ? View.VISIBLE : View.GONE);
            views.claim.setOnClickListener(v -> viewModel.claimQuest(quest.getId()));
        }
    }



    /**
     * Updates spotify row.
     */
    private void updateSpotifyRow() {
        if (binding == null) {
            return;
        }
        boolean locked = latestLevel < SpotifyRepository.UNLOCK_LEVEL;
        if (locked) {
            binding.spotifyValue.setText(getString(
                    R.string.spotify_value_locked,
                    SpotifyRepository.UNLOCK_LEVEL
            ));
        } else if (spotifyState.isConnected()) {
            binding.spotifyValue.setText(R.string.spotify_value_connected);
        } else {
            binding.spotifyValue.setText(R.string.spotify_value_off);
        }
    }



    /**
     * Renders settings.
     *
     * @param settings the settings
     */
    private void renderSettings(AppSettings settings) {
        bindingSettings = true;
        binding.strictSwitch.setChecked(settings.isDefaultStrict());
        binding.hapticsSwitch.setChecked(settings.isHaptics());
        binding.soundSwitch.setChecked(settings.isSoundOnStart());
        bindingSettings = false;

        binding.graceValue.setText(getString(
                R.string.profile_setting_grace_value,
                settings.getGraceSec()
        ));
    }



    /**
     * Handles event.
     *
     * @param event the event
     */
    private void handleEvent(ProfileEvent event) {
        if (event instanceof ProfileEvent.QuestClaimed) {
            showClaimResult(((ProfileEvent.QuestClaimed) event).result());
        } else if (event instanceof ProfileEvent.SignedOut) {
            Intent intent = new Intent(requireContext(), LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
        }
    }



    /**
     * Shows claim result.
     *
     * @param result operation result
     */
    private void showClaimResult(ClaimResult result) {
        String message = result.isLeveledUp()
                ? getString(
                R.string.profile_screen_claim_level_up,
                result.getXp(),
                result.getNewLevel()
        )
                : getString(R.string.quest_reward, result.getXp());
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_SHORT).show();
    }



    /**
     * Shows grace dialog.
     */
    private void showGraceDialog() {
        int[] options = {5, 10, 15, 20};
        ProfileUiState state = viewModel.getUiState().getValue();
        int current = state != null ? state.getSettings().getGraceSec() : 10;
        List<HushSheets.Action> actions = new ArrayList<>();
        for (final int seconds : options) {
            actions.add(new HushSheets.Action(
                    getString(R.string.profile_setting_grace_value, seconds),
                    false,
                    seconds == current,
                    () -> viewModel.setGraceSec(seconds)
            ));
        }
        HushSheets.showActions(
                requireContext(),
                getString(R.string.profile_setting_grace),
                null,
                actions,
                null,
                null
        );
    }



    /**
     * Shares week.
     */
    private void shareWeek() {
        ProfileUiState state = viewModel.getUiState().getValue();
        if (state == null) {
            return;
        }
        ShareText.shareWeek(
                requireContext(),
                state.getCompletedSessions(),
                state.getBestStreak()
        );
    }



    /**
     * Shows preset dialog.
     *
     * @param preset the preset
     */
    private void showPresetDialog(@Nullable final Preset preset) {
        final android.content.Context context = requireContext();
        final EditText nameInput = field(
                context,
                getString(R.string.profile_preset_name),
                preset != null ? preset.name : "",
                false
        );
        final EditText minutesInput = field(
                context,
                getString(R.string.profile_preset_minutes),
                String.valueOf(preset != null ? preset.minutes : 25),
                true
        );
        final HushSwitch strictSwitch = new HushSwitch(context);
        strictSwitch.setChecked(preset != null && preset.strict);

        LinearLayout strictRow = new LinearLayout(context);
        strictRow.setOrientation(LinearLayout.HORIZONTAL);
        strictRow.setGravity(Gravity.CENTER_VERTICAL);
        strictRow.setPadding(
                (int) Dimensions.dp(context, 16f),
                0,
                (int) Dimensions.dp(context, 16f),
                0
        );
        strictRow.setMinimumHeight((int) Dimensions.dp(context, 52f));
        TextView strictLabel = new TextView(context);
        strictLabel.setText(getString(R.string.profile_preset_strict));
        strictLabel.setTextColor(ContextCompat.getColor(context, R.color.textPrimary));
        strictLabel.setTextSize(16f);
        strictLabel.setTypeface(ResourcesCompat.getFont(context, R.font.inter_regular));
        strictLabel.setLayoutParams(new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
        ));
        strictRow.addView(strictLabel);
        strictRow.addView(strictSwitch);
        strictRow.setBackground(ContextCompat.getDrawable(context, R.drawable.bg_row_press));
        strictRow.setClickable(true);
        strictRow.setOnClickListener(v -> strictSwitch.toggle());

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(
                (int) Dimensions.dp(context, 20f),
                0,
                (int) Dimensions.dp(context, 20f),
                0
        );
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (int) Dimensions.dp(context, 54f)
        );
        nameParams.topMargin = (int) Dimensions.dp(context, 16f);
        content.addView((View) nameInput.getTag(), nameParams);
        LinearLayout.LayoutParams minutesParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (int) Dimensions.dp(context, 54f)
        );
        minutesParams.topMargin = (int) Dimensions.dp(context, 8f);
        content.addView((View) minutesInput.getTag(), minutesParams);
        LinearLayout.LayoutParams strictParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        strictParams.topMargin = (int) Dimensions.dp(context, 6f);
        content.addView(strictRow, strictParams);

        HushSheets.showCustom(
                context,
                getString(preset == null ? R.string.profile_preset_new : R.string.profile_preset_edit),
                null,
                content,
                getString(R.string.action_save),
                false,
                () -> {
                    String name = nameInput.getText() != null
                            ? nameInput.getText().toString().trim()
                            : "";
                    Integer minutes = parseInt(minutesInput.getText() != null
                            ? minutesInput.getText().toString().trim()
                            : "");
                    if (name.trim().isEmpty() || minutes == null
                            || minutes < 1 || minutes > 180) {
                        Toast.makeText(
                                context,
                                R.string.profile_preset_invalid,
                                Toast.LENGTH_SHORT
                        ).show();
                        return false;
                    }
                    Preset edited = new Preset();
                    edited.id = preset != null ? preset.id : 0L;
                    edited.name = name;
                    edited.minutes = minutes;
                    edited.soundId = preset != null ? preset.soundId : null;
                    edited.strict = strictSwitch.isChecked();
                    viewModel.savePreset(edited);
                    return true;
                }
        );
    }



    /**
     * Reads the trimmed text of a form field.
     *
     * @param context application context
     * @param hint the hint
     * @param initial the initial
     * @param numeric the numeric
     * @return the resulting value
     */
    private EditText field(
            android.content.Context context,
            String hint,
            String initial,
            boolean numeric
    ) {
        EditText input = new EditText(context);
        input.setBackground(null);
        input.setHint(hint);
        input.setText(initial);
        input.setTextColor(ContextCompat.getColor(context, R.color.textPrimary));
        input.setHintTextColor(ContextCompat.getColor(context, R.color.textTertiary));
        input.setPadding(
                (int) Dimensions.dp(context, 16f),
                0,
                (int) Dimensions.dp(context, 16f),
                0
        );
        input.setTextSize(17f);
        input.setTypeface(ResourcesCompat.getFont(context, R.font.inter_regular));
        input.setInputType(numeric
                ? InputType.TYPE_CLASS_NUMBER
                : InputType.TYPE_CLASS_TEXT);
        input.setSingleLine(true);
        input.setImeOptions(numeric
                ? EditorInfo.IME_ACTION_DONE
                : EditorInfo.IME_ACTION_NEXT);

        SquircleFrameLayout wrapper = new SquircleFrameLayout(context);
        wrapper.setFillColor(ContextCompat.getColor(context, R.color.surface2));
        wrapper.setStrokeColor(ContextCompat.getColor(context, R.color.transparent));
        wrapper.setStrokeWidthDp(0f);
        wrapper.setCornerRadiusDp(14f);
        wrapper.addView(input, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
        ));
        wrapper.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (int) Dimensions.dp(context, 54f)
        ));
        input.setTag(wrapper);
        return input;
    }

    @Nullable
    private static Integer parseInt(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException error) {
            return null;
        }
    }



    /**
     * Confirm delete preset.
     *
     * @param preset the preset
     */
    private void confirmDeletePreset(final Preset preset) {
        HushSheets.confirm(
                requireContext(),
                getString(R.string.profile_preset_delete_title),
                getString(R.string.profile_preset_delete_message),
                getString(R.string.action_delete),
                true,
                null,
                () -> viewModel.deletePreset(preset),
                null
        );
    }



    /**
     * Confirm sign out.
     */
    private void confirmSignOut() {
        HushSheets.confirm(
                requireContext(),
                getString(R.string.profile_sign_out_title),
                getString(R.string.profile_sign_out_message),
                getString(R.string.profile_sign_out_confirm),
                true,
                null,
                () -> viewModel.signOut(),
                null
        );
    }



    /**
     * Quest copy.
     *
     * @param type the type
     * @return the resulting value
     */
    @Nullable
    private static int[] questCopy(String type) {
        switch (type) {
            case "complete_sessions":
                return new int[]{
                        R.string.quest_complete_sessions_title,
                        R.string.quest_complete_sessions_desc
                };
            case "try_new_sound":
                return new int[]{
                        R.string.quest_try_new_sound_title,
                        R.string.quest_try_new_sound_desc
                };
            case "low_strikes":
                return new int[]{
                        R.string.quest_low_strikes_title,
                        R.string.quest_low_strikes_desc
                };
            default:
                return null;
        }
    }



    /**
     * Groups the views in one quest row.
     */
    private static final class QuestRowViews {

        private final View row;
        private final TextView title;
        private final TextView description;
        private final TextView progress;
        private final TextView reward;
        private final SquircleButton claim;
        private final View claimed;



        /**
         * Creates a new QuestRowViews instance.
         *
         * @param row the row
         * @param title display title
         * @param description the description
         * @param progress the progress
         * @param reward the reward
         * @param claim the claim
         * @param claimed the claimed
         */
        private QuestRowViews(
                View row,
                TextView title,
                TextView description,
                TextView progress,
                TextView reward,
                SquircleButton claim,
                View claimed
        ) {
            this.row = row;
            this.title = title;
            this.description = description;
            this.progress = progress;
            this.reward = reward;
            this.claim = claim;
            this.claimed = claimed;
        }
    }
}
