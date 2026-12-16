package com.hush.focus.data.spotify;

import androidx.annotation.Nullable;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Pure helpers for Spotify's authorization-code-with-PKCE flow. Kept free of Android types so the
 * URL and redirect parsing can be unit tested.
 */
public final class SpotifyAuth {

    public static final String AUTHORIZE_URL = "https://accounts.spotify.com/authorize";
    public static final String TOKEN_URL = "https://accounts.spotify.com/api/token";
    public static final String SCOPES =
            "user-read-playback-state user-modify-playback-state "
                    + "playlist-read-private playlist-read-collaborative";

    private static final String UTF_8 = "UTF-8";

    private SpotifyAuth() {
    }



    /**
     * Query parameters of the loopback redirect.
     */
    public static final class Redirect {

        @Nullable
        private final String code;
        @Nullable
        private final String state;
        @Nullable
        private final String error;

        public Redirect(@Nullable String code, @Nullable String state, @Nullable String error) {
            this.code = code;
            this.state = state;
            this.error = error;
        }

        @Nullable
        public String getCode() {
            return code;
        }

        @Nullable
        public String getState() {
            return state;
        }

        @Nullable
        public String getError() {
            return error;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Redirect)) {
                return false;
            }
            Redirect that = (Redirect) other;
            return Objects.equals(code, that.code)
                    && Objects.equals(state, that.state)
                    && Objects.equals(error, that.error);
        }

        @Override
        public int hashCode() {
            return Objects.hash(code, state, error);
        }

        @Override
        public String toString() {
            return "Redirect(code=" + code + ", state=" + state + ", error=" + error + ")";
        }
    }

    public static String newVerifier() {
        return newVerifier(new SecureRandom());
    }

    public static String newVerifier(SecureRandom random) {
        byte[] bytes = new byte[64];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }



    /**
     * Challenge.
     *
     * @param verifier the verifier
     * @return the text value
     */
    public static String challenge(String verifier) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(verifier.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("SHA-256 is unavailable", error);
        }
    }

    public static String newState() {
        return newState(new SecureRandom());
    }

    public static String newState(SecureRandom random) {
        byte[] bytes = new byte[16];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }



    /**
     * Builds authorize url.
     *
     * @param clientId the client id
     * @param redirectUri the redirect uri
     * @param verifier the verifier
     * @param state state to render
     * @return the text value
     */
    public static String buildAuthorizeUrl(
            String clientId,
            String redirectUri,
            String verifier,
            String state
    ) {
        return AUTHORIZE_URL
                + "?response_type=code"
                + "&client_id=" + encode(clientId)
                + "&redirect_uri=" + encode(redirectUri)
                + "&scope=" + encode(SCOPES)
                + "&state=" + encode(state)
                + "&code_challenge_method=S256"
                + "&code_challenge=" + encode(challenge(verifier));
    }



    /**
     * Parses the query string of the loopback redirect, e.g. "code=...&state=...".
     *
     * @param query the query
     * @return the resulting value
     */
    @Nullable
    public static Redirect parseRedirect(@Nullable String query) {
        if (query == null || isBlank(query)) {
            return null;
        }
        Map<String, String> params = new LinkedHashMap<>();
        for (String pair : query.split("&")) {
            int index = pair.indexOf('=');
            if (index <= 0) {
                continue;
            }
            String key = pair.substring(0, index);
            String value = decode(pair.substring(index + 1));
            params.put(key, value);
        }
        String code = params.get("code");
        String state = params.get("state");
        String error = params.get("error");
        if (code == null && state == null && error == null) {
            return null;
        }
        return new Redirect(code, state, error);
    }



    /**
     * Encodes the value as a string.
     *
     * @param value value to apply
     * @return the text value
     */
    private static String encode(String value) {
        try {
            return URLEncoder.encode(value, UTF_8);
        } catch (UnsupportedEncodingException error) {
            throw new IllegalStateException("UTF-8 is unavailable", error);
        }
    }



    /**
     * Decodes the stored representation.
     *
     * @param value value to apply
     * @return the text value
     */
    private static String decode(String value) {
        try {
            return URLDecoder.decode(value, UTF_8);
        } catch (UnsupportedEncodingException error) {
            throw new IllegalStateException("UTF-8 is unavailable", error);
        }
    }



    /**
     * Returns whether blank.
     *
     * @param value value to apply
     * @return true when the condition holds
     */
    private static boolean isBlank(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (!Character.isWhitespace(value.charAt(i))) {
                return false;
            }
        }
        return true;
    }
}
