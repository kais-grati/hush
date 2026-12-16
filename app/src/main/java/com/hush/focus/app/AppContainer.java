package com.hush.focus.app;

import android.content.Context;

import androidx.annotation.OptIn;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.LiveDataReactiveStreams;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.datasource.cache.CacheDataSource;
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor;
import androidx.media3.datasource.cache.SimpleCache;
import androidx.media3.database.StandaloneDatabaseProvider;
import androidx.room.Room;

import com.hush.focus.data.local.HushDatabase;
import com.hush.focus.data.local.SettingsStore;
import com.hush.focus.data.local.SpotifyStore;
import com.hush.focus.data.repo.DefaultSoundRepository;
import com.hush.focus.data.repo.NetworkMonitor;
import com.hush.focus.data.repo.PlayerRepository;
import com.hush.focus.data.repo.PresetRepository;
import com.hush.focus.data.repo.SessionDraft;
import com.hush.focus.data.repo.SessionRepository;
import com.hush.focus.data.repo.SoundRepository;
import com.hush.focus.data.repo.SpotifyRepository;
import com.hush.focus.data.sync.JobScheduling;
import com.hush.focus.session.SessionSnapshot;
import com.hush.focus.session.SessionSnapshotCodec;
import com.hush.focus.data.repo.AuthRepository;
import com.hush.focus.ui.design.PreviewPlayer;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Dependency container for the app.
 */
@OptIn(markerClass = UnstableApi.class)
public final class AppContainer {

    private static volatile AppContainer sInstance;

    private final Context context;
    private final HushDatabase database;
    private final SettingsStore settingsStore;
    private final SettingsAccess settingsAccess;
    private final SoundRepository soundRepository;
    private final PlayerRepository playerRepository;
    private final SessionRepository sessionRepository;
    private final PresetRepository presetRepository;
    private final SimpleCache mediaCache;
    private final CacheDataSource.Factory mediaDataSourceFactory;
    private final ExecutorService appExecutor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "hush-java-app");
        thread.setDaemon(true);
        return thread;
    });
    private final SettingsRepository settingsRepository;
    private final LiveData<Boolean> online;

    private volatile SpotifyRepository spotifyRepository;
    private volatile AuthRepository authRepository;
    private volatile PreviewPlayer previewPlayer;



    /**
     * Returns the process-wide container, creating it on first use.
     *
     * @param context application context
     * @return the resulting value
     */
    public static AppContainer get(Context context) {
        AppContainer local = sInstance;
        if (local == null) {
            synchronized (AppContainer.class) {
                local = sInstance;
                if (local == null) {
                    local = new AppContainer(context.getApplicationContext());
                    sInstance = local;
                }
            }
        }
        return local;
    }



    /**
     * Creates a new AppContainer instance.
     *
     * @param context application context
     */
    private AppContainer(Context context) {
        this.context = context;
        this.database = Room.databaseBuilder(context, HushDatabase.class, HushDatabase.NAME)
                .build();
        this.settingsStore = new SettingsStore(context);
        this.settingsAccess = new SettingsAccess(context, settingsStore);
        this.soundRepository = new DefaultSoundRepository(
                context,
                database.soundDao(),
                database.sessionDao(),
                new NetworkMonitor(context)
        );
        this.playerRepository = new PlayerRepository(database);
        this.sessionRepository = new SessionRepository(database);
        this.presetRepository = new PresetRepository(database.presetDao());
        this.mediaCache = new SimpleCache(
                new File(context.getCacheDir(), "media_cache"),
                new LeastRecentlyUsedCacheEvictor(100L * 1024L * 1024L),
                new StandaloneDatabaseProvider(context)
        );
        this.mediaDataSourceFactory = new CacheDataSource.Factory()
                .setCache(mediaCache)
                .setUpstreamDataSourceFactory(new DefaultDataSource.Factory(context))
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR);
        this.settingsRepository = new SettingsRepository(settingsAccess);
        this.online = LiveDataReactiveStreams.fromPublisher(
                new NetworkMonitor(context).isOnline().onBackpressureLatest()
        );
    }



    /**
     * Runs one-time startup work.
     */
    public void initialize() {
        appExecutor.execute(() -> {
            try {
                playerRepository.ensureInitialized().join();
            } catch (RuntimeException ignored) {

            }
            try {
                JobScheduling.scheduleAll(context);
            } catch (RuntimeException ignored) {

            }
            try {
                String snapshotText = settingsStore.current().getActiveSessionSnapshot();
                SessionSnapshot snapshot = snapshotText != null
                        ? SessionSnapshotCodec.decode(snapshotText) : null;
                if (snapshot != null) {
                    sessionRepository.abort(new SessionDraft(
                            snapshot.getSoundId(),
                            snapshot.getStartedAt(),
                            System.currentTimeMillis(),
                            snapshot.getPlannedSec(),
                            0,
                            0,
                            0,
                            0,
                            0,
                            0,
                            snapshot.isStrict()
                    )).join();
                }
                if (snapshotText != null) {
                    settingsStore.setActiveSessionSnapshot(null).blockingAwait();
                }
            } catch (RuntimeException ignored) {

            }
            try {
                soundRepository.lastSyncedAt().thenAccept(lastSynced -> {
                    long now = System.currentTimeMillis();
                    if (lastSynced == null || lastSynced <= 0L
                            || now - lastSynced > TimeUnit.HOURS.toMillis(6)) {
                        soundRepository.sync();
                    }
                });
            } catch (RuntimeException ignored) {

            }
        });
    }

    public HushDatabase getDatabase() {
        return database;
    }

    public SettingsStore getSettingsStore() {
        return settingsStore;
    }

    public SettingsAccess getSettingsAccess() {
        return settingsAccess;
    }

    public SoundRepository getSoundRepository() {
        return soundRepository;
    }

    public PlayerRepository getPlayerRepository() {
        return playerRepository;
    }

    public SessionRepository getSessionRepository() {
        return sessionRepository;
    }

    public PresetRepository getPresetRepository() {
        return presetRepository;
    }

    public CacheDataSource.Factory getMediaDataSourceFactory() {
        return mediaDataSourceFactory;
    }

    public SettingsRepository getSettingsRepository() {
        return settingsRepository;
    }

    public LiveData<Boolean> getOnline() {
        return online;
    }



    /**
     * Returns auth repository.
     *
     * @return the resulting value
     */
    public AuthRepository getAuthRepository() {
        AuthRepository local = authRepository;
        if (local == null) {
            synchronized (this) {
                local = authRepository;
                if (local == null) {
                    local = new AuthRepository(database.userDao(), settingsAccess);
                    authRepository = local;
                }
            }
        }
        return local;
    }



    /**
     * Returns preview player.
     *
     * @return the resulting value
     */
    public PreviewPlayer getPreviewPlayer() {
        PreviewPlayer local = previewPlayer;
        if (local == null) {
            synchronized (this) {
                local = previewPlayer;
                if (local == null) {
                    local = new PreviewPlayer(context, mediaDataSourceFactory);
                    previewPlayer = local;
                }
            }
        }
        return local;
    }



    /**
     * Lazy: constructing the repository subscribes to the spotify
     *
     * @return the resulting value
     */
    public SpotifyRepository getSpotifyRepository() {
        SpotifyRepository local = spotifyRepository;
        if (local == null) {
            synchronized (this) {
                local = spotifyRepository;
                if (local == null) {
                    local = new SpotifyRepository(new SpotifyStore(context));
                    spotifyRepository = local;
                }
            }
        }
        return local;
    }
}
