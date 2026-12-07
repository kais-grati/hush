package com.hush.focus.ui.sounds.javaport;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.hush.focus.R;
import com.hush.focus.data.local.javaport.Sound;
import com.hush.focus.databinding.ItemSoundJavaBinding;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import coil.Coil;
import coil.request.ImageRequest;

/** Java port of SoundsAdapter with the same preview state and diffing. */
public class JavaSoundsAdapter extends ListAdapter<Sound, JavaSoundsAdapter.SoundViewHolder> {

    public interface OnSoundOpen {
        void onOpen(Sound sound, View waveformView);
    }

    public interface OnSoundPreview {
        void onPreview(Sound sound);
    }

    private static final float LOCKED_ALPHA = 0.52f;

    private final OnSoundOpen onOpen;
    private final OnSoundPreview onPreview;

    private Long previewPlayingId = null;
    private boolean previewIsPlaying = false;
    private int playerLevel = 1;

    public JavaSoundsAdapter(OnSoundOpen onOpen, OnSoundPreview onPreview) {
        super(DIFF);
        this.onOpen = onOpen;
        this.onPreview = onPreview;
    }

    public void setPreviewState(Long playingId, boolean isPlaying) {
        if (Objects.equals(previewPlayingId, playingId) && previewIsPlaying == isPlaying) {
            return;
        }
        Long previousId = previewPlayingId;
        previewPlayingId = playingId;
        previewIsPlaying = isPlaying;

        Set<Integer> affected = new HashSet<>();
        Integer previous = positionOf(previousId);
        if (previous != null) {
            affected.add(previous);
        }
        Integer current = positionOf(playingId);
        if (current != null) {
            affected.add(current);
        }
        for (Integer position : affected) {
            notifyItemChanged(position);
        }
    }

    public void setPlayerLevel(int level) {
        int safeLevel = Math.max(level, 1);
        if (playerLevel == safeLevel) {
            return;
        }
        playerLevel = safeLevel;
        if (getItemCount() > 0) {
            notifyItemRangeChanged(0, getItemCount());
        }
    }

    private Integer positionOf(Long id) {
        if (id == null) {
            return null;
        }
        List<Sound> list = getCurrentList();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id == id) {
                return i;
            }
        }
        return null;
    }

    @NonNull
    @Override
    public SoundViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemSoundJavaBinding binding = ItemSoundJavaBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new SoundViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull SoundViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    public final class SoundViewHolder extends RecyclerView.ViewHolder {

        private final ItemSoundJavaBinding binding;

        private SoundViewHolder(ItemSoundJavaBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        private void bind(Sound sound) {
            Context context = binding.getRoot().getContext();
            boolean locked = sound.requiredLevel > playerLevel;
            Long current = previewPlayingId;
            boolean isCurrent = current != null && current == sound.id;
            boolean isPlaying = isCurrent && previewIsPlaying;

            binding.getRoot().setAlpha(locked ? LOCKED_ALPHA : 1f);
            binding.playCircle.setFillColor(ContextCompat.getColor(
                    context,
                    isPlaying ? R.color.accent : R.color.surface1
            ));
            ImageViewCompat.setImageTintList(
                    binding.playIcon,
                    ColorStateList.valueOf(ContextCompat.getColor(
                            context,
                            isPlaying ? R.color.onAccent : R.color.textSecondary
                    ))
            );
            binding.waveformImage.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(
                    context,
                    isPlaying ? R.color.accent : R.color.textTertiary
            )));
            binding.waveformImage.setAlpha(isPlaying ? 1f : 0.85f);
            binding.waveformCard.setAlpha(locked ? 0.45f : 1f);
            binding.name.setText(sound.name);
            binding.meta.setText(metaText(context, sound));
            binding.lockRow.setVisibility(locked ? View.VISIBLE : View.GONE);
            binding.lockText.setText(context.getString(
                    R.string.sounds_locked,
                    sound.requiredLevel
            ));

            binding.playIcon.setImageResource(
                    isPlaying ? R.drawable.ic_pause : R.drawable.ic_play
            );
            binding.playButton.setContentDescription(context.getString(
                    isPlaying ? R.string.a11y_pause_preview : R.string.a11y_play_preview,
                    sound.name
            ));
            binding.waveformImage.setContentDescription(
                    context.getString(R.string.a11y_sound_art, sound.name)
            );
            binding.waveformCard.setTransitionName("wave_" + sound.id);

            if (sound.waveformUrl == null || sound.waveformUrl.trim().isEmpty()) {
                binding.waveformImage.setImageDrawable(null);
                binding.waveformImage.setBackgroundColor(
                        ContextCompat.getColor(context, R.color.surface2)
                );
            } else {
                binding.waveformImage.setBackgroundColor(
                        ContextCompat.getColor(context, R.color.transparent)
                );
                binding.waveformImage.setImageDrawable(null);
                Coil.imageLoader(context).enqueue(
                        new ImageRequest.Builder(context)
                                .data(sound.waveformUrl)
                                .target(binding.waveformImage)
                                .build()
                );
            }

            binding.getRoot().setOnClickListener(v -> onOpen.onOpen(sound, binding.waveformCard));
            binding.playButton.setOnClickListener(v -> onPreview.onPreview(sound));
        }
    }

    private static String metaText(Context context, Sound sound) {
        String duration = context.getString(
                R.string.sounds_duration,
                sound.durationSec / 60,
                sound.durationSec % 60
        );
        List<String> tags = new ArrayList<>();
        if (sound.tags != null) {
            for (String raw : sound.tags.split(",")) {
                String tag = raw.trim();
                if (!tag.isEmpty()) {
                    tags.add(tag);
                }
                if (tags.size() == 2) {
                    break;
                }
            }
        }
        String tagText;
        if (tags.isEmpty()) {
            tagText = null;
        } else if (tags.size() == 1) {
            tagText = tags.get(0);
        } else {
            tagText = context.getString(R.string.sounds_tag_separator, tags.get(0), tags.get(1));
        }
        return tagText == null
                ? duration
                : context.getString(R.string.sounds_tag_separator, duration, tagText);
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
                            && Objects.equals(oldItem.description, newItem.description)
                            && Objects.equals(oldItem.tags, newItem.tags)
                            && oldItem.durationSec == newItem.durationSec
                            && Objects.equals(oldItem.username, newItem.username)
                            && Objects.equals(oldItem.licenseUrl, newItem.licenseUrl)
                            && Objects.equals(oldItem.licenseLabel, newItem.licenseLabel)
                            && Objects.equals(oldItem.previewUrl, newItem.previewUrl)
                            && Objects.equals(oldItem.waveformUrl, newItem.waveformUrl)
                            && Objects.equals(oldItem.category, newItem.category)
                            && Objects.equals(oldItem.groupTag, newItem.groupTag)
                            && oldItem.requiredLevel == newItem.requiredLevel
                            && oldItem.isFavorite == newItem.isFavorite;
                }
            };
}
