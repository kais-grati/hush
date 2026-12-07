package com.hush.focus.ui.timer.javaport;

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
import com.hush.focus.app.javaport.JavaAppContainer;
import com.hush.focus.data.local.javaport.Sound;
import com.hush.focus.databinding.BottomSheetSoundPickerJavaBinding;
import com.hush.focus.databinding.ItemSoundPickerJavaBinding;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Java port of SoundPickerSheet. */
public class JavaSoundPickerSheet extends BottomSheetDialogFragment {

    public static final String REQUEST_KEY = "sound_picker_result";
    public static final String KEY_SOUND_ID = "picked_sound_id";
    public static final String KEY_STRICT = "picked_strict";

    private BottomSheetSoundPickerJavaBinding binding;
    private PickerAdapter adapter;

    public static JavaSoundPickerSheet newInstance(
            @Nullable Long selectedSoundId,
            boolean strict,
            int level
    ) {
        JavaSoundPickerSheet sheet = new JavaSoundPickerSheet();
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

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = BottomSheetSoundPickerJavaBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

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

        JavaAppContainer.get(requireContext()).getSoundRepository().getSounds()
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

    @Override
    public void onDestroyView() {
        if (binding != null) {
            binding.soundList.setAdapter(null);
        }
        adapter = null;
        binding = null;
        super.onDestroyView();
    }

    private static final class PickerAdapter
            extends ListAdapter<Sound, PickerAdapter.ViewHolder> {

        interface OnSoundClick {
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

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemSoundPickerJavaBinding binding = ItemSoundPickerJavaBinding.inflate(
                    LayoutInflater.from(parent.getContext()),
                    parent,
                    false
            );
            return new ViewHolder(binding, onClick);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            holder.bind(getItem(position), selected, unlockedLevel);
        }

        static final class ViewHolder extends RecyclerView.ViewHolder {

            private final ItemSoundPickerJavaBinding binding;
            private final OnSoundClick onClick;

            private ViewHolder(ItemSoundPickerJavaBinding binding, OnSoundClick onClick) {
                super(binding.getRoot());
                this.binding = binding;
                this.onClick = onClick;
            }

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
