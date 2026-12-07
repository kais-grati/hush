package com.hush.focus.data.repo

import com.hush.focus.data.local.Sound

/**
 * Server data is refreshed, local-only fields are kept. This is deliberately a
 * pure function so the merge rule can be unit tested without a network.
 */
object SoundMerge {
    fun merge(fresh: Sound, local: Sound?): Sound {
        if (local == null) return fresh
        return fresh.copy(
            isFavorite = local.isFavorite,
            playCount = local.playCount
        )
    }
}
