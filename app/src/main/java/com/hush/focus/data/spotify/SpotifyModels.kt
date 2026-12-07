package com.hush.focus.data.spotify

import kotlinx.serialization.Serializable

data class SpotifyPlaylist(
    val uri: String,
    val name: String,
    val trackCount: Int
)

data class SpotifyState(
    val configured: Boolean = true,
    val connected: Boolean = false,
    val connecting: Boolean = false,
    val userName: String? = null,
    val premium: Boolean? = null,
    val playlists: List<SpotifyPlaylist> = emptyList(),
    val selectedUri: String? = null,
    val selectedName: String? = null,
    val enabled: Boolean = false,
    val error: String? = null
) {
    val canPlay: Boolean get() = connected && selectedUri != null
}

class SpotifyException(message: String, val statusCode: Int = 0) : Exception(message)

@Serializable
data class SpotifyTokenResponse(
    val access_token: String,
    val token_type: String? = null,
    val expires_in: Int = 3600,
    val refresh_token: String? = null,
    val scope: String? = null
)

@Serializable
data class SpotifyMe(
    val display_name: String? = null,
    val product: String? = null
)

@Serializable
data class SpotifyPlaylistsResponse(
    val items: List<SpotifyPlaylistDto> = emptyList()
)

@Serializable
data class SpotifyPlaylistDto(
    val uri: String = "",
    val name: String = "",
    val tracks: SpotifyTracks? = null
)

@Serializable
data class SpotifyTracks(val total: Int = 0)

@Serializable
data class SpotifyDevicesResponse(
    val devices: List<SpotifyDevice> = emptyList()
)

@Serializable
data class SpotifyDevice(
    val id: String? = null,
    val is_active: Boolean = false,
    val type: String? = null,
    val name: String? = null
)

@Serializable
data class SpotifyPlayBody(val context_uri: String? = null)

@Serializable
data class SpotifyErrorEnvelope(val error: SpotifyErrorBody? = null)

@Serializable
data class SpotifyErrorBody(val status: Int = 0, val message: String = "")
