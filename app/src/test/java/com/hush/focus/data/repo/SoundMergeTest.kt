package com.hush.focus.data.repo

import com.hush.focus.data.local.Sound
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundMergeTest {

    private fun sound(id: Long = 42L, favorite: Boolean = false, plays: Int = 0, name: String = "Rain") =
        Sound(
            id = id,
            name = name,
            description = "desc",
            tags = "rain",
            durationSec = 120,
            username = "author",
            licenseUrl = "https://creativecommons.org/publicdomain/zero/1.0/",
            licenseLabel = "CC0 1.0",
            previewUrl = "https://example.com/a.mp3",
            waveformUrl = "https://example.com/a.png",
            category = "Rain",
            groupTag = "Nature",
            requiredLevel = 1,
            isFavorite = favorite,
            playCount = plays,
            lastSyncedAt = 100L
        )

    @Test
    fun freshSoundIsInsertedAsIs() {
        val fresh = sound()
        assertEquals(fresh, SoundMerge.merge(fresh, null))
    }

    @Test
    fun favouriteAndPlayCountSurviveSync() {
        val local = sound(favorite = true, plays = 9)
        val fresh = sound(favorite = false, plays = 0, name = "Rain (updated)").copy(lastSyncedAt = 200L)
        val merged = SoundMerge.merge(fresh, local)
        assertTrue(merged.isFavorite)
        assertEquals(9, merged.playCount)
        assertEquals("Rain (updated)", merged.name)
        assertEquals(200L, merged.lastSyncedAt)
    }

    @Test
    fun unfavouritedLocalStateStaysUnfavourited() {
        val local = sound(favorite = false, plays = 3)
        val fresh = sound(favorite = true, plays = 0)
        val merged = SoundMerge.merge(fresh, local)
        assertFalse(merged.isFavorite)
        assertEquals(3, merged.playCount)
    }
}
