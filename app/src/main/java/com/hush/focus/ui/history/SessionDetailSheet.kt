package com.hush.focus.ui.history

import android.os.Bundle
import android.text.TextUtils
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.hush.focus.R
import com.hush.focus.data.local.Pickup
import com.hush.focus.databinding.BottomSheetSessionBinding
import com.hush.focus.ui.design.Formats
import com.hush.focus.ui.design.HushSheets
import com.hush.focus.ui.design.hideKeyboard
import kotlinx.coroutines.launch

class SessionDetailSheet : BottomSheetDialogFragment() {

    companion object {
        const val TAG = "SessionDetailSheet"
        const val REQUEST_KEY = "history_refresh"

        private const val ARG_SESSION_ID = "session_id"

        fun newInstance(sessionId: Long): SessionDetailSheet =
            SessionDetailSheet().apply {
                arguments = bundleOf(ARG_SESSION_ID to sessionId)
            }
    }

    private var _binding: BottomSheetSessionBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SessionSheetViewModel by viewModels()

    private val sessionId: Long by lazy {
        requireArguments().getLong(ARG_SESSION_ID, -1L)
    }

    private var noteInitialized = false
    private var pickupsInitialized = false
    private var lastPickups: List<Pickup> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetSessionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (sessionId <= 0L) {
            dismissAllowingStateLoss()
            return
        }

        noteInitialized = false
        pickupsInitialized = false
        lastPickups = emptyList()

        viewModel.load(sessionId)
        binding.saveNoteButton.setOnClickListener { saveNote() }
        binding.deleteButton.setOnClickListener { confirmDelete() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state -> render(state) }
            }
        }
    }

    private fun render(state: SessionDetailUiState) {
        val session = state.session ?: return
        val context = requireContext()

        binding.sheetDate.text = Formats.dateTime(session.startedAt)
        binding.sheetSound.text = state.soundName.orEmpty()
        binding.sheetSound.isVisible = !state.soundName.isNullOrBlank()
        binding.sheetStatus.text = getString(
            if (session.completed) R.string.history_status_completed
            else R.string.history_status_incomplete
        )
        binding.sheetStatus.setTextColor(
            ContextCompat.getColor(
                context,
                if (session.completed) R.color.accent else R.color.alert
            )
        )
        binding.strictBadge.isVisible = session.strict
        binding.scoreValue.text = getString(R.string.history_score, session.score)
        binding.metaDuration.text = Formats.durationMinutes(session.faceDownSec.toLong())
        binding.metaStrikes.text = if (session.strikes <= 0) {
            getString(R.string.timer_strikes_none)
        } else {
            resources.getQuantityString(
                R.plurals.timer_strikes,
                session.strikes,
                session.strikes
            )
        }

        if (!noteInitialized) {
            binding.noteInput.setText(session.note.orEmpty())
            noteInitialized = true
        }

        if (!pickupsInitialized || state.pickups != lastPickups) {
            pickupsInitialized = true
            lastPickups = state.pickups
            renderPickups(state.pickups)
        }
    }

    private fun renderPickups(pickups: List<Pickup>) {
        binding.pickupsContainer.removeAllViews()
        binding.pickupsEmpty.isVisible = pickups.isEmpty()
        if (pickups.isEmpty()) return

        val context = requireContext()
        val rowPadding = resources.getDimensionPixelSize(R.dimen.space_8)
        for (pickup in pickups) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                setPadding(0, rowPadding, 0, rowPadding)
            }

            val time = TextView(context).apply {
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
                )
                setTextAppearance(R.style.TextAppearance_Hush_Subhead)
                text = context.getString(
                    R.string.history_pickup,
                    Formats.hourMinute(pickup.timestamp)
                )
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }

            val label = context.getString(
                if (pickup.wasStrike) R.string.history_pickup_strike
                else R.string.history_pickup_return
            )
            val detail = TextView(context).apply {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                setTextAppearance(R.style.TextAppearance_Hush_Footnote)
                text = context.getString(
                    R.string.history_pickup_detail,
                    (pickup.durationMs / 1000L).coerceAtLeast(0L),
                    label
                )
                gravity = Gravity.END
                setTextColor(
                    ContextCompat.getColor(
                        context,
                        if (pickup.wasStrike) R.color.alert else R.color.textTertiary
                    )
                )
            }

            row.addView(time)
            row.addView(detail)
            binding.pickupsContainer.addView(row)
        }
    }

    private fun saveNote() {
        val note = binding.noteInput.text?.toString().orEmpty()
        val appContext = requireContext().applicationContext
        binding.noteInput.clearFocus()
        binding.noteInput.hideKeyboard()
        viewModel.saveNote(note) {
            Toast.makeText(appContext, R.string.history_session_saved, Toast.LENGTH_SHORT).show()
        }
    }

    private fun confirmDelete() {
        HushSheets.confirm(
            context = requireContext(),
            title = getString(R.string.history_delete_title),
            message = getString(R.string.history_delete_message),
            confirmLabel = getString(R.string.action_delete),
            destructive = true,
            onConfirm = { deleteSession() }
        )
    }

    private fun deleteSession() {
        val appContext = requireContext().applicationContext
        val manager = parentFragmentManager
        viewModel.delete {
            manager.setFragmentResult(REQUEST_KEY, bundleOf())
            Toast.makeText(appContext, R.string.history_session_deleted, Toast.LENGTH_SHORT).show()
            if (isAdded) dismissAllowingStateLoss()
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
