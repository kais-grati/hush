package com.hush.focus.session;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.Objects;

/**
 * Enough of a session to recover it after process death. Field names match the
 */
public final class SessionSnapshot {

    @SerializedName("startedAt")
    private final long startedAt;

    @SerializedName("plannedSec")
    private final int plannedSec;

    @SerializedName("soundId")
    @Nullable
    private final Long soundId;

    @SerializedName("strict")
    private final boolean strict;

    @SerializedName("graceSec")
    private final int graceSec;



    /**
     * Creates a new SessionSnapshot instance.
     *
     * @param startedAt the started at
     * @param plannedSec the planned sec
     * @param soundId sound identifier
     * @param strict whether strict mode is enabled
     * @param graceSec the grace sec
     */
    public SessionSnapshot(
            long startedAt,
            int plannedSec,
            @Nullable Long soundId,
            boolean strict,
            int graceSec
    ) {
        this.startedAt = startedAt;
        this.plannedSec = plannedSec;
        this.soundId = soundId;
        this.strict = strict;
        this.graceSec = graceSec;
    }

    public long getStartedAt() {
        return startedAt;
    }

    public int getPlannedSec() {
        return plannedSec;
    }

    @Nullable
    public Long getSoundId() {
        return soundId;
    }

    public boolean isStrict() {
        return strict;
    }

    public int getGraceSec() {
        return graceSec;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SessionSnapshot)) {
            return false;
        }
        SessionSnapshot that = (SessionSnapshot) other;
        return startedAt == that.startedAt
                && plannedSec == that.plannedSec
                && strict == that.strict
                && graceSec == that.graceSec
                && Objects.equals(soundId, that.soundId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(startedAt, plannedSec, soundId, strict, graceSec);
    }

    @Override
    public String toString() {
        return "SessionSnapshot("
                + "startedAt=" + startedAt
                + ", plannedSec=" + plannedSec
                + ", soundId=" + soundId
                + ", strict=" + strict
                + ", graceSec=" + graceSec
                + ")";
    }
}
