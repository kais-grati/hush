package com.hush.focus.data.local;

import androidx.annotation.Nullable;

import java.util.Objects;

/**
 * Data model that holds app settings values.
 */
public final class AppSettings {

    private final boolean onboardingDone;
    private final boolean defaultStrict;
    private final int graceSec;
    private final boolean haptics;
    private final boolean soundOnStart;
    @Nullable
    private final Long pendingSoundId;
    private final boolean keepSignedIn;
    @Nullable
    private final Long signedInUserId;
    @Nullable
    private final String lastReminderDate;
    @Nullable
    private final String activeSessionSnapshot;

    public AppSettings() {
        this(false, false, 10, true, true, null, false, null, null, null);
    }



    /**
     * Creates a new AppSettings instance.
     *
     * @param onboardingDone the onboarding done
     * @param defaultStrict the default strict
     * @param graceSec the grace sec
     * @param haptics the haptics
     * @param soundOnStart the sound on start
     * @param pendingSoundId the pending sound id
     * @param keepSignedIn the keep signed in
     * @param signedInUserId the signed in user id
     * @param lastReminderDate the last reminder date
     * @param activeSessionSnapshot the active session snapshot
     */
    public AppSettings(
            boolean onboardingDone,
            boolean defaultStrict,
            int graceSec,
            boolean haptics,
            boolean soundOnStart,
            @Nullable Long pendingSoundId,
            boolean keepSignedIn,
            @Nullable Long signedInUserId,
            @Nullable String lastReminderDate,
            @Nullable String activeSessionSnapshot
    ) {
        this.onboardingDone = onboardingDone;
        this.defaultStrict = defaultStrict;
        this.graceSec = graceSec;
        this.haptics = haptics;
        this.soundOnStart = soundOnStart;
        this.pendingSoundId = pendingSoundId;
        this.keepSignedIn = keepSignedIn;
        this.signedInUserId = signedInUserId;
        this.lastReminderDate = lastReminderDate;
        this.activeSessionSnapshot = activeSessionSnapshot;
    }

    public boolean isOnboardingDone() {
        return onboardingDone;
    }

    public boolean isDefaultStrict() {
        return defaultStrict;
    }

    public int getGraceSec() {
        return graceSec;
    }

    public boolean isHaptics() {
        return haptics;
    }

    public boolean isSoundOnStart() {
        return soundOnStart;
    }

    @Nullable
    public Long getPendingSoundId() {
        return pendingSoundId;
    }

    public boolean isKeepSignedIn() {
        return keepSignedIn;
    }

    @Nullable
    public Long getSignedInUserId() {
        return signedInUserId;
    }

    @Nullable
    public String getLastReminderDate() {
        return lastReminderDate;
    }

    @Nullable
    public String getActiveSessionSnapshot() {
        return activeSessionSnapshot;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof AppSettings)) {
            return false;
        }
        AppSettings that = (AppSettings) other;
        return onboardingDone == that.onboardingDone
                && defaultStrict == that.defaultStrict
                && graceSec == that.graceSec
                && haptics == that.haptics
                && soundOnStart == that.soundOnStart
                && keepSignedIn == that.keepSignedIn
                && Objects.equals(pendingSoundId, that.pendingSoundId)
                && Objects.equals(signedInUserId, that.signedInUserId)
                && Objects.equals(lastReminderDate, that.lastReminderDate)
                && Objects.equals(activeSessionSnapshot, that.activeSessionSnapshot);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                onboardingDone,
                defaultStrict,
                graceSec,
                haptics,
                soundOnStart,
                pendingSoundId,
                keepSignedIn,
                signedInUserId,
                lastReminderDate,
                activeSessionSnapshot
        );
    }

    @Override
    public String toString() {
        return "AppSettings("
                + "onboardingDone=" + onboardingDone
                + ", defaultStrict=" + defaultStrict
                + ", graceSec=" + graceSec
                + ", haptics=" + haptics
                + ", soundOnStart=" + soundOnStart
                + ", pendingSoundId=" + pendingSoundId
                + ", keepSignedIn=" + keepSignedIn
                + ", signedInUserId=" + signedInUserId
                + ", lastReminderDate=" + lastReminderDate
                + ", activeSessionSnapshot=" + activeSessionSnapshot
                + ")";
    }
}
