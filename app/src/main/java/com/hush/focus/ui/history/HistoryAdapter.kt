package com.hush.focus.ui.history

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.hush.focus.R
import com.hush.focus.data.local.Session
import com.hush.focus.databinding.ItemHistorySessionBinding
import com.hush.focus.ui.design.Formats

data class HistoryRow(
    val session: Session,
    val soundName: String?
)

class HistoryAdapter(
    private val onClick: (Long) -> Unit
) : ListAdapter<HistoryRow, HistoryAdapter.SessionViewHolder>(Diff) {

    init {
        setHasStableIds(true)
    }

    override fun getItemId(position: Int): Long = getItem(position).session.id

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SessionViewHolder {
        val binding = ItemHistorySessionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return SessionViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SessionViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class SessionViewHolder(
        private val binding: ItemHistorySessionBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(row: HistoryRow) {
            val context = binding.root.context
            val session = row.session
            val soundName = row.soundName?.takeIf { it.isNotBlank() }
                ?: context.getString(R.string.summary_title)

            binding.sessionTitle.text = soundName
            binding.sessionDate.text = Formats.dateTime(session.startedAt)
            binding.sessionDuration.text = Formats.durationMinutes(session.faceDownSec.toLong())
            binding.sessionScore.text = context.getString(R.string.history_score, session.score)

            val hasStrikes = session.strikes > 0
            binding.sessionStrikes.isVisible = hasStrikes
            binding.sessionStrikes.text = if (hasStrikes) {
                context.resources.getQuantityString(
                    R.plurals.timer_strikes,
                    session.strikes,
                    session.strikes
                )
            } else {
                ""
            }

            binding.root.setOnClickListener { onClick(session.id) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<HistoryRow>() {
        override fun areItemsTheSame(oldItem: HistoryRow, newItem: HistoryRow): Boolean =
            oldItem.session.id == newItem.session.id

        override fun areContentsTheSame(oldItem: HistoryRow, newItem: HistoryRow): Boolean =
            oldItem == newItem
    }
}
