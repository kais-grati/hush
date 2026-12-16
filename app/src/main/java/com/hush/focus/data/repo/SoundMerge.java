package com.hush.focus.data.repo;

import androidx.annotation.Nullable;

import com.hush.focus.data.local.Sound;

/**
 * Server data is refreshed, local-only fields are kept. Deliberately a pure function so the merge
 * rule can be unit tested without a network.
 */
public final class SoundMerge {

    private SoundMerge() {
    }



    /**
     * Merges remote sounds with local favorites and play counts.
     *
     * @param fresh the fresh
     * @param local the local
     * @return the resulting value
     */
    public static Sound merge(Sound fresh, @Nullable Sound local) {
        if (local == null) {
            return fresh;
        }
        Sound merged = new Sound();
        merged.id = fresh.id;
        merged.name = fresh.name;
        merged.description = fresh.description;
        merged.tags = fresh.tags;
        merged.durationSec = fresh.durationSec;
        merged.username = fresh.username;
        merged.licenseUrl = fresh.licenseUrl;
        merged.licenseLabel = fresh.licenseLabel;
        merged.previewUrl = fresh.previewUrl;
        merged.waveformUrl = fresh.waveformUrl;
        merged.category = fresh.category;
        merged.groupTag = fresh.groupTag;
        merged.requiredLevel = fresh.requiredLevel;
        merged.isFavorite = local.isFavorite;
        merged.playCount = local.playCount;
        merged.lastSyncedAt = fresh.lastSyncedAt;
        return merged;
    }
}
