package com.hush.focus.app

import androidx.media3.common.util.UnstableApi
import android.content.Context
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.room.Room
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.hush.focus.BuildConfig
import com.hush.focus.data.local.HushDatabase
import com.hush.focus.data.local.SettingsStore
import com.hush.focus.data.local.SpotifyStore
import com.hush.focus.data.remote.FreesoundService
import com.hush.focus.data.repo.AuthRepository
import com.hush.focus.data.repo.DefaultSoundRepository
import com.hush.focus.data.repo.NetworkMonitor
import com.hush.focus.data.repo.PlayerRepository
import com.hush.focus.data.repo.PresetRepository
import com.hush.focus.data.repo.SessionDraft
import com.hush.focus.data.repo.SessionRepository
import com.hush.focus.data.repo.SpotifyRepository
import com.hush.focus.data.repo.SoundRepository
import com.hush.focus.data.sync.JobScheduling
import com.hush.focus.session.SessionSnapshotCodec
import com.hush.focus.ui.design.PreviewPlayer
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.io.File
import java.util.concurrent.TimeUnit

@androidx.annotation.OptIn(UnstableApi::class)
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: HushDatabase = Room.databaseBuilder(
        appContext,
        HushDatabase::class.java,
        HushDatabase.NAME
    )
        .addMigrations(*HushDatabase.MIGRATIONS)
        .build()

    val settingsStore = SettingsStore(appContext)
    val networkMonitor = NetworkMonitor(appContext)

    private val json = Json { ignoreUnknownKeys = true }

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val freesoundService: FreesoundService = Retrofit.Builder()
        .baseUrl("https://freesound.org/apiv2/")
        .client(okHttp)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(FreesoundService::class.java)

    val soundRepository: SoundRepository = DefaultSoundRepository(
        context = appContext,
        soundDao = database.soundDao(),
        sessionDao = database.sessionDao(),
        service = freesoundService,
        networkMonitor = networkMonitor
    )

    val sessionRepository = SessionRepository(database)
    val playerRepository = PlayerRepository(database)
    val presetRepository = PresetRepository(database.presetDao())
    val authRepository = AuthRepository(database.userDao(), settingsStore, appScope)
    val spotifyStore = SpotifyStore(appContext)
    val spotifyRepository = SpotifyRepository(spotifyStore, appScope)

    val imageLoader: ImageLoader = ImageLoader.Builder(appContext)
        .memoryCache {
            MemoryCache.Builder(appContext)
                .maxSizePercent(0.08)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(appContext.cacheDir.resolve("image_cache"))
                .maxSizeBytes(100L * 1024 * 1024)
                .build()
        }
        .crossfade(true)
        .build()

    private val mediaCache: SimpleCache = SimpleCache(
        File(appContext.cacheDir, "media_cache"),
        LeastRecentlyUsedCacheEvictor(100L * 1024 * 1024),
        StandaloneDatabaseProvider(appContext)
    )

    val mediaDataSourceFactory: CacheDataSource.Factory = CacheDataSource.Factory()
        .setCache(mediaCache)
        .setUpstreamDataSourceFactory(DefaultDataSource.Factory(appContext))
        .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

    val previewPlayer = PreviewPlayer(appContext, mediaDataSourceFactory)

    fun initialize() {
        appScope.launch {
            runCatching { recoverAbandonedSession() }
            runCatching { playerRepository.ensureInitialized() }
            runCatching { JobScheduling.scheduleAll(appContext) }
            val last = runCatching { soundRepository.lastSyncedAt() }.getOrNull()
            val stale = last == null || System.currentTimeMillis() - last > TimeUnit.HOURS.toMillis(6)
            if (stale) {
                runCatching { JobScheduling.requestImmediateSync(appContext) }
                runCatching { soundRepository.sync() }
            }
        }
    }

    fun requestSync() {
        JobScheduling.requestImmediateSync(appContext)
        appScope.launch { runCatching { soundRepository.sync() } }
    }

    private suspend fun recoverAbandonedSession() {
        val snapshotText = settingsStore.current().activeSessionSnapshot ?: return
        val snapshot = SessionSnapshotCodec.decode(snapshotText)
        if (snapshot != null) {
            sessionRepository.abort(
                SessionDraft(
                    soundId = snapshot.soundId,
                    startedAt = snapshot.startedAt,
                    endedAt = System.currentTimeMillis(),
                    plannedSec = snapshot.plannedSec,
                    faceDownSec = 0,
                    awaySec = 0,
                    strikes = 0,
                    graceReturns = 0,
                    tokensUsed = 0,
                    penaltySec = 0,
                    strict = snapshot.strict,
                    pickups = emptyList()
                )
            )
        }
        settingsStore.setActiveSessionSnapshot(null)
    }
}