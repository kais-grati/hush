package com.hush.focus.data.remote;

import androidx.annotation.Nullable;

import com.hush.focus.data.local.Sound;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Maps Freesound DTOs to the local sound entity.
 */
public final class SoundMapper {

    private static final Pattern HTML_TAG = Pattern.compile("<[^>]+>");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");
    private static final int MAX_TAGS = 6;
    private static final int MAX_DESCRIPTION = 1200;

    private SoundMapper() {
    }



    /**
     * Maps a Freesound result to a local sound.
     *
     * @param dto the dto
     * @param category the category
     * @param syncedAt the synced at
     * @return the resulting value
     */
    @Nullable
    public static Sound map(SoundDto dto, SoundCategory category, long syncedAt) {
        if (dto.id <= 0L) {
            return null;
        }
        Map<String, String> previews = dto.previews;
        String preview = previews != null ? previews.get("preview-hq-mp3") : null;
        if (preview == null && previews != null) {
            preview = previews.get("preview-lq-mp3");
        }
        if (preview == null) {
            preview = "";
        }
        if (isBlank(preview)) {
            return null;
        }

        Map<String, String> images = dto.images;
        String waveform = null;
        if (images != null) {
            waveform = images.get("waveform_l");
            if (waveform == null) {
                waveform = images.get("waveform_m");
            }
            if (waveform == null) {
                waveform = images.get("spectral_l");
            }
        }
        if (waveform == null) {
            waveform = "";
        }

        String rawLicense = dto.license != null ? dto.license : "";
        List<String> tags = dto.tags != null ? dto.tags : Collections.emptyList();
        if (tags.size() > MAX_TAGS) {
            tags = tags.subList(0, MAX_TAGS);
        }

        String name = clean(dto.name != null ? dto.name : "");
        if (isBlank(name)) {
            name = "Untitled sound";
        }
        String description = clean(dto.description != null ? dto.description : "");
        if (description.length() > MAX_DESCRIPTION) {
            description = description.substring(0, MAX_DESCRIPTION);
        }
        String username = dto.username != null ? dto.username : "";
        if (isBlank(username)) {
            username = "Freesound";
        }

        Sound sound = new Sound();
        sound.id = dto.id;
        sound.name = name;
        sound.description = description;
        sound.tags = String.join(",", tags);
        sound.durationSec = Math.max(1, (int) dto.duration);
        sound.username = username;
        sound.licenseUrl = licenseUrl(rawLicense);
        sound.licenseLabel = licenseLabel(rawLicense);
        sound.previewUrl = preview;
        sound.waveformUrl = waveform;
        sound.category = category.getCategory();
        sound.groupTag = category.getGroupTag();
        sound.requiredLevel = category.getRequiredLevel();
        sound.isFavorite = false;
        sound.playCount = 0;
        sound.lastSyncedAt = syncedAt;
        return sound;
    }



    /**
     * Freesound returns a human-readable licence label such as "Creative Commons 0" or
     * "Attribution NonCommercial".
     *
     * @param license the license
     * @return the text value
     */
    public static String licenseLabel(String license) {
        String lower = license != null ? license.toLowerCase(Locale.ROOT) : "";
        if (isBlank(lower)) {
            return "Creative Commons";
        }
        if (lower.contains("creative commons 0") || lower.equals("cc0")) {
            return "CC0 1.0";
        }
        if (lower.contains("attribution noncommercial")) {
            return "CC BY-NC 4.0";
        }
        if (lower.contains("attribution")) {
            return "CC BY 4.0";
        }
        if (lower.contains("publicdomain/zero")) {
            return "CC0 1.0";
        }
        if (lower.contains("by-nc")) {
            return "CC BY-NC 4.0";
        }
        if (lower.contains("by/")) {
            return "CC BY 4.0";
        }
        if (lower.contains("sampling+") || lower.contains("sample+")) {
            return "Sampling+ 1.0";
        }
        if (lower.startsWith("http")) {
            return "Creative Commons";
        }
        return license;
    }



    /**
     * License url.
     *
     * @param license the license
     * @return the text value
     */
    public static String licenseUrl(String license) {
        String lower = license != null ? license.toLowerCase(Locale.ROOT) : "";
        if (lower.startsWith("http")) {
            return license;
        }
        if (lower.contains("creative commons 0") || lower.equals("cc0")) {
            return "https://creativecommons.org/publicdomain/zero/1.0/";
        }
        if (lower.contains("attribution noncommercial") || lower.contains("by-nc")) {
            return "https://creativecommons.org/licenses/by-nc/4.0/";
        }
        if (lower.contains("attribution") || lower.contains("by/")) {
            return "https://creativecommons.org/licenses/by/4.0/";
        }
        return "https://freesound.org/";
    }



    /**
     * Strips markup and normalizes whitespace in the text.
     *
     * @param text text value
     * @return the text value
     */
    public static String clean(String text) {
        String withoutTags = HTML_TAG.matcher(text).replaceAll(" ");
        String withoutEntities = withoutTags
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&quot;", "\"");
        return trim(WHITESPACE.matcher(withoutEntities).replaceAll(" "));
    }



    /**
     * Returns whether blank.
     *
     * @param value value to apply
     * @return true when the condition holds
     */
    private static boolean isBlank(String value) {
        if (value == null) {
            return true;
        }
        for (int i = 0; i < value.length(); i++) {
            if (!Character.isWhitespace(value.charAt(i))) {
                return false;
            }
        }
        return true;
    }



    /**
     * Truncates the text to the requested length.
     *
     * @param value value to apply
     * @return the text value
     */
    private static String trim(String value) {
        int start = 0;
        int end = value.length();
        while (start < end && Character.isWhitespace(value.charAt(start))) {
            start++;
        }
        while (end > start && Character.isWhitespace(value.charAt(end - 1))) {
            end--;
        }
        return value.substring(start, end);
    }
}
