package com.hush.focus.ui.detail

import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.view.doOnPreDraw
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import androidx.transition.Fade
import androidx.transition.Transition
import coil.load
import com.google.android.material.slider.Slider
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.transition.MaterialContainerTransform
import com.hush.focus.HushApplication
import com.hush.focus.R
import com.hush.focus.app.AppContainer
import com.hush.focus.data.local.Session
import com.hush.focus.data.local.Sound
import com.hush.focus.databinding.FragmentSoundDetailBinding
import com.hush.focus.databinding.ItemDetailSessionBinding
import com.hush.focus.ui.design.HushSheets
import com.hush.focus.share.ShareAudio
import com.hush.focus.share.ShareText
import com.hush.focus.ui.design.Formats
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class SoundDetailFragment : Fragment() {

    private var _binding: FragmentSoundDetailBinding? = null
    private val binding get() = _binding!!

    private val argumentSoundId: Long by lazy {
        arguments?.getLong(ARG_SOUND_ID) ?: -1L
    }

    private val viewModel: SoundDetailViewModel by viewModels {
        SoundDetailViewModel.Factory(requireActivity().application, argumentSoundId)
    }

    private val container: AppContainer by lazy {
        (requireActivity().application as HushApplication).container
    }

    private var boundSound: Sound? = null
    private var boundWaveformUrl: String? = null
    private var currentSound: Sound? = null
    private var renderedSessionIds: List<Long>? = null
    private var isDraggingSlider = false
    private var missingHandled = false
    private var transitionStarted = false
    private var isStartingSession = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (argumentSoundId > 0L) {
            sharedElementEnterTransition = buildSharedElementTransition()
            sharedElementReturnTransition = buildSharedElementTransition()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSoundDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (argumentSoundId <= 0L) {
            findNavController().popBackStack()
            return
        }

        postponeEnterTransition()
        binding.waveformCard.transitionName = WAVE_TRANSITION_PREFIX + argumentSoundId
        binding.favoriteButton.isEnabled = false
        binding.favoriteButton.alpha = DISABLED_ALPHA
        binding.previewSlider.valueTo = 1f
        binding.previewSlider.value = 0f

        setupActions()
        observeState()
    }

    override fun onResume() {
        super.onResume()
        isStartingSession = false
        _binding?.let { bound ->
            bound.startButton.isEnabled = currentSound != null
        }
    }

    override fun onDestroyView() {
        boundSound = null
        boundWaveformUrl = null
        currentSound = null
        renderedSessionIds = null
        isDraggingSlider = false
        missingHandled = false
        transitionStarted = false
        isStartingSession = false
        _binding = null
        super.onDestroyView()
    }

    private fun setupActions() {
        binding.backButton.setOnClickListener { findNavController().navigateUp() }
        binding.favoriteButton.setOnClickListener { viewModel.toggleFavorite() }

        val previewClick = View.OnClickListener { viewModel.togglePreview() }
        binding.bigPlayButton.setOnClickListener(previewClick)
        binding.miniPlayButton.setOnClickListener(previewClick)

        binding.previewSlider.addOnChangeListener(object : Slider.OnChangeListener {
            override fun onValueChange(slider: Slider, value: Float, fromUser: Boolean) {
                if (fromUser) viewModel.seekPreview(value.toLong())
            }
        })
        binding.previewSlider.addOnSliderTouchListener(object : Slider.OnSliderTouchListener {
            override fun onStartTrackingTouch(slider: Slider) {
                isDraggingSlider = true
            }

            override fun onStopTrackingTouch(slider: Slider) {
                isDraggingSlider = false
                viewModel.seekPreview(slider.value.toLong())
            }
        })

        binding.licenseRow.setOnClickListener {
            currentSound?.let { sound ->
                if (sound.licenseUrl.isNotBlank()) openUrl(sound.licenseUrl)
            }
        }
        binding.freesoundRow.setOnClickListener {
            currentSound?.let { sound ->
                if (sound.id in 1L until SEED_ID_START) {
                    openUrl("https://freesound.org/s/${sound.id}/")
                }
            }
        }
        binding.shareButton.setOnClickListener {
            currentSound?.let { sound -> showShareOptions(sound) }
        }
        binding.startButton.setOnClickListener { startSession() }
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state -> render(state) }
            }
        }
    }

    private fun render(state: SoundDetailViewModel.UiState) {
        if (state.missing) {
            if (!missingHandled) {
                missingHandled = true
                findNavController().popBackStack()
            }
            return
        }

        val sound = state.sound
        if (sound == null) {
            binding.loadingContainer.isVisible = true
            binding.contentScroll.isVisible = false
            return
        }

        binding.loadingContainer.isVisible = false
        binding.contentScroll.isVisible = true
        renderSound(sound)
        binding.startButton.isEnabled = !isStartingSession
        renderPreview(sound, state)
        renderSessions(state.sessions)
        startTransitionOnce()
    }

    private fun renderSound(sound: Sound) {
        currentSound = sound
        if (boundSound == sound) return
        boundSound = sound

        binding.title.text = sound.name
        binding.author.text = getString(R.string.detail_by, sound.username)
        binding.durationChip.text = getString(
            R.string.sounds_duration,
            sound.durationSec / 60,
            sound.durationSec % 60
        )
        binding.categoryChip.text = sound.category
        binding.categoryChip.isVisible = sound.category.isNotBlank()

        val tags = sound.tags.split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(MAX_DETAIL_TAGS)
        binding.tags.isVisible = tags.isNotEmpty()
        binding.tags.text = if (tags.isEmpty()) "" else joinTags(tags)

        binding.descriptionLabel.isVisible = sound.description.isNotBlank()
        binding.description.isVisible = sound.description.isNotBlank()
        binding.description.text = sound.description

        binding.licenseText.text = getString(R.string.detail_license, sound.licenseLabel)
        binding.licenseRow.isVisible = sound.licenseUrl.isNotBlank()
        binding.freesoundRow.isVisible = sound.id in 1L until SEED_ID_START

        binding.waveformImage.contentDescription =
            getString(R.string.a11y_sound_art, sound.name)

        if (boundWaveformUrl != sound.waveformUrl) {
            if (sound.waveformUrl.isBlank()) {
                binding.waveformImage.setImageDrawable(null)
                binding.waveformImage.setBackgroundColor(
                    ContextCompat.getColor(requireContext(), R.color.surface2)
                )
            } else {
                binding.waveformImage.setBackgroundColor(
                    ContextCompat.getColor(requireContext(), R.color.transparent)
                )
                binding.waveformImage.setImageDrawable(null)
                binding.waveformImage.load(sound.waveformUrl)
            }
            boundWaveformUrl = sound.waveformUrl
        }

        binding.favoriteButton.isEnabled = true
        binding.favoriteButton.alpha = 1f
        renderFavorite(sound.isFavorite)
    }

    private fun renderFavorite(favorite: Boolean) {
        binding.favoriteButton.setImageResource(
            if (favorite) R.drawable.ic_heart_filled else R.drawable.ic_heart
        )
        binding.favoriteButton.imageTintList = ColorStateList.valueOf(
            ContextCompat.getColor(
                requireContext(),
                if (favorite) R.color.accent else R.color.textSecondary
            )
        )
        binding.favoriteButton.contentDescription = getString(
            if (favorite) R.string.detail_unfavorite else R.string.detail_favorite
        )
    }

    private fun renderPreview(sound: Sound, state: SoundDetailViewModel.UiState) {
        val isCurrent = state.previewPlayingId == sound.id
        val isPlaying = isCurrent && state.previewIsPlaying
        val icon = if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
        binding.bigPlayIcon.setImageResource(icon)
        binding.miniPlayIcon.setImageResource(icon)

        val description = getString(
            if (isPlaying) R.string.a11y_pause_preview else R.string.a11y_play_preview,
            sound.name
        )
        binding.bigPlayButton.contentDescription = description
        binding.miniPlayButton.contentDescription = description
        binding.previewSlider.isEnabled = isCurrent

        val fallbackDuration = sound.durationSec.coerceAtLeast(1) * 1000L
        val totalMs = if (isCurrent && state.durationMs > 0L) {
            state.durationMs
        } else {
            fallbackDuration
        }.coerceAtLeast(1L)
        val sliderMax = totalMs.toFloat()

        if (!isDraggingSlider) {
            if (binding.previewSlider.valueTo != sliderMax) {
                binding.previewSlider.value = 0f
                binding.previewSlider.valueTo = sliderMax
            }
            val position = if (isCurrent) state.positionMs.coerceIn(0L, totalMs) else 0L
            binding.previewSlider.value = position.toFloat().coerceIn(0f, sliderMax)
        }

        val positionMs = if (isCurrent) state.positionMs.coerceAtLeast(0L) else 0L
        binding.previewTime.text = getString(
            R.string.sounds_detail_preview_time,
            Formats.clockMs(positionMs),
            Formats.clockMs(totalMs)
        )
    }

    private fun renderSessions(sessions: List<Session>) {
        val ids = sessions.map { it.id }
        if (renderedSessionIds == ids) return
        renderedSessionIds = ids

        binding.sessionsContainer.removeAllViews()
        binding.sessionsContainer.isVisible = sessions.isNotEmpty()
        binding.sessionsEmpty.isVisible = sessions.isEmpty()

        sessions.forEach { session ->
            val row = ItemDetailSessionBinding.inflate(
                layoutInflater,
                binding.sessionsContainer,
                false
            )
            row.date.text = Formats.dateTime(session.startedAt)
            row.duration.text = getString(
                R.string.detail_minutes_short,
                (session.faceDownSec / 60).coerceAtLeast(1)
            )
            row.scoreBadge.text = getString(R.string.detail_score_badge, session.score)
            row.scoreBadge.contentDescription = getString(
                R.string.sounds_detail_score_content,
                session.score
            )
            row.root.setOnClickListener {
                findNavController().navigate(
                    R.id.action_soundDetail_to_summary,
                    bundleOf("sessionId" to session.id)
                )
            }
            binding.sessionsContainer.addView(row.root)
        }
    }

    private fun startSession() {
        if (isStartingSession) return
        isStartingSession = true
        binding.startButton.isEnabled = false

        viewLifecycleOwner.lifecycleScope.launch {
            runCatching { container.settingsStore.setPendingSound(argumentSoundId) }
                .onFailure {
                    isStartingSession = false
                    _binding?.startButton?.isEnabled = true
                    showMessage(R.string.error_generic)
                }
                .onSuccess {
                    val options = NavOptions.Builder()
                        .setLaunchSingleTop(true)
                        .setPopUpTo(R.id.timerFragment, false)
                        .build()
                    findNavController().navigate(R.id.timerFragment, null, options)
                    isStartingSession = false
                }
        }
    }

    private fun showShareOptions(sound: Sound) {
        HushSheets.showActions(
            context = requireContext(),
            title = getString(R.string.action_share),
            actions = listOf(
                HushSheets.Action(getString(R.string.detail_share_text)) {
                    ShareText.shareSound(requireContext(), sound)
                },
                HushSheets.Action(getString(R.string.detail_share_audio)) {
                    viewLifecycleOwner.lifecycleScope.launch {
                        val shared = ShareAudio.sharePreview(requireContext(), sound)
                        if (!shared) showMessage(R.string.detail_share_audio_failed)
                    }
                }
            )
        )
    }

    private fun startTransitionOnce() {
        if (transitionStarted) return
        transitionStarted = true
        binding.waveformCard.doOnPreDraw { startPostponedEnterTransition() }
    }

    private fun buildSharedElementTransition(): Transition {
        val navHost = requireActivity().findViewById<View>(R.id.nav_host_fragment)
        if (navHost == null) {
            return Fade().apply { duration = FALLBACK_TRANSITION_MS }
        }
        return MaterialContainerTransform().apply {
            setDrawingViewId(R.id.nav_host_fragment)
            setScrimColor(ContextCompat.getColor(requireContext(), R.color.transparent))
            duration = CONTAINER_TRANSFORM_MS
        }
    }

    private fun joinTags(tags: List<String>): String =
        tags.drop(1).fold(tags.first()) { joined, tag ->
            getString(R.string.sounds_tag_separator, joined, tag)
        }

    private fun openUrl(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        runCatching { startActivity(intent) }
            .onFailure { showMessage(R.string.error_generic) }
    }

    private fun showMessage(@StringRes message: Int) {
        val root = _binding?.root ?: return
        Snackbar.make(root, getString(message), Snackbar.LENGTH_SHORT)
            .setBackgroundTint(ContextCompat.getColor(requireContext(), R.color.surface2))
            .setTextColor(ContextCompat.getColor(requireContext(), R.color.textPrimary))
            .show()
    }

    companion object {
        const val ARG_SOUND_ID = "soundId"

        private const val WAVE_TRANSITION_PREFIX = "wave_"
        private const val SEED_ID_START = 900_000L
        private const val MAX_DETAIL_TAGS = 4
        private const val DISABLED_ALPHA = 0.4f
        private const val CONTAINER_TRANSFORM_MS = 400L
        private const val FALLBACK_TRANSITION_MS = 220L
    }
}
