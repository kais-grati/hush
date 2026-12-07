package com.hush.focus.ui.sounds

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.core.widget.TextViewCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.FragmentNavigator
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.hush.focus.HushApplication
import com.hush.focus.R
import com.hush.focus.data.local.Sound
import com.hush.focus.databinding.FragmentSoundsBinding
import com.hush.focus.ui.design.Dimensions
import com.hush.focus.ui.design.SpotifySheet
import com.hush.focus.ui.design.SquircleTextView
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class SoundsFragment : Fragment() {

    private var _binding: FragmentSoundsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SoundsViewModel by viewModels()

    private val adapter = SoundsAdapter(
        onOpen = ::openDetail,
        onPreview = { sound -> viewModel.togglePreview(sound) }
    )

    private var chipViews: Map<SoundsViewModel.Filter, SquircleTextView> = emptyMap()
    private var shownSyncError: String? = null
    private var navigatingToDetail = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSoundsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupChips()
        setupList()
        setupRefresh()
        setupSpotifyBanner()
        observeState()
    }

    override fun onResume() {
        super.onResume()
        navigatingToDetail = false
    }

    override fun onDestroyView() {
        binding.soundsList.adapter = null
        _binding = null
        chipViews = emptyMap()
        super.onDestroyView()
    }

    private fun setupList() {
        binding.soundsList.layoutManager = LinearLayoutManager(requireContext())
        binding.soundsList.adapter = adapter
    }

    private fun setupSpotifyBanner() {
        binding.spotifyBanner.setOnClickListener {
            SpotifySheet.show(requireActivity(), viewModel.uiState.value.playerLevel)
        }
        val container = (requireActivity().application as HushApplication).container
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                container.spotifyRepository.state.collect { state ->
                    val active = state.connected && state.enabled && state.selectedUri != null
                    binding.spotifyBanner.isVisible = active
                    if (active) {
                        binding.spotifyBannerPlaylist.text =
                            state.selectedName ?: getString(R.string.spotify_label)
                    }
                }
            }
        }
    }

    private fun setupRefresh() {
        binding.swipeRefresh.setColorSchemeResources(R.color.accent)
        binding.swipeRefresh.setProgressBackgroundColorSchemeResource(R.color.bg)
        binding.swipeRefresh.setOnRefreshListener { viewModel.refresh() }
    }

    private fun setupChips() {
        val context = requireContext()
        val views = LinkedHashMap<SoundsViewModel.Filter, SquircleTextView>()

        SoundsViewModel.Filter.values().forEach { filter ->
            val chip = SquircleTextView(context).apply {
                TextViewCompat.setTextAppearance(this, R.style.TextAppearance_Hush_Footnote)
                text = getString(labelFor(filter))
                gravity = Gravity.CENTER
                minHeight = Dimensions.dp(context, 32f).toInt()
                setPadding(
                    Dimensions.dp(context, 12f).toInt(),
                    0,
                    Dimensions.dp(context, 12f).toInt(),
                    0
                )
                cornerRadiusDp = 16f
                strokeWidthDp = 0f
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    viewModel.setFilter(filter)
                    binding.soundsList.scrollToPosition(0)
                }
            }
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = Dimensions.dp(context, 4f).toInt()
            }
            binding.chipsContainer.addView(chip, params)
            views[filter] = chip
        }

        chipViews = views
        renderChips(viewModel.uiState.value.filter)
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state -> render(state) }
            }
        }
    }

    private fun render(state: SoundsViewModel.UiState) {
        if (state.syncError != shownSyncError) {
            if (state.syncError != null) showMessage(R.string.sounds_sync_failed)
            shownSyncError = state.syncError
        }

        binding.lastUpdated.text = lastUpdatedLabel(state.lastUpdated)
        binding.offlinePill.isVisible = !state.isOnline
        binding.swipeRefresh.isEnabled = !state.isInitialLoading
        binding.swipeRefresh.isRefreshing = state.isRefreshing && !state.isInitialLoading
        binding.skeleton.root.isVisible = state.isInitialLoading
        binding.soundsList.isVisible = !state.isInitialLoading

        val empty = !state.isInitialLoading && state.sounds.isEmpty()
        binding.emptyState.isVisible = empty
        if (empty) {
            val favourites = state.filter == SoundsViewModel.Filter.Favourites
            binding.emptyTitle.setText(
                if (favourites) R.string.sounds_favorites_empty_title else R.string.sounds_empty_title
            )
            binding.emptyBody.setText(
                if (favourites) R.string.sounds_favorites_empty_body else R.string.sounds_empty_body
            )
        }

        renderChips(state.filter)
        adapter.setPlayerLevel(state.playerLevel)
        adapter.setPreviewState(state.previewPlayingId, state.previewIsPlaying)
        adapter.submitList(state.sounds)
    }

    private fun renderChips(selected: SoundsViewModel.Filter) {
        chipViews.forEach { (filter, chip) ->
            val isSelected = filter == selected
            chip.fillColor = color(if (isSelected) R.color.textPrimary else R.color.transparent)
            chip.strokeColor = color(R.color.transparent)
            chip.setTextColor(color(if (isSelected) R.color.bg else R.color.textSecondary))
            chip.isSelected = isSelected
        }
    }

    private fun openDetail(sound: Sound, waveformView: View) {
        if (navigatingToDetail) return
        navigatingToDetail = true
        val navExtras = FragmentNavigator.Extras.Builder()
            .addSharedElement(waveformView, "wave_${sound.id}")
            .build()
        findNavController().navigate(
            R.id.action_sounds_to_detail,
            bundleOf("soundId" to sound.id),
            null,
            navExtras
        )
    }

    private fun lastUpdatedLabel(epochMillis: Long?): String {
        if (epochMillis == null || epochMillis <= 0L) {
            return getString(R.string.offline_last_updated, getString(R.string.offline_now))
        }
        val elapsedMinutes = ((System.currentTimeMillis() - epochMillis).coerceAtLeast(0L)) / 60_000L
        val relative = when {
            elapsedMinutes < 1L -> getString(R.string.offline_now)
            elapsedMinutes < 60L -> getString(R.string.offline_minutes_ago, elapsedMinutes.toInt())
            elapsedMinutes < 60L * 24L ->
                getString(R.string.offline_hours_ago, (elapsedMinutes / 60L).toInt())
            else ->
                getString(R.string.offline_days_ago, (elapsedMinutes / (60L * 24L)).toInt())
        }
        return getString(R.string.offline_last_updated, relative)
    }

    private fun showMessage(@StringRes message: Int) {
        val root = _binding?.root ?: return
        Snackbar.make(root, getString(message), Snackbar.LENGTH_SHORT)
            .setBackgroundTint(color(R.color.surface2))
            .setTextColor(color(R.color.textPrimary))
            .show()
    }

    private fun color(@ColorRes id: Int): Int = ContextCompat.getColor(requireContext(), id)

    @StringRes
    private fun labelFor(filter: SoundsViewModel.Filter): Int = when (filter) {
        SoundsViewModel.Filter.All -> R.string.sounds_filter_all
        SoundsViewModel.Filter.Nature -> R.string.sounds_filter_nature
        SoundsViewModel.Filter.Urban -> R.string.sounds_filter_urban
        SoundsViewModel.Filter.Noise -> R.string.sounds_filter_noise
        SoundsViewModel.Filter.Favourites -> R.string.sounds_filter_favorites
    }
}
