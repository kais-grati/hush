package com.hush.focus.data.repo.javaport;

import androidx.annotation.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Java mirror of the Kotlin {@code SessionDraft} data class. */
public final class SessionDraft {

    @Nullable
    private final Long soundId;
    private final long startedAt;
    private final long endedAt;
    private final int plannedSec;
    private final int faceDownSec;
    private final int awaySec;
    private final int strikes;
    private final int graceReturns;
    private final int tokensUsed;
    private final int penaltySec;
    private final boolean strict;
    private final List<PickupDraft> pickups;

    public SessionDraft(
            @Nullable Long soundId,
            long startedAt,
            long endedAt,
            int plannedSec,
            int faceDownSec,
            int awaySec,
            int strikes,
            int graceReturns,
            int tokensUsed,
            int penaltySec,
            boolean strict
    ) {
        this(soundId, startedAt, endedAt, plannedSec, faceDownSec, awaySec, strikes,
                graceReturns, tokensUsed, penaltySec, strict, Collections.emptyList());
    }

    public SessionDraft(
            @Nullable Long soundId,
            long startedAt,
            long endedAt,
            int plannedSec,
            int faceDownSec,
            int awaySec,
            int strikes,
            int graceReturns,
            int tokensUsed,
            int penaltySec,
            boolean strict,
            List<PickupDraft> pickups
    ) {
        this.soundId = soundId;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.plannedSec = plannedSec;
        this.faceDownSec = faceDownSec;
        this.awaySec = awaySec;
        this.strikes = strikes;
        this.graceReturns = graceReturns;
        this.tokensUsed = tokensUsed;
        this.penaltySec = penaltySec;
        this.strict = strict;
        this.pickups = pickups;
    }

    @Nullable
    public Long getSoundId() {
        return soundId;
    }

    public long getStartedAt() {
        return startedAt;
    }

    public long getEndedAt() {
        return endedAt;
    }

    public int getPlannedSec() {
        return plannedSec;
    }

    public int getFaceDownSec() {
        return faceDownSec;
    }

    public int getAwaySec() {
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

    public boolean isStrict() {
        return strict;
    }

    public List<PickupDraft> getPickups() {
        return pickups;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SessionDraft)) {
            return false;
        }
        SessionDraft that = (SessionDraft) other;
        return startedAt == that.startedAt
                && endedAt == that.endedAt
                && plannedSec == that.plannedSec
                && faceDownSec == that.faceDownSec
                && awaySec == that.awaySec
                && strikes == that.strikes
                && graceReturns == that.graceReturns
                && tokensUsed == that.tokensUsed
                && penaltySec == that.penaltySec
                && strict == that.strict
                && Objects.equals(soundId, that.soundId)
                && Objects.equals(pickups, that.pickups);
    }

    @Override
    public int hashCode() {
        return Objects.hash(soundId, startedAt, endedAt, plannedSec, faceDownSec, awaySec,
                strikes, graceReturns, tokensUsed, penaltySec, strict, pickups);
    }

    @Override
    public String toString() {
        return "SessionDraft("
                + "soundId=" + soundId
                + ", startedAt=" + startedAt
                + ", endedAt=" + endedAt
                + ", plannedSec=" + plannedSec
                + ", faceDownSec=" + faceDownSec
                + ", awaySec=" + awaySec
                + ", strikes=" + strikes
                + ", graceReturns=" + graceReturns
                + ", tokensUsed=" + tokensUsed
                + ", penaltySec=" + penaltySec
                + ", strict=" + strict
                + ", pickups=" + pickups
                + ")";
    }
}
