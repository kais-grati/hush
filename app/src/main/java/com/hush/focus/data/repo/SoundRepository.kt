package com.hush.focus.data.repo

import android.content.Context
import com.hush.focus.BuildConfig
import com.hush.focus.data.local.Session
import com.hush.focus.data.local.SessionDao
import com.hush.focus.data.local.Sound
import com.hush.focus.data.local.SoundDao
import com.hush.focus.data.remote.FreesoundService
import com.hush.focus.data.remote.SeedSound
import com.hush.focus.data.remote.SoundCategories
import com.hush.focus.data.remote.SoundMapper
import com.hush.focus.data.sync.SyncState
import com.hush.focus.data.sync.SyncStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.IOException

interface SoundRepository {
    val sounds: Flow<List<Sound>>
    fun sound(id: Long): Flow<Sound?>
    fun sessionsForSound(id: Long): Flow<List<Session>>
    suspend fun sync(): SyncResult
    suspend fun setFavorite(id: Long, favorite: Boolean)
    suspend fun incrementPlayCount(id: Long)
    suspend fun getSound(id: Long): Sound?
    suspend fun lastSyncedAt(): Long?
}

sealed interface SyncResult {
    data class Success(val count: Int, val fromSeed: Boolean) : SyncResult
    data class Failure(val message: String) : SyncResult
}

class DefaultSoundRepository(
    private val context: Context,
    private val soundDao: SoundDao,
    private val sessionDao: SessionDao,
    private val service: FreesoundService,
    private val networkMonitor: NetworkMonitor
) : SoundRepository {

    override val sounds: Flow<List<Sound>> = soundDao.observeAll()

    private val json = Json { ignoreUnknownKeys = true }

    override fun sound(id: Long): Flow<Sound?> = soundDao.observe(id)

    override fun sessionsForSound(id: Long): Flow<List<Session>> = sessionDao.observeForSound(id)

    override suspend fun lastSyncedAt(): Long? = soundDao.lastSyncedAt()

    override suspend fun getSound(id: Long): Sound? = soundDao.get(id)

    override suspend fun setFavorite(id: Long, favorite: Boolean) = soundDao.setFavorite(id, favorite)

    override suspend fun incrementPlayCount(id: Long) = soundDao.incrementPlayCount(id)

    override suspend fun sync(): SyncResult = withContext(Dispatchers.IO) {
        SyncState.set(SyncStatus.Syncing)
        val now = System.currentTimeMillis()
        try {
            if (BuildConfig.FREESOUND_API_KEY.isBlank()) {
                val inserted = ensureSeeds(now)
                val last = soundDao.lastSyncedAt() ?: now
                SyncState.set(SyncStatus.Ready(last, fromSeed = true))
                return@withContext SyncResult.Success(inserted, true)
            }
            if (!networkMonitor.isCurrentlyOnline()) {
                if (soundDao.count() == 0) ensureSeeds(now)
                SyncState.set(SyncStatus.Error("offline"))
                return@withContext SyncResult.Failure("offline")
            }

            val existing = soundDao.getAllOnce().associateBy { it.id }
            val upserts = LinkedHashMap<Long, Sound>()
            var failures = 0
            for (category in SoundCategories.all) {
                try {
                    val response = service.search(
                        query = category.query,
                        token = BuildConfig.FREESOUND_API_KEY
                    )
                    for (dto in response.results) {
                        val mapped = SoundMapper.map(dto, category, now) ?: continue
                        upserts[mapped.id] = mapped
                    }
                } catch (error: Exception) {
                    failures++
                }
            }
            if (upserts.isEmpty()) {
                if (soundDao.count() == 0) ensureSeeds(now)
                SyncState.set(SyncStatus.Error("sync failed"))
                return@withContext SyncResult.Failure("sync failed")
            }
            val merged = upserts.values.map { fresh ->
                SoundMerge.merge(fresh, existing[fresh.id])
            }
            soundDao.upsertAll(merged)
            val last = soundDao.lastSyncedAt() ?: now
            SyncState.set(SyncStatus.Ready(last, fromSeed = false))
            if (failures > 0 && merged.isEmpty()) SyncResult.Failure("partial") else SyncResult.Success(merged.size, false)
        } catch (error: Exception) {
            if (soundDao.count() == 0) {
                runCatching { ensureSeeds(now) }
            }
            SyncState.set(SyncStatus.Error(error.message ?: "sync failed"))
            SyncResult.Failure(error.message ?: "sync failed")
        }
    }

    private suspend fun ensureSeeds(now: Long): Int {
        if (soundDao.count() > 0) return 0
        val text = context.assets.open("seed_sounds.json").bufferedReader().use { it.readText() }
        val seeds = json.decodeFromString<List<SeedSound>>(text)
        val sounds = seeds.map { seed ->
            Sound(
                id = seed.id,
                name = seed.name,
                description = seed.description,
                tags = seed.tags.joinToString(","),
                durationSec = seed.durationSec,
                username = seed.username,
                licenseUrl = seed.licenseUrl,
                licenseLabel = seed.licenseLabel,
                previewUrl = seed.previewUrl,
                waveformUrl = seed.waveformUrl,
                category = seed.category,
                groupTag = seed.groupTag,
                requiredLevel = seed.requiredLevel,
                isFavorite = false,
                playCount = 0,
                lastSyncedAt = now
            )
        }
        if (sounds.isEmpty()) throw IOException("No seed sounds bundled")
        soundDao.upsertAll(sounds)
        return sounds.size
    }
}
