package com.hush.focus.ui.timer;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.hush.focus.R;
import com.hush.focus.app.AppContainer;
import com.hush.focus.data.local.Sound;
import com.hush.focus.databinding.BottomSheetSoundPickerBinding;
import com.hush.focus.databinding.ItemSoundPickerBinding;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Bottom sheet for sound picker.
 */
public class SoundPickerSheet extends BottomSheetDialogFragment {

    public static final String REQUEST_KEY = "sound_picker_result";
    public static final String KEY_SOUND_ID = "picked_sound_id";
    public static final String KEY_STRICT = "picked_strict";

    private BottomSheetSoundPickerBinding binding;
    private PickerAdapter adapter;



    /**
     * New instance.
     *
     * @param selectedSoundId the selected sound id
     * @param strict whether strict mode is enabled
     * @param level player level
     * @return the resulting value
     */
    public static SoundPickerSheet newInstance(
            @Nullable Long selectedSoundId,
            boolean strict,
            int level
    ) {
        SoundPickerSheet sheet = new SoundPickerSheet();
        Bundle args = new Bundle();
        args.putLong("selected_id", selectedSoundId != null ? selectedSoundId : -1L);
        args.putBoolean("strict", strict);
        args.putInt("level", level);
        sheet.setArguments(args);
        return sheet;
    }

    private long selectedId() {
        Bundle args = getArguments();
        return args != null ? args.getLong("selected_id", -1L) : -1L;
    }

    private int level() {
        Bundle args = getArguments();
        return args != null ? args.getInt("level", 1) : 1;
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
        binding = BottomSheetSoundPickerBinding.inflate(inflater, container, false);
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
        final int level = level();
        binding.strictSwitch.setChecked(getArguments() != null
                && getArguments().getBoolean("strict", false));
        binding.soundList.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new PickerAdapter(sound -> {
            if (sound.requiredLevel <= level && binding != null) {
                commit(sound.id, binding.strictSwitch.isChecked());
            }
        });
        binding.soundList.setAdapter(adapter);
        binding.soundList.setItemAnimator(null);
        adapter.setLevel(level);
        adapter.setSelected(selectedId());

        binding.strictSwitch.setOnCheckedChangeListener((control, checked) ->
                getParentFragmentManager().setFragmentResult(
                        REQUEST_KEY,
                        resultBundle(selectedId(), checked)
                )
        );

        AppContainer.get(requireContext()).getSoundRepository().getSounds()
                .observe(getViewLifecycleOwner(), sounds -> {
                    List<Sound> sorted = new ArrayList<>(sounds);
                    sorted.sort(Comparator
                            .comparing((Sound sound) -> sound.requiredLevel > level)
                            .thenComparing(sound -> sound.name != null ? sound.name : ""));
                    adapter.submitList(sorted);
                    binding.pickerEmpty.setVisibility(sounds.isEmpty() ? View.VISIBLE : View.GONE);
                    binding.soundList.setVisibility(sounds.isEmpty() ? View.GONE : View.VISIBLE);
                });
    }



    /**
     * Result bundle.
     *
     * @param soundId sound identifier
     * @param strict whether strict mode is enabled
     * @return the resulting value
     */
    private Bundle resultBundle(long soundId, boolean strict) {
        Bundle bundle = new Bundle();
        bundle.putLong(KEY_SOUND_ID, soundId);
        bundle.putBoolean(KEY_STRICT, strict);
        return bundle;
    }

    private void commit(long soundId, boolean strict) {
        getParentFragmentManager().setFragmentResult(REQUEST_KEY, resultBundle(soundId, strict));
        dismiss();
    }



    /**
     * Releases view references when the view is destroyed.
     */
    @Override
    public void onDestroyView() {
        if (binding != null) {
            binding.soundList.setAdapter(null);
        }
        adapter = null;
        binding = null;
        super.onDestroyView();
    }



    /**
     * Adapter that binds picker items to a RecyclerView.
     */
    private static final class PickerAdapter
            extends ListAdapter<Sound, PickerAdapter.ViewHolder> {



        /**
         * Callback for sound picker clicks.
         */
        interface OnSoundClick {



            /**
             * Handles click.
             *
             * @param sound sound data
             */
            void onClick(Sound sound);
        }

        private final OnSoundClick onClick;
        private long selected = -1L;
        private int unlockedLevel = 1;

        private PickerAdapter(OnSoundClick onClick) {
            super(DIFF);
            this.onClick = onClick;
        }

        private void setSelected(long id) {
            selected = id;
            notifyDataSetChanged();
        }

        private void setLevel(int level) {
            unlockedLevel = level;
            notifyDataSetChanged();
        }



        /**
         * Handles create view holder.
         *
         * @param parent parent view
         * @param viewType the view type
         * @return the resulting value
         */
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemSoundPickerBinding binding = ItemSoundPickerBinding.inflate(
                    LayoutInflater.from(parent.getContext()),
                    parent,
                    false
            );
            return new ViewHolder(binding, onClick);
        }



        /**
         * Handles bind view holder.
         *
         * @param holder the holder
         * @param position item position
         */
        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            holder.bind(getItem(position), selected, unlockedLevel);
        }



        /**
         * ViewHolder that holds views for view.
         */
        static final class ViewHolder extends RecyclerView.ViewHolder {

            private final ItemSoundPickerBinding binding;
            private final OnSoundClick onClick;



            /**
             * Creates a new ViewHolder instance.
             *
             * @param binding the binding
             * @param onClick the on click
             */
            private ViewHolder(ItemSoundPickerBinding binding, OnSoundClick onClick) {
                super(binding.getRoot());
                this.binding = binding;
                this.onClick = onClick;
            }



            /**
             * Binds the data to its view.
             *
             * @param sound sound data
             * @param selectedId the selected id
             * @param level player level
             */
            private void bind(final Sound sound, long selectedId, int level) {
                boolean locked = sound.requiredLevel > level;
                android.content.Context context = binding.getRoot().getContext();
                binding.pickerName.setText(sound.name);
                binding.pickerSub.setText(locked
                        ? context.getString(
                        R.string.sounds_tag_separator,
                        sound.category,
                        context.getString(R.string.timer_picker_locked, sound.requiredLevel)
                )
                        : context.getString(
                        R.string.sounds_tag_separator,
                        sound.category,
                        sound.groupTag
                ));
                binding.pickerCheck.setVisibility(
                        sound.id == selectedId && !locked ? View.VISIBLE : View.GONE
                );
                binding.pickerLock.setVisibility(locked ? View.VISIBLE : View.GONE);
                binding.getRoot().setAlpha(locked ? 0.4f : 1f);
                binding.getRoot().setClickable(!locked);
                binding.getRoot().setOnClickListener(v -> {
                    if (!locked) {
                        onClick.onClick(sound);
                    }
                });
                binding.getRoot().setContentDescription(locked
                        ? context.getString(R.string.a11y_locked, sound.requiredLevel)
                        : sound.name);
            }
        }

        private static final DiffUtil.ItemCallback<Sound> DIFF =
                new DiffUtil.ItemCallback<Sound>() {
                    @Override
                    public boolean areItemsTheSame(@NonNull Sound oldItem, @NonNull Sound newItem) {
                        return oldItem.id == newItem.id;
                    }

                    @Override
                    public boolean areContentsTheSame(@NonNull Sound oldItem, @NonNull Sound newItem) {
                        return oldItem.id == newItem.id
                                && Objects.equals(oldItem.name, newItem.name)
                                && Objects.equals(oldItem.category, newItem.category)
                                && Objects.equals(oldItem.groupTag, newItem.groupTag)
                                && oldItem.requiredLevel == newItem.requiredLevel;
                    }
                };
    }
}
