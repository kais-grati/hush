package com.hush.focus.data.repo;

import android.content.Context;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.google.gson.Gson;
import com.hush.focus.BuildConfig;
import com.hush.focus.data.local.Session;
import com.hush.focus.data.local.SessionDao;
import com.hush.focus.data.local.Sound;
import com.hush.focus.data.local.SoundDao;
import com.hush.focus.data.remote.FreesoundService;
import com.hush.focus.data.remote.SearchResponse;
import com.hush.focus.data.remote.SeedSound;
import com.hush.focus.data.remote.SoundCategory;
import com.hush.focus.data.remote.SoundCategories;
import com.hush.focus.data.remote.SoundDto;
import com.hush.focus.data.remote.SoundMapper;
import com.hush.focus.data.sync.SyncState;
import com.hush.focus.data.sync.SyncStatus;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Repository that loads and stores default sound data.
 */
public final class DefaultSoundRepository implements SoundRepository {

    private final Context context;
    private final SoundDao soundDao;
    private final SessionDao sessionDao;
    private final NetworkMonitor networkMonitor;
    private final FreesoundService service;
    private final ExecutorService executor;
    private final LiveData<List<Sound>> sounds;



    /**
     * Creates a new DefaultSoundRepository instance.
     *
     * @param context application context
     * @param soundDao the sound dao
     * @param sessionDao the session dao
     * @param networkMonitor the network monitor
     */
    public DefaultSoundRepository(
            Context context,
            SoundDao soundDao,
            SessionDao sessionDao,
            NetworkMonitor networkMonitor
    ) {
        this(context, soundDao, sessionDao, networkMonitor, createFreesoundService());
    }



    /**
     * Creates a new DefaultSoundRepository instance.
     *
     * @param context application context
     * @param soundDao the sound dao
     * @param sessionDao the session dao
     * @param networkMonitor the network monitor
     * @param service the service
     */
    public DefaultSoundRepository(
            Context context,
            SoundDao soundDao,
            SessionDao sessionDao,
            NetworkMonitor networkMonitor,
            FreesoundService service
    ) {
        this.context = context.getApplicationContext();
        this.soundDao = soundDao;
        this.sessionDao = sessionDao;
        this.networkMonitor = networkMonitor;
        this.service = service;
        this.executor = RepoExecutors.singleThread();
        this.sounds = soundDao.observeAll();
    }

    @Override
    public LiveData<List<Sound>> getSounds() {
        return sounds;
    }

    @Override
    public LiveData<Sound> sound(long id) {
        return soundDao.observe(id);
    }

    @Override
    public LiveData<List<Session>> sessionsForSound(long id) {
        return sessionDao.observeForSound(id);
    }

    @Override
    public CompletableFuture<Long> lastSyncedAt() {
        return CompletableFuture.supplyAsync(soundDao::lastSyncedAt, executor);
    }

    @Override
    public CompletableFuture<Sound> getSound(long id) {
        return CompletableFuture.supplyAsync(() -> soundDao.get(id), executor);
    }

    @Override
    public CompletableFuture<Void> setFavorite(long id, boolean favorite) {
        return CompletableFuture.runAsync(() -> soundDao.setFavorite(id, favorite), executor);
    }

    @Override
    public CompletableFuture<Void> incrementPlayCount(long id) {
        return CompletableFuture.runAsync(() -> soundDao.incrementPlayCount(id), executor);
    }



    /**
     * Synchronizes local data with the remote source.
     *
     * @return a future containing the result
     */
    @Override
    public CompletableFuture<SyncResult> sync() {
        return CompletableFuture.supplyAsync(() -> {
            SyncState.set(SyncStatus.Syncing.INSTANCE);
            long now = System.currentTimeMillis();
            try {
                if (isBlank(BuildConfig.FREESOUND_API_KEY)) {
                    int inserted = ensureSeeds(now);
                    Long lastSynced = soundDao.lastSyncedAt();
                    long last = lastSynced != null ? lastSynced : now;
                    SyncState.set(new SyncStatus.Ready(last, true));
                    return new SyncResult.Success(inserted, true);
                }
                if (!networkMonitor.isCurrentlyOnline()) {
                    if (soundDao.count() == 0) {
                        ensureSeeds(now);
                    }
                    SyncState.set(new SyncStatus.Error("offline"));
                    return new SyncResult.Failure("offline");
                }

                Map<Long, Sound> existing = new HashMap<>();
                for (Sound sound : soundDao.getAllOnce()) {
                    existing.put(sound.id, sound);
                }
                Map<Long, Sound> upserts = new LinkedHashMap<>();
                int failures = 0;
                for (SoundCategory category : SoundCategories.all()) {
                    if (!fetchCategory(category, now, upserts)) {
                        failures++;
                    }
                }
                if (upserts.isEmpty()) {
                    if (soundDao.count() == 0) {
                        ensureSeeds(now);
                    }
                    SyncState.set(new SyncStatus.Error("sync failed"));
                    return new SyncResult.Failure("sync failed");
                }
                List<Sound> merged = new ArrayList<>(upserts.size());
                for (Sound fresh : upserts.values()) {
                    merged.add(SoundMerge.merge(fresh, existing.get(fresh.id)));
                }
                soundDao.upsertAll(merged);
                Long lastSynced = soundDao.lastSyncedAt();
                long last = lastSynced != null ? lastSynced : now;
                SyncState.set(new SyncStatus.Ready(last, false));
                if (failures > 0 && merged.isEmpty()) {
                    return new SyncResult.Failure("partial");
                }
                return new SyncResult.Success(merged.size(), false);
            } catch (Exception error) {
                if (soundDao.count() == 0) {
                    try {
                        ensureSeeds(now);
                    } catch (Exception ignored) {

                    }
                }
                String message = error.getMessage() != null ? error.getMessage() : "sync failed";
                SyncState.set(new SyncStatus.Error(message));
                return new SyncResult.Failure(message);
            }
        }, executor);
    }



    /**
     * Fetches category.
     *
     * @param category the category
     * @param now the now
     * @param upserts the upserts map
     * @return true when the condition holds
     */
    private boolean fetchCategory(
            SoundCategory category,
            long now,
            Map<Long, Sound> upserts
    ) {
        Response<SearchResponse> response = null;
        try {
            response = service.search(
                    category.getQuery(),
                    FreesoundService.DEFAULT_FILTER,
                    FreesoundService.DEFAULT_SORT,
                    FreesoundService.DEFAULT_FIELDS,
                    FreesoundService.DEFAULT_PAGE,
                    FreesoundService.DEFAULT_PAGE_SIZE,
                    BuildConfig.FREESOUND_API_KEY
            ).execute();
            SearchResponse body = response.body();
            if (!response.isSuccessful() || body == null || body.results == null) {
                return false;
            }
            for (SoundDto dto : body.results) {
                Sound mapped = SoundMapper.map(dto, category, now);
                if (mapped != null) {
                    upserts.put(mapped.id, mapped);
                }
            }
            return true;
        } catch (IOException | RuntimeException error) {
            return false;
        } finally {
            if (response != null) {
                response.raw().close();
            }
        }
    }



    /**
     * Ensures seeds.
     *
     * @param now the now
     * @return the numeric result
     */
    private int ensureSeeds(long now) throws IOException {
        if (soundDao.count() > 0) {
            return 0;
        }
        SeedSound[] seeds;
        try (Reader reader = new BufferedReader(new InputStreamReader(
                context.getAssets().open("seed_sounds.json"),
                StandardCharsets.UTF_8))) {
            seeds = new Gson().fromJson(reader, SeedSound[].class);
        }
        if (seeds == null) {
            seeds = new SeedSound[0];
        }
        List<Sound> sounds = new ArrayList<>(seeds.length);
        for (SeedSound seed : seeds) {
            Sound sound = new Sound();
            sound.id = seed.id;
            sound.name = nullToEmpty(seed.name);
            sound.description = nullToEmpty(seed.description);
            sound.tags = seed.tags != null ? String.join(",", seed.tags) : "";
            sound.durationSec = seed.durationSec;
            sound.username = nullToEmpty(seed.username);
            sound.licenseUrl = nullToEmpty(seed.licenseUrl);
            sound.licenseLabel = nullToEmpty(seed.licenseLabel);
            sound.previewUrl = nullToEmpty(seed.previewUrl);
            sound.waveformUrl = nullToEmpty(seed.waveformUrl);
            sound.category = nullToEmpty(seed.category);
            sound.groupTag = nullToEmpty(seed.groupTag);
            sound.requiredLevel = seed.requiredLevel;
            sound.isFavorite = false;
            sound.playCount = 0;
            sound.lastSyncedAt = now;
            sounds.add(sound);
        }
        if (sounds.isEmpty()) {
            throw new IOException("No seed sounds bundled");
        }
        soundDao.upsertAll(sounds);
        return sounds.size();
    }



    /**
     * Creates freesound service.
     *
     * @return the resulting value
     */
    private static FreesoundService createFreesoundService() {
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(25, TimeUnit.SECONDS)
                .build();
        return new Retrofit.Builder()
                .baseUrl("https://freesound.org/apiv2/")
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(FreesoundService.class);
    }

    private static String nullToEmpty(@Nullable String value) {
        return value != null ? value : "";
    }



    /**
     * Returns whether blank.
     *
     * @param value value to apply
     * @return true when the condition holds
     */
    private static boolean isBlank(String value) {
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (!Character.isWhitespace(c) && !Character.isSpaceChar(c)) {
                return false;
            }
        }
        return true;
    }
}
