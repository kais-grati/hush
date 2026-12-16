package com.hush.focus.domain;

/**
 * Data model that holds session metrics values.
 */
public final class SessionMetrics {
    private final int plannedSec;
    private final long faceDownSec;
    private final long awaySec;
    private final int strikes;
    private final int graceReturns;
    private final int tokensUsed;
    private final int penaltySec;
    private final boolean completed;
    private final boolean strict;



    /**
     * Creates a new SessionMetrics instance.
     *
     * @param plannedSec the planned sec
     * @param faceDownSec the face down sec
     * @param awaySec the away sec
     * @param strikes the strikes
     * @param graceReturns the grace returns
     * @param tokensUsed the tokens used
     * @param penaltySec the penalty sec
     * @param completed the completed
     * @param strict whether strict mode is enabled
     */
    public SessionMetrics(
            int plannedSec,
            long faceDownSec,
            long awaySec,
            int strikes,
            int graceReturns,
            int tokensUsed,
            int penaltySec,
            boolean completed,
            boolean strict
    ) {
        this.plannedSec = plannedSec;
        this.faceDownSec = faceDownSec;
        this.awaySec = awaySec;
        this.strikes = strikes;
        this.graceReturns = graceReturns;
        this.tokensUsed = tokensUsed;
        this.penaltySec = penaltySec;
        this.completed = completed;
        this.strict = strict;
    }

    public int getPlannedSec() {
        return plannedSec;
    }

    public long getFaceDownSec() {
        return faceDownSec;
    }

    public long getAwaySec() {
        return awaySec;
    }

    public int getStrikes() {
        return strikes;
    }

    public int getGraceReturns() {
        return graceReturns;
    }

    public int getTokensUsed() {
        return tokensUsed;
    }

    public int getPenaltySec() {
        return penaltySec;
    }

    public boolean getCompleted() {
        return completed;
    }

    public boolean getStrict() {
        return strict;
    }



    /**
     * Returns a copy of this value.
     *
     * @param plannedSec the planned sec
     * @param faceDownSec the face down sec
     * @param awaySec the away sec
     * @param strikes the strikes
     * @param graceReturns the grace returns
     * @param tokensUsed the tokens used
     * @param penaltySec the penalty sec
     * @param completed the completed
     * @param strict whether strict mode is enabled
     * @return the resulting value
     */
    public SessionMetrics copy(
            int plannedSec,
            long faceDownSec,
            long awaySec,
            int strikes,
            int graceReturns,
            int tokensUsed,
            int penaltySec,
            boolean completed,
            boolean strict
    ) {
        return new SessionMetrics(
                plannedSec,
                faceDownSec,
                awaySec,
                strikes,
                graceReturns,
                tokensUsed,
                penaltySec,
                completed,
                strict
        );
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SessionMetrics)) {
            return false;
        }
        SessionMetrics that = (SessionMetrics) other;
        return plannedSec == that.plannedSec
                && faceDownSec == that.faceDownSec
                && awaySec == that.awaySec
                && strikes == that.strikes
                && graceReturns == that.graceReturns
                && tokensUsed == that.tokensUsed
                && penaltySec == that.penaltySec
                && completed == that.completed
                && strict == that.strict;
    }

    @Override
    public int hashCode() {
        int result = Integer.hashCode(plannedSec);
        result = 31 * result + Long.hashCode(faceDownSec);
        result = 31 * result + Long.hashCode(awaySec);
        result = 31 * result + Integer.hashCode(strikes);
        result = 31 * result + Integer.hashCode(graceReturns);
        result = 31 * result + Integer.hashCode(tokensUsed);
        result = 31 * result + Integer.hashCode(penaltySec);
        result = 31 * result + Boolean.hashCode(completed);
        result = 31 * result + Boolean.hashCode(strict);
        return result;
    }

    @Override
    public String toString() {
        return "SessionMetrics("
                + "plannedSec=" + plannedSec
                + ", faceDownSec=" + faceDownSec
                + ", awaySec=" + awaySec
                + ", strikes=" + strikes
                + ", graceReturns=" + graceReturns
                + ", tokensUsed=" + tokensUsed
                + ", penaltySec=" + penaltySec
                + ", completed=" + completed
                + ", strict=" + strict
                + ")";
    }
}
