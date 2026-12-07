package com.hush.focus.data.repo.javaport;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.Gson;
import com.hush.focus.BuildConfig;
import com.hush.focus.data.local.javaport.SpotifyStore;
import com.hush.focus.data.local.javaport.StoredSpotify;
import com.hush.focus.data.spotify.javaport.SpotifyAuth;
import com.hush.focus.data.spotify.javaport.SpotifyDevice;
import com.hush.focus.data.spotify.javaport.SpotifyDevicesResponse;
import com.hush.focus.data.spotify.javaport.SpotifyErrorEnvelope;
import com.hush.focus.data.spotify.javaport.SpotifyException;
import com.hush.focus.data.spotify.javaport.SpotifyMe;
import com.hush.focus.data.spotify.javaport.SpotifyPlayBody;
import com.hush.focus.data.spotify.javaport.SpotifyPlaylist;
import com.hush.focus.data.spotify.javaport.SpotifyPlaylistDto;
import com.hush.focus.data.spotify.javaport.SpotifyPlaylistsResponse;
import com.hush.focus.data.spotify.javaport.SpotifyState;
import com.hush.focus.data.spotify.javaport.SpotifyTokenResponse;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;

import okhttp3.FormBody;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Spotify playback control over the Web API. Hush never streams Spotify audio:
 * the Spotify app stays the player, and this only sends play/pause commands.
 *
 * <p>Java port of the Kotlin repository. Suspending calls become tasks on one
 * background executor, the {@code StateFlow} becomes {@link LiveData} backed by
 * an atomic snapshot, and the token {@code Mutex} becomes a {@link ReentrantLock}.
 */
public final class SpotifyRepository {

    public static final int UNLOCK_LEVEL = 12;
    public static final String REDIRECT_URI = "http://127.0.0.1:17890/callback";

    private static final int PORT = 17890;
    private static final String API = "https://api.spotify.com";
    private static final long EXPIRY_MARGIN_MS = 60_000L;
    private static final long SIGN_IN_DEADLINE_MS = 170_000L;
    private static final MediaType JSON = MediaType.parse("application/json");

    private final SpotifyStore store;
    private final String clientId;
    private final Gson gson = new Gson();
    private final OkHttpClient http;
    private final ReentrantLock tokenLock = new ReentrantLock();
    private final ExecutorService executor;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Object stateLock = new Object();
    private final AtomicReference<SpotifyState> stateRef;
    private final MutableLiveData<SpotifyState> state;

    @Nullable
    private volatile String deviceId;

    public SpotifyRepository(SpotifyStore store) {
        this.store = store;
        this.clientId = BuildConfig.SPOTIFY_CLIENT_ID;
        this.http = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(25, TimeUnit.SECONDS)
                .build();
        this.executor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "hush-spotify");
            thread.setDaemon(true);
            return thread;
        });
        SpotifyState initial = new SpotifyState(!isBlank(clientId));
        this.stateRef = new AtomicReference<>(initial);
        this.state = new MutableLiveData<>(initial);
        store.state().subscribe(this::applyStored, error -> {
            // The Kotlin collector had no error branch either; keep the last state.
        });
    }

    public LiveData<SpotifyState> getState() {
        return state;
    }

    /** Current snapshot, safe to read from any thread. */
    public SpotifyState getStateValue() {
        return stateRef.get();
    }

    /**
     * Runs the loopback OAuth flow. Mirrors the Kotlin {@code Result}: failures
     * are reported through {@link SpotifyState#getError()} and {@code false}.
     */
    public CompletableFuture<Boolean> connect(Activity activity) {
        return CompletableFuture.supplyAsync(() -> connectBlocking(activity), executor);
    }

    public CompletableFuture<Boolean> refreshAccount() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                if (!stateRef.get().isConnected()) {
                    throw new SpotifyException("Connect Spotify first.");
                }
                loadAccount();
                return true;
            } catch (Exception error) {
                // Kotlin's runCatching did not surface account errors in the state.
                return false;
            }
        }, executor);
    }

    public CompletableFuture<Boolean> refreshPlaylists() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                if (!stateRef.get().isConnected()) {
                    throw new SpotifyException("Connect Spotify first.");
                }
                loadPlaylists();
                update(builder -> builder.error(null));
                return true;
            } catch (Exception error) {
                update(builder -> builder.error(friendly(error)));
                return false;
            }
        }, executor);
    }

    public CompletableFuture<Void> selectPlaylist(SpotifyPlaylist playlist) {
        return CompletableFuture.runAsync(() -> {
            store.setSelected(playlist.getUri(), playlist.getName()).blockingAwait();
            update(builder -> builder
                    .selectedUri(playlist.getUri())
                    .selectedName(playlist.getName())
                    .error(null));
        }, executor);
    }

    public CompletableFuture<Void> setEnabled(boolean enabled) {
        return CompletableFuture.runAsync(() -> {
            SpotifyState snapshot = stateRef.get();
            boolean allowed = enabled && snapshot.isConnected() && snapshot.getSelectedUri() != null;
            store.setEnabled(allowed).blockingAwait();
            update(builder -> builder.enabled(allowed));
        }, executor);
    }

    public CompletableFuture<Void> disconnect() {
        return CompletableFuture.runAsync(() -> {
            deviceId = null;
            store.clearAll().blockingAwait();
            setState(new SpotifyState(stateRef.get().isConfigured()));
        }, executor);
    }

    public CompletableFuture<Void> play(String uri) {
        return CompletableFuture.runAsync(() -> {
            try {
                String body = gson.toJson(new SpotifyPlayBody(uri));
                try {
                    put("/v1/me/player/play", body);
                } catch (SpotifyException error) {
                    if (error.getStatusCode() != 404) {
                        throw error;
                    }
                    String device = resolveDevice();
                    if (device == null) {
                        throw new SpotifyException(
                                "Open the Spotify app once, then try again.",
                                404
                        );
                    }
                    put("/v1/me/player/play?device_id=" + urlEncode(device), body);
                }
            } catch (IOException error) {
                throw new CompletionException(error);
            }
        }, executor);
    }

    public CompletableFuture<Void> resume() {
        return CompletableFuture.runAsync(() -> {
            try {
                try {
                    put("/v1/me/player/play", "{}");
                } catch (SpotifyException error) {
                    if (error.getStatusCode() != 404) {
                        throw error;
                    }
                    String device = resolveDevice();
                    if (device == null) {
                        return;
                    }
                    put("/v1/me/player/play?device_id=" + urlEncode(device), "{}");
                }
            } catch (IOException error) {
                throw new CompletionException(error);
            }
        }, executor);
    }

    public CompletableFuture<Void> pause() {
        return CompletableFuture.runAsync(() -> {
            try {
                put("/v1/me/player/pause", "");
            } catch (Exception ignored) {
                // Kotlin wrapped pause in runCatching.
            }
        }, executor);
    }

    private boolean connectBlocking(Activity activity) {
        if (!stateRef.get().isConfigured()) {
            return false;
        }
        update(builder -> builder.connecting(true).error(null));
        String verifier = SpotifyAuth.newVerifier();
        String expectedState = SpotifyAuth.newState();
        LoopbackServer server = new LoopbackServer();
        try {
            server.start();
            String url = SpotifyAuth.buildAuthorizeUrl(
                    clientId,
                    REDIRECT_URI,
                    verifier,
                    expectedState
            );
            openAuthorization(activity, url);
            SpotifyAuth.Redirect redirect = server.awaitRedirect(expectedState);
            if (redirect.getError() != null) {
                throw new SpotifyException("Spotify authorization was declined.");
            }
            String code = redirect.getCode();
            if (code == null) {
                throw new SpotifyException("Spotify did not return a code.");
            }
            SpotifyTokenResponse token = exchangeCode(code, verifier);
            store.saveTokens(
                    token.access_token,
                    token.refresh_token,
                    expiresAt(token)
            ).blockingAwait();
            deviceId = null;
            try {
                loadAccount();
            } catch (Exception ignored) {
                // Kotlin used runCatching and still considered the connection good.
            }
            try {
                loadPlaylists();
            } catch (Exception ignored) {
                // Kotlin used runCatching and still considered the connection good.
            }
            update(builder -> builder.connecting(false).connected(true).error(null));
            return true;
        } catch (Throwable error) {
            update(builder -> builder.connecting(false).error(friendly(error)));
            return false;
        } finally {
            server.close();
        }
    }

    private void openAuthorization(Activity activity, String url) throws Exception {
        CompletableFuture<Void> started = new CompletableFuture<>();
        mainHandler.post(() -> {
            try {
                activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                started.complete(null);
            } catch (Throwable error) {
                started.completeExceptionally(error);
            }
        });
        try {
            started.get(10, TimeUnit.SECONDS);
        } catch (ExecutionException error) {
            Throwable cause = error.getCause();
            if (cause instanceof Exception) {
                throw (Exception) cause;
            }
            throw error;
        }
    }

    private SpotifyTokenResponse exchangeCode(String code, String verifier) throws IOException {
        FormBody form = new FormBody.Builder()
                .add("grant_type", "authorization_code")
                .add("code", code)
                .add("redirect_uri", REDIRECT_URI)
                .add("client_id", clientId)
                .add("code_verifier", verifier)
                .build();
        Request request = new Request.Builder().url(SpotifyAuth.TOKEN_URL).post(form).build();
        String body;
        try (Response response = http.newCall(request).execute()) {
            body = response.body() != null ? response.body().string() : "";
            if (!response.isSuccessful()) {
                throw new SpotifyException(
                        "Spotify sign-in failed (" + response.code() + ").",
                        response.code()
                );
            }
        }
        SpotifyTokenResponse token = gson.fromJson(body, SpotifyTokenResponse.class);
        if (token == null || isBlank(token.access_token)) {
            throw new SpotifyException("Spotify did not return a token.");
        }
        return token;
    }

    private long expiresAt(SpotifyTokenResponse token) {
        return System.currentTimeMillis() + (long) token.expires_in * 1000L - EXPIRY_MARGIN_MS;
    }

    private void loadAccount() throws IOException {
        String body = call(new Request.Builder().url(API + "/v1/me").build());
        SpotifyMe me = gson.fromJson(body, SpotifyMe.class);
        if (me == null) {
            throw new SpotifyException("Spotify returned no account.");
        }
        update(builder -> builder
                .userName(me.display_name)
                .premium("premium".equals(me.product)));
    }

    private void loadPlaylists() throws IOException {
        String body = call(new Request.Builder()
                .url(API + "/v1/me/playlists?limit=50")
                .build());
        SpotifyPlaylistsResponse response = gson.fromJson(body, SpotifyPlaylistsResponse.class);
        List<SpotifyPlaylistDto> items = response != null && response.items != null
                ? response.items
                : Collections.emptyList();
        List<SpotifyPlaylist> playlists = new ArrayList<>();
        for (SpotifyPlaylistDto item : items) {
            if (item == null || isBlank(item.uri)) {
                continue;
            }
            playlists.add(new SpotifyPlaylist(
                    item.uri,
                    isBlank(item.name) ? "Untitled playlist" : item.name
            ));
        }
        update(builder -> builder.playlists(playlists));
    }

    @Nullable
    private String resolveDevice() throws IOException {
        String cached = deviceId;
        if (cached != null) {
            return cached;
        }
        String body = call(new Request.Builder()
                .url(API + "/v1/me/player/devices")
                .build());
        SpotifyDevicesResponse response = gson.fromJson(body, SpotifyDevicesResponse.class);
        List<SpotifyDevice> devices = response != null && response.devices != null
                ? response.devices
                : Collections.emptyList();
        SpotifyDevice chosen = pickDevice(devices);
        deviceId = chosen != null ? chosen.id : null;
        return deviceId;
    }

    @Nullable
    private static SpotifyDevice pickDevice(List<SpotifyDevice> devices) {
        for (SpotifyDevice device : devices) {
            if (device != null && device.is_active && device.id != null) {
                return device;
            }
        }
        for (SpotifyDevice device : devices) {
            if (device != null && "Smartphone".equals(device.type) && device.id != null) {
                return device;
            }
        }
        for (SpotifyDevice device : devices) {
            if (device != null && device.id != null) {
                return device;
            }
        }
        return null;
    }

    private void put(String path, String body) throws IOException {
        Request request = new Request.Builder()
                .url(API + path)
                .put(RequestBody.create(body, JSON))
                .build();
        call(request);
    }

    private String call(Request original) throws IOException {
        String token = accessToken();
        Request request = original.newBuilder()
                .header("Authorization", "Bearer " + token)
                .build();
        Response response = http.newCall(request).execute();
        if (response.code() == 401) {
            response.close();
            token = refreshToken(true);
            request = original.newBuilder()
                    .header("Authorization", "Bearer " + token)
                    .build();
            response = http.newCall(request).execute();
        }
        try (Response checked = response) {
            String text = checked.body() != null ? checked.body().string() : "";
            if (!checked.isSuccessful()) {
                throw toException(checked.code(), text);
            }
            return text;
        }
    }

    private String accessToken() throws IOException {
        StoredSpotify stored = readStored();
        String access = stored.getAccessToken();
        if (!isBlank(access)
                && stored.getExpiresAt() > System.currentTimeMillis() + EXPIRY_MARGIN_MS) {
            return access;
        }
        return refreshToken(false);
    }

    private String refreshToken(boolean force) throws IOException {
        tokenLock.lock();
        try {
            StoredSpotify stored = readStored();
            String access = stored.getAccessToken();
            if (!force
                    && !isBlank(access)
                    && stored.getExpiresAt() > System.currentTimeMillis() + EXPIRY_MARGIN_MS) {
                return access;
            }
            String refresh = stored.getRefreshToken();
            if (refresh == null) {
                throw new SpotifyException("Connect Spotify first.", 401);
            }
            FormBody form = new FormBody.Builder()
                    .add("grant_type", "refresh_token")
                    .add("refresh_token", refresh)
                    .add("client_id", clientId)
                    .build();
            Request request = new Request.Builder().url(SpotifyAuth.TOKEN_URL).post(form).build();
            String body;
            try (Response response = http.newCall(request).execute()) {
                body = response.body() != null ? response.body().string() : "";
                if (!response.isSuccessful()) {
                    if (response.code() == 400 || response.code() == 401) {
                        store.clearTokens().blockingAwait();
                        deviceId = null;
                        update(builder -> builder
                                .connected(false)
                                .enabled(false)
                                .error("Spotify session expired. Connect again."));
                    }
                    throw new SpotifyException(
                            "Spotify session expired. Connect again.",
                            response.code()
                    );
                }
            }
            SpotifyTokenResponse token = gson.fromJson(body, SpotifyTokenResponse.class);
            if (token == null || isBlank(token.access_token)) {
                throw new SpotifyException("Spotify did not return a token.");
            }
            store.saveTokens(
                    token.access_token,
                    token.refresh_token,
                    expiresAt(token)
            ).blockingAwait();
            return token.access_token;
        } finally {
            tokenLock.unlock();
        }
    }

    private StoredSpotify readStored() {
        return store.state().firstOrError().blockingGet();
    }

    private String friendly(Throwable error) {
        if (error instanceof java.net.UnknownHostException) {
            return "No internet connection.";
        }
        if (error instanceof SocketTimeoutException) {
            return "Spotify took too long to respond.";
        }
        if (error instanceof SpotifyException) {
            return error.getMessage() != null ? error.getMessage() : "Spotify error.";
        }
        return error.getMessage() != null ? error.getMessage() : "Could not reach Spotify.";
    }

    private SpotifyException toException(int code, String body) {
        String message = null;
        try {
            SpotifyErrorEnvelope envelope = gson.fromJson(body, SpotifyErrorEnvelope.class);
            if (envelope != null && envelope.error != null) {
                message = envelope.error.message;
            }
        } catch (RuntimeException ignored) {
            // Kotlin wrapped error-body decoding in runCatching.
        }
        if (code == 401) {
            return new SpotifyException("Spotify session expired. Connect again.", code);
        }
        if (code == 403) {
            return new SpotifyException(
                    "Spotify Premium is required to control playback.",
                    code
            );
        }
        if (code == 404) {
            return new SpotifyException("No active Spotify device.", code);
        }
        if (code == 429) {
            return new SpotifyException("Spotify is rate limiting. Try again shortly.", code);
        }
        if (!isBlank(message)) {
            return new SpotifyException(message, code);
        }
        return new SpotifyException("Spotify error " + code + ".", code);
    }

    private void applyStored(StoredSpotify stored) {
        update(builder -> builder
                .connected(stored.isConnected())
                .selectedUri(stored.getSelectedUri())
                .selectedName(stored.getSelectedName())
                .enabled(stored.isEnabled()));
    }

    private void update(Consumer<SpotifyState.Builder> mutation) {
        synchronized (stateLock) {
            SpotifyState.Builder builder = stateRef.get().toBuilder();
            mutation.accept(builder);
            setStateLocked(builder.build());
        }
    }

    private void setState(SpotifyState next) {
        synchronized (stateLock) {
            setStateLocked(next);
        }
    }

    private void setStateLocked(SpotifyState next) {
        stateRef.set(next);
        state.postValue(next);
    }

    private static String urlEncode(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (UnsupportedEncodingException error) {
            throw new IllegalStateException("UTF-8 is unavailable", error);
        }
    }

    private static boolean isBlank(@Nullable String value) {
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

    /** Loopback HTTP server that receives Spotify's authorization redirect. */
    private static final class LoopbackServer {

        @Nullable
        private ServerSocket socket;

        void start() throws IOException {
            ServerSocket server = new ServerSocket();
            server.setReuseAddress(true);
            server.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), PORT));
            server.setSoTimeout(2_000);
            socket = server;
        }

        SpotifyAuth.Redirect awaitRedirect(String expectedState) throws IOException {
            long deadline = System.currentTimeMillis() + SIGN_IN_DEADLINE_MS;
            while (System.currentTimeMillis() < deadline) {
                ServerSocket server = socket;
                if (server == null) {
                    throw new SpotifyException("Spotify sign-in was cancelled.");
                }
                Socket client;
                try {
                    client = server.accept();
                } catch (SocketTimeoutException timeout) {
                    continue;
                }
                try (Socket open = client) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(
                            open.getInputStream(),
                            StandardCharsets.UTF_8
                    ));
                    String requestLine = reader.readLine();
                    if (requestLine == null) {
                        requestLine = "";
                    }
                    String[] parts = requestLine.split(" ");
                    String target = parts.length > 1 ? parts[1] : "";
                    int question = target.indexOf('?');
                    String query = question >= 0 ? target.substring(question + 1) : "";
                    SpotifyAuth.Redirect redirect = SpotifyAuth.parseRedirect(query);
                    boolean done = redirect != null
                            && (redirect.getCode() != null || redirect.getError() != null);
                    respond(open.getOutputStream(), done);
                    if (done) {
                        if (!expectedState.equals(redirect.getState())) {
                            throw new SpotifyException(
                                    "Spotify sign-in could not be verified."
                            );
                        }
                        return redirect;
                    }
                }
            }
            throw new SpotifyException("Spotify sign-in timed out.");
        }

        private static void respond(OutputStream output, boolean done) throws IOException {
            String message = done
                    ? "<h1>Hush is connected</h1>"
                    + "<p>You can close this tab and return to Hush.</p>"
                    : "<h1>Waiting for Spotify…</h1>";
            String html = "<!doctype html><html><head>"
                    + "<meta name=\"viewport\" content=\"width=device-width\">\n"
                    + "<style>body{background:#08080a;color:#f5f1ea;font-family:sans-serif;"
                    + "display:flex;\n"
                    + "align-items:center;justify-content:center;height:100vh;margin:0;"
                    + "text-align:center}\n"
                    + "p{color:#a8a29a}</style></head><body><div>"
                    + message
                    + "</div></body></html>";
            byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
            String header = "HTTP/1.1 200 OK\r\n"
                    + "Content-Type: text/html; charset=utf-8\r\n"
                    + "Content-Length: " + bytes.length + "\r\n"
                    + "Connection: close\r\n\r\n";
            output.write(header.getBytes(StandardCharsets.US_ASCII));
            output.write(bytes);
            output.flush();
        }

        void close() {
            ServerSocket server = socket;
            socket = null;
            if (server != null) {
                try {
                    server.close();
                } catch (IOException ignored) {
                    // Closing an already closed server is fine.
                }
            }
        }
    }
}
