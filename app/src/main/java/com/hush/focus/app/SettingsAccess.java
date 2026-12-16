package com.hush.focus.app;

import android.content.Context;

import androidx.annotation.Nullable;

import com.hush.focus.data.local.AppSettings;
import com.hush.focus.data.local.SettingsStore;
import com.hush.focus.data.repo.AuthRepository;

/**
 * Access helper for settings.
 */
public final class SettingsAccess implements AuthRepository.SettingsPort {

    private final SettingsStore javaStore;

    SettingsAccess(Context context, SettingsStore javaStore) {
        this.javaStore = javaStore;
    }

    public boolean haptics() {
        AppSettings settings = current();
        return settings != null ? settings.isHaptics() : true;
    }

    @Nullable
    public AppSettings current() {
        try {
            return javaStore.current();
        } catch (RuntimeException error) {
            return new AppSettings();
        }
    }

    public void setOnboardingDone(boolean done) {
        try {
            javaStore.setOnboardingDone(done).blockingAwait();
        } catch (RuntimeException ignored) {

        }
    }

    public void setDefaultStrict(boolean strict) {
        try {
            javaStore.setDefaultStrict(strict).blockingAwait();
        } catch (RuntimeException ignored) {

        }
    }

    public void setGraceSec(int seconds) {
        try {
            javaStore.setGraceSec(seconds).blockingAwait();
        } catch (RuntimeException ignored) {

        }
    }

    public void setHaptics(boolean enabled) {
        try {
            javaStore.setHaptics(enabled).blockingAwait();
        } catch (RuntimeException ignored) {

        }
    }

    public void setSoundOnStart(boolean enabled) {
        try {
            javaStore.setSoundOnStart(enabled).blockingAwait();
        } catch (RuntimeException ignored) {

        }
    }

    public void setPendingSound(@Nullable Long id) {
        try {
            javaStore.setPendingSound(id).blockingAwait();
        } catch (RuntimeException ignored) {

        }
    }

    @Override
    public void setKeepSignedIn(boolean keep) {
        try {
            javaStore.setKeepSignedIn(keep).blockingAwait();
        } catch (RuntimeException ignored) {

        }
    }

    @Override
    public void setSignedInUserId(@Nullable Long id) {
        try {
            javaStore.setSignedInUserId(id).blockingAwait();
        } catch (RuntimeException ignored) {

        }
    }

    public void setActiveSessionSnapshot(@Nullable String json) {
        try {
            javaStore.setActiveSessionSnapshot(json).blockingAwait();
        } catch (RuntimeException ignored) {

        }
    }
}
