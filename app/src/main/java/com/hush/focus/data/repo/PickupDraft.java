package com.hush.focus.data.repo;

import java.util.Objects;

/**
 * Input values for one pickup event.
 */
public final class PickupDraft {

    private final long timestamp;
    private final long durationMs;
    private final boolean wasStrike;
    private final int penaltySec;



    /**
     * Creates a new PickupDraft instance.
     *
     * @param timestamp the timestamp
     * @param durationMs the duration ms
     * @param wasStrike the was strike
     * @param penaltySec the penalty sec
     */
    public PickupDraft(long timestamp, long durationMs, boolean wasStrike, int penaltySec) {
        this.timestamp = timestamp;
        this.durationMs = durationMs;
        this.wasStrike = wasStrike;
        this.penaltySec = penaltySec;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public boolean isWasStrike() {
        return wasStrike;
    }

    public int getPenaltySec() {
        return penaltySec;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof PickupDraft)) {
            return false;
        }
        PickupDraft that = (PickupDraft) other;
        return timestamp == that.timestamp
                && durationMs == that.durationMs
                && wasStrike == that.wasStrike
                && penaltySec == that.penaltySec;
    }

    @Override
    public int hashCode() {
        return Objects.hash(timestamp, durationMs, wasStrike, penaltySec);
    }

    @Override
    public String toString() {
        return "PickupDraft("
                + "timestamp=" + timestamp
                + ", durationMs=" + durationMs
                + ", wasStrike=" + wasStrike
                + ", penaltySec=" + penaltySec
                + ")";
    }
}
