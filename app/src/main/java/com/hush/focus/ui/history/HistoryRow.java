package com.hush.focus.ui.history;

import androidx.annotation.Nullable;

import com.hush.focus.data.local.Session;

import java.util.Objects;

/**
 * Data model that holds history row values.
 */
public final class HistoryRow {

    private final Session session;
    @Nullable
    private final String soundName;

    public HistoryRow(Session session, @Nullable String soundName) {
        this.session = session;
        this.soundName = soundName;
    }

    public Session getSession() {
        return session;
    }

    @Nullable
    public String getSoundName() {
        return soundName;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof HistoryRow)) {
            return false;
        }
        HistoryRow that = (HistoryRow) other;
        return sameSession(session, that.session) && Objects.equals(soundName, that.soundName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(session.id, soundName);
    }



    /**
     * Same session.
     *
     * @param a the a
     * @param b the b
     * @return true when the condition holds
     */
    static boolean sameSession(Session a, Session b) {
        if (a == b) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        return a.id == b.id
                && Objects.equals(a.soundId, b.soundId)
                && a.startedAt == b.startedAt
                && a.endedAt == b.endedAt
                && a.plannedSec == b.plannedSec
                && a.faceDownSec == b.faceDownSec
                && a.awaySec == b.awaySec
                && a.strikes == b.strikes
                && a.graceReturns == b.graceReturns
                && a.tokensUsed == b.tokensUsed
                && a.penaltySec == b.penaltySec
                && a.score == b.score
                && a.xpEarned == b.xpEarned
                && a.strict == b.strict
                && a.completed == b.completed
                && Objects.equals(a.note, b.note);
    }
}
