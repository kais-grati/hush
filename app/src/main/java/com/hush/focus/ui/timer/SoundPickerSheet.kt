package com.hush.focus.ui.timer

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.hush.focus.HushApplication
import com.hush.focus.R
import com.hush.focus.data.local.Sound
import com.hush.focus.databinding.BottomSheetSoundPickerBinding
import com.hush.focus.databinding.ItemSoundPickerBinding
import kotlinx.coroutines.launch

class SoundPickerSheet : BottomSheetDialogFragment() {

    companion object {
        const val REQUEST_KEY = "sound_picker_result"
        const val KEY_SOUND_ID = "picked_sound_id"
        const val KEY_STRICT = "picked_strict"

        fun newInstance(selectedSoundId: Long?, strict: Boolean, level: Int): SoundPickerSheet =
            SoundPickerSheet().apply {
                arguments = bundleOf(
                    "selected_id" to (selectedSoundId ?: -1L),
                    "strict" to strict,
                    "level" to level
                )
            }
    }

    private var _binding: BottomSheetSoundPickerBinding? = null
    private val binding get() = _binding!!

    private val container get() = (requireActivity().application as HushApplication).container
    private val selectedId: Long by lazy { requireArguments().getLong("selected_id", -1L) }
    private val level: Int by lazy { requireArguments().getInt("level", 1) }
    private val adapter = PickerAdapter { sound ->
        if (sound.requiredLevel <= level) {
            commit(sound.id, binding.strictSwitch.isChecked)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetSoundPickerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.strictSwitch.isChecked = requireArguments().getBoolean("strict", false)
        binding.soundList.layoutManager = LinearLayoutManager(requireContext())
        binding.soundList.adapter = adapter
        binding.soundList.itemAnimator = null
        adapter.setLevel(level)
        adapter.setSelected(selectedId)

        binding.strictSwitch.setOnCheckedChangeListener { _, checked ->
            parentFragmentManager.setFragmentResult(
                REQUEST_KEY,
                bundleOf(KEY_SOUND_ID to selectedId, KEY_STRICT to checked)
            )
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                container.soundRepository.sounds.collect { sounds ->
                    val sorted = sounds.sortedWith(
                        compareBy<Sound> { it.requiredLevel > level }.thenBy { it.name }
                    )
                    adapter.submitList(sorted)
                    binding.pickerEmpty.isVisible = sounds.isEmpty()
                    binding.soundList.isVisible = sounds.isNotEmpty()
                }
            }
        }
    }

    private fun commit(soundId: Long, strict: Boolean) {
        parentFragmentManager.setFragmentResult(
            REQUEST_KEY,
            bundleOf(KEY_SOUND_ID to soundId, KEY_STRICT to strict)
        )
        dismiss()
    }

    override fun onDestroyView() {
        binding.soundList.adapter = null
        _binding = null
        super.onDestroyView()
    }

    private class PickerAdapter(
        private val onClick: (Sound) -> Unit
    ) : ListAdapter<Sound, PickerAdapter.VH>(Diff) {

        private var selected = -1L
        private var unlockedLevel = 1

        fun setSelected(id: Long) {
            selected = id
            notifyDataSetChanged()
        }

        fun setLevel(level: Int) {
            unlockedLevel = level
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val binding = ItemSoundPickerBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return VH(binding, onClick)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            holder.bind(getItem(position), selected, unlockedLevel)
        }

        class VH(
            private val binding: ItemSoundPickerBinding,
            private val onClick: (Sound) -> Unit
        ) : RecyclerView.ViewHolder(binding.root) {
            fun bind(sound: Sound, selectedId: Long, level: Int) {
                val locked = sound.requiredLevel > level
                binding.pickerName.text = sound.name
                binding.pickerSub.text = if (locked) {
                    binding.root.context.getString(
                        R.string.sounds_tag_separator,
                        sound.category,
                        binding.root.context.getString(R.string.timer_picker_locked, sound.requiredLevel)
                    )
                } else {
                    binding.root.context.getString(
                        R.string.sounds_tag_separator,
                        sound.category,
                        sound.groupTag
                    )
                }
                binding.pickerCheck.isVisible = sound.id == selectedId && !locked
                binding.pickerLock.isVisible = locked
                binding.root.alpha = if (locked) 0.4f else 1f
                binding.root.isClickable = !locked
                binding.root.setOnClickListener { if (!locked) onClick(sound) }
                binding.root.contentDescription = if (locked) {
                    binding.root.context.getString(R.string.a11y_locked, sound.requiredLevel)
                } else sound.name
            }
        }

        private object Diff : DiffUtil.ItemCallback<Sound>() {
            override fun areItemsTheSame(oldItem: Sound, newItem: Sound) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: Sound, newItem: Sound) = oldItem == newItem
        }
    }
}
