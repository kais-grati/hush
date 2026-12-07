package com.hush.focus.data.repo

import android.app.Activity
import android.content.Intent
import android.net.Uri
import com.hush.focus.BuildConfig
import com.hush.focus.data.local.SpotifyStore
import com.hush.focus.data.spotify.SpotifyAuth
import com.hush.focus.data.spotify.SpotifyDevice
import com.hush.focus.data.spotify.SpotifyDevicesResponse
import com.hush.focus.data.spotify.SpotifyErrorEnvelope
import com.hush.focus.data.spotify.SpotifyException
import com.hush.focus.data.spotify.SpotifyMe
import com.hush.focus.data.spotify.SpotifyPlayBody
import com.hush.focus.data.spotify.SpotifyPlaylist
import com.hush.focus.data.spotify.SpotifyPlaylistsResponse
import com.hush.focus.data.spotify.SpotifyState
import com.hush.focus.data.spotify.SpotifyTokenResponse
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Spotify playback control over the Web API. Hush never streams Spotify audio:
 * the Spotify app stays the player, and this only sends play/pause commands.
 */
class SpotifyRepository(
    private val store: SpotifyStore,
    scope: CoroutineScope
) {

    companion object {
        const val UNLOCK_LEVEL = 12
        const val REDIRECT_URI = "http://127.0.0.1:17890/callback"
        private const val PORT = 17890
        private const val API = "https://api.spotify.com"
    }

    private val clientId = BuildConfig.SPOTIFY_CLIENT_ID
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()
    private val tokenMutex = Mutex()
    private val _state = MutableStateFlow(SpotifyState(configured = clientId.isNotBlank()))
    val state = _state.asStateFlow()
    private var deviceId: String? = null

    init {
        scope.launch {
            store.state.collect { stored ->
                _state.update {
                    it.copy(
                        connected = stored.connected,
                        selectedUri = stored.selectedUri,
                        selectedName = stored.selectedName,
                        enabled = stored.enabled
                    )
                }
            }
        }
    }

    suspend fun connect(activity: Activity): Result<Unit> {
        if (!_state.value.configured) {
            return Result.failure(SpotifyException("Spotify is not configured in this build."))
        }
        _state.update { it.copy(connecting = true, error = null) }
        val verifier = SpotifyAuth.newVerifier()
        val expectedState = SpotifyAuth.newState()
        val server = LoopbackServer()
        return try {
            withContext(Dispatchers.IO) { server.start() }
            val url = SpotifyAuth.buildAuthorizeUrl(clientId, REDIRECT_URI, verifier, expectedState)
            withContext(Dispatchers.Main) {
                activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }
            val redirect = withTimeout(180_000) { server.awaitRedirect(expectedState) }
            if (redirect.error != null) throw SpotifyException("Spotify authorization was declined.")
            val code = redirect.code ?: throw SpotifyException("Spotify did not return a code.")
            val token = exchangeCode(code, verifier)
            store.saveTokens(token.access_token, token.refresh_token, expiresAt(token))
            deviceId = null
            runCatching { loadAccount() }
            runCatching { loadPlaylists() }
            _state.update { it.copy(connecting = false, connected = true, error = null) }
            Result.success(Unit)
        } catch (t: Throwable) {
            _state.update {
                it.copy(connecting = false, error = friendly(t))
            }
            Result.failure(t)
        } finally {
            server.close()
        }
    }

    suspend fun refreshAccount(): Result<Unit> = runCatching {
        if (!_state.value.connected) throw SpotifyException("Connect Spotify first.")
        loadAccount()
    }

    suspend fun refreshPlaylists(): Result<Unit> = runCatching {
        if (!_state.value.connected) throw SpotifyException("Connect Spotify first.")
        loadPlaylists()
        _state.update { it.copy(error = null) }
    }.onFailure { t ->
        _state.update { it.copy(error = friendly(t)) }
    }

    suspend fun selectPlaylist(playlist: SpotifyPlaylist) {
        store.setSelected(playlist.uri, playlist.name)
        _state.update {
            it.copy(selectedUri = playlist.uri, selectedName = playlist.name, error = null)
        }
    }

    suspend fun setEnabled(enabled: Boolean) {
        val allowed = enabled && _state.value.connected && _state.value.selectedUri != null
        store.setEnabled(allowed)
        _state.update { it.copy(enabled = allowed) }
    }

    suspend fun disconnect() {
        deviceId = null
        store.clearAll()
        _state.value = SpotifyState(configured = _state.value.configured)
    }

    suspend fun play(uri: String) {
        val body = json.encodeToString(SpotifyPlayBody(context_uri = uri))
        try {
            put("/v1/me/player/play", body)
        } catch (e: SpotifyException) {
            if (e.statusCode != 404) throw e
            val device = resolveDevice() ?: throw SpotifyException(
                "Open the Spotify app once, then try again.",
                404
            )
            put("/v1/me/player/play?device_id=${URLEncoder.encode(device, "UTF-8")}", body)
        }
    }

    suspend fun resume() {
        try {
            put("/v1/me/player/play", "{}")
        } catch (e: SpotifyException) {
            if (e.statusCode != 404) throw e
            val device = resolveDevice() ?: return
            put("/v1/me/player/play?device_id=${URLEncoder.encode(device, "UTF-8")}", "{}")
        }
    }

    suspend fun pause() {
        runCatching { put("/v1/me/player/pause", "") }
    }

    private suspend fun exchangeCode(code: String, verifier: String): SpotifyTokenResponse {
        val form = FormBody.Builder()
            .add("grant_type", "authorization_code")
            .add("code", code)
            .add("redirect_uri", REDIRECT_URI)
            .add("client_id", clientId)
            .add("code_verifier", verifier)
            .build()
        val request = Request.Builder().url(SpotifyAuth.TOKEN_URL).post(form).build()
        val body = withContext(Dispatchers.IO) {
            http.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw SpotifyException("Spotify sign-in failed (${response.code}).", response.code)
                }
                text
            }
        }
        return json.decodeFromString<SpotifyTokenResponse>(body)
    }

    private fun expiresAt(token: SpotifyTokenResponse): Long =
        System.currentTimeMillis() + token.expires_in * 1000L - 60_000L

    private suspend fun loadAccount() {
        val body = call(Request.Builder().url("$API/v1/me").build())
        val me = json.decodeFromString<SpotifyMe>(body)
        _state.update {
            it.copy(userName = me.display_name, premium = me.product == "premium")
        }
    }

    private suspend fun loadPlaylists() {
        val body = call(Request.Builder().url("$API/v1/me/playlists?limit=50").build())
        val response = json.decodeFromString<SpotifyPlaylistsResponse>(body)
        val playlists = response.items
            .filter { it.uri.isNotBlank() }
            .map {
                SpotifyPlaylist(
                    uri = it.uri,
                    name = it.name.ifBlank { "Untitled playlist" },
                    trackCount = it.tracks?.total ?: 0
                )
            }
        _state.update { it.copy(playlists = playlists) }
    }

    private suspend fun resolveDevice(): String? {
        deviceId?.let { return it }
        val body = call(Request.Builder().url("$API/v1/me/player/devices").build())
        val devices = json.decodeFromString<SpotifyDevicesResponse>(body).devices
        val chosen = pickDevice(devices)
        deviceId = chosen?.id
        return deviceId
    }

    private fun pickDevice(devices: List<SpotifyDevice>): SpotifyDevice? =
        devices.firstOrNull { it.is_active && it.id != null }
            ?: devices.firstOrNull { it.type == "Smartphone" && it.id != null }
            ?: devices.firstOrNull { it.id != null }

    private suspend fun put(path: String, body: String) {
        val request = Request.Builder()
            .url(API + path)
            .put(body.toRequestBody("application/json".toMediaType()))
            .build()
        call(request)
    }

    private suspend fun call(original: Request): String = withContext(Dispatchers.IO) {
        var token = accessToken()
        var request = original.newBuilder()
            .header("Authorization", "Bearer $token")
            .build()
        var response = http.newCall(request).execute()
        if (response.code == 401) {
            response.close()
            token = refreshToken(force = true)
            request = original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
            response = http.newCall(request).execute()
        }
        response.use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw toException(resp.code, text)
            text
        }
    }

    private suspend fun accessToken(): String {
        val stored = store.state.first()
        val access = stored.accessToken
        if (!access.isNullOrBlank() && stored.expiresAt > System.currentTimeMillis() + 60_000) {
            return access
        }
        return refreshToken(force = false)
    }

    private suspend fun refreshToken(force: Boolean): String = tokenMutex.withLock {
        val stored = store.state.first()
        val access = stored.accessToken
        if (!force && !access.isNullOrBlank() && stored.expiresAt > System.currentTimeMillis() + 60_000) {
            return@withLock access
        }
        val refresh = stored.refreshToken
            ?: throw SpotifyException("Connect Spotify first.", 401)
        val form = FormBody.Builder()
            .add("grant_type", "refresh_token")
            .add("refresh_token", refresh)
            .add("client_id", clientId)
            .build()
        val request = Request.Builder().url(SpotifyAuth.TOKEN_URL).post(form).build()
        val body = withContext(Dispatchers.IO) {
            http.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    if (response.code == 400 || response.code == 401) {
                        store.clearTokens()
                        deviceId = null
                        _state.update {
                            it.copy(
                                connected = false,
                                enabled = false,
                                error = "Spotify session expired. Connect again."
                            )
                        }
                    }
                    throw SpotifyException("Spotify session expired. Connect again.", response.code)
                }
                text
            }
        }
        val token = json.decodeFromString<SpotifyTokenResponse>(body)
        store.saveTokens(token.access_token, token.refresh_token, expiresAt(token))
        token.access_token
    }

    private fun friendly(t: Throwable): String = when (t) {
        is java.net.UnknownHostException -> "No internet connection."
        is java.net.SocketTimeoutException -> "Spotify took too long to respond."
        is SpotifyException -> t.message ?: "Spotify error."
        else -> t.message ?: "Could not reach Spotify."
    }

    private fun toException(code: Int, body: String): SpotifyException {
        val message = runCatching {
            json.decodeFromString<SpotifyErrorEnvelope>(body).error?.message
        }.getOrNull()
        return when {
            code == 401 -> SpotifyException("Spotify session expired. Connect again.", code)
            code == 403 -> SpotifyException(
                "Spotify Premium is required to control playback.",
                code
            )
            code == 404 -> SpotifyException("No active Spotify device.", code)
            code == 429 -> SpotifyException("Spotify is rate limiting. Try again shortly.", code)
            !message.isNullOrBlank() -> SpotifyException(message, code)
            else -> SpotifyException("Spotify error $code.", code)
        }
    }

    private class LoopbackServer {
        private var socket: ServerSocket? = null

        fun start() {
            val server = ServerSocket()
            server.reuseAddress = true
            server.bind(InetSocketAddress(InetAddress.getByName("127.0.0.1"), PORT))
            server.soTimeout = 2_000
            socket = server
        }

        suspend fun awaitRedirect(expectedState: String): SpotifyAuth.Redirect =
            withContext(Dispatchers.IO) {
                val deadline = System.currentTimeMillis() + 170_000
                while (System.currentTimeMillis() < deadline) {
                    val server = socket ?: throw SpotifyException("Spotify sign-in was cancelled.")
                    val client = try {
                        server.accept()
                    } catch (_: SocketTimeoutException) {
                        continue
                    }
                    client.use {
                        val reader = BufferedReader(InputStreamReader(it.getInputStream()))
                        val requestLine = reader.readLine().orEmpty()
                        val target = requestLine.split(' ').getOrNull(1).orEmpty()
                        val query = target.substringAfter('?', "")
                        val redirect = SpotifyAuth.parseRedirect(query)
                        val done = redirect?.code != null || redirect?.error != null
                        respond(it.getOutputStream(), done)
                        if (done) {
                            if (redirect?.state != expectedState) {
                                throw SpotifyException("Spotify sign-in could not be verified.")
                            }
                            return@withContext redirect
                        }
                    }
                }
                throw SpotifyException("Spotify sign-in timed out.")
            }

        private fun respond(output: OutputStream, done: Boolean) {
            val message = if (done) {
                "<h1>Hush is connected</h1><p>You can close this tab and return to Hush.</p>"
            } else {
                "<h1>Waiting for Spotify…</h1>"
            }
            val html = """
                <!doctype html><html><head><meta name="viewport" content="width=device-width">
                <style>body{background:#08080a;color:#f5f1ea;font-family:sans-serif;display:flex;
                align-items:center;justify-content:center;height:100vh;margin:0;text-align:center}
                p{color:#a8a29a}</style></head><body><div>$message</div></body></html>
            """.trimIndent()
            val bytes = html.toByteArray(Charsets.UTF_8)
            val header = buildString {
                append("HTTP/1.1 200 OK\r\n")
                append("Content-Type: text/html; charset=utf-8\r\n")
                append("Content-Length: ${bytes.size}\r\n")
                append("Connection: close\r\n\r\n")
            }.toByteArray(Charsets.US_ASCII)
            output.write(header)
            output.write(bytes)
            output.flush()
        }

        fun close() {
            runCatching { socket?.close() }
            socket = null
        }
    }
}
