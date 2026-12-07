package com.hush.focus.app.javaport;

import android.content.Context;

import androidx.annotation.Nullable;

import com.hush.focus.data.local.javaport.AppSettings;
import com.hush.focus.data.local.javaport.SettingsStore;
import com.hush.focus.data.repo.javaport.AuthRepository;

/**
 * Blocking access to the DataStore-backed settings for the Java components.
 *
 * <p>After the Kotlin app is removed this is the only owner of
 * {@code hush_settings}. Call off the main thread: the RxDataStore reads and
 * writes block here.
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
            // A lost preference write is better than crashing the UI.
        }
    }

    public void setDefaultStrict(boolean strict) {
        try {
            javaStore.setDefaultStrict(strict).blockingAwait();
        } catch (RuntimeException ignored) {
            // See setOnboardingDone.
        }
    }

    public void setGraceSec(int seconds) {
        try {
            javaStore.setGraceSec(seconds).blockingAwait();
        } catch (RuntimeException ignored) {
            // See setOnboardingDone.
        }
    }

    public void setHaptics(boolean enabled) {
        try {
            javaStore.setHaptics(enabled).blockingAwait();
        } catch (RuntimeException ignored) {
            // See setOnboardingDone.
        }
    }

    public void setSoundOnStart(boolean enabled) {
        try {
            javaStore.setSoundOnStart(enabled).blockingAwait();
        } catch (RuntimeException ignored) {
            // See setOnboardingDone.
        }
    }

    public void setPendingSound(@Nullable Long id) {
        try {
            javaStore.setPendingSound(id).blockingAwait();
        } catch (RuntimeException ignored) {
            // See setOnboardingDone.
        }
    }

    @Override
    public void setKeepSignedIn(boolean keep) {
        try {
            javaStore.setKeepSignedIn(keep).blockingAwait();
        } catch (RuntimeException ignored) {
            // See setOnboardingDone.
        }
    }

    @Override
    public void setSignedInUserId(@Nullable Long id) {
        try {
            javaStore.setSignedInUserId(id).blockingAwait();
        } catch (RuntimeException ignored) {
            // See setOnboardingDone.
        }
    }

    public void setActiveSessionSnapshot(@Nullable String json) {
        try {
            javaStore.setActiveSessionSnapshot(json).blockingAwait();
        } catch (RuntimeException ignored) {
            // Losing the resume marker is better than crashing the session.
        }
    }
}
