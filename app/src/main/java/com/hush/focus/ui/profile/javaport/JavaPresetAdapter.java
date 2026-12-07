package com.hush.focus.ui.profile.javaport;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.hush.focus.R;
import com.hush.focus.data.local.javaport.Preset;
import com.hush.focus.databinding.ItemPresetJavaBinding;

import java.util.Objects;

/** Java port of PresetAdapter. */
public class JavaPresetAdapter extends ListAdapter<Preset, JavaPresetAdapter.ViewHolder> {

    public interface OnPresetAction {
        void onAction(Preset preset);
    }

    private final OnPresetAction onEdit;
    private final OnPresetAction onDelete;

    public JavaPresetAdapter(OnPresetAction onEdit, OnPresetAction onDelete) {
        super(DIFF);
        this.onEdit = onEdit;
        this.onDelete = onDelete;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemPresetJavaBinding binding = ItemPresetJavaBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    public final class ViewHolder extends RecyclerView.ViewHolder {

        private final ItemPresetJavaBinding binding;

        private ViewHolder(ItemPresetJavaBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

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
