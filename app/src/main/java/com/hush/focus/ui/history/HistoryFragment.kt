package com.hush.focus.ui.history

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.hush.focus.R
import com.hush.focus.databinding.FragmentHistoryBinding
import com.hush.focus.share.ShareText
import com.hush.focus.ui.design.Formats
import kotlinx.coroutines.launch

class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HistoryViewModel by viewModels()
    private lateinit var adapter: HistoryAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = HistoryAdapter { sessionId -> openSession(sessionId) }
        binding.sessionsList.layoutManager = LinearLayoutManager(requireContext())
        binding.sessionsList.adapter = adapter
        binding.sessionsList.itemAnimator = null
        binding.emptyText.text = getString(R.string.history_empty_title) +
            " " + getString(R.string.history_empty_body)
        binding.shareButton.setOnClickListener { shareWeek() }

        childFragmentManager.setFragmentResultListener(
            SessionDetailSheet.REQUEST_KEY,
            viewLifecycleOwner
        ) { _, _ ->
            viewModel.refreshPickups()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state -> render(state) }
            }
        }
    }

    private fun render(state: HistoryUiState) {
        if (!state.loaded) return

        val hasSessions = state.sessions.isNotEmpty()
        binding.contentGroup.isVisible = hasSessions
        binding.emptyText.isVisible = !hasSessions
        if (!hasSessions) {
            adapter.submitList(emptyList())
            return
        }

        binding.weekMinutes.text = getString(R.string.history_week_minutes, state.weekMinutes)
        val sessionLabel = resources.getQuantityString(
            R.plurals.history_week_sessions,
            state.weekSessionCount,
            state.weekSessionCount
        )
        binding.weekCaption.text = getString(
            R.string.history_week_caption_format,
            sessionLabel,
            ShareText.formatFocused(state.weekFocusSec)
        )
        binding.weekBars.setData(state.weekBars)
        binding.heatmap.setCounts(state.pickupsByHour)
        binding.recordLongestValue.text = Formats.durationMinutes(state.longestSessionSec.toLong())
        binding.recordStreakValue.text = resources.getQuantityString(R.plurals.history_days_value, state.bestStreak, state.bestStreak)
        binding.recordScoreValue.text = getString(R.string.history_score, state.bestScore)

        adapter.submitList(
            state.sessions.map { session ->
                HistoryRow(
                    session = session,
                    soundName = session.soundId?.let { id -> state.soundNames[id] }
                )
            }
        )
    }

    private fun shareWeek() {
        val state = viewModel.uiState.value
        ShareText.shareWeek(requireContext(), state.sessions, state.bestStreak)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPickups()
    }

    private fun openSession(sessionId: Long) {
        if (childFragmentManager.isStateSaved) return
        if (childFragmentManager.findFragmentByTag(SessionDetailSheet.TAG) == null) {
            SessionDetailSheet.newInstance(sessionId)
                .show(childFragmentManager, SessionDetailSheet.TAG)
        }
    }

    override fun onDestroyView() {
        binding.sessionsList.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
