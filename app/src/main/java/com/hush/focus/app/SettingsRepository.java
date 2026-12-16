package com.hush.focus.app;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.hush.focus.data.local.AppSettings;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Reads and writes go through SettingsAccess, which reuses the live starts null so callers can
 * tell "not loaded yet" from the real defaults.
 */
public final class SettingsRepository {

    private final SettingsAccess access;
    private final ExecutorService executor;
    private final MutableLiveData<AppSettings> settings = new MutableLiveData<>();
    private final android.os.Handler mainHandler =
            new android.os.Handler(android.os.Looper.getMainLooper());



    /**
     * Creates a new SettingsRepository instance.
     *
     * @param access the access
     */
    public SettingsRepository(SettingsAccess access) {
        this.access = access;
        this.executor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "hush-settings");
            thread.setDaemon(true);
            return thread;
        });
        executor.execute(this::refreshNow);
    }

    public LiveData<AppSettings> getSettings() {
        return settings;
    }

    @Nullable
    public AppSettings getValue() {
        return settings.getValue();
    }

    @NonNull
    public AppSettings valueOrDefault() {
        AppSettings value = settings.getValue();
        return value != null ? value : new AppSettings();
    }

    public void refresh() {
        executor.execute(this::refreshNow);
    }

    public void setOnboardingDone(boolean done) {
        setOnboardingDone(done, null);
    }



    /**
     * Sets onboarding done.
     *
     * @param done the done
     * @param onWritten task to execute
     */
    public void setOnboardingDone(boolean done, @Nullable final Runnable onWritten) {
        executor.execute(() -> {
            try {
                access.setOnboardingDone(done);
            } finally {
                refreshNow();
                if (onWritten != null) {
                    mainHandler.post(onWritten);
                }
            }
        });
    }

    public void setDefaultStrict(boolean strict) {
        write(() -> access.setDefaultStrict(strict));
    }

    public void setGraceSec(int seconds) {
        write(() -> access.setGraceSec(seconds));
    }

    public void setHaptics(boolean enabled) {
        write(() -> access.setHaptics(enabled));
    }

    public void setSoundOnStart(boolean enabled) {
        write(() -> access.setSoundOnStart(enabled));
    }

    public void setPendingSound(@Nullable Long id) {
        write(() -> access.setPendingSound(id));
    }



    /**
     * Publishes an updated value to observers.
     *
     * @param update task to execute
     */
    private void write(Runnable update) {
        executor.execute(() -> {
            try {
                update.run();
            } finally {
                refreshNow();
            }
        });
    }

    private void refreshNow() {
        settings.postValue(access.current());
    }
}
