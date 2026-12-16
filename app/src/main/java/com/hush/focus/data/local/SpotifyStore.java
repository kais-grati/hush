package com.hush.focus.data.local;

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
 * Persistent store for spotify preferences.
 */
public final class SpotifyStore {

    private static final String DATASTORE_NAME = "spotify";

    private static final Preferences.Key<String> ACCESS_TOKEN =
            PreferencesKeys.stringKey("access_token");
    private static final Preferences.Key<String> REFRESH_TOKEN =
            PreferencesKeys.stringKey("refresh_token");
    private static final Preferences.Key<Long> EXPIRES_AT =
            PreferencesKeys.longKey("expires_at");
    private static final Preferences.Key<String> SELECTED_URI =
            PreferencesKeys.stringKey("selected_uri");
    private static final Preferences.Key<String> SELECTED_NAME =
            PreferencesKeys.stringKey("selected_name");
    private static final Preferences.Key<Boolean> ENABLED =
            PreferencesKeys.booleanKey("enabled");

    private static volatile RxDataStore<Preferences> sDataStore;

    private final Context context;

    public SpotifyStore(Context context) {
        this.context = context.getApplicationContext();
    }



    /**
     * Returns the stored Spotify state.
     *
     * @return the resulting value
     */
    public Flowable<StoredSpotify> state() {
        return dataStore()
                .data()
                .onErrorResumeNext(error -> error instanceof IOException
                        ? Flowable.just(PreferencesFactory.createEmpty())
                        : Flowable.error(error))
                .map(SpotifyStore::toStoredSpotify);
    }



    /**
     * Saves tokens.
     *
     * @param accessToken the access token
     * @param refreshToken the refresh token
     * @param expiresAt the expires at
     * @return the resulting value
     */
    public Completable saveTokens(String accessToken, @Nullable String refreshToken, long expiresAt) {
        return edit(preferences -> {
            preferences.set(ACCESS_TOKEN, accessToken);
            if (refreshToken != null) {
                preferences.set(REFRESH_TOKEN, refreshToken);
            }
            preferences.set(EXPIRES_AT, expiresAt);
        });
    }



    /**
     * Sets selected.
     *
     * @param uri resource URI
     * @param name display name
     * @return the resulting value
     */
    public Completable setSelected(@Nullable String uri, @Nullable String name) {
        return edit(preferences -> {
            if (uri == null) {
                preferences.remove(SELECTED_URI);
            } else {
                preferences.set(SELECTED_URI, uri);
            }
            if (name == null) {
                preferences.remove(SELECTED_NAME);
            } else {
                preferences.set(SELECTED_NAME, name);
            }
        });
    }

    public Completable setEnabled(boolean enabled) {
        return edit(preferences -> preferences.set(ENABLED, enabled));
    }



    /**
     * Clears tokens.
     *
     * @return the resulting value
     */
    public Completable clearTokens() {
        return edit(preferences -> {
            preferences.remove(ACCESS_TOKEN);
            preferences.remove(REFRESH_TOKEN);
            preferences.remove(EXPIRES_AT);
        });
    }

    public Completable clearAll() {
        return edit(MutablePreferences::clear);
    }



    /**
     * Applies an edit to the preferences.
     *
     * @param block the block
     * @return the resulting value
     */
    private Completable edit(Consumer<MutablePreferences> block) {
        return dataStore()
                .updateDataAsync(preferences -> {
                    MutablePreferences mutable = preferences.toMutablePreferences();
                    block.accept(mutable);
                    return Single.just(mutable);
                })
                .ignoreElement();
    }



    /**
     * To stored spotify.
     *
     * @param preferences the preferences
     * @return the resulting value
     */
    private static StoredSpotify toStoredSpotify(Preferences preferences) {
        Long expiresAt = preferences.get(EXPIRES_AT);
        Boolean enabled = preferences.get(ENABLED);
        return new StoredSpotify(
                preferences.get(ACCESS_TOKEN),
                preferences.get(REFRESH_TOKEN),
                expiresAt != null ? expiresAt : 0L,
                preferences.get(SELECTED_URI),
                preferences.get(SELECTED_NAME),
                enabled != null ? enabled : false
        );
    }



    /**
     * Data store.
     *
     * @return the resulting value
     */
    private RxDataStore<Preferences> dataStore() {
        RxDataStore<Preferences> local = sDataStore;
        if (local == null) {
            synchronized (SpotifyStore.class) {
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
