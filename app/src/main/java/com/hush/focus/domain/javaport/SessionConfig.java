package com.hush.focus.domain.javaport;

/** Immutable session settings; Java equivalent of the Kotlin data class. */
public final class SessionConfig {
    private final int plannedSec;
    private final Long soundId;
    private final boolean strict;
    private final int graceSec;

    public SessionConfig(int plannedSec, Long soundId, boolean strict, int graceSec) {
        this.plannedSec = plannedSec;
        this.soundId = soundId;
        this.strict = strict;
        this.graceSec = graceSec;
    }

    public int getPlannedSec() {
        return plannedSec;
    }

    public Long getSoundId() {
        return soundId;
    }

    public boolean getStrict() {
        return strict;
    }

    public int getGraceSec() {
        return graceSec;
    }

    public SessionConfig copy(int plannedSec, Long soundId, boolean strict, int graceSec) {
        return new SessionConfig(plannedSec, soundId, strict, graceSec);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SessionConfig)) {
            return false;
        }
        SessionConfig that = (SessionConfig) other;
        return plannedSec == that.plannedSec
                && strict == that.strict
                && graceSec == that.graceSec
                && (soundId == null ? that.soundId == null : soundId.equals(that.soundId));
    }

    @Override
    public int hashCode() {
        int result = Integer.hashCode(plannedSec);
        result = 31 * result + (soundId == null ? 0 : soundId.hashCode());
        result = 31 * result + Boolean.hashCode(strict);
        result = 31 * result + Integer.hashCode(graceSec);
        return result;
    }

    @Override
    public String toString() {
        return "SessionConfig("
                + "plannedSec=" + plannedSec
                + ", soundId=" + soundId
                + ", strict=" + strict
                + ", graceSec=" + graceSec
                + ")";
    }
}
