package com.hush.focus.data.repo;

import com.hush.focus.data.local.Sound;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * Tests for sound merge behavior.
 */
public class SoundMergeTest {



    /**
     * Tests sound.
     *
     * @param id record identifier
     * @param favorite the favorite
     * @param plays the plays
     * @param name display name
     * @return the resulting value
     */
    private static Sound sound(long id, boolean favorite, int plays, String name) {
        Sound sound = new Sound();
        sound.id = id;
        sound.name = name;
        sound.description = "desc";
        sound.tags = "rain";
        sound.durationSec = 120;
        sound.username = "author";
        sound.licenseUrl = "https://creativecommons.org/publicdomain/zero/1.0/";
        sound.licenseLabel = "CC0 1.0";
        sound.previewUrl = "https://example.com/a.mp3";
        sound.waveformUrl = "https://example.com/a.png";
        sound.category = "Rain";
        sound.groupTag = "Nature";
        sound.requiredLevel = 1;
        sound.isFavorite = favorite;
        sound.playCount = plays;
        sound.lastSyncedAt = 100L;
        return sound;
    }



    /**
     * Tests fresh sound is inserted as is.
     */
    @Test
    public void freshSoundIsInsertedAsIs() {
        Sound fresh = sound(42L, false, 0, "Rain");
        assertSame(fresh, SoundMerge.merge(fresh, null));
    }



    /**
     * Tests favourite and play count survive sync.
     */
    @Test
    public void favouriteAndPlayCountSurviveSync() {
        Sound local = sound(42L, true, 9, "Rain");
        Sound fresh = sound(42L, false, 0, "Rain (updated)");
        fresh.lastSyncedAt = 200L;
        Sound merged = SoundMerge.merge(fresh, local);
        assertTrue(merged.isFavorite);
        assertEquals(9, merged.playCount);
        assertEquals("Rain (updated)", merged.name);
        assertEquals(200L, merged.lastSyncedAt);
    }



    /**
     * Tests unfavourited local state stays unfavourited.
     */
    @Test
    public void unfavouritedLocalStateStaysUnfavourited() {
        Sound local = sound(42L, false, 3, "Rain");
        Sound fresh = sound(42L, true, 0, "Rain");
        Sound merged = SoundMerge.merge(fresh, local);
        assertFalse(merged.isFavorite);
        assertEquals(3, merged.playCount);
    }
}
