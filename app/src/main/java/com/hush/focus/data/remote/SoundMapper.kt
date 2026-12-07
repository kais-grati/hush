package com.hush.focus.data.remote

import com.hush.focus.data.local.Sound

object SoundMapper {

    fun map(dto: SoundDto, category: SoundCategory, syncedAt: Long): Sound? {
        if (dto.id <= 0L) return null
        val preview = dto.previews?.get("preview-hq-mp3")
            ?: dto.previews?.get("preview-lq-mp3")
            ?: ""
        if (preview.isBlank()) return null
        val waveform = dto.images?.get("waveform_l")
            ?: dto.images?.get("waveform_m")
            ?: dto.images?.get("spectral_l")
            ?: ""
        val rawLicense = dto.license.orEmpty()
        val tags = dto.tags.orEmpty().take(6)
        return Sound(
            id = dto.id,
            name = clean(dto.name.orEmpty()).ifBlank { "Untitled sound" },
            description = clean(dto.description.orEmpty()).take(1200),
            tags = tags.joinToString(","),
            durationSec = dto.duration.toInt().coerceAtLeast(1),
            username = dto.username.orEmpty().ifBlank { "Freesound" },
            licenseUrl = licenseUrl(rawLicense),
            licenseLabel = licenseLabel(rawLicense),
            previewUrl = preview,
            waveformUrl = waveform,
            category = category.category,
            groupTag = category.groupTag,
            requiredLevel = category.requiredLevel,
            lastSyncedAt = syncedAt
        )
    }

    /**
     * Freesound returns a human-readable licence label such as
     * "Creative Commons 0" or "Attribution NonCommercial".
     */
    fun licenseLabel(license: String): String {
        val lower = license.lowercase()
        return when {
            lower.isBlank() -> "Creative Commons"
            lower.contains("creative commons 0") || lower == "cc0" -> "CC0 1.0"
            lower.contains("attribution noncommercial") -> "CC BY-NC 4.0"
            lower.contains("attribution") -> "CC BY 4.0"
            lower.contains("publicdomain/zero") -> "CC0 1.0"
            lower.contains("by-nc") -> "CC BY-NC 4.0"
            lower.contains("by/") -> "CC BY 4.0"
            lower.contains("sampling+") || lower.contains("sample+") -> "Sampling+ 1.0"
            lower.startsWith("http") -> "Creative Commons"
            else -> license
        }
    }

    fun licenseUrl(license: String): String {
        val lower = license.lowercase()
        return when {
            lower.startsWith("http") -> license
            lower.contains("creative commons 0") || lower == "cc0" ->
                "https://creativecommons.org/publicdomain/zero/1.0/"
            lower.contains("attribution noncommercial") || lower.contains("by-nc") ->
                "https://creativecommons.org/licenses/by-nc/4.0/"
            lower.contains("attribution") || lower.contains("by/") ->
                "https://creativecommons.org/licenses/by/4.0/"
            lower.isBlank() -> "https://freesound.org/"
            else -> "https://freesound.org/"
        }
    }

    fun clean(text: String): String =
        text.replace(Regex("<[^>]+>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace(Regex("\\s+"), " ")
            .trim()
}
