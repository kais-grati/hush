package com.hush.focus.data.repo

import com.hush.focus.data.local.Preset
import com.hush.focus.data.local.PresetDao
import kotlinx.coroutines.flow.Flow

class PresetRepository(private val dao: PresetDao) {
    val presets: Flow<List<Preset>> = dao.observeAll()

    fun preset(id: Long): Flow<Preset?> = dao.observe(id)

    suspend fun save(preset: Preset): Long {
        return if (preset.id == 0L) {
            dao.insert(preset)
        } else {
            dao.update(preset)
            preset.id
        }
    }

    suspend fun delete(preset: Preset) = dao.delete(preset)
}
