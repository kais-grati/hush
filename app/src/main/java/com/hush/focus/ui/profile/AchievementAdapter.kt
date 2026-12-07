package com.hush.focus.ui.profile

import android.view.LayoutInflater
import android.view.ViewGroup
import android.graphics.drawable.GradientDrawable
import android.content.res.ColorStateList
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.hush.focus.R
import com.hush.focus.data.repo.AchievementCatalog
import com.hush.focus.databinding.ItemAchievementBinding
import com.hush.focus.ui.design.Springs

class AchievementAdapter(
    private val onClick: (AchievementItem) -> Unit
) : ListAdapter<AchievementItem, AchievementAdapter.ViewHolder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAchievementBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        Springs.pressScale(binding.root)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(
        private val binding: ItemAchievementBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: AchievementItem) {
            val definition = AchievementCatalog.byId(item.id) ?: return
            val context = binding.root.context
            val name = context.getString(definition.nameRes)
            val description = context.getString(definition.descriptionRes)

            binding.achievementName.text = name
            binding.achievementInitial.isVisible = true
            binding.achievementLock.isVisible = !item.unlocked
            binding.achievementInitial.setImageResource(iconFor(item.id))
            ImageViewCompat.setImageTintList(
                binding.achievementInitial,
                ColorStateList.valueOf(
                    ContextCompat.getColor(
                        context,
                        if (item.unlocked) R.color.accent else R.color.textTertiary
                    )
                )
            )
            binding.achievementInitial.alpha = if (item.unlocked) 1f else 0.35f
            binding.achievementInitial.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(ContextCompat.getColor(context, R.color.surface2))
                setStroke(
                    (context.resources.displayMetrics.density * 1f).toInt(),
                    ContextCompat.getColor(
                        context,
                        if (item.unlocked) R.color.accent else R.color.hairline
                    )
                )
            }
            binding.achievementName.setTextColor(
                ContextCompat.getColor(context, if (item.unlocked) R.color.textSecondary else R.color.textTertiary)
            )
            binding.root.alpha = if (item.unlocked) 1f else 0.5f
            binding.root.contentDescription =
                context.getString(R.string.profile_screen_achievement_tooltip, name, description)
            binding.root.setOnClickListener { onClick(item) }
        }
    }

    private fun iconFor(id: String): Int = when (id) {
        "first_flip" -> R.drawable.ic_phone_flip
        "monk_mode" -> R.drawable.ic_leaf
        "night_owl" -> R.drawable.ic_moon
        "early_bird" -> R.drawable.ic_sun
        "iron_phone" -> R.drawable.ic_shield
        "phoenix" -> R.drawable.ic_flame
        "comeback" -> R.drawable.ic_arrow_counter
        "level_5", "level_10" -> R.drawable.ic_star
        else -> R.drawable.ic_check
    }

    private object Diff : DiffUtil.ItemCallback<AchievementItem>() {
        override fun areItemsTheSame(oldItem: AchievementItem, newItem: AchievementItem): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: AchievementItem, newItem: AchievementItem): Boolean =
            oldItem == newItem
    }
}
