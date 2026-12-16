package com.hush.focus.domain;

/**
 * Data model that holds pickup event values.
 */
public final class PickupEvent {
    private final long wallClockMillis;
    private final long durationMs;
    private final boolean wasStrike;
    private final int penaltySec;



    /**
     * Creates a new PickupEvent instance.
     *
     * @param wallClockMillis the wall clock millis
     * @param durationMs the duration ms
     * @param wasStrike the was strike
     * @param penaltySec the penalty sec
     */
    public PickupEvent(long wallClockMillis, long durationMs, boolean wasStrike, int penaltySec) {
        this.wallClockMillis = wallClockMillis;
        this.durationMs = durationMs;
        this.wasStrike = wasStrike;
        this.penaltySec = penaltySec;
    }

    public long getWallClockMillis() {
        return wallClockMillis;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public boolean getWasStrike() {
        return wasStrike;
    }

    public int getPenaltySec() {
        return penaltySec;
    }



    /**
     * Returns a copy of this value.
     *
     * @param wallClockMillis the wall clock millis
     * @param durationMs the duration ms
     * @param wasStrike the was strike
     * @param penaltySec the penalty sec
     * @return the resulting value
     */
    public PickupEvent copy(
            long wallClockMillis,
            long durationMs,
            boolean wasStrike,
            int penaltySec
    ) {
        return new PickupEvent(wallClockMillis, durationMs, wasStrike, penaltySec);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof PickupEvent)) {
            return false;
        }
        PickupEvent that = (PickupEvent) other;
        return wallClockMillis == that.wallClockMillis
                && durationMs == that.durationMs
                && wasStrike == that.wasStrike
                && penaltySec == that.penaltySec;
    }

    @Override
    public int hashCode() {
        int result = Long.hashCode(wallClockMillis);
        result = 31 * result + Long.hashCode(durationMs);
        result = 31 * result + Boolean.hashCode(wasStrike);
        result = 31 * result + Integer.hashCode(penaltySec);
        return result;
    }

    @Override
    public String toString() {
        return "PickupEvent("
                + "wallClockMillis=" + wallClockMillis
                + ", durationMs=" + durationMs
                + ", wasStrike=" + wasStrike
                + ", penaltySec=" + penaltySec
                + ")";
    }
}
