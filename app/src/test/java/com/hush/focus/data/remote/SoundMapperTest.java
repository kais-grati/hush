package com.hush.focus.data.remote;

import com.hush.focus.data.local.Sound;

import org.junit.Test;

import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for sound mapper behavior.
 */
public class SoundMapperTest {



    /**
     * Tests dto.
     *
     * @return the resulting value
     */
    private static SoundDto dto() {
        SoundDto dto = new SoundDto();
        dto.id = 42L;
        dto.name = "<b>Rain</b> &amp; thunder";
        dto.description = "  <p>soft   rain</p> ";
        dto.tags = Arrays.asList("a", "b", "c", "d", "e", "f", "g");
        dto.duration = 91.9;
        dto.username = "";
        dto.license = "Creative Commons 0";
        Map<String, String> previews = new HashMap<>();
        previews.put("preview-hq-mp3", "https://example.com/hq.mp3");
        previews.put("preview-lq-mp3", "https://example.com/lq.mp3");
        dto.previews = previews;
        Map<String, String> images = new HashMap<>();
        images.put("waveform_l", "https://example.com/wave.png");
        dto.images = images;
        return dto;
    }



    /**
     * Tests maps display and license fields.
     */
    @Test
    public void mapsDisplayAndLicenseFields() {
        SoundCategory category = new SoundCategory("rain", "Rain", "Nature", 1);
        Sound sound = SoundMapper.map(dto(), category, 123L);
        assertEquals(42L, sound.id);
        assertEquals("Rain & thunder", sound.name);
        assertEquals("soft rain", sound.description);
        assertEquals("a,b,c,d,e,f", sound.tags);
        assertEquals(91, sound.durationSec);
        assertEquals("Freesound", sound.username);
        assertEquals("CC0 1.0", sound.licenseLabel);
        assertEquals("https://creativecommons.org/publicdomain/zero/1.0/", sound.licenseUrl);
        assertEquals("https://example.com/hq.mp3", sound.previewUrl);
        assertEquals("https://example.com/wave.png", sound.waveformUrl);
        assertEquals("Rain", sound.category);
        assertEquals("Nature", sound.groupTag);
        assertEquals(1, sound.requiredLevel);
        assertEquals(123L, sound.lastSyncedAt);
        assertFalse(sound.isFavorite);
        assertEquals(0, sound.playCount);
    }



    /**
     * Tests rejects invalid ids and missing preview.
     */
    @Test
    public void rejectsInvalidIdsAndMissingPreview() {
        SoundCategory category = new SoundCategory("rain", "Rain", "Nature", 1);
        SoundDto invalid = dto();
        invalid.id = 0L;
        assertNull(SoundMapper.map(invalid, category, 1L));

        SoundDto missingPreview = dto();
        missingPreview.previews = new HashMap<>();
        assertNull(SoundMapper.map(missingPreview, category, 1L));

        SoundDto lowQualityOnly = dto();
        lowQualityOnly.previews.remove("preview-hq-mp3");
        Sound low = SoundMapper.map(lowQualityOnly, category, 1L);
        assertEquals("https://example.com/lq.mp3", low.previewUrl);
    }



    /**
     * Tests license helpers match expected labels.
     */
    @Test
    public void licenseHelpersMatchExpectedLabels() {
        assertEquals("CC0 1.0", SoundMapper.licenseLabel("cc0"));
        assertEquals("CC BY-NC 4.0", SoundMapper.licenseLabel("Attribution NonCommercial"));
        assertEquals("CC BY 4.0", SoundMapper.licenseLabel("Attribution"));
        assertEquals("Sampling+ 1.0", SoundMapper.licenseLabel("Sampling+ 1.0"));
        assertEquals("Creative Commons", SoundMapper.licenseLabel(""));
        assertEquals("https://freesound.org/", SoundMapper.licenseUrl(""));
        assertEquals(
                "https://creativecommons.org/licenses/by-nc/4.0/",
                SoundMapper.licenseUrl("by-nc")
        );
        assertEquals(
                "https://creativecommons.org/licenses/by/4.0/",
                SoundMapper.licenseUrl("Attribution 4.0")
        );
        String url = "https://creativecommons.org/licenses/by/4.0/";
        assertEquals(url, SoundMapper.licenseUrl(url));
    }



    /**
     * Tests clean strips tags entities and whitespace.
     */
    @Test
    public void cleanStripsTagsEntitiesAndWhitespace() {
        assertEquals("a & b \"c\"", SoundMapper.clean("<i>a</i> &amp; b &quot;c&quot;"));
        assertEquals("x y", SoundMapper.clean("  x&nbsp; y  "));
        assertTrue(SoundMapper.clean("<p> </p>").isEmpty());
    }



    /**
     * Tests empty tags become empty string.
     */
    @Test
    public void emptyTagsBecomeEmptyString() {
        SoundDto dto = dto();
        dto.tags = new ArrayList<>();
        Sound sound = SoundMapper.map(
                dto,
                new SoundCategory("rain", "Rain", "Nature", 1),
                1L
        );
        assertEquals("", sound.tags);
    }



    /**
     * Tests gson ignores unknown fields and keeps nulls.
     */
    @Test
    public void gsonIgnoresUnknownFieldsAndKeepsNulls() {
        String json = "{\"count\":2,\"next\":null,\"unexpected\":true,"
                + "\"results\":[{\"id\":7,\"name\":null,\"previews\":null,\"extra\":1}]}";
        SearchResponse response = new Gson().fromJson(json, SearchResponse.class);
        assertEquals(2, response.count);
        assertEquals(1, response.results.size());
        assertNull(response.next);
        assertNull(response.results.get(0).name);
        assertNull(response.results.get(0).previews);
        assertEquals(0.0, response.results.get(0).duration, 0.0);
    }
}
