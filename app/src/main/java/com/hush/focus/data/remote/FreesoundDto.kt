package com.hush.focus.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SearchResponse(
    val count: Int = 0,
    val next: String? = null,
    val previous: String? = null,
    val results: List<SoundDto> = emptyList()
)

@Serializable
data class SoundDto(
    val id: Long = 0,
    val name: String? = "",
    val description: String? = "",
    val tags: List<String>? = emptyList(),
    val duration: Double = 0.0,
    val username: String? = "",
    val license: String? = "",
    val previews: Map<String, String>? = emptyMap(),
    val images: Map<String, String>? = emptyMap()
)

@Serializable
data class SeedSound(
    val id: Long,
    val name: String,
    val description: String = "",
    val tags: List<String> = emptyList(),
    val durationSec: Int = 180,
    val username: String = "Hush Studio",
    val licenseUrl: String = "https://creativecommons.org/publicdomain/zero/1.0/",
    val licenseLabel: String = "CC0 1.0",
    val previewUrl: String,
    val waveformUrl: String,
    val category: String,
    val groupTag: String,
    val requiredLevel: Int
)

data class SoundCategory(
    val query: String,
    val category: String,
    val groupTag: String,
    val requiredLevel: Int
)

object SoundCategories {
    val all = listOf(
        SoundCategory("rain", "Rain", "Nature", 1),
        SoundCategory("white noise", "White Noise", "Noise", 1),
        SoundCategory("forest", "Forest", "Nature", 3),
        SoundCategory("cafe chatter", "Cafe", "Urban", 3),
        SoundCategory("thunderstorm", "Thunderstorm", "Nature", 5),
        SoundCategory("ocean waves", "Ocean", "Nature", 5),
        SoundCategory("night train", "Night Train", "Urban", 8),
        SoundCategory("library ambience", "Library", "Urban", 8),
        SoundCategory("campfire", "Campfire", "Nature", 8),
        SoundCategory("antarctic wind", "Wind", "Nature", 12),
        SoundCategory("tokyo subway", "Subway", "Urban", 12),
        SoundCategory("monastery", "Monastery", "Urban", 12)
    )
}
