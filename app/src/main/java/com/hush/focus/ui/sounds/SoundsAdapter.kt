package com.hush.focus.ui.sounds

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.content.res.ColorStateList
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.hush.focus.R
import com.hush.focus.data.local.Sound
import com.hush.focus.databinding.ItemSoundBinding

class SoundsAdapter(
    private val onOpen: (Sound, View) -> Unit,
    private val onPreview: (Sound) -> Unit
) : ListAdapter<Sound, SoundsAdapter.SoundViewHolder>(SoundDiff) {

    private var previewPlayingId: Long? = null
    private var previewIsPlaying = false
    private var playerLevel = 1

    fun setPreviewState(playingId: Long?, isPlaying: Boolean) {
        if (previewPlayingId == playingId && previewIsPlaying == isPlaying) return
        val previousId = previewPlayingId
        previewPlayingId = playingId
        previewIsPlaying = isPlaying

        val affected = mutableSetOf<Int>()
        positionOf(previousId)?.let { affected.add(it) }
        positionOf(playingId)?.let { affected.add(it) }
        affected.forEach { notifyItemChanged(it) }
    }

    fun setPlayerLevel(level: Int) {
        val safeLevel = level.coerceAtLeast(1)
        if (playerLevel == safeLevel) return
        playerLevel = safeLevel
        if (itemCount > 0) notifyItemRangeChanged(0, itemCount)
    }

    private fun positionOf(id: Long?): Int? {
        if (id == null) return null
        val index = currentList.indexOfFirst { it.id == id }
        return index.takeIf { it >= 0 }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SoundViewHolder {
        val binding = ItemSoundBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return SoundViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SoundViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class SoundViewHolder(
        private val binding: ItemSoundBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(sound: Sound) {
            val context = binding.root.context
            val locked = sound.requiredLevel > playerLevel
            val isCurrent = previewPlayingId == sound.id
            val isPlaying = isCurrent && previewIsPlaying

            binding.root.alpha = if (locked) LOCKED_ALPHA else 1f
            binding.playCircle.fillColor = ContextCompat.getColor(
                context,
                if (isPlaying) R.color.accent else R.color.surface1
            )
            ImageViewCompat.setImageTintList(
                binding.playIcon,
                ColorStateList.valueOf(
                    ContextCompat.getColor(
                        context,
                        if (isPlaying) R.color.onAccent else R.color.textSecondary
                    )
                )
            )
            binding.waveformImage.imageTintList = ColorStateList.valueOf(
                ContextCompat.getColor(
                    context,
                    if (isPlaying) R.color.accent else R.color.textTertiary
                )
            )
            binding.waveformImage.alpha = if (isPlaying) 1f else 0.85f
            binding.waveformCard.alpha = if (locked) 0.45f else 1f
            binding.name.text = sound.name
            binding.meta.text = metaText(context, sound)
            binding.lockRow.isVisible = locked
            binding.lockText.text = context.getString(R.string.sounds_locked, sound.requiredLevel)

            binding.playIcon.setImageResource(
                if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
            )
            binding.playButton.contentDescription = context.getString(
                if (isPlaying) R.string.a11y_pause_preview else R.string.a11y_play_preview,
                sound.name
            )
            binding.waveformImage.contentDescription =
                context.getString(R.string.a11y_sound_art, sound.name)
            binding.waveformCard.transitionName = "wave_${sound.id}"

            if (sound.waveformUrl.isBlank()) {
                binding.waveformImage.setImageDrawable(null)
                binding.waveformImage.setBackgroundColor(
                    ContextCompat.getColor(context, R.color.surface2)
                )
            } else {
                binding.waveformImage.setBackgroundColor(
                    ContextCompat.getColor(context, R.color.transparent)
                )
                binding.waveformImage.setImageDrawable(null)
                binding.waveformImage.load(sound.waveformUrl)
            }

            binding.root.setOnClickListener { onOpen(sound, binding.waveformCard) }
            binding.playButton.setOnClickListener { onPreview(sound) }
        }
    }

    private fun metaText(context: Context, sound: Sound): String {
        val duration = context.getString(
            R.string.sounds_duration,
            sound.durationSec / 60,
            sound.durationSec % 60
        )
        val tags = sound.tags.split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(2)
        val tagText = when (tags.size) {
            0 -> null
            1 -> tags.first()
            else -> context.getString(R.string.sounds_tag_separator, tags[0], tags[1])
        }
        return if (tagText == null) {
            duration
        } else {
            context.getString(R.string.sounds_tag_separator, duration, tagText)
        }
    }

    private companion object {
        const val LOCKED_ALPHA = 0.52f
    }
}

private object SoundDiff : DiffUtil.ItemCallback<Sound>() {
    override fun areItemsTheSame(oldItem: Sound, newItem: Sound): Boolean =
        oldItem.id == newItem.id

    override fun areContentsTheSame(oldItem: Sound, newItem: Sound): Boolean =
        oldItem == newItem
}
