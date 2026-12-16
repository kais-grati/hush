package com.hush.focus.ui.profile;

import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.hush.focus.R;
import com.hush.focus.data.repo.AchievementCatalog;
import com.hush.focus.databinding.ItemAchievementBinding;
import com.hush.focus.ui.design.Springs;

/**
 * Adapter that binds achievement items to a RecyclerView.
 */
public class AchievementAdapter
        extends ListAdapter<AchievementItem, AchievementAdapter.ViewHolder> {



    /**
     * Callback for achievement clicks.
     */
    public interface OnAchievementClick {



        /**
         * Handles click.
         *
         * @param item item data
         */
        void onClick(AchievementItem item);
    }

    private final OnAchievementClick onClick;

    public AchievementAdapter(OnAchievementClick onClick) {
        super(DIFF);
        this.onClick = onClick;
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
        ItemAchievementBinding binding = ItemAchievementBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        Springs.pressScale(binding.getRoot());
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

        private final ItemAchievementBinding binding;

        private ViewHolder(ItemAchievementBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }



        /**
         * Binds the data to its view.
         *
         * @param item item data
         */
        private void bind(AchievementItem item) {
            int nameRes = AchievementCatalog.nameRes(item.getId());
            if (nameRes == 0) {
                return;
            }
            android.content.Context context = binding.getRoot().getContext();
            String name = context.getString(nameRes);
            int descriptionRes = AchievementCatalog.descriptionRes(item.getId());
            String description = descriptionRes != 0 ? context.getString(descriptionRes) : "";

            binding.achievementName.setText(name);
            binding.achievementInitial.setVisibility(android.view.View.VISIBLE);
            binding.achievementLock.setVisibility(item.isUnlocked()
                    ? android.view.View.GONE
                    : android.view.View.VISIBLE);
            binding.achievementInitial.setImageResource(iconFor(item.getId()));
            ImageViewCompat.setImageTintList(
                    binding.achievementInitial,
                    ColorStateList.valueOf(ContextCompat.getColor(
                            context,
                            item.isUnlocked() ? R.color.accent : R.color.textTertiary
                    ))
            );
            binding.achievementInitial.setAlpha(item.isUnlocked() ? 1f : 0.35f);
            GradientDrawable background = new GradientDrawable();
            background.setShape(GradientDrawable.OVAL);
            background.setColor(ContextCompat.getColor(context, R.color.surface2));
            background.setStroke(
                    (int) (context.getResources().getDisplayMetrics().density * 1f),
                    ContextCompat.getColor(
                            context,
                            item.isUnlocked() ? R.color.accent : R.color.hairline
                    )
            );
            binding.achievementInitial.setBackground(background);
            binding.achievementName.setTextColor(ContextCompat.getColor(
                    context,
                    item.isUnlocked() ? R.color.textSecondary : R.color.textTertiary
            ));
            binding.getRoot().setAlpha(item.isUnlocked() ? 1f : 0.5f);
            binding.getRoot().setContentDescription(
                    context.getString(
                            R.string.profile_screen_achievement_tooltip,
                            name,
                            description
                    )
            );
            binding.getRoot().setOnClickListener(v -> onClick.onClick(item));
        }
    }



    /**
     * Icon for.
     *
     * @param id record identifier
     * @return the numeric result
     */
    private static int iconFor(String id) {
        switch (id) {
            case "first_flip":
                return R.drawable.ic_phone_flip;
            case "monk_mode":
                return R.drawable.ic_leaf;
            case "night_owl":
                return R.drawable.ic_moon;
            case "early_bird":
                return R.drawable.ic_sun;
            case "iron_phone":
                return R.drawable.ic_shield;
            case "phoenix":
                return R.drawable.ic_flame;
            case "comeback":
                return R.drawable.ic_arrow_counter;
            case "level_5":
            case "level_10":
                return R.drawable.ic_star;
            default:
                return R.drawable.ic_check;
        }
    }

    private static final DiffUtil.ItemCallback<AchievementItem> DIFF =
            new DiffUtil.ItemCallback<AchievementItem>() {
                @Override
                public boolean areItemsTheSame(
                        @NonNull AchievementItem oldItem,
                        @NonNull AchievementItem newItem
                ) {
                    return oldItem.getId().equals(newItem.getId());
                }

                @Override
                public boolean areContentsTheSame(
                        @NonNull AchievementItem oldItem,
                        @NonNull AchievementItem newItem
                ) {
                    return oldItem.equals(newItem);
                }
            };
}
