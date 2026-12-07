package com.hush.focus.data.spotify

import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * Pure helpers for Spotify's authorization-code-with-PKCE flow. Kept free of
 * Android types so the URL and redirect parsing can be unit tested.
 */
object SpotifyAuth {

    const val AUTHORIZE_URL = "https://accounts.spotify.com/authorize"
    const val TOKEN_URL = "https://accounts.spotify.com/api/token"
    const val SCOPES =
        "user-read-playback-state user-modify-playback-state playlist-read-private playlist-read-collaborative"

    data class Redirect(
        val code: String?,
        val state: String?,
        val error: String?
    )

    fun newVerifier(random: SecureRandom = SecureRandom()): String {
        val bytes = ByteArray(64).also(random::nextBytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun challenge(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        return Base64.getUrlEncoder().withoutPadding().encodeToString(digest)
    }

    fun newState(random: SecureRandom = SecureRandom()): String {
        val bytes = ByteArray(16).also(random::nextBytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun buildAuthorizeUrl(
        clientId: String,
        redirectUri: String,
        verifier: String,
        state: String
    ): String {
        fun enc(value: String) = URLEncoder.encode(value, "UTF-8")
        return buildString {
            append(AUTHORIZE_URL)
            append("?response_type=code")
            append("&client_id=").append(enc(clientId))
            append("&redirect_uri=").append(enc(redirectUri))
            append("&scope=").append(enc(SCOPES))
            append("&state=").append(enc(state))
            append("&code_challenge_method=S256")
            append("&code_challenge=").append(enc(challenge(verifier)))
        }
    }

    /** Parses the query string of the loopback redirect, e.g. "code=...&state=...". */
    fun parseRedirect(query: String?): Redirect? {
        if (query.isNullOrBlank()) return null
        val params = query.split('&').mapNotNull { pair ->
            val index = pair.indexOf('=')
            if (index <= 0) return@mapNotNull null
            val key = pair.substring(0, index)
            val value = URLDecoder.decode(pair.substring(index + 1), "UTF-8")
            key to value
        }.toMap()
        val code = params["code"]
        val state = params["state"]
        val error = params["error"]
        if (code == null && state == null && error == null) return null
        return Redirect(code, state, error)
    }
}
