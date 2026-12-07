package com.hush.focus.ui.summary

import android.animation.ValueAnimator
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import com.hush.focus.R
import com.hush.focus.data.local.Session
import com.hush.focus.databinding.FragmentSessionSummaryBinding
import com.hush.focus.domain.LevelCurve
import com.hush.focus.share.ShareCardRenderer
import com.hush.focus.share.ShareText
import com.hush.focus.ui.design.Dimensions
import com.hush.focus.ui.design.Formats
import com.hush.focus.ui.design.HushSheets
import com.hush.focus.ui.design.Springs
import com.hush.focus.ui.design.hide
import com.hush.focus.ui.design.show
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class SessionSummaryFragment : Fragment() {

    private var _binding: FragmentSessionSummaryBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SessionSummaryViewModel by viewModels()

    private var uiState = SummaryUiState()
    private var animated = false
    private var scoreAnimator: ValueAnimator? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSessionSummaryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val sessionId = arguments?.getLong("sessionId", -1L) ?: -1L
        viewModel.load(sessionId)
        binding.scoreRing.strokeWidthDp = 6f
        binding.scoreRing.setProgressAnimated(0f, Springs.DAMPING_RING)

        binding.shareButton.setOnClickListener { shareCard() }
        binding.doneButton.setOnClickListener { done() }
        binding.saveNote.setOnClickListener { saveNote() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    uiState = state
                    render(state)
                }
            }
        }
    }

    private fun render(state: SummaryUiState) {
        if (state.loading) return
        val session = state.session
        if (session == null) {
            binding.summaryHeadline.text = getString(R.string.summary_empty_title)
            binding.summarySubline.text = getString(R.string.summary_empty_body)
            binding.scoreRing.isVisible = false
            binding.scoreValue.isVisible = false
            binding.shareButton.isVisible = false
            binding.saveNote.isVisible = false
            binding.timelineRow.isVisible = false
            binding.timelineCaption.isVisible = false
            binding.xpRow.isVisible = false
            binding.noteInput.isVisible = false
            return
        }
        binding.summaryDate.text = Formats.dateTime(session.startedAt)
        val focusedMinutes = (session.faceDownSec / 60).coerceAtLeast(0)
        binding.summaryHeadline.text = getString(
            R.string.summary_held,
            Formats.durationMinutes(session.faceDownSec.toLong())
        )
        binding.summarySubline.text = state.sound?.let {
            getString(R.string.summary_sound_with, it.name)
        } ?: getString(R.string.summary_score_caption).let { "" }

        binding.xpValue.text = getString(R.string.summary_xp_gain, session.xpEarned)
        val player = state.player
        val level = player?.level ?: LevelCurve.levelForXp(player?.xp ?: 0L)
        val levelBefore = LevelCurve.levelForXp((player?.xp ?: 0L) - session.xpEarned)
        binding.levelUp.isVisible = level > levelBefore
        if (level > levelBefore) {
            binding.levelUp.text = getString(R.string.summary_level_up, level)
        }

        if (!binding.noteInput.hasFocus() && binding.noteInput.text.isEmpty()) {
            binding.noteInput.setText(session.note.orEmpty())
        }

        renderTimeline(session, state)
        if (!animated) {
            animated = true
            animateScore(session.score)
            Springs.springScale(binding.xpRow, 0.96f, 1f, Springs.DAMPING_CELEBRATE, 220f)
        }
    }

    private fun animateScore(score: Int) {
        scoreAnimator?.cancel()
        val animator = ValueAnimator.ofInt(0, score).apply {
            duration = 900
            addUpdateListener {
                binding.scoreValue.text = (it.animatedValue as Int).toString()
            }
            start()
        }
        scoreAnimator = animator
        binding.scoreRing.setProgressAnimated(score / 100f, Springs.DAMPING_CELEBRATE)
        binding.scoreRing.contentDescription = getString(R.string.summary_score_caption) + " " + score
    }

    private fun renderTimeline(session: Session, state: SummaryUiState) {
        val row = binding.timelineRow
        row.removeAllViews()
        val strikePickups = state.pickups.filter { it.wasStrike }
        if (strikePickups.isEmpty()) {
            val check = View(requireContext()).apply {
                background = androidx.core.content.res.ResourcesCompat.getDrawable(
                    resources,
                    R.drawable.ic_check,
                    requireContext().theme
                )
                contentDescription = getString(R.string.summary_clean)
            }
            val size = Dimensions.dp(requireContext(), 20f).toInt()
            row.addView(check, LinearLayout.LayoutParams(size, size).apply {
                marginEnd = Dimensions.dp(requireContext(), 10f).toInt()
            })
            binding.timelineCaption.text = getString(R.string.summary_clean)
            return
        }
        val dotSize = Dimensions.dp(requireContext(), 12f).toInt()
        strikePickups.forEachIndexed { index, pickup ->
            val dot = View(requireContext()).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(
                        ContextCompat.getColor(
                            requireContext(),
                            if (pickup.wasStrike) R.color.alert else R.color.accentDim
                        )
                    )
                }
                contentDescription = if (pickup.wasStrike) {
                    getString(R.string.summary_strike_dot, Formats.hourMinute(pickup.timestamp))
                } else {
                    getString(
                        R.string.summary_return_dot,
                        Formats.clockMs(pickup.durationMs)
                    )
                }
            }
            row.addView(dot, LinearLayout.LayoutParams(dotSize, dotSize).apply {
                marginEnd = Dimensions.dp(requireContext(), 8f).toInt()
            })
            if (index < strikePickups.size - 1) {
                val link = View(requireContext()).apply {
                    setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.hairline))
                }
                row.addView(link, LinearLayout.LayoutParams(
                    Dimensions.dp(requireContext(), 16f).toInt(),
                    Dimensions.dp(requireContext(), 1f).toInt()
                ).apply {
                    marginEnd = Dimensions.dp(requireContext(), 8f).toInt()
                    gravity = android.view.Gravity.CENTER_VERTICAL
                })
            }
        }
        binding.timelineCaption.text = if (session.strikes == 0) {
            getString(R.string.summary_clean)
        } else {
            resources.getQuantityString(R.plurals.timer_strikes, session.strikes, session.strikes)
        }
        binding.timelineCaption.contentDescription = (0 until strikePickups.size).joinToString(", ") {
            binding.timelineRow.getChildAt(it * 2)?.contentDescription ?: ""
        }
    }

    private fun saveNote() {
        viewModel.saveNote(binding.noteInput.text?.toString())
        Snackbar.make(binding.root, R.string.summary_note_saved, Snackbar.LENGTH_SHORT).show()
    }

    private fun shareCard() {
        val session = uiState.session ?: return
        saveNoteSilently()
        val player = uiState.player
        val level = player?.level ?: 1
        val streak = player?.streak ?: 0
        val shared = ShareCardRenderer.shareSessionCard(requireContext(), session, level, streak)
        if (!shared) {
            HushSheets.showActions(
                context = requireContext(),
                title = getString(R.string.summary_share_action),
                message = getString(R.string.summary_share_failed),
                actions = listOf(
                    HushSheets.Action(getString(R.string.action_ok), primary = true) {}
                )
            )
        }
    }

    private fun saveNoteSilently() {
        viewModel.saveNote(binding.noteInput.text?.toString())
    }

    private fun done() {
        saveNoteSilently()
        val options = NavOptions.Builder()
            .setPopUpTo(R.id.timerFragment, false)
            .setLaunchSingleTop(true)
            .build()
        findNavController().navigate(R.id.timerFragment, null, options)
    }

    override fun onDestroyView() {
        scoreAnimator?.cancel()
        _binding = null
        super.onDestroyView()
    }
}
