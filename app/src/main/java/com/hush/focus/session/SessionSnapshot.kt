package com.hush.focus.session

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class SessionSnapshot(
    val startedAt: Long,
    val plannedSec: Int,
    val soundId: Long?,
    val strict: Boolean,
    val graceSec: Int
)

object SessionSnapshotCodec {
    private val json = Json { ignoreUnknownKeys = true }

    fun encode(snapshot: SessionSnapshot): String = json.encodeToString(SessionSnapshot.serializer(), snapshot)

    fun decode(text: String): SessionSnapshot? = runCatching {
        json.decodeFromString(SessionSnapshot.serializer(), text)
    }.getOrNull()
}
