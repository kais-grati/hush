package com.hush.focus.ui.history;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.hush.focus.R;
import com.hush.focus.data.local.Session;
import com.hush.focus.databinding.ItemHistorySessionBinding;
import com.hush.focus.ui.design.Formats;

/**
 * Adapter that binds history items to a RecyclerView.
 */
public class HistoryAdapter extends ListAdapter<HistoryRow, HistoryAdapter.SessionViewHolder> {



    /**
     * Callback for session click actions.
     */
    public interface OnSessionClick {



        /**
         * Handles click.
         *
         * @param sessionId the session id
         */
        void onClick(long sessionId);
    }

    private final OnSessionClick onClick;

    public HistoryAdapter(OnSessionClick onClick) {
        super(DIFF);
        this.onClick = onClick;
        setHasStableIds(true);
    }

    @Override
    public long getItemId(int position) {
        return getItem(position).getSession().id;
    }



    /**
     * Handles create view holder.
     *
     * @param parent parent view
     * @param viewType the view type
     * @return the resulting value
     */
    @NonNull
    @Override
    public SessionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemHistorySessionBinding binding = ItemHistorySessionBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new SessionViewHolder(binding);
    }



    /**
     * Handles bind view holder.
     *
     * @param holder the holder
     * @param position item position
     */
    @Override
    public void onBindViewHolder(@NonNull SessionViewHolder holder, int position) {
        holder.bind(getItem(position));
    }



    /**
     * ViewHolder that holds views for session view.
     */
    public final class SessionViewHolder extends RecyclerView.ViewHolder {

        private final ItemHistorySessionBinding binding;

        private SessionViewHolder(ItemHistorySessionBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }



        /**
         * Binds the data to its view.
         *
         * @param row the row
         */
        private void bind(HistoryRow row) {
            android.content.Context context = binding.getRoot().getContext();
            Session session = row.getSession();
            String soundName = row.getSoundName() != null && !row.getSoundName().trim().isEmpty()
                    ? row.getSoundName()
                    : context.getString(R.string.summary_title);

            binding.sessionTitle.setText(soundName);
            binding.sessionDate.setText(Formats.dateTime(session.startedAt));
            binding.sessionDuration.setText(Formats.durationMinutes(session.faceDownSec));
            binding.sessionScore.setText(context.getString(R.string.history_score, session.score));

            boolean hasStrikes = session.strikes > 0;
            binding.sessionStrikes.setVisibility(hasStrikes ? android.view.View.VISIBLE : android.view.View.GONE);
            binding.sessionStrikes.setText(hasStrikes
                    ? context.getResources().getQuantityString(
                    R.plurals.timer_strikes,
                    session.strikes,
                    session.strikes
            )
                    : "");

            binding.getRoot().setOnClickListener(v -> onClick.onClick(session.id));
        }
    }

    private static final DiffUtil.ItemCallback<HistoryRow> DIFF =
            new DiffUtil.ItemCallback<HistoryRow>() {
                @Override
                public boolean areItemsTheSame(@NonNull HistoryRow oldItem, @NonNull HistoryRow newItem) {
                    return oldItem.getSession().id == newItem.getSession().id;
                }

                @Override
                public boolean areContentsTheSame(@NonNull HistoryRow oldItem, @NonNull HistoryRow newItem) {
                    return HistoryRow.sameSession(oldItem.getSession(), newItem.getSession())
                            && java.util.Objects.equals(oldItem.getSoundName(), newItem.getSoundName());
                }
            };
}
