package com.hush.focus.data.local.javaport;

import android.content.Context;

import androidx.annotation.Nullable;
import androidx.datastore.preferences.core.MutablePreferences;
import androidx.datastore.preferences.core.Preferences;
import androidx.datastore.preferences.core.PreferencesFactory;
import androidx.datastore.preferences.core.PreferencesKeys;
import androidx.datastore.preferences.rxjava3.RxPreferenceDataStoreBuilder;
import androidx.datastore.rxjava3.RxDataStore;

import java.io.IOException;
import java.util.function.Consumer;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;

/**
 * Java port of the Kotlin SettingsStore.
 *
 * <p>Uses the same DataStore file ({@code hush_settings}) and the same preference
 * keys, so existing user data is read unchanged.
 */
public final class SettingsStore {

    private static final String DATASTORE_NAME = "hush_settings";

    private static final Preferences.Key<Boolean> ONBOARDING_DONE =
            PreferencesKeys.booleanKey("onboarding_done");
    private static final Preferences.Key<Boolean> DEFAULT_STRICT =
            PreferencesKeys.booleanKey("default_strict");
    private static final Preferences.Key<Integer> GRACE_SEC =
            PreferencesKeys.intKey("grace_sec");
    private static final Preferences.Key<Boolean> HAPTICS =
            PreferencesKeys.booleanKey("haptics");
    private static final Preferences.Key<Boolean> SOUND_ON_START =
            PreferencesKeys.booleanKey("sound_on_start");
    private static final Preferences.Key<Long> PENDING_SOUND_ID =
            PreferencesKeys.longKey("pending_sound_id");
    private static final Preferences.Key<Boolean> KEEP_SIGNED_IN =
            PreferencesKeys.booleanKey("keep_signed_in");
    private static final Preferences.Key<Long> SIGNED_IN_USER_ID =
            PreferencesKeys.longKey("signed_in_user_id");
    private static final Preferences.Key<String> LAST_REMINDER_DATE =
            PreferencesKeys.stringKey("last_reminder_date");
    private static final Preferences.Key<String> ACTIVE_SESSION_SNAPSHOT =
            PreferencesKeys.stringKey("active_session_snapshot");

    // DataStore allows only one active instance per file; the Kotlin delegate was a
    // singleton on Context, so the Java store keeps a process-wide singleton too.
    private static volatile RxDataStore<Preferences> sDataStore;

    private final Context context;

    public SettingsStore(Context context) {
        this.context = context.getApplicationContext();
    }

    public Flowable<AppSettings> settings() {
        return dataStore()
                .data()
                .onErrorResumeNext(error -> error instanceof IOException
                        ? Flowable.just(PreferencesFactory.createEmpty())
                        : Flowable.error(error))
                .map(SettingsStore::toSettings);
    }

    /**
     * Reads the latest settings synchronously. Blocks, so call it off the main
     * thread (the Kotlin version suspended instead).
     */
    public AppSettings current() {
        return settings().blockingFirst();
    }

    public Completable setOnboardingDone(boolean done) {
        return edit(preferences -> preferences.set(ONBOARDING_DONE, done));
    }

    public Completable setDefaultStrict(boolean strict) {
        return edit(preferences -> preferences.set(DEFAULT_STRICT, strict));
    }

    public Completable setGraceSec(int seconds) {
        return edit(preferences -> preferences.set(GRACE_SEC, clampGrace(seconds)));
    }

    public Completable setHaptics(boolean enabled) {
        return edit(preferences -> preferences.set(HAPTICS, enabled));
    }

    public Completable setSoundOnStart(boolean enabled) {
        return edit(preferences -> preferences.set(SOUND_ON_START, enabled));
    }

    public Completable setPendingSound(@Nullable Long id) {
        return edit(preferences -> {
            if (id == null) {
                preferences.remove(PENDING_SOUND_ID);
            } else {
                preferences.set(PENDING_SOUND_ID, id);
            }
        });
    }

    public Completable setKeepSignedIn(boolean keep) {
        return edit(preferences -> preferences.set(KEEP_SIGNED_IN, keep));
    }

    public Completable setSignedInUserId(@Nullable Long id) {
        return edit(preferences -> {
            if (id == null) {
                preferences.remove(SIGNED_IN_USER_ID);
                preferences.set(KEEP_SIGNED_IN, false);
            } else {
                preferences.set(SIGNED_IN_USER_ID, id);
            }
        });
    }

    public Completable setLastReminderDate(String date) {
        return edit(preferences -> preferences.set(LAST_REMINDER_DATE, date));
    }

    public Completable setActiveSessionSnapshot(@Nullable String json) {
        return edit(preferences -> {
            if (json == null) {
                preferences.remove(ACTIVE_SESSION_SNAPSHOT);
            } else {
                preferences.set(ACTIVE_SESSION_SNAPSHOT, json);
            }
        });
    }

    private Completable edit(Consumer<MutablePreferences> block) {
        return dataStore()
                .updateDataAsync(preferences -> {
                    MutablePreferences mutable = preferences.toMutablePreferences();
                    block.accept(mutable);
                    return Single.just(mutable);
                })
                .ignoreElement();
    }

    private static AppSettings toSettings(Preferences preferences) {
        Boolean onboardingDone = preferences.get(ONBOARDING_DONE);
        Boolean defaultStrict = preferences.get(DEFAULT_STRICT);
        Integer graceSec = preferences.get(GRACE_SEC);
        Boolean haptics = preferences.get(HAPTICS);
        Boolean soundOnStart = preferences.get(SOUND_ON_START);
        Boolean keepSignedIn = preferences.get(KEEP_SIGNED_IN);
        return new AppSettings(
                onboardingDone != null ? onboardingDone : false,
                defaultStrict != null ? defaultStrict : false,
                clampGrace(graceSec != null ? graceSec : 10),
                haptics != null ? haptics : true,
                soundOnStart != null ? soundOnStart : true,
                preferences.get(PENDING_SOUND_ID),
                keepSignedIn != null ? keepSignedIn : false,
                preferences.get(SIGNED_IN_USER_ID),
                preferences.get(LAST_REMINDER_DATE),
                preferences.get(ACTIVE_SESSION_SNAPSHOT)
        );
    }

    private static int clampGrace(int seconds) {
        return Math.min(Math.max(seconds, 5), 20);
    }

    private RxDataStore<Preferences> dataStore() {
        RxDataStore<Preferences> local = sDataStore;
        if (local == null) {
            synchronized (SettingsStore.class) {
                local = sDataStore;
                if (local == null) {
                    local = new RxPreferenceDataStoreBuilder(context, DATASTORE_NAME).build();
                    sDataStore = local;
                }
            }
        }
        return local;
    }
}
