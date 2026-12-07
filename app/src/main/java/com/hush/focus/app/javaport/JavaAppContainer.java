package com.hush.focus.app.javaport;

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

import com.hush.focus.data.local.javaport.HushDatabase;
import com.hush.focus.data.local.javaport.SettingsStore;
import com.hush.focus.data.local.javaport.SpotifyStore;
import com.hush.focus.data.repo.javaport.DefaultSoundRepository;
import com.hush.focus.data.repo.javaport.NetworkMonitor;
import com.hush.focus.data.repo.javaport.PlayerRepository;
import com.hush.focus.data.repo.javaport.PresetRepository;
import com.hush.focus.data.repo.javaport.SessionDraft;
import com.hush.focus.data.repo.javaport.SessionRepository;
import com.hush.focus.data.repo.javaport.SoundRepository;
import com.hush.focus.data.repo.javaport.SpotifyRepository;
import com.hush.focus.data.sync.javaport.JobScheduling;
import com.hush.focus.session.javaport.SessionSnapshot;
import com.hush.focus.session.javaport.SessionSnapshotCodec;
import com.hush.focus.data.repo.javaport.AuthRepository;
import com.hush.focus.ui.design.javaport.PreviewPlayer;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Dependency root for the Java-only components.
 *
 * <p>Temporary until the Kotlin AppContainer/HushApplication are ported: Java
 * services cannot reach the Kotlin container, so they resolve their
 * dependencies here. It opens the javaport database (not {@code hush.db}) to
 * match the current side-by-side port stage, and keeps a separate media cache
 * because the Kotlin AppContainer already owns {@code media_cache}.
 */
@OptIn(markerClass = UnstableApi.class)
public final class JavaAppContainer {

    private static volatile JavaAppContainer sInstance;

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

    public static JavaAppContainer get(Context context) {
        JavaAppContainer local = sInstance;
        if (local == null) {
            synchronized (JavaAppContainer.class) {
                local = sInstance;
                if (local == null) {
                    local = new JavaAppContainer(context.getApplicationContext());
                    sInstance = local;
                }
            }
        }
        return local;
    }

    private JavaAppContainer(Context context) {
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

    /** One-time startup work previously done by the Kotlin AppContainer. */
    public void initialize() {
        appExecutor.execute(() -> {
            try {
                playerRepository.ensureInitialized().join();
            } catch (RuntimeException ignored) {
                // The UI also calls ensureInitialized; keep startup alive.
            }
            try {
                JobScheduling.scheduleAll(context);
            } catch (RuntimeException ignored) {
                // Jobs are best-effort.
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
                // A stale snapshot must not stop the app from starting.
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
                // Sync is retried by the job scheduler.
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
     * Lazy: constructing the repository subscribes to the {@code spotify}
     * DataStore, which must not happen while the Kotlin container owns it.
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
