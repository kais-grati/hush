package com.hush.focus.ui.profile;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.hush.focus.R;
import com.hush.focus.data.local.Preset;
import com.hush.focus.databinding.ItemPresetBinding;

import java.util.Objects;

/**
 * Adapter that binds preset items to a RecyclerView.
 */
public class PresetAdapter extends ListAdapter<Preset, PresetAdapter.ViewHolder> {



    /**
     * Callback for preset action actions.
     */
    public interface OnPresetAction {



        /**
         * Handles action.
         *
         * @param preset the preset
         */
        void onAction(Preset preset);
    }

    private final OnPresetAction onEdit;
    private final OnPresetAction onDelete;

    public PresetAdapter(OnPresetAction onEdit, OnPresetAction onDelete) {
        super(DIFF);
        this.onEdit = onEdit;
        this.onDelete = onDelete;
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
        ItemPresetBinding binding = ItemPresetBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new ViewHolder(binding);
    }



    /**
     * Handles bind view holder.
     *
     * @param holder the holder
     * @param position item position
     */
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }



    /**
     * ViewHolder that holds views for view.
     */
    public final class ViewHolder extends RecyclerView.ViewHolder {

        private final ItemPresetBinding binding;

        private ViewHolder(ItemPresetBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }



        /**
         * Binds the data to its view.
         *
         * @param preset the preset
         */
        private void bind(Preset preset) {
            android.content.Context context = binding.getRoot().getContext();
            String minutes = context.getString(R.string.sounds_minutes, preset.minutes);
            binding.presetName.setText(preset.name);
            binding.presetMeta.setText(preset.strict
                    ? context.getString(
                    R.string.sounds_tag_separator,
                    minutes,
                    context.getString(R.string.timer_strict_badge)
            )
                    : minutes);
            binding.presetEdit.setOnClickListener(v -> onEdit.onAction(preset));
            binding.presetDelete.setOnClickListener(v -> onDelete.onAction(preset));
            binding.getRoot().setOnClickListener(v -> onEdit.onAction(preset));
        }
    }

    private static final DiffUtil.ItemCallback<Preset> DIFF =
            new DiffUtil.ItemCallback<Preset>() {
                @Override
                public boolean areItemsTheSame(@NonNull Preset oldItem, @NonNull Preset newItem) {
                    return oldItem.id == newItem.id;
                }

                @Override
                public boolean areContentsTheSame(@NonNull Preset oldItem, @NonNull Preset newItem) {
                    return oldItem.id == newItem.id
                            && oldItem.minutes == newItem.minutes
                            && oldItem.strict == newItem.strict
                            && Objects.equals(oldItem.name, newItem.name)
                            && Objects.equals(oldItem.soundId, newItem.soundId);
                }
            };
}
