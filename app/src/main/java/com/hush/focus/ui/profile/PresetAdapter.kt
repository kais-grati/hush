package com.hush.focus.ui.profile

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.hush.focus.R
import com.hush.focus.data.local.Preset
import com.hush.focus.databinding.ItemPresetBinding

class PresetAdapter(
    private val onEdit: (Preset) -> Unit,
    private val onDelete: (Preset) -> Unit
) : ListAdapter<Preset, PresetAdapter.ViewHolder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemPresetBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(
        private val binding: ItemPresetBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(preset: Preset) {
            val context = binding.root.context
            val minutes = context.getString(R.string.sounds_minutes, preset.minutes)
            binding.presetName.text = preset.name
            binding.presetMeta.text = if (preset.strict) {
                context.getString(
                    R.string.sounds_tag_separator,
                    minutes,
                    context.getString(R.string.timer_strict_badge)
                )
            } else {
                minutes
            }
            binding.presetEdit.setOnClickListener { onEdit(preset) }
            binding.presetDelete.setOnClickListener { onDelete(preset) }
            binding.root.setOnClickListener { onEdit(preset) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<Preset>() {
        override fun areItemsTheSame(oldItem: Preset, newItem: Preset): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: Preset, newItem: Preset): Boolean =
            oldItem == newItem
    }
}
